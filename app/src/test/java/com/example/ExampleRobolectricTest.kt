package com.example

import android.app.Application
import android.content.Context
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.example.game.AssetManager
import com.example.game.BoosterType
import com.example.game.CollisionEngine
import com.example.game.ConveyorSegment
import com.example.game.Direction
import com.example.game.GameViewModel
import com.example.game.VehicleStage
import com.example.game.VipHeliPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Bus Jam", appName)
  }

  @Test
  fun `level 4 opposing buses driving to slot and mid-level refresh do not deadlock`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val vm = GameViewModel(app)
    vm.updateLaneViewport(411f, 915f)
    vm.startLevel(4)

    vm.claimFreeBooster(BoosterType.REFRESH)
    val deadline = System.currentTimeMillis() + 3000L
    while (vm.uiState.value.refreshBoosters <= 0 && System.currentTimeMillis() < deadline) {
      Shadows.shadowOf(Looper.getMainLooper()).idle()
      Thread.sleep(20)
    }
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    assertTrue("Expected refresh booster >= 1", vm.uiState.value.refreshBoosters >= 1)

    var state = vm.uiState.value
    assertEquals(4, state.levelNumber)

    // Pick 3 opposing buses (leaving 1 bay open so we can tap a reshuffled bus afterward too):
    // left-side UP bus, right-side DOWN bus, bottom-left LEFT bus -> opposing traffic on entryLaneY
    val leftUp = state.vehicles.first { it.direction == Direction.UP && CollisionEngine.checkPath(it, state.vehicles, state.gridCols, state.gridRows).isClear }
    vm.onLotTap(leftUp.x, leftUp.y)

    state = vm.uiState.value
    val rightDown = state.vehicles.first { it.stage == VehicleStage.IN_LOT && it.direction == Direction.DOWN && CollisionEngine.checkPath(it, state.vehicles.filter { v -> v.stage == VehicleStage.IN_LOT }, state.gridCols, state.gridRows).isClear }
    vm.onLotTap(rightDown.x, rightDown.y)

    state = vm.uiState.value
    val bottomLeft = state.vehicles.first { it.stage == VehicleStage.IN_LOT && it.direction == Direction.LEFT && CollisionEngine.checkPath(it, state.vehicles.filter { v -> v.stage == VehicleStage.IN_LOT }, state.gridCols, state.gridRows).isClear }
    vm.onLotTap(bottomLeft.x, bottomLeft.y)

    assertEquals(3, vm.uiState.value.vehicles.count { it.stage == VehicleStage.DRIVING_TO_SLOT })

    // Drive partway along the top collector lane, then hit the center Refresh button mid-level
    repeat(20) { vm.onFrame(1f / 60f) }
    vm.onBoosterTapped(BoosterType.REFRESH)
    assertTrue("Expected isShuffling to be true after tapping Refresh", vm.uiState.value.isShuffling)

    // Advance 3 seconds for both DRIVING_TO_SLOT buses and SHUFFLING animation to complete
    repeat(180) { vm.onFrame(1f / 60f) }

    val after = vm.uiState.value
    assertFalse("isShuffling must be false after shuffle finishes", after.isShuffling)
    val stillDriving = after.vehicles.filter { it.stage == VehicleStage.DRIVING_TO_SLOT }
    assertTrue(
      "Expected 0 buses stuck in DRIVING_TO_SLOT, found ${stillDriving.size}: " +
        stillDriving.joinToString { "#${it.id}(slot=${it.slotIndex},p=${it.animProgress})" },
      stillDriving.isEmpty(),
    )

    // Verify a clear bus from the reshuffled Level 4 grid can be tapped and exits to the remaining slot
    val inLotAfter = after.vehicles.filter { it.stage == VehicleStage.IN_LOT }
    val clearAfterShuffle =
      inLotAfter.firstOrNull { !it.isMystery && CollisionEngine.checkPath(it, inLotAfter, after.gridCols, after.gridRows).isClear }
    assertNotNull("Expected at least one unblocked revealed bus after Refresh", clearAfterShuffle)

    vm.onLotTap(clearAfterShuffle!!.x, clearAfterShuffle.y)
    val tappedBusAfter = vm.uiState.value.vehicles.first { it.id == clearAfterShuffle.id }
    assertEquals(VehicleStage.DRIVING_TO_SLOT, tappedBusAfter.stage)

    repeat(180) { vm.onFrame(1f / 60f) }
    assertEquals(
      0,
      vm.uiState.value.vehicles.count { it.stage == VehicleStage.DRIVING_TO_SLOT },
    )
  }

  @Test
  fun `vip helicopter lifts any blocked bus to slot 0 and boards only center ring passengers`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val assets = AssetManager.getInstance(app)
    assertNotNull("Expected vip_helicopter_body.png to load", assets.getVipHelicopterBody())
    assertNotNull("Expected vip_helicopter_rotor_sheet.png to load", assets.getVipHelicopterRotorSheet())

    val vm = GameViewModel(app)
    vm.updateLaneViewport(411f, 915f)
    vm.startLevel(5)
    vm.claimFreeBooster(BoosterType.VIP_SLOT)
    val deadline = System.currentTimeMillis() + 3000L
    while (vm.uiState.value.vipBoosters <= 0 && System.currentTimeMillis() < deadline) {
      Shadows.shadowOf(Looper.getMainLooper()).idle()
      Thread.sleep(20)
    }
    Shadows.shadowOf(Looper.getMainLooper()).idle()
    assertTrue("Expected vipBoosters >= 1", vm.uiState.value.vipBoosters >= 1)

    val initial = vm.uiState.value
    val ringColors =
      initial.passengers
        .filter { it.segment == ConveyorSegment.RING }
        .groupingBy { it.color }
        .eachCount()
    val blockedBus =
      initial.vehicles.firstOrNull { v ->
        v.stage == VehicleStage.IN_LOT &&
          (ringColors[v.color] ?: 0) > 0 &&
          !CollisionEngine.checkPath(v, initial.vehicles, initial.gridCols, initial.gridRows).isClear
      } ?: initial.vehicles.first { v -> v.stage == VehicleStage.IN_LOT && (ringColors[v.color] ?: 0) > 0 }

    val initialRingMatchIds =
      initial.passengers
        .filter { it.segment == ConveyorSegment.RING && it.color == blockedBus.color }
        .map { it.id }
        .toSet()
    val initialArmMatchIds =
      initial.passengers
        .filter { it.segment != ConveyorSegment.RING && it.color == blockedBus.color }
        .map { it.id }
        .toSet()

    // Tap VIP Helicopter booster -> selection mode
    vm.onBoosterTapped(BoosterType.VIP_SLOT)
    assertTrue("Expected isVipSelectionActive to be true", vm.uiState.value.isVipSelectionActive)

    // Tap the blocked bus -> helicopter launches immediately
    vm.onLotTap(blockedBus.x, blockedBus.y)
    val launched = vm.uiState.value
    assertFalse("isVipSelectionActive should turn false once bus is tapped", launched.isVipSelectionActive)
    assertNotNull("vipHelicopter should be active", launched.vipHelicopter)
    assertEquals(VipHeliPhase.APPROACHING_BUS, launched.vipHelicopter!!.phase)
    assertEquals(
      VehicleStage.VIP_AIRLIFT,
      launched.vehicles.first { it.id == blockedBus.id }.stage,
    )

    // Advance until helicopter finishes CARRYING_TO_VIP and drops bus at Slot 0
    var reachedCarryComplete = false
    repeat(150) {
      vm.onFrame(1f / 60f)
      val cur = vm.uiState.value
      val busNow = cur.vehicles.firstOrNull { it.id == blockedBus.id }
      if (busNow != null && (busNow.stage == VehicleStage.PARKED || busNow.stage == VehicleStage.DEPARTING_FULL)) {
        reachedCarryComplete = true
      }
    }
    assertTrue("Expected helicopter to deliver bus onto VIP slot 0", reachedCarryComplete)

    // Advance remaining frames so helicopter flies away and center-ring stream finishes launching
    repeat(120) { vm.onFrame(1f / 60f) }
    val after = vm.uiState.value
    assertNull("vipHelicopter should clear after FLYING_AWAY completes", after.vipHelicopter)
    assertTrue("Slot 0 VIP bay should be unlocked", after.slots[0].unlocked)

    // Verify arm passengers of the same color did NOT get pulled by the VIP helicopter stream
    val remainingArmIds =
      after.passengers
        .filter { it.id in initialArmMatchIds }
        .map { it.id }
        .toSet()
    val movedToRingCount =
      after.passengers.count { it.id in initialArmMatchIds && it.segment == ConveyorSegment.RING }
    val remainingOrigArmCount = remainingArmIds.size
    assertEquals(
      "All original arm passengers of matching color must remain un-boarded (on arm or freshly walked into ring, never abducted by VIP stream)",
      initialArmMatchIds.size,
      remainingOrigArmCount.coerceAtLeast(movedToRingCount),
    )
    assertTrue(
      "At least some initial RING passengers of matching color should have boarded",
      after.boardedPassengersTotal > 0 || initialRingMatchIds.isEmpty(),
    )
  }

  @Test
  fun `resetProgressToLevel1 resets saved progress from higher level back to level 1`() {
    val app = ApplicationProvider.getApplicationContext<Application>()
    val vm = GameViewModel(app)
    vm.updateLaneViewport(411f, 915f)
    vm.openLevelDirectly(4)
    Shadows.shadowOf(Looper.getMainLooper()).idle()

    vm.resetProgressToLevel1()
    vm.startLevel(1)
    Shadows.shadowOf(Looper.getMainLooper()).idle()

    assertEquals(1, vm.progress.value.currentLevel)
    assertEquals(1, vm.uiState.value.levelNumber)
  }
}
