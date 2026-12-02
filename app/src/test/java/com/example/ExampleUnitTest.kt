package com.example

import com.example.game.CollisionEngine
import com.example.game.LevelRepository
import com.example.game.VehicleEntity
import org.junit.Assert.*
import org.junit.Test

/**
 * Example local unit test, which will execute on the development machine (host).
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

  @Test
  fun classicLevels_haveNoOverlapsAndAreSolvable() {
    for (lvl in listOf(1, 3, 4, 5)) {
      val def = LevelRepository.getLevel(lvl)
      val entities =
        def.vehicles.mapIndexed { idx, spec ->
          VehicleEntity(
            id = idx + 1,
            color = spec.color,
            direction = spec.direction,
            capacity = spec.capacity,
            x = spec.x,
            y = spec.y,
            customAngleDeg = spec.customAngleDeg,
            isMystery = spec.isMystery,
            lengthOverrideCells = spec.lengthOverrideCells,
            widthOverrideCells = spec.widthOverrideCells,
          )
        }
      for (i in entities.indices) {
        val boxA = CollisionEngine.boxForVehicle(entities[i])
        for (j in i + 1 until entities.size) {
          val boxB = CollisionEngine.boxForVehicle(entities[j])
          assertFalse(
            "Level $lvl buses ${i + 1} (${entities[i].color}, x=${entities[i].x}, y=${entities[i].y}) and ${j + 1} (${entities[j].color}, x=${entities[j].x}, y=${entities[j].y}) overlap",
            CollisionEngine.overlaps(boxA, boxB),
          )
        }
      }
      val remaining = entities.toMutableList()
      var progress = true
      while (remaining.isNotEmpty() && progress) {
        progress = false
        val iter = remaining.iterator()
        while (iter.hasNext()) {
          val v = iter.next()
          if (CollisionEngine.checkPath(v, remaining, def.gridCols, def.gridRows).isClear) {
            iter.remove()
            progress = true
          }
        }
      }
      assertTrue(
        "Level $lvl stuck (${remaining.size}): " +
          remaining.joinToString { "#${it.id}(${it.color},ang=${it.effectiveAngleDeg},m=${it.isMystery},x=${it.x},y=${it.y})" },
        remaining.isEmpty(),
      )
      assertEquals(
        "Level $lvl passenger parity mismatch",
        def.vehicles.sumOf { it.capacity },
        def.passengerSequence.size,
      )
    }
  }

  @Test
  fun level4_mysteryBusesAreBlockedInitiallyAndRevealSequentially() {
    val def = LevelRepository.getLevel(4)
    assertEquals(53, def.vehicles.size)
    assertEquals(16, def.vehicles.count { it.isMystery })

    val entities =
      def.vehicles.mapIndexed { idx, spec ->
        VehicleEntity(
          id = idx + 1,
          color = spec.color,
          direction = spec.direction,
          capacity = spec.capacity,
          x = spec.x,
          y = spec.y,
          customAngleDeg = spec.customAngleDeg,
          isMystery = spec.isMystery,
          lengthOverrideCells = spec.lengthOverrideCells,
          widthOverrideCells = spec.widthOverrideCells,
        )
      }

    // Check every bus stays inside grid bounds
    for (v in entities) {
      val corners = CollisionEngine.boxForVehicle(v).corners()
      for ((px, py) in corners) {
        assertTrue("Bus #${v.id} x=$px out of bounds", px >= -0.05f && px <= def.gridCols + 0.05f)
        assertTrue("Bus #${v.id} y=$py out of bounds", py >= -0.05f && py <= def.gridRows + 0.05f)
      }
    }

    // Verify zero visual body overlap (tight margins) between all 52 buses
    for (i in entities.indices) {
      val a = entities[i]
      val visA =
        CollisionEngine.boxFor(
          cx = a.x,
          cy = a.y,
          lengthInCells = a.lengthInCells,
          widthInCells = a.widthInCells,
          angleDeg = a.effectiveAngleDeg,
          shrinkMargin = 0.03f,
          shrinkWidthMargin = 0.04f,
        )
      for (j in i + 1 until entities.size) {
        val b = entities[j]
        val visB =
          CollisionEngine.boxFor(
            cx = b.x,
            cy = b.y,
            lengthInCells = b.lengthInCells,
            widthInCells = b.widthInCells,
            angleDeg = b.effectiveAngleDeg,
            shrinkMargin = 0.03f,
            shrinkWidthMargin = 0.04f,
          )
        assertFalse(
          "Level 4 visual overlap between #${a.id}(x=${a.x},y=${a.y},ang=${a.effectiveAngleDeg}) and #${b.id}(x=${b.x},y=${b.y},ang=${b.effectiveAngleDeg})",
          CollisionEngine.overlaps(visA, visB),
        )
      }
    }

    // All 15 mystery buses must be blocked at start
    val initiallyClearMystery =
      entities.filter {
        it.isMystery && CollisionEngine.checkPath(it, entities, def.gridCols, def.gridRows).isClear
      }
    assertTrue(
      "Mystery buses should be blocked at start, but these were clear: " +
        initiallyClearMystery.joinToString { "#${it.id}(x=${it.x},y=${it.y},ang=${it.effectiveAngleDeg})" },
      initiallyClearMystery.isEmpty(),
    )

    // Simulate clearing clear buses one-by-one and verify every mystery bus opens before it can exit
    val sim = entities.toMutableList()
    var revealedCount = 0
    while (sim.isNotEmpty()) {
      // Reveal step matching revealClearMysteryVehicles
      for (k in sim.indices) {
        val v = sim[k]
        if (v.isMystery && CollisionEngine.checkPath(v, sim, def.gridCols, def.gridRows).isClear) {
          sim[k] = v.copy(isMystery = false)
          revealedCount++
        }
      }
      val nextClear =
        sim.firstOrNull { !it.isMystery && CollisionEngine.checkPath(it, sim, def.gridCols, def.gridRows).isClear }
      assertNotNull("Expected an unblocked revealed bus to exit (${sim.size} remaining)", nextClear)
      sim.remove(nextClear!!)
    }
    assertEquals(16, revealedCount)

    assertTrue("Level 4 must be DFS solvable", CollisionEngine.canClearAll(entities, emptyList(), def.gridCols, def.gridRows))
  }

  @Test
  fun level5_mysteryBusesAreBlockedInitiallyAndRevealSequentially() {
    val def = LevelRepository.getLevel(5)
    assertEquals(58, def.vehicles.size)
    assertEquals(9, def.vehicles.count { it.isMystery })

    val entities =
      def.vehicles.mapIndexed { idx, spec ->
        VehicleEntity(
          id = idx + 1,
          color = spec.color,
          direction = spec.direction,
          capacity = spec.capacity,
          x = spec.x,
          y = spec.y,
          customAngleDeg = spec.customAngleDeg,
          isMystery = spec.isMystery,
          lengthOverrideCells = spec.lengthOverrideCells,
          widthOverrideCells = spec.widthOverrideCells,
        )
      }

    for (v in entities) {
      val corners = CollisionEngine.boxForVehicle(v).corners()
      for ((px, py) in corners) {
        assertTrue("Bus #${v.id} x=$px out of bounds", px >= -0.05f && px <= def.gridCols + 0.05f)
        assertTrue("Bus #${v.id} y=$py out of bounds", py >= -0.05f && py <= def.gridRows + 0.05f)
      }
    }

    for (i in entities.indices) {
      val a = entities[i]
      val visA =
        CollisionEngine.boxFor(
          cx = a.x,
          cy = a.y,
          lengthInCells = a.lengthInCells,
          widthInCells = a.widthInCells,
          angleDeg = a.effectiveAngleDeg,
          shrinkMargin = 0.03f,
          shrinkWidthMargin = 0.04f,
        )
      for (j in i + 1 until entities.size) {
        val b = entities[j]
        val visB =
          CollisionEngine.boxFor(
            cx = b.x,
            cy = b.y,
            lengthInCells = b.lengthInCells,
            widthInCells = b.widthInCells,
            angleDeg = b.effectiveAngleDeg,
            shrinkMargin = 0.03f,
            shrinkWidthMargin = 0.04f,
          )
        assertFalse(
          "Level 5 visual overlap between #${a.id}(x=${a.x},y=${a.y},ang=${a.effectiveAngleDeg}) and #${b.id}(x=${b.x},y=${b.y},ang=${b.effectiveAngleDeg})",
          CollisionEngine.overlaps(visA, visB),
        )
      }
    }

    val initiallyClearMystery =
      entities.filter {
        it.isMystery && CollisionEngine.checkPath(it, entities, def.gridCols, def.gridRows).isClear
      }
    assertTrue(
      "Mystery buses should be blocked at start, but these were clear: " +
        initiallyClearMystery.joinToString { "#${it.id}(x=${it.x},y=${it.y},ang=${it.effectiveAngleDeg})" },
      initiallyClearMystery.isEmpty(),
    )

    val sim = entities.toMutableList()
    var revealedCount = 0
    while (sim.isNotEmpty()) {
      for (k in sim.indices) {
        val v = sim[k]
        if (v.isMystery && CollisionEngine.checkPath(v, sim, def.gridCols, def.gridRows).isClear) {
          sim[k] = v.copy(isMystery = false)
          revealedCount++
        }
      }
      val nextClear =
        sim.firstOrNull { !it.isMystery && CollisionEngine.checkPath(it, sim, def.gridCols, def.gridRows).isClear }
      assertNotNull("Expected an unblocked revealed bus to exit (${sim.size} remaining)", nextClear)
      sim.remove(nextClear!!)
    }
    assertEquals(9, revealedCount)

    assertTrue("Level 5 must be DFS solvable", CollisionEngine.canClearAll(entities, emptyList(), def.gridCols, def.gridRows))
  }

  @Test
  fun laneGeometry_packsFourColumnsCurbToCurb() {
    for (shape in com.example.game.TrackLoopShape.entries) {
      val geom = com.example.game.LaneGeometry(widthDp = 411f, heightDp = 915f, trackShape = shape)
      val ringRows = (geom.ringLenDp / geom.rowSpacingDp).toInt()
      assertTrue("$shape should pack 36..56 rows in ring (was $ringRows)", ringRows in 36..56)
      for (frac in listOf(0f, 0.25f, 0.5f, 0.75f)) {
        val d = geom.ringLenDp * frac
        val (_, c0) = geom.passengerCoords(com.example.game.ConveyorSegment.RING, d, 0)
        val (_, c3) = geom.passengerCoords(com.example.game.ConveyorSegment.RING, d, 3)
        val span = kotlin.math.hypot(c3.first - c0.first, c3.second - c0.second)
        val localHalf = geom.localSafeHalfRoadWidthDp(com.example.game.ConveyorSegment.RING, d)
        assertTrue(
          "$shape at frac=$frac span=$span should stay inside curbs (localHalf=$localHalf)",
          span >= localHalf * 0.80f && span <= localHalf * 2.00f,
        )
      }
    }
  }

  @Test
  fun defaultLevel_is1() {
    val progress = com.example.data.PlayerProgress()
    assertEquals(1, progress.currentLevel)
  }

  @Test
  fun level9_exactLayoutTunnelsAndSolvability() {
    val def = LevelRepository.getLevel(9)
    assertEquals(12, def.gridCols)
    assertEquals(14, def.gridRows)
    assertEquals(48, def.vehicles.size)
    assertEquals(2, def.tunnels.size)
    assertEquals(4, def.tunnels.sumOf { it.queue.size })

    val entities =
      def.vehicles.mapIndexed { idx, spec ->
        VehicleEntity(
          id = idx + 1,
          color = spec.color,
          direction = spec.direction,
          capacity = spec.capacity,
          x = spec.x,
          y = spec.y,
          customAngleDeg = spec.customAngleDeg,
          isMystery = spec.isMystery,
          lengthOverrideCells = spec.lengthOverrideCells,
          widthOverrideCells = spec.widthOverrideCells,
        )
      }

    for (i in entities.indices) {
      val boxA = CollisionEngine.boxForVehicle(entities[i])
      for (j in i + 1 until entities.size) {
        val boxB = CollisionEngine.boxForVehicle(entities[j])
        assertFalse(
          "Level 9 buses ${i + 1} (${entities[i].color}, x=${entities[i].x}, y=${entities[i].y}) and ${j + 1} (${entities[j].color}, x=${entities[j].x}, y=${entities[j].y}) overlap",
          CollisionEngine.overlaps(boxA, boxB),
        )
      }
    }

    val totalSeats = def.vehicles.sumOf { it.capacity } + def.tunnels.sumOf { t -> t.queue.sumOf { it.capacity } }
    assertEquals(1488, totalSeats)
    assertEquals(totalSeats, def.passengerSequence.size)

    val mouthBuses = def.vehicles.filter { (it.x == 1.23f && it.y == 7.88f) || (it.x == 5.84f && it.y == 11.78f) }
    assertEquals(2, mouthBuses.size)
    assertTrue("All tunnel mouth buses must be 4-passenger-per-row (capacity 40)", mouthBuses.all { it.capacity == 40 })
    assertTrue(
      "All queued tunnel buses must be 4-passenger-per-row (capacity 40)",
      def.tunnels.flatMap { it.queue }.all { it.capacity == 40 },
    )

    val expectedByColor =
      (def.vehicles.map { it.color to it.capacity } +
        def.tunnels.flatMap { t -> t.queue.map { it.color to it.capacity } })
        .groupBy({ it.first }, { it.second })
        .mapValues { it.value.sum() }
    val actualByColor = def.passengerSequence.groupingBy { it }.eachCount()
    assertEquals(expectedByColor, actualByColor)

    val tunnelStates =
      def.tunnels.mapIndexed { idx, t ->
        com.example.game.TunnelState(
          id = 1000 + idx,
          side = t.side,
          row = t.row,
          queue = t.queue,
          portalX = t.portalX,
          portalY = t.portalY,
          spawnX = t.spawnX,
          spawnY = t.spawnY,
        )
      }
    assertTrue(
      "Level 9 must be solvable with indoor tunnels",
      CollisionEngine.canClearAll(entities, tunnelStates, def.gridCols, def.gridRows),
    )
  }

  @Test
  fun level12_exactLayoutNoOverlapsParityAndSolvability() {
    val def = LevelRepository.getLevel(12)
    assertEquals(12, def.gridCols)
    assertEquals(13, def.gridRows)
    assertEquals(71, def.vehicles.size)
    assertEquals(15, def.vehicles.count { it.capacity == 16 })
    assertEquals(25, def.vehicles.count { it.capacity == 24 })
    assertEquals(31, def.vehicles.count { it.capacity == 40 })

    val entities =
      def.vehicles.mapIndexed { idx, spec ->
        VehicleEntity(
          id = idx + 1,
          color = spec.color,
          direction = spec.direction,
          capacity = spec.capacity,
          x = spec.x,
          y = spec.y,
          customAngleDeg = spec.customAngleDeg,
          isMystery = spec.isMystery,
          lengthOverrideCells = spec.lengthOverrideCells,
          widthOverrideCells = spec.widthOverrideCells,
        )
      }

    for (v in entities) {
      val corners = CollisionEngine.boxForVehicle(v).corners()
      for ((px, py) in corners) {
        assertTrue("Level 12 bus #${v.id} x=$px out of bounds", px >= 0f && px <= def.gridCols.toFloat())
        assertTrue("Level 12 bus #${v.id} y=$py out of bounds", py >= 0f && py <= def.gridRows.toFloat())
      }
    }

    for (i in entities.indices) {
      val a = entities[i]
      val boxA = CollisionEngine.boxForVehicle(a)
      val visA =
        CollisionEngine.boxFor(
          cx = a.x,
          cy = a.y,
          lengthInCells = a.lengthInCells,
          widthInCells = a.widthInCells,
          angleDeg = a.effectiveAngleDeg,
          shrinkMargin = 0.03f,
          shrinkWidthMargin = 0.04f,
        )
      for (j in i + 1 until entities.size) {
        val b = entities[j]
        val boxB = CollisionEngine.boxForVehicle(b)
        assertFalse(
          "Level 12 collision overlap between #${a.id} and #${b.id}",
          CollisionEngine.overlaps(boxA, boxB),
        )
        val visB =
          CollisionEngine.boxFor(
            cx = b.x,
            cy = b.y,
            lengthInCells = b.lengthInCells,
            widthInCells = b.widthInCells,
            angleDeg = b.effectiveAngleDeg,
            shrinkMargin = 0.03f,
            shrinkWidthMargin = 0.04f,
          )
        assertFalse(
          "Level 12 visual overlap between #${a.id} and #${b.id}",
          CollisionEngine.overlaps(visA, visB),
        )
      }
    }

    val totalSeats = def.vehicles.sumOf { it.capacity }
    assertEquals(2080, totalSeats)
    assertEquals(totalSeats, def.passengerSequence.size)

    val expectedByColor =
      def.vehicles
        .groupBy({ it.color }, { it.capacity })
        .mapValues { it.value.sum() }
    val actualByColor = def.passengerSequence.groupingBy { it }.eachCount()
    assertEquals(expectedByColor, actualByColor)

    assertTrue("Level 12 must be greedy solvable", CollisionEngine.isGreedySolvable(entities, def.gridCols, def.gridRows))
    assertTrue("Level 12 must be DFS solvable", CollisionEngine.canClearAll(entities, emptyList(), def.gridCols, def.gridRows))
  }
}
