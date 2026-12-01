package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.example.R
import com.example.game.AssetManager
import com.example.game.BoosterType
import com.example.game.GameOutcome
import com.example.game.GameUiState
import com.example.game.GameViewModel
import com.example.game.TrackLoopShape
import com.example.game.trackShapeForLevel
import com.example.game.vehicleLengthForCapacity
import com.example.ui.components.BoardUnlockedDialog
import com.example.ui.components.BoosterPurchaseDialog
import com.example.ui.components.CoinPill
import com.example.ui.components.ConveyorTrackView
import com.example.ui.components.HelpDialog
import com.example.ui.components.LevelWinConfettiOverlay
import com.example.ui.components.LoseLevelDialog
import com.example.ui.components.MysteryTruckUnlockedDialog
import com.example.ui.components.NotEnoughCoinsBannerOverlay
import com.example.ui.components.ParkingLotCanvas
import com.example.ui.components.PauseDialog
import com.example.ui.components.PlayfieldEffectsOverlay
import com.example.ui.components.RefreshUnlockedDialog
import com.example.ui.components.RemoveUnlockedDialog
import com.example.ui.components.ShopDialog
import com.example.ui.components.UnlockSlotDialog
import com.example.ui.components.WaitingSlotsRow
import com.example.ui.components.WinLevelDialog
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.LilitaOneFontFamily

