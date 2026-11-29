package com.example.game

import android.app.Application
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEffectsEngine
import com.example.data.GamePreferencesRepository
import com.example.data.PlayerProgress
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.PlayGreen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

class GameViewModel(application: Application) : AndroidViewModel(application) {

  val prefsRepo = GamePreferencesRepository(application)
  val soundEngine = SoundEffectsEngine(application)

  private val _progress = MutableStateFlow(PlayerProgress())
  val progress: StateFlow<PlayerProgress> = _progress.asStateFlow()

  private val _uiState = MutableStateFlow(GameUiState())
  val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

  private var nextEntityId = 1
  private var nextExitOrder = 1
  private var conveyorSpeedDpPerSec = 40f
  private val perBusBoardingCooldown = mutableMapOf<Int, Float>()
  private val activeBoardStreams = mutableListOf<ActiveBoardStream>()
  private var comboCounter = 0
  private var comboResetTimer = 0f
  private var loseGraceTimer = 0f
  private var statusBannerTimer = 0f
  private var introRingFillComplete = false
  private var introElapsedSec = 0f
  private var introCommonSlideDist = 0f

  private data class IntroRowSpec(
    val rowGroupId: Int,
    val branch: Int,
    val targetFinalSegment: ConveyorSegment,
    val targetFinalDistDp: Float,
    val targetPathDist: Float,
  )
  private val introRowSpecs = mutableListOf<IntroRowSpec>()

  companion object {
    private const val INTRO_TOTAL_SEC = 3.5f
    private const val INTRO_INITIAL_PAUSE_SEC = 0.35f
  }

  private var armFeedLatched = false
  private var armFeedPreferRight = false
  private var laneGeometry = LaneGeometry(411f, 915f)

  private data class ActiveBoardStream(
    val targetVehicleId: Int,
    val targetSlotIndex: Int,
    val color: VehicleColor,
    var remainingToLaunch: Int,
    var cooldownSec: Float = 0f,
    val centerRingOnly: Boolean = false,
  )

  init {
    LevelRepository.init(application)
    viewModelScope.launch {
      prefsRepo.progressFlow.collect { p ->
        _progress.value = p
        soundEngine.soundEnabled = p.soundEnabled
        soundEngine.vibrationEnabled = p.vibrationEnabled
        _uiState.update { state ->
          state.copy(
            coins = p.coins,
            boardBoosters = p.boardBoosters,
            refreshBoosters = p.refreshBoosters,
            vipBoosters = p.vipBoosters,
            soundEnabled = p.soundEnabled,
            vibrationEnabled = p.vibrationEnabled,
            cloudSaveEnabled = p.cloudSaveEnabled,
            languageLabel = p.languageLabel,
            passengerSizeScale = p.passengerSizeScale,
            passengerHeadScale = p.passengerHeadScale,
            passengerWidthScale = p.passengerWidthScale,
            passengerHeightScale = p.passengerHeightScale,
          )
        }
        val targetShape = trackShapeForLevel(_uiState.value.levelNumber)
        if (kotlin.math.abs(laneGeometry.passengerSizeScale - p.passengerSizeScale) > 0.001f ||
          laneGeometry.trackShape != targetShape
        ) {
          laneGeometry =
            LaneGeometry(
              widthDp = laneGeometry.widthDp,
              heightDp = laneGeometry.heightDp,
              passengerSizeScale = p.passengerSizeScale,
              trackShape = targetShape,
            )
        }
      }
    }
  }

  fun updateLaneViewport(widthDp: Float, heightDp: Float) {
    if (widthDp < 100f || heightDp < 100f) return
    val targetShape = trackShapeForLevel(_uiState.value.levelNumber)
    if (kotlin.math.abs(laneGeometry.widthDp - widthDp) < 4f &&
      kotlin.math.abs(laneGeometry.heightDp - heightDp) < 4f &&
      laneGeometry.trackShape == targetShape
    ) {
      return
    }
    val oldGeom = laneGeometry
    val newGeom = LaneGeometry(widthDp, heightDp, _uiState.value.passengerSizeScale, targetShape)
    laneGeometry = newGeom

    if (!introRingFillComplete && _uiState.value.passengers.isNotEmpty()) {
      val currentLevelDef = LevelRepository.getLevel(_uiState.value.levelNumber)
      buildIntroRowSpecs(currentLevelDef.passengerSequence, currentLevelDef.levelNumber)
      val rawP = ((introElapsedSec - INTRO_INITIAL_PAUSE_SEC) / (INTRO_TOTAL_SEC - INTRO_INITIAL_PAUSE_SEC)).coerceIn(0f, 1f)
      val easedP = rawP * rawP * (3f - 2f * rawP)
      val specByRow = introRowSpecs.associateBy { it.rowGroupId }
      _uiState.update { state ->
        val updated =
          state.passengers.map { p ->
            val spec = specByRow[p.rowGroupId]
            if (spec != null) {
              val (seg, dist) = computeRowSegmentAndDist(spec, easedP, newGeom, introCommonSlideDist)
              p.copy(segment = seg, distDp = dist, branch = spec.branch, isWalking = rawP > 0f)
            } else {
              p
            }
          }
        state.copy(passengers = updated)
      }
      return
    }

    // Rescale active conveyor positions proportionally while keeping queued arms behind the ring curb
    val oldLeftHold = (oldGeom.leftArmLenDp - oldGeom.armHoldStopOffsetDp).coerceAtLeast(0f)
    val newLeftHold = (newGeom.leftArmLenDp - newGeom.armHoldStopOffsetDp).coerceAtLeast(0f)
    val oldRightHold = (oldGeom.rightArmLenDp - oldGeom.armHoldStopOffsetDp).coerceAtLeast(0f)
    val newRightHold = (newGeom.rightArmLenDp - newGeom.armHoldStopOffsetDp).coerceAtLeast(0f)
    val rowScale = newGeom.rowSpacingDp / oldGeom.rowSpacingDp.coerceAtLeast(1f)

    _uiState.update { state ->
      if (state.passengers.isEmpty()) return@update state
      val rescaled =
        state.passengers.map { p ->
          val newDist =
            when (p.segment) {
              ConveyorSegment.RING ->
                (p.distDp / oldGeom.ringLenDp.coerceAtLeast(1f)) * newGeom.ringLenDp
              ConveyorSegment.LEFT_ARM ->
                if (p.distDp <= oldLeftHold) {
                  newLeftHold - (oldLeftHold - p.distDp) * rowScale
                } else {
                  val frac = ((p.distDp - oldLeftHold) / (oldGeom.leftArmLenDp - oldLeftHold).coerceAtLeast(1f)).coerceIn(0f, 1f)
                  newLeftHold + frac * (newGeom.leftArmLenDp - newLeftHold)
                }
              ConveyorSegment.RIGHT_ARM ->
                if (p.distDp <= oldRightHold) {
                  newRightHold - (oldRightHold - p.distDp) * rowScale
                } else {
                  val frac = ((p.distDp - oldRightHold) / (oldGeom.rightArmLenDp - oldRightHold).coerceAtLeast(1f)).coerceIn(0f, 1f)
                  newRightHold + frac * (newGeom.rightArmLenDp - newRightHold)
                }
            }
          p.copy(distDp = newDist)
        }
      state.copy(passengers = rescaled)
    }
  }

  fun toggleLaneDebug() {
    _uiState.update { it.copy(showLaneDebug = !it.showLaneDebug) }
  }

  fun setSpeedBoosted(boosted: Boolean) {
    _uiState.update { state ->
      val effective = boosted && state.outcome == GameOutcome.PLAYING
      if (state.isSpeedBoosted == effective) state else state.copy(isSpeedBoosted = effective)
    }
  }

  fun startLevel(levelNumber: Int = _progress.value.currentLevel) {
    val levelDef = LevelRepository.getLevel(levelNumber)
    val targetShape = trackShapeForLevel(levelDef.levelNumber)
    laneGeometry =
      LaneGeometry(
        widthDp = laneGeometry.widthDp,
        heightDp = laneGeometry.heightDp,
        passengerSizeScale = _progress.value.passengerSizeScale,
        trackShape = targetShape,
      )
    nextEntityId = 1
    nextExitOrder = 1
    conveyorSpeedDpPerSec = levelDef.conveyorSpeedDpPerSec
    perBusBoardingCooldown.clear()
    activeBoardStreams.clear()
    soundEngine.stopHelicopterSound()
    comboCounter = 0
    comboResetTimer = 0f
    loseGraceTimer = 0f
    statusBannerTimer = 0f
    introElapsedSec = 0f
    introRingFillComplete = false
    armFeedLatched = false
    armFeedPreferRight = false

    val vehicles =
      levelDef.vehicles.map { spec ->
        VehicleEntity(
          id = nextEntityId++,
          color = spec.color,
          direction = spec.direction,
          capacity = spec.capacity,
          x = spec.x,
          y = spec.y,
          stage = VehicleStage.IN_LOT,
          customAngleDeg = spec.customAngleDeg,
          isMystery = spec.isMystery,
          lengthOverrideCells = spec.lengthOverrideCells,
          widthOverrideCells = spec.widthOverrideCells,
        )
      }
    val tunnels =
      levelDef.tunnels.map { t ->
        TunnelState(id = nextEntityId++, side = t.side, row = t.row, queue = t.queue)
      }

    // 8 bays matching game_play_bg.png: Slot 0 = VIP, Slots 1..4 = freeSlots (4 -> 3 -> 2), Slots 5..7 = Locked
    val freeNormalCount = levelDef.freeSlots.coerceIn(2, 4)
    val slots =
      buildList {
        add(WaitingSlotState(index = 0, kind = SlotKind.VIP, unlocked = false))
        for (i in 1..4) {
          val isFree = i <= freeNormalCount
          add(
            WaitingSlotState(
              index = i,
              kind = if (isFree) SlotKind.NORMAL else SlotKind.LOCKED,
              unlocked = isFree,
            )
          )
        }
        for (i in 5..7) {
          add(WaitingSlotState(index = i, kind = SlotKind.LOCKED, unlocked = false))
        }
      }

    val passengers = buildInitialConveyorPassengers(levelDef.passengerSequence, levelDef.levelNumber)
    val initialTutorialId =
      if (levelDef.isTutorial) {
        CollisionEngine.firstUnblockedVehicleId(vehicles, levelDef.gridCols, levelDef.gridRows)
      } else {
        null
      }

    val p = _progress.value
    _uiState.update { prev ->
      GameUiState(
        levelNumber = levelDef.levelNumber,
        gridCols = levelDef.gridCols,
        gridRows = levelDef.gridRows,
        isOrthographicLot = levelDef.isOrthographicLot,
        uprightMysteryGlyph = levelDef.uprightMysteryGlyph,
        vehicles = vehicles,
        tunnels = tunnels,
        slots = slots,
        passengers = passengers,
        totalPassengersInLevel = passengers.size,
        boardedPassengersTotal = 0,
        outcome = GameOutcome.PLAYING,
        isTutorial = levelDef.isTutorial,
        tutorialVehicleId = initialTutorialId,
        tutorialHintText = levelDef.tutorialHintText,
        coins = p.coins,
        boardBoosters = p.boardBoosters,
        refreshBoosters = p.refreshBoosters,
        vipBoosters = p.vipBoosters,
        soundEnabled = p.soundEnabled,
        vibrationEnabled = p.vibrationEnabled,
        cloudSaveEnabled = p.cloudSaveEnabled,
        languageLabel = p.languageLabel,
        passengerSizeScale = p.passengerSizeScale,
        passengerHeadScale = p.passengerHeadScale,
        passengerWidthScale = p.passengerWidthScale,
        passengerHeightScale = p.passengerHeightScale,
        showLaneDebug = prev.showLaneDebug,
        showBoardUnlockedPopup = false,
        showRefreshUnlockedPopup = false,
        showMysteryTruckUnlockedPopup = false,
        showRemoveUnlockedPopup = false,
        showBoardBoosterHand = false,
        showRefreshBoosterHand = false,
        showVipBoosterHand = false,
        isVipSelectionActive = false,
        vipHelicopter = null,
      )
    }
  }

  private fun buildIntroRowSpecs(sequence: List<VehicleColor>, levelNumber: Int) {
    introRowSpecs.clear()
    val geom = laneGeometry
    val rowStep = geom.rowSpacingDp
    val rows = sequence.chunked(4)
    val maxRingRows = (geom.ringLenDp / rowStep).toInt().coerceAtLeast(12)
    val ringRowCount = minOf(rows.size, maxRingRows)
    val ringPitch = if (ringRowCount > 0) geom.ringLenDp / ringRowCount else rowStep
    val overflowCount = (rows.size - ringRowCount).coerceAtLeast(0)
    val splitBothArmsEvenly = levelNumber >= 2
    val leftOverflowCount = if (levelNumber == 1) overflowCount else overflowCount.coerceAtMost(48)
    val leftHoldDist = (geom.leftArmLenDp - geom.armHoldStopOffsetDp).coerceAtLeast(0f)
    val rightHoldDist = (geom.rightArmLenDp - geom.armHoldStopOffsetDp).coerceAtLeast(0f)
    val topArchLen = geom.forwardRingDistance(geom.leftEntryRingDistDp, geom.rightEntryRingDistDp)

    var leftRank = 0
    var rightRank = 0

    for (rowIdx in rows.indices) {
      if (rowIdx < ringRowCount) {
        val finalRingDist = geom.wrapRing(geom.boardingGateCenterDp - rowIdx * ringPitch)
        val distFromLeft = geom.forwardRingDistance(geom.leftEntryRingDistDp, finalRingDist)
        if (distFromLeft < topArchLen) {
          introRowSpecs.add(
            IntroRowSpec(
              rowGroupId = rowIdx,
              branch = 0,
              targetFinalSegment = ConveyorSegment.RING,
              targetFinalDistDp = finalRingDist,
              targetPathDist = geom.leftArmLenDp + distFromLeft,
            )
          )
        } else {
          val distFromRight = geom.forwardRingDistance(geom.rightEntryRingDistDp, finalRingDist)
          introRowSpecs.add(
            IntroRowSpec(
              rowGroupId = rowIdx,
              branch = 1,
              targetFinalSegment = ConveyorSegment.RING,
              targetFinalDistDp = finalRingDist,
              targetPathDist = geom.rightArmLenDp + distFromRight,
            )
          )
        }
      } else if (splitBothArmsEvenly) {
        val overflowIdx = rowIdx - ringRowCount
        if (overflowIdx % 2 == 0) {
          val d = leftHoldDist - (leftRank++) * rowStep
          introRowSpecs.add(
            IntroRowSpec(
              rowGroupId = rowIdx,
              branch = 0,
              targetFinalSegment = ConveyorSegment.LEFT_ARM,
              targetFinalDistDp = d,
              targetPathDist = d,
            )
          )
        } else {
          val d = rightHoldDist - (rightRank++) * rowStep
          introRowSpecs.add(
            IntroRowSpec(
              rowGroupId = rowIdx,
              branch = 1,
              targetFinalSegment = ConveyorSegment.RIGHT_ARM,
              targetFinalDistDp = d,
              targetPathDist = d,
            )
          )
        }
      } else if (rowIdx < ringRowCount + leftOverflowCount) {
        val rank = rowIdx - ringRowCount
        val d = leftHoldDist - rank * rowStep
        introRowSpecs.add(
          IntroRowSpec(
            rowGroupId = rowIdx,
            branch = 0,
            targetFinalSegment = ConveyorSegment.LEFT_ARM,
            targetFinalDistDp = d,
            targetPathDist = d,
          )
        )
      } else {
        val rank = rowIdx - (ringRowCount + leftOverflowCount)
        val d = rightHoldDist - rank * rowStep
        introRowSpecs.add(
          IntroRowSpec(
            rowGroupId = rowIdx,
            branch = 1,
            targetFinalSegment = ConveyorSegment.RIGHT_ARM,
            targetFinalDistDp = d,
            targetPathDist = d,
          )
        )
      }
    }

    val maxTargetPathL = introRowSpecs.filter { it.branch == 0 }.maxOfOrNull { it.targetPathDist } ?: 0f
    val maxTargetPathR = introRowSpecs.filter { it.branch == 1 }.maxOfOrNull { it.targetPathDist } ?: 0f
    val slideDistL = maxTargetPathL + 2.0f * rowStep
    val slideDistR = maxTargetPathR + 2.0f * rowStep
    introCommonSlideDist = maxOf(slideDistL, slideDistR)
  }

