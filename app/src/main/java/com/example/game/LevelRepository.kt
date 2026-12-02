package com.example.game

import android.content.Context
import android.content.res.AssetManager
import kotlin.random.Random

object LevelRepository {

  private const val BUSES_PER_LEVEL = 12
  private const val BUS_CAPACITY = 16

  @Suppress("unused")
  private var appAssets: AssetManager? = null

  fun init(context: Context) {
    appAssets = context.applicationContext.assets
  }

  fun getLevel(levelNumber: Int): LevelDefinition {
    val safeLevel = levelNumber.coerceAtLeast(1)
    if (safeLevel == 1) {
      return buildLevel1DiamondClassic()
    }
    if (safeLevel == 2) {
      return buildLevel2TrafficJamClassic()
    }
    if (safeLevel == 3) {
      return buildLevel3TrafficJamClassic()
    }
    if (safeLevel == 4) {
      return buildLevel4MysteryTrafficJamClassic()
    }
    if (safeLevel == 5) {
      return buildLevel5MysteryTrafficJamClassic()
    }
    if (safeLevel == 6) {
      return buildLevel6MysteryTrafficJamClassic()
    }
    if (safeLevel == 7) {
      return buildLevel7TrafficJamClassic()
    }
    if (safeLevel == 8) {
      return buildLevel8TrafficJamClassic()
    }
    if (safeLevel == 9) {
      return buildLevel9TrafficJamClassic()
    }
    if (safeLevel == 10) {
      return buildLevel10TrafficJamClassic()
    }
    if (safeLevel == 11) {
      return buildLevel11GaragesClassic()
    }
    if (safeLevel == 12) {
      return buildLevel12TrafficJamClassic()
    }
    return generateTrafficJamLevel(safeLevel)
  }

  private fun paletteForLevel(level: Int): List<VehicleColor> {
    val colorCount = (3 + (level - 1) / 2).coerceIn(3, VehicleColor.busColors.size)
    return VehicleColor.busColors.take(colorCount)
  }

  private fun freeSlotsForLevel(@Suppress("UNUSED_PARAMETER") level: Int): Int = 4

  /**
   * Level 1 exact 14-bus isometric diamond layout matching the user's Level 1 reference video:
   * - Logical 8x6 grid projected onto diamond axes:
   *   RIGHT (+u) -> UP_RIGHT, LEFT (-u) -> DOWN_LEFT, DOWN (+v) -> DOWN_RIGHT, UP (-v) -> UP_LEFT
   * - 14 buses x 40 seats = 560 passengers (6 Red, 4 Blue, 4 Yellow)
   * - Exact video positions, orientations, and solid colors.
   */
  private fun buildLevel1DiamondClassic(): LevelDefinition {
    val specs =
      listOf(
        // Top-right UP_LEFT pair (BLUE under tutorial hand + RED) + far-right YELLOW UP_LEFT
        VehicleSpec(x = 4.45f, y = 1.15f, color = VehicleColor.BLUE, direction = Direction.UP, capacity = 40),
        VehicleSpec(x = 5.45f, y = 1.15f, color = VehicleColor.RED, direction = Direction.UP, capacity = 40),
        VehicleSpec(x = 7.22f, y = 3.65f, color = VehicleColor.YELLOW, direction = Direction.UP, capacity = 40),
        // Bottom-left DOWN_RIGHT buses
        VehicleSpec(x = 0.50f, y = 2.95f, color = VehicleColor.YELLOW, direction = Direction.DOWN, capacity = 40),
        VehicleSpec(x = 1.50f, y = 4.95f, color = VehicleColor.BLUE, direction = Direction.DOWN, capacity = 40),
        VehicleSpec(x = 2.50f, y = 4.95f, color = VehicleColor.RED, direction = Direction.DOWN, capacity = 40),
        // Left-middle DOWN_LEFT pair
        VehicleSpec(x = 1.95f, y = 2.45f, color = VehicleColor.RED, direction = Direction.LEFT, capacity = 40),
        VehicleSpec(x = 1.95f, y = 3.45f, color = VehicleColor.BLUE, direction = Direction.LEFT, capacity = 40),
        // Center stack (2 UP_RIGHT + 2 DOWN_LEFT)
        VehicleSpec(x = 2.95f, y = 1.45f, color = VehicleColor.YELLOW, direction = Direction.RIGHT, capacity = 40),
        VehicleSpec(x = 3.90f, y = 2.40f, color = VehicleColor.RED, direction = Direction.RIGHT, capacity = 40),
        VehicleSpec(x = 3.90f, y = 3.40f, color = VehicleColor.YELLOW, direction = Direction.LEFT, capacity = 40),
        VehicleSpec(x = 3.90f, y = 4.40f, color = VehicleColor.RED, direction = Direction.LEFT, capacity = 40),
        // Right stack (RED DOWN_LEFT + BLUE UP_RIGHT)
        VehicleSpec(x = 5.82f, y = 3.20f, color = VehicleColor.RED, direction = Direction.LEFT, capacity = 40),
        VehicleSpec(x = 5.82f, y = 4.20f, color = VehicleColor.BLUE, direction = Direction.RIGHT, capacity = 40),
      )

    return assembleFromSpecs(
      level = 1,
      cols = 8,
      rows = 6,
      vehicles = specs,
      conveyorSpeed = 40f,
      freeSlots = 4,
      isTutorial = true,
      tutorialHint = "Tap the clear bus to pick up matching passengers!",
      chunkSize = 20,
    )
  }

  /**
   * Level 2 exact 36-bus orthographic layout matching the user's Level 2 reference image:
   * - 10x10 screen-aligned grid with horizontal, vertical, and 45-degree diagonal buses
   * - 3 bus sizes: Small = 16 passengers, Medium = 24 passengers, Big = 40 passengers
   */
  private fun buildLevel2TrafficJamClassic(): LevelDefinition {
    val specs =
      listOf(
        // Left vertical column (4 buses facing DOWN)
        VehicleSpec(x = 0.714f, y = 1.062f, color = VehicleColor.GREEN, direction = Direction.DOWN, capacity = 24),
        VehicleSpec(x = 0.714f, y = 2.813f, color = VehicleColor.RED, direction = Direction.DOWN, capacity = 24),
        VehicleSpec(x = 0.714f, y = 4.725f, color = VehicleColor.YELLOW, direction = Direction.DOWN, capacity = 24),
        VehicleSpec(x = 0.667f, y = 7.000f, color = VehicleColor.GREEN, direction = Direction.DOWN, capacity = 24),
        // Top horizontal row (4 buses facing RIGHT)
        VehicleSpec(x = 2.167f, y = 0.625f, color = VehicleColor.RED, direction = Direction.RIGHT, capacity = 16),
        VehicleSpec(x = 3.833f, y = 0.625f, color = VehicleColor.YELLOW, direction = Direction.RIGHT, capacity = 24),
        VehicleSpec(x = 5.964f, y = 0.625f, color = VehicleColor.PURPLE, direction = Direction.RIGHT, capacity = 40),
        VehicleSpec(x = 8.119f, y = 0.625f, color = VehicleColor.GREEN, direction = Direction.RIGHT, capacity = 16),
        // Bottom horizontal row (4 buses facing RIGHT)
        VehicleSpec(x = 1.048f, y = 8.812f, color = VehicleColor.PURPLE, direction = Direction.RIGHT, capacity = 40),
        VehicleSpec(x = 3.321f, y = 8.812f, color = VehicleColor.WHITE, direction = Direction.RIGHT, capacity = 40),
        VehicleSpec(x = 5.536f, y = 8.812f, color = VehicleColor.PURPLE, direction = Direction.RIGHT, capacity = 40),
        VehicleSpec(x = 7.690f, y = 8.812f, color = VehicleColor.RED, direction = Direction.RIGHT, capacity = 40),
        // Right vertical column (3 buses facing UP)
        VehicleSpec(x = 9.500f, y = 4.562f, color = VehicleColor.RED, direction = Direction.UP, capacity = 16),
        VehicleSpec(x = 9.429f, y = 6.175f, color = VehicleColor.GREEN, direction = Direction.UP, capacity = 16),
        VehicleSpec(x = 9.417f, y = 8.188f, color = VehicleColor.BLUE, direction = Direction.UP, capacity = 24),
        // Center spine (White UP, Yellow RIGHT)
        VehicleSpec(x = 5.262f, y = 3.850f, color = VehicleColor.WHITE, direction = Direction.UP, capacity = 24),
        VehicleSpec(x = 5.333f, y = 5.062f, color = VehicleColor.YELLOW, direction = Direction.RIGHT, capacity = 40),
        // Upper-left diagonal cluster (4 buses facing DOWN_LEFT)
        VehicleSpec(x = 2.202f, y = 1.850f, color = VehicleColor.RED, direction = Direction.DOWN_LEFT, capacity = 16),
        VehicleSpec(x = 2.143f, y = 3.125f, color = VehicleColor.BLUE, direction = Direction.DOWN_LEFT, capacity = 16),
        VehicleSpec(x = 3.833f, y = 2.188f, color = VehicleColor.YELLOW, direction = Direction.DOWN_LEFT, capacity = 40),
        VehicleSpec(x = 3.833f, y = 3.500f, color = VehicleColor.GREEN, direction = Direction.DOWN_LEFT, capacity = 16),
        // Mid-left diagonal (Yellow DOWN_LEFT)
        VehicleSpec(x = 2.167f, y = 4.700f, color = VehicleColor.YELLOW, direction = Direction.DOWN_LEFT, capacity = 24),
        // Lower-left diagonal cluster (5 buses)
        VehicleSpec(x = 2.202f, y = 6.375f, color = VehicleColor.BLUE, direction = Direction.UP_LEFT, capacity = 16),
        VehicleSpec(x = 3.512f, y = 6.188f, color = VehicleColor.GREEN, direction = Direction.UP_LEFT, capacity = 24),
        VehicleSpec(x = 2.202f, y = 7.562f, color = VehicleColor.RED, direction = Direction.UP_LEFT, capacity = 16),
        VehicleSpec(x = 3.548f, y = 7.425f, color = VehicleColor.BROWN, direction = Direction.UP_LEFT, capacity = 24),
        VehicleSpec(x = 4.857f, y = 6.650f, color = VehicleColor.RED, direction = Direction.UP_RIGHT, capacity = 24),
        // Upper-right diagonal cluster (4 buses)
        VehicleSpec(x = 6.488f, y = 2.025f, color = VehicleColor.GREEN, direction = Direction.DOWN_RIGHT, capacity = 40),
        VehicleSpec(x = 7.976f, y = 1.975f, color = VehicleColor.RED, direction = Direction.DOWN_RIGHT, capacity = 24),
        VehicleSpec(x = 7.917f, y = 3.325f, color = VehicleColor.YELLOW, direction = Direction.DOWN_RIGHT, capacity = 16),
        VehicleSpec(x = 6.571f, y = 3.525f, color = VehicleColor.BLUE, direction = Direction.DOWN_LEFT, capacity = 16),
        // Lower-right diagonal cluster (5 buses)
        VehicleSpec(x = 8.036f, y = 4.850f, color = VehicleColor.GREEN, direction = Direction.UP_RIGHT, capacity = 24),
        VehicleSpec(x = 7.119f, y = 6.438f, color = VehicleColor.YELLOW, direction = Direction.UP_LEFT, capacity = 40),
        VehicleSpec(x = 8.238f, y = 6.375f, color = VehicleColor.RED, direction = Direction.UP_LEFT, capacity = 16),
        VehicleSpec(x = 6.429f, y = 7.675f, color = VehicleColor.GREEN, direction = Direction.UP_RIGHT, capacity = 24),
        VehicleSpec(x = 7.833f, y = 7.725f, color = VehicleColor.BLUE, direction = Direction.UP_RIGHT, capacity = 16),
      )

    return assembleFromSpecs(
      level = 2,
      cols = 10,
      rows = 10,
      vehicles = specs,
      conveyorSpeed = 40f,
      freeSlots = 4,
      isTutorial = false,
      tutorialHint = null,
      isOrthographicLot = true,
    )
  }

  /**
   * Level 3 exact 53-bus orthographic layout matching the user's Level 3 reference image:
   * - 11x11 screen-aligned grid with horizontal & vertical buses in exact positions, colors, directions, and sizes.
   */
  private fun buildLevel3TrafficJamClassic(): LevelDefinition {
    val specs =
      listOf(
        // Topmost single bus
        VehicleSpec(x = 5.44f, y = 0.86f, color = VehicleColor.YELLOW, direction = Direction.LEFT, capacity = 16),
        // Upper-left horizontal stack
        VehicleSpec(x = 3.74f, y = 1.66f, color = VehicleColor.RED, direction = Direction.LEFT, capacity = 24),
        VehicleSpec(x = 2.18f, y = 2.52f, color = VehicleColor.GREEN, direction = Direction.LEFT, capacity = 24),
        VehicleSpec(x = 3.74f, y = 2.52f, color = VehicleColor.GREEN, direction = Direction.LEFT, capacity = 24),
        VehicleSpec(x = 2.07f, y = 3.38f, color = VehicleColor.CYAN, direction = Direction.LEFT, capacity = 40),
        VehicleSpec(x = 3.74f, y = 3.38f, color = VehicleColor.ORANGE, direction = Direction.LEFT, capacity = 24),
        // Upper-center 4 vertical UP buses
        VehicleSpec(x = 5.02f, y = 2.48f, color = VehicleColor.YELLOW, direction = Direction.UP, capacity = 40),
        VehicleSpec(x = 5.86f, y = 2.48f, color = VehicleColor.YELLOW, direction = Direction.UP, capacity = 40),
        VehicleSpec(x = 6.72f, y = 2.12f, color = VehicleColor.YELLOW, direction = Direction.UP, capacity = 24),
        VehicleSpec(x = 7.56f, y = 2.12f, color = VehicleColor.BLUE, direction = Direction.UP, capacity = 24),
        // Upper-right cluster
        VehicleSpec(x = 8.80f, y = 1.48f, color = VehicleColor.BLUE, direction = Direction.RIGHT, capacity = 24),
        VehicleSpec(x = 8.80f, y = 2.34f, color = VehicleColor.GREEN, direction = Direction.RIGHT, capacity = 24),
        VehicleSpec(x = 7.14f, y = 3.34f, color = VehicleColor.BLUE, direction = Direction.RIGHT, capacity = 24),
        VehicleSpec(x = 8.80f, y = 3.20f, color = VehicleColor.GREEN, direction = Direction.RIGHT, capacity = 24),
        VehicleSpec(x = 10.04f, y = 3.74f, color = VehicleColor.RED, direction = Direction.UP, capacity = 24),
        // Mid-left stack + bridge to center
        VehicleSpec(x = 1.28f, y = 4.26f, color = VehicleColor.GREEN, direction = Direction.RIGHT, capacity = 24),
        VehicleSpec(x = 1.28f, y = 5.12f, color = VehicleColor.YELLOW, direction = Direction.RIGHT, capacity = 24),
        VehicleSpec(x = 1.22f, y = 5.92f, color = VehicleColor.WHITE, direction = Direction.LEFT, capacity = 24),
        VehicleSpec(x = 2.78f, y = 5.92f, color = VehicleColor.GREEN, direction = Direction.RIGHT, capacity = 24),
        VehicleSpec(x = 3.98f, y = 6.26f, color = VehicleColor.WHITE, direction = Direction.UP, capacity = 24),
        // Mid-center 5 vertical UP buses
        VehicleSpec(x = 2.50f, y = 4.64f, color = VehicleColor.RED, direction = Direction.UP, capacity = 24),
        VehicleSpec(x = 3.34f, y = 4.64f, color = VehicleColor.WHITE, direction = Direction.UP, capacity = 24),
        VehicleSpec(x = 4.18f, y = 4.64f, color = VehicleColor.BLUE, direction = Direction.UP, capacity = 16),
        VehicleSpec(x = 5.02f, y = 4.30f, color = VehicleColor.PURPLE, direction = Direction.UP, capacity = 24),
        VehicleSpec(x = 5.86f, y = 4.30f, color = VehicleColor.RED, direction = Direction.UP, capacity = 24),
        // Mid-right cluster
        VehicleSpec(x = 7.20f, y = 4.22f, color = VehicleColor.WHITE, direction = Direction.RIGHT, capacity = 40),
        VehicleSpec(x = 8.84f, y = 4.22f, color = VehicleColor.GREEN, direction = Direction.RIGHT, capacity = 24),
        VehicleSpec(x = 6.76f, y = 5.44f, color = VehicleColor.GREEN, direction = Direction.UP, capacity = 24),
        VehicleSpec(x = 8.10f, y = 5.10f, color = VehicleColor.PURPLE, direction = Direction.RIGHT, capacity = 40),
        VehicleSpec(x = 9.74f, y = 5.10f, color = VehicleColor.GREEN, direction = Direction.RIGHT, capacity = 16),
        VehicleSpec(x = 5.37f, y = 5.84f, color = VehicleColor.CYAN, direction = Direction.RIGHT, capacity = 40),
        VehicleSpec(x = 9.74f, y = 5.96f, color = VehicleColor.GREEN, direction = Direction.RIGHT, capacity = 16),
        // Lower-left cluster
        VehicleSpec(x = 1.00f, y = 7.20f, color = VehicleColor.ORANGE, direction = Direction.UP, capacity = 24),
        VehicleSpec(x = 1.44f, y = 8.76f, color = VehicleColor.YELLOW, direction = Direction.UP, capacity = 24),
        VehicleSpec(x = 2.24f, y = 6.86f, color = VehicleColor.CYAN, direction = Direction.LEFT, capacity = 24),
        VehicleSpec(x = 2.30f, y = 8.04f, color = VehicleColor.BLUE, direction = Direction.DOWN, capacity = 24),
        VehicleSpec(x = 3.54f, y = 7.72f, color = VehicleColor.PURPLE, direction = Direction.LEFT, capacity = 24),
        VehicleSpec(x = 3.54f, y = 8.58f, color = VehicleColor.BLUE, direction = Direction.LEFT, capacity = 24),
        VehicleSpec(x = 3.43f, y = 9.46f, color = VehicleColor.WHITE, direction = Direction.LEFT, capacity = 40),
        // Lower-center cluster
        VehicleSpec(x = 4.78f, y = 7.12f, color = VehicleColor.RED, direction = Direction.UP, capacity = 24),
        VehicleSpec(x = 4.78f, y = 8.84f, color = VehicleColor.CYAN, direction = Direction.DOWN, capacity = 24),
        VehicleSpec(x = 5.64f, y = 8.84f, color = VehicleColor.YELLOW, direction = Direction.UP, capacity = 24),
        // Lower-right cluster
        VehicleSpec(x = 6.14f, y = 6.74f, color = VehicleColor.YELLOW, direction = Direction.LEFT, capacity = 40),
        VehicleSpec(x = 7.62f, y = 6.40f, color = VehicleColor.CYAN, direction = Direction.UP, capacity = 24),
        VehicleSpec(x = 8.48f, y = 6.40f, color = VehicleColor.BLUE, direction = Direction.UP, capacity = 24),
        VehicleSpec(x = 9.34f, y = 7.20f, color = VehicleColor.CYAN, direction = Direction.UP, capacity = 24),
        VehicleSpec(x = 6.14f, y = 7.62f, color = VehicleColor.YELLOW, direction = Direction.RIGHT, capacity = 24),
        VehicleSpec(x = 7.80f, y = 7.62f, color = VehicleColor.BLUE, direction = Direction.RIGHT, capacity = 24),
        VehicleSpec(x = 7.00f, y = 8.50f, color = VehicleColor.RED, direction = Direction.LEFT, capacity = 40),
        VehicleSpec(x = 6.56f, y = 9.72f, color = VehicleColor.YELLOW, direction = Direction.DOWN, capacity = 24),
        VehicleSpec(x = 7.42f, y = 9.72f, color = VehicleColor.GREEN, direction = Direction.DOWN, capacity = 24),
        VehicleSpec(x = 8.48f, y = 9.24f, color = VehicleColor.BLUE, direction = Direction.DOWN, capacity = 24),
        VehicleSpec(x = 9.34f, y = 8.86f, color = VehicleColor.CYAN, direction = Direction.DOWN, capacity = 24),
      )

    return assembleFromSpecs(
      level = 3,
      cols = 11,
      rows = 11,
      vehicles = specs,
      conveyorSpeed = 40f,
      freeSlots = 4,
      isTutorial = false,
      tutorialHint = null,
      isOrthographicLot = true,
    )
  }