@Composable
fun GameScreen(
  uiState: GameUiState,
  viewModel: GameViewModel,
  onNavigateHome: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler {
    when {
      uiState.showBoardUnlockedPopup && uiState.levelNumber == 1 ->
        viewModel.confirmBoardUnlockedAndStartNextLevel()
      uiState.showRefreshUnlockedPopup && uiState.levelNumber == 2 ->
        viewModel.confirmRefreshUnlockedAndStartNextLevel()
      uiState.showMysteryTruckUnlockedPopup && uiState.levelNumber == 3 ->
        viewModel.confirmMysteryTruckUnlockedAndStartNextLevel()
      uiState.showRemoveUnlockedPopup && uiState.levelNumber == 4 ->
        viewModel.confirmRemoveUnlockedAndStartNextLevel()
      uiState.showHelpDialog -> viewModel.toggleHelp(false)
      uiState.showMainShopDialog -> viewModel.toggleMainShop(false)
      uiState.activeBoosterShop != null -> viewModel.dismissBoosterShop()
      uiState.activeSlotUnlockIndex != null -> viewModel.dismissSlotUnlock()
      uiState.isVipSelectionActive -> viewModel.cancelVipSelection()
      uiState.outcome == GameOutcome.PAUSED -> viewModel.resumeGame()
      uiState.outcome == GameOutcome.PLAYING -> viewModel.pauseGame()
      else -> onNavigateHome()
    }
  }

  var isScreenHeld by remember { mutableStateOf(false) }
  val canBoostSpeed =
    uiState.outcome == GameOutcome.PLAYING &&
      !uiState.showHelpDialog &&
      !uiState.showMainShopDialog &&
      uiState.activeBoosterShop == null &&
      uiState.activeSlotUnlockIndex == null &&
      !uiState.isVipSelectionActive
  val isSpeedBoosted = isScreenHeld && canBoostSpeed

  LaunchedEffect(isSpeedBoosted) {
    viewModel.setSpeedBoosted(isSpeedBoosted)
  }

  LaunchedEffect(uiState.outcome) {
    if (uiState.outcome != GameOutcome.PLAYING) return@LaunchedEffect
    var lastFrameNanos = withFrameNanos { it }
    while (true) {
      val nowNanos = withFrameNanos { it }
      val dt = ((nowNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
      lastFrameNanos = nowNanos
      viewModel.onFrame(dt)
    }
  }

  val context = LocalContext.current.applicationContext
  LaunchedEffect(uiState.levelNumber, uiState.isOrthographicLot, uiState.uprightMysteryGlyph, uiState.vehicles.isNotEmpty()) {
    if (!uiState.isOrthographicLot || uiState.vehicles.isEmpty()) return@LaunchedEffect
    val assets = AssetManager.getInstance(context)
    val specs = buildList {
      for (v in uiState.vehicles) {
        add(AssetManager.OrthoSpriteSpec(v.color, v.lengthInCells, v.widthInCells, v.isMystery, uiState.uprightMysteryGlyph))
        if (v.isMystery) {
          add(AssetManager.OrthoSpriteSpec(v.color, v.lengthInCells, v.widthInCells, false, uiState.uprightMysteryGlyph))
        }
      }
      for (t in uiState.tunnels) {
        for (q in t.queue) {
          add(AssetManager.OrthoSpriteSpec(q.color, vehicleLengthForCapacity(q.capacity), 0.84f, false))
        }
      }
    }
    withContext(Dispatchers.Default) {
      assets.prewarmOrthoBusSprites(specs)
    }
  }

  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner, viewModel) {
    val observer =
      LifecycleEventObserver { _, event ->
        when (event) {
          Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
            viewModel.pauseHelicopterAudio()
            viewModel.saveMidLevelProgressIfActive()
          }
          Lifecycle.Event.ON_RESUME -> viewModel.resumeHelicopterAudioIfActive()
          else -> {}
        }
      }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
      viewModel.setSpeedBoosted(false)
      viewModel.pauseHelicopterAudio()
    }
  }

  BoxWithConstraints(
    modifier =
      modifier
        .fillMaxSize()
        .background(Color(0xFF00B8FF))
        .pointerInput(Unit) {
          awaitPointerEventScope {
            while (true) {
              val event = awaitPointerEvent(PointerEventPass.Initial)
              isScreenHeld = event.changes.any { it.pressed }
            }
          }
        }
  ) {
    val screenH = maxHeight

    // 1. Clean full-bleed gameplay background (sky + clouds, green park strip, waiting bays, curbs & corner bushes)
    Image(
      painter = painterResource(id = R.drawable.game_play_bg_clean),
      contentDescription = null,
      contentScale = ContentScale.FillBounds,
      modifier = Modifier.fillMaxSize(),
    )

    // 2. Glossy navy road loop & entry arms (Level 1 = oval, Level 4 = heart loop, Level 5 = boot loop, Level 2/3/6+ = rounded-oval)
    val trackShape = trackShapeForLevel(uiState.levelNumber)
    val roadBoxHeightFraction =
      when (trackShape) {
        TrackLoopShape.LEVEL1_OVAL -> 0.319f
        TrackLoopShape.LEVEL2_ROUNDED_OVAL -> 0.320f
        TrackLoopShape.LEVEL4_HEART_LOOP -> 0.324f
        TrackLoopShape.LEVEL5_BOOT_LOOP -> 0.324f
        TrackLoopShape.LEVEL7_EYE_LOOP -> 0.326f
        TrackLoopShape.LEVEL8_TRIANGLE_LOOP -> 0.326f
      }
    val roadDrawableId =
      when (trackShape) {
        TrackLoopShape.LEVEL1_OVAL -> R.drawable.game_oval_road_loop_v3
        TrackLoopShape.LEVEL2_ROUNDED_OVAL -> R.drawable.game_rounded_road_loop_level2
        TrackLoopShape.LEVEL4_HEART_LOOP -> R.drawable.game_road_loop_level4
        TrackLoopShape.LEVEL5_BOOT_LOOP -> R.drawable.game_road_loop_level5
        TrackLoopShape.LEVEL7_EYE_LOOP -> R.drawable.game_rounded_road_loop_level2
        TrackLoopShape.LEVEL8_TRIANGLE_LOOP -> R.drawable.game_road_loop_level8
      }
    Box(
      modifier =
        Modifier
          .align(Alignment.TopCenter)
          .fillMaxWidth()
          .height(screenH * roadBoxHeightFraction)
          .clipToBounds(),
    ) {
      Image(
        painter = painterResource(id = roadDrawableId),
        contentDescription = null,
        contentScale = ContentScale.FillBounds,
        modifier = Modifier.fillMaxSize(),
      )
      AnimatedRoadBeltDashes(
        isPlaying = uiState.outcome == GameOutcome.PLAYING,
        isSpeedBoosted = isSpeedBoosted,
        trackShape = trackShape,
        modifier = Modifier.fillMaxSize(),
      )
    }

    ConveyorTrackView(
      passengers = uiState.passengers,
      conveyorOffsetPx = uiState.conveyorOffsetPx,
      remainingCount = uiState.passengers.size,
      showLaneDebug = uiState.showLaneDebug,
      onViewportSized = { wDp, hDp -> viewModel.updateLaneViewport(wDp, hDp) },
      drawRoadDashes = false,
      passengerSizeScale = uiState.passengerSizeScale,
      passengerHeadScale = uiState.passengerHeadScale,
      passengerWidthScale = uiState.passengerWidthScale,
      passengerHeightScale = uiState.passengerHeightScale,
      trackShape = trackShape,
      modifier = Modifier.fillMaxSize(),
    )

    // 3. Waiting bays + Middle Parking Lot (3D isometric buses + tutorial hand) + driving/particles overlay
    WaitingSlotsRow(
      slots = uiState.slots,
      vehicles = uiState.vehicles,
      jumpingPassengers = uiState.jumpingPassengers,
      isVipSelectionActive = uiState.isVipSelectionActive,
      onSlotTap = { slotIdx -> viewModel.onSlotTapped(slotIdx) },
      modifier = Modifier.fillMaxSize(),
    )

    ParkingLotCanvas(
      gridCols = uiState.gridCols,
      gridRows = uiState.gridRows,
      vehicles = uiState.vehicles,
      tunnels = uiState.tunnels,
      tutorialVehicleId = uiState.tutorialVehicleId,
      onLotTap = { gx, gy -> viewModel.onLotTap(gx, gy) },
      isOrthographicLot = uiState.isOrthographicLot,
      isVipSelectionActive = uiState.isVipSelectionActive,
      uprightMysteryGlyph = uiState.uprightMysteryGlyph,
      modifier =
        Modifier
          .align(Alignment.TopCenter)
          .padding(top = screenH * 0.452f)
          .fillMaxWidth()
          .height(screenH * 0.455f),
    )

    PlayfieldEffectsOverlay(
      vehicles = uiState.vehicles,
      gridCols = uiState.gridCols,
      gridRows = uiState.gridRows,
      jumpingPassengers = uiState.jumpingPassengers,
      particles = uiState.particles,
      floatingTexts = uiState.floatingTexts,
      totalSlots = uiState.slots.size,
      isOrthographicLot = uiState.isOrthographicLot,
      vipHelicopter = uiState.vipHelicopter,
      uprightMysteryGlyph = uiState.uprightMysteryGlyph,
      passengerSizeScale = uiState.passengerSizeScale,
      passengerHeadScale = uiState.passengerHeadScale,
      passengerWidthScale = uiState.passengerWidthScale,
      passengerHeightScale = uiState.passengerHeightScale,
      modifier = Modifier.fillMaxSize(),
    )

    val screenW = maxWidth
    val hudW = minOf(screenW, 560.dp)
    val safeTop =
      maxOf(
        WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
        WindowInsets.displayCutout.asPaddingValues().calculateTopPadding(),
      )
    val levelTop = maxOf(screenH * 0.049f, safeTop + 6.dp)
    val sideRowTop = levelTop + screenH * 0.030f
    val sideMargin = hudW * 0.018f
    val levelW = hudW * 0.292f
    val levelH = levelW / 3.00f
    val coinW = hudW * 0.314f
    val coinVisualH = coinW * (108f / 363f)
    val coinTouchH = maxOf(coinVisualH, 48.dp)
    val pauseVisualW = hudW * 0.092f
    val pauseVisualH = pauseVisualW / 1.116f

    // 5. TOP HUD: Level N Banner (top-center) + Coins (left, lower) + Cyan Pause (right, lower)
    AnimatedVisibility(
      visible = !uiState.isVipSelectionActive,
      enter = fadeIn(tween(220)),
      exit = fadeOut(tween(180)),
      modifier =
        Modifier
          .align(Alignment.TopCenter)
          .width(hudW)
          .padding(horizontal = sideMargin),
    ) {
      Box(modifier = Modifier.fillMaxWidth()) {
      CoinPill(
        coins = uiState.coins,
        onAddClick = { viewModel.toggleMainShop(true) },
        pillWidth = coinW,
        modifier =
          Modifier
            .align(Alignment.TopStart)
            .padding(top = (sideRowTop - (coinTouchH - coinVisualH) * 0.5f).coerceAtLeast(0.dp)),
      )

      Box(
        modifier =
          Modifier
            .align(Alignment.TopCenter)
            .padding(top = levelTop)
            .width(levelW)
            .height(levelH)
            .testTag("level_banner"),
        contentAlignment = Alignment.Center,
      ) {
        if (uiState.levelNumber == 1) {
          Image(
            painter = painterResource(id = R.drawable.btn_hud_level),
            contentDescription = "Level 1",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          Image(
            painter = painterResource(id = R.drawable.btn_hud_level_blank),
            contentDescription = "Level ${uiState.levelNumber}",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
          )
          val levelText = "Level ${uiState.levelNumber}"
          val sizeFactor =
            when {
              uiState.levelNumber >= 100 -> 0.45f
              uiState.levelNumber >= 10 -> 0.51f
              else -> 0.56f
            }
          val levelTextStyle =
            MaterialTheme.typography.titleMedium.copy(
              fontFamily = LilitaOneFontFamily,
              fontSize = (levelH.value * sizeFactor).coerceIn(15f, 26f).sp,
              fontWeight = FontWeight.Normal,
              letterSpacing = 0.2.sp,
            )
          Text(
            text = levelText,
            style = levelTextStyle.copy(drawStyle = Stroke(width = 7.5f, join = StrokeJoin.Round)),
            color = Color(0xFF020F47),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.offset(y = 1.dp),
          )
          Text(
            text = levelText,
            style = levelTextStyle.copy(drawStyle = Stroke(width = 6.5f, join = StrokeJoin.Round)),
            color = Color(0xFF051C70),
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.offset(y = (-0.5).dp),
          )
          Text(
            text = levelText,
            style = levelTextStyle,
            color = Color.White,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.offset(y = (-0.5).dp),
          )
        }
      }

      Box(
        modifier =
          Modifier
            .align(Alignment.TopEnd)
            .padding(top = (sideRowTop - (48.dp - pauseVisualH) * 0.5f).coerceAtLeast(0.dp))
            .size(48.dp)
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
              onClick = { viewModel.pauseGame() },
            )
            .testTag("pause_button"),
        contentAlignment = Alignment.CenterEnd,
      ) {
        Image(
          painter = painterResource(id = R.drawable.btn_hud_pause),
          contentDescription = "Pause",
          contentScale = ContentScale.Fit,
          modifier = Modifier.size(width = pauseVisualW, height = pauseVisualH),
        )
      }
      }
    }

    // VIP Airlift instruction banner sliding in from the right edge when VIP is armed
    AnimatedVisibility(
      visible = uiState.isVipSelectionActive && uiState.outcome == GameOutcome.PLAYING,
      enter = slideInHorizontally(animationSpec = tween(320)) { it } + fadeIn(tween(240)),
      exit = slideOutHorizontally(animationSpec = tween(240)) { it } + fadeOut(tween(180)),
      modifier =
        Modifier
          .align(Alignment.TopCenter)
          .padding(top = maxOf(screenH * 0.068f, safeTop + 12.dp)),
    ) {
      val bannerW = hudW * 0.88f
      val bannerH = bannerW * (317f / 787f)
      val closeTouchSize = maxOf(48.dp, bannerW * 0.145f)
      Box(
        modifier =
          Modifier
            .size(width = bannerW, height = bannerH)
            .testTag("vip_selection_banner"),
      ) {
        Image(
          painter = painterResource(id = R.drawable.banner_vip_airlift_tutorial),
          contentDescription = "Tap a truck to airlift it into the VIP slot.",
          contentScale = ContentScale.Fit,
          modifier = Modifier.fillMaxSize(),
        )
        Box(
          modifier =
            Modifier
              .offset(
                x = bannerW * 0.922f - closeTouchSize * 0.5f,
                y = bannerH * 0.189f - closeTouchSize * 0.5f,
              )
              .size(closeTouchSize)
              .clip(CircleShape)
              .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { viewModel.cancelVipSelection() },
              )
              .semantics { contentDescription = "Close VIP banner" }
              .testTag("vip_selection_banner_close"),
        )
      }
    }

    // 6. ZONE 3: Bottom Booster Bar with the 3 locked level buttons (Lv.2, Lv.3, Lv.5)
    AnimatedVisibility(
      visible = !uiState.isVipSelectionActive,
      enter = slideInVertically(animationSpec = tween(260)) { it } + fadeIn(tween(220)),
      exit = slideOutVertically(animationSpec = tween(260)) { it } + fadeOut(tween(200)),
      modifier =
        Modifier
          .align(Alignment.BottomCenter)
          .windowInsetsPadding(WindowInsets.navigationBars)
          .widthIn(max = 460.dp)
          .fillMaxWidth()
          .padding(horizontal = 24.dp, vertical = 10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (uiState.levelNumber >= 2) {
          UnlockedBoardBoosterButton(
            ownedCount = uiState.boardBoosters,
            showTutorialHand = uiState.showBoardBoosterHand,
            onClick = { viewModel.onBoosterTapped(BoosterType.BOARD) },
          )
        } else {
          LockedBoosterButton(
            drawableRes = R.drawable.btn_booster_lock_lv2,
            contentDescription = "Locked until Level 2",
            testTag = "booster_board_locked",
          )
        }

        if (uiState.levelNumber >= 3) {
          UnlockedRefreshBoosterButton(
            ownedCount = uiState.refreshBoosters,
            showTutorialHand = uiState.showRefreshBoosterHand,
            onClick = { viewModel.onBoosterTapped(BoosterType.REFRESH) },
          )
        } else {
          LockedBoosterButton(
            drawableRes = R.drawable.btn_booster_lock_lv3,
            contentDescription = "Locked until Level 3",
            testTag = "booster_refresh_locked",
          )
        }

        if (uiState.levelNumber >= 5) {
          UnlockedVipBoosterButton(
            ownedCount = uiState.vipBoosters,
            showTutorialHand = uiState.showVipBoosterHand,
            isSelected = uiState.isVipSelectionActive,
            onClick = { viewModel.onBoosterTapped(BoosterType.VIP_SLOT) },
          )
        } else {
          LockedBoosterButton(
            drawableRes = R.drawable.btn_booster_lock_lv5,
            contentDescription = "Locked until Level 5",
            testTag = "booster_vip_locked",
          )
        }
      }
    }

    val bannerMessage = uiState.statusBannerText
    AnimatedVisibility(
      visible = bannerMessage != null && uiState.outcome == GameOutcome.PLAYING,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier =
        Modifier
          .align(Alignment.BottomCenter)
          .windowInsetsPadding(WindowInsets.navigationBars)
          .padding(bottom = 84.dp),
    ) {
      Box(
        modifier =
          Modifier
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0xE614224A))
            .border(2.dp, GoldCoin, RoundedCornerShape(18.dp))
            .padding(horizontal = 16.dp, vertical = 7.dp)
            .testTag("game_status_banner"),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = bannerMessage.orEmpty(),
          style =
            MaterialTheme.typography.labelLarge.copy(
              fontFamily = FredokaFontFamily,
              fontSize = 13.sp,
              fontWeight = FontWeight.Bold,
            ),
          color = Color.White,
        )
      }
    }

    // 8. Pause / Settings full-screen dark dim overlay + glossy Settings card
    AnimatedVisibility(
      visible = uiState.outcome == GameOutcome.PAUSED,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.fillMaxSize(),
    ) {
      PauseDialog(
        soundEnabled = uiState.soundEnabled,
        vibrationEnabled = uiState.vibrationEnabled,
        cloudSaveEnabled = uiState.cloudSaveEnabled,
        languageLabel = uiState.languageLabel,
        passengerSizeScale = uiState.passengerSizeScale,
        passengerHeadScale = uiState.passengerHeadScale,
        passengerWidthScale = uiState.passengerWidthScale,
        passengerHeightScale = uiState.passengerHeightScale,
        currentLevel = uiState.levelNumber,
        onToggleSound = { viewModel.toggleSound(it) },
        onToggleVibration = { viewModel.toggleVibration(it) },
        onToggleCloudSave = { viewModel.toggleCloudSave(it) },
        onCycleLanguage = { viewModel.cycleLanguage() },
        onChangePassengerSize = { viewModel.setPassengerSizeScale(it) },
        onChangePassengerHeadScale = { viewModel.setPassengerHeadScale(it) },
        onChangePassengerWidthScale = { viewModel.setPassengerWidthScale(it) },
        onChangePassengerHeightScale = { viewModel.setPassengerHeightScale(it) },
        onResetPassengerTuning = { viewModel.resetPassengerTuning() },
        onOpenSupport = { viewModel.toggleHelp(true) },
        onResume = { viewModel.resumeGame() },
        onRestart = { viewModel.restartLevel() },
        onSelectLevel = { level -> viewModel.jumpToLevel(level) },
        onHome = onNavigateHome,
      )
    }

    // 9. Win / Level Complete full-screen dark dim overlay + glossy reward panel
    AnimatedVisibility(
      visible =
        uiState.outcome == GameOutcome.WON &&
          !uiState.showBoardUnlockedPopup &&
          !uiState.showRefreshUnlockedPopup &&
          !uiState.showMysteryTruckUnlockedPopup &&
          !uiState.showRemoveUnlockedPopup,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.fillMaxSize(),
    ) {
      WinLevelDialog(
        levelNumber = uiState.levelNumber,
        stars = uiState.starsEarned,
        onNextLevel = { viewModel.nextLevel() },
        onClaimBonusAndNext = { viewModel.claimWinBonusAndNext(400) },
        onHome = onNavigateHome,
      )
    }

    // 10. Level 1 -> Level 2 "Board UNLOCKED!" card with glossy green OK button
    AnimatedVisibility(
      visible = uiState.showBoardUnlockedPopup && uiState.levelNumber == 1,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.fillMaxSize(),
    ) {
      BoardUnlockedDialog(
        onConfirmOk = { viewModel.confirmBoardUnlockedAndStartNextLevel() },
      )
    }

    // 11. Level 2 -> Level 3 "Refresh UNLOCKED!" card with glossy green OK button
    AnimatedVisibility(
      visible = uiState.showRefreshUnlockedPopup && uiState.levelNumber == 2,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.fillMaxSize(),
    ) {
      RefreshUnlockedDialog(
        onConfirmOk = { viewModel.confirmRefreshUnlockedAndStartNextLevel() },
      )
    }

    // 11b. Level 3 -> Level 4 "Mystery Truck UNLOCKED!" card
    AnimatedVisibility(
      visible = uiState.showMysteryTruckUnlockedPopup && uiState.levelNumber == 3,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.fillMaxSize(),
    ) {
      MysteryTruckUnlockedDialog(
        onDismiss = { viewModel.confirmMysteryTruckUnlockedAndStartNextLevel() },
      )
    }

    // 11c. Level 4 -> Level 5 "Remove UNLOCKED!" card (bottom OK button space left open)
    AnimatedVisibility(
      visible = uiState.showRemoveUnlockedPopup && uiState.levelNumber == 4,
      enter = fadeIn(),
      exit = fadeOut(),
      modifier = Modifier.fillMaxSize(),
    ) {
      RemoveUnlockedDialog(
        onDismiss = { viewModel.confirmRemoveUnlockedAndStartNextLevel() },
      )
    }

    // 12. Full-screen confetti burst above game & win popup (strictly touch-transparent)
    LevelWinConfettiOverlay(
      visible =
        uiState.outcome == GameOutcome.WON &&
          !uiState.showBoardUnlockedPopup &&
          !uiState.showRefreshUnlockedPopup &&
          !uiState.showMysteryTruckUnlockedPopup &&
          !uiState.showRemoveUnlockedPopup,
      celebrationKey = uiState.levelNumber,
      modifier = Modifier.fillMaxSize(),
    )
    NotEnoughCoinsBannerOverlay(
      visible = uiState.showNotEnoughCoinsBanner,
      eventId = uiState.notEnoughCoinsEventId,
      modifier = Modifier.align(Alignment.Center).zIndex(50f),
    )
  }

  // Modal Dialogs
  if (uiState.outcome == GameOutcome.LOST) {
    LoseLevelDialog(
      levelNumber = uiState.levelNumber,
      coins = uiState.coins,
      notice = uiState.shopNotice,
      showNotEnoughCoins = uiState.showNotEnoughCoinsBanner,
      notEnoughCoinsEventId = uiState.notEnoughCoinsEventId,
      onRetry = { viewModel.restartLevel() },
      onRevive = { viewModel.reviveOnLose() },
      onReviveFree = { viewModel.reviveFreeOnLose() },
      onHome = onNavigateHome,
    )
  }

  if (uiState.showHelpDialog) {
    HelpDialog(onDismiss = { viewModel.toggleHelp(false) })
  }

  val activeBooster = uiState.activeBoosterShop
  if (activeBooster != null) {
    BoosterPurchaseDialog(
      booster = activeBooster,
      coins = uiState.coins,
      notice = uiState.shopNotice,
      showNotEnoughCoins = uiState.showNotEnoughCoinsBanner,
      notEnoughCoinsEventId = uiState.notEnoughCoinsEventId,
      onGetFree = { viewModel.claimFreeBooster(activeBooster) },
      onBuy = { viewModel.buyAndUseBooster(activeBooster) },
      onDismiss = { viewModel.dismissBoosterShop() },
    )
  }

  val unlockSlotIdx = uiState.activeSlotUnlockIndex
  if (unlockSlotIdx != null) {
    UnlockSlotDialog(
      onConfirm = { viewModel.confirmUnlockSlot(unlockSlotIdx) },
      onDismiss = { viewModel.dismissSlotUnlock() },
    )
  }

  if (uiState.showMainShopDialog) {
    ShopDialog(
      coins = uiState.coins,
      boardCount = uiState.boardBoosters,
      refreshCount = uiState.refreshBoosters,
      vipCount = uiState.vipBoosters,
      notice = uiState.shopNotice,
      showNotEnoughCoins = uiState.showNotEnoughCoinsBanner,
      notEnoughCoinsEventId = uiState.notEnoughCoinsEventId,
      onBuyBooster = { viewModel.buyBoosterFromShop(it) },
      onClaimFreeCoins = { viewModel.addBonusCoins(100) },
      onDismiss = { viewModel.toggleMainShop(false) },
    )
  }
}