  private fun computeRowSegmentAndDist(
    spec: IntroRowSpec,
    progress: Float,
    geom: LaneGeometry,
    slideDist: Float,
  ): Pair<ConveyorSegment, Float> {
    if (progress >= 1f) {
      return spec.targetFinalSegment to spec.targetFinalDistDp
    }
    val curPathDist = spec.targetPathDist - (1f - progress) * slideDist
    return if (spec.branch == 0) {
      if (spec.targetFinalSegment == ConveyorSegment.RING && curPathDist > geom.leftArmLenDp) {
        val ringDist = geom.wrapRing(geom.leftEntryRingDistDp + (curPathDist - geom.leftArmLenDp))
        ConveyorSegment.RING to ringDist
      } else {
        ConveyorSegment.LEFT_ARM to curPathDist
      }
    } else {
      if (spec.targetFinalSegment == ConveyorSegment.RING && curPathDist > geom.rightArmLenDp) {
        val ringDist = geom.wrapRing(geom.rightEntryRingDistDp + (curPathDist - geom.rightArmLenDp))
        ConveyorSegment.RING to ringDist
      } else {
        ConveyorSegment.RIGHT_ARM to curPathDist
      }
    }
  }

  private fun buildInitialConveyorPassengers(
    sequence: List<VehicleColor>,
    levelNumber: Int = 1,
  ): List<ConveyorPassenger> {
    buildIntroRowSpecs(sequence, levelNumber)
    val geom = laneGeometry
    val specByRow = introRowSpecs.associateBy { it.rowGroupId }
    val rows = sequence.chunked(4)
    val result = ArrayList<ConveyorPassenger>(sequence.size)
    var qIdx = 0

    for (rowIdx in rows.indices) {
      val rowColors = rows[rowIdx]
      val spec = specByRow[rowIdx]
      val (segment, distDp) =
        if (spec != null) {
          computeRowSegmentAndDist(spec, progress = 0f, geom = geom, slideDist = introCommonSlideDist)
        } else {
          ConveyorSegment.LEFT_ARM to -50f
        }
      val branch = spec?.branch ?: 0

      for (col in rowColors.indices) {
        result.add(
          ConveyorPassenger(
            id = nextEntityId++,
            color = rowColors[col],
            queueIndex = qIdx++,
            trackPos = 0f,
            rowGroupId = rowIdx,
            branch = branch,
            colInRow = col,
            segment = segment,
            distDp = distDp,
            isWalking = false,
          )
        )
      }
    }
    return result
  }