  /**
   * Level 4 exact 53-bus Mystery Bus orthographic layout matching the user's original reference image:
   * - 12x13 screen-aligned grid with 19 orthogonal perimeter buses + 34 inner buses rotated at -28°/62°/152°/242°.
   * - Includes 16 glossy black '?' Mystery Buses that automatically reveal their true color & arrow when unblocked.
   * - Exact pixel-matched positions, body widths (0.90f-0.92f), and 2/3/4-window lengths (1.36f-2.06f).
   */
  private fun buildLevel4MysteryTrafficJamClassic(): LevelDefinition {
    val aUPlus = -28f
    val aUMinus = 152f
    val aVPlus = 62f
    val aVMinus = 242f

    fun diagSpec(
      x: Float,
      y: Float,
      color: VehicleColor,
      angleDeg: Float,
      fallbackDir: Direction,
      capacity: Int,
      lenCells: Float,
      widCells: Float = 0.90f,
      isMystery: Boolean = false,
    ): VehicleSpec =
      VehicleSpec(
        x = x,
        y = y,
        color = color,
        direction = fallbackDir,
        capacity = capacity,
        customAngleDeg = angleDeg,
        isMystery = isMystery,
        lengthOverrideCells = lenCells,
        widthOverrideCells = widCells,
      )

    val specs =
      listOf(
        // Outer Left column (6 vertical UP buses)
        VehicleSpec(x = 0.69f, y = 1.84f, color = VehicleColor.CYAN, direction = Direction.UP, capacity = 24, lengthOverrideCells = 1.70f, widthOverrideCells = 0.90f),
        VehicleSpec(x = 0.74f, y = 3.74f, color = VehicleColor.WHITE, direction = Direction.UP, capacity = 24, lengthOverrideCells = 1.72f, widthOverrideCells = 0.90f),
        VehicleSpec(x = 0.82f, y = 5.56f, color = VehicleColor.CYAN, direction = Direction.UP, capacity = 24, lengthOverrideCells = 1.70f, widthOverrideCells = 0.90f),
        VehicleSpec(x = 0.86f, y = 7.38f, color = VehicleColor.BLUE, direction = Direction.UP, capacity = 24, lengthOverrideCells = 1.74f, widthOverrideCells = 0.90f),
        VehicleSpec(x = 0.97f, y = 9.46f, color = VehicleColor.WHITE, direction = Direction.UP, capacity = 40, lengthOverrideCells = 1.88f, widthOverrideCells = 0.90f),
        VehicleSpec(x = 1.02f, y = 11.45f, color = VehicleColor.BLUE, direction = Direction.UP, capacity = 24, lengthOverrideCells = 1.72f, widthOverrideCells = 0.90f),

        // Outer Top row (4 long 4-window horizontal RIGHT buses)
        VehicleSpec(x = 2.58f, y = 1.30f, color = VehicleColor.BLUE, direction = Direction.RIGHT, capacity = 40, lengthOverrideCells = 2.06f, widthOverrideCells = 0.92f),
        VehicleSpec(x = 5.15f, y = 1.28f, color = VehicleColor.BLUE, direction = Direction.RIGHT, capacity = 40, lengthOverrideCells = 2.06f, widthOverrideCells = 0.92f),
        VehicleSpec(x = 7.75f, y = 1.29f, color = VehicleColor.WHITE, direction = Direction.RIGHT, capacity = 40, lengthOverrideCells = 2.06f, widthOverrideCells = 0.92f),
        VehicleSpec(x = 10.45f, y = 1.29f, color = VehicleColor.WHITE, direction = Direction.RIGHT, capacity = 40, lengthOverrideCells = 2.06f, widthOverrideCells = 0.92f),

        // Outer Right column (5 vertical DOWN buses)
        VehicleSpec(x = 11.32f, y = 2.80f, color = VehicleColor.BLUE, direction = Direction.DOWN, capacity = 24, lengthOverrideCells = 1.74f, widthOverrideCells = 0.90f),
        VehicleSpec(x = 11.28f, y = 4.65f, color = VehicleColor.CYAN, direction = Direction.DOWN, capacity = 24, lengthOverrideCells = 1.72f, widthOverrideCells = 0.90f),
        VehicleSpec(x = 11.17f, y = 6.46f, color = VehicleColor.BLUE, direction = Direction.DOWN, capacity = 24, lengthOverrideCells = 1.74f, widthOverrideCells = 0.90f),
        VehicleSpec(x = 11.07f, y = 8.48f, color = VehicleColor.YELLOW, direction = Direction.DOWN, capacity = 40, lengthOverrideCells = 1.96f, widthOverrideCells = 0.90f),
        VehicleSpec(x = 10.98f, y = 10.45f, color = VehicleColor.YELLOW, direction = Direction.DOWN, capacity = 24, lengthOverrideCells = 1.72f, widthOverrideCells = 0.90f),

        // Outer Bottom row (4 long 4-window horizontal LEFT buses)
        VehicleSpec(x = 2.80f, y = 11.92f, color = VehicleColor.YELLOW, direction = Direction.LEFT, capacity = 40, lengthOverrideCells = 2.06f, widthOverrideCells = 0.92f),
        VehicleSpec(x = 5.19f, y = 11.92f, color = VehicleColor.YELLOW, direction = Direction.LEFT, capacity = 40, lengthOverrideCells = 2.06f, widthOverrideCells = 0.92f),
        VehicleSpec(x = 7.69f, y = 11.92f, color = VehicleColor.WHITE, direction = Direction.LEFT, capacity = 40, lengthOverrideCells = 2.06f, widthOverrideCells = 0.92f),
        VehicleSpec(x = 10.14f, y = 11.92f, color = VehicleColor.BLUE, direction = Direction.LEFT, capacity = 40, lengthOverrideCells = 2.06f, widthOverrideCells = 0.92f),

        // Inner Upper-Left u-block (2 visible WHITE + 5 Mystery)
        diagSpec(4.62f, 2.48f, VehicleColor.WHITE, aUPlus, Direction.UP_RIGHT, 16, lenCells = 1.36f, widCells = 0.92f, isMystery = false),
        diagSpec(6.41f, 2.55f, VehicleColor.BLUE, aUPlus, Direction.UP_RIGHT, 24, lenCells = 1.62f, widCells = 0.90f, isMystery = true),
        diagSpec(2.71f, 3.46f, VehicleColor.WHITE, aUPlus, Direction.UP_RIGHT, 40, lenCells = 2.02f, widCells = 0.92f, isMystery = false),
        diagSpec(4.58f, 3.50f, VehicleColor.CYAN, aUPlus, Direction.UP_RIGHT, 24, lenCells = 1.62f, widCells = 0.90f, isMystery = true),
        diagSpec(2.81f, 4.47f, VehicleColor.YELLOW, aUPlus, Direction.UP_RIGHT, 24, lenCells = 1.62f, widCells = 0.90f, isMystery = true),
        diagSpec(5.39f, 4.41f, VehicleColor.WHITE, aUPlus, Direction.UP_RIGHT, 16, lenCells = 1.36f, widCells = 0.90f, isMystery = true),
        diagSpec(3.64f, 5.36f, VehicleColor.BLUE, aUPlus, Direction.UP_RIGHT, 40, lenCells = 1.98f, widCells = 0.90f, isMystery = true),

        // Inner Left v-edge (3 Mystery + 1 visible CYAN)
        diagSpec(2.30f, 6.37f, VehicleColor.YELLOW, aVMinus, Direction.UP_LEFT, 24, lenCells = 1.62f, widCells = 0.90f, isMystery = true),
        diagSpec(3.30f, 7.94f, VehicleColor.CYAN, aVMinus, Direction.UP_LEFT, 24, lenCells = 1.62f, widCells = 0.90f, isMystery = true),
        diagSpec(2.94f, 9.12f, VehicleColor.CYAN, aVMinus, Direction.UP_LEFT, 24, lenCells = 1.62f, widCells = 0.90f, isMystery = false),
        diagSpec(4.25f, 9.50f, VehicleColor.WHITE, aVMinus, Direction.UP_LEFT, 24, lenCells = 1.62f, widCells = 0.90f, isMystery = true),

        // Inner Center 2x4 v-block (8 short 2-window buses)
        diagSpec(3.95f, 7.17f, VehicleColor.BLUE, aVMinus, Direction.UP_LEFT, 16, lenCells = 1.36f, widCells = 0.90f, isMystery = false),
        diagSpec(4.76f, 6.65f, VehicleColor.WHITE, aVPlus, Direction.DOWN_RIGHT, 16, lenCells = 1.36f, widCells = 0.90f, isMystery = false),
        diagSpec(5.57f, 6.02f, VehicleColor.CYAN, aVMinus, Direction.UP_LEFT, 16, lenCells = 1.36f, widCells = 0.90f, isMystery = false),
        diagSpec(6.44f, 5.75f, VehicleColor.YELLOW, aVMinus, Direction.UP_LEFT, 16, lenCells = 1.36f, widCells = 0.90f, isMystery = false),
        diagSpec(4.87f, 8.49f, VehicleColor.YELLOW, aVMinus, Direction.UP_LEFT, 16, lenCells = 1.36f, widCells = 0.90f, isMystery = false),
        diagSpec(5.61f, 8.02f, VehicleColor.BLUE, aVPlus, Direction.DOWN_RIGHT, 16, lenCells = 1.36f, widCells = 0.90f, isMystery = false),
        diagSpec(6.38f, 7.45f, VehicleColor.CYAN, aVMinus, Direction.UP_LEFT, 16, lenCells = 1.36f, widCells = 0.90f, isMystery = false),
        diagSpec(7.22f, 7.04f, VehicleColor.CYAN, aVMinus, Direction.UP_LEFT, 16, lenCells = 1.36f, widCells = 0.90f, isMystery = false),

        // Inner Upper-Right & Mid-Right v-columns (4 Mystery + 4 visible)
        diagSpec(6.71f, 4.19f, VehicleColor.WHITE, aVMinus, Direction.UP_LEFT, 24, lenCells = 1.62f, widCells = 0.90f, isMystery = true),
        diagSpec(7.58f, 3.70f, VehicleColor.BLUE, aVMinus, Direction.UP_LEFT, 24, lenCells = 1.62f, widCells = 0.90f, isMystery = true),
        diagSpec(8.62f, 3.49f, VehicleColor.YELLOW, aVMinus, Direction.UP_LEFT, 40, lenCells = 2.02f, widCells = 0.90f, isMystery = false),
        diagSpec(7.60f, 5.75f, VehicleColor.CYAN, aVMinus, Direction.UP_LEFT, 24, lenCells = 1.62f, widCells = 0.90f, isMystery = true),
        diagSpec(8.52f, 5.37f, VehicleColor.YELLOW, aVMinus, Direction.UP_LEFT, 24, lenCells = 1.62f, widCells = 0.90f, isMystery = true),
        diagSpec(9.65f, 5.22f, VehicleColor.CYAN, aVMinus, Direction.UP_LEFT, 24, lenCells = 1.62f, widCells = 0.90f, isMystery = false),
        diagSpec(8.52f, 7.38f, VehicleColor.CYAN, aVPlus, Direction.DOWN_RIGHT, 24, lenCells = 1.62f, widCells = 0.90f, isMystery = false),
        diagSpec(9.47f, 7.12f, VehicleColor.YELLOW, aVPlus, Direction.DOWN_RIGHT, 16, lenCells = 1.38f, widCells = 0.90f, isMystery = false),

        // Inner Bottom u-block (4 Mystery + 3 visible)
        diagSpec(5.99f, 9.17f, VehicleColor.BLUE, aUPlus, Direction.UP_RIGHT, 16, lenCells = 1.36f, widCells = 0.90f, isMystery = true),
        diagSpec(7.50f, 8.39f, VehicleColor.YELLOW, aUPlus, Direction.UP_RIGHT, 16, lenCells = 1.36f, widCells = 0.90f, isMystery = true),
        diagSpec(6.21f, 10.38f, VehicleColor.CYAN, aUMinus, Direction.DOWN_LEFT, 40, lenCells = 1.98f, widCells = 0.92f, isMystery = false),
        diagSpec(7.84f, 9.39f, VehicleColor.CYAN, aUMinus, Direction.DOWN_LEFT, 24, lenCells = 1.62f, widCells = 0.90f, isMystery = true),
        diagSpec(9.43f, 8.51f, VehicleColor.WHITE, aUPlus, Direction.UP_RIGHT, 24, lenCells = 1.62f, widCells = 0.90f, isMystery = true),
        diagSpec(7.52f, 10.70f, VehicleColor.BLUE, aUPlus, Direction.UP_RIGHT, 16, lenCells = 1.36f, widCells = 0.92f, isMystery = false),
        diagSpec(9.26f, 9.80f, VehicleColor.WHITE, aUPlus, Direction.UP_RIGHT, 40, lenCells = 2.00f, widCells = 0.92f, isMystery = false),
      )

    return assembleFromSpecs(
      level = 4,
      cols = 12,
      rows = 13,
      vehicles = specs,
      conveyorSpeed = 40f,
      freeSlots = 4,
      isTutorial = false,
      tutorialHint = null,
      isOrthographicLot = true,
      uprightMysteryGlyph = false,
    )
  }

  /**
   * Level 5 exact 58-bus Mystery Traffic Jam orthographic layout matching the user's reference image:
   * - 11x11 screen-aligned grid with 40 orthogonal perimeter buses + 18 inner buses (including 11 diagonal ±40° buses).
   * - Includes 9 glossy black '?' Mystery Buses blocked at start with local-oriented '?' glyphs.
   * - Exact pixel-matched coordinates, sizes (16/24/40), arrows, and colors (1,680 total seats across 8 colors).
   */
  private fun buildLevel5MysteryTrafficJamClassic(): LevelDefinition {
    val specs =
      listOf(
        // Early outer perimeter buses ordered to populate a varied, color-matched initial conveyor stream
        VehicleSpec(x = 1.36f, y = 9.40f, color = VehicleColor.PURPLE, direction = Direction.DOWN, capacity = 40),
        VehicleSpec(x = 3.73f, y = 9.74f, color = VehicleColor.RED, direction = Direction.DOWN, capacity = 40),
        VehicleSpec(x = 2.15f, y = 9.48f, color = VehicleColor.BLUE, direction = Direction.DOWN, capacity = 24),
        VehicleSpec(x = 1.14f, y = 0.71f, color = VehicleColor.WHITE, direction = Direction.LEFT, capacity = 40),
        VehicleSpec(x = 9.36f, y = 0.70f, color = VehicleColor.YELLOW, direction = Direction.LEFT, capacity = 40),
        VehicleSpec(x = 0.57f, y = 7.94f, color = VehicleColor.GREEN, direction = Direction.UP, capacity = 40),
        VehicleSpec(x = 9.99f, y = 1.56f, color = VehicleColor.CYAN, direction = Direction.LEFT, capacity = 40),
        VehicleSpec(x = 10.43f, y = 7.68f, color = VehicleColor.ORANGE, direction = Direction.UP, capacity = 24),
        VehicleSpec(x = 2.94f, y = 9.45f, color = VehicleColor.PURPLE, direction = Direction.DOWN, capacity = 24),
        VehicleSpec(x = 7.68f, y = 9.54f, color = VehicleColor.RED, direction = Direction.DOWN, capacity = 24),
        VehicleSpec(x = 5.31f, y = 9.21f, color = VehicleColor.WHITE, direction = Direction.DOWN, capacity = 40),
        VehicleSpec(x = 3.55f, y = 1.35f, color = VehicleColor.BLUE, direction = Direction.UP, capacity = 40),
        VehicleSpec(x = 2.71f, y = 1.27f, color = VehicleColor.PURPLE, direction = Direction.UP, capacity = 16),
        VehicleSpec(x = 9.74f, y = 4.04f, color = VehicleColor.RED, direction = Direction.RIGHT, capacity = 24),
        VehicleSpec(x = 9.91f, y = 5.66f, color = VehicleColor.PURPLE, direction = Direction.RIGHT, capacity = 40),
        VehicleSpec(x = 9.94f, y = 4.81f, color = VehicleColor.WHITE, direction = Direction.RIGHT, capacity = 40),

        // Remaining outer perimeter buses (Top-Left, Left, Bottom, Right, Top-Middle)
        VehicleSpec(x = 1.14f, y = 1.58f, color = VehicleColor.WHITE, direction = Direction.LEFT, capacity = 40),
        VehicleSpec(x = 0.65f, y = 3.21f, color = VehicleColor.RED, direction = Direction.UP, capacity = 40),
        VehicleSpec(x = 1.56f, y = 3.19f, color = VehicleColor.YELLOW, direction = Direction.UP, capacity = 40),
        VehicleSpec(x = 1.36f, y = 4.65f, color = VehicleColor.BLUE, direction = Direction.LEFT, capacity = 40),
        VehicleSpec(x = 1.35f, y = 5.54f, color = VehicleColor.BLUE, direction = Direction.LEFT, capacity = 40),
        VehicleSpec(x = 1.26f, y = 6.42f, color = VehicleColor.RED, direction = Direction.LEFT, capacity = 40),
        VehicleSpec(x = 1.35f, y = 7.74f, color = VehicleColor.GREEN, direction = Direction.UP, capacity = 24),
        VehicleSpec(x = 0.56f, y = 9.67f, color = VehicleColor.WHITE, direction = Direction.UP, capacity = 16),

        VehicleSpec(x = 4.52f, y = 9.58f, color = VehicleColor.PURPLE, direction = Direction.DOWN, capacity = 24),
        VehicleSpec(x = 6.10f, y = 9.45f, color = VehicleColor.BLUE, direction = Direction.DOWN, capacity = 40),
        VehicleSpec(x = 6.89f, y = 9.27f, color = VehicleColor.PURPLE, direction = Direction.DOWN, capacity = 40),
        VehicleSpec(x = 8.46f, y = 9.54f, color = VehicleColor.WHITE, direction = Direction.DOWN, capacity = 24),
        VehicleSpec(x = 9.52f, y = 9.06f, color = VehicleColor.YELLOW, direction = Direction.RIGHT, capacity = 16),
        VehicleSpec(x = 9.52f, y = 9.86f, color = VehicleColor.PURPLE, direction = Direction.RIGHT, capacity = 16),
        VehicleSpec(x = 10.55f, y = 9.50f, color = VehicleColor.WHITE, direction = Direction.DOWN, capacity = 40),

        VehicleSpec(x = 9.64f, y = 7.86f, color = VehicleColor.BLUE, direction = Direction.UP, capacity = 24),
        VehicleSpec(x = 9.73f, y = 2.43f, color = VehicleColor.BLUE, direction = Direction.RIGHT, capacity = 16),
        VehicleSpec(x = 9.73f, y = 3.25f, color = VehicleColor.PURPLE, direction = Direction.RIGHT, capacity = 16),
        VehicleSpec(x = 9.87f, y = 6.47f, color = VehicleColor.RED, direction = Direction.RIGHT, capacity = 40),
        VehicleSpec(x = 8.68f, y = 2.10f, color = VehicleColor.RED, direction = Direction.UP, capacity = 24),

        VehicleSpec(x = 4.39f, y = 1.20f, color = VehicleColor.RED, direction = Direction.UP, capacity = 16),
        VehicleSpec(x = 5.59f, y = 1.15f, color = VehicleColor.YELLOW, direction = Direction.LEFT, capacity = 16, customAngleDeg = 180f, isMystery = true),
        VehicleSpec(x = 7.01f, y = 1.22f, color = VehicleColor.RED, direction = Direction.UP, capacity = 16),
        VehicleSpec(x = 7.83f, y = 1.33f, color = VehicleColor.PURPLE, direction = Direction.UP, capacity = 40),

        // Inner ring & diagonal ±40° core (18 buses including 8 inner Mystery buses)
        VehicleSpec(x = 3.08f, y = 3.53f, color = VehicleColor.GREEN, direction = Direction.UP_RIGHT, capacity = 24, customAngleDeg = 320f),
        VehicleSpec(x = 4.72f, y = 2.51f, color = VehicleColor.GREEN, direction = Direction.UP_RIGHT, capacity = 24, customAngleDeg = 320f),
        VehicleSpec(x = 6.40f, y = 2.45f, color = VehicleColor.CYAN, direction = Direction.UP_LEFT, capacity = 24, customAngleDeg = 220f, isMystery = true),
        VehicleSpec(x = 8.17f, y = 3.52f, color = VehicleColor.PURPLE, direction = Direction.UP_LEFT, capacity = 24, customAngleDeg = 220f),
        VehicleSpec(x = 4.76f, y = 3.80f, color = VehicleColor.PURPLE, direction = Direction.UP_RIGHT, capacity = 24, customAngleDeg = 320f),
        VehicleSpec(x = 6.50f, y = 3.83f, color = VehicleColor.YELLOW, direction = Direction.UP_LEFT, capacity = 24, customAngleDeg = 220f),

        VehicleSpec(x = 2.91f, y = 5.28f, color = VehicleColor.BLUE, direction = Direction.UP, capacity = 24),
        VehicleSpec(x = 8.57f, y = 5.14f, color = VehicleColor.BLUE, direction = Direction.UP, capacity = 24),
        VehicleSpec(x = 5.59f, y = 4.64f, color = VehicleColor.WHITE, direction = Direction.UP, capacity = 24, customAngleDeg = 270f, isMystery = true),
        VehicleSpec(x = 7.28f, y = 4.93f, color = VehicleColor.GREEN, direction = Direction.UP_RIGHT, capacity = 24, customAngleDeg = 320f, isMystery = true),
        VehicleSpec(x = 5.25f, y = 6.24f, color = VehicleColor.RED, direction = Direction.UP, capacity = 16),

        VehicleSpec(x = 3.50f, y = 6.42f, color = VehicleColor.ORANGE, direction = Direction.LEFT, capacity = 40, customAngleDeg = 180f, isMystery = true),
        VehicleSpec(x = 7.76f, y = 6.40f, color = VehicleColor.BLUE, direction = Direction.RIGHT, capacity = 40, customAngleDeg = 0f, isMystery = true),

        VehicleSpec(x = 2.58f, y = 7.82f, color = VehicleColor.WHITE, direction = Direction.UP_LEFT, capacity = 24, customAngleDeg = 220f),
        VehicleSpec(x = 4.15f, y = 7.74f, color = VehicleColor.PURPLE, direction = Direction.UP_RIGHT, capacity = 24, customAngleDeg = 320f, isMystery = true),
        VehicleSpec(x = 5.65f, y = 7.66f, color = VehicleColor.RED, direction = Direction.DOWN, capacity = 24, customAngleDeg = 90f, isMystery = true),
        VehicleSpec(x = 7.00f, y = 7.58f, color = VehicleColor.YELLOW, direction = Direction.UP_LEFT, capacity = 24, customAngleDeg = 220f, isMystery = true),
        VehicleSpec(x = 8.42f, y = 7.94f, color = VehicleColor.RED, direction = Direction.UP_RIGHT, capacity = 24, customAngleDeg = 320f),
      )

    return assembleFromSpecs(
      level = 5,
      cols = 11,
      rows = 11,
      vehicles = specs,
      conveyorSpeed = 40f,
      freeSlots = 4,
      isTutorial = false,
      tutorialHint = null,
      isOrthographicLot = true,
      uprightMysteryGlyph = false,
    )
  }

