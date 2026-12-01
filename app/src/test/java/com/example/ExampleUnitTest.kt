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
  fun level7_exitPathsStayClearOfParkedNeighborsAndLevelIsSolvable() {
    val def = LevelRepository.getLevel(7)
    assertEquals(13, def.gridCols)
    assertEquals(14, def.gridRows)
    assertEquals(66, def.vehicles.size)
    assertEquals(def.vehicles.sumOf { it.capacity }, def.passengerSequence.size)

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
        assertFalse(
          "Level 7 buses ${i + 1} and ${j + 1} overlap",
          CollisionEngine.overlaps(boxA, CollisionEngine.boxForVehicle(entities[j])),
        )
      }
    }

    val canvasW = 1080f
    val canvasH = 2400f
    val density = 3f
    val lotTop = canvasH * 0.452f
    val lotH = canvasH * 0.455f
    val cellPx = kotlin.math.min((canvasW * 0.91f) / 13f, (lotH * 0.975f) / 14f)
    val centerX = canvasW * 0.495f
    val centerY = lotTop + lotH * 0.478f

    val remaining = entities.toMutableList()
    while (remaining.isNotEmpty()) {
      val clears = remaining.filter { CollisionEngine.checkPath(it, remaining, def.gridCols, def.gridRows).isClear }
      assertTrue("Level 7 stuck with ${remaining.size} buses remaining", clears.isNotEmpty())
      for (v in clears) {
        val path =
          com.example.game.buildBusExitPath(
            canvasW = canvasW,
            canvasH = canvasH,
            density = density,
            gridCols = def.gridCols,
            gridRows = def.gridRows,
            isOrthographicLot = def.isOrthographicLot,
            vehicle = v.copy(startX = v.x, startY = v.y, slotIndex = 1),
          )
        val expectedStartX = centerX + (v.x - def.gridCols * 0.5f) * cellPx
        val expectedStartY = centerY + (v.y - def.gridRows * 0.5f) * cellPx
        val startSample = path.sampleAtFraction(0f)
        assertEquals("Level 7 exit path startX mismatch for #${v.id}", expectedStartX, startSample.pos.x, 0.5f)
        assertEquals("Level 7 exit path startY mismatch for #${v.id}", expectedStartY, startSample.pos.y, 0.5f)

        val steps = 40
        for (s in 0..steps) {
          val sample = path.sampleAtFraction(s.toFloat() / steps)
          for (other in remaining) {
            if (other.id == v.id) continue
            val ox = centerX + (other.x - def.gridCols * 0.5f) * cellPx
            val oy = centerY + (other.y - def.gridRows * 0.5f) * cellPx
            val gap =
              com.example.game.busCapsuleSurfaceGap(
                posA = sample.pos,
                angleDegA = sample.angleDeg,
                lenCellsA = v.lengthInCells,
                widCellsA = v.widthInCells,
                posB = androidx.compose.ui.geometry.Offset(ox, oy),
                angleDegB = other.effectiveAngleDeg,
                lenCellsB = other.lengthInCells,
                widCellsB = other.widthInCells,
                cellPx = path.cellPx,
              )
            assertTrue(
              "Level 7 #${v.id} overlaps parked #${other.id} along exit path (gap=$gap)",
              gap >= -3.0f,
            )
          }
        }
      }
      remaining.remove(clears.first())
    }
  }

  @Test
  fun level8_usesTriangleRoadWith63BusesMysteryRevealsAndCleanExitPaths() {
    val def = LevelRepository.getLevel(8)
    assertEquals(12, def.gridCols)
    assertEquals(13, def.gridRows)
    assertEquals(63, def.vehicles.size)
    assertEquals(7, def.vehicles.count { it.isMystery })
    assertFalse(def.uprightMysteryGlyph)
    assertEquals(1640, def.vehicles.sumOf { it.capacity })
    assertEquals(def.vehicles.sumOf { it.capacity }, def.passengerSequence.size)

    // Verify exact per-color parity between bus seats and conveyor passengers
    val busSeatsByColor =
      def.vehicles.groupBy { it.color }.mapValues { (_, list) -> list.sumOf { it.capacity } }
    val passengerCountsByColor = def.passengerSequence.groupingBy { it }.eachCount()
    assertEquals("Level 8 passenger color distribution mismatch", busSeatsByColor, passengerCountsByColor)

    assertEquals(com.example.game.TrackLoopShape.LEVEL8_TRIANGLE_LOOP, com.example.game.trackShapeForLevel(8))

    val geom = com.example.game.LaneGeometry(widthDp = 411f, heightDp = 915f, trackShape = com.example.game.TrackLoopShape.LEVEL8_TRIANGLE_LOOP)
    val ringRows = (geom.ringLenDp / geom.rowSpacingDp).toInt()
    assertTrue("Level 8 ring should pack 36..56 rows (was $ringRows)", ringRows in 36..56)

    for (seg in listOf(
      com.example.game.ConveyorSegment.RING,
      com.example.game.ConveyorSegment.LEFT_ARM,
      com.example.game.ConveyorSegment.RIGHT_ARM,
    )) {
      val len = when (seg) {
        com.example.game.ConveyorSegment.RING -> geom.ringLenDp
        com.example.game.ConveyorSegment.LEFT_ARM -> geom.leftArmLenDp
        com.example.game.ConveyorSegment.RIGHT_ARM -> geom.rightArmLenDp
      }
      for (step in 0..20) {
        val d = len * (step / 20f)
        val (_, c0) = geom.passengerCoords(seg, d, 0)
        val (_, c3) = geom.passengerCoords(seg, d, 3)
        val span = kotlin.math.hypot(c3.first - c0.first, c3.second - c0.second)
        val localHalf = geom.localSafeHalfRoadWidthDp(seg, d)
        assertTrue(
          "Level 8 $seg step=$step span=$span exceeded localHalf=$localHalf",
          span <= localHalf * 2.00f,
        )
      }
    }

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
        assertTrue("Level 8 Bus #${v.id} x=$px out of bounds", px >= -0.05f && px <= def.gridCols + 0.05f)
        assertTrue("Level 8 Bus #${v.id} y=$py out of bounds", py >= -0.05f && py <= def.gridRows + 0.05f)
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
        assertFalse(
          "Level 8 buses ${i + 1} and ${j + 1} overlap",
          CollisionEngine.overlaps(boxA, CollisionEngine.boxForVehicle(b)),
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
          "Level 8 visual overlap between #${a.id}(x=${a.x},y=${a.y},ang=${a.effectiveAngleDeg}) and #${b.id}(x=${b.x},y=${b.y},ang=${b.effectiveAngleDeg})",
          CollisionEngine.overlaps(visA, visB),
        )
      }
    }

    val initiallyClearMystery =
      entities.filter {
        it.isMystery && CollisionEngine.checkPath(it, entities, def.gridCols, def.gridRows).isClear
      }
    assertTrue(
      "Level 8 mystery buses should be blocked at start, but these were clear: " +
        initiallyClearMystery.joinToString { "#${it.id}(x=${it.x},y=${it.y},ang=${it.effectiveAngleDeg})" },
      initiallyClearMystery.isEmpty(),
    )

    val canvasW = 720f
    val canvasH = 1600f
    val density = 2f
    val lotTop = canvasH * 0.452f
    val lotH = canvasH * 0.455f
    val cellPx = kotlin.math.min((canvasW * 0.86f) / 12f, (lotH * 0.88f) / 13f)
    val centerX = canvasW * 0.495f
    val centerY = lotTop + lotH * 0.515f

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
      val clears = sim.filter { !it.isMystery && CollisionEngine.checkPath(it, sim, def.gridCols, def.gridRows).isClear }
      assertTrue("Level 8 stuck with ${sim.size} buses remaining", clears.isNotEmpty())
      for (v in clears) {
        val path =
          com.example.game.buildBusExitPath(
            canvasW = canvasW,
            canvasH = canvasH,
            density = density,
            gridCols = def.gridCols,
            gridRows = def.gridRows,
            isOrthographicLot = def.isOrthographicLot,
            vehicle = v.copy(startX = v.x, startY = v.y, slotIndex = 1),
          )
        val expectedStartX = centerX + (v.x - def.gridCols * 0.5f) * cellPx
        val expectedStartY = centerY + (v.y - def.gridRows * 0.5f) * cellPx
        val startSample = path.sampleAtFraction(0f)
        assertEquals("Level 8 exit path startX mismatch for #${v.id}", expectedStartX, startSample.pos.x, 0.5f)
        assertEquals("Level 8 exit path startY mismatch for #${v.id}", expectedStartY, startSample.pos.y, 0.5f)

        val steps = 40
        for (s in 0..steps) {
          val sample = path.sampleAtFraction(s.toFloat() / steps)
          for (other in sim) {
            if (other.id == v.id) continue
            val ox = centerX + (other.x - def.gridCols * 0.5f) * cellPx
            val oy = centerY + (other.y - def.gridRows * 0.5f) * cellPx
            val gap =
              com.example.game.busCapsuleSurfaceGap(
                posA = sample.pos,
                angleDegA = sample.angleDeg,
                lenCellsA = v.lengthInCells,
                widCellsA = v.widthInCells,
                posB = androidx.compose.ui.geometry.Offset(ox, oy),
                angleDegB = other.effectiveAngleDeg,
                lenCellsB = other.lengthInCells,
                widCellsB = other.widthInCells,
                cellPx = path.cellPx,
              )
            assertTrue(
              "Level 8 #${v.id} overlaps parked #${other.id} along exit path (gap=$gap)",
              gap >= -3.0f,
            )
          }
        }
      }
      sim.remove(clears.first())
    }
    assertEquals(7, revealedCount)

    assertTrue("Level 8 must be DFS solvable", CollisionEngine.canClearAll(entities, emptyList(), def.gridCols, def.gridRows))
  }
}