  fun onFrame(dtSecRaw: Float) {
    val state = _uiState.value
    if (state.outcome != GameOutcome.PLAYING) return

    val dt = dtSecRaw.coerceIn(0.001f, 0.05f)

    // Update timers
    val cdKeys = perBusBoardingCooldown.keys.toList()
    for (k in cdKeys) {
      val rem = (perBusBoardingCooldown[k] ?: 0f) - dt
      if (rem <= 0f) perBusBoardingCooldown.remove(k) else perBusBoardingCooldown[k] = rem
    }
    if (comboResetTimer > 0f) {
      comboResetTimer -= dt
      if (comboResetTimer <= 0f) comboCounter = 0
    }
    if (statusBannerTimer > 0f) {
      statusBannerTimer -= dt
    }

    var vehicles = state.vehicles.toMutableList()
    var tunnels = state.tunnels.toMutableList()
    var slots = state.slots.toMutableList()
    var passengers = state.passengers.toMutableList()
    var jumps = state.jumpingPassengers.toMutableList()
    var particles = state.particles.toMutableList()
    var floats = state.floatingTexts.toMutableList()
    var boardedTotal = state.boardedPassengersTotal
    var tutorialId = state.tutorialVehicleId

    // 1. Update vehicles (bump/shake/flash, spawning, exiting, driving to slot, bounce, departing)
    val vehiclesToRemove = mutableSetOf<Int>()
    for (i in vehicles.indices) {
      var v = vehicles[i]
      if (v.flashRedTimer > 0f) {
        v = v.copy(flashRedTimer = (v.flashRedTimer - dt).coerceAtLeast(0f))
      }
      if (v.shakePhase > 0f) {
        val nextPhase = (v.shakePhase - dt * 3.5f).coerceAtLeast(0f)
        val progress = 1f - nextPhase
        val lunge =
          if (progress < 0.26f) (progress / 0.26f)
          else ((1f - progress) / 0.74f).coerceAtLeast(0f)
        val targetDist = if (v.bumpMaxDist > 0f) v.bumpMaxDist else v.bumpOffset
        v =
          v.copy(
            shakePhase = nextPhase,
            bumpOffset = if (nextPhase <= 0f) 0f else targetDist * lunge,
            bumpMaxDist = if (nextPhase <= 0f) 0f else v.bumpMaxDist,
            squashFactor = if (nextPhase <= 0f) 1f else 1f - 0.10f * sin(lunge * PI * 0.5).toFloat(),
          )
      } else if (v.bounceTimer > 0f) {
        val bt = (v.bounceTimer - dt * 3.5f).coerceAtLeast(0f)
        v = v.copy(bounceTimer = bt, squashFactor = 1f + 0.06f * sin(bt * PI * 2f).toFloat())
      } else if (v.squashFactor != 1f) {
        v = v.copy(squashFactor = 1f)
      }

      when (v.stage) {
        VehicleStage.INTRO_SLIDING -> {
          if (v.introDelayRemaining > 0f) {
            v = v.copy(introDelayRemaining = (v.introDelayRemaining - dt).coerceAtLeast(0f))
          } else {
            val p = (v.animProgress + dt * 3.0f).coerceAtMost(1f)
            val eased = 1f - (1f - p) * (1f - p) * (1f - p)
            val ny = v.startY + (v.targetY - v.startY) * eased
            v =
              if (p >= 1f) {
                v.copy(
                  x = v.targetX,
                  y = v.targetY,
                  animProgress = 1f,
                  stage = VehicleStage.IN_LOT,
                  bounceTimer = 0.14f,
                )
              } else {
                v.copy(y = ny, animProgress = p)
              }
          }
        }

        VehicleStage.SPAWNING_FROM_TUNNEL -> {
          val p = (v.animProgress + dt * 2.8f).coerceAtMost(1f)
          val eased = 1f - (1f - p) * (1f - p)
          val nx = v.startX + (v.targetX - v.startX) * eased
          val ny = v.startY + (v.targetY - v.startY) * eased
          v =
            if (p >= 1f) {
              v.copy(x = v.targetX, y = v.targetY, animProgress = 1f, stage = VehicleStage.IN_LOT)
            } else {
              v.copy(x = nx, y = ny, animProgress = p)
            }
        }

        VehicleStage.DRIVING_TO_SLOT -> {
          // Handled in orderly multi-bus pass below to enforce speed consistency and non-overlapping headway.
          v = v.copy(roofOpenProgress = 0f)
        }

        VehicleStage.PARKED -> {
          if (v.roofOpenProgress < 1f) {
            v = v.copy(roofOpenProgress = (v.roofOpenProgress + dt / 0.18f).coerceAtMost(1f))
          }
        }

        VehicleStage.DEPARTING_FULL -> {
          // Keep sunroof open with all seated passengers inside; pull straight out first, then turn right & exit
          val p = (v.animProgress + dt / 0.78f).coerceAtMost(1f)
          val sIdx = v.slotIndex
          if (sIdx in slots.indices && slots[sIdx].occupantVehicleId == v.id) {
            val s = slots[sIdx]
            slots[sIdx] =
              if (s.kind == SlotKind.VIP) s.copy(unlocked = false, occupantVehicleId = null)
              else s.copy(occupantVehicleId = null)
          }
          v = v.copy(animProgress = p, roofOpenProgress = 1f)
          if (p >= 1f) {
            vehiclesToRemove.add(v.id)
          }
        }

        VehicleStage.SHUFFLING -> {
          val duration = 1.05f
          val t = (v.animProgress + dt / duration).coerceAtMost(1f)
          if (t >= 1f) {
            v =
              v.copy(
                x = v.targetX,
                y = v.targetY,
                animProgress = 1f,
                stage = VehicleStage.IN_LOT,
                shuffleLiftOffset = 0f,
                shuffleRenderAngleDeg = null,
                squashFactor = 1f,
                bounceTimer = 0.16f,
              )
          } else if (t < 0.46f) {
            val p1 = (t / 0.46f).coerceIn(0f, 1f)
            val posEase = 1f - (1f - p1) * (1f - p1)
            val angleEase = p1 * p1 * (3f - 2f * p1)
            val nx = v.startX + (v.shuffleMidX - v.startX) * posEase
            val ny = v.startY + (v.shuffleMidY - v.startY) * posEase
            val nAngle = v.shuffleStartAngleDeg + (v.shuffleMidAngleDeg - v.shuffleStartAngleDeg) * angleEase
            val lift = sin(p1 * PI * 0.5).toFloat() * 0.44f
            v =
              v.copy(
                x = nx,
                y = ny,
                animProgress = t,
                shuffleLiftOffset = lift,
                shuffleRenderAngleDeg = nAngle,
                squashFactor = 1f + 0.10f * (lift / 0.44f),
              )
          } else {
            val p2 = ((t - 0.46f) / 0.54f).coerceIn(0f, 1f)
            val posEase = p2 * p2 * (3f - 2f * p2)
            val nx = v.shuffleMidX + (v.targetX - v.shuffleMidX) * posEase
            val ny = v.shuffleMidY + (v.targetY - v.shuffleMidY) * posEase
            val targetAngle = v.effectiveAngleDeg
            val delta = (((targetAngle - v.shuffleMidAngleDeg) % 360f) + 540f) % 360f - 180f
            val nAngle = v.shuffleMidAngleDeg + delta * posEase
            val lift = cos(p2 * PI * 0.5).toFloat() * 0.44f
            v =
              v.copy(
                x = nx,
                y = ny,
                animProgress = t,
                shuffleLiftOffset = lift,
                shuffleRenderAngleDeg = nAngle,
                squashFactor = 1f + 0.10f * (lift / 0.44f),
              )
          }
        }

        else -> {}
      }
      vehicles[i] = v
    }
    if (vehiclesToRemove.isNotEmpty()) {
      vehicles.removeAll { it.id in vehiclesToRemove }
    }

    // 1b. Orderly, non-overlapping progress update for DRIVING_TO_SLOT vehicles
    val drivingIndices =
      vehicles.indices
        .filter { vehicles[it].stage == VehicleStage.DRIVING_TO_SLOT && vehicles[it].slotIndex >= 0 }
        .sortedWith(compareBy<Int> { vehicles[it].exitOrder }.thenBy { vehicles[it].id })

    if (drivingIndices.isNotEmpty()) {
      val viewW = laneGeometry.widthDp.coerceAtLeast(360f)
      val viewH = laneGeometry.heightDp.coerceAtLeast(720f)
      val pathsById = HashMap<Int, ExitPathData>(drivingIndices.size)
      val updatedSamples = HashMap<Int, ExitPathSample>(drivingIndices.size)
      for (idx in drivingIndices) {
        val dv = vehicles[idx]
        val path =
          buildBusExitPath(
            canvasW = viewW,
            canvasH = viewH,
            density = 1f,
            gridCols = state.gridCols,
            gridRows = state.gridRows,
            isOrthographicLot = state.isOrthographicLot,
            vehicle = dv,
          )
        pathsById[dv.id] = path
        updatedSamples[dv.id] = path.sampleAtFraction(exitEase(dv.animProgress))
      }

      for (idx in drivingIndices) {
        var dv = vehicles[idx]
        val path = pathsById[dv.id] ?: continue
        val duration = (path.totalLenPx / 410f).coerceIn(0.45f, 1.45f)
        val rawStep = dt / duration
        val p0 = dv.animProgress.coerceIn(0f, 1f)
        val pWant = (p0 + rawStep).coerceAtMost(1f)
        val curDist = exitEase(p0) * path.totalLenPx
        var maxDistAllowed = exitEase(pWant) * path.totalLenPx
        var speedFactor = 1f

        val curSample = updatedSamples[dv.id] ?: path.sampleAtFraction(exitEase(p0))
        val curRad = curSample.angleDeg * (PI / 180.0)
        val curFwdX = cos(curRad).toFloat()
        val curFwdY = sin(curRad).toFloat()

        for (otherIdx in drivingIndices) {
          if (otherIdx == idx) continue
          val other = vehicles[otherIdx]
          if (other.stage != VehicleStage.DRIVING_TO_SLOT) continue
          val otherPath = pathsById[other.id] ?: continue
          val otherSample = updatedSamples[other.id] ?: continue
          val isEarlier =
            other.exitOrder < dv.exitOrder ||
              (other.exitOrder == dv.exitOrder && other.id < dv.id)
          if (!isEarlier) continue

          if ((path.usesLeftRoad && otherPath.usesLeftRoad) ||
            (path.usesRightRoad && otherPath.usesRightRoad)
          ) {
            val otherPassedMerge = otherSample.pos.y <= path.exitPtY - other.lengthInCells * path.cellPx * 0.6f
            val otherNearTop = otherSample.pos.y <= path.entryLaneY + path.cellPx * 0.8f
            if (!otherPassedMerge && !otherNearTop) {
              val holdDist = path.sideRoadMergeDistPx.coerceAtLeast(curDist)
              val distToHold = holdDist - curDist
              if (distToHold <= 22f) {
                val slow = (distToHold / 22f).coerceIn(0f, 1f)
                speedFactor = minOf(speedFactor, slow)
              }
              maxDistAllowed = minOf(maxDistAllowed, holdDist)
            }
          }

          val dxToOther = otherSample.pos.x - curSample.pos.x
          val dyToOther = otherSample.pos.y - curSample.pos.y
          val aheadProj = dxToOther * curFwdX + dyToOther * curFwdY
          val otherIsAhead = aheadProj > dv.lengthInCells * path.cellPx * 0.14f

          val candSample = path.sampleAtDist(maxDistAllowed)
          val candGap =
            busCapsuleSurfaceGap(
              posA = candSample.pos,
              angleDegA = candSample.angleDeg,
              lenCellsA = dv.lengthInCells,
              widCellsA = dv.widthInCells,
              posB = otherSample.pos,
              angleDegB = otherSample.angleDeg,
              lenCellsB = other.lengthInCells,
              widCellsB = other.widthInCells,
              cellPx = path.cellPx,
            )
          val hardGap = if (otherIsAhead) 7f else 3f
          val softGap = hardGap + 18f
          if (candGap < softGap && (otherIsAhead || candGap < 2f)) {
            val curGap =
              busCapsuleSurfaceGap(
                posA = curSample.pos,
                angleDegA = curSample.angleDeg,
                lenCellsA = dv.lengthInCells,
                widCellsA = dv.widthInCells,
                posB = otherSample.pos,
                angleDegB = otherSample.angleDeg,
                lenCellsB = other.lengthInCells,
                widCellsB = other.widthInCells,
                cellPx = path.cellPx,
              )
            val movingCloser = candGap < curGap - 0.01f
            if (!otherIsAhead && !movingCloser) continue

            if (curGap <= hardGap) {
              if (movingCloser || (otherIsAhead && candGap <= curGap + 0.1f)) {
                maxDistAllowed = curDist
                speedFactor = 0f
              }
            } else {
              val slow = ((curGap - hardGap) / (softGap - hardGap)).coerceIn(0f, 1f)
              speedFactor = minOf(speedFactor, slow)
              if (candGap < hardGap) {
                var lo = curDist
                var hi = maxDistAllowed
                repeat(6) {
                  val mid = (lo + hi) * 0.5f
                  val ms = path.sampleAtDist(mid)
                  val g =
                    busCapsuleSurfaceGap(
                      posA = ms.pos,
                      angleDegA = ms.angleDeg,
                      lenCellsA = dv.lengthInCells,
                      widCellsA = dv.widthInCells,
                      posB = otherSample.pos,
                      angleDegB = otherSample.angleDeg,
                      lenCellsB = other.lengthInCells,
                      widCellsB = other.widthInCells,
                      cellPx = path.cellPx,
                    )
                  if (g >= hardGap) lo = mid else hi = mid
                }
                maxDistAllowed = minOf(maxDistAllowed, lo)
              }
            }
          }
        }

        val pScaled = (p0 + rawStep * speedFactor).coerceIn(p0, pWant)
        val scaledDist = exitEase(pScaled) * path.totalLenPx
        val finalP =
          if (scaledDist <= maxDistAllowed + 1e-3f) {
            pScaled
          } else {
            var lo = p0
            var hi = pScaled
            repeat(7) {
              val mid = (lo + hi) * 0.5f
              if (exitEase(mid) * path.totalLenPx <= maxDistAllowed) lo = mid else hi = mid
            }
            lo
          }

        dv =
          if (finalP >= 0.999f) {
            dv.copy(
              animProgress = 1f,
              stage = VehicleStage.PARKED,
              bounceTimer = 0.24f,
              roofOpenProgress = 0f,
            )
          } else {
            dv.copy(animProgress = finalP, roofOpenProgress = 0f)
          }
        vehicles[idx] = dv
        if (dv.stage == VehicleStage.DRIVING_TO_SLOT) {
          updatedSamples[dv.id] = path.sampleAtFraction(exitEase(finalP))
        }
      }
    }

    // 1c. Update VIP Helicopter airlift state machine
    var heli = state.vipHelicopter
    if (heli != null) {
      val nextRotorTimer = heli.rotorTimerSec + dt
      heli =
        when (heli.phase) {
          VipHeliPhase.APPROACHING_BUS -> {
            val p = heli.phaseProgress + dt / 0.55f
            if (p >= 1f) {
              heli.copy(phase = VipHeliPhase.HOVER_GRABBING, phaseProgress = 0f, rotorTimerSec = nextRotorTimer)
            } else {
              heli.copy(phaseProgress = p, rotorTimerSec = nextRotorTimer)
            }
          }
          VipHeliPhase.HOVER_GRABBING -> {
            val p = heli.phaseProgress + dt / 0.34f
            if (p >= 1f) {
              heli.copy(phase = VipHeliPhase.CARRYING_TO_VIP, phaseProgress = 0f, rotorTimerSec = nextRotorTimer)
            } else {
              heli.copy(phaseProgress = p, rotorTimerSec = nextRotorTimer)
            }
          }
          VipHeliPhase.CARRYING_TO_VIP -> {
            val p = heli.phaseProgress + dt / 0.90f
            val vIdx = vehicles.indexOfFirst { it.id == heli.targetVehicleId }
            if (p >= 1f) {
              if (vIdx >= 0) {
                val bus = vehicles[vIdx]
                vehicles[vIdx] =
                  bus.copy(
                    stage = VehicleStage.PARKED,
                    slotIndex = heli.targetSlotIndex,
                    animProgress = 1f,
                    roofOpenProgress = 1f,
                    bounceTimer = 0.28f,
                    squashFactor = 1f,
                  )
                if (heli.targetSlotIndex in slots.indices) {
                  slots[heli.targetSlotIndex] =
                    slots[heli.targetSlotIndex].copy(unlocked = true, occupantVehicleId = bus.id)
                }
                val needed = (bus.capacity - bus.reservedCount).coerceAtLeast(0)
                if (needed > 0) {
                  activeBoardStreams.add(
                    ActiveBoardStream(
                      targetVehicleId = bus.id,
                      targetSlotIndex = heli.targetSlotIndex,
                      color = bus.color,
                      remainingToLaunch = needed,
                      cooldownSec = 0f,
                      centerRingOnly = true,
                    )
                  )
                }
              }
              soundEngine.playUnlock()
              val slotXNorm = slotNormalizedX(heli.targetSlotIndex, slots.size)
              spawnConfettiBurst(particles, slotXNorm, 0.354f, count = 12)
              heli.copy(phase = VipHeliPhase.FLYING_AWAY, phaseProgress = 0f, rotorTimerSec = nextRotorTimer)
            } else {
              if (vIdx >= 0) {
                vehicles[vIdx] = vehicles[vIdx].copy(animProgress = p, roofOpenProgress = 0f)
              }
              heli.copy(phaseProgress = p, rotorTimerSec = nextRotorTimer)
            }
          }
          VipHeliPhase.FLYING_AWAY -> {
            val p = heli.phaseProgress + dt / 0.50f
            if (p >= 1f) {
              soundEngine.stopHelicopterSound()
              null
            } else {
              heli.copy(phaseProgress = p, rotorTimerSec = nextRotorTimer)
            }
          }
        }
    }

    // 2. Spawn queued vehicles from tunnels when exit cell is clear
    val lotBlockers =
      vehicles.mapNotNull {
        when (it.stage) {
          VehicleStage.IN_LOT, VehicleStage.SPAWNING_FROM_TUNNEL -> it
          VehicleStage.SHUFFLING -> it.copy(x = it.targetX, y = it.targetY)
          else -> null
        }
      }
    for (tIdx in tunnels.indices) {
      val tunnel = tunnels[tIdx]
      if (tunnel.queue.isEmpty()) continue
      val nextSpec = tunnel.queue.first()
      val length = vehicleLengthForCapacity(nextSpec.capacity)
      val spawnTargetX =
        if (tunnel.side == TunnelSide.LEFT) length * 0.5f + 0.12f
        else state.gridCols - length * 0.5f - 0.12f
      val spawnY = tunnel.row + 0.5f
      val dummy =
        VehicleEntity(
          id = -1,
          color = nextSpec.color,
          direction = nextSpec.direction,
          capacity = nextSpec.capacity,
          x = spawnTargetX,
          y = spawnY,
        )
      val box = CollisionEngine.boxForVehicle(dummy)
      val blocked = lotBlockers.any { CollisionEngine.overlaps(box, CollisionEngine.boxForVehicle(it)) }
      if (!blocked) {
        val startX = if (tunnel.side == TunnelSide.LEFT) -1.0f else state.gridCols + 1.0f
        val spawnedVehicle =
          dummy.copy(
            id = nextEntityId++,
            x = startX,
            y = spawnY,
            startX = startX,
            startY = spawnY,
            targetX = spawnTargetX,
            targetY = spawnY,
            stage = VehicleStage.SPAWNING_FROM_TUNNEL,
            animProgress = 0f,
          )
        vehicles.add(spawnedVehicle)
        tunnels[tIdx] = tunnel.copy(queue = tunnel.queue.drop(1))
      }
    }

    // 3. Advance conveyor passengers cleanly BY ROW (all 4 columns in a row stay strictly abreast)
    val geom = laneGeometry
    val rowStep = geom.rowSpacingDp
    val maxRingRows = (geom.ringLenDp / rowStep).toInt().coerceAtLeast(12)
    val effectiveConveyorSpeed =
      if (state.isSpeedBoosted) conveyorSpeedDpPerSec * 3.0f else conveyorSpeedDpPerSec
    val moveStep = effectiveConveyorSpeed * dt

    if (!introRingFillComplete) {
      introElapsedSec += dt
      val rawP =
        ((introElapsedSec - INTRO_INITIAL_PAUSE_SEC) / (INTRO_TOTAL_SEC - INTRO_INITIAL_PAUSE_SEC))
          .coerceIn(0f, 1f)
      val easedP = rawP * rawP * (3f - 2f * rawP)
      val specByRow = introRowSpecs.associateBy { it.rowGroupId }

      if (introElapsedSec >= INTRO_TOTAL_SEC) {
        introRingFillComplete = true
        // Snap to exact final resting positions and enable normal walking animation on ring
        for (idx in passengers.indices) {
          val p = passengers[idx]
          val spec = specByRow[p.rowGroupId]
          if (spec != null) {
            passengers[idx] =
              p.copy(
                segment = spec.targetFinalSegment,
                distDp = spec.targetFinalDistDp,
                branch = spec.branch,
                isWalking = (spec.targetFinalSegment == ConveyorSegment.RING),
              )
          }
        }
      } else {
        val walking = rawP > 0f
        for (idx in passengers.indices) {
          val p = passengers[idx]
          val spec = specByRow[p.rowGroupId]
          if (spec != null) {
            val (seg, dist) = computeRowSegmentAndDist(spec, easedP, geom, introCommonSlideDist)
            passengers[idx] =
              p.copy(
                segment = seg,
                distDp = dist,
                branch = spec.branch,
                isWalking = walking,
              )
          }
        }
      }
    } else {
      // 3a. Advance circular RING rows as synchronized 4-column rows
    val ringByRow = LinkedHashMap<Int, MutableList<Int>>()
    for (idx in passengers.indices) {
      if (passengers[idx].segment == ConveyorSegment.RING) {
        ringByRow.getOrPut(passengers[idx].rowGroupId) { mutableListOf() }.add(idx)
      }
    }
    if (ringByRow.isNotEmpty()) {
      val sortedRows =
        ringByRow.entries
          .map { (rowId, idxs) ->
            rowId to geom.wrapRing(passengers[idxs.first()].distDp) to idxs
          }
          .sortedBy { it.first.second }

      var maxGap = -1f
      var headPosInSorted = 0
      if (sortedRows.size >= 2) {
        for (k in sortedRows.indices) {
          val curDist = sortedRows[k].first.second
          val nextDist = sortedRows[(k + 1) % sortedRows.size].first.second
          val gap = geom.forwardRingDistance(curDist, nextDist)
          if (gap > maxGap) {
            maxGap = gap
            headPosInSorted = k
          }
        }
      }

      var prevRowMovedDist = 0f
      for (step in sortedRows.indices) {
        val posInSorted = (headPosInSorted - step + sortedRows.size) % sortedRows.size
        val (_, curRowDist) = sortedRows[posInSorted].first
        val rowIndices = sortedRows[posInSorted].second
        var nextDist = geom.wrapRing(curRowDist + moveStep)
        if (step > 0) {
          val gapAhead = geom.forwardRingDistance(nextDist, prevRowMovedDist)
          if (gapAhead > rowStep * 1.01f && gapAhead < geom.ringLenDp * 0.55f) {
            val extra = ((gapAhead - rowStep) * 14.0f * dt).coerceAtMost(moveStep * 3.8f)
            nextDist = geom.wrapRing(nextDist + extra)
          }
          val postGap = geom.forwardRingDistance(nextDist, prevRowMovedDist)
          if (postGap < rowStep * 0.99f) {
            nextDist = geom.wrapRing(prevRowMovedDist - rowStep)
          }
        }
        for (idx in rowIndices) {
          passengers[idx] = passengers[idx].copy(distDp = nextDist, isWalking = true)
        }
        prevRowMovedDist = nextDist
      }
    }

    // 3b. Hold feeder arms cleanly outside ring curbs until room opens on the ring; drain LEFT_ARM before RIGHT_ARM on all levels
    var currentRingRowCount = ringByRow.size
    val leftArmHasRows = passengers.any { it.segment == ConveyorSegment.LEFT_ARM }

    fun advanceArm(seg: ConveyorSegment, armLen: Float, entryRingDist: Float, allowRingEntry: Boolean, allowAdvance: Boolean): Boolean {
      val armByRow = LinkedHashMap<Int, MutableList<Int>>()
      for (idx in passengers.indices) {
        if (passengers[idx].segment == seg) {
          armByRow.getOrPut(passengers[idx].rowGroupId) { mutableListOf() }.add(idx)
        }
      }
      if (armByRow.isEmpty()) return false

      val sortedArmRows =
        armByRow.entries
          .map { (rowId, idxs) ->
            Triple(rowId, passengers[idxs.first()].distDp, idxs)
          }
          .sortedByDescending { it.second }

      val holdStopDist = (armLen - geom.armHoldStopOffsetDp).coerceAtLeast(0f)
      val transitDist = (armLen - holdStopDist).coerceAtLeast(1f)
      if (!allowAdvance) {
        // Freeze this arm completely in idle standing pose until LEFT_ARM is finished
        for ((_, _, rowIndices) in sortedArmRows) {
          for (idx in rowIndices) {
            if (passengers[idx].isWalking) {
              passengers[idx] = passengers[idx].copy(isWalking = false)
            }
          }
        }
        return false
      }

      var enteredRing = false
      val entrySpeedMult = 4.5f
      var crossingCount = sortedArmRows.count { it.second > holdStopDist + 0.05f }
      var blockerDistOnArm = Float.MAX_VALUE
      for (rank in sortedArmRows.indices) {
        val (_, curDist, rowIndices) = sortedArmRows[rank]
        val alreadyCrossing = curDist > holdStopDist + 0.05f
        val stepMultiplier = if (alreadyCrossing) entrySpeedMult else 1.0f
        var candidate = curDist + moveStep * stepMultiplier
        if (!alreadyCrossing && blockerDistOnArm < Float.MAX_VALUE) {
          val maxTarget = min(blockerDistOnArm - rowStep, holdStopDist)
          val gapAheadArm = (maxTarget - candidate).coerceAtLeast(0f)
          if (gapAheadArm > 0.02f) {
            candidate += (gapAheadArm * 12.0f * dt).coerceAtMost(moveStep * 3.5f)
          }
        }

        var allowedPastHold = alreadyCrossing
        if (candidate > holdStopDist) {
          if (alreadyCrossing) {
            if (candidate >= armLen) {
              if (currentRingRowCount < maxRingRows) {
                val ringStart = geom.wrapRing(entryRingDist + (candidate - armLen))
                for (idx in rowIndices) {
                  passengers[idx] = passengers[idx].copy(segment = ConveyorSegment.RING, distDp = ringStart, isWalking = true)
                }
                currentRingRowCount++
                crossingCount = (crossingCount - 1).coerceAtLeast(0)
                enteredRing = true
                blockerDistOnArm = armLen + (candidate - armLen)
                continue
              } else {
                // Ring became full while crossing; hold cleanly outside ring curb
                candidate = holdStopDist
                allowedPastHold = false
              }
            }
          } else {
            val canEnterByCapacity = allowRingEntry && (currentRingRowCount + crossingCount) < maxRingRows
            val ringDriftDuringEntry = transitDist / entrySpeedMult
            val ringClear =
              canEnterByCapacity &&
                passengers.none { other ->
                  if (other.segment != ConveyorSegment.RING) return@none false
                  val curBehind = geom.forwardRingDistance(other.distDp, entryRingDist)
                  val arrivalDist = geom.wrapRing(other.distDp + ringDriftDuringEntry)
                  val arrBehind = geom.forwardRingDistance(arrivalDist, entryRingDist)
                  val arrAhead = geom.forwardRingDistance(entryRingDist, arrivalDist)
                  curBehind < rowStep * 0.96f || arrBehind < rowStep * 0.96f || arrAhead < rowStep * 0.96f
                }
            val spacingFromCrossingOk = blockerDistOnArm == Float.MAX_VALUE || (blockerDistOnArm - holdStopDist) >= rowStep * 0.96f
            if (ringClear && spacingFromCrossingOk) {
              candidate = holdStopDist + moveStep * entrySpeedMult
              allowedPastHold = true
              crossingCount++
              if (candidate >= armLen) {
                val ringStart = geom.wrapRing(entryRingDist + (candidate - armLen))
                for (idx in rowIndices) {
                  passengers[idx] = passengers[idx].copy(segment = ConveyorSegment.RING, distDp = ringStart, isWalking = true)
                }
                currentRingRowCount++
                crossingCount = (crossingCount - 1).coerceAtLeast(0)
                enteredRing = true
                blockerDistOnArm = armLen + (candidate - armLen)
                continue
              }
            } else {
              candidate = holdStopDist
              allowedPastHold = false
            }
          }
        }

        val maxAllowed =
          if (allowedPastHold) blockerDistOnArm - rowStep
          else min(blockerDistOnArm - rowStep, holdStopDist)
        val clamped = min(candidate, maxAllowed)
        val moved = abs(clamped - curDist) > 0.001f && clamped > curDist + 0.001f
        for (idx in rowIndices) {
          passengers[idx] = passengers[idx].copy(distDp = clamped, isWalking = moved)
        }
        blockerDistOnArm = clamped
      }
      return enteredRing
    }

    // On ALL levels: drain LEFT_ARM 100% into the ring first; RIGHT_ARM stands still in queue until LEFT_ARM is empty.
    advanceArm(
      seg = ConveyorSegment.LEFT_ARM,
      armLen = geom.leftArmLenDp,
      entryRingDist = geom.leftEntryRingDistDp,
      allowRingEntry = true,
      allowAdvance = true,
    )
    advanceArm(
      seg = ConveyorSegment.RIGHT_ARM,
      armLen = geom.rightArmLenDp,
      entryRingDist = geom.rightEntryRingDistDp,
      allowRingEntry = !leftArmHasRows,
      allowAdvance = !leftArmHasRows,
    )

    // 4. Orderly 4-by-4 whole-row boarding inside the front boarding gate (never splits a matching 4-row)
    val gateRows =
      passengers
        .withIndex()
        .mapNotNull { indexed ->
          val offset = geom.signedGateOffsetDp(indexed.value.segment, indexed.value.distDp) ?: return@mapNotNull null
          Triple(indexed.index, indexed.value, offset)
        }
        .groupBy { it.second.rowGroupId }
        .values
        .map { group ->
          val sortedMembers = group.sortedBy { it.second.colInRow }
          val gateOffset = sortedMembers.first().third
          sortedMembers to gateOffset
        }
        .sortedByDescending { it.second }

    val removedIndices = mutableListOf<Int>()
    val busesUsedThisFrame = mutableSetOf<Int>()
    for ((rowMembers, _) in gateRows) {
      val rowColor = rowMembers.first().second.color
      val uniformRow = rowMembers.all { it.second.color == rowColor }
      if (uniformRow) {
        val matchingBusIndices =
          vehicles
            .withIndex()
            .filter { (_, v) ->
              v.stage == VehicleStage.PARKED &&
                v.roofOpenProgress >= 0.14f &&
                v.color == rowColor &&
                v.reservedCount < v.capacity &&
                (perBusBoardingCooldown[v.id] ?: 0f) <= 0f &&
                activeBoardStreams.none { it.targetVehicleId == v.id }
            }
            .sortedBy { (_, v) -> v.slotIndex }
            .map { it.index }

        val totalSeatsAvail = matchingBusIndices.sumOf { vehicles[it].capacity - vehicles[it].reservedCount }
        if (totalSeatsAvail <= 0) continue

        // Board the whole 4-wide row together when seats allow (never leave 1-2 stragglers on a full row)
        val boardCount = minOf(rowMembers.size, totalSeatsAvail)
        if (boardCount < rowMembers.size && totalSeatsAvail < rowMembers.size) {
          // Partial last-seat fill only if the final matching bus only needed < 4 seats
          for (mIdx in 0 until boardCount) {
            val (passIdx, candidate, _) = rowMembers[mIdx]
            val targetBusIdx =
              matchingBusIndices.firstOrNull { vehicles[it].reservedCount < vehicles[it].capacity } ?: break
            val bus = vehicles[targetBusIdx]
            vehicles[targetBusIdx] = bus.copy(reservedCount = bus.reservedCount + 1)
            busesUsedThisFrame.add(bus.id)
            removedIndices.add(passIdx)

            val (_, posDp) = geom.passengerCoords(candidate.segment, candidate.distDp, candidate.colInRow)
            jumps.add(
              JumpingPassenger(
                id = nextEntityId++,
                color = candidate.color,
                targetVehicleId = bus.id,
                targetSlotIndex = bus.slotIndex,
                startNormX = (posDp.first / geom.widthDp).coerceIn(0.05f, 0.95f),
                startNormY = (posDp.second / geom.heightDp).coerceIn(0.05f, 0.44f),
                progress = 0f,
                speed = 1f / (0.16f + mIdx * 0.022f),
              )
            )
            loseGraceTimer = 0f
          }
        } else {
          for ((mIdx, triple) in rowMembers.withIndex()) {
            val (passIdx, candidate, _) = triple
            val targetBusIdx =
              matchingBusIndices.firstOrNull { vehicles[it].reservedCount < vehicles[it].capacity } ?: break
            val bus = vehicles[targetBusIdx]
            vehicles[targetBusIdx] = bus.copy(reservedCount = bus.reservedCount + 1)
            busesUsedThisFrame.add(bus.id)
            removedIndices.add(passIdx)

            val (_, posDp) = geom.passengerCoords(candidate.segment, candidate.distDp, candidate.colInRow)
            jumps.add(
              JumpingPassenger(
                id = nextEntityId++,
                color = candidate.color,
                targetVehicleId = bus.id,
                targetSlotIndex = bus.slotIndex,
                startNormX = (posDp.first / geom.widthDp).coerceIn(0.05f, 0.95f),
                startNormY = (posDp.second / geom.heightDp).coerceIn(0.05f, 0.44f),
                progress = 0f,
                speed = 1f / (0.16f + mIdx * 0.022f),
              )
            )
            loseGraceTimer = 0f
          }
        }
      } else {
        for ((mIdx, triple) in rowMembers.withIndex()) {
          val (passIdx, candidate, _) = triple
          val matchingBusIdx =
            vehicles
              .withIndex()
              .filter { (_, v) ->
                v.stage == VehicleStage.PARKED &&
                  v.roofOpenProgress >= 0.14f &&
                  v.color == candidate.color &&
                  v.reservedCount < v.capacity &&
                  (perBusBoardingCooldown[v.id] ?: 0f) <= 0f &&
                  activeBoardStreams.none { it.targetVehicleId == v.id }
              }
              .minByOrNull { (_, v) -> v.slotIndex }
              ?.index
          if (matchingBusIdx != null) {
            val bus = vehicles[matchingBusIdx]
            vehicles[matchingBusIdx] = bus.copy(reservedCount = bus.reservedCount + 1)
            busesUsedThisFrame.add(bus.id)
            removedIndices.add(passIdx)

            val (_, posDp) = geom.passengerCoords(candidate.segment, candidate.distDp, candidate.colInRow)
            jumps.add(
              JumpingPassenger(
                id = nextEntityId++,
                color = candidate.color,
                targetVehicleId = bus.id,
                targetSlotIndex = bus.slotIndex,
                startNormX = (posDp.first / geom.widthDp).coerceIn(0.05f, 0.95f),
                startNormY = (posDp.second / geom.heightDp).coerceIn(0.05f, 0.44f),
                progress = 0f,
                speed = 1f / (0.16f + mIdx * 0.022f),
              )
            )
            loseGraceTimer = 0f
          }
        }
      }
    }
    for (busId in busesUsedThisFrame) {
      perBusBoardingCooldown[busId] = 0.08f
    }
    if (removedIndices.isNotEmpty()) {
      val removeSet = removedIndices.toHashSet()
      passengers = passengers.filterIndexed { index, _ -> index !in removeSet }.toMutableList()
      for (k in passengers.indices) {
        passengers[k] = passengers[k].copy(queueIndex = k)
      }
    }

    // 4b. Stream matching-color passengers one-by-one from the round track into active Board-booster buses
    if (activeBoardStreams.isNotEmpty()) {
      var anyRemovedByStream = false
      val streamIter = activeBoardStreams.iterator()
      while (streamIter.hasNext()) {
        val stream = streamIter.next()
        val vIdx = vehicles.indexOfFirst { it.id == stream.targetVehicleId }
        if (vIdx < 0) {
          streamIter.remove()
          continue
        }
        val bus = vehicles[vIdx]
        if (bus.stage != VehicleStage.PARKED || bus.reservedCount >= bus.capacity || stream.remainingToLaunch <= 0) {
          streamIter.remove()
          continue
        }
        stream.cooldownSec -= dt
        if (stream.cooldownSec <= 0f) {
          val matchEntry =
            if (stream.centerRingOnly) {
              passengers
                .withIndex()
                .filter { it.value.color == stream.color && it.value.segment == ConveyorSegment.RING }
                .minWithOrNull(
                  compareBy<IndexedValue<ConveyorPassenger>>(
                    { geom.forwardRingDistance(geom.wrapRing(it.value.distDp), geom.boardingGateCenterDp) },
                    { it.value.colInRow },
                    { it.value.queueIndex },
                  )
                )
            } else {
              passengers
                .withIndex()
                .filter { it.value.color == stream.color }
                .minWithOrNull(
                  compareBy<IndexedValue<ConveyorPassenger>>(
                    {
                      when (it.value.segment) {
                        ConveyorSegment.RING -> 0
                        ConveyorSegment.LEFT_ARM -> 1
                        ConveyorSegment.RIGHT_ARM -> 2
                      }
                    },
                    { it.value.queueIndex },
                  )
                )
            }
          if (matchEntry == null) {
            streamIter.remove()
          } else {
            val (passIdx, candidate) = matchEntry
            passengers.removeAt(passIdx)
            anyRemovedByStream = true
            vehicles[vIdx] = bus.copy(reservedCount = bus.reservedCount + 1)
            val (_, posDp) = geom.passengerCoords(candidate.segment, candidate.distDp, candidate.colInRow)
            jumps.add(
              JumpingPassenger(
                id = nextEntityId++,
                color = candidate.color,
                targetVehicleId = bus.id,
                targetSlotIndex = bus.slotIndex,
                startNormX = (posDp.first / geom.widthDp).coerceIn(0.03f, 0.97f),
                startNormY = (posDp.second / geom.heightDp).coerceIn(0.02f, 0.44f),
                progress = 0f,
                speed = 1f / 0.24f,
              )
            )
            stream.remainingToLaunch -= 1
            stream.cooldownSec = 0.060f
            loseGraceTimer = 0f
            if (stream.remainingToLaunch <= 0) {
              streamIter.remove()
            }
          }
        }
      }
      if (anyRemovedByStream) {
        for (k in passengers.indices) {
          passengers[k] = passengers[k].copy(queueIndex = k)
        }
      }
    }
    }

    // 5. Update jumping passengers (0.30s arc to bus roof)
    val finishedJumps = mutableListOf<JumpingPassenger>()
    for (i in jumps.indices) {
      val j = jumps[i]
      val nextP = j.progress + dt * j.speed
      if (nextP >= 1f) {
        finishedJumps.add(j)
      } else {
        jumps[i] = j.copy(progress = nextP)
      }
    }
    if (finishedJumps.isNotEmpty()) {
      jumps.removeAll(finishedJumps)
      for (j in finishedJumps) {
        val vIdx = vehicles.indexOfFirst { it.id == j.targetVehicleId }
        if (vIdx >= 0) {
          val bus = vehicles[vIdx]
          if (bus.stage == VehicleStage.DEPARTING_FULL) continue
          val newBoarded = (bus.boardedCount + 1).coerceAtMost(bus.capacity)
          boardedTotal++
          soundEngine.playPop(comboCounter)
          comboCounter = (comboCounter + 1).coerceAtMost(9)
          comboResetTimer = 0.8f

          val slotXNorm = slotNormalizedX(j.targetSlotIndex, slots.size)
          // Tiny roof pop sparkle on every passenger entry
          repeat(3) {
            particles.add(
              Particle(
                id = nextEntityId++,
                x = slotXNorm + (Random.nextFloat() - 0.5f) * 0.025f,
                y = 0.332f,
                vx = (Random.nextFloat() - 0.5f) * 0.14f,
                vy = -0.08f - Random.nextFloat() * 0.10f,
                color = Color.White,
                sizeDp = 5f,
                life = 0.24f,
                maxLife = 0.24f,
              )
            )
          }

          if (newBoarded >= bus.capacity) {
            soundEngine.playDing()
            val sIdx = bus.slotIndex
            if (sIdx in slots.indices && slots[sIdx].occupantVehicleId == bus.id) {
              val s = slots[sIdx]
              slots[sIdx] =
                if (s.kind == SlotKind.VIP) s.copy(unlocked = false, occupantVehicleId = null)
                else s.copy(occupantVehicleId = null)
            }
            vehicles[vIdx] =
              bus.copy(
                boardedCount = newBoarded,
                stage = VehicleStage.DEPARTING_FULL,
                animProgress = 0f,
                roofOpenProgress = 1f,
              )
            floats.add(
              FloatingText(
                id = nextEntityId++,
                x = slotXNorm,
                y = 0.315f,
                text = "FULL!",
                color = GoldCoin,
                life = 0.9f,
                maxLife = 0.9f,
              )
            )
            spawnSmokeCloud(particles, slotXNorm, 0.359f, count = 10)
            spawnConfettiBurst(particles, slotXNorm, 0.352f, count = 18)
          } else {
            vehicles[vIdx] = bus.copy(boardedCount = newBoarded, bounceTimer = 0.18f)
          }
        }
      }
    }

    // 6. Update particles and floating text
    val aliveParticles = mutableListOf<Particle>()
    for (p in particles) {
      val nl = p.life - dt
      if (nl > 0f) {
        if (p.isSmokePuff) {
          val drag = (1f - 2.6f * dt).coerceAtLeast(0.75f)
          aliveParticles.add(
            p.copy(
              x = p.x + p.vx * dt,
              y = p.y + p.vy * dt,
              vx = p.vx * drag,
              vy = p.vy * drag - 0.12f * dt,
              life = nl,
            )
          )
        } else {
          aliveParticles.add(
            p.copy(
              x = p.x + p.vx * dt,
              y = p.y + p.vy * dt,
              vy = p.vy + 0.55f * dt,
              life = nl,
            )
          )
        }
      }
    }
    particles = aliveParticles

    val aliveFloats = mutableListOf<FloatingText>()
    for (f in floats) {
      val nl = f.life - dt
      if (nl > 0f) {
        aliveFloats.add(f.copy(y = f.y - 0.12f * dt, life = nl))
      }
    }
    floats = aliveFloats

    val stillShuffling = vehicles.any { it.stage == VehicleStage.SHUFFLING }

    // Reveal any '?' mystery buses whose forward path became clear (e.g. after shuffle or tunnel settle)
    if (!stillShuffling && vehicles.any { it.stage == VehicleStage.IN_LOT && it.isMystery }) {
      if (revealClearMysteryVehicles(vehicles, particles, state.gridCols, state.gridRows, state.isOrthographicLot)) {
        soundEngine.playUnlock()
      }
    }

    // Update tutorial hint vehicle if cleared
    if (state.isTutorial && !stillShuffling) {
      val stillInLot =
        vehicles.any {
          it.id == tutorialId && (it.stage == VehicleStage.IN_LOT || it.stage == VehicleStage.INTRO_SLIDING)
        }
      if (!stillInLot) {
        tutorialId = CollisionEngine.firstUnblockedVehicleId(vehicles, state.gridCols, state.gridRows)
      }
    }

    // 7. Check Win & Lose conditions
    var nextOutcome = GameOutcome.PLAYING
    var starsEarned = state.starsEarned

    val allDone =
      passengers.isEmpty() &&
        jumps.isEmpty() &&
        heli == null &&
        vehicles.none {
          it.stage == VehicleStage.INTRO_SLIDING ||
            it.stage == VehicleStage.IN_LOT ||
            it.stage == VehicleStage.SHUFFLING ||
            it.stage == VehicleStage.SPAWNING_FROM_TUNNEL ||
            it.stage == VehicleStage.VIP_AIRLIFT ||
            it.stage == VehicleStage.EXITING_LOT ||
            it.stage == VehicleStage.DRIVING_TO_SLOT ||
            it.stage == VehicleStage.PARKED ||
            it.stage == VehicleStage.DEPARTING_FULL
        }

    if (allDone) {
      nextOutcome = GameOutcome.WON
      starsEarned =
        when {
          !state.usedRevive && state.bumpsCount <= 2 -> 3
          !state.usedRevive -> 2
          else -> 1
        }
      soundEngine.playWin()
      soundEngine.playApplause()
      spawnConfettiBurst(particles, 0.3f, 0.35f, 24)
      spawnConfettiBurst(particles, 0.7f, 0.35f, 24)
      viewModelScope.launch {
        prefsRepo.adjustCoins(50)
        if (state.levelNumber >= _progress.value.currentLevel) {
          prefsRepo.saveCurrentLevel(state.levelNumber + 1)
        }
      }
    } else {
      val anyTransit =
        jumps.isNotEmpty() ||
          heli != null ||
          vehicles.any {
            it.stage == VehicleStage.SHUFFLING ||
              it.stage == VehicleStage.VIP_AIRLIFT ||
              it.stage == VehicleStage.EXITING_LOT ||
              it.stage == VehicleStage.DRIVING_TO_SLOT ||
              it.stage == VehicleStage.DEPARTING_FULL
          }
      val anyFreeSlot = slots.any { it.unlocked && it.occupantVehicleId == null }

      if (activeBoardStreams.isEmpty() && !anyTransit && !anyFreeSlot && passengers.isNotEmpty()) {
        val parkedColors =
          vehicles
            .filter { it.stage == VehicleStage.PARKED && it.reservedCount < it.capacity }
            .map { it.color }
            .toSet()
        // Any passenger on the ring can circulate past the boarding zone; arm passengers can only enter if ring advances
        val ringHasMatching =
          passengers.any { it.segment == ConveyorSegment.RING && it.color in parkedColors }
        if (!ringHasMatching) {
          // If ring has open capacity and the next reachable feeder rows match parked buses, keep playing
          val ringRowCountNow =
            passengers.asSequence().filter { it.segment == ConveyorSegment.RING }.map { it.rowGroupId }.distinct().count()
          val availableRingSlots = (maxRingRows - ringRowCountNow).coerceAtLeast(0)
          val reachableArmRows =
            (passengers.asSequence()
              .filter { it.segment == ConveyorSegment.LEFT_ARM }
              .sortedByDescending { it.distDp }
              .map { it.rowGroupId }
              .distinct() +
              passengers.asSequence()
                .filter { it.segment == ConveyorSegment.RIGHT_ARM }
                .sortedByDescending { it.distDp }
                .map { it.rowGroupId }
                .distinct())
              .take(availableRingSlots)
              .toHashSet()
          val canArmReach =
            reachableArmRows.isNotEmpty() &&
              passengers.any { it.rowGroupId in reachableArmRows && it.color in parkedColors }
          if (!canArmReach) {
            if (!introRingFillComplete) {
              loseGraceTimer = 0f
            } else {
              loseGraceTimer += dt
              if (loseGraceTimer >= 0.65f) {
                nextOutcome = GameOutcome.LOST
                soundEngine.playLose()
              }
            }
          } else {
            loseGraceTimer = 0f
          }
        } else {
          loseGraceTimer = 0f
        }
      } else {
        loseGraceTimer = 0f
      }
    }

    _uiState.update {
      it.copy(
        vehicles = vehicles,
        tunnels = tunnels,
        slots = slots,
        passengers = passengers,
        jumpingPassengers = jumps,
        particles = particles,
        floatingTexts = floats,
        boardedPassengersTotal = boardedTotal,
        conveyorOffsetPx = (it.conveyorOffsetPx + effectiveConveyorSpeed * dt) % 12000f,
        outcome = nextOutcome,
        isSpeedBoosted = if (nextOutcome == GameOutcome.PLAYING) it.isSpeedBoosted else false,
        starsEarned = starsEarned,
        tutorialVehicleId = tutorialId,
        statusBannerText = if (statusBannerTimer > 0f) it.statusBannerText else null,
        isShuffling = stillShuffling,
        vipHelicopter = heli,
      )
    }
  }