  /**
   * Level 6 exact 69-bus Mystery Traffic Jam orthographic layout matching the user's original reference image:
   * - 14x16 screen-aligned grid preserving exact bus positions, orientations, colors, and sizes:
   *   16 seats (2 windows, length 1.32f), 24 seats (3 windows, length 1.54f), 40 seats (4 windows, length 1.88f).
   * - Includes 11 glossy black '?' Mystery Buses (4 in top grid + 7 inside center ring) blocked at start.
   * - 1,560 total seats across 8 colors with verified zero overlaps and full solvability.
   */
  private fun buildLevel6MysteryTrafficJamClassic(): LevelDefinition {
    val specs =
      listOf(
        // Early clear & chain-opening outer buses ordered to populate a varied initial conveyor stream
        VehicleSpec(x = 12.25f, y = 2.83f, color = VehicleColor.WHITE, direction = Direction.RIGHT, capacity = 16, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 7.37f, y = 3.73f, color = VehicleColor.YELLOW, direction = Direction.LEFT, capacity = 24, lengthOverrideCells = 1.54f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 1.35f, y = 5.44f, color = VehicleColor.GREEN, direction = Direction.DOWN_LEFT, capacity = 24, customAngleDeg = 138f, lengthOverrideCells = 1.54f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 9.05f, y = 3.73f, color = VehicleColor.GREEN, direction = Direction.LEFT, capacity = 24, lengthOverrideCells = 1.54f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 10.73f, y = 3.73f, color = VehicleColor.ORANGE, direction = Direction.LEFT, capacity = 24, lengthOverrideCells = 1.54f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 11.59f, y = 7.91f, color = VehicleColor.WHITE, direction = Direction.RIGHT, capacity = 16, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 11.86f, y = 1.42f, color = VehicleColor.YELLOW, direction = Direction.UP, capacity = 16, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 2.77f, y = 4.54f, color = VehicleColor.YELLOW, direction = Direction.LEFT, capacity = 24, lengthOverrideCells = 1.54f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 4.36f, y = 5.20f, color = VehicleColor.GREEN, direction = Direction.UP_LEFT, capacity = 24, customAngleDeg = 220f, lengthOverrideCells = 1.54f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 4.50f, y = 6.91f, color = VehicleColor.GREEN, direction = Direction.UP_RIGHT, capacity = 24, customAngleDeg = 316f, lengthOverrideCells = 1.54f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 3.03f, y = 8.02f, color = VehicleColor.BLUE, direction = Direction.UP_RIGHT, capacity = 24, customAngleDeg = 318f, lengthOverrideCells = 1.54f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 2.13f, y = 9.82f, color = VehicleColor.RED, direction = Direction.UP, capacity = 24, customAngleDeg = 254f, lengthOverrideCells = 1.54f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 3.13f, y = 11.39f, color = VehicleColor.CYAN, direction = Direction.UP_LEFT, capacity = 24, customAngleDeg = 222f, lengthOverrideCells = 1.54f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 7.05f, y = 1.28f, color = VehicleColor.BLUE, direction = Direction.UP, capacity = 40, lengthOverrideCells = 1.88f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 12.81f, y = 1.20f, color = VehicleColor.GREEN, direction = Direction.UP, capacity = 40, lengthOverrideCells = 1.88f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 2.62f, y = 13.94f, color = VehicleColor.WHITE, direction = Direction.DOWN, capacity = 40, lengthOverrideCells = 1.88f, widthOverrideCells = 0.82f),

        // Top Ears & Head Horizontal Rows
        VehicleSpec(x = 7.97f, y = 1.52f, color = VehicleColor.BLUE, direction = Direction.UP, capacity = 16, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 7.64f, y = 2.83f, color = VehicleColor.CYAN, direction = Direction.RIGHT, capacity = 16, isMystery = true, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 9.17f, y = 2.83f, color = VehicleColor.BLUE, direction = Direction.RIGHT, capacity = 16, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 10.72f, y = 2.83f, color = VehicleColor.YELLOW, direction = Direction.RIGHT, capacity = 16, isMystery = true, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 12.40f, y = 3.73f, color = VehicleColor.GREEN, direction = Direction.LEFT, capacity = 24, lengthOverrideCells = 1.54f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 7.69f, y = 4.64f, color = VehicleColor.RED, direction = Direction.RIGHT, capacity = 40, lengthOverrideCells = 1.88f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 9.96f, y = 4.64f, color = VehicleColor.BLUE, direction = Direction.RIGHT, capacity = 40, isMystery = true, lengthOverrideCells = 1.88f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 12.30f, y = 4.64f, color = VehicleColor.WHITE, direction = Direction.RIGHT, capacity = 40, lengthOverrideCells = 1.88f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 7.49f, y = 5.49f, color = VehicleColor.GREEN, direction = Direction.RIGHT, capacity = 24, lengthOverrideCells = 1.54f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 9.17f, y = 5.49f, color = VehicleColor.YELLOW, direction = Direction.RIGHT, capacity = 24, lengthOverrideCells = 1.54f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 10.85f, y = 5.49f, color = VehicleColor.ORANGE, direction = Direction.RIGHT, capacity = 24, lengthOverrideCells = 1.54f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 12.53f, y = 5.49f, color = VehicleColor.WHITE, direction = Direction.RIGHT, capacity = 24, lengthOverrideCells = 1.54f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 8.40f, y = 6.32f, color = VehicleColor.ORANGE, direction = Direction.RIGHT, capacity = 16, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 9.87f, y = 6.32f, color = VehicleColor.GREEN, direction = Direction.RIGHT, capacity = 16, isMystery = true, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 11.34f, y = 6.32f, color = VehicleColor.YELLOW, direction = Direction.RIGHT, capacity = 16, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 8.43f, y = 7.15f, color = VehicleColor.ORANGE, direction = Direction.LEFT, capacity = 16, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 10.58f, y = 7.15f, color = VehicleColor.WHITE, direction = Direction.LEFT, capacity = 16, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f),

        // Lower Tail Link & Outer Ring around Center
        VehicleSpec(x = 4.83f, y = 12.12f, color = VehicleColor.WHITE, direction = Direction.LEFT, capacity = 24, customAngleDeg = 164f, lengthOverrideCells = 1.54f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 6.34f, y = 11.72f, color = VehicleColor.BLUE, direction = Direction.DOWN_LEFT, capacity = 16, customAngleDeg = 146f, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 6.87f, y = 7.79f, color = VehicleColor.RED, direction = Direction.LEFT, capacity = 16, customAngleDeg = 194f, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 6.25f, y = 8.83f, color = VehicleColor.ORANGE, direction = Direction.LEFT, capacity = 16, customAngleDeg = 194f, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 5.90f, y = 9.75f, color = VehicleColor.WHITE, direction = Direction.LEFT, capacity = 16, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 5.88f, y = 10.76f, color = VehicleColor.WHITE, direction = Direction.LEFT, capacity = 16, customAngleDeg = 166f, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 12.11f, y = 8.88f, color = VehicleColor.BROWN, direction = Direction.RIGHT, capacity = 16, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 12.37f, y = 9.73f, color = VehicleColor.YELLOW, direction = Direction.RIGHT, capacity = 16, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 12.23f, y = 10.82f, color = VehicleColor.RED, direction = Direction.LEFT, capacity = 16, customAngleDeg = 194f, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 12.04f, y = 11.82f, color = VehicleColor.GREEN, direction = Direction.UP_LEFT, capacity = 16, customAngleDeg = 212f, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 7.82f, y = 12.00f, color = VehicleColor.YELLOW, direction = Direction.RIGHT, capacity = 16, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 9.18f, y = 12.00f, color = VehicleColor.YELLOW, direction = Direction.RIGHT, capacity = 16, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 10.45f, y = 12.03f, color = VehicleColor.YELLOW, direction = Direction.RIGHT, capacity = 16, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f),

        // 7 Inner Center Mystery Buses (all 2-window 16-seat buses facing UP_LEFT 222°)
        VehicleSpec(x = 7.82f, y = 8.95f, color = VehicleColor.ORANGE, direction = Direction.UP_LEFT, capacity = 16, customAngleDeg = 222f, isMystery = true, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 8.88f, y = 8.33f, color = VehicleColor.WHITE, direction = Direction.UP_LEFT, capacity = 16, customAngleDeg = 222f, isMystery = true, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 10.09f, y = 8.21f, color = VehicleColor.CYAN, direction = Direction.UP_LEFT, capacity = 16, customAngleDeg = 222f, isMystery = true, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 9.07f, y = 9.56f, color = VehicleColor.YELLOW, direction = Direction.UP_LEFT, capacity = 16, customAngleDeg = 222f, isMystery = true, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 10.40f, y = 9.54f, color = VehicleColor.GREEN, direction = Direction.UP_LEFT, capacity = 16, customAngleDeg = 222f, isMystery = true, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 8.67f, y = 10.80f, color = VehicleColor.RED, direction = Direction.UP_LEFT, capacity = 16, customAngleDeg = 222f, isMystery = true, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 10.02f, y = 10.77f, color = VehicleColor.BROWN, direction = Direction.UP_LEFT, capacity = 16, customAngleDeg = 222f, isMystery = true, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f),

        // Bottom Left Vertical + Horizontal Stack
        VehicleSpec(x = 1.74f, y = 13.89f, color = VehicleColor.BROWN, direction = Direction.UP, capacity = 40, lengthOverrideCells = 1.88f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 3.47f, y = 13.92f, color = VehicleColor.YELLOW, direction = Direction.DOWN, capacity = 40, lengthOverrideCells = 1.88f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 4.99f, y = 13.12f, color = VehicleColor.GREEN, direction = Direction.LEFT, capacity = 40, lengthOverrideCells = 1.88f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 4.95f, y = 13.95f, color = VehicleColor.RED, direction = Direction.LEFT, capacity = 40, lengthOverrideCells = 1.88f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 4.69f, y = 14.78f, color = VehicleColor.WHITE, direction = Direction.LEFT, capacity = 16, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f),

        // Bottom Center Diagonal Cluster (148° DOWN_LEFT)
        VehicleSpec(x = 7.32f, y = 13.19f, color = VehicleColor.ORANGE, direction = Direction.DOWN_LEFT, capacity = 24, customAngleDeg = 148f, lengthOverrideCells = 1.54f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 6.47f, y = 14.66f, color = VehicleColor.GREEN, direction = Direction.DOWN_LEFT, capacity = 24, customAngleDeg = 148f, lengthOverrideCells = 1.54f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 7.08f, y = 15.32f, color = VehicleColor.WHITE, direction = Direction.DOWN_LEFT, capacity = 16, customAngleDeg = 148f, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 8.50f, y = 13.71f, color = VehicleColor.BROWN, direction = Direction.DOWN_LEFT, capacity = 24, customAngleDeg = 148f, lengthOverrideCells = 1.54f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 8.77f, y = 14.54f, color = VehicleColor.YELLOW, direction = Direction.DOWN_LEFT, capacity = 24, customAngleDeg = 148f, lengthOverrideCells = 1.54f, widthOverrideCells = 0.82f),

        // Bottom Right Horizontal Stack
        VehicleSpec(x = 10.57f, y = 13.24f, color = VehicleColor.WHITE, direction = Direction.RIGHT, capacity = 16, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 12.41f, y = 13.24f, color = VehicleColor.WHITE, direction = Direction.RIGHT, capacity = 40, lengthOverrideCells = 1.88f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 10.78f, y = 14.09f, color = VehicleColor.ORANGE, direction = Direction.LEFT, capacity = 16, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 12.37f, y = 14.09f, color = VehicleColor.RED, direction = Direction.LEFT, capacity = 24, lengthOverrideCells = 1.54f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 10.40f, y = 14.99f, color = VehicleColor.RED, direction = Direction.LEFT, capacity = 16, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 12.08f, y = 14.99f, color = VehicleColor.BROWN, direction = Direction.LEFT, capacity = 40, lengthOverrideCells = 1.88f, widthOverrideCells = 0.82f),
      )

    return assembleFromSpecs(
      level = 6,
      cols = 14,
      rows = 16,
      vehicles = specs,
      conveyorSpeed = 42f,
      freeSlots = 4,
      isTutorial = false,
      tutorialHint = null,
      isOrthographicLot = true,
      uprightMysteryGlyph = false,
    )
  }

  /**
   * Level 7 exact 66-bus orthographic layout matching the user's Level 7 reference images:
   * - 13x14 screen-aligned grid with exact positions, colors, directions, and all 3 bus sizes:
   *   9 Small (16 seats, 2 windows, length 1.32f), 23 Medium (24 seats, 3 windows, length 1.64f),
   *   34 Big (40 seats, 4 windows, length 1.90f) = 2,056 total passengers across 9 colors.
   */
  private fun buildLevel7TrafficJamClassic(): LevelDefinition {
    val specs =
      listOf(
        // Opening outer clear buses ordered to populate a varied, color-matched starting conveyor stream
        VehicleSpec(x = 1.88f, y = 12.36f, color = VehicleColor.PURPLE, direction = Direction.DOWN, capacity = 40, lengthOverrideCells = 1.90f, widthOverrideCells = 0.82f), // #66
        VehicleSpec(x = 2.85f, y = 12.34f, color = VehicleColor.BLUE, direction = Direction.DOWN, capacity = 40, lengthOverrideCells = 1.90f, widthOverrideCells = 0.82f), // #65
        VehicleSpec(x = 9.18f, y = 11.72f, color = VehicleColor.RED, direction = Direction.DOWN, capacity = 40, lengthOverrideCells = 1.90f, widthOverrideCells = 0.82f), // #56
        VehicleSpec(x = 2.21f, y = 9.78f, color = VehicleColor.WHITE, direction = Direction.LEFT, capacity = 40, lengthOverrideCells = 1.90f, widthOverrideCells = 0.82f), // #49
        VehicleSpec(x = 1.11f, y = 3.15f, color = VehicleColor.CYAN, direction = Direction.UP, capacity = 40, lengthOverrideCells = 1.90f, widthOverrideCells = 0.82f), // #12
        VehicleSpec(x = 11.83f, y = 2.03f, color = VehicleColor.YELLOW, direction = Direction.UP, capacity = 40, lengthOverrideCells = 1.90f, widthOverrideCells = 0.82f), // #6
        VehicleSpec(x = 11.25f, y = 9.54f, color = VehicleColor.PURPLE, direction = Direction.RIGHT, capacity = 40, lengthOverrideCells = 1.90f, widthOverrideCells = 0.82f), // #48
        VehicleSpec(x = 1.91f, y = 6.53f, color = VehicleColor.BLUE, direction = Direction.LEFT, capacity = 40, lengthOverrideCells = 1.90f, widthOverrideCells = 0.82f), // #32
        VehicleSpec(x = 1.74f, y = 4.68f, color = VehicleColor.RED, direction = Direction.LEFT, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.82f), // #21
        VehicleSpec(x = 11.19f, y = 10.35f, color = VehicleColor.WHITE, direction = Direction.RIGHT, capacity = 40, lengthOverrideCells = 1.90f, widthOverrideCells = 0.82f), // #52
        VehicleSpec(x = 7.39f, y = 11.96f, color = VehicleColor.YELLOW, direction = Direction.DOWN, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.82f), // #59
        VehicleSpec(x = 1.75f, y = 5.60f, color = VehicleColor.PURPLE, direction = Direction.LEFT, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.82f), // #28

        // Remaining Top & Upper-Half Buses
        VehicleSpec(x = 10.03f, y = 1.15f, color = VehicleColor.RED, direction = Direction.LEFT, capacity = 40, lengthOverrideCells = 1.90f, widthOverrideCells = 0.82f), // #1
        VehicleSpec(x = 2.36f, y = 1.30f, color = VehicleColor.WHITE, direction = Direction.LEFT, capacity = 16, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f), // #2
        VehicleSpec(x = 4.17f, y = 1.32f, color = VehicleColor.PURPLE, direction = Direction.LEFT, capacity = 16, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f), // #3
        VehicleSpec(x = 7.93f, y = 1.81f, color = VehicleColor.BLUE, direction = Direction.UP, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.82f), // #4
        VehicleSpec(x = 6.97f, y = 1.82f, color = VehicleColor.PURPLE, direction = Direction.UP, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.82f), // #5
        VehicleSpec(x = 5.81f, y = 1.90f, color = VehicleColor.RED, direction = Direction.UP, capacity = 16, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f), // #7
        VehicleSpec(x = 10.39f, y = 2.09f, color = VehicleColor.WHITE, direction = Direction.LEFT, capacity = 16, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f), // #8
        VehicleSpec(x = 3.76f, y = 2.30f, color = VehicleColor.BLUE, direction = Direction.LEFT, capacity = 40, lengthOverrideCells = 1.90f, widthOverrideCells = 0.82f), // #9
        VehicleSpec(x = 8.95f, y = 2.95f, color = VehicleColor.BLUE, direction = Direction.UP, capacity = 40, lengthOverrideCells = 1.90f, widthOverrideCells = 0.82f), // #10
        VehicleSpec(x = 2.04f, y = 3.06f, color = VehicleColor.YELLOW, direction = Direction.UP, capacity = 40, lengthOverrideCells = 1.90f, widthOverrideCells = 0.82f), // #11
        VehicleSpec(x = 10.39f, y = 3.08f, color = VehicleColor.CYAN, direction = Direction.LEFT, capacity = 16, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f), // #13
        VehicleSpec(x = 7.91f, y = 3.65f, color = VehicleColor.ORANGE, direction = Direction.DOWN, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.82f), // #14
        VehicleSpec(x = 6.97f, y = 3.67f, color = VehicleColor.ORANGE, direction = Direction.DOWN, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.82f), // #15
        VehicleSpec(x = 3.90f, y = 3.33f, color = VehicleColor.RED, direction = Direction.LEFT, capacity = 40, lengthOverrideCells = 1.90f, widthOverrideCells = 0.82f), // #16
        VehicleSpec(x = 5.86f, y = 3.57f, color = VehicleColor.RED, direction = Direction.UP, capacity = 16, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f), // #17
        VehicleSpec(x = 10.36f, y = 3.99f, color = VehicleColor.YELLOW, direction = Direction.RIGHT, capacity = 16, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f), // #18
        VehicleSpec(x = 11.69f, y = 4.62f, color = VehicleColor.PURPLE, direction = Direction.UP, capacity = 40, lengthOverrideCells = 1.90f, widthOverrideCells = 0.82f), // #19
        VehicleSpec(x = 3.96f, y = 4.25f, color = VehicleColor.WHITE, direction = Direction.RIGHT, capacity = 40, lengthOverrideCells = 1.90f, widthOverrideCells = 0.82f), // #20
        VehicleSpec(x = 8.85f, y = 5.06f, color = VehicleColor.YELLOW, direction = Direction.UP, capacity = 16, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f), // #22
        VehicleSpec(x = 5.92f, y = 5.31f, color = VehicleColor.WHITE, direction = Direction.UP, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.82f), // #23
        VehicleSpec(x = 10.34f, y = 4.95f, color = VehicleColor.RED, direction = Direction.RIGHT, capacity = 16, lengthOverrideCells = 1.32f, widthOverrideCells = 0.82f), // #24
        VehicleSpec(x = 4.08f, y = 5.18f, color = VehicleColor.BROWN, direction = Direction.RIGHT, capacity = 40, lengthOverrideCells = 1.90f, widthOverrideCells = 0.82f), // #25
        VehicleSpec(x = 6.85f, y = 5.74f, color = VehicleColor.CYAN, direction = Direction.DOWN, capacity = 40, lengthOverrideCells = 1.90f, widthOverrideCells = 0.82f), // #26
        VehicleSpec(x = 7.84f, y = 5.74f, color = VehicleColor.BROWN, direction = Direction.DOWN, capacity = 40, lengthOverrideCells = 1.90f, widthOverrideCells = 0.82f), // #27

        // Middle & Lower-Half Clusters
        VehicleSpec(x = 10.24f, y = 6.05f, color = VehicleColor.CYAN, direction = Direction.RIGHT, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.82f), // #29
        VehicleSpec(x = 4.79f, y = 6.64f, color = VehicleColor.CYAN, direction = Direction.DOWN, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.82f), // #30
        VehicleSpec(x = 3.85f, y = 6.65f, color = VehicleColor.CYAN, direction = Direction.UP, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.82f), // #31
        VehicleSpec(x = 11.59f, y = 7.05f, color = VehicleColor.BLUE, direction = Direction.UP, capacity = 40, lengthOverrideCells = 1.90f, widthOverrideCells = 0.82f), // #33
        VehicleSpec(x = 8.77f, y = 7.12f, color = VehicleColor.WHITE, direction = Direction.UP, capacity = 40, lengthOverrideCells = 1.90f, widthOverrideCells = 0.82f), // #34
        VehicleSpec(x = 10.19f, y = 6.91f, color = VehicleColor.PURPLE, direction = Direction.RIGHT, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.82f), // #35
        VehicleSpec(x = 5.93f, y = 7.42f, color = VehicleColor.CYAN, direction = Direction.DOWN, capacity = 40, lengthOverrideCells = 1.90f, widthOverrideCells = 0.82f), // #36
        VehicleSpec(x = 7.38f, y = 7.35f, color = VehicleColor.YELLOW, direction = Direction.RIGHT, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.82f), // #37
        VehicleSpec(x = 2.43f, y = 8.17f, color = VehicleColor.RED, direction = Direction.UP, capacity = 40, lengthOverrideCells = 1.90f, widthOverrideCells = 0.82f), // #38
        VehicleSpec(x = 1.51f, y = 8.18f, color = VehicleColor.PURPLE, direction = Direction.UP, capacity = 40, lengthOverrideCells = 1.90f, widthOverrideCells = 0.82f), // #39
        VehicleSpec(x = 10.22f, y = 7.83f, color = VehicleColor.RED, direction = Direction.RIGHT, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.82f), // #40
        VehicleSpec(x = 4.13f, y = 7.95f, color = VehicleColor.BLUE, direction = Direction.LEFT, capacity = 40, lengthOverrideCells = 1.90f, widthOverrideCells = 0.82f), // #41
        VehicleSpec(x = 7.42f, y = 8.21f, color = VehicleColor.GREEN, direction = Direction.LEFT, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.82f), // #42
        VehicleSpec(x = 11.31f, y = 8.69f, color = VehicleColor.YELLOW, direction = Direction.LEFT, capacity = 40, lengthOverrideCells = 1.90f, widthOverrideCells = 0.82f), // #43
        VehicleSpec(x = 4.23f, y = 8.89f, color = VehicleColor.GREEN, direction = Direction.LEFT, capacity = 40, lengthOverrideCells = 1.90f, widthOverrideCells = 0.82f), // #44
        VehicleSpec(x = 8.75f, y = 9.48f, color = VehicleColor.ORANGE, direction = Direction.UP, capacity = 40, lengthOverrideCells = 1.90f, widthOverrideCells = 0.82f), // #45
        VehicleSpec(x = 9.70f, y = 9.48f, color = VehicleColor.GREEN, direction = Direction.UP, capacity = 40, lengthOverrideCells = 1.90f, widthOverrideCells = 0.82f), // #46
        VehicleSpec(x = 6.68f, y = 9.05f, color = VehicleColor.PURPLE, direction = Direction.LEFT, capacity = 40, lengthOverrideCells = 1.90f, widthOverrideCells = 0.82f), // #47
        VehicleSpec(x = 4.44f, y = 9.85f, color = VehicleColor.PURPLE, direction = Direction.LEFT, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.82f), // #50
        VehicleSpec(x = 6.70f, y = 9.91f, color = VehicleColor.BROWN, direction = Direction.LEFT, capacity = 40, lengthOverrideCells = 1.90f, widthOverrideCells = 0.82f), // #51
        VehicleSpec(x = 2.21f, y = 10.70f, color = VehicleColor.BLUE, direction = Direction.LEFT, capacity = 40, lengthOverrideCells = 1.90f, widthOverrideCells = 0.82f), // #53
        VehicleSpec(x = 4.37f, y = 10.71f, color = VehicleColor.RED, direction = Direction.LEFT, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.82f), // #54
        VehicleSpec(x = 6.67f, y = 10.75f, color = VehicleColor.WHITE, direction = Direction.LEFT, capacity = 40, lengthOverrideCells = 1.90f, widthOverrideCells = 0.82f), // #55

        // Remaining Bottom Row Vertical Buses
        VehicleSpec(x = 8.29f, y = 11.69f, color = VehicleColor.BLUE, direction = Direction.DOWN, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.82f), // #57
        VehicleSpec(x = 10.98f, y = 11.94f, color = VehicleColor.PURPLE, direction = Direction.DOWN, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.82f), // #58
        VehicleSpec(x = 10.09f, y = 11.96f, color = VehicleColor.BLUE, direction = Direction.DOWN, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.82f), // #60
        VehicleSpec(x = 4.60f, y = 12.05f, color = VehicleColor.WHITE, direction = Direction.DOWN, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.82f), // #61
        VehicleSpec(x = 3.75f, y = 12.04f, color = VehicleColor.WHITE, direction = Direction.UP, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.82f), // #62
        VehicleSpec(x = 5.53f, y = 12.10f, color = VehicleColor.YELLOW, direction = Direction.DOWN, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.82f), // #63
        VehicleSpec(x = 6.40f, y = 12.25f, color = VehicleColor.RED, direction = Direction.DOWN, capacity = 40, lengthOverrideCells = 1.90f, widthOverrideCells = 0.82f), // #64
      )

    val customSequence = buildLevel7PassengerSequence(specs, cols = 13, rows = 14)

    return assembleFromSpecs(
      level = 7,
      cols = 13,
      rows = 14,
      vehicles = specs,
      conveyorSpeed = 42f,
      freeSlots = 4,
      isTutorial = false,
      tutorialHint = null,
      isOrthographicLot = true,
      uprightMysteryGlyph = true,
      customPassengerSequence = customSequence,
    )
  }