@Composable
private fun UnlockedBoardBoosterButton(
  ownedCount: Int,
  showTutorialHand: Boolean,
  onClick: () -> Unit,
) {
  val interaction = remember { MutableInteractionSource() }
  val pressed by interaction.collectIsPressedAsState()
  val pressScale by animateFloatAsState(if (pressed) 0.92f else 1f, spring(), label = "board_btn_scale")
  val handBitmap = ImageBitmap.imageResource(id = R.drawable.ic_tutorial_hand)
  val handPulseTransition = rememberInfiniteTransition(label = "board_hand_pulse")
  val handBob by
    handPulseTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(460), RepeatMode.Reverse),
      label = "board_hand_bob",
    )

  Box(
    modifier =
      Modifier
        .size(58.dp)
        .scale(pressScale)
        .clickable(interactionSource = interaction, indication = null, onClick = onClick)
        .testTag("booster_board_button"),
    contentAlignment = Alignment.Center,
  ) {
    // Glossy rounded square frame matching the Lv.3 / Lv.5 button footprint
    Box(
      modifier =
        Modifier
          .size(54.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(
            Brush.verticalGradient(
              colors = listOf(Color(0xFFFFB21A), Color(0xFFF36F00)),
            )
          )
          .border(2.dp, Color.White, RoundedCornerShape(14.dp)),
      contentAlignment = Alignment.Center,
    ) {
      Image(
        painter = painterResource(id = R.drawable.btn_booster_board_icon),
        contentDescription = "Board Passengers",
        contentScale = ContentScale.Fit,
        modifier = Modifier.fillMaxSize(0.95f),
      )
    }

    // Green count badge when owned, or glossy red '+' badge when count is 0
    Box(
      modifier = Modifier.align(Alignment.BottomEnd).size(21.dp),
      contentAlignment = Alignment.Center,
    ) {
      if (ownedCount == 1) {
        Image(
          painter = painterResource(id = R.drawable.badge_booster_green_1),
          contentDescription = "1 available",
          contentScale = ContentScale.Fit,
          modifier = Modifier.fillMaxSize(),
        )
      } else if (ownedCount > 1) {
        Image(
          painter = painterResource(id = R.drawable.badge_booster_green_empty),
          contentDescription = "$ownedCount available",
          contentScale = ContentScale.Fit,
          modifier = Modifier.fillMaxSize(),
        )
        val countStyle =
          MaterialTheme.typography.labelLarge.copy(
            fontFamily = FredokaFontFamily,
            fontSize = if (ownedCount >= 10) 9.sp else 12.sp,
            fontWeight = FontWeight.ExtraBold,
          )
        Text(
          text = ownedCount.toString(),
          style = countStyle.copy(drawStyle = Stroke(width = 4f, join = StrokeJoin.Round)),
          color = Color(0xFF0D3E00),
          maxLines = 1,
        )
        Text(
          text = ownedCount.toString(),
          style = countStyle,
          color = Color.White,
          maxLines = 1,
        )
      } else {
        Image(
          painter = painterResource(id = R.drawable.badge_booster_red_plus),
          contentDescription = "Get more Board boosters",
          contentScale = ContentScale.Fit,
          modifier = Modifier.fillMaxSize(),
        )
      }
    }

    // Pulsing tutorial hand pointer shown after clicking OK on "Board UNLOCKED!"
    if (showTutorialHand) {
      Canvas(
        modifier =
          Modifier
            .fillMaxSize()
            .testTag("booster_board_tutorial_hand"),
      ) {
        val center = Offset(size.width * 0.5f, size.height * 0.5f)
        drawCircle(
          color = GoldCoin.copy(alpha = 0.85f - 0.42f * handBob),
          radius = size.minDimension * (0.48f + 0.10f * handBob),
          center = center,
          style = Stroke(width = 3.5.dp.toPx()),
        )

        val handW = 44.dp.toPx()
        val handH = handW * (handBitmap.height.toFloat() / handBitmap.width.toFloat())
        val hoverOffsetX = (10f - 8f * handBob).dp.toPx()
        val hoverOffsetY = (-6f + 8f * handBob).dp.toPx()
        val tapScale = 1.06f - 0.14f * handBob
        val tapTilt = 4f - 7f * handBob
        val tipX = center.x + hoverOffsetX
        val tipY = center.y + hoverOffsetY

        withTransform({
          translate(left = tipX, top = tipY)
          rotate(degrees = tapTilt, pivot = Offset.Zero)
          scale(scaleX = tapScale, scaleY = tapScale, pivot = Offset.Zero)
        }) {
          drawImage(
            image = handBitmap,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(handBitmap.width, handBitmap.height),
            dstOffset = IntOffset(-(handW * 0.10f).roundToInt(), -(handH * 0.10f).roundToInt()),
            dstSize = IntSize(handW.roundToInt(), handH.roundToInt()),
            filterQuality = FilterQuality.High,
          )
        }
      }
    }
  }
}