  fun cancelVipSelection() {
    if (_uiState.value.isVipSelectionActive) {
      statusBannerTimer = 0f
      _uiState.update { it.copy(isVipSelectionActive = false, statusBannerText = null) }
    }
  }

  fun onLotTap(gridX: Float, gridY: Float) {
    val state = _uiState.value
    if (state.outcome != GameOutcome.PLAYING || state.isShuffling) return

    val tapped =
      state.vehicles.firstOrNull { v ->
        v.stage == VehicleStage.IN_LOT && CollisionEngine.pointHitsVehicle(gridX, gridY, v)
      }

    if (state.isVipSelectionActive) {
      if (tapped == null) {
        statusBannerTimer = 2.0f
        _uiState.update { it.copy(statusBannerText = "Tap any bus for VIP Helicopter!") }
        return
      }
      val vipSlotIdx = 0
      val vipSlot = state.slots.getOrNull(vipSlotIdx)
      if (state.vipHelicopter != null || (vipSlot != null && vipSlot.occupantVehicleId != null)) {
        soundEngine.playBonk()
        statusBannerTimer = 1.5f
        _uiState.update {
          it.copy(
            isVipSelectionActive = false,
            statusBannerText = "VIP stand is occupied!",
          )
        }
        return
      }
      val updatedSlots = state.slots.toMutableList()
      if (vipSlotIdx in updatedSlots.indices) {
        updatedSlots[vipSlotIdx] = updatedSlots[vipSlotIdx].copy(unlocked = true, occupantVehicleId = tapped.id)
      }
      val updatedVehicles =
        state.vehicles
          .map { v ->
            if (v.id == tapped.id) {
              v.copy(
                stage = VehicleStage.VIP_AIRLIFT,
                slotIndex = vipSlotIdx,
                startX = v.x,
                startY = v.y,
                targetX = v.x,
                targetY = v.y,
                animProgress = 0f,
                isMystery = false,
                bumpOffset = 0f,
                bumpMaxDist = 0f,
                shakePhase = 0f,
                flashRedTimer = 0f,
              )
            } else {
              v
            }
          }
          .toMutableList()

      val newParticles = state.particles.toMutableList()
      val (normX, normY) =
        isoGridToPlayfieldNorm(
          tapped.x,
          tapped.y,
          state.gridCols,
          state.gridRows,
          state.isOrthographicLot,
        )
      repeat(8) {
        newParticles.add(
          Particle(
            id = nextEntityId++,
            x = normX,
            y = normY,
            vx = (Random.nextFloat() - 0.5f) * 0.25f,
            vy = (Random.nextFloat() - 0.5f) * 0.25f,
            color = GoldCoin,
            sizeDp = 7f,
            life = 0.42f,
            maxLife = 0.42f,
            isSpark = true,
          )
        )
      }
      if (revealClearMysteryVehicles(updatedVehicles, newParticles, state.gridCols, state.gridRows, state.isOrthographicLot)) {
        soundEngine.playUnlock()
      }

      soundEngine.startHelicopterSound()
      val updatedVipCount = (_uiState.value.vipBoosters - 1).coerceAtLeast(0)
      _progress.value = _progress.value.copy(vipBoosters = updatedVipCount)
      viewModelScope.launch {
        prefsRepo.setBoosterCount(vip = updatedVipCount)
      }
      statusBannerTimer = 0f
      val heliState =
        VipHelicopterState(
          targetVehicleId = tapped.id,
          phase = VipHeliPhase.APPROACHING_BUS,
          phaseProgress = 0f,
          rotorTimerSec = 0f,
          busStartX = tapped.x,
          busStartY = tapped.y,
          targetSlotIndex = vipSlotIdx,
        )
      _uiState.update {
        it.copy(
          vehicles = updatedVehicles,
          slots = updatedSlots,
          particles = newParticles,
          isVipSelectionActive = false,
          vipBoosters = (it.vipBoosters - 1).coerceAtLeast(0),
          vipHelicopter = heliState,
          statusBannerText = null,
        )
      }
      return
    }

    if (tapped == null) return

    val lotBlockers =
      state.vehicles.mapNotNull {
        when (it.stage) {
          VehicleStage.IN_LOT, VehicleStage.SPAWNING_FROM_TUNNEL -> it
          VehicleStage.INTRO_SLIDING -> it.copy(x = it.targetX, y = it.targetY)
          else -> null
        }
      }
    val sweep = CollisionEngine.checkPath(tapped, lotBlockers, state.gridCols, state.gridRows)

    if (!sweep.isClear) {
      soundEngine.playBonk()
      val lungeDist = (sweep.freeDistance + 0.08f).coerceIn(0.14f, 0.34f)
      val impactAdvance = sweep.freeDistance.coerceAtMost(0.55f) + tapped.lengthInCells * 0.44f
      val impactGx = tapped.x + tapped.effectiveDx * impactAdvance
      val impactGy = tapped.y + tapped.effectiveDy * impactAdvance
      val (impactNormX, impactNormY) =
        isoGridToPlayfieldNorm(
          impactGx,
          impactGy,
          state.gridCols,
          state.gridRows,
          state.isOrthographicLot,
        )

      val collisionParticles = state.particles.toMutableList()
      spawnCollisionEffects(collisionParticles, impactNormX, impactNormY)

      val updated =
        state.vehicles.map { v ->
          when (v.id) {
            tapped.id ->
              v.copy(
                bumpOffset = 0f,
                bumpMaxDist = lungeDist,
                shakePhase = 1f,
              )
            sweep.blockerId ->
              v.copy(
                flashRedTimer = 0.36f,
                bumpOffset = 0f,
                bumpMaxDist = 0.06f,
                shakePhase = 0.65f,
              )
            else -> v
          }
        }
      _uiState.update {
        it.copy(
          vehicles = updated,
          particles = collisionParticles,
          bumpsCount = it.bumpsCount + 1,
        )
      }
      return
    }

    val freeSlotIndex = state.slots.indexOfFirst { it.unlocked && it.occupantVehicleId == null }
    if (freeSlotIndex < 0) {
      soundEngine.playBonk()
      val (nx, ny) =
        isoGridToPlayfieldNorm(
          tapped.x,
          tapped.y,
          state.gridCols,
          state.gridRows,
          state.isOrthographicLot,
        )
      val fullBayParticles = state.particles.toMutableList()
      spawnCollisionEffects(fullBayParticles, nx, ny)
      val updated =
        state.vehicles.map { v ->
          if (v.id == tapped.id) v.copy(bumpOffset = 0f, bumpMaxDist = 0.14f, shakePhase = 0.9f) else v
        }
      _uiState.update {
        it.copy(
          vehicles = updated,
          particles = fullBayParticles,
        )
      }
      return
    }

    soundEngine.playBusTap()
    val updatedSlots = state.slots.toMutableList()
    updatedSlots[freeSlotIndex] = updatedSlots[freeSlotIndex].copy(occupantVehicleId = tapped.id)

    val assignedExitOrder = nextExitOrder++
    val updatedVehicles =
      state.vehicles
        .map { v ->
          if (v.id == tapped.id) {
            v.copy(
              stage = VehicleStage.DRIVING_TO_SLOT,
              slotIndex = freeSlotIndex,
              startX = v.x,
              startY = v.y,
              targetX = v.x,
              targetY = v.y,
              animProgress = 0f,
              exitOrder = assignedExitOrder,
              isMystery = false,
            )
          } else {
            v
          }
        }
        .toMutableList()

    // Spawn dust puff particles at tapped vehicle
    val newParticles = state.particles.toMutableList()
    val (normX, normY) =
      isoGridToPlayfieldNorm(
        tapped.x,
        tapped.y,
        state.gridCols,
        state.gridRows,
        state.isOrthographicLot,
      )
    repeat(6) {
      newParticles.add(
        Particle(
          id = nextEntityId++,
          x = normX,
          y = normY,
          vx = (Random.nextFloat() - 0.5f) * 0.25f,
          vy = (Random.nextFloat() - 0.5f) * 0.25f,
          color = Color(0xFFE5ECF5),
          sizeDp = 7f,
          life = 0.4f,
          maxLife = 0.4f,
        )
      )
    }

    if (revealClearMysteryVehicles(updatedVehicles, newParticles, state.gridCols, state.gridRows, state.isOrthographicLot)) {
      soundEngine.playUnlock()
    }

    _uiState.update {
      it.copy(
        vehicles = updatedVehicles,
        slots = updatedSlots,
        particles = newParticles,
      )
    }
  }