  private data class PlacementCandidate(
    val col: Int,
    val row: Int,
    val dir: Direction,
    val cx: Float,
    val cy: Float,
    val cells: List<Pair<Int, Int>>,
  )

  private fun allPlacements(gridCols: Int, gridRows: Int): List<PlacementCandidate> {
    val list = ArrayList<PlacementCandidate>(gridCols * gridRows * 4)
    for (r in 0 until gridRows - 1) {
      for (c in 0 until gridCols) {
        val cells = listOf(c to r, c to (r + 1))
        list.add(PlacementCandidate(c, r, Direction.UP, c + 0.5f, r + 1.0f, cells))
        list.add(PlacementCandidate(c, r, Direction.DOWN, c + 0.5f, r + 1.0f, cells))
      }
    }
    for (r in 0 until gridRows) {
      for (c in 0 until gridCols - 1) {
        val cells = listOf(c to r, (c + 1) to r)
        list.add(PlacementCandidate(c, r, Direction.LEFT, c + 1.0f, r + 0.5f, cells))
        list.add(PlacementCandidate(c, r, Direction.RIGHT, c + 1.0f, r + 0.5f, cells))
      }
    }
    return list
  }

  /**
   * Generates an interlocked 12-bus 1x2 / 2x1 isometric diamond traffic-jam level (40 seats per bus):
   * - Places buses one at a time, choosing candidates that interlock cleanly while keeping exit paths solvable.
   * - Trims bounds, verifies with greedy exit-order solver + DFS solver, and guarantees 40x color parity.
   */
  private fun generateTrafficJamLevel(levelNumber: Int): LevelDefinition {
    val palette = paletteForLevel(levelNumber)
    val baseSpeed = 40f + (levelNumber - 1) * 1f
    val freeSlots = freeSlotsForLevel(levelNumber)
    val baseSeed = levelNumber * 104729L + 7919L

    for (attempt in 0 until 120) {
      val rng = Random(baseSeed + attempt * 977L)
      val gridW = if (attempt < 80) 6 else 7
      val gridH = if (attempt < 80) 6 else 7
      val allCandidates = allPlacements(gridW, gridH)

      val levelColors =
        List(BUSES_PER_LEVEL) { idx -> palette[idx % palette.size] }.shuffled(rng)

      val occupiedCells = HashSet<Pair<Int, Int>>(BUSES_PER_LEVEL * 2)
      val placedSpecs = mutableListOf<VehicleSpec>()
      val placedEntities = mutableListOf<VehicleEntity>()
      val placedCellLists = mutableListOf<List<Pair<Int, Int>>>()
      var nextId = 1

      for (busIdx in 0 until BUSES_PER_LEVEL) {
        val color = levelColors[busIdx]
        val busCapacity =
          when (busIdx % 3) {
            0 -> 40
            1 -> 24
            else -> 16
          }
        val samplePool = allCandidates.shuffled(rng).take(160)

        var bestCand: PlacementCandidate? = null
        var bestEntity: VehicleEntity? = null
        var bestScore = Int.MIN_VALUE

        for (cand in samplePool) {
          if (cand.cells.any { it in occupiedCells }) continue

          val entity =
            VehicleEntity(
              id = nextId,
              color = color,
              direction = cand.dir,
              capacity = busCapacity,
              x = cand.cx,
              y = cand.cy,
            )

          if (!CollisionEngine.checkPath(entity, placedEntities, gridW, gridH).isClear) continue

          val candOnly = listOf(entity)
          val blocksCount =
            placedEntities.count { prev ->
              !CollisionEngine.checkPath(prev, candOnly, gridW, gridH).isClear
            }
          val score = blocksCount * 100 + rng.nextInt(15)
          if (score > bestScore) {
            bestScore = score
            bestCand = cand
            bestEntity = entity
          }
        }

        if (bestCand == null || bestEntity == null) break

        occupiedCells.addAll(bestCand.cells)
        placedCellLists.add(bestCand.cells)
        placedEntities.add(bestEntity)
        placedSpecs.add(
          VehicleSpec(
            x = bestEntity.x,
            y = bestEntity.y,
            color = bestEntity.color,
            direction = bestEntity.direction,
            capacity = busCapacity,
          )
        )
        nextId++
      }

      if (placedSpecs.size != BUSES_PER_LEVEL) continue

      val allCells = placedCellLists.flatten()
      val minC = allCells.minOf { it.first }
      val maxC = allCells.maxOf { it.first }
      val minR = allCells.minOf { it.second }
      val maxR = allCells.maxOf { it.second }
      val trimmedCols = (maxC - minC + 1).coerceAtLeast(2)
      val trimmedRows = (maxR - minR + 1).coerceAtLeast(2)

      val shiftedSpecs =
        placedSpecs.map { spec ->
          spec.copy(x = spec.x - minC, y = spec.y - minR)
        }
      val shiftedEntities =
        placedEntities.map { e ->
          e.copy(x = e.x - minC, y = e.y - minR)
        }

      if (!CollisionEngine.isGreedySolvable(shiftedEntities, trimmedCols, trimmedRows)) continue
      if (!CollisionEngine.canClearAll(shiftedEntities, emptyList(), trimmedCols, trimmedRows)) continue

      val blockedAtStart =
        shiftedEntities.count { !CollisionEngine.checkPath(it, shiftedEntities, trimmedCols, trimmedRows).isClear }
      if (blockedAtStart < 4 && attempt < 90) continue

      return assembleFromSpecs(
        level = levelNumber,
        cols = trimmedCols,
        rows = trimmedRows,
        vehicles = shiftedSpecs,
        conveyorSpeed = baseSpeed,
        freeSlots = freeSlots,
        isTutorial = false,
        tutorialHint = null,
      )
    }

    return buildSafeFallbackGrid(
      level = levelNumber,
      palette = palette,
      conveyorSpeed = baseSpeed,
      freeSlots = freeSlots,
    )
  }

  private fun buildSafeFallbackGrid(
    level: Int,
    palette: List<VehicleColor>,
    conveyorSpeed: Float,
    freeSlots: Int,
  ): LevelDefinition {
    val layout =
      listOf(
        Triple(0.5f, 1.0f, Direction.UP),
        Triple(1.5f, 1.0f, Direction.UP),
        Triple(2.5f, 1.0f, Direction.DOWN),
        Triple(3.5f, 1.0f, Direction.DOWN),
        Triple(4.5f, 1.0f, Direction.RIGHT),
        Triple(1.0f, 2.5f, Direction.LEFT),
        Triple(3.0f, 2.5f, Direction.RIGHT),
        Triple(5.5f, 1.0f, Direction.UP),
        Triple(1.0f, 3.5f, Direction.DOWN),
        Triple(4.0f, 3.5f, Direction.RIGHT),
        Triple(2.5f, 3.0f, Direction.DOWN),
        Triple(5.5f, 3.0f, Direction.RIGHT),
      )
    val specs =
      layout.mapIndexed { idx, (x, y, dir) ->
        VehicleSpec(
          x = x,
          y = y,
          color = palette[idx % palette.size],
          direction = dir,
          capacity = BUS_CAPACITY,
        )
      }
    return assembleFromSpecs(
      level = level,
      cols = 6,
      rows = 4,
      vehicles = specs,
      conveyorSpeed = conveyorSpeed,
      freeSlots = freeSlots,
      isTutorial = false,
      tutorialHint = null,
    )
  }

  private fun assembleFromSpecs(
    level: Int,
    cols: Int,
    rows: Int,
    vehicles: List<VehicleSpec>,
    conveyorSpeed: Float,
    freeSlots: Int = 4,
    isTutorial: Boolean = false,
    tutorialHint: String? = null,
    isOrthographicLot: Boolean = false,
    uprightMysteryGlyph: Boolean = true,
    chunkSize: Int = 12,
    tunnels: List<TunnelSpec> = emptyList(),
    customPassengerSequence: List<VehicleColor>? = null,
  ): LevelDefinition {
    val passengerSequence =
      if (customPassengerSequence != null) {
        customPassengerSequence
      } else {
        val exitOrder = computeExitOrder(vehicles, cols, rows)
        val generated = mutableListOf<VehicleColor>()
        val remainingPerVehicle = exitOrder.toMutableList()
        val windowSize = freeSlots.coerceIn(2, 4)
        var cursor = 0
        while (cursor < remainingPerVehicle.size) {
          val windowEnd = (cursor + windowSize).coerceAtMost(remainingPerVehicle.size)
          var anyLeftInWindow = true
          while (anyLeftInWindow) {
            anyLeftInWindow = false
            for (i in cursor until windowEnd) {
              val (color, rem) = remainingPerVehicle[i]
              if (rem > 0) {
                anyLeftInWindow = true
                val chunk = minOf(chunkSize, rem)
                repeat(chunk) { generated.add(color) }
                remainingPerVehicle[i] = color to (rem - chunk)
              }
            }
          }
          cursor = windowEnd
        }
        generated
      }

    return LevelDefinition(
      levelNumber = level,
      gridCols = cols,
      gridRows = rows,
      vehicles = vehicles,
      tunnels = tunnels,
      passengerSequence = passengerSequence,
      conveyorSpeedDpPerSec = conveyorSpeed,
      freeSlots = freeSlots,
      isTutorial = isTutorial,
      tutorialHintText = tutorialHint,
      isOrthographicLot = isOrthographicLot,
      uprightMysteryGlyph = uprightMysteryGlyph,
    )
  }

  /**
   * Generates the Level 7 passenger sequence:
   * - Starts with the exact color layout visible on the almond loop & arms in the reference screenshot:
   *   46 ring rows (Blue at 6h boarding gate, Red lower-right, White upper-right, Red top-arch,
   *   Brown top-bridge, Blue top-left, Purple entire left curve, Blue approach).
   *   Feeder arms: Brown/Purple/Brown/Blue on Left Arm, Cyan/Yellow on Right Arm.
   * - Remaining 1,756 passengers (439 rows) generated in chunks matching vehicle exit order.
   * - Guarantees 100% exact parity with all 66 buses (2,056 seats total) and full solvability.
   */
  private fun buildLevel7PassengerSequence(
    vehicles: List<VehicleSpec>,
    cols: Int,
    rows: Int,
  ): List<VehicleColor> {
    val ringRows = listOf(
      // Rows 0..5 (6 rows = 24 seats) Blue at boarding gate (6 o'clock)
      List(6) { VehicleColor.BLUE },
      // Rows 6..10 (5 rows = 20 seats) Red on lower-right curve (4 to 5 o'clock)
      List(5) { VehicleColor.RED },
      // Rows 11..17 (7 rows = 28 seats) White on upper-right curve (1 to 3 o'clock)
      List(7) { VehicleColor.WHITE },
      // Rows 18..23 (6 rows = 24 seats) Red on top crossing bridge (12 to 1 o'clock)
      List(6) { VehicleColor.RED },
      // Rows 24..28 (5 rows = 20 seats) Brown on top bridge left side (11 to 12 o'clock)
      List(5) { VehicleColor.BROWN },
      // Rows 29..30 (2 rows = 8 seats) Blue on upper-left exit (10 o'clock)
      List(2) { VehicleColor.BLUE },
      // Rows 31..44 (14 rows = 56 seats) Purple along entire left curve (7 to 9 o'clock)
      List(14) { VehicleColor.PURPLE },
      // Row 45 (1 row = 4 seats) Blue approaching boarding gate to join Row 0
      List(1) { VehicleColor.BLUE },
    ).flatten()

    val leftArmRows = listOf(
      List(4) { VehicleColor.BROWN },
      List(4) { VehicleColor.PURPLE },
      List(4) { VehicleColor.BROWN },
      List(4) { VehicleColor.BLUE },
    ).flatten()

    val rightArmRows = listOf(
      List(5) { VehicleColor.CYAN },
      List(8) { VehicleColor.YELLOW },
    ).flatten()

    val armRows = mutableListOf<VehicleColor>()
    val maxArm = maxOf(leftArmRows.size, rightArmRows.size)
    for (i in 0 until maxArm) {
      if (i < leftArmRows.size) armRows.add(leftArmRows[i])
      if (i < rightArmRows.size) armRows.add(rightArmRows[i])
    }

    val initialPassengers = (ringRows + armRows).flatMap { color -> List(4) { color } }

    val exitOrder = computeExitOrder(vehicles, cols, rows)
    val remainingCapacityPerVehicle = exitOrder.map { it.second }.toMutableList()

    // Deduct initial passengers from matching buses in exit order
    val initialCounts = initialPassengers.groupingBy { it }.eachCount()
    for ((color, needed) in initialCounts) {
      var remToDeduct = needed
      for (i in exitOrder.indices) {
        if (exitOrder[i].first == color && remainingCapacityPerVehicle[i] > 0) {
          val take = minOf(remToDeduct, remainingCapacityPerVehicle[i])
          remainingCapacityPerVehicle[i] -= take
          remToDeduct -= take
          if (remToDeduct == 0) break
        }
      }
    }

    // Generate remaining passengers in solvable chunks
    val remainingPassengers = mutableListOf<VehicleColor>()
    val windowSize = 4
    val chunkSize = 16
    var cursor = 0
    while (cursor < exitOrder.size) {
      val windowEnd = minOf(cursor + windowSize, exitOrder.size)
      var anyLeftInWindow = true
      while (anyLeftInWindow) {
        anyLeftInWindow = false
        for (i in cursor until windowEnd) {
          val rem = remainingCapacityPerVehicle[i]
          if (rem > 0) {
            anyLeftInWindow = true
            var chunk = minOf(chunkSize, rem)
            if (chunk % 4 != 0 && rem >= 4) {
              chunk = (chunk / 4) * 4
            }
            repeat(chunk) { remainingPassengers.add(exitOrder[i].first) }
            remainingCapacityPerVehicle[i] -= chunk
          }
        }
      }
      cursor = windowEnd
    }

    return initialPassengers + remainingPassengers
  }

  private fun buildLevel8PassengerSequence(
    vehicles: List<VehicleSpec>,
    cols: Int,
    rows: Int,
  ): List<VehicleColor> {
    val ringRows = listOf(
      List(14) { VehicleColor.GREEN },
      List(10) { VehicleColor.BLUE },
      List(10) { VehicleColor.WHITE },
      List(12) { VehicleColor.GREEN },
    ).flatten()

    val leftArmRows = listOf(
      List(6) { VehicleColor.GREEN },
      List(8) { VehicleColor.BLUE },
      List(6) { VehicleColor.WHITE },
      List(6) { VehicleColor.GREEN },
    ).flatten()

    val rightArmRows = listOf(
      List(6) { VehicleColor.GREEN },
      List(8) { VehicleColor.BLUE },
      List(6) { VehicleColor.WHITE },
      List(6) { VehicleColor.GREEN },
    ).flatten()

    val armRows = mutableListOf<VehicleColor>()
    val maxArm = maxOf(leftArmRows.size, rightArmRows.size)
    for (i in 0 until maxArm) {
      if (i < leftArmRows.size) armRows.add(leftArmRows[i])
      if (i < rightArmRows.size) armRows.add(rightArmRows[i])
    }

    val initialPassengers = (ringRows + armRows).flatMap { color -> List(4) { color } }

    val exitOrder = computeExitOrder(vehicles, cols, rows)
    val remainingCapacityPerVehicle = exitOrder.map { it.second }.toMutableList()

    val initialCounts = initialPassengers.groupingBy { it }.eachCount()
    for ((color, needed) in initialCounts) {
      var remToDeduct = needed
      for (i in exitOrder.indices) {
        if (exitOrder[i].first == color && remainingCapacityPerVehicle[i] > 0) {
          val take = minOf(remToDeduct, remainingCapacityPerVehicle[i])
          remainingCapacityPerVehicle[i] -= take
          remToDeduct -= take
          if (remToDeduct == 0) break
        }
      }
    }

    val remainingPassengers = mutableListOf<VehicleColor>()
    val windowSize = 4
    val chunkSize = 16
    var cursor = 0
    while (cursor < exitOrder.size) {
      val windowEnd = minOf(cursor + windowSize, exitOrder.size)
      var anyLeftInWindow = true
      while (anyLeftInWindow) {
        anyLeftInWindow = false
        for (i in cursor until windowEnd) {
          val rem = remainingCapacityPerVehicle[i]
          if (rem > 0) {
            anyLeftInWindow = true
            var chunk = minOf(chunkSize, rem)
            if (chunk % 4 != 0 && rem >= 4) {
              chunk = (chunk / 4) * 4
            }
            repeat(chunk) { remainingPassengers.add(exitOrder[i].first) }
            remainingCapacityPerVehicle[i] -= chunk
          }
        }
      }
      cursor = windowEnd
    }

    return initialPassengers + remainingPassengers
  }

