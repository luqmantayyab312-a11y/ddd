package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaMetadataRetriever
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.R
import java.util.Collections
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class SoundEffectsEngine(context: Context) {

  private val vibrator: Vibrator? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
      manager?.defaultVibrator
    } else {
      @Suppress("DEPRECATION")
      context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

  @Volatile var soundEnabled: Boolean = true
  @Volatile var vibrationEnabled: Boolean = true

  private val loadedSoundIds: MutableSet<Int> = Collections.synchronizedSet(HashSet())

  private val soundPool: SoundPool? =
    try {
      SoundPool.Builder()
        .setMaxStreams(14)
        .setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        )
        .build()
        .apply {
          setOnLoadCompleteListener { pool, sampleId, status ->
            if (status == 0) {
              loadedSoundIds.add(sampleId)
              if (sampleId == helicopterFlyId && pendingHelicopterLoop && soundEnabled && helicopterStreamId == 0) {
                try {
                  helicopterStreamId = pool.play(helicopterFlyId, 0.92f, 0.92f, 2, -1, 1.0f)
                  if (helicopterStreamId != 0) {
                    pendingHelicopterLoop = false
                  }
                } catch (_: Throwable) {
                  // Ignore audio playback errors gracefully in constrained environments
                }
              }
            }
          }
        }
    } catch (_: Throwable) {
      null
    }

  private val buttonClickId = loadRaw(context, R.raw.sfx_bus_tap)
  private val pauseClickId = buttonClickId
  private val busTapId = loadRaw(context, R.raw.sfx_bus_tap)
  private val passengerPopId = loadRaw(context, R.raw.sfx_passenger_sit)
  private val busFullId = loadRaw(context, R.raw.sfx_bus_full)
  private val busCollisionId = loadRaw(context, R.raw.sfx_bus_collision)
  private val levelWinId = loadRaw(context, R.raw.sfx_level_win)
  private val levelApplauseId = loadRaw(context, R.raw.sfx_level_applause)
  private val unlockId = busFullId
  private val lockOpenId = loadRaw(context, R.raw.sfx_lock_open)
  private val levelLoseId = loadRaw(context, R.raw.sfx_level_lose)
  private val helicopterFlyId = loadRaw(context, R.raw.sfx_helicopter_fly)

  private val passengerStepIntervalMs: Long = resolvePassengerStepMs(context)
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private val passengerSitChannel = Channel<Unit>(capacity = 32)
  @Volatile private var lastPassengerStreamId: Int = 0
  @Volatile private var lastPassengerPlayTimeMs: Long = 0L
  @Volatile private var helicopterStreamId: Int = 0
  @Volatile private var pendingHelicopterLoop: Boolean = false

  init {
    scope.launch {
      for (event in passengerSitChannel) {
        if (!soundEnabled || passengerPopId == 0) continue
        val nowMs = System.nanoTime() / 1_000_000L
        val waitMs = passengerStepIntervalMs - (nowMs - lastPassengerPlayTimeMs)
        if (waitMs > 0L) {
          delay(waitMs)
        }
        if (!soundEnabled) continue
        val pool = soundPool ?: continue
        try {
          val prevStream = lastPassengerStreamId
          if (prevStream != 0) {
            pool.stop(prevStream)
          }
          lastPassengerStreamId = pool.play(passengerPopId, 0.92f, 0.92f, 1, 0, 1.0f)
          lastPassengerPlayTimeMs = System.nanoTime() / 1_000_000L
        } catch (_: Throwable) {
          // Ignore audio playback errors gracefully in constrained or headless environments
        }
      }
    }
  }

  private fun resolvePassengerStepMs(context: Context): Long {
    val retriever = MediaMetadataRetriever()
    return try {
      context.resources.openRawResourceFd(R.raw.sfx_passenger_sit).use { afd ->
        retriever.setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
        val durationMs =
          retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
        (durationMs ?: 160L).coerceIn(130L, 220L)
      }
    } catch (_: Throwable) {
      160L
    } finally {
      try {
        retriever.release()
      } catch (_: Throwable) {
        // Ignore release errors
      }
    }
  }

  private fun loadRaw(context: Context, resId: Int): Int {
    val pool = soundPool ?: return 0
    return try {
      pool.load(context.applicationContext, resId, 1)
    } catch (_: Throwable) {
      0
    }
  }

  private fun playSample(soundId: Int, volume: Float = 1.0f, rate: Float = 1.0f) {
    if (!soundEnabled || soundId == 0) return
    val pool = soundPool ?: return
    try {
      pool.play(soundId, volume, volume, 1, 0, rate)
    } catch (_: Throwable) {
      // Ignore audio playback errors gracefully in constrained or headless environments
    }
  }

  fun playClick() {
    playSample(buttonClickId, volume = 0.95f)
  }

  fun playPauseClick() {
    playSample(pauseClickId, volume = 0.95f)
  }

  fun playBusTap() {
    playSample(busTapId, volume = 0.92f)
  }

  fun playTock() {
    playSample(busTapId, volume = 0.72f)
  }

  fun playBonk() {
    playSample(busCollisionId, volume = 1.0f)
    vibrate(55L)
  }

  fun playWhoosh() {
    playSample(busTapId, volume = 0.92f)
  }

  fun playPop(@Suppress("UNUSED_PARAMETER") combo: Int) {
    if (!soundEnabled || passengerPopId == 0) return
    passengerSitChannel.trySend(Unit)
  }

  fun playDing() {
    playSample(busFullId, volume = 0.96f)
    vibrate(35L)
  }

  fun playUnlock() {
    playSample(unlockId, volume = 0.96f)
    vibrate(40L)
  }

  fun playLockOpen() {
    playSample(lockOpenId, volume = 0.72f)
    vibrate(28L)
  }

  fun playWin() {
    playSample(levelWinId, volume = 1.0f)
    vibrate(70L)
  }

  fun playApplause() {
    playSample(levelApplauseId, volume = 0.92f)
  }

  fun playLose() {
    playSample(levelLoseId, volume = 0.92f)
    vibrate(90L)
  }

  fun startHelicopterSound() {
    if (!soundEnabled || helicopterFlyId == 0) return
    val pool = soundPool ?: return
    pendingHelicopterLoop = true
    try {
      val prev = helicopterStreamId
      if (prev != 0) {
        pool.stop(prev)
        helicopterStreamId = 0
      }
      val stream = pool.play(helicopterFlyId, 0.92f, 0.92f, 2, -1, 1.0f)
      helicopterStreamId = stream
      if (stream != 0) {
        pendingHelicopterLoop = false
      }
    } catch (_: Throwable) {
      // Ignore audio playback errors gracefully in constrained or headless environments
    }
  }

  fun stopHelicopterSound() {
    pendingHelicopterLoop = false
    val streamId = helicopterStreamId
    helicopterStreamId = 0
    if (streamId == 0) return
    val pool = soundPool ?: return
    try {
      pool.stop(streamId)
    } catch (_: Throwable) {
      // Ignore audio playback errors gracefully in constrained or headless environments
    }
  }

  fun vibrate(durationMs: Long) {
    if (!vibrationEnabled) return
    val v = vibrator ?: return
    if (!v.hasVibrator()) return
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        v.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
      } else {
        @Suppress("DEPRECATION")
        v.vibrate(durationMs)
      }
    } catch (_: SecurityException) {
      // Ignore if vibrator permission restricted on device
    }
  }

  fun release() {
    stopHelicopterSound()
    passengerSitChannel.close()
    scope.cancel()
    try {
      soundPool?.release()
    } catch (_: Throwable) {
      // Ignore release issues
    }
  }
}