  fun onSlotTapped(slotIndex: Int) {
    val state = _uiState.value
    if (state.outcome != GameOutcome.PLAYING) return
    val slot = state.slots.getOrNull(slotIndex) ?: return
    if (slot.unlocked || slot.kind == SlotKind.VIP) return

    soundEngine.playClick()
    if (slot.kind == SlotKind.LOCKED) {
      _uiState.update { it.copy(activeSlotUnlockIndex = slotIndex, shopNotice = null) }
    }
  }

  fun confirmUnlockSlot(slotIndex: Int) {
    val state = _uiState.value
    soundEngine.playClick()
    soundEngine.playUnlock()
    val updatedSlots =
      state.slots.mapIndexed { idx, s ->
        if (idx == slotIndex) s.copy(unlocked = true) else s
      }
    statusBannerTimer = 1.6f
    _uiState.update {
      it.copy(
        slots = updatedSlots,
        activeSlotUnlockIndex = null,
        shopNotice = null,
        statusBannerText = "Parking Slot unlocked!",
      )
    }
  }

  fun showStatusNotice(message: String) {
    soundEngine.playBonk()
    statusBannerTimer = 1.6f
    _uiState.update { it.copy(statusBannerText = message) }
  }

  fun onBoosterTapped(type: BoosterType) {
    val state = _uiState.value
    if (state.outcome != GameOutcome.PLAYING || state.isShuffling) return
    soundEngine.playClick()

    if (state.isVipSelectionActive && type != BoosterType.VIP_SLOT) {
      _uiState.update { it.copy(isVipSelectionActive = false, statusBannerText = null) }
    }

    val owned =
      when (type) {
        BoosterType.BOARD -> state.boardBoosters
        BoosterType.REFRESH -> state.refreshBoosters
        BoosterType.VIP_SLOT -> state.vipBoosters
      }

    if (type == BoosterType.BOARD && state.showBoardBoosterHand) {
      _uiState.update { it.copy(showBoardBoosterHand = false) }
    } else if (type == BoosterType.REFRESH && state.showRefreshBoosterHand) {
      _uiState.update { it.copy(showRefreshBoosterHand = false) }
    } else if (type == BoosterType.VIP_SLOT && state.showVipBoosterHand) {
      _uiState.update { it.copy(showVipBoosterHand = false) }
    }

    if (owned <= 0) {
      _uiState.update { it.copy(activeBoosterShop = type, shopNotice = null) }
      return
    }

    executeBooster(type)
  }