@Composable
private fun UnlockedRefreshBoosterButton(
  ownedCount: Int,
  showTutorialHand: Boolean,
  onClick: () -> Unit,
) {
  val interaction = remember { MutableInteractionSource() }
  val pressed by interaction.collectIsPressedAsState()
  val pressScale by animateFloatAsState(if (pressed) 0.92f else 1f, spring(), label = "refresh_btn_scale")
  val handBitmap = ImageBitmap.imageResource(id = R.drawable.ic_tutorial_hand)
  val handPulseTransition = rememberInfiniteTransition(label = "refresh_hand_pulse")
  val handBob by
    handPulseTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(460), RepeatMode.Reverse),
      label = "refresh_hand_bob",
    )

  Box(
    modifier =
      Modifier
        .size(60.dp)
        .scale(pressScale)
        .clickable(interactionSource = interaction, indication = null, onClick = onClick)
        .testTag("booster_refresh_button"),
    contentAlignment = Alignment.Center,
  ) {
    Image(
      painter = painterResource(id = R.drawable.btn_booster_refresh_icon),
      contentDescription = "Refresh Positions",
      contentScale = ContentScale.Fit,
      modifier = Modifier.size(55.dp),
    )

    // Green count badge (2nd button from pair) with chunky outlined count text (1st button style)
    // when owned >= 1, or the glossy red '+' badge when count is 0.
    Box(
      modifier = Modifier.align(Alignment.BottomEnd).size(22.dp),
      contentAlignment = Alignment.Center,
    ) {
      if (ownedCount >= 1) {
        Image(
          painter = painterResource(id = R.drawable.badge_booster_green_empty_custom),
          contentDescription = "$ownedCount available",
          contentScale = ContentScale.Fit,
          modifier = Modifier.fillMaxSize(),
        )
        val countStyle =
          MaterialTheme.typography.labelLarge.copy(
            fontFamily = LilitaOneFontFamily,
            fontSize = if (ownedCount >= 10) 11.sp else 14.sp,
            fontWeight = FontWeight.Normal,
          )
        Text(
          text = ownedCount.toString(),
          style = countStyle.copy(drawStyle = Stroke(width = 5.0f, join = StrokeJoin.Round)),
          color = Color(0xFF0A3B00),
          maxLines = 1,
          softWrap = false,
          modifier = Modifier.offset(y = (-0.5).dp),
        )
        Text(
          text = ownedCount.toString(),
          style = countStyle,
          color = Color.White,
          maxLines = 1,
          softWrap = false,
          modifier = Modifier.offset(y = (-0.5).dp),
        )
      } else {
        Image(
          painter = painterResource(id = R.drawable.badge_booster_red_plus_custom),
          contentDescription = "Get more Refresh boosters",
          contentScale = ContentScale.Fit,
          modifier = Modifier.fillMaxSize(),
        )
      }
    }

    // Pulsing tutorial hand pointer shown after clicking OK on "Refresh UNLOCKED!"
    if (showTutorialHand) {
      Canvas(
        modifier =
          Modifier
            .fillMaxSize()
            .testTag("booster_refresh_tutorial_hand"),
      ) {
        val center = Offset(size.width * 0.5f, size.height * 0.5f)
        drawCircle(
          color = GoldCoin.copy(alpha = 0.85f - 0.42f * handBob),
          radius = size.minDimension * (0.48f + 0.10f * handBob),
          center = center,
          style = Stroke(width = 3.5.dp.toPx()),
        )

        val handW = 44.dp.toPx()
        val handH = handW * (handBitmap.height.toFloat() / handBitmap.width.toFloat())
        val hoverOffsetX = (10f - 8f * handBob).dp.toPx()
        val hoverOffsetY = (-6f + 8f * handBob).dp.toPx()
        val tapScale = 1.06f - 0.14f * handBob
        val tapTilt = 4f - 7f * handBob
        val tipX = center.x + hoverOffsetX
        val tipY = center.y + hoverOffsetY

        withTransform({
          translate(left = tipX, top = tipY)
          rotate(degrees = tapTilt, pivot = Offset.Zero)
          scale(scaleX = tapScale, scaleY = tapScale, pivot = Offset.Zero)
        }) {
          drawImage(
            image = handBitmap,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(handBitmap.width, handBitmap.height),
            dstOffset = IntOffset(-(handW * 0.10f).roundToInt(), -(handH * 0.10f).roundToInt()),
            dstSize = IntSize(handW.roundToInt(), handH.roundToInt()),
            filterQuality = FilterQuality.High,
          )
        }
      }
    }
  }
}