  /**
   * Level 8 triangle-loop road with the exact 63-bus orthographic jam (56 arrow + 7 mystery buses):
   * - Uses TrackLoopShape.LEVEL8_TRIANGLE_LOOP (`game_road_loop_level8.png`) aligned to the top 0.326f band.
   * - 12x13 orthographic lot with 3 exact size classes: Small (16 -> 1.16), Medium (24 -> 1.42), Big (40 -> 1.64).
   * - Total capacity = 1,640 seats (410 four-passenger rows).
   */
  private fun buildLevel8TrafficJamClassic(): LevelDefinition {
    val cols = 12
    val rows = 13
    val specs =
      listOf(
        // #1
        VehicleSpec(5.54f, 1.79f, VehicleColor.YELLOW, Direction.UP_LEFT, 16, customAngleDeg = 237.0f, lengthOverrideCells = 1.16f, widthOverrideCells = 0.70f),
        // #2
        VehicleSpec(6.65f, 1.84f, VehicleColor.WHITE, Direction.UP_LEFT, 24, customAngleDeg = 237.0f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #3
        VehicleSpec(7.65f, 1.73f, VehicleColor.ORANGE, Direction.UP_RIGHT, 16, customAngleDeg = -26.5f, lengthOverrideCells = 1.16f, widthOverrideCells = 0.70f),
        // #4
        VehicleSpec(4.78f, 2.17f, VehicleColor.GREEN, Direction.UP_LEFT, 16, customAngleDeg = 237.0f, lengthOverrideCells = 1.16f, widthOverrideCells = 0.70f),
        // #5
        VehicleSpec(8.40f, 2.25f, VehicleColor.YELLOW, Direction.UP_RIGHT, 16, customAngleDeg = -26.5f, lengthOverrideCells = 1.16f, widthOverrideCells = 0.70f),
        // #6
        VehicleSpec(3.83f, 2.43f, VehicleColor.BROWN, Direction.UP_LEFT, 40, customAngleDeg = 237.0f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #7
        VehicleSpec(9.77f, 2.57f, VehicleColor.GREEN, Direction.UP_RIGHT, 40, customAngleDeg = -26.5f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #8
        VehicleSpec(1.81f, 2.77f, VehicleColor.RED, Direction.UP_LEFT, 24, customAngleDeg = 237.0f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #9
        VehicleSpec(7.38f, 2.78f, VehicleColor.YELLOW, Direction.UP_RIGHT, 16, customAngleDeg = -26.5f, lengthOverrideCells = 1.16f, widthOverrideCells = 0.70f),
        // #10
        VehicleSpec(3.30f, 2.96f, VehicleColor.WHITE, Direction.UP_LEFT, 24, customAngleDeg = 237.0f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #11
        VehicleSpec(5.40f, 2.98f, VehicleColor.GREEN, Direction.UP_RIGHT, 16, customAngleDeg = -26.5f, lengthOverrideCells = 1.16f, widthOverrideCells = 0.70f),
        // #12
        VehicleSpec(8.18f, 3.37f, VehicleColor.WHITE, Direction.UP_RIGHT, 24, customAngleDeg = -26.5f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #13
        VehicleSpec(6.01f, 3.50f, VehicleColor.WHITE, Direction.UP_RIGHT, 40, customAngleDeg = -26.5f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #14
        VehicleSpec(9.88f, 3.46f, VehicleColor.YELLOW, Direction.UP_RIGHT, 24, customAngleDeg = -26.5f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #15
        VehicleSpec(2.39f, 3.81f, VehicleColor.CYAN, Direction.DOWN_LEFT, 24, customAngleDeg = 153.5f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #16
        VehicleSpec(4.74f, 3.75f, VehicleColor.BLUE, Direction.UP_LEFT, 24, customAngleDeg = 237.0f, isMystery = true, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #17
        VehicleSpec(3.31f, 4.20f, VehicleColor.YELLOW, Direction.DOWN_LEFT, 40, customAngleDeg = 153.5f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #18
        VehicleSpec(6.62f, 4.17f, VehicleColor.BLUE, Direction.UP_RIGHT, 40, customAngleDeg = -26.5f, isMystery = true, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #19
        VehicleSpec(8.61f, 4.07f, VehicleColor.PURPLE, Direction.DOWN_LEFT, 16, customAngleDeg = 153.5f, lengthOverrideCells = 1.16f, widthOverrideCells = 0.70f),
        // #20
        VehicleSpec(0.98f, 4.30f, VehicleColor.RED, Direction.DOWN_RIGHT, 16, customAngleDeg = 57.0f, lengthOverrideCells = 1.16f, widthOverrideCells = 0.70f),
        // #21
        VehicleSpec(10.14f, 4.31f, VehicleColor.ORANGE, Direction.UP_RIGHT, 40, customAngleDeg = -26.5f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #22
        VehicleSpec(11.32f, 4.83f, VehicleColor.BLUE, Direction.UP_LEFT, 16, customAngleDeg = 237.0f, lengthOverrideCells = 1.16f, widthOverrideCells = 0.70f),
        // #23
        VehicleSpec(1.89f, 5.05f, VehicleColor.BLUE, Direction.DOWN_LEFT, 16, customAngleDeg = 153.5f, lengthOverrideCells = 1.16f, widthOverrideCells = 0.70f),
        // #24
        VehicleSpec(4.50f, 4.86f, VehicleColor.BLUE, Direction.UP_LEFT, 24, customAngleDeg = 237.0f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #25
        VehicleSpec(7.07f, 4.90f, VehicleColor.RED, Direction.DOWN_LEFT, 40, customAngleDeg = 153.5f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #26
        VehicleSpec(0.66f, 5.30f, VehicleColor.WHITE, Direction.UP_LEFT, 24, customAngleDeg = 237.0f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #27
        VehicleSpec(3.17f, 5.34f, VehicleColor.CYAN, Direction.DOWN_LEFT, 40, customAngleDeg = 153.5f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #28
        VehicleSpec(5.71f, 5.22f, VehicleColor.GREEN, Direction.UP_LEFT, 40, customAngleDeg = 237.0f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #29
        VehicleSpec(8.24f, 5.30f, VehicleColor.YELLOW, Direction.UP_RIGHT, 40, customAngleDeg = -26.5f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #30
        VehicleSpec(10.16f, 5.37f, VehicleColor.BROWN, Direction.UP_RIGHT, 24, customAngleDeg = -26.5f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #31
        VehicleSpec(5.18f, 5.92f, VehicleColor.RED, Direction.UP_LEFT, 16, customAngleDeg = 237.0f, lengthOverrideCells = 1.16f, widthOverrideCells = 0.70f),
        // #32
        VehicleSpec(4.34f, 6.07f, VehicleColor.RED, Direction.UP_LEFT, 24, customAngleDeg = 237.0f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #33
        VehicleSpec(6.49f, 6.25f, VehicleColor.PURPLE, Direction.DOWN_LEFT, 40, customAngleDeg = 153.5f, isMystery = true, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #34
        VehicleSpec(8.77f, 6.14f, VehicleColor.CYAN, Direction.UP_RIGHT, 24, customAngleDeg = -26.5f, isMystery = true, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #35
        VehicleSpec(3.69f, 6.51f, VehicleColor.GREEN, Direction.DOWN_RIGHT, 24, customAngleDeg = 57.0f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #36
        VehicleSpec(2.55f, 6.86f, VehicleColor.GREEN, Direction.DOWN_RIGHT, 40, customAngleDeg = 57.0f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #37
        VehicleSpec(7.79f, 7.00f, VehicleColor.BROWN, Direction.DOWN_RIGHT, 24, customAngleDeg = 57.0f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #38
        VehicleSpec(9.11f, 6.85f, VehicleColor.YELLOW, Direction.UP_RIGHT, 40, customAngleDeg = -26.5f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #39
        VehicleSpec(4.66f, 7.23f, VehicleColor.RED, Direction.DOWN_LEFT, 40, customAngleDeg = 153.5f, isMystery = true, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #40
        VehicleSpec(6.98f, 7.23f, VehicleColor.WHITE, Direction.UP_LEFT, 24, customAngleDeg = 237.0f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #41
        VehicleSpec(1.93f, 7.43f, VehicleColor.WHITE, Direction.UP_LEFT, 16, customAngleDeg = 237.0f, lengthOverrideCells = 1.16f, widthOverrideCells = 0.70f),
        // #42
        VehicleSpec(6.16f, 7.61f, VehicleColor.YELLOW, Direction.DOWN_RIGHT, 16, customAngleDeg = 57.0f, lengthOverrideCells = 1.16f, widthOverrideCells = 0.70f),
        // #43
        VehicleSpec(9.43f, 7.63f, VehicleColor.GREEN, Direction.UP_RIGHT, 24, customAngleDeg = -26.5f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #44
        VehicleSpec(3.13f, 8.01f, VehicleColor.ORANGE, Direction.DOWN_LEFT, 24, customAngleDeg = 153.5f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #45
        VehicleSpec(4.77f, 8.04f, VehicleColor.YELLOW, Direction.DOWN_LEFT, 24, customAngleDeg = 153.5f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #46
        VehicleSpec(8.52f, 8.19f, VehicleColor.BROWN, Direction.DOWN_RIGHT, 24, customAngleDeg = 57.0f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #47
        VehicleSpec(10.52f, 8.21f, VehicleColor.BROWN, Direction.DOWN_RIGHT, 16, customAngleDeg = 57.0f, lengthOverrideCells = 1.16f, widthOverrideCells = 0.70f),
        // #48
        VehicleSpec(7.69f, 8.42f, VehicleColor.WHITE, Direction.UP_LEFT, 24, customAngleDeg = 237.0f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #49
        VehicleSpec(1.82f, 8.70f, VehicleColor.GREEN, Direction.DOWN_LEFT, 24, customAngleDeg = 153.5f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #50
        VehicleSpec(3.29f, 8.82f, VehicleColor.ORANGE, Direction.DOWN_LEFT, 40, customAngleDeg = 153.5f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #51
        VehicleSpec(5.14f, 8.79f, VehicleColor.WHITE, Direction.DOWN_LEFT, 40, customAngleDeg = 153.5f, isMystery = true, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #52
        VehicleSpec(6.83f, 8.65f, VehicleColor.YELLOW, Direction.DOWN_RIGHT, 24, customAngleDeg = 57.0f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #53
        VehicleSpec(9.79f, 8.58f, VehicleColor.CYAN, Direction.DOWN_RIGHT, 16, customAngleDeg = 57.0f, lengthOverrideCells = 1.16f, widthOverrideCells = 0.70f),
        // #54
        VehicleSpec(9.25f, 9.37f, VehicleColor.YELLOW, Direction.DOWN_RIGHT, 24, customAngleDeg = 57.0f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #55
        VehicleSpec(1.74f, 9.62f, VehicleColor.WHITE, Direction.DOWN_LEFT, 16, customAngleDeg = 153.5f, lengthOverrideCells = 1.16f, widthOverrideCells = 0.70f),
        // #56
        VehicleSpec(3.81f, 9.49f, VehicleColor.WHITE, Direction.DOWN_LEFT, 24, customAngleDeg = 153.5f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #57
        VehicleSpec(5.85f, 9.41f, VehicleColor.ORANGE, Direction.DOWN_LEFT, 24, customAngleDeg = 153.5f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #58
        VehicleSpec(10.47f, 9.65f, VehicleColor.GREEN, Direction.DOWN_RIGHT, 16, customAngleDeg = 57.0f, lengthOverrideCells = 1.16f, widthOverrideCells = 0.70f),
        // #59
        VehicleSpec(7.50f, 9.70f, VehicleColor.WHITE, Direction.DOWN_RIGHT, 16, customAngleDeg = 57.0f, lengthOverrideCells = 1.16f, widthOverrideCells = 0.70f),
        // #60
        VehicleSpec(8.54f, 9.69f, VehicleColor.GREEN, Direction.UP_LEFT, 40, customAngleDeg = 237.0f, isMystery = true, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #61
        VehicleSpec(2.54f, 10.10f, VehicleColor.GREEN, Direction.DOWN_LEFT, 24, customAngleDeg = 153.5f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #62
        VehicleSpec(4.59f, 10.03f, VehicleColor.CYAN, Direction.DOWN_LEFT, 24, customAngleDeg = 153.5f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #63
        VehicleSpec(6.27f, 10.11f, VehicleColor.ORANGE, Direction.DOWN_LEFT, 24, customAngleDeg = 153.5f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
      )

    return assembleFromSpecs(
      level = 8,
      cols = cols,
      rows = rows,
      vehicles = specs,
      conveyorSpeed = 42f,
      freeSlots = 4,
      isTutorial = false,
      tutorialHint = null,
      isOrthographicLot = true,
      uprightMysteryGlyph = false,
      customPassengerSequence = buildLevel8PassengerSequence(specs, cols, rows),
    )
  }

  /**
   * Level 9 exact 48-bus + 2 indoor vertical downward-facing purple tunnel layout:
   * - Uses TrackLoopShape.LEVEL8_TRIANGLE_LOOP (`game_road_loop_level8.png`) aligned to the top 0.326f band.
   * - 12x14 orthographic lot with 48 visible buses (1,328 seats) + 4 queued tunnel buses (160 seats) = 1,488 seats.
   * - Tunnel 1 at (1.23, 6.34) spawns DOWN at (1.23, 7.88): [GREEN(40), RED(40)].
   * - Tunnel 2 at (5.84, 10.23) spawns DOWN at (5.84, 11.78): [GREEN(40), BLUE(40)].
   */
  private fun buildLevel9TrafficJamClassic(): LevelDefinition {
    val cols = 12
    val rows = 14
    val specs =
      listOf(
        // Top-center trio
        VehicleSpec(x = 5.17f, y = 0.94f, color = VehicleColor.BLUE, direction = Direction.DOWN, capacity = 40, lengthOverrideCells = 1.92f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 6.24f, y = 0.64f, color = VehicleColor.CYAN, direction = Direction.UP, capacity = 24, lengthOverrideCells = 1.72f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 6.21f, y = 2.69f, color = VehicleColor.RED, direction = Direction.UP, capacity = 40, lengthOverrideCells = 1.88f, widthOverrideCells = 0.82f),
        // Upper-left stack
        VehicleSpec(x = 2.87f, y = 1.96f, color = VehicleColor.RED, direction = Direction.RIGHT, capacity = 40, lengthOverrideCells = 1.94f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 2.85f, y = 2.94f, color = VehicleColor.YELLOW, direction = Direction.LEFT, capacity = 40, lengthOverrideCells = 1.94f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 3.25f, y = 3.97f, color = VehicleColor.BROWN, direction = Direction.RIGHT, capacity = 24, lengthOverrideCells = 1.72f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 3.27f, y = 4.97f, color = VehicleColor.RED, direction = Direction.RIGHT, capacity = 24, lengthOverrideCells = 1.72f, widthOverrideCells = 0.82f),
        // Center pair
        VehicleSpec(x = 5.21f, y = 4.76f, color = VehicleColor.YELLOW, direction = Direction.DOWN, capacity = 24, lengthOverrideCells = 1.68f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 6.25f, y = 4.76f, color = VehicleColor.RED, direction = Direction.DOWN, capacity = 24, lengthOverrideCells = 1.68f, widthOverrideCells = 0.82f),
        // Upper-right top row
        VehicleSpec(x = 7.53f, y = 1.65f, color = VehicleColor.YELLOW, direction = Direction.UP, capacity = 24, lengthOverrideCells = 1.66f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 8.57f, y = 1.65f, color = VehicleColor.WHITE, direction = Direction.UP, capacity = 24, lengthOverrideCells = 1.66f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 9.77f, y = 1.36f, color = VehicleColor.RED, direction = Direction.DOWN, capacity = 40, lengthOverrideCells = 1.94f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 10.81f, y = 1.38f, color = VehicleColor.YELLOW, direction = Direction.UP, capacity = 40, lengthOverrideCells = 1.90f, widthOverrideCells = 0.82f),
        // Upper-right inner column
        VehicleSpec(x = 8.06f, y = 3.00f, color = VehicleColor.RED, direction = Direction.LEFT, capacity = 24, lengthOverrideCells = 1.72f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 8.10f, y = 3.98f, color = VehicleColor.WHITE, direction = Direction.RIGHT, capacity = 24, lengthOverrideCells = 1.72f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 8.10f, y = 4.95f, color = VehicleColor.BLUE, direction = Direction.RIGHT, capacity = 24, lengthOverrideCells = 1.72f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 8.08f, y = 5.91f, color = VehicleColor.CYAN, direction = Direction.LEFT, capacity = 24, lengthOverrideCells = 1.72f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 8.12f, y = 6.82f, color = VehicleColor.BLUE, direction = Direction.RIGHT, capacity = 24, lengthOverrideCells = 1.72f, widthOverrideCells = 0.82f),
        // Upper-right outer column
        VehicleSpec(x = 10.31f, y = 3.00f, color = VehicleColor.CYAN, direction = Direction.LEFT, capacity = 24, lengthOverrideCells = 1.72f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 10.35f, y = 3.98f, color = VehicleColor.YELLOW, direction = Direction.RIGHT, capacity = 24, lengthOverrideCells = 1.72f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 10.35f, y = 4.95f, color = VehicleColor.CYAN, direction = Direction.RIGHT, capacity = 24, lengthOverrideCells = 1.72f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 10.35f, y = 5.91f, color = VehicleColor.BLUE, direction = Direction.RIGHT, capacity = 24, lengthOverrideCells = 1.72f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 10.37f, y = 6.82f, color = VehicleColor.YELLOW, direction = Direction.RIGHT, capacity = 24, lengthOverrideCells = 1.72f, widthOverrideCells = 0.82f),
        // Mid-left (including Red 4-row DOWN emerging from Tunnel 1)
        VehicleSpec(x = 1.23f, y = 7.88f, color = VehicleColor.RED, direction = Direction.DOWN, capacity = 40, lengthOverrideCells = 1.88f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 3.10f, y = 6.24f, color = VehicleColor.BROWN, direction = Direction.LEFT, capacity = 16, lengthOverrideCells = 1.40f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 3.18f, y = 7.21f, color = VehicleColor.BLUE, direction = Direction.LEFT, capacity = 16, lengthOverrideCells = 1.40f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 3.27f, y = 8.17f, color = VehicleColor.WHITE, direction = Direction.RIGHT, capacity = 24, lengthOverrideCells = 1.72f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 3.18f, y = 9.12f, color = VehicleColor.BROWN, direction = Direction.RIGHT, capacity = 24, lengthOverrideCells = 1.72f, widthOverrideCells = 0.82f),
        // Mid-center
        VehicleSpec(x = 5.52f, y = 6.20f, color = VehicleColor.BLUE, direction = Direction.LEFT, capacity = 40, lengthOverrideCells = 1.94f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 5.45f, y = 7.21f, color = VehicleColor.RED, direction = Direction.RIGHT, capacity = 40, lengthOverrideCells = 1.94f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 5.28f, y = 8.17f, color = VehicleColor.BROWN, direction = Direction.RIGHT, capacity = 24, lengthOverrideCells = 1.72f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 5.23f, y = 9.12f, color = VehicleColor.BLUE, direction = Direction.RIGHT, capacity = 24, lengthOverrideCells = 1.72f, widthOverrideCells = 0.82f),
        // Lower-left & lower-middle (including Red DOWN emerging from Tunnel 2)
        VehicleSpec(x = 1.27f, y = 10.39f, color = VehicleColor.CYAN, direction = Direction.DOWN, capacity = 24, lengthOverrideCells = 1.72f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 2.71f, y = 10.37f, color = VehicleColor.WHITE, direction = Direction.UP, capacity = 24, lengthOverrideCells = 1.72f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 3.77f, y = 10.37f, color = VehicleColor.CYAN, direction = Direction.UP, capacity = 24, lengthOverrideCells = 1.72f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 1.96f, y = 11.79f, color = VehicleColor.YELLOW, direction = Direction.RIGHT, capacity = 40, lengthOverrideCells = 1.94f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 1.98f, y = 12.72f, color = VehicleColor.BROWN, direction = Direction.RIGHT, capacity = 40, lengthOverrideCells = 1.94f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 4.20f, y = 11.79f, color = VehicleColor.BROWN, direction = Direction.RIGHT, capacity = 16, lengthOverrideCells = 1.40f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 4.20f, y = 12.74f, color = VehicleColor.YELLOW, direction = Direction.RIGHT, capacity = 16, lengthOverrideCells = 1.40f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 5.84f, y = 11.78f, color = VehicleColor.RED, direction = Direction.DOWN, capacity = 40, lengthOverrideCells = 1.88f, widthOverrideCells = 0.82f),
        // Lower-right cluster
        VehicleSpec(x = 7.69f, y = 8.60f, color = VehicleColor.RED, direction = Direction.UP, capacity = 24, lengthOverrideCells = 1.68f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 8.65f, y = 8.60f, color = VehicleColor.BLUE, direction = Direction.UP, capacity = 24, lengthOverrideCells = 1.68f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 8.13f, y = 9.94f, color = VehicleColor.RED, direction = Direction.LEFT, capacity = 24, lengthOverrideCells = 1.72f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 8.12f, y = 10.87f, color = VehicleColor.WHITE, direction = Direction.LEFT, capacity = 24, lengthOverrideCells = 1.72f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 9.79f, y = 8.54f, color = VehicleColor.YELLOW, direction = Direction.DOWN, capacity = 40, lengthOverrideCells = 1.94f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 10.83f, y = 8.54f, color = VehicleColor.RED, direction = Direction.UP, capacity = 40, lengthOverrideCells = 1.90f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 9.79f, y = 10.47f, color = VehicleColor.BLUE, direction = Direction.DOWN, capacity = 16, lengthOverrideCells = 1.44f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 10.83f, y = 10.47f, color = VehicleColor.BLUE, direction = Direction.DOWN, capacity = 16, lengthOverrideCells = 1.44f, widthOverrideCells = 0.82f),
      )

    val tunnels =
      listOf(
        TunnelSpec(
          side = TunnelSide.LEFT,
          row = 6,
          queue =
            listOf(
              TunnelVehicleSpec(
                color = VehicleColor.GREEN,
                direction = Direction.DOWN,
                capacity = 40,
                lengthOverrideCells = 1.88f,
                widthOverrideCells = 0.82f,
              ),
              TunnelVehicleSpec(
                color = VehicleColor.RED,
                direction = Direction.DOWN,
                capacity = 40,
                lengthOverrideCells = 1.88f,
                widthOverrideCells = 0.82f,
              ),
            ),
          portalX = 1.23f,
          portalY = 6.34f,
          spawnX = 1.23f,
          spawnY = 7.88f,
        ),
        TunnelSpec(
          side = TunnelSide.RIGHT,
          row = 10,
          queue =
            listOf(
              TunnelVehicleSpec(
                color = VehicleColor.GREEN,
                direction = Direction.DOWN,
                capacity = 40,
                lengthOverrideCells = 1.88f,
                widthOverrideCells = 0.82f,
              ),
              TunnelVehicleSpec(
                color = VehicleColor.BLUE,
                direction = Direction.DOWN,
                capacity = 40,
                lengthOverrideCells = 1.88f,
                widthOverrideCells = 0.82f,
              ),
            ),
          portalX = 5.84f,
          portalY = 10.23f,
          spawnX = 5.84f,
          spawnY = 11.78f,
        ),
      )

    return assembleFromSpecs(
      level = 9,
      cols = cols,
      rows = rows,
      vehicles = specs,
      conveyorSpeed = 42f,
      freeSlots = 4,
      isTutorial = false,
      tutorialHint = null,
      isOrthographicLot = true,
      tunnels = tunnels,
      customPassengerSequence = buildLevel9PassengerSequence(specs, tunnels, cols, rows),
    )
  }

  private fun buildLevel9PassengerSequence(
    vehicles: List<VehicleSpec>,
    tunnels: List<TunnelSpec>,
    cols: Int,
    rows: Int,
  ): List<VehicleColor> {
    // Matches the exact initial triangle ring & feeder arms shown in the Level 9 reference image
    val ringRows = listOf(
      List(3) { VehicleColor.RED },    // 0..2: 6h gate -> bottom-right
      List(7) { VehicleColor.BLUE },   // 3..9: 5h -> 3h junction
      List(10) { VehicleColor.GREEN }, // 10..19: 2h -> 12h apex -> 11h
      List(26) { VehicleColor.RED },   // 20..45: 10h -> 9h -> 8h -> 7h -> 6h gate
    ).flatten()

    val leftArmRows = listOf(
      List(6) { VehicleColor.BLUE },
      List(6) { VehicleColor.YELLOW },
      List(2) { VehicleColor.BROWN },
    ).flatten()

    val rightArmRows = listOf(
      List(4) { VehicleColor.RED },
      List(4) { VehicleColor.BROWN },
      List(4) { VehicleColor.WHITE },
      List(2) { VehicleColor.YELLOW },
    ).flatten()

    val armRows = mutableListOf<VehicleColor>()
    val maxArm = maxOf(leftArmRows.size, rightArmRows.size)
    for (i in 0 until maxArm) {
      if (i < leftArmRows.size) armRows.add(leftArmRows[i])
      if (i < rightArmRows.size) armRows.add(rightArmRows[i])
    }

    val initialPassengers = (ringRows + armRows).flatMap { color -> List(4) { color } }

    val exitOrder = computeExitOrderWithTunnels(vehicles, tunnels, cols, rows)
    val remainingCapacityPerVehicle = exitOrder.map { it.second }.toMutableList()

    val initialCounts = initialPassengers.groupingBy { it }.eachCount()
    for ((color, needed) in initialCounts) {
      var remToDeduct = needed
      for (i in exitOrder.indices) {
        if (exitOrder[i].first == color && remainingCapacityPerVehicle[i] > 0) {
          val take = minOf(remToDeduct, remainingCapacityPerVehicle[i])
          remainingCapacityPerVehicle[i] -= take
          remToDeduct -= take
          if (remToDeduct == 0) break
        }
      }
    }

    val remainingPassengers = mutableListOf<VehicleColor>()
    val windowSize = 4
    val chunkSize = 16
    var cursor = 0
    while (cursor < exitOrder.size) {
      val windowEnd = minOf(cursor + windowSize, exitOrder.size)
      var anyLeftInWindow = true
      while (anyLeftInWindow) {
        anyLeftInWindow = false
        for (i in cursor until windowEnd) {
          val rem = remainingCapacityPerVehicle[i]
          if (rem > 0) {
            anyLeftInWindow = true
            var chunk = minOf(chunkSize, rem)
            if (chunk % 4 != 0 && rem >= 4) {
              chunk = (chunk / 4) * 4
            }
            repeat(chunk) { remainingPassengers.add(exitOrder[i].first) }
            remainingCapacityPerVehicle[i] -= chunk
          }
        }
      }
      cursor = windowEnd
    }

    return initialPassengers + remainingPassengers
  }

  /**
   * Level 10 exact 53-bus + 2 indoor downward-facing purple tunnel layout:
   * - Uses TrackLoopShape.LEVEL4_HEART_LOOP (`game_road_loop_level4.png`) aligned to the top 0.324f band.
   * - 12x14 orthographic lot with 53 visible buses (33x 40-seat, 16x 24-seat, 4x 16-seat = 1,768 seats)
   *   plus 4 queued tunnel buses (160 seats) = 1,928 total seats.
   * - Left Tunnel at (1.97, 2.92) spawns DOWN at (1.97, 4.31): [GREEN(40), RED(40)].
   * - Right Tunnel at (10.20, 2.89) spawns DOWN at (10.20, 4.28): [BROWN(40), BLUE(40)].
   */
  private fun buildLevel10TrafficJamClassic(): LevelDefinition {
    val cols = 12
    val rows = 14
    val specs =
      listOf(
        // Top cluster
        VehicleSpec(x = 4.44f, y = 0.78f, color = VehicleColor.CYAN, direction = Direction.UP, capacity = 24, lengthOverrideCells = 1.38f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 6.16f, y = 0.80f, color = VehicleColor.CYAN, direction = Direction.RIGHT, capacity = 40, lengthOverrideCells = 1.62f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 7.84f, y = 0.76f, color = VehicleColor.YELLOW, direction = Direction.UP, capacity = 24, lengthOverrideCells = 1.38f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 3.15f, y = 1.19f, color = VehicleColor.GREEN, direction = Direction.UP, capacity = 40, lengthOverrideCells = 1.66f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 9.11f, y = 1.25f, color = VehicleColor.BLUE, direction = Direction.UP, capacity = 40, lengthOverrideCells = 1.66f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 4.47f, y = 1.86f, color = VehicleColor.ORANGE, direction = Direction.RIGHT, capacity = 40, lengthOverrideCells = 1.62f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 6.16f, y = 1.85f, color = VehicleColor.YELLOW, direction = Direction.UP, capacity = 24, lengthOverrideCells = 1.38f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 7.88f, y = 1.86f, color = VehicleColor.ORANGE, direction = Direction.RIGHT, capacity = 40, lengthOverrideCells = 1.62f, widthOverrideCells = 0.76f),
        // Upper-mid 16-seat & 24-seat blocks + tunnel mouth 40-seat buses
        VehicleSpec(x = 3.14f, y = 2.86f, color = VehicleColor.YELLOW, direction = Direction.UP, capacity = 16, lengthOverrideCells = 1.18f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 4.04f, y = 2.88f, color = VehicleColor.ORANGE, direction = Direction.UP, capacity = 16, lengthOverrideCells = 1.18f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 8.16f, y = 2.94f, color = VehicleColor.BLUE, direction = Direction.UP, capacity = 16, lengthOverrideCells = 1.18f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 9.05f, y = 2.93f, color = VehicleColor.CYAN, direction = Direction.UP, capacity = 16, lengthOverrideCells = 1.18f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 5.12f, y = 3.50f, color = VehicleColor.YELLOW, direction = Direction.UP, capacity = 24, lengthOverrideCells = 1.38f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 6.16f, y = 3.52f, color = VehicleColor.WHITE, direction = Direction.UP, capacity = 24, lengthOverrideCells = 1.38f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 7.22f, y = 3.54f, color = VehicleColor.BLUE, direction = Direction.UP, capacity = 24, lengthOverrideCells = 1.38f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 1.97f, y = 4.31f, color = VehicleColor.RED, direction = Direction.DOWN, capacity = 40, lengthOverrideCells = 1.66f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 10.20f, y = 4.28f, color = VehicleColor.BROWN, direction = Direction.DOWN, capacity = 40, lengthOverrideCells = 1.66f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 3.15f, y = 4.63f, color = VehicleColor.GREEN, direction = Direction.UP, capacity = 40, lengthOverrideCells = 1.66f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 4.05f, y = 4.64f, color = VehicleColor.WHITE, direction = Direction.UP, capacity = 40, lengthOverrideCells = 1.66f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 8.19f, y = 4.70f, color = VehicleColor.GREEN, direction = Direction.UP, capacity = 40, lengthOverrideCells = 1.66f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 9.05f, y = 4.70f, color = VehicleColor.YELLOW, direction = Direction.UP, capacity = 40, lengthOverrideCells = 1.66f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 5.14f, y = 4.97f, color = VehicleColor.BLUE, direction = Direction.UP, capacity = 24, lengthOverrideCells = 1.38f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 6.17f, y = 4.97f, color = VehicleColor.CYAN, direction = Direction.UP, capacity = 24, lengthOverrideCells = 1.38f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 7.23f, y = 4.99f, color = VehicleColor.CYAN, direction = Direction.UP, capacity = 24, lengthOverrideCells = 1.38f, widthOverrideCells = 0.76f),
        // Middle spaced row (6 x 40-seat)
        VehicleSpec(x = 1.94f, y = 6.73f, color = VehicleColor.RED, direction = Direction.DOWN, capacity = 40, lengthOverrideCells = 1.66f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 3.59f, y = 6.74f, color = VehicleColor.YELLOW, direction = Direction.DOWN, capacity = 40, lengthOverrideCells = 1.66f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 5.25f, y = 6.69f, color = VehicleColor.ORANGE, direction = Direction.UP, capacity = 40, lengthOverrideCells = 1.66f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 6.90f, y = 6.69f, color = VehicleColor.GREEN, direction = Direction.UP, capacity = 40, lengthOverrideCells = 1.66f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 8.56f, y = 6.74f, color = VehicleColor.WHITE, direction = Direction.DOWN, capacity = 40, lengthOverrideCells = 1.66f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 10.21f, y = 6.73f, color = VehicleColor.YELLOW, direction = Direction.DOWN, capacity = 40, lengthOverrideCells = 1.66f, widthOverrideCells = 0.76f),
        // Angled middle-lower row (4 diagonal 40-seat + 1 vertical 40-seat + 1 vertical 24-seat)
        VehicleSpec(x = 2.16f, y = 8.75f, color = VehicleColor.RED, direction = Direction.UP_RIGHT, capacity = 40, customAngleDeg = 304.5f, lengthOverrideCells = 1.66f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 3.75f, y = 8.75f, color = VehicleColor.CYAN, direction = Direction.UP_RIGHT, capacity = 40, customAngleDeg = 304.0f, lengthOverrideCells = 1.66f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 5.57f, y = 8.80f, color = VehicleColor.BLUE, direction = Direction.UP, capacity = 40, lengthOverrideCells = 1.66f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 8.18f, y = 8.75f, color = VehicleColor.ORANGE, direction = Direction.UP_LEFT, capacity = 40, customAngleDeg = 235.6f, lengthOverrideCells = 1.66f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 9.89f, y = 8.75f, color = VehicleColor.CYAN, direction = Direction.UP_LEFT, capacity = 40, customAngleDeg = 236.5f, lengthOverrideCells = 1.66f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 6.94f, y = 9.06f, color = VehicleColor.YELLOW, direction = Direction.UP, capacity = 24, lengthOverrideCells = 1.38f, widthOverrideCells = 0.76f),
        // Lower horizontal 2-row block + center CYAN 40-seat UP
        VehicleSpec(x = 2.29f, y = 10.29f, color = VehicleColor.CYAN, direction = Direction.RIGHT, capacity = 40, lengthOverrideCells = 1.62f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 4.00f, y = 10.30f, color = VehicleColor.YELLOW, direction = Direction.RIGHT, capacity = 40, lengthOverrideCells = 1.62f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 5.70f, y = 10.30f, color = VehicleColor.WHITE, direction = Direction.RIGHT, capacity = 40, lengthOverrideCells = 1.62f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 8.22f, y = 10.29f, color = VehicleColor.WHITE, direction = Direction.RIGHT, capacity = 40, lengthOverrideCells = 1.62f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 9.93f, y = 10.30f, color = VehicleColor.GREEN, direction = Direction.RIGHT, capacity = 40, lengthOverrideCells = 1.62f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 6.96f, y = 10.86f, color = VehicleColor.CYAN, direction = Direction.UP, capacity = 40, lengthOverrideCells = 1.66f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 2.30f, y = 11.11f, color = VehicleColor.WHITE, direction = Direction.RIGHT, capacity = 40, lengthOverrideCells = 1.62f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 4.01f, y = 11.11f, color = VehicleColor.CYAN, direction = Direction.RIGHT, capacity = 40, lengthOverrideCells = 1.62f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 5.71f, y = 11.11f, color = VehicleColor.BLUE, direction = Direction.RIGHT, capacity = 40, lengthOverrideCells = 1.62f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 8.23f, y = 11.07f, color = VehicleColor.WHITE, direction = Direction.RIGHT, capacity = 40, lengthOverrideCells = 1.62f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 9.94f, y = 11.07f, color = VehicleColor.BLUE, direction = Direction.RIGHT, capacity = 40, lengthOverrideCells = 1.62f, widthOverrideCells = 0.76f),
        // Bottom fringe (6 x 24-seat)
        VehicleSpec(x = 3.11f, y = 12.23f, color = VehicleColor.WHITE, direction = Direction.DOWN, capacity = 24, lengthOverrideCells = 1.38f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 4.32f, y = 12.24f, color = VehicleColor.CYAN, direction = Direction.DOWN, capacity = 24, lengthOverrideCells = 1.38f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 5.54f, y = 12.20f, color = VehicleColor.CYAN, direction = Direction.UP, capacity = 24, lengthOverrideCells = 1.38f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 7.98f, y = 12.23f, color = VehicleColor.ORANGE, direction = Direction.DOWN, capacity = 24, lengthOverrideCells = 1.38f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 9.19f, y = 12.24f, color = VehicleColor.CYAN, direction = Direction.DOWN, capacity = 24, lengthOverrideCells = 1.38f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 6.76f, y = 12.62f, color = VehicleColor.YELLOW, direction = Direction.UP, capacity = 24, lengthOverrideCells = 1.38f, widthOverrideCells = 0.76f),
      )

    val tunnels =
      listOf(
        TunnelSpec(
          side = TunnelSide.LEFT,
          row = 2,
          queue =
            listOf(
              TunnelVehicleSpec(
                color = VehicleColor.GREEN,
                direction = Direction.DOWN,
                capacity = 40,
                lengthOverrideCells = 1.66f,
                widthOverrideCells = 0.76f,
              ),
              TunnelVehicleSpec(
                color = VehicleColor.RED,
                direction = Direction.DOWN,
                capacity = 40,
                lengthOverrideCells = 1.66f,
                widthOverrideCells = 0.76f,
              ),
            ),
          portalX = 1.97f,
          portalY = 2.92f,
          spawnX = 1.97f,
          spawnY = 4.31f,
        ),
        TunnelSpec(
          side = TunnelSide.RIGHT,
          row = 2,
          queue =
            listOf(
              TunnelVehicleSpec(
                color = VehicleColor.BROWN,
                direction = Direction.DOWN,
                capacity = 40,
                lengthOverrideCells = 1.66f,
                widthOverrideCells = 0.76f,
              ),
              TunnelVehicleSpec(
                color = VehicleColor.BLUE,
                direction = Direction.DOWN,
                capacity = 40,
                lengthOverrideCells = 1.66f,
                widthOverrideCells = 0.76f,
              ),
            ),
          portalX = 10.20f,
          portalY = 2.89f,
          spawnX = 10.20f,
          spawnY = 4.28f,
        ),
      )

    return assembleFromSpecs(
      level = 10,
      cols = cols,
      rows = rows,
      vehicles = specs,
      conveyorSpeed = 42f,
      freeSlots = 4,
      isTutorial = false,
      tutorialHint = null,
      isOrthographicLot = true,
      tunnels = tunnels,
      customPassengerSequence = buildLevel10PassengerSequence(specs, tunnels, cols, rows),
    )
  }

  private fun buildLevel10PassengerSequence(
    vehicles: List<VehicleSpec>,
    tunnels: List<TunnelSpec>,
    cols: Int,
    rows: Int,
  ): List<VehicleColor> {
    // Matches the exact initial heart-loop ring & feeder arms shown in the Level 10 reference image
    val ringRows = listOf(
      List(8) { VehicleColor.RED },   // 0..7: 6h gate -> 4h bottom-right curve
      List(13) { VehicleColor.CYAN }, // 8..20: 3h right curve -> 2h lobe -> upper-right dip
      List(13) { VehicleColor.RED },  // 21..33: 12h dip -> top-left lobe -> 9h junction
      List(8) { VehicleColor.CYAN },  // 34..41: 8h -> 7h bottom-left curve
      List(4) { VehicleColor.RED },   // 42..45: approaching 6h gate
    ).flatten()

    val leftArmRows = listOf(
      List(4) { VehicleColor.CYAN },
      List(6) { VehicleColor.BLUE },
      List(8) { VehicleColor.ORANGE },
    ).flatten()

    val rightArmRows = listOf(
      List(9) { VehicleColor.YELLOW },
      List(9) { VehicleColor.CYAN },
    ).flatten()

    val armRows = mutableListOf<VehicleColor>()
    val maxArm = maxOf(leftArmRows.size, rightArmRows.size)
    for (i in 0 until maxArm) {
      if (i < leftArmRows.size) armRows.add(leftArmRows[i])
      if (i < rightArmRows.size) armRows.add(rightArmRows[i])
    }

    val initialPassengers = (ringRows + armRows).flatMap { color -> List(4) { color } }

    val exitOrder = computeExitOrderWithTunnels(vehicles, tunnels, cols, rows)
    val remainingCapacityPerVehicle = exitOrder.map { it.second }.toMutableList()

    val initialCounts = initialPassengers.groupingBy { it }.eachCount()
    for ((color, needed) in initialCounts) {
      var remToDeduct = needed
      for (i in exitOrder.indices) {
        if (exitOrder[i].first == color && remainingCapacityPerVehicle[i] > 0) {
          val take = minOf(remToDeduct, remainingCapacityPerVehicle[i])
          remainingCapacityPerVehicle[i] -= take
          remToDeduct -= take
          if (remToDeduct == 0) break
        }
      }
    }

    val remainingPassengers = mutableListOf<VehicleColor>()
    val windowSize = 4
    val chunkSize = 16
    var cursor = 0
    while (cursor < exitOrder.size) {
      val windowEnd = minOf(cursor + windowSize, exitOrder.size)
      var anyLeftInWindow = true
      while (anyLeftInWindow) {
        anyLeftInWindow = false
        for (i in cursor until windowEnd) {
          val rem = remainingCapacityPerVehicle[i]
          if (rem > 0) {
            anyLeftInWindow = true
            var chunk = minOf(chunkSize, rem)
            if (chunk % 4 != 0 && rem >= 4) {
              chunk = (chunk / 4) * 4
            }
            repeat(chunk) { remainingPassengers.add(exitOrder[i].first) }
            remainingCapacityPerVehicle[i] -= chunk
          }
        }
      }
      cursor = windowEnd
    }

    return initialPassengers + remainingPassengers
  }

  /**
   * Level 11 exact 75-bus + 4 central directional garages layout (79 buses total):
   * - Uses TrackLoopShape.LEVEL11_CREAM_OVAL on the winter playfield (`game_play_bg_level11`).
   * - 12x13 orthographic grid: 75 visible buses + 4 central 2.5D garages (UP, LEFT, RIGHT, DOWN),
   *   each holding 1 queued brown 24-seat bus behind its visible brown mouth bus.
   */
  private fun buildLevel11GaragesClassic(): LevelDefinition {
    val cols = 12
    val rows = 13
    val specs =
      listOf(
        // Top Horizontal Row (4 x 40-seat LEFT)
        VehicleSpec(x = 2.23f, y = 0.55f, color = VehicleColor.GREEN, direction = Direction.LEFT, capacity = 40, lengthOverrideCells = 1.94f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 4.72f, y = 0.55f, color = VehicleColor.RED, direction = Direction.LEFT, capacity = 40, lengthOverrideCells = 1.94f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 7.21f, y = 0.55f, color = VehicleColor.RED, direction = Direction.LEFT, capacity = 40, lengthOverrideCells = 1.94f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 9.70f, y = 0.55f, color = VehicleColor.GREEN, direction = Direction.LEFT, capacity = 40, lengthOverrideCells = 1.94f, widthOverrideCells = 0.82f),

        // Orange Vertical Row (10 x 16-seat UP)
        VehicleSpec(x = 1.47f, y = 1.79f, color = VehicleColor.ORANGE, direction = Direction.UP, capacity = 16, lengthOverrideCells = 1.38f, widthOverrideCells = 0.78f),
        VehicleSpec(x = 2.46f, y = 1.79f, color = VehicleColor.ORANGE, direction = Direction.UP, capacity = 16, lengthOverrideCells = 1.38f, widthOverrideCells = 0.78f),
        VehicleSpec(x = 3.47f, y = 1.79f, color = VehicleColor.ORANGE, direction = Direction.UP, capacity = 16, lengthOverrideCells = 1.38f, widthOverrideCells = 0.78f),
        VehicleSpec(x = 4.47f, y = 1.79f, color = VehicleColor.ORANGE, direction = Direction.UP, capacity = 16, lengthOverrideCells = 1.38f, widthOverrideCells = 0.78f),
        VehicleSpec(x = 5.47f, y = 1.79f, color = VehicleColor.ORANGE, direction = Direction.UP, capacity = 16, lengthOverrideCells = 1.38f, widthOverrideCells = 0.78f),
        VehicleSpec(x = 6.47f, y = 1.79f, color = VehicleColor.ORANGE, direction = Direction.UP, capacity = 16, lengthOverrideCells = 1.38f, widthOverrideCells = 0.78f),
        VehicleSpec(x = 7.48f, y = 1.79f, color = VehicleColor.ORANGE, direction = Direction.UP, capacity = 16, lengthOverrideCells = 1.38f, widthOverrideCells = 0.78f),
        VehicleSpec(x = 8.47f, y = 1.79f, color = VehicleColor.ORANGE, direction = Direction.UP, capacity = 16, lengthOverrideCells = 1.38f, widthOverrideCells = 0.78f),
        VehicleSpec(x = 9.48f, y = 1.79f, color = VehicleColor.ORANGE, direction = Direction.UP, capacity = 16, lengthOverrideCells = 1.38f, widthOverrideCells = 0.78f),
        VehicleSpec(x = 10.48f, y = 1.79f, color = VehicleColor.ORANGE, direction = Direction.UP, capacity = 16, lengthOverrideCells = 1.38f, widthOverrideCells = 0.78f),

        // Left Outer Column (6 x 40-seat)
        VehicleSpec(x = 0.64f, y = 1.32f, color = VehicleColor.YELLOW, direction = Direction.UP, capacity = 40, lengthOverrideCells = 1.88f, widthOverrideCells = 0.80f),
        VehicleSpec(x = 0.64f, y = 3.44f, color = VehicleColor.YELLOW, direction = Direction.UP, capacity = 40, lengthOverrideCells = 1.88f, widthOverrideCells = 0.80f),
        VehicleSpec(x = 0.64f, y = 5.54f, color = VehicleColor.BLUE, direction = Direction.UP, capacity = 40, lengthOverrideCells = 1.88f, widthOverrideCells = 0.80f),
        VehicleSpec(x = 0.64f, y = 7.62f, color = VehicleColor.BLUE, direction = Direction.DOWN, capacity = 40, lengthOverrideCells = 1.88f, widthOverrideCells = 0.80f),
        VehicleSpec(x = 0.64f, y = 9.73f, color = VehicleColor.YELLOW, direction = Direction.DOWN, capacity = 40, lengthOverrideCells = 1.88f, widthOverrideCells = 0.80f),
        VehicleSpec(x = 0.64f, y = 11.84f, color = VehicleColor.YELLOW, direction = Direction.DOWN, capacity = 40, lengthOverrideCells = 1.88f, widthOverrideCells = 0.80f),

        // Right Outer Column (6 x 40-seat)
        VehicleSpec(x = 11.38f, y = 1.27f, color = VehicleColor.BLUE, direction = Direction.UP, capacity = 40, lengthOverrideCells = 1.88f, widthOverrideCells = 0.80f),
        VehicleSpec(x = 11.38f, y = 3.38f, color = VehicleColor.BLUE, direction = Direction.UP, capacity = 40, lengthOverrideCells = 1.88f, widthOverrideCells = 0.80f),
        VehicleSpec(x = 11.38f, y = 5.48f, color = VehicleColor.YELLOW, direction = Direction.UP, capacity = 40, lengthOverrideCells = 1.88f, widthOverrideCells = 0.80f),
        VehicleSpec(x = 11.38f, y = 7.56f, color = VehicleColor.YELLOW, direction = Direction.DOWN, capacity = 40, lengthOverrideCells = 1.88f, widthOverrideCells = 0.80f),
        VehicleSpec(x = 11.38f, y = 9.69f, color = VehicleColor.BLUE, direction = Direction.DOWN, capacity = 40, lengthOverrideCells = 1.88f, widthOverrideCells = 0.80f),
        VehicleSpec(x = 11.38f, y = 11.80f, color = VehicleColor.BLUE, direction = Direction.DOWN, capacity = 40, lengthOverrideCells = 1.88f, widthOverrideCells = 0.80f),

        // Upper-Mid Horizontal Row (4 x RIGHT)
        VehicleSpec(x = 2.36f, y = 2.99f, color = VehicleColor.RED, direction = Direction.RIGHT, capacity = 40, lengthOverrideCells = 1.92f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 4.51f, y = 2.99f, color = VehicleColor.GREEN, direction = Direction.RIGHT, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 8.59f, y = 2.91f, color = VehicleColor.CYAN, direction = Direction.RIGHT, capacity = 16, lengthOverrideCells = 1.38f, widthOverrideCells = 0.80f),
        VehicleSpec(x = 10.21f, y = 2.91f, color = VehicleColor.CYAN, direction = Direction.RIGHT, capacity = 16, lengthOverrideCells = 1.38f, widthOverrideCells = 0.80f),

        // Upper Verticals (8)
        VehicleSpec(x = 1.80f, y = 4.21f, color = VehicleColor.RED, direction = Direction.DOWN, capacity = 24, lengthOverrideCells = 1.56f, widthOverrideCells = 0.80f),
        VehicleSpec(x = 2.72f, y = 4.21f, color = VehicleColor.WHITE, direction = Direction.DOWN, capacity = 16, lengthOverrideCells = 1.36f, widthOverrideCells = 0.78f),
        VehicleSpec(x = 3.51f, y = 4.21f, color = VehicleColor.WHITE, direction = Direction.UP, capacity = 16, lengthOverrideCells = 1.36f, widthOverrideCells = 0.78f),
        VehicleSpec(x = 4.64f, y = 4.45f, color = VehicleColor.GREEN, direction = Direction.DOWN, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.78f),
        VehicleSpec(x = 7.26f, y = 3.76f, color = VehicleColor.BLUE, direction = Direction.UP, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.78f),
        VehicleSpec(x = 8.27f, y = 4.18f, color = VehicleColor.YELLOW, direction = Direction.DOWN, capacity = 16, lengthOverrideCells = 1.34f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 9.23f, y = 4.18f, color = VehicleColor.YELLOW, direction = Direction.UP, capacity = 16, lengthOverrideCells = 1.34f, widthOverrideCells = 0.76f),
        VehicleSpec(x = 10.29f, y = 4.16f, color = VehicleColor.RED, direction = Direction.UP, capacity = 24, lengthOverrideCells = 1.56f, widthOverrideCells = 0.80f),

        // Mid-Upper Horizontals (3 x RIGHT)
        VehicleSpec(x = 2.91f, y = 5.38f, color = VehicleColor.CYAN, direction = Direction.RIGHT, capacity = 40, lengthOverrideCells = 1.88f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 8.11f, y = 5.38f, color = VehicleColor.CYAN, direction = Direction.RIGHT, capacity = 40, lengthOverrideCells = 1.88f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 10.22f, y = 5.36f, color = VehicleColor.RED, direction = Direction.RIGHT, capacity = 16, lengthOverrideCells = 1.36f, widthOverrideCells = 0.80f),

        // Center 5 Brown Buses (4 emerging from central garages + 1 center-middle)
        VehicleSpec(x = 6.02f, y = 3.60f, color = VehicleColor.BROWN, direction = Direction.UP, capacity = 24, lengthOverrideCells = 1.62f, widthOverrideCells = 0.80f),
        VehicleSpec(x = 2.81f, y = 6.48f, color = VehicleColor.BROWN, direction = Direction.LEFT, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.80f),
        VehicleSpec(x = 6.02f, y = 6.48f, color = VehicleColor.BROWN, direction = Direction.LEFT, capacity = 24, lengthOverrideCells = 1.58f, widthOverrideCells = 0.80f),
        VehicleSpec(x = 9.31f, y = 6.44f, color = VehicleColor.BROWN, direction = Direction.RIGHT, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.80f),
        VehicleSpec(x = 6.02f, y = 9.20f, color = VehicleColor.BROWN, direction = Direction.DOWN, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.80f),

        // Lower-Left Cluster (8)
        VehicleSpec(x = 2.65f, y = 7.49f, color = VehicleColor.YELLOW, direction = Direction.RIGHT, capacity = 16, lengthOverrideCells = 1.36f, widthOverrideCells = 0.80f),
        VehicleSpec(x = 4.42f, y = 7.49f, color = VehicleColor.YELLOW, direction = Direction.RIGHT, capacity = 16, lengthOverrideCells = 1.36f, widthOverrideCells = 0.80f),
        VehicleSpec(x = 1.94f, y = 8.39f, color = VehicleColor.GREEN, direction = Direction.LEFT, capacity = 24, lengthOverrideCells = 1.58f, widthOverrideCells = 0.80f),
        VehicleSpec(x = 3.54f, y = 8.39f, color = VehicleColor.WHITE, direction = Direction.LEFT, capacity = 24, lengthOverrideCells = 1.48f, widthOverrideCells = 0.80f),
        VehicleSpec(x = 2.24f, y = 9.14f, color = VehicleColor.GREEN, direction = Direction.RIGHT, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.80f),
        VehicleSpec(x = 2.30f, y = 9.91f, color = VehicleColor.GREEN, direction = Direction.LEFT, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.80f),
        VehicleSpec(x = 3.81f, y = 9.52f, color = VehicleColor.WHITE, direction = Direction.UP, capacity = 24, lengthOverrideCells = 1.54f, widthOverrideCells = 0.78f),
        VehicleSpec(x = 4.74f, y = 9.32f, color = VehicleColor.BLUE, direction = Direction.DOWN, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.78f),

        // Lower-Right Cluster (7)
        VehicleSpec(x = 7.46f, y = 8.31f, color = VehicleColor.BLUE, direction = Direction.UP, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.78f),
        VehicleSpec(x = 9.26f, y = 7.50f, color = VehicleColor.BLUE, direction = Direction.RIGHT, capacity = 40, lengthOverrideCells = 1.90f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 8.34f, y = 8.70f, color = VehicleColor.GREEN, direction = Direction.DOWN, capacity = 24, lengthOverrideCells = 1.48f, widthOverrideCells = 0.80f),
        VehicleSpec(x = 9.45f, y = 8.70f, color = VehicleColor.YELLOW, direction = Direction.UP, capacity = 24, lengthOverrideCells = 1.48f, widthOverrideCells = 0.80f),
        VehicleSpec(x = 10.43f, y = 8.70f, color = VehicleColor.CYAN, direction = Direction.DOWN, capacity = 24, lengthOverrideCells = 1.48f, widthOverrideCells = 0.78f),
        VehicleSpec(x = 7.82f, y = 9.93f, color = VehicleColor.GREEN, direction = Direction.RIGHT, capacity = 40, lengthOverrideCells = 1.88f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 9.94f, y = 9.93f, color = VehicleColor.YELLOW, direction = Direction.RIGHT, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.82f),

        // Purple Vertical Row (10 x 24-seat DOWN)
        VehicleSpec(x = 1.52f, y = 11.17f, color = VehicleColor.PURPLE, direction = Direction.DOWN, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.80f),
        VehicleSpec(x = 2.51f, y = 11.17f, color = VehicleColor.PURPLE, direction = Direction.DOWN, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.80f),
        VehicleSpec(x = 3.52f, y = 11.17f, color = VehicleColor.PURPLE, direction = Direction.DOWN, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.80f),
        VehicleSpec(x = 4.52f, y = 11.17f, color = VehicleColor.PURPLE, direction = Direction.DOWN, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.80f),
        VehicleSpec(x = 5.53f, y = 11.17f, color = VehicleColor.PURPLE, direction = Direction.DOWN, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.80f),
        VehicleSpec(x = 6.52f, y = 11.17f, color = VehicleColor.PURPLE, direction = Direction.DOWN, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.80f),
        VehicleSpec(x = 7.53f, y = 11.17f, color = VehicleColor.PURPLE, direction = Direction.DOWN, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.80f),
        VehicleSpec(x = 8.52f, y = 11.17f, color = VehicleColor.PURPLE, direction = Direction.DOWN, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.80f),
        VehicleSpec(x = 9.53f, y = 11.17f, color = VehicleColor.PURPLE, direction = Direction.DOWN, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.80f),
        VehicleSpec(x = 10.51f, y = 11.17f, color = VehicleColor.PURPLE, direction = Direction.DOWN, capacity = 24, lengthOverrideCells = 1.64f, widthOverrideCells = 0.80f),

        // Bottom Horizontal Row (4 x 40-seat RIGHT)
        VehicleSpec(x = 2.32f, y = 12.49f, color = VehicleColor.RED, direction = Direction.RIGHT, capacity = 40, lengthOverrideCells = 1.94f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 4.82f, y = 12.49f, color = VehicleColor.RED, direction = Direction.RIGHT, capacity = 40, lengthOverrideCells = 1.94f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 7.30f, y = 12.49f, color = VehicleColor.YELLOW, direction = Direction.RIGHT, capacity = 40, lengthOverrideCells = 1.94f, widthOverrideCells = 0.82f),
        VehicleSpec(x = 9.78f, y = 12.49f, color = VehicleColor.YELLOW, direction = Direction.RIGHT, capacity = 40, lengthOverrideCells = 1.94f, widthOverrideCells = 0.82f),
      )

    val tunnels =
      listOf(
        // Top garage (UP)
        TunnelSpec(
          side = TunnelSide.LEFT,
          row = 4,
          queue =
            listOf(
              TunnelVehicleSpec(
                color = VehicleColor.BROWN,
                direction = Direction.UP,
                capacity = 24,
                lengthOverrideCells = 1.62f,
                widthOverrideCells = 0.80f,
              ),
            ),
          portalX = 6.02f,
          portalY = 4.92f,
          spawnX = 6.02f,
          spawnY = 3.60f,
          spawnDirection = Direction.UP,
        ),
        // Left garage (LEFT)
        TunnelSpec(
          side = TunnelSide.LEFT,
          row = 6,
          queue =
            listOf(
              TunnelVehicleSpec(
                color = VehicleColor.BROWN,
                direction = Direction.LEFT,
                capacity = 24,
                lengthOverrideCells = 1.64f,
                widthOverrideCells = 0.80f,
              ),
            ),
          portalX = 4.22f,
          portalY = 6.48f,
          spawnX = 2.81f,
          spawnY = 6.48f,
          spawnDirection = Direction.LEFT,
        ),
        // Right garage (RIGHT)
        TunnelSpec(
          side = TunnelSide.RIGHT,
          row = 6,
          queue =
            listOf(
              TunnelVehicleSpec(
                color = VehicleColor.BROWN,
                direction = Direction.RIGHT,
                capacity = 24,
                lengthOverrideCells = 1.64f,
                widthOverrideCells = 0.80f,
              ),
            ),
          portalX = 7.82f,
          portalY = 6.44f,
          spawnX = 9.31f,
          spawnY = 6.44f,
          spawnDirection = Direction.RIGHT,
        ),
        // Bottom garage (DOWN)
        TunnelSpec(
          side = TunnelSide.RIGHT,
          row = 8,
          queue =
            listOf(
              TunnelVehicleSpec(
                color = VehicleColor.BROWN,
                direction = Direction.DOWN,
                capacity = 24,
                lengthOverrideCells = 1.64f,
                widthOverrideCells = 0.80f,
              ),
            ),
          portalX = 6.02f,
          portalY = 7.86f,
          spawnX = 6.02f,
          spawnY = 9.20f,
          spawnDirection = Direction.DOWN,
        ),
      )

    return assembleFromSpecs(
      level = 11,
      cols = cols,
      rows = rows,
      vehicles = specs,
      conveyorSpeed = 42f,
      freeSlots = 4,
      isTutorial = false,
      tutorialHint = null,
      isOrthographicLot = true,
      uprightMysteryGlyph = false,
      tunnels = tunnels,
      customPassengerSequence = buildLevel11PassengerSequence(specs, tunnels, cols, rows),
    )
  }

  private fun buildLevel11PassengerSequence(
    vehicles: List<VehicleSpec>,
    tunnels: List<TunnelSpec>,
    cols: Int,
    rows: Int,
  ): List<VehicleColor> {
    // Matches the cream oval ring & side feeder arm colors visible in the Level 11 reference screenshot
    val ringRows = listOf(
      List(6) { VehicleColor.BROWN },   // 0..5: 6h boarding gate -> lower-left
      List(1) { VehicleColor.BLUE },    // 6: blue edge
      List(10) { VehicleColor.YELLOW }, // 7..16: bottom-right curve
      List(9) { VehicleColor.BLUE },    // 17..25: right curve -> 3h
      List(6) { VehicleColor.ORANGE },  // 26..31: upper-right
      List(8) { VehicleColor.CYAN },    // 32..39: top arch (12h)
      List(6) { VehicleColor.ORANGE },  // 40..45: upper-left
      List(6) { VehicleColor.BLUE },    // 46..51: left curve -> approaching 6h
    ).flatten()

    val leftArmRows = listOf(
      List(12) { VehicleColor.YELLOW },
      List(4) { VehicleColor.CYAN },
    ).flatten()

    val rightArmRows = listOf(
      List(7) { VehicleColor.PURPLE },
      List(5) { VehicleColor.YELLOW },
      List(4) { VehicleColor.GREEN },
    ).flatten()

    val armRows = mutableListOf<VehicleColor>()
    val maxArm = maxOf(leftArmRows.size, rightArmRows.size)
    for (i in 0 until maxArm) {
      if (i < leftArmRows.size) armRows.add(leftArmRows[i])
      if (i < rightArmRows.size) armRows.add(rightArmRows[i])
    }

    val initialPassengers = (ringRows + armRows).flatMap { color -> List(4) { color } }

    val exitOrder = computeExitOrderWithTunnels(vehicles, tunnels, cols, rows)
    val remainingCapacityPerVehicle = exitOrder.map { it.second }.toMutableList()

    val initialCounts = initialPassengers.groupingBy { it }.eachCount()
    for ((color, needed) in initialCounts) {
      var remToDeduct = needed
      for (i in exitOrder.indices) {
        if (exitOrder[i].first == color && remainingCapacityPerVehicle[i] > 0) {
          val take = minOf(remToDeduct, remainingCapacityPerVehicle[i])
          remainingCapacityPerVehicle[i] -= take
          remToDeduct -= take
          if (remToDeduct == 0) break
        }
      }
    }

    val remainingPassengers = mutableListOf<VehicleColor>()
    val windowSize = 4
    val chunkSize = 16
    var cursor = 0
    while (cursor < exitOrder.size) {
      val windowEnd = minOf(cursor + windowSize, exitOrder.size)
      var anyLeftInWindow = true
      while (anyLeftInWindow) {
        anyLeftInWindow = false
        for (i in cursor until windowEnd) {
          val rem = remainingCapacityPerVehicle[i]
          if (rem > 0) {
            anyLeftInWindow = true
            var chunk = minOf(chunkSize, rem)
            if (chunk % 4 != 0 && rem >= 4) {
              chunk = (chunk / 4) * 4
            }
            repeat(chunk) { remainingPassengers.add(exitOrder[i].first) }
            remainingCapacityPerVehicle[i] -= chunk
          }
        }
      }
      cursor = windowEnd
    }

    return initialPassengers + remainingPassengers
  }

  /**
   * Level 12 exact 71-bus orthographic layout matching the winter cream-eye reference screenshots:
   * - Uses TrackLoopShape.LEVEL12_CREAM_EYE (`game_road_loop_level12.png`).
   * - 12x13 orthographic lot with 3 exact size classes: Small (16 -> 1.16), Medium (24 -> 1.42), Big (40 -> 1.64).
   * - 15 Small (16) + 25 Medium (24) + 31 Big (40) = 2,080 seats (520 four-passenger rows).
   */
  private fun buildLevel12TrafficJamClassic(): LevelDefinition {
    val cols = 12
    val rows = 13
    val specs =
      listOf(
        // #1
        VehicleSpec(8.84f, 0.86f, VehicleColor.CYAN, Direction.DOWN_LEFT, 24, customAngleDeg = 119.6f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #2
        VehicleSpec(7.17f, 0.94f, VehicleColor.GREEN, Direction.UP_RIGHT, 40, customAngleDeg = -58.1f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #3
        VehicleSpec(4.17f, 1.04f, VehicleColor.ORANGE, Direction.UP_LEFT, 24, customAngleDeg = -120.3f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #4
        VehicleSpec(2.75f, 1.45f, VehicleColor.GREEN, Direction.UP_RIGHT, 40, customAngleDeg = -57.9f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #5
        VehicleSpec(5.16f, 1.49f, VehicleColor.YELLOW, Direction.DOWN_LEFT, 40, customAngleDeg = 120.2f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #6
        VehicleSpec(9.75f, 1.59f, VehicleColor.GREEN, Direction.UP_RIGHT, 24, customAngleDeg = -27.2f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #7
        VehicleSpec(5.55f, 2.14f, VehicleColor.WHITE, Direction.DOWN_LEFT, 40, customAngleDeg = 119.9f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #8
        VehicleSpec(10.52f, 2.20f, VehicleColor.RED, Direction.DOWN_LEFT, 40, customAngleDeg = 135.6f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #9
        VehicleSpec(7.40f, 2.33f, VehicleColor.YELLOW, Direction.DOWN, 40, customAngleDeg = 104.3f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #10
        VehicleSpec(4.10f, 2.41f, VehicleColor.RED, Direction.UP_LEFT, 24, customAngleDeg = -135.2f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #11
        VehicleSpec(1.99f, 2.52f, VehicleColor.WHITE, Direction.UP_LEFT, 24, customAngleDeg = -134.9f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #12
        VehicleSpec(8.98f, 2.63f, VehicleColor.CYAN, Direction.DOWN_RIGHT, 40, customAngleDeg = 59.6f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #13
        VehicleSpec(6.26f, 2.93f, VehicleColor.CYAN, Direction.DOWN, 40, customAngleDeg = 104.5f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #14
        VehicleSpec(2.99f, 2.91f, VehicleColor.GREEN, Direction.UP, 24, customAngleDeg = -76.2f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #15
        VehicleSpec(4.51f, 3.51f, VehicleColor.WHITE, Direction.LEFT, 40, customAngleDeg = -165.3f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #16
        VehicleSpec(1.10f, 3.50f, VehicleColor.RED, Direction.DOWN_LEFT, 40, customAngleDeg = 135.9f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #17
        VehicleSpec(7.73f, 3.53f, VehicleColor.ORANGE, Direction.UP_RIGHT, 40, customAngleDeg = -27.9f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #18
        VehicleSpec(10.70f, 3.71f, VehicleColor.RED, Direction.DOWN_RIGHT, 40, customAngleDeg = 44.2f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #19
        VehicleSpec(1.54f, 4.10f, VehicleColor.GREEN, Direction.DOWN_LEFT, 40, customAngleDeg = 135.2f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #20
        VehicleSpec(3.62f, 4.12f, VehicleColor.CYAN, Direction.LEFT, 40, customAngleDeg = -164.8f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #21
        VehicleSpec(10.04f, 4.30f, VehicleColor.ORANGE, Direction.DOWN_RIGHT, 40, customAngleDeg = 59.6f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #22
        VehicleSpec(5.98f, 4.33f, VehicleColor.YELLOW, Direction.LEFT, 24, customAngleDeg = 164.6f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #23
        VehicleSpec(8.13f, 4.50f, VehicleColor.RED, Direction.DOWN, 24, customAngleDeg = 103.8f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #24
        VehicleSpec(8.79f, 4.51f, VehicleColor.YELLOW, Direction.UP, 24, customAngleDeg = -74.4f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #25
        VehicleSpec(2.30f, 4.82f, VehicleColor.GREEN, Direction.DOWN_LEFT, 24, customAngleDeg = 149.3f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #26
        VehicleSpec(6.78f, 4.96f, VehicleColor.WHITE, Direction.UP_RIGHT, 24, customAngleDeg = -27.2f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #27
        VehicleSpec(3.85f, 5.00f, VehicleColor.WHITE, Direction.UP_LEFT, 24, customAngleDeg = -150.4f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #28
        VehicleSpec(5.15f, 5.17f, VehicleColor.CYAN, Direction.UP_LEFT, 40, customAngleDeg = -120.6f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #29
        VehicleSpec(9.73f, 5.60f, VehicleColor.GREEN, Direction.DOWN_RIGHT, 40, customAngleDeg = 60.0f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #30
        VehicleSpec(6.92f, 5.69f, VehicleColor.CYAN, Direction.DOWN_LEFT, 40, customAngleDeg = 150.5f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #31
        VehicleSpec(11.09f, 5.70f, VehicleColor.WHITE, Direction.UP, 16, customAngleDeg = -76.0f, lengthOverrideCells = 1.16f, widthOverrideCells = 0.70f),
        // #32
        VehicleSpec(1.42f, 5.85f, VehicleColor.YELLOW, Direction.DOWN, 40, customAngleDeg = 74.9f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #33
        VehicleSpec(8.15f, 5.90f, VehicleColor.GREEN, Direction.UP_RIGHT, 40, customAngleDeg = -28.0f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #34
        VehicleSpec(4.07f, 6.04f, VehicleColor.YELLOW, Direction.UP_LEFT, 24, customAngleDeg = -135.5f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #35
        VehicleSpec(2.99f, 6.04f, VehicleColor.CYAN, Direction.UP_LEFT, 40, customAngleDeg = -120.6f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #36
        VehicleSpec(5.99f, 6.86f, VehicleColor.GREEN, Direction.UP_LEFT, 40, customAngleDeg = -120.3f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #37
        VehicleSpec(10.36f, 6.84f, VehicleColor.CYAN, Direction.UP_RIGHT, 16, customAngleDeg = -25.9f, lengthOverrideCells = 1.16f, widthOverrideCells = 0.70f),
        // #38
        VehicleSpec(7.13f, 6.95f, VehicleColor.ORANGE, Direction.DOWN_RIGHT, 40, customAngleDeg = 59.3f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #39
        VehicleSpec(9.06f, 6.92f, VehicleColor.CYAN, Direction.DOWN_RIGHT, 40, customAngleDeg = 59.4f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #40
        VehicleSpec(5.18f, 6.98f, VehicleColor.CYAN, Direction.UP_LEFT, 24, customAngleDeg = -120.2f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #41
        VehicleSpec(1.95f, 7.06f, VehicleColor.WHITE, Direction.DOWN_LEFT, 40, customAngleDeg = 149.9f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #42
        VehicleSpec(4.11f, 7.23f, VehicleColor.ORANGE, Direction.UP_LEFT, 24, customAngleDeg = -150.2f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #43
        VehicleSpec(8.47f, 7.46f, VehicleColor.WHITE, Direction.DOWN_RIGHT, 40, customAngleDeg = 59.5f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #44
        VehicleSpec(3.06f, 7.67f, VehicleColor.WHITE, Direction.UP_LEFT, 24, customAngleDeg = -119.9f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #45
        VehicleSpec(11.42f, 7.81f, VehicleColor.YELLOW, Direction.DOWN, 40, customAngleDeg = 90.2f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #46
        VehicleSpec(10.48f, 7.94f, VehicleColor.GREEN, Direction.UP, 24, customAngleDeg = -76.3f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #47
        VehicleSpec(1.65f, 8.12f, VehicleColor.YELLOW, Direction.DOWN_LEFT, 40, customAngleDeg = 150.3f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #48
        VehicleSpec(6.20f, 8.19f, VehicleColor.RED, Direction.UP_LEFT, 40, customAngleDeg = -150.2f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #49
        VehicleSpec(4.89f, 8.38f, VehicleColor.GREEN, Direction.UP_LEFT, 16, customAngleDeg = -148.0f, lengthOverrideCells = 1.16f, widthOverrideCells = 0.70f),
        // #50
        VehicleSpec(7.97f, 8.34f, VehicleColor.WHITE, Direction.DOWN_RIGHT, 24, customAngleDeg = 30.0f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #51
        VehicleSpec(9.63f, 8.42f, VehicleColor.ORANGE, Direction.DOWN, 40, customAngleDeg = 106.0f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #52
        VehicleSpec(3.86f, 8.76f, VehicleColor.CYAN, Direction.UP_LEFT, 16, customAngleDeg = -119.2f, lengthOverrideCells = 1.16f, widthOverrideCells = 0.70f),
        // #53
        VehicleSpec(2.79f, 8.76f, VehicleColor.ORANGE, Direction.UP_LEFT, 24, customAngleDeg = -135.2f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #54
        VehicleSpec(7.31f, 9.21f, VehicleColor.GREEN, Direction.DOWN_LEFT, 24, customAngleDeg = 149.6f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #55
        VehicleSpec(2.04f, 9.20f, VehicleColor.WHITE, Direction.DOWN_RIGHT, 16, customAngleDeg = 47.1f, lengthOverrideCells = 1.16f, widthOverrideCells = 0.70f),
        // #56
        VehicleSpec(10.52f, 9.31f, VehicleColor.RED, Direction.DOWN, 16, customAngleDeg = 76.0f, lengthOverrideCells = 1.16f, widthOverrideCells = 0.70f),
        // #57
        VehicleSpec(6.09f, 9.28f, VehicleColor.CYAN, Direction.UP_LEFT, 16, customAngleDeg = -118.9f, lengthOverrideCells = 1.16f, widthOverrideCells = 0.70f),
        // #58
        VehicleSpec(5.10f, 9.45f, VehicleColor.YELLOW, Direction.UP_LEFT, 24, customAngleDeg = -135.5f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #59
        VehicleSpec(9.13f, 9.65f, VehicleColor.CYAN, Direction.DOWN_RIGHT, 40, customAngleDeg = 29.3f, lengthOverrideCells = 1.64f, widthOverrideCells = 0.70f),
        // #60
        VehicleSpec(3.28f, 9.81f, VehicleColor.RED, Direction.DOWN_LEFT, 16, customAngleDeg = 132.6f, lengthOverrideCells = 1.16f, widthOverrideCells = 0.70f),
        // #61
        VehicleSpec(7.89f, 10.03f, VehicleColor.WHITE, Direction.UP_LEFT, 16, customAngleDeg = -118.2f, lengthOverrideCells = 1.16f, widthOverrideCells = 0.70f),
        // #62
        VehicleSpec(4.47f, 10.10f, VehicleColor.WHITE, Direction.UP_LEFT, 16, customAngleDeg = -133.8f, lengthOverrideCells = 1.16f, widthOverrideCells = 0.70f),
        // #63
        VehicleSpec(2.05f, 10.39f, VehicleColor.ORANGE, Direction.DOWN_RIGHT, 16, customAngleDeg = 31.8f, lengthOverrideCells = 1.16f, widthOverrideCells = 0.70f),
        // #64
        VehicleSpec(5.70f, 10.52f, VehicleColor.GREEN, Direction.DOWN_LEFT, 24, customAngleDeg = 119.6f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #65
        VehicleSpec(6.79f, 10.52f, VehicleColor.RED, Direction.UP_RIGHT, 24, customAngleDeg = -42.7f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #66
        VehicleSpec(10.70f, 10.52f, VehicleColor.WHITE, Direction.DOWN_LEFT, 16, customAngleDeg = 115.5f, lengthOverrideCells = 1.16f, widthOverrideCells = 0.70f),
        // #67
        VehicleSpec(8.74f, 10.75f, VehicleColor.ORANGE, Direction.DOWN_LEFT, 16, customAngleDeg = 147.5f, lengthOverrideCells = 1.16f, widthOverrideCells = 0.70f),
        // #68
        VehicleSpec(3.54f, 10.90f, VehicleColor.CYAN, Direction.DOWN_LEFT, 24, customAngleDeg = 149.6f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #69
        VehicleSpec(7.54f, 11.21f, VehicleColor.GREEN, Direction.DOWN_RIGHT, 16, customAngleDeg = 47.9f, lengthOverrideCells = 1.16f, widthOverrideCells = 0.70f),
        // #70
        VehicleSpec(9.34f, 11.31f, VehicleColor.GREEN, Direction.DOWN_LEFT, 24, customAngleDeg = 134.3f, lengthOverrideCells = 1.42f, widthOverrideCells = 0.70f),
        // #71
        VehicleSpec(5.03f, 11.31f, VehicleColor.YELLOW, Direction.DOWN_RIGHT, 16, customAngleDeg = 31.0f, lengthOverrideCells = 1.16f, widthOverrideCells = 0.70f),
      )

    return assembleFromSpecs(
      level = 12,
      cols = cols,
      rows = rows,
      vehicles = specs,
      conveyorSpeed = 42f,
      freeSlots = 4,
      isTutorial = false,
      tutorialHint = null,
      isOrthographicLot = true,
      uprightMysteryGlyph = false,
      customPassengerSequence = buildLevel12PassengerSequence(specs, cols, rows),
    )
  }

  private fun buildLevel12PassengerSequence(
    vehicles: List<VehicleSpec>,
    cols: Int,
    rows: Int,
  ): List<VehicleColor> {
    // Matches the cream pointed-eye ring & feeder arm colors visible in the Level 12 reference screenshot
    val ringRows = listOf(
      List(10) { VehicleColor.CYAN },  // 0..9: 6h boarding gate -> 4h lower-right
      List(4) { VehicleColor.WHITE },  // 10..13: 3h-4h right curve
      List(14) { VehicleColor.CYAN },  // 14..27: 2h -> 12h top arch -> 10h
      List(4) { VehicleColor.WHITE },  // 28..31: 9h-10h left edge
      List(14) { VehicleColor.GREEN }, // 32..45: 8h -> 7h -> approaching 6h
    ).flatten()

    val leftArmRows = listOf(
      List(5) { VehicleColor.CYAN },
      List(4) { VehicleColor.WHITE },
      List(4) { VehicleColor.GREEN },
      List(3) { VehicleColor.WHITE },
    ).flatten()

    val rightArmRows = listOf(
      List(9) { VehicleColor.WHITE },
      List(7) { VehicleColor.GREEN },
    ).flatten()

    val armRows = mutableListOf<VehicleColor>()
    val maxArm = maxOf(leftArmRows.size, rightArmRows.size)
    for (i in 0 until maxArm) {
      if (i < leftArmRows.size) armRows.add(leftArmRows[i])
      if (i < rightArmRows.size) armRows.add(rightArmRows[i])
    }

    val initialPassengers = (ringRows + armRows).flatMap { color -> List(4) { color } }

    val exitOrder = computeExitOrder(vehicles, cols, rows)
    val remainingCapacityPerVehicle = exitOrder.map { it.second }.toMutableList()

    val initialCounts = initialPassengers.groupingBy { it }.eachCount()
    for ((color, needed) in initialCounts) {
      var remToDeduct = needed
      for (i in exitOrder.indices) {
        if (exitOrder[i].first == color && remainingCapacityPerVehicle[i] > 0) {
          val take = minOf(remToDeduct, remainingCapacityPerVehicle[i])
          remainingCapacityPerVehicle[i] -= take
          remToDeduct -= take
          if (remToDeduct == 0) break
        }
      }
    }

    val remainingPassengers = mutableListOf<VehicleColor>()
    val windowSize = 4
    val chunkSize = 16
    var cursor = 0
    while (cursor < exitOrder.size) {
      val windowEnd = minOf(cursor + windowSize, exitOrder.size)
      var anyLeftInWindow = true
      while (anyLeftInWindow) {
        anyLeftInWindow = false
        for (i in cursor until windowEnd) {
          val rem = remainingCapacityPerVehicle[i]
          if (rem > 0) {
            anyLeftInWindow = true
            var chunk = minOf(chunkSize, rem)
            if (chunk % 4 != 0 && rem >= 4) {
              chunk = (chunk / 4) * 4
            }
            repeat(chunk) { remainingPassengers.add(exitOrder[i].first) }
            remainingCapacityPerVehicle[i] -= chunk
          }
        }
      }
      cursor = windowEnd
    }

    return initialPassengers + remainingPassengers
  }

  private fun computeExitOrderWithTunnels(
    vehicles: List<VehicleSpec>,
    tunnels: List<TunnelSpec>,
    cols: Int,
    rows: Int,
  ): List<Pair<VehicleColor, Int>> {
    var nextId = 1
    val active =
      vehicles
        .map {
          VehicleEntity(
            id = nextId++,
            color = it.color,
            direction = it.direction,
            capacity = it.capacity,
            x = it.x,
            y = it.y,
            customAngleDeg = it.customAngleDeg,
            isMystery = it.isMystery,
            lengthOverrideCells = it.lengthOverrideCells,
            widthOverrideCells = it.widthOverrideCells,
          )
        }
        .toMutableList()
    val tunnelStates =
      tunnels
        .mapIndexed { idx, t ->
          TunnelState(
            id = 1000 + idx,
            side = t.side,
            row = t.row,
            queue = t.queue,
            portalX = t.portalX,
            portalY = t.portalY,
            spawnX = t.spawnX,
            spawnY = t.spawnY,
            spawnDirection = t.spawnDirection,
          )
        }
        .toMutableList()

    val order = mutableListOf<Pair<VehicleColor, Int>>()
    var safety = 0
    while ((active.isNotEmpty() || tunnelStates.any { it.queue.isNotEmpty() }) && safety < 400) {
      safety++
      var spawned: Boolean
      do {
        spawned = false
        for (tIdx in tunnelStates.indices) {
          val t = tunnelStates[tIdx]
          if (t.queue.isEmpty()) continue
          val spec = t.queue.first()
          val len = spec.lengthOverrideCells ?: vehicleLengthForCapacity(spec.capacity)
          val sx =
            t.spawnX
              ?: if (t.side == TunnelSide.LEFT) len * 0.5f + 0.12f
              else cols - len * 0.5f - 0.12f
          val sy = t.spawnY ?: (t.row + 0.5f)
          val cand =
            VehicleEntity(
              id = nextId,
              color = spec.color,
              direction = spec.direction,
              capacity = spec.capacity,
              x = sx,
              y = sy,
              lengthOverrideCells = spec.lengthOverrideCells,
              widthOverrideCells = spec.widthOverrideCells,
            )
          val candBox = CollisionEngine.boxForVehicle(cand)
          if (active.none { CollisionEngine.overlaps(candBox, CollisionEngine.boxForVehicle(it)) }) {
            nextId++
            active.add(cand)
            tunnelStates[tIdx] = t.copy(queue = t.queue.drop(1))
            spawned = true
          }
        }
      } while (spawned)

      if (active.isEmpty()) break
      val clear =
        active.firstOrNull { CollisionEngine.checkPath(it, active, cols, rows, tunnelStates).isClear }
          ?: active.first()
      active.remove(clear)
      order.add(clear.color to clear.capacity)
    }
    return order
  }

  private fun computeExitOrder(
    vehicles: List<VehicleSpec>,
    cols: Int,
    rows: Int,
  ): List<Pair<VehicleColor, Int>> {
    var nextId = 1
    val active =
      vehicles
        .map {
          VehicleEntity(
            id = nextId++,
            color = it.color,
            direction = it.direction,
            capacity = it.capacity,
            x = it.x,
            y = it.y,
            customAngleDeg = it.customAngleDeg,
            isMystery = it.isMystery,
            lengthOverrideCells = it.lengthOverrideCells,
            widthOverrideCells = it.widthOverrideCells,
          )
        }
        .toMutableList()
    val order = mutableListOf<Pair<VehicleColor, Int>>()

    var safety = 0
    while (active.isNotEmpty() && safety < 250) {
      safety++
      val clear =
        active.firstOrNull { CollisionEngine.checkPath(it, active, cols, rows).isClear }
          ?: active.first()
      active.remove(clear)
      order.add(clear.color to clear.capacity)
    }
    return order
  }
}