  fun buyAndUseBooster(type: BoosterType) {
    val state = _uiState.value
    if (state.coins < type.costCoins) {
      soundEngine.playBonk()
      return
    }

    soundEngine.playClick()
    soundEngine.playDing()
    val newBoard = state.boardBoosters + if (type == BoosterType.BOARD) 1 else 0
    val newRefresh = state.refreshBoosters + if (type == BoosterType.REFRESH) 1 else 0
    val newVip = state.vipBoosters + if (type == BoosterType.VIP_SLOT) 1 else 0
    viewModelScope.launch {
      prefsRepo.adjustCoins(-type.costCoins)
      when (type) {
        BoosterType.BOARD -> prefsRepo.setBoosterCount(board = (_progress.value.boardBoosters + 1).coerceAtLeast(newBoard))
        BoosterType.REFRESH -> prefsRepo.setBoosterCount(refresh = (_progress.value.refreshBoosters + 1).coerceAtLeast(newRefresh))
        BoosterType.VIP_SLOT -> prefsRepo.setBoosterCount(vip = (_progress.value.vipBoosters + 1).coerceAtLeast(newVip))
      }
    }
    statusBannerTimer = 1.6f
    _uiState.update {
      it.copy(
        coins = (it.coins - type.costCoins).coerceAtLeast(0),
        boardBoosters = if (type == BoosterType.BOARD) it.boardBoosters + 1 else it.boardBoosters,
        refreshBoosters = if (type == BoosterType.REFRESH) it.refreshBoosters + 1 else it.refreshBoosters,
        vipBoosters = if (type == BoosterType.VIP_SLOT) it.vipBoosters + 1 else it.vipBoosters,
        activeBoosterShop = null,
        shopNotice = null,
        statusBannerText = "+1 ${type.title} added!",
      )
    }
  }

  fun claimFreeBooster(type: BoosterType) {
    soundEngine.playClick()
    soundEngine.playUnlock()
    val newBoard = (_uiState.value.boardBoosters + if (type == BoosterType.BOARD) 1 else 0)
    val newRefresh = (_uiState.value.refreshBoosters + if (type == BoosterType.REFRESH) 1 else 0)
    val newVip = (_uiState.value.vipBoosters + if (type == BoosterType.VIP_SLOT) 1 else 0)
    viewModelScope.launch {
      when (type) {
        BoosterType.BOARD -> prefsRepo.setBoosterCount(board = (_progress.value.boardBoosters + 1).coerceAtLeast(newBoard))
        BoosterType.REFRESH -> prefsRepo.setBoosterCount(refresh = (_progress.value.refreshBoosters + 1).coerceAtLeast(newRefresh))
        BoosterType.VIP_SLOT -> prefsRepo.setBoosterCount(vip = (_progress.value.vipBoosters + 1).coerceAtLeast(newVip))
      }
    }
    statusBannerTimer = 1.6f
    _uiState.update {
      it.copy(
        boardBoosters = if (type == BoosterType.BOARD) it.boardBoosters + 1 else it.boardBoosters,
        refreshBoosters = if (type == BoosterType.REFRESH) it.refreshBoosters + 1 else it.refreshBoosters,
        vipBoosters = if (type == BoosterType.VIP_SLOT) it.vipBoosters + 1 else it.vipBoosters,
        activeBoosterShop = null,
        shopNotice = null,
        statusBannerText = "+1 ${type.title} added!",
      )
    }
  }

  fun buyBoosterFromShop(type: BoosterType) {
    val state = _uiState.value
    if (state.coins < type.costCoins) {
      soundEngine.playBonk()
      _uiState.update { it.copy(shopNotice = "Not enough coins! Need ${type.costCoins} coins.") }
      return
    }
    soundEngine.playClick()
    soundEngine.playDing()
    viewModelScope.launch {
      prefsRepo.adjustCoins(-type.costCoins)
      when (type) {
        BoosterType.BOARD -> prefsRepo.setBoosterCount(board = _progress.value.boardBoosters + 1)
        BoosterType.REFRESH -> prefsRepo.setBoosterCount(refresh = _progress.value.refreshBoosters + 1)
        BoosterType.VIP_SLOT -> prefsRepo.setBoosterCount(vip = _progress.value.vipBoosters + 1)
      }
    }
    _uiState.update { it.copy(shopNotice = "Purchased +1 ${type.title}!") }
  }

  private fun executeBooster(type: BoosterType) {
    val state = _uiState.value
    when (type) {
      BoosterType.BOARD -> {
        var workingVehicles = state.vehicles.toMutableList()
        var workingSlots = state.slots.toMutableList()
        val streamingIds = activeBoardStreams.map { it.targetVehicleId }.toHashSet()

        var bufferedBuses =
          workingVehicles
            .filter {
              (it.stage == VehicleStage.PARKED || it.stage == VehicleStage.DRIVING_TO_SLOT) &&
                it.reservedCount < it.capacity &&
                it.id !in streamingIds
            }
            .sortedBy { it.slotIndex }

        if (bufferedBuses.isEmpty()) {
          val freeSlotIdx = workingSlots.indexOfFirst { it.unlocked && it.occupantVehicleId == null }
          val lotVehicles = workingVehicles.filter { it.stage == VehicleStage.IN_LOT }
          val ringColors =
            state.passengers
              .asSequence()
              .filter { it.segment == ConveyorSegment.RING }
              .map { it.color }
              .toSet()
          val trackColors = state.passengers.asSequence().map { it.color }.toSet()
          val autoPick =
            lotVehicles.firstOrNull { v ->
              v.color in ringColors && CollisionEngine.checkPath(v, lotVehicles, state.gridCols, state.gridRows).isClear
            }
              ?: lotVehicles.firstOrNull { v ->
                v.color in trackColors && CollisionEngine.checkPath(v, lotVehicles, state.gridCols, state.gridRows).isClear
              }
              ?: lotVehicles.firstOrNull { it.color in ringColors }
              ?: lotVehicles.firstOrNull { it.color in trackColors }

          if (freeSlotIdx >= 0 && autoPick != null) {
            workingSlots[freeSlotIdx] = workingSlots[freeSlotIdx].copy(occupantVehicleId = autoPick.id)
            val pickIdx = workingVehicles.indexOfFirst { it.id == autoPick.id }
            if (pickIdx >= 0) {
              workingVehicles[pickIdx] =
                autoPick.copy(
                  stage = VehicleStage.PARKED,
                  slotIndex = freeSlotIdx,
                  animProgress = 1f,
                  roofOpenProgress = 1f,
                  bounceTimer = 0.24f,
                  isMystery = false,
                )
              bufferedBuses = listOf(workingVehicles[pickIdx])
            }
          }
        }

        if (bufferedBuses.isEmpty()) {
          statusBannerTimer = 1.5f
          _uiState.update { it.copy(statusBannerText = "Park a bus in a waiting slot first!") }
          return
        }

        // Activate the primary buffered bus in the waiting slots that has matching passengers on track
        val activeBus =
          bufferedBuses.firstOrNull { bus -> state.passengers.any { it.color == bus.color } }
            ?: bufferedBuses.first()

        val updatedVehicles = workingVehicles
        val vIdx = updatedVehicles.indexOfFirst { it.id == activeBus.id }
        if (vIdx < 0) return

        val bus =
          updatedVehicles[vIdx].copy(
            stage = VehicleStage.PARKED,
            animProgress = 1f,
            roofOpenProgress = 1f,
            bounceTimer = 0.24f,
          )
        updatedVehicles[vIdx] = bus

        val needed = (bus.capacity - bus.reservedCount).coerceAtLeast(0)
        val hasMatchingPassenger = needed > 0 && state.passengers.any { it.color == bus.color }
        if (!hasMatchingPassenger) {
          statusBannerTimer = 1.5f
          _uiState.update { it.copy(statusBannerText = "No matching passengers left on track!") }
          return
        }

        activeBoardStreams.add(
          ActiveBoardStream(
            targetVehicleId = bus.id,
            targetSlotIndex = bus.slotIndex,
            color = bus.color,
            remainingToLaunch = needed,
            cooldownSec = 0f,
          )
        )
        soundEngine.playWhoosh()
        loseGraceTimer = 0f
        viewModelScope.launch {
          prefsRepo.setBoosterCount(board = (_progress.value.boardBoosters - 1).coerceAtLeast(0))
        }
        _uiState.update {
          it.copy(
            vehicles = updatedVehicles,
            slots = workingSlots,
            boardBoosters = (it.boardBoosters - 1).coerceAtLeast(0),
          )
        }
      }

      BoosterType.REFRESH -> {
        val inLot = state.vehicles.filter { it.stage == VehicleStage.IN_LOT }
        if (inLot.isEmpty()) return

        val reshuffledTargets =
          reshuffleSolvable(
            inLot = inLot,
            tunnels = state.tunnels,
            cols = state.gridCols,
            rows = state.gridRows,
          )
        val inLotById = inLot.associateBy { it.id }
        val rng = Random(System.nanoTime())
        val boardCx = state.gridCols * 0.5f
        val boardCy = state.gridRows * 0.5f
        val minBoundX = 0.70f
        val maxBoundX = (state.gridCols - 0.70f).coerceAtLeast(minBoundX + 0.2f)
        val minBoundY = 0.70f
        val maxBoundY = (state.gridRows - 0.70f).coerceAtLeast(minBoundY + 0.2f)

        val shufflingVehicles =
          reshuffledTargets.map { target ->
            val old = inLotById[target.id] ?: target
            val dx = old.x - boardCx
            val dy = old.y - boardCy
            val dist = kotlin.math.sqrt(dx * dx + dy * dy)
            val ux = if (dist > 0.05f) dx / dist else cos(rng.nextFloat() * 2f * PI.toFloat())
            val uy = if (dist > 0.05f) dy / dist else sin(rng.nextFloat() * 2f * PI.toFloat())
            val push = 0.65f + rng.nextFloat() * 0.75f
            val randX = minBoundX + rng.nextFloat() * (maxBoundX - minBoundX)
            val randY = minBoundY + rng.nextFloat() * (maxBoundY - minBoundY)
            val midX = ((old.x + ux * push) * 0.45f + randX * 0.55f).coerceIn(minBoundX, maxBoundX)
            val midY = ((old.y + uy * push) * 0.45f + randY * 0.55f).coerceIn(minBoundY, maxBoundY)

            val startAngle = old.effectiveAngleDeg
            val spinSign = if (rng.nextBoolean()) 1f else -1f
            val spinDelta = (200 + rng.nextInt(160)).toFloat() * spinSign
            val midAngle = startAngle + spinDelta

            target.copy(
              x = old.x,
              y = old.y,
              startX = old.x,
              startY = old.y,
              targetX = target.x,
              targetY = target.y,
              shuffleStartAngleDeg = startAngle,
              shuffleMidX = midX,
              shuffleMidY = midY,
              shuffleMidAngleDeg = midAngle,
              shuffleLiftOffset = 0f,
              shuffleRenderAngleDeg = startAngle,
              animProgress = 0f,
              stage = VehicleStage.SHUFFLING,
              bumpOffset = 0f,
              bumpMaxDist = 0f,
              shakePhase = 0f,
              flashRedTimer = 0f,
            )
          }

        val nonLot = state.vehicles.filter { it.stage != VehicleStage.IN_LOT }
        soundEngine.playWhoosh()
        viewModelScope.launch {
          prefsRepo.setBoosterCount(refresh = (_progress.value.refreshBoosters - 1).coerceAtLeast(0))
        }
        val particles = state.particles.toMutableList()
        spawnConfettiBurst(particles, 0.5f, 0.65f, 14)
        _uiState.update {
          it.copy(
            vehicles = nonLot + shufflingVehicles,
            particles = particles,
            isShuffling = true,
            tutorialVehicleId = null,
          )
        }
      }

      BoosterType.VIP_SLOT -> {
        if (state.isVipSelectionActive) {
          statusBannerTimer = 0f
          _uiState.update { it.copy(isVipSelectionActive = false, statusBannerText = null) }
          return
        }
        if (state.vipHelicopter != null) {
          soundEngine.playBonk()
          statusBannerTimer = 1.4f
          _uiState.update { it.copy(statusBannerText = "VIP Helicopter is already in flight!") }
          return
        }
        val vipSlot = state.slots.firstOrNull { it.kind == SlotKind.VIP }
        if (vipSlot != null && vipSlot.occupantVehicleId != null) {
          soundEngine.playBonk()
          statusBannerTimer = 1.5f
          _uiState.update { it.copy(statusBannerText = "VIP stand is occupied!") }
          return
        }
        if (state.vehicles.none { it.stage == VehicleStage.IN_LOT }) {
          soundEngine.playBonk()
          statusBannerTimer = 1.5f
          _uiState.update { it.copy(statusBannerText = "No buses left in the parking lot!") }
          return
        }
        statusBannerTimer = 3.2f
        _uiState.update {
          it.copy(
            isVipSelectionActive = true,
            statusBannerText = "Tap any bus for VIP Helicopter!",
          )
        }
      }
    }
  }

  private data class GridDominoSlot(val cx: Float, val cy: Float, val isHorizontal: Boolean)

  private fun findDominoGridSlots(
    count: Int,
    cols: Int,
    rows: Int,
    rng: Random,
  ): List<GridDominoSlot>? {
    if (count <= 0) return emptyList()
    if (count * 2 > cols * rows) return null
    val cx0 = cols * 0.5f
    val cy0 = rows * 0.5f

    for (attempt in 0 until 45) {
      val used = Array(rows) { BooleanArray(cols) }
      val slots = ArrayList<GridDominoSlot>(count)
      val cells = ArrayList<Pair<Int, Int>>(rows * cols)
      for (r in 0 until rows) {
        for (c in 0 until cols) {
          cells.add(r to c)
        }
      }
      // Pack tightly toward the center of the board with randomized order
      val jittered =
        cells.map { (r, c) ->
          val dx = c + 0.5f - cx0
          val dy = r + 0.5f - cy0
          Triple(r, c, dx * dx + dy * dy + rng.nextFloat() * 3.8f)
        }.sortedBy { it.third }

      val dirs = arrayOf(intArrayOf(0, 1, 1), intArrayOf(1, 0, 0), intArrayOf(0, -1, 1), intArrayOf(-1, 0, 0))
      for ((r, c, _) in jittered) {
        if (slots.size >= count) break
        if (used[r][c]) continue
        val nbrs = ArrayList<Triple<Int, Int, Boolean>>(4)
        for (d in dirs) {
          val nr = r + d[0]
          val nc = c + d[1]
          if (nr in 0 until rows && nc in 0 until cols && !used[nr][nc]) {
            nbrs.add(Triple(nr, nc, d[2] == 1))
          }
        }
        if (nbrs.isEmpty()) continue
        val pick = nbrs[rng.nextInt(nbrs.size)]
        val nr = pick.first
        val nc = pick.second
        used[r][c] = true
        used[nr][nc] = true
        val scx = if (pick.third) (c + nc + 1) * 0.5f else c + 0.5f
        val scy = if (pick.third) r + 0.5f else (r + nr + 1) * 0.5f
        slots.add(GridDominoSlot(scx, scy, pick.third))
      }
      if (slots.size == count) {
        return slots
      }
    }
    return null
  }