@Composable
private fun UnlockedVipBoosterButton(
  ownedCount: Int,
  showTutorialHand: Boolean,
  isSelected: Boolean = false,
  onClick: () -> Unit,
) {
  val interaction = remember { MutableInteractionSource() }
  val pressed by interaction.collectIsPressedAsState()
  val pressScale by animateFloatAsState(if (pressed) 0.92f else 1f, spring(), label = "vip_btn_scale")
  val handBitmap = ImageBitmap.imageResource(id = R.drawable.ic_tutorial_hand)
  val handPulseTransition = rememberInfiniteTransition(label = "vip_hand_pulse")
  val handBob by
    handPulseTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec = infiniteRepeatable(tween(460), RepeatMode.Reverse),
      label = "vip_hand_bob",
    )

  Box(
    modifier =
      Modifier
        .size(60.dp)
        .scale(pressScale)
        .clickable(interactionSource = interaction, indication = null, onClick = onClick)
        .testTag("booster_vip_button"),
    contentAlignment = Alignment.Center,
  ) {
    Image(
      painter = painterResource(id = R.drawable.btn_booster_vip_icon),
      contentDescription = "VIP Helicopter",
      contentScale = ContentScale.FillBounds,
      modifier = Modifier.size(width = 55.dp, height = 53.35.dp),
    )

    Box(
      modifier = Modifier.align(Alignment.BottomEnd).size(22.dp),
      contentAlignment = Alignment.Center,
    ) {
      if (ownedCount >= 1) {
        Image(
          painter = painterResource(id = R.drawable.badge_booster_green_empty_custom),
          contentDescription = "$ownedCount available",
          contentScale = ContentScale.Fit,
          modifier = Modifier.fillMaxSize(),
        )
        val strokePx = with(LocalDensity.current) { 2.5.dp.toPx() }
        val countStyle =
          MaterialTheme.typography.labelLarge.copy(
            fontFamily = LilitaOneFontFamily,
            fontSize = if (ownedCount >= 10) 11.5.sp else 15.5.sp,
            fontWeight = FontWeight.Normal,
          )
        Text(
          text = ownedCount.toString(),
          style =
            countStyle.copy(
              drawStyle = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round),
            ),
          color = Color(0xFF014A01),
          maxLines = 1,
          softWrap = false,
          modifier = Modifier.offset(y = (-0.5).dp),
        )
        Text(
          text = ownedCount.toString(),
          style = countStyle,
          color = Color.White,
          maxLines = 1,
          softWrap = false,
          modifier = Modifier.offset(y = (-0.5).dp),
        )
      } else {
        Image(
          painter = painterResource(id = R.drawable.badge_booster_red_plus_custom),
          contentDescription = "Get more VIP boosters",
          contentScale = ContentScale.Fit,
          modifier = Modifier.fillMaxSize(),
        )
      }
    }

    // Pulsing tutorial hand pointer shown after clicking OK on "Remove UNLOCKED!"
    if (showTutorialHand) {
      Canvas(
        modifier =
          Modifier
            .fillMaxSize()
            .testTag("booster_vip_tutorial_hand"),
      ) {
        val center = Offset(size.width * 0.5f, size.height * 0.5f)
        drawCircle(
          color = GoldCoin.copy(alpha = 0.85f - 0.42f * handBob),
          radius = size.minDimension * (0.48f + 0.10f * handBob),
          center = center,
          style = Stroke(width = 3.5.dp.toPx()),
        )

        val handW = 44.dp.toPx()
        val handH = handW * (handBitmap.height.toFloat() / handBitmap.width.toFloat())
        val hoverOffsetX = (10f - 8f * handBob).dp.toPx()
        val hoverOffsetY = (-6f + 8f * handBob).dp.toPx()
        val tapScale = 1.06f - 0.14f * handBob
        val tapTilt = 4f - 7f * handBob
        val tipX = center.x + hoverOffsetX
        val tipY = center.y + hoverOffsetY

        withTransform({
          translate(left = tipX, top = tipY)
          rotate(degrees = tapTilt, pivot = Offset.Zero)
          scale(scaleX = tapScale, scaleY = tapScale, pivot = Offset.Zero)
        }) {
          drawImage(
            image = handBitmap,
            srcOffset = IntOffset.Zero,
            srcSize = IntSize(handBitmap.width, handBitmap.height),
            dstOffset = IntOffset(-(handW * 0.10f).roundToInt(), -(handH * 0.10f).roundToInt()),
            dstSize = IntSize(handW.roundToInt(), handH.roundToInt()),
            filterQuality = FilterQuality.High,
          )
        }
      }
    }
  }
}