  private fun orientDominoesSolvably(
    slots: List<GridDominoSlot>,
    buses: List<VehicleEntity>,
    cols: Int,
    rows: Int,
    rng: Random,
  ): List<VehicleEntity>? {
    val n = buses.size
    if (n == 0) return emptyList()
    val candidateEntities =
      slots.mapIndexed { idx, s ->
        val b = buses[idx]
        val d0 = if (s.isHorizontal) Direction.LEFT else Direction.UP
        val d1 = if (s.isHorizontal) Direction.RIGHT else Direction.DOWN
        Pair(
          b.copy(x = s.cx, y = s.cy, direction = d0, customAngleDeg = null),
          b.copy(x = s.cx, y = s.cy, direction = d1, customAngleDeg = null),
        )
      }
    val boxes = Array(n) { CollisionEngine.boxForVehicle(candidateEntities[it].first) }

    fun blockersFor(i: Int, v: VehicleEntity): List<Int> {
      val list = ArrayList<Int>()
      val step = 0.25f
      val maxDist = maxOf(cols, rows).toFloat() + v.lengthInCells + 2.0f
      var dist = step
      while (dist <= maxDist) {
        val nx = v.x + v.direction.dx * dist
        val ny = v.y + v.direction.dy * dist
        val sweptBox = CollisionEngine.boxForVehicle(v, nx, ny)
        for (j in 0 until n) {
          if (i == j) continue
          if (CollisionEngine.overlaps(sweptBox, boxes[j])) {
            list.add(j)
          }
        }
        val outX = nx < -v.lengthInCells * 0.6f || nx > cols + v.lengthInCells * 0.6f
        val outY = ny < -v.lengthInCells * 0.6f || ny > rows + v.lengthInCells * 0.6f
        if (outX || outY) break
        dist += step
      }
      return list.distinct()
    }

    val blockers0 = Array(n) { i -> blockersFor(i, candidateEntities[i].first) }
    val blockers1 = Array(n) { i -> blockersFor(i, candidateEntities[i].second) }

    for (attempt in 0 until 20) {
      val present = BooleanArray(n) { true }
      var remainingCount = n
      val chosen = arrayOfNulls<VehicleEntity>(n)
      val order = (0 until n).toMutableList()
      var ok = true
      while (remainingCount > 0) {
        order.shuffle(rng)
        val cands = ArrayList<Pair<Int, VehicleEntity>>()
        for (i in order) {
          if (!present[i]) continue
          if (blockers0[i].none { present[it] }) {
            cands.add(i to candidateEntities[i].first)
          }
          if (blockers1[i].none { present[it] }) {
            cands.add(i to candidateEntities[i].second)
          }
        }
        if (cands.isEmpty()) {
          ok = false
          break
        }
        val (pickedIdx, pickedEntity) = cands[rng.nextInt(cands.size)]
        chosen[pickedIdx] = pickedEntity
        present[pickedIdx] = false
        remainingCount--
      }
      if (ok) {
        return chosen.filterNotNull()
      }
    }
    return null
  }

  private fun reshuffleSolvable(
    inLot: List<VehicleEntity>,
    tunnels: List<TunnelState>,
    cols: Int,
    rows: Int,
  ): List<VehicleEntity> {
    val baseSeed = System.nanoTime()
    // 1. Place all existing buses (keeping exact ids, colors, and sizes) onto tidy, non-overlapping 2x1 / 1x2 grid slots
    for (attempt in 0 until 16) {
      val rng = Random(baseSeed + attempt * 131L)
      val shuffledBuses = inLot.shuffled(rng)
      val slots = findDominoGridSlots(shuffledBuses.size, cols, rows, rng) ?: continue
      val oriented = orientDominoesSolvably(slots, shuffledBuses, cols, rows, rng) ?: continue
      if (tunnels.all { it.queue.isEmpty() } || CollisionEngine.canClearAll(oriented, tunnels, cols, rows)) {
        return oriented
      }
    }

    // 2. Fallback: permute existing positions with orthogonal directions cleanly without overlap
    val dirs = listOf(Direction.UP, Direction.DOWN, Direction.LEFT, Direction.RIGHT)
    val positions = inLot.map { Pair(it.x, it.y) }
    for (attempt in 0 until 60) {
      val rng = Random(baseSeed + 9001L + attempt)
      val shuffledPos = positions.shuffled(rng)
      val candidateList =
        inLot.mapIndexed { idx, v ->
          val (nx, ny) = shuffledPos[idx]
          v.copy(x = nx, y = ny, direction = dirs[rng.nextInt(dirs.size)], customAngleDeg = null)
        }
      var hasOverlap = false
      for (i in candidateList.indices) {
        val boxA = CollisionEngine.boxForVehicle(candidateList[i])
        for (j in i + 1 until candidateList.size) {
          if (CollisionEngine.overlaps(boxA, CollisionEngine.boxForVehicle(candidateList[j]))) {
            hasOverlap = true
            break
          }
        }
        if (hasOverlap) break
      }
      if (hasOverlap) continue
      if (CollisionEngine.canClearAll(candidateList, tunnels, cols, rows)) {
        return candidateList
      }
    }

    return inLot.map { v ->
      val outDir = if (v.y <= rows * 0.5f) Direction.UP else Direction.DOWN
      v.copy(direction = outDir, customAngleDeg = null)
    }
  }

  private fun revealClearMysteryVehicles(
    vehicles: MutableList<VehicleEntity>,
    particles: MutableList<Particle>,
    gridCols: Int,
    gridRows: Int,
    isOrthographicLot: Boolean,
  ): Boolean {
    val blockers =
      vehicles.mapNotNull {
        when (it.stage) {
          VehicleStage.IN_LOT, VehicleStage.SPAWNING_FROM_TUNNEL -> it
          VehicleStage.INTRO_SLIDING -> it.copy(x = it.targetX, y = it.targetY)
          VehicleStage.SHUFFLING -> it.copy(x = it.targetX, y = it.targetY)
          else -> null
        }
      }
    var anyRevealed = false
    for (i in vehicles.indices) {
      val v = vehicles[i]
      if (v.stage != VehicleStage.IN_LOT || !v.isMystery) continue
      if (CollisionEngine.checkPath(v, blockers, gridCols, gridRows).isClear) {
        vehicles[i] = v.copy(isMystery = false, bounceTimer = 0.28f)
        anyRevealed = true
        val (nx, ny) = isoGridToPlayfieldNorm(v.x, v.y, gridCols, gridRows, isOrthographicLot)
        repeat(10) { k ->
          val angle = (k.toFloat() / 10f) * (2f * PI.toFloat()) + Random.nextFloat() * 0.35f
          val speed = 0.12f + Random.nextFloat() * 0.16f
          particles.add(
            Particle(
              id = nextEntityId++,
              x = nx,
              y = ny,
              vx = cos(angle) * speed,
              vy = sin(angle) * speed - 0.05f,
              color = if (k % 2 == 0) GoldCoin else Color.White,
              sizeDp = 5.5f + Random.nextFloat() * 3f,
              life = 0.38f,
              maxLife = 0.38f,
              isSpark = true,
            )
          )
        }
      }
    }
    return anyRevealed
  }

  fun reviveFreeOnLose() {
    performReviveOnLose(costCoins = 0)
  }

  fun reviveOnLose() {
    performReviveOnLose(costCoins = 2000)
  }

  private fun performReviveOnLose(costCoins: Int) {
    val state = _uiState.value
    if (costCoins > 0 && state.coins < costCoins) {
      soundEngine.playBonk()
      _uiState.update { it.copy(shopNotice = "Need $costCoins coins to revive!") }
      return
    }
    soundEngine.playDing()
    if (costCoins > 0) {
      viewModelScope.launch { prefsRepo.adjustCoins(-costCoins) }
    }
    val lockedIdx = state.slots.indexOfFirst { !it.unlocked }
    val updatedSlots =
      if (lockedIdx >= 0) {
        state.slots.mapIndexed { idx, s -> if (idx == lockedIdx) s.copy(unlocked = true) else s }
      } else {
        state.slots
      }
    // If all 8 bays are already unlocked, instantly depart the highest-progress parked bus to free a bay
    var updatedVehicles = state.vehicles
    var updatedPassengers = state.passengers
    var finalSlots = updatedSlots
    var boardedDelta = 0
    if (lockedIdx < 0) {
      val freeCandidate =
        state.vehicles
          .filter { it.stage == VehicleStage.PARKED }
          .maxByOrNull { it.boardedCount }
      if (freeCandidate != null) {
        val needed = (freeCandidate.capacity - freeCandidate.boardedCount).coerceAtLeast(0)
        val mutablePass = state.passengers.toMutableList()
        repeat(needed) {
          val mIdx = mutablePass.indexOfFirst { it.color == freeCandidate.color }
          if (mIdx >= 0) {
            mutablePass.removeAt(mIdx)
            boardedDelta++
          }
        }
        updatedPassengers = mutablePass.mapIndexed { idx, p -> p.copy(queueIndex = idx) }
        finalSlots =
          updatedSlots.map { s ->
            if (s.occupantVehicleId == freeCandidate.id) {
              if (s.kind == SlotKind.VIP) s.copy(unlocked = false, occupantVehicleId = null)
              else s.copy(occupantVehicleId = null)
            } else {
              s
            }
          }
        updatedVehicles =
          state.vehicles.map { v ->
            if (v.id == freeCandidate.id) {
              v.copy(
                boardedCount = freeCandidate.capacity,
                reservedCount = freeCandidate.capacity,
                stage = VehicleStage.DEPARTING_FULL,
                animProgress = 0f,
                roofOpenProgress = 1f,
              )
            } else {
              v
            }
          }
      }
    }
    loseGraceTimer = 0f
    _uiState.update {
      it.copy(
        slots = finalSlots,
        vehicles = updatedVehicles,
        passengers = updatedPassengers,
        boardedPassengersTotal = it.boardedPassengersTotal + boardedDelta,
        outcome = GameOutcome.PLAYING,
        usedRevive = true,
        shopNotice = null,
      )
    }
  }

  fun pauseGame() {
    soundEngine.playPauseClick()
    soundEngine.stopHelicopterSound()
    if (_uiState.value.outcome == GameOutcome.PLAYING) {
      _uiState.update { it.copy(outcome = GameOutcome.PAUSED, isSpeedBoosted = false) }
    }
  }

  fun resumeGame() {
    soundEngine.playClick()
    if (_uiState.value.outcome == GameOutcome.PAUSED) {
      _uiState.update { it.copy(outcome = GameOutcome.PLAYING) }
      if (_uiState.value.vipHelicopter != null) {
        soundEngine.startHelicopterSound()
      }
    }
  }

  fun pauseHelicopterAudio() {
    soundEngine.stopHelicopterSound()
  }

  fun resumeHelicopterAudioIfActive() {
    val s = _uiState.value
    if (s.outcome == GameOutcome.PLAYING && s.vipHelicopter != null) {
      soundEngine.startHelicopterSound()
    }
  }

  fun openLevelDirectly(level: Int) {
    val targetLevel = level.coerceAtLeast(1)
    viewModelScope.launch {
      val saved = prefsRepo.progressFlow.first()
      if (saved.currentLevel < targetLevel) {
        prefsRepo.saveCurrentLevel(targetLevel)
      }
      if (targetLevel >= 2 && saved.boardBoosters <= 0) {
        prefsRepo.setBoosterCount(board = 1)
      }
      if (targetLevel >= 3 && saved.refreshBoosters <= 0) {
        prefsRepo.setBoosterCount(refresh = 1)
      }
      if (targetLevel >= 5 && saved.vipBoosters <= 0) {
        prefsRepo.setBoosterCount(vip = 1)
        _uiState.update { it.copy(vipBoosters = it.vipBoosters.coerceAtLeast(1)) }
      }
    }
    startLevel(targetLevel)
  }

  fun restartLevel() {
    soundEngine.playClick()
    startLevel(_uiState.value.levelNumber)
  }

  fun resetProgressToLevel1() {
    soundEngine.playClick()
    _progress.value = _progress.value.copy(currentLevel = 1)
    viewModelScope.launch { prefsRepo.saveCurrentLevel(1) }
  }

  fun nextLevel() {
    val state = _uiState.value
    soundEngine.playClick()
    if (state.levelNumber == 1 && state.outcome == GameOutcome.WON && !state.showBoardUnlockedPopup) {
      soundEngine.playUnlock()
      _uiState.update { it.copy(showBoardUnlockedPopup = true) }
    } else if (state.levelNumber == 2 && state.outcome == GameOutcome.WON && !state.showRefreshUnlockedPopup) {
      soundEngine.playUnlock()
      _uiState.update { it.copy(showRefreshUnlockedPopup = true) }
    } else if (state.levelNumber == 3 && state.outcome == GameOutcome.WON && !state.showMysteryTruckUnlockedPopup) {
      soundEngine.playUnlock()
      _uiState.update { it.copy(showMysteryTruckUnlockedPopup = true) }
    } else if (state.levelNumber == 4 && state.outcome == GameOutcome.WON && !state.showRemoveUnlockedPopup) {
      soundEngine.playUnlock()
      _uiState.update { it.copy(showRemoveUnlockedPopup = true) }
    } else {
      startLevel(state.levelNumber + 1)
    }
  }

  fun claimWinBonusAndNext(bonusCoins: Int = 400) {
    soundEngine.playClick()
    soundEngine.playUnlock()
    val state = _uiState.value
    viewModelScope.launch { prefsRepo.adjustCoins(bonusCoins) }
    if (state.levelNumber == 1 && state.outcome == GameOutcome.WON && !state.showBoardUnlockedPopup) {
      _uiState.update { it.copy(showBoardUnlockedPopup = true) }
    } else if (state.levelNumber == 2 && state.outcome == GameOutcome.WON && !state.showRefreshUnlockedPopup) {
      _uiState.update { it.copy(showRefreshUnlockedPopup = true) }
    } else if (state.levelNumber == 3 && state.outcome == GameOutcome.WON && !state.showMysteryTruckUnlockedPopup) {
      _uiState.update { it.copy(showMysteryTruckUnlockedPopup = true) }
    } else if (state.levelNumber == 4 && state.outcome == GameOutcome.WON && !state.showRemoveUnlockedPopup) {
      _uiState.update { it.copy(showRemoveUnlockedPopup = true) }
    } else {
      startLevel(state.levelNumber + 1)
    }
  }

  fun confirmRemoveUnlockedAndStartNextLevel() {
    soundEngine.playClick()
    soundEngine.playLockOpen()
    val currentVip = _progress.value.vipBoosters
    val grantedVip = currentVip.coerceAtLeast(1)
    if (currentVip <= 0) {
      _progress.value = _progress.value.copy(vipBoosters = grantedVip)
      viewModelScope.launch { prefsRepo.setBoosterCount(vip = grantedVip) }
    }
    val nextLvl = (_uiState.value.levelNumber + 1).coerceAtLeast(5)
    startLevel(nextLvl)
    _uiState.update { state ->
      state.copy(
        vipBoosters = state.vipBoosters.coerceAtLeast(grantedVip),
        showVipBoosterHand = true,
      )
    }
  }