@Composable
private fun LockedBoosterButton(
  drawableRes: Int,
  contentDescription: String,
  testTag: String,
) {
  Box(
    modifier =
      Modifier
        .size(56.dp)
        .testTag(testTag),
    contentAlignment = Alignment.Center,
  ) {
    Image(
      painter = painterResource(id = drawableRes),
      contentDescription = contentDescription,
      contentScale = ContentScale.Fit,
      modifier = Modifier.fillMaxSize(),
    )
  }
}

@Suppress("unused")
@Composable
private fun ImageBoosterButton(
  drawableRes: Int,
  contentDescription: String,
  ownedCount: Int,
  badgeCenterXFrac: Float,
  badgeCenterYFrac: Float,
  badgeDiamFrac: Float,
  drawableAspectRatio: Float,
  testTag: String,
  onClick: () -> Unit,
) {
  BoxWithConstraints(
    modifier =
      Modifier
        .size(76.dp)
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onClick,
        )
        .testTag(testTag),
    contentAlignment = Alignment.Center,
  ) {
    Image(
      painter = painterResource(id = drawableRes),
      contentDescription = contentDescription,
      contentScale = ContentScale.Fit,
      modifier = Modifier.fillMaxSize(),
    )

    // When the player owns >= 1 of this booster, replace the red '+' badge seamlessly with the glossy 3D green '1'/count badge
    if (ownedCount > 0) {
      val drawW = maxWidth
      val drawH = drawW / drawableAspectRatio
      val topOffset = (maxHeight - drawH) * 0.5f
      val badgeSize = drawW * badgeDiamFrac
      val badgeX = drawW * badgeCenterXFrac - badgeSize * 0.5f
      val badgeY = topOffset + drawH * badgeCenterYFrac - badgeSize * 0.5f

      Box(
        modifier = Modifier.align(Alignment.TopStart).offset(x = badgeX, y = badgeY).size(badgeSize),
        contentAlignment = Alignment.Center,
      ) {
        if (ownedCount == 1) {
          Image(
            painter = painterResource(id = R.drawable.badge_booster_green_1),
            contentDescription = "1 available",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
          )
        } else {
          Image(
            painter = painterResource(id = R.drawable.badge_booster_green_empty),
            contentDescription = "$ownedCount available",
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
          )
          val countStyle =
            MaterialTheme.typography.labelLarge.copy(
              fontFamily = FredokaFontFamily,
              fontSize = if (ownedCount >= 10) 13.sp else 16.sp,
              fontWeight = FontWeight.ExtraBold,
            )
          Text(
            text = ownedCount.toString(),
            style = countStyle.copy(drawStyle = Stroke(width = 6f, join = StrokeJoin.Round)),
            color = Color(0xFF0D3E00),
            maxLines = 1,
          )
          Text(
            text = ownedCount.toString(),
            style = countStyle,
            color = Color.White,
            maxLines = 1,
          )
        }
      }
    }
  }
}