  fun confirmMysteryTruckUnlockedAndStartNextLevel() {
    soundEngine.playClick()
    soundEngine.playLockOpen()
    val nextLvl = (_uiState.value.levelNumber + 1).coerceAtLeast(4)
    startLevel(nextLvl)
  }

  fun confirmRefreshUnlockedAndStartNextLevel() {
    soundEngine.playClick()
    soundEngine.playLockOpen()
    val currentRefresh = _progress.value.refreshBoosters
    if (currentRefresh <= 0) {
      viewModelScope.launch { prefsRepo.setBoosterCount(refresh = 1) }
    }
    val nextLvl = (_uiState.value.levelNumber + 1).coerceAtLeast(3)
    startLevel(nextLvl)
    _uiState.update { state ->
      state.copy(
        refreshBoosters = state.refreshBoosters.coerceAtLeast(1),
        showRefreshBoosterHand = true,
      )
    }
  }

  fun confirmBoardUnlockedAndStartNextLevel() {
    soundEngine.playClick()
    soundEngine.playLockOpen()
    val currentBoard = _progress.value.boardBoosters
    if (currentBoard <= 0) {
      viewModelScope.launch { prefsRepo.setBoosterCount(board = 1) }
    }
    val nextLvl = (_uiState.value.levelNumber + 1).coerceAtLeast(2)
    startLevel(nextLvl)

    // Pre-park one 24-capacity bus matching a round-track passenger color in the first parking slot
    _uiState.update { state ->
      val freeSlotIdx = state.slots.indexOfFirst { it.unlocked && it.occupantVehicleId == null }
      val lotVehicles = state.vehicles.filter { it.stage == VehicleStage.IN_LOT }
      val ringCounts =
        state.passengers
          .asSequence()
          .filter { it.segment == ConveyorSegment.RING }
          .groupingBy { it.color }
          .eachCount()
      val ringColors = ringCounts.keys
      val trackColors = state.passengers.asSequence().map { it.color }.toSet()

      val chosenBus =
        if (freeSlotIdx >= 0) {
          lotVehicles.firstOrNull { v ->
            v.capacity == 24 &&
              (ringCounts[v.color] ?: 0) >= 24 &&
              CollisionEngine.checkPath(v, lotVehicles, state.gridCols, state.gridRows).isClear
          }
            ?: lotVehicles.firstOrNull { v ->
              v.capacity == 24 && (ringCounts[v.color] ?: 0) >= 24
            }
            ?: lotVehicles.firstOrNull { v ->
              v.capacity == 24 &&
                v.color in ringColors &&
                CollisionEngine.checkPath(v, lotVehicles, state.gridCols, state.gridRows).isClear
            }
            ?: lotVehicles.firstOrNull { v ->
              v.capacity == 24 && v.color in ringColors
            }
            ?: lotVehicles.firstOrNull { v ->
              v.color in ringColors && CollisionEngine.checkPath(v, lotVehicles, state.gridCols, state.gridRows).isClear
            }
            ?: lotVehicles.firstOrNull { v ->
              v.color in trackColors && CollisionEngine.checkPath(v, lotVehicles, state.gridCols, state.gridRows).isClear
            }
            ?: lotVehicles.firstOrNull { it.color in ringColors }
        } else {
          null
        }

      if (freeSlotIdx >= 0 && chosenBus != null) {
        val updatedSlots =
          state.slots.mapIndexed { idx, s ->
            if (idx == freeSlotIdx) s.copy(occupantVehicleId = chosenBus.id) else s
          }
        val updatedVehicles =
          state.vehicles.map { v ->
            if (v.id == chosenBus.id) {
              v.copy(
                stage = VehicleStage.PARKED,
                slotIndex = freeSlotIdx,
                animProgress = 1f,
                roofOpenProgress = 1f,
                boardedCount = 0,
                reservedCount = 0,
              )
            } else {
              v
            }
          }
        state.copy(
          vehicles = updatedVehicles,
          slots = updatedSlots,
          boardBoosters = state.boardBoosters.coerceAtLeast(1),
          showBoardBoosterHand = true,
        )
      } else {
        state.copy(
          boardBoosters = state.boardBoosters.coerceAtLeast(1),
          showBoardBoosterHand = true,
        )
      }
    }
  }

  fun toggleHelp(show: Boolean) {
    soundEngine.playClick()
    _uiState.update { it.copy(showHelpDialog = show) }
  }

  fun toggleMainShop(show: Boolean) {
    soundEngine.playClick()
    _uiState.update { it.copy(showMainShopDialog = show, shopNotice = null) }
  }

  fun dismissBoosterShop() {
    soundEngine.playClick()
    _uiState.update { it.copy(activeBoosterShop = null, shopNotice = null) }
  }

  fun dismissSlotUnlock() {
    soundEngine.playClick()
    _uiState.update { it.copy(activeSlotUnlockIndex = null, shopNotice = null) }
  }

  fun toggleSound(enabled: Boolean) {
    if (enabled) {
      soundEngine.soundEnabled = true
      soundEngine.playClick()
    } else {
      soundEngine.playClick()
      soundEngine.stopHelicopterSound()
      soundEngine.soundEnabled = false
    }
    viewModelScope.launch { prefsRepo.setSoundEnabled(enabled) }
  }

  fun toggleVibration(enabled: Boolean) {
    soundEngine.playClick()
    viewModelScope.launch { prefsRepo.setVibrationEnabled(enabled) }
  }

  fun toggleCloudSave(enabled: Boolean) {
    soundEngine.playClick()
    viewModelScope.launch { prefsRepo.setCloudSaveEnabled(enabled) }
  }

  fun cycleLanguage() {
    soundEngine.playClick()
    val next = if (_progress.value.languageLabel == "English") "اردو" else "English"
    viewModelScope.launch { prefsRepo.setLanguageLabel(next) }
  }

  fun setPassengerSizeScale(scale: Float) {
    val clamped = scale.coerceIn(0.65f, 1.50f)
    laneGeometry = LaneGeometry(laneGeometry.widthDp, laneGeometry.heightDp, clamped, laneGeometry.trackShape)
    _uiState.update { it.copy(passengerSizeScale = clamped) }
    viewModelScope.launch { prefsRepo.setPassengerSizeScale(clamped) }
  }

  fun setPassengerHeadScale(scale: Float) {
    val clamped = scale.coerceIn(0.65f, 1.65f)
    _uiState.update { it.copy(passengerHeadScale = clamped) }
    viewModelScope.launch { prefsRepo.setPassengerHeadScale(clamped) }
  }

  fun setPassengerWidthScale(scale: Float) {
    val clamped = scale.coerceIn(0.65f, 1.65f)
    _uiState.update { it.copy(passengerWidthScale = clamped) }
    viewModelScope.launch { prefsRepo.setPassengerWidthScale(clamped) }
  }

  fun setPassengerHeightScale(scale: Float) {
    val clamped = scale.coerceIn(0.65f, 1.65f)
    _uiState.update { it.copy(passengerHeightScale = clamped) }
    viewModelScope.launch { prefsRepo.setPassengerHeightScale(clamped) }
  }

  fun resetPassengerTuning() {
    laneGeometry = LaneGeometry(laneGeometry.widthDp, laneGeometry.heightDp, 1.0f, laneGeometry.trackShape)
    _uiState.update {
      it.copy(
        passengerSizeScale = 1.0f,
        passengerHeadScale = 1.0f,
        passengerWidthScale = 1.0f,
        passengerHeightScale = 1.0f,
      )
    }
    viewModelScope.launch { prefsRepo.resetPassengerTuning() }
  }

  fun claimStarterPack() {
    soundEngine.playClick()
    soundEngine.playUnlock()
    viewModelScope.launch { prefsRepo.claimStarterPack() }
    _uiState.update { it.copy(shopNotice = "Starter Pack claimed! +1000 coins & x2 boosters") }
  }

  fun unlockNoAds() {
    soundEngine.playClick()
    soundEngine.playUnlock()
    viewModelScope.launch { prefsRepo.unlockNoAds() }
    _uiState.update { it.copy(shopNotice = "No Ads activated!") }
  }

  fun claimNoAdsPack() {
    soundEngine.playClick()
    soundEngine.playUnlock()
    viewModelScope.launch { prefsRepo.claimNoAdsPack() }
    _uiState.update { it.copy(shopNotice = "No Ads Pack claimed! +1000 coins & x1 boosters") }
  }

  fun claimSmallPack() {
    soundEngine.playClick()
    soundEngine.playUnlock()
    viewModelScope.launch { prefsRepo.claimSmallPack() }
    _uiState.update { it.copy(shopNotice = "Small Pack added! +5000 coins & x1 boosters") }
  }

  fun addBonusCoins(amount: Int) {
    soundEngine.playClick()
    soundEngine.playUnlock()
    viewModelScope.launch { prefsRepo.adjustCoins(amount) }
    _uiState.update { it.copy(shopNotice = "+$amount coins added!") }
  }

  private fun slotNormalizedX(slotIndex: Int, @Suppress("UNUSED_PARAMETER") totalSlots: Int): Float {
    val centers = floatArrayOf(0.1280f, 0.2370f, 0.3360f, 0.4350f, 0.5340f, 0.6340f, 0.7360f, 0.8400f)
    return if (slotIndex in centers.indices) centers[slotIndex]
    else (0.1280f + slotIndex * 0.1010f).coerceIn(0.08f, 0.92f)
  }

  private fun isoGridToPlayfieldNorm(
    gx: Float,
    gy: Float,
    gridCols: Int,
    gridRows: Int,
    isOrthographicLot: Boolean = false,
  ): Pair<Float, Float> {
    val w = laneGeometry.widthDp.coerceAtLeast(320f)
    val h = laneGeometry.heightDp.coerceAtLeast(600f)
    val lotTop = h * 0.452f
    val lotH = h * 0.455f
    val du = gx - gridCols * 0.5f
    val dv = gy - gridRows * 0.5f
    if (isOrthographicLot) {
      val spanX = gridCols.toFloat().coerceAtLeast(4f)
      val spanY = gridRows.toFloat().coerceAtLeast(4f)
      val fillW = if (gridCols == 12 && gridRows == 13) 0.86f else 0.80f
      val fillH = if (gridCols == 12 && gridRows == 13) 0.88f else 0.84f
      val cellByW = (w * fillW) / spanX
      val cellByH = (lotH * fillH) / spanY
      val cellDp = min(cellByW, cellByH).coerceIn(14f, 44f)
      val centerX = w * 0.495f
      val centerY = lotTop + lotH * 0.515f
      val sx = centerX + du * cellDp
      val sy = centerY + dv * cellDp
      return (sx / w).coerceIn(0.04f, 0.96f) to (sy / h).coerceIn(0.42f, 0.94f)
    }
    val spanX = (gridCols * IsoProjection.UX + gridRows * IsoProjection.VX).coerceAtLeast(3.5f)
    val spanY = (gridCols * abs(IsoProjection.UY) + gridRows * IsoProjection.VY).coerceAtLeast(3.5f)
    val cellByW = (w * 0.88f) / spanX
    val cellByH = (lotH * 0.90f) / spanY
    val cellDp = min(cellByW, cellByH).coerceIn(18f, 44f)
    val centerX = w * 0.49f
    val centerY = lotTop + lotH * 0.49f
    val sx = centerX + (du * IsoProjection.UX + dv * IsoProjection.VX) * cellDp
    val sy = centerY + (du * IsoProjection.UY + dv * IsoProjection.VY) * cellDp
    return (sx / w).coerceIn(0.04f, 0.96f) to (sy / h).coerceIn(0.42f, 0.94f)
  }

  private fun spawnCollisionEffects(
    list: MutableList<Particle>,
    nx: Float,
    ny: Float,
  ) {
    // 1. Billowing cartoon smoke puffs right at the bumper collision point
    repeat(6) { i ->
      val angle = (i.toFloat() / 6f) * (2f * PI.toFloat()) + Random.nextFloat() * 0.5f
      val speed = 0.04f + Random.nextFloat() * 0.06f
      val puffLife = 0.52f + Random.nextFloat() * 0.16f
      list.add(
        Particle(
          id = nextEntityId++,
          x = nx + (Random.nextFloat() - 0.5f) * 0.025f,
          y = ny + (Random.nextFloat() - 0.5f) * 0.015f,
          vx = cos(angle) * speed,
          vy = sin(angle) * speed * 0.6f - 0.06f,
          color = if (i % 2 == 0) Color(0xFFF3F6FA) else Color(0xFFD0DBE8),
          sizeDp = 22f + Random.nextFloat() * 10f,
          life = puffLife,
          maxLife = puffLife,
          isSmokePuff = true,
        )
      )
    }
    // 2. Crisp impact sparks radiating outward on contact
    val sparkColors = listOf(Color(0xFFFFE042), Color(0xFFFF8C1A), Color.White)
    repeat(8) { i ->
      val angle = (i.toFloat() / 8f) * (2f * PI.toFloat()) + Random.nextFloat() * 0.35f
      val speed = 0.16f + Random.nextFloat() * 0.18f
      val sparkLife = 0.28f + Random.nextFloat() * 0.10f
      list.add(
        Particle(
          id = nextEntityId++,
          x = nx,
          y = ny,
          vx = cos(angle) * speed,
          vy = sin(angle) * speed - 0.06f,
          color = sparkColors[i % sparkColors.size],
          sizeDp = 5.5f + Random.nextFloat() * 3f,
          life = sparkLife,
          maxLife = sparkLife,
          isSpark = true,
        )
      )
    }
  }

  private fun spawnSmokeCloud(
    list: MutableList<Particle>,
    nx: Float,
    ny: Float,
    count: Int,
  ) {
    repeat(count) { i ->
      list.add(
        Particle(
          id = nextEntityId++,
          x = nx - Random.nextFloat() * 0.04f,
          y = ny + (Random.nextFloat() - 0.5f) * 0.025f,
          vx = -0.14f - Random.nextFloat() * 0.16f,
          vy = -0.06f - Random.nextFloat() * 0.08f,
          color = if (i % 2 == 0) Color(0xFFF3F6FA) else Color(0xFFD6E0EC),
          sizeDp = 12f + Random.nextFloat() * 8f,
          life = 0.65f,
          maxLife = 0.65f,
          isConfetti = false,
        )
      )
    }
  }

  private fun spawnConfettiBurst(
    list: MutableList<Particle>,
    nx: Float,
    ny: Float,
    count: Int,
  ) {
    val colors = listOf(GoldCoin, PlayGreen, Color(0xFFFF4655), Color(0xFF16C8E8), Color(0xFF8E44EC))
    repeat(count) { i ->
      val angle = (i.toFloat() / count) * (2f * PI.toFloat()) + Random.nextFloat() * 0.4f
      val speed = 0.18f + Random.nextFloat() * 0.28f
      list.add(
        Particle(
          id = nextEntityId++,
          x = nx,
          y = ny,
          vx = cos(angle) * speed,
          vy = sin(angle) * speed - 0.18f,
          color = colors[i % colors.size],
          sizeDp = 6f + Random.nextFloat() * 4f,
          life = 0.85f,
          maxLife = 0.85f,
          isConfetti = true,
        )
      )
    }
  }

  override fun onCleared() {
    super.onCleared()
    soundEngine.release()
  }
}