@Composable
private fun AnimatedRoadBeltDashes(
  isPlaying: Boolean,
  isSpeedBoosted: Boolean,
  trackShape: TrackLoopShape,
  modifier: Modifier = Modifier,
) {
  var beltOffsetDp by remember { mutableFloatStateOf(0f) }
  var currentSpeedDp by remember { mutableFloatStateOf(40f) }
  val latestSpeedBoosted by rememberUpdatedState(isSpeedBoosted)

  LaunchedEffect(isPlaying) {
    if (!isPlaying) return@LaunchedEffect
    var lastFrameNanos = withFrameNanos { it }
    while (true) {
      val nowNanos = withFrameNanos { it }
      val dt = ((nowNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
      lastFrameNanos = nowNanos
      val targetSpeed = if (latestSpeedBoosted) 120f else 40f
      currentSpeedDp += (targetSpeed - currentSpeedDp) * (dt * 14f).coerceAtMost(1f)
      beltOffsetDp = (beltOffsetDp + dt * currentSpeedDp) % 10_000f
    }
  }

  val leftCtrlNorm = remember {
    listOf(
      -0.0450f to -0.1201f,
      -0.0350f to 0.0901f,
      -0.0120f to 0.2853f,
      0.0240f to 0.4324f,
      0.0820f to 0.5345f,
      0.1500f to 0.5766f,
      0.2180f to 0.6006f,
    )
  }
  val rightCtrlNorm = remember(leftCtrlNorm) {
    leftCtrlNorm.map { (nx, ny) -> (1f - nx) to ny }
  }
  // Level 2 center oval centerline normalized to the 0.320f top road box (CLOCKWISE)
  val level2RingCtrlNorm = remember {
    listOf(
      0.2165f to (0.2350f / 0.320f),
      0.2470f to (0.2042f / 0.320f),
      0.3100f to (0.1930f / 0.320f),
      0.4100f to (0.1876f / 0.320f),
      0.5000f to (0.1868f / 0.320f),
      0.5900f to (0.1876f / 0.320f),
      0.6900f to (0.1930f / 0.320f),
      0.7530f to (0.2042f / 0.320f),
      0.7835f to (0.2350f / 0.320f),
      0.7530f to (0.2645f / 0.320f),
      0.6900f to (0.2762f / 0.320f),
      0.5900f to (0.2816f / 0.320f),
      0.5000f to (0.2822f / 0.320f),
      0.4100f to (0.2816f / 0.320f),
      0.3100f to (0.2762f / 0.320f),
      0.2470f to (0.2645f / 0.320f),
    )
  }
  // Level 4 heart/M-shaped center ring normalized to the 0.324f top road box (CLOCKWISE)
  val level4RingCtrlNorm = remember {
    listOf(
      0.2785f to 0.7000f,
      0.2980f to 0.5950f,
      0.3600f to 0.5270f,
      0.4250f to 0.5650f,
      0.5000f to 0.6034f,
      0.5750f to 0.5650f,
      0.6400f to 0.5270f,
      0.7020f to 0.5950f,
      0.7215f to 0.7000f,
      0.7050f to 0.8050f,
      0.6450f to 0.8760f,
      0.5750f to 0.9000f,
      0.5000f to 0.9025f,
      0.4250f to 0.9000f,
      0.3550f to 0.8760f,
      0.2950f to 0.8050f,
    )
  }

  // Level 5 asymmetric boot-shaped center ring normalized to the 0.324f top road box (CLOCKWISE)
  val level5RingCtrlNorm = remember {
    listOf(
      0.2555f to 0.5208f,
      0.2632f to 0.4448f,
      0.3095f to 0.3920f,
      0.3743f to 0.3754f,
      0.4409f to 0.3735f,
      0.5071f to 0.3852f,
      0.5610f to 0.4319f,
      0.5688f to 0.5025f,
      0.5754f to 0.5753f,
      0.6153f to 0.6333f,
      0.6789f to 0.6669f,
      0.7350f to 0.7094f,
      0.7542f to 0.7812f,
      0.7340f to 0.8509f,
      0.6769f to 0.8864f,
      0.6112f to 0.8947f,
      0.5431f to 0.8975f,
      0.4754f to 0.8981f,
      0.4070f to 0.8980f,
      0.3400f to 0.8914f,
      0.2755f to 0.8400f,
      0.2559f to 0.7478f,
      0.2552f to 0.6739f,
      0.2555f to 0.5976f,
    )
  }

  // Level 7 eye/almond-shaped center ring normalized to the 0.326f top road box (CLOCKWISE)
  val level7RingCtrlNorm = remember {
    listOf(
      0.2535f to 0.6800f,
      0.2685f to 0.6120f,
      0.3120f to 0.5580f,
      0.3735f to 0.5218f,
      0.4350f to 0.4840f,
      0.5000f to 0.4641f,
      0.5650f to 0.4840f,
      0.6262f to 0.5223f,
      0.6880f to 0.5580f,
      0.7315f to 0.6120f,
      0.7455f to 0.6800f,
      0.7190f to 0.7533f,
      0.6500f to 0.8220f,
      0.5720f to 0.8730f,
      0.5000f to 0.8956f,
      0.4280f to 0.8730f,
      0.3500f to 0.8220f,
      0.2810f to 0.7533f,
    )
  }

  // Level 8 rounded-triangle center ring normalized to the 0.326f top road box (CLOCKWISE)
  val level8RingCtrlNorm = remember {
    listOf(
      0.2506f to 0.7300f,
      0.2768f to 0.6569f,
      0.3125f to 0.5881f,
      0.3573f to 0.5230f,
      0.4094f to 0.4678f,
      0.4560f to 0.4360f,
      0.5000f to 0.4240f,
      0.5475f to 0.4384f,
      0.6072f to 0.4833f,
      0.6557f to 0.5408f,
      0.6978f to 0.6071f,
      0.7316f to 0.6778f,
      0.7510f to 0.7360f,
      0.7450f to 0.7940f,
      0.7120f to 0.8480f,
      0.6520f to 0.8800f,
      0.5760f to 0.8950f,
      0.5000f to 0.8970f,
      0.4240f to 0.8950f,
      0.3480f to 0.8780f,
      0.2850f to 0.8440f,
      0.2540f to 0.7940f,
    )
  }

  val pathCache = remember { RoadDashPathCache() }

  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    if (w <= 1f || h <= 1f) return@Canvas

    if (pathCache.width != w || pathCache.height != h || pathCache.trackShape != trackShape) {
      val ring =
        when (trackShape) {
          TrackLoopShape.LEVEL8_TRIANGLE_LOOP -> buildClosedRoadRingDashPath(level8RingCtrlNorm, w, h)
          TrackLoopShape.LEVEL7_EYE_LOOP -> buildClosedRoadRingDashPath(level7RingCtrlNorm, w, h)
          TrackLoopShape.LEVEL5_BOOT_LOOP -> buildClosedRoadRingDashPath(level5RingCtrlNorm, w, h)
          TrackLoopShape.LEVEL4_HEART_LOOP -> buildClosedRoadRingDashPath(level4RingCtrlNorm, w, h)
          TrackLoopShape.LEVEL2_ROUNDED_OVAL -> buildClosedRoadRingDashPath(level2RingCtrlNorm, w, h)
          TrackLoopShape.LEVEL1_OVAL -> {
            val cx = 0.500f * w
            val cy = 0.6404f * h
            val rx = 0.2330f * w
            val ry = 0.2418f * h
            Path().apply {
              val steps = 144
              for (i in 0 until steps) {
                val theta = (2.0 * PI * i) / steps
                val px = cx + rx * cos(theta).toFloat()
                val py = cy + ry * sin(theta).toFloat()
                if (i == 0) moveTo(px, py) else lineTo(px, py)
              }
              close()
            }
          }
        }
      val ringMeasure = PathMeasure().apply { setPath(ring, true) }
      pathCache.width = w
      pathCache.height = h
      pathCache.trackShape = trackShape
      pathCache.ringPath = ring
      pathCache.ringLenPx = ringMeasure.length
      if (trackShape == TrackLoopShape.LEVEL1_OVAL) {
        pathCache.leftArmPath = buildRoadArmDashPath(leftCtrlNorm, w, h)
        pathCache.rightArmPath = buildRoadArmDashPath(rightCtrlNorm, w, h)
      }
    }

    val ringLenPx = pathCache.ringLenPx
    if (ringLenPx <= 1f) return@Canvas

    val targetPeriodPx = 22.dp.toPx()
    val periodCount = (ringLenPx / targetPeriodPx).roundToInt().coerceAtLeast(16)
    val exactPeriodPx = ringLenPx / periodCount
    val dashPx = exactPeriodPx * 0.44f
    val gapPx = (exactPeriodPx - dashPx).coerceAtLeast(1f)
    val phasePx = -(beltOffsetDp.dp.toPx() % exactPeriodPx)

    val strokeWidthPx = (if (trackShape != TrackLoopShape.LEVEL1_OVAL) 3.0f else 2.8f).dp.toPx()
    val dashIntervals = floatArrayOf(dashPx, gapPx)
    val ringDashStroke =
      Stroke(
        width = strokeWidthPx,
        cap = StrokeCap.Round,
        join = StrokeJoin.Round,
        pathEffect = PathEffect.dashPathEffect(dashIntervals, phasePx),
      )

    when (trackShape) {
      TrackLoopShape.LEVEL8_TRIANGLE_LOOP -> {
        // Mask out static dashes baked into game_road_loop_level8 center loop so only clockwise animated dashes show
        drawPath(
          path = pathCache.ringPath,
          color = Color(0xFF464D65),
          style = Stroke(width = 7.0.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawPath(
          path = pathCache.ringPath,
          color = Color(0xFFD8E0F2).copy(alpha = 0.88f),
          style = ringDashStroke,
        )
      }
      TrackLoopShape.LEVEL7_EYE_LOOP -> {
        // Mask out static dashes baked into game_road_loop_level7 center loop so only clockwise animated dashes show
        drawPath(
          path = pathCache.ringPath,
          color = Color(0xFF454F67),
          style = Stroke(width = 7.0.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawPath(
          path = pathCache.ringPath,
          color = Color(0xFFD8E0F2).copy(alpha = 0.88f),
          style = ringDashStroke,
        )
      }
      TrackLoopShape.LEVEL5_BOOT_LOOP -> {
        // Mask out static dashes baked into game_road_loop_level5 center loop so only clockwise animated dashes show
        drawPath(
          path = pathCache.ringPath,
          color = Color(0xFF434E6A),
          style = Stroke(width = 7.0.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawPath(
          path = pathCache.ringPath,
          color = Color(0xFFD8E0F2).copy(alpha = 0.88f),
          style = ringDashStroke,
        )
      }
      TrackLoopShape.LEVEL4_HEART_LOOP -> {
        // Mask out static dashes baked into game_road_loop_level4 center loop so only clockwise animated dashes show
        drawPath(
          path = pathCache.ringPath,
          color = Color(0xFF474F63),
          style = Stroke(width = 7.0.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawPath(
          path = pathCache.ringPath,
          color = Color(0xFFD8E0F2).copy(alpha = 0.88f),
          style = ringDashStroke,
        )
      }
      TrackLoopShape.LEVEL2_ROUNDED_OVAL -> {
        // Mask out the static dashes baked into the Level 2 center oval so only the rotating dashes show
        val asphaltCoverBrush =
          Brush.verticalGradient(
            colors = listOf(Color(0xFF374768), Color(0xFF334263), Color(0xFF2F3D5E)),
            startY = h * 0.56f,
            endY = h * 0.90f,
          )
        drawPath(
          path = pathCache.ringPath,
          brush = asphaltCoverBrush,
          style = Stroke(width = 7.0.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawPath(
          path = pathCache.ringPath,
          color = Color(0xFF7E8BB3).copy(alpha = 0.94f),
          style = ringDashStroke,
        )
      }
      TrackLoopShape.LEVEL1_OVAL -> {
        val staticArmDashStroke =
          Stroke(
            width = strokeWidthPx,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
            pathEffect = PathEffect.dashPathEffect(dashIntervals, 0f),
          )
        val dashColor = Color(0xFF7D85B2).copy(alpha = 0.92f)

        // Clockwise rotating center oval dashes only
        drawPath(path = pathCache.ringPath, color = dashColor, style = ringDashStroke)
        // Left and right feeder arm dashes remain stationary
        drawPath(path = pathCache.leftArmPath, color = dashColor, style = staticArmDashStroke)
        drawPath(path = pathCache.rightArmPath, color = dashColor, style = staticArmDashStroke)
      }
    }
  }
}

private class RoadDashPathCache {
  var width: Float = -1f
  var height: Float = -1f
  var trackShape: TrackLoopShape? = null
  var ringLenPx: Float = 0f
  var ringPath: Path = Path()
  var leftArmPath: Path = Path()
  var rightArmPath: Path = Path()
}

private fun buildClosedRoadRingDashPath(
  ctrlNorm: List<Pair<Float, Float>>,
  widthPx: Float,
  heightPx: Float,
): Path {
  val n = ctrlNorm.size
  val stepsPerSeg = 14
  return Path().apply {
    var first = true
    for (i in 0 until n) {
      val p0 = ctrlNorm[(i - 1 + n) % n]
      val p1 = ctrlNorm[i]
      val p2 = ctrlNorm[(i + 1) % n]
      val p3 = ctrlNorm[(i + 2) % n]
      for (s in 0 until stepsPerSeg) {
        val t = s.toFloat() / stepsPerSeg
        val t2 = t * t
        val t3 = t2 * t
        val nx =
          0.5f *
            (
              (2f * p1.first) +
                (-p0.first + p2.first) * t +
                (2f * p0.first - 5f * p1.first + 4f * p2.first - p3.first) * t2 +
                (-p0.first + 3f * p1.first - 3f * p2.first + p3.first) * t3
            )
        val ny =
          0.5f *
            (
              (2f * p1.second) +
                (-p0.second + p2.second) * t +
                (2f * p0.second - 5f * p1.second + 4f * p2.second - p3.second) * t2 +
                (-p0.second + 3f * p1.second - 3f * p2.second + p3.second) * t3
            )
        val px = nx * widthPx
        val py = ny * heightPx
        if (first) {
          moveTo(px, py)
          first = false
        } else {
          lineTo(px, py)
        }
      }
    }
    close()
  }
}

private fun buildRoadArmDashPath(
  ctrlNorm: List<Pair<Float, Float>>,
  widthPx: Float,
  heightPx: Float,
): Path {
  val n = ctrlNorm.size
  val stepsPerSeg = 24
  val raw = ArrayList<Pair<Float, Float>>((n - 1) * stepsPerSeg + 1)
  for (i in 0 until n - 1) {
    val p0 = if (i == 0) ctrlNorm[0] else ctrlNorm[i - 1]
    val p1 = ctrlNorm[i]
    val p2 = ctrlNorm[i + 1]
    val p3 = if (i + 2 < n) ctrlNorm[i + 2] else ctrlNorm[n - 1]
    for (s in 0 until stepsPerSeg) {
      val t = s.toFloat() / stepsPerSeg
      val t2 = t * t
      val t3 = t2 * t
      val nx =
        0.5f *
          (
            (2f * p1.first) +
              (-p0.first + p2.first) * t +
              (2f * p0.first - 5f * p1.first + 4f * p2.first - p3.first) * t2 +
              (-p0.first + 3f * p1.first - 3f * p2.first + p3.first) * t3
          )
      val ny =
        0.5f *
          (
            (2f * p1.second) +
              (-p0.second + p2.second) * t +
              (2f * p0.second - 5f * p1.second + 4f * p2.second - p3.second) * t2 +
              (-p0.second + 3f * p1.second - 3f * p2.second + p3.second) * t3
          )
      raw.add((nx * widthPx) to (ny * heightPx))
    }
  }
  raw.add((ctrlNorm.last().first * widthPx) to (ctrlNorm.last().second * heightPx))

  val stopIdx = (raw.size * 0.89f).roundToInt().coerceIn(2, raw.size)
  return Path().apply {
    for (i in 0 until stopIdx) {
      val (px, py) = raw[i]
      if (i == 0) moveTo(px, py) else lineTo(px, py)
    }
  }
}

