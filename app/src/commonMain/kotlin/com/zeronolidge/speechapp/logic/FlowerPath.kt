package com.zeronolidge.speechapp.logic

/** Five distinct flowers (no dandelion). */
enum class FlowerKind(val spoken: String, val defaultColor: FlowerColor) {
    SUNFLOWER("sunflower", FlowerColor.YELLOW),
    SNOWDROP("snowdrop", FlowerColor.WHITE),
    ROSE("rose", FlowerColor.RED),
    DAISY("daisy", FlowerColor.WHITE),
    TULIP("tulip", FlowerColor.RED),
}

enum class FlowerColor(val spoken: String) {
    YELLOW("yellow"),
    RED("red"),
    WHITE("white"),
    PINK("pink"),
}

enum class FlowerSize(val spoken: String) {
    NORMAL(""),
    BIG("big"),
    SMALL("small"),
}

data class FlowerSpec(
    val kind: FlowerKind,
    val color: FlowerColor = kind.defaultColor,
    val size: FlowerSize = FlowerSize.NORMAL,
)

data class PlacedFlower(val cell: Cell, val spec: FlowerSpec)

enum class FlowerRung {
    /** 1. Get the one Rory asks for ("Get the sunflower!"). */
    GET_ONE,
    /** 2. By color ("Get a yellow flower."). Two answers are right. */
    BY_COLOR,
    /** 3. Count ("Pick 3 flowers."). Rory counts each pick aloud. */
    COUNT,
    /** 4. Follow the order: match a 2-flower bouquet card (e.g., tulip then daisy). */
    ORDER,
    /** 5. Finish the pattern: red, yellow, red, ? */
    PATTERN,
    /** 6. Sort into two baskets, big and small. */
    BASKETS,
    /** 7. Two rules at once ("A yellow one that is big."). */
    TWO_RULES,
}

sealed interface FlowerRequest {
    data class OneKind(val spec: FlowerSpec) : FlowerRequest
    data class ByColor(val color: FlowerColor) : FlowerRequest
    data class Count(val target: Int) : FlowerRequest
    data class Order(val sequence: List<FlowerSpec>) : FlowerRequest
    data class Pattern(val shown: List<FlowerSpec>, val answer: FlowerSpec) : FlowerRequest
    data object SortBaskets : FlowerRequest
    data class TwoRules(val color: FlowerColor, val size: FlowerSize, val preview: FlowerSpec) : FlowerRequest
}

data class FlowerPuzzle(
    val rung: FlowerRung,
    val variant: Int,
    val rows: Int,
    val cols: Int,
    val stones: Set<Cell>,
    val pale: Set<Cell> = emptySet(),
    val start: Cell,
    val flowers: List<PlacedFlower>,
    val request: FlowerRequest,
    val spoken: String,
    val maxSlots: Int = 10,
) {
    fun flowerAt(c: Cell): PlacedFlower? = flowers.firstOrNull { it.cell == c }
}

enum class FlowerStopWhy { OFF_PATH, WRONG_FLOWER, WRONG_ORDER, WRONG_SIZE, SHORT }

sealed interface FlowerOutcome {
    val trace: List<Cell>
    /** Flowers picked along this run (in walk order). */
    val picked: List<PlacedFlower>
    data class Won(override val trace: List<Cell>, override val picked: List<PlacedFlower>) : FlowerOutcome
    /** Rung 6: Rory landed on a flower matching the active basket's size; it drops into the basket. */
    data class SortedIntoBasket(
        override val trace: List<Cell>,
        override val picked: List<PlacedFlower>,
        val flower: PlacedFlower,
    ) : FlowerOutcome
    data class Stopped(
        override val trace: List<Cell>,
        override val picked: List<PlacedFlower>,
        val why: FlowerStopWhy,
        val bumped: Cell? = null,
        val wrongFlower: PlacedFlower? = null,
    ) : FlowerOutcome
}

object FlowerPath {
    const val TITLE = "Rory's Flower Path"
    const val SPOKEN_TITLE = "Rory's Flower Path!"

    // Effort-only win praise (reuses Path's exact effort lines so zero extra voice gaps).
    val WIN_LINES = listOf(
        "You planned it!",
        "You thought it through!",
        "You checked your plan!",
    )

    const val BASKETS_INTRO = "Rory needs flowers for his baskets! Fill the glowing basket."
    const val FILL_BIG_BASKET = "Fill the big basket!"
    const val FILL_SMALL_BASKET = "Fill the small basket!"
    const val WRONG_FLOWER_LINE = "Let's check the picture and try again!"
    const val WRONG_ORDER_LINE = "Check which flower comes first!"
    const val SHORT_LINE = "Rory needs a few more steps!"

    fun fillBasketLine(size: FlowerSize): String =
        if (size == FlowerSize.BIG) FILL_BIG_BASKET else FILL_SMALL_BASKET

    /** Spoken when a flower drops into the glowing basket on Rung 6 (all 4 Rung 6 kinds x 2 sizes). */
    const val NOW_FILL_BIG_BASKET = "Now fill the big basket!"
    const val NOW_FILL_SMALL_BASKET = "Now fill the small basket!"

    /** Spoken after a successful sort on Rung 6 (after the sorted line) to announce the next target. */
    fun nowFillBasketLine(size: FlowerSize): String =
        if (size == FlowerSize.BIG) NOW_FILL_BIG_BASKET else NOW_FILL_SMALL_BASKET

    fun sortedLine(kind: FlowerKind, size: FlowerSize): String = when (kind) {
        FlowerKind.DAISY -> if (size == FlowerSize.BIG) "A big daisy!" else "A small daisy!"
        FlowerKind.TULIP -> if (size == FlowerSize.BIG) "A big tulip!" else "A small tulip!"
        FlowerKind.SUNFLOWER -> if (size == FlowerSize.BIG) "A big sunflower!" else "A small sunflower!"
        FlowerKind.ROSE -> if (size == FlowerSize.BIG) "A big rose!" else "A small rose!"
        FlowerKind.SNOWDROP -> if (size == FlowerSize.BIG) "A big snowdrop!" else "A small snowdrop!"
    }

    /** Spoken when Rory lands on a wrong-size flower on Rung 6 (Ruby's kind- and size-specific lines). */
    fun wrongSizeLine(kind: FlowerKind, actualSize: FlowerSize): String = when (kind) {
        FlowerKind.DAISY -> if (actualSize == FlowerSize.SMALL) "That's a small daisy. Let's find a big one!" else "That's a big daisy. Let's find a small one!"
        FlowerKind.TULIP -> if (actualSize == FlowerSize.SMALL) "That's a small tulip. Let's find a big one!" else "That's a big tulip. Let's find a small one!"
        FlowerKind.SUNFLOWER -> if (actualSize == FlowerSize.SMALL) "That's a small sunflower. Let's find a big one!" else "That's a big sunflower. Let's find a small one!"
        FlowerKind.ROSE -> if (actualSize == FlowerSize.SMALL) "That's a small rose. Let's find a big one!" else "That's a big rose. Let's find a small one!"
        FlowerKind.SNOWDROP -> if (actualSize == FlowerSize.SMALL) "That's a small snowdrop. Let's find a big one!" else "That's a big snowdrop. Let's find a small one!"
    }

    /**
     * Pick the next active target basket on Rung 6:
     * - Starts with BIG (if any big flower remains, else SMALL).
     * - Alternates between BIG and SMALL while flowers of the opposite size remain;
     *   otherwise picks whichever size is left; null when all flowers are sorted.
     */
    fun nextBasketTarget(
        p: FlowerPuzzle,
        alreadySorted: Set<Cell>,
        lastSize: FlowerSize? = null,
    ): FlowerSize? {
        val rem = p.flowers.filter { it.cell !in alreadySorted }
        if (rem.isEmpty()) return null
        if (lastSize == null) {
            return if (rem.any { it.spec.size == FlowerSize.BIG }) FlowerSize.BIG else FlowerSize.SMALL
        }
        val opposite = if (lastSize == FlowerSize.BIG) FlowerSize.SMALL else FlowerSize.BIG
        return if (rem.any { it.spec.size == opposite }) opposite else lastSize
    }

    fun countWord(n: Int): String = when (n) {
        1 -> "One!"
        2 -> "Two!"
        3 -> "Three!"
        4 -> "Four!"
        else -> "$n!"
    }

    fun flowerName(k: FlowerKind): String = when (k) {
        FlowerKind.SUNFLOWER -> "Sunflower!"
        FlowerKind.SNOWDROP -> "Snowdrop!"
        FlowerKind.ROSE -> "Rose!"
        FlowerKind.DAISY -> "Daisy!"
        FlowerKind.TULIP -> "Tulip!"
    }

    fun matchesSingle(req: FlowerRequest, spec: FlowerSpec): Boolean = when (req) {
        is FlowerRequest.OneKind -> spec.kind == req.spec.kind && spec.color == req.spec.color
        is FlowerRequest.ByColor -> spec.color == req.color
        is FlowerRequest.Pattern -> spec.kind == req.answer.kind && spec.color == req.answer.color
        is FlowerRequest.TwoRules -> spec.color == req.color && spec.size == req.size
        else -> false
    }

    /** Number of flowers on the board that satisfy a single-pick request (or total sortable/target for multi-pick). */
    fun correctAnswerCount(p: FlowerPuzzle): Int = when (val req = p.request) {
        is FlowerRequest.OneKind,
        is FlowerRequest.ByColor,
        is FlowerRequest.Pattern,
        is FlowerRequest.TwoRules -> p.flowers.count { matchesSingle(req, it.spec) }
        is FlowerRequest.Count -> req.target
        is FlowerRequest.Order -> req.sequence.size
        is FlowerRequest.SortBaskets -> p.flowers.size
    }

    /** Standard 4x3 perimeter loop of 10 stones (matches Ruby's storyboard). */
    private val LOOP_4X3 = setOf(
        Cell(0, 0), Cell(0, 1), Cell(0, 2), Cell(0, 3),
        Cell(1, 0), Cell(1, 3),
        Cell(2, 0), Cell(2, 1), Cell(2, 2), Cell(2, 3),
    )

    /** 4x3 loop with a center cross-stone for alternative B85 paths. */
    private val LOOP_4X3_CROSS = LOOP_4X3 + Cell(1, 1) + Cell(1, 2)

    /** 4 distinct variants per rung (28 puzzles total). */
    fun puzzle(rung: FlowerRung, n: Int = 0): FlowerPuzzle {
        val v = ((n % 4) + 4) % 4
        return when (rung) {
            FlowerRung.GET_ONE -> when (v) {
                0 -> FlowerPuzzle(
                    rung, v, 3, 4, LOOP_4X3, emptySet(), Cell(0, 0),
                    listOf(
                        PlacedFlower(Cell(0, 2), FlowerSpec(FlowerKind.TULIP, FlowerColor.RED)),
                        PlacedFlower(Cell(2, 1), FlowerSpec(FlowerKind.DAISY, FlowerColor.WHITE)),
                        PlacedFlower(Cell(2, 3), FlowerSpec(FlowerKind.SUNFLOWER, FlowerColor.YELLOW)),
                    ),
                    FlowerRequest.OneKind(FlowerSpec(FlowerKind.SUNFLOWER, FlowerColor.YELLOW)),
                    "Get the sunflower!",
                )
                1 -> FlowerPuzzle(
                    rung, v, 3, 4, LOOP_4X3, setOf(Cell(1, 0), Cell(2, 0)), Cell(0, 0),
                    listOf(
                        PlacedFlower(Cell(0, 3), FlowerSpec(FlowerKind.SNOWDROP, FlowerColor.WHITE)),
                        PlacedFlower(Cell(2, 2), FlowerSpec(FlowerKind.ROSE, FlowerColor.RED)),
                        PlacedFlower(Cell(2, 0), FlowerSpec(FlowerKind.TULIP, FlowerColor.YELLOW)),
                    ),
                    FlowerRequest.OneKind(FlowerSpec(FlowerKind.SNOWDROP, FlowerColor.WHITE)),
                    "Get the snowdrop!",
                )
                2 -> FlowerPuzzle(
                    rung, v, 3, 4, LOOP_4X3, emptySet(), Cell(2, 0),
                    listOf(
                        PlacedFlower(Cell(0, 1), FlowerSpec(FlowerKind.ROSE, FlowerColor.RED)),
                        PlacedFlower(Cell(0, 3), FlowerSpec(FlowerKind.SUNFLOWER, FlowerColor.YELLOW)),
                        PlacedFlower(Cell(2, 2), FlowerSpec(FlowerKind.DAISY, FlowerColor.WHITE)),
                    ),
                    FlowerRequest.OneKind(FlowerSpec(FlowerKind.ROSE, FlowerColor.RED)),
                    "Get the rose!",
                )
                else -> FlowerPuzzle(
                    rung, v, 3, 4, LOOP_4X3_CROSS, setOf(Cell(1, 1), Cell(1, 2)), Cell(0, 0),
                    listOf(
                        PlacedFlower(Cell(0, 2), FlowerSpec(FlowerKind.SNOWDROP, FlowerColor.WHITE)),
                        PlacedFlower(Cell(2, 1), FlowerSpec(FlowerKind.DAISY, FlowerColor.WHITE)),
                        PlacedFlower(Cell(2, 3), FlowerSpec(FlowerKind.TULIP, FlowerColor.RED)),
                    ),
                    FlowerRequest.OneKind(FlowerSpec(FlowerKind.DAISY, FlowerColor.WHITE)),
                    "Get the daisy!",
                )
            }

            FlowerRung.BY_COLOR -> when (v) {
                0 -> FlowerPuzzle(
                    rung, v, 3, 4, LOOP_4X3, setOf(Cell(1, 3), Cell(2, 3)), Cell(0, 0),
                    listOf(
                        PlacedFlower(Cell(0, 3), FlowerSpec(FlowerKind.TULIP, FlowerColor.YELLOW)),
                        PlacedFlower(Cell(2, 1), FlowerSpec(FlowerKind.SUNFLOWER, FlowerColor.YELLOW)),
                        PlacedFlower(Cell(2, 3), FlowerSpec(FlowerKind.ROSE, FlowerColor.RED)),
                    ),
                    FlowerRequest.ByColor(FlowerColor.YELLOW),
                    "Get a yellow flower!",
                )
                1 -> FlowerPuzzle(
                    rung, v, 3, 4, LOOP_4X3, setOf(Cell(1, 0), Cell(2, 0)), Cell(0, 0),
                    listOf(
                        PlacedFlower(Cell(0, 2), FlowerSpec(FlowerKind.TULIP, FlowerColor.RED)),
                        PlacedFlower(Cell(2, 1), FlowerSpec(FlowerKind.DAISY, FlowerColor.WHITE)),
                        PlacedFlower(Cell(2, 3), FlowerSpec(FlowerKind.ROSE, FlowerColor.RED)),
                    ),
                    FlowerRequest.ByColor(FlowerColor.RED),
                    "Get a red flower!",
                )
                2 -> FlowerPuzzle(
                    rung, v, 3, 4, LOOP_4X3_CROSS, setOf(Cell(1, 1), Cell(1, 2)), Cell(0, 0),
                    listOf(
                        PlacedFlower(Cell(0, 3), FlowerSpec(FlowerKind.SNOWDROP, FlowerColor.WHITE)),
                        PlacedFlower(Cell(2, 1), FlowerSpec(FlowerKind.DAISY, FlowerColor.WHITE)),
                        PlacedFlower(Cell(2, 3), FlowerSpec(FlowerKind.SUNFLOWER, FlowerColor.YELLOW)),
                    ),
                    FlowerRequest.ByColor(FlowerColor.WHITE),
                    "Get a white flower!",
                )
                else -> FlowerPuzzle(
                    rung, v, 3, 4, LOOP_4X3, emptySet(), Cell(2, 0),
                    listOf(
                        PlacedFlower(Cell(0, 1), FlowerSpec(FlowerKind.SUNFLOWER, FlowerColor.YELLOW)),
                        PlacedFlower(Cell(0, 3), FlowerSpec(FlowerKind.TULIP, FlowerColor.YELLOW)),
                        PlacedFlower(Cell(2, 2), FlowerSpec(FlowerKind.SNOWDROP, FlowerColor.WHITE)),
                    ),
                    FlowerRequest.ByColor(FlowerColor.YELLOW),
                    "Get a yellow flower!",
                )
            }

            FlowerRung.COUNT -> when (v) {
                0 -> FlowerPuzzle(
                    rung, v, 3, 4, LOOP_4X3, emptySet(), Cell(0, 0),
                    listOf(
                        PlacedFlower(Cell(0, 2), FlowerSpec(FlowerKind.DAISY, FlowerColor.WHITE)),
                        PlacedFlower(Cell(1, 3), FlowerSpec(FlowerKind.TULIP, FlowerColor.RED)),
                        PlacedFlower(Cell(2, 3), FlowerSpec(FlowerKind.SNOWDROP, FlowerColor.WHITE)),
                        PlacedFlower(Cell(2, 1), FlowerSpec(FlowerKind.ROSE, FlowerColor.RED)),
                    ),
                    FlowerRequest.Count(3),
                    "Pick 3 flowers!",
                )
                1 -> FlowerPuzzle(
                    rung, v, 3, 4, LOOP_4X3, setOf(Cell(1, 0), Cell(2, 0)), Cell(0, 0),
                    listOf(
                        PlacedFlower(Cell(0, 2), FlowerSpec(FlowerKind.SUNFLOWER, FlowerColor.YELLOW)),
                        PlacedFlower(Cell(0, 3), FlowerSpec(FlowerKind.TULIP, FlowerColor.RED)),
                        PlacedFlower(Cell(2, 1), FlowerSpec(FlowerKind.DAISY, FlowerColor.WHITE)),
                        PlacedFlower(Cell(2, 3), FlowerSpec(FlowerKind.SNOWDROP, FlowerColor.WHITE)),
                    ),
                    FlowerRequest.Count(2),
                    "Pick 2 flowers!",
                )
                2 -> FlowerPuzzle(
                    rung, v, 3, 4, LOOP_4X3_CROSS, setOf(Cell(1, 1), Cell(1, 2)), Cell(0, 0),
                    listOf(
                        PlacedFlower(Cell(0, 1), FlowerSpec(FlowerKind.TULIP, FlowerColor.YELLOW)),
                        PlacedFlower(Cell(0, 3), FlowerSpec(FlowerKind.ROSE, FlowerColor.RED)),
                        PlacedFlower(Cell(1, 3), FlowerSpec(FlowerKind.SUNFLOWER, FlowerColor.YELLOW)),
                        PlacedFlower(Cell(2, 2), FlowerSpec(FlowerKind.SNOWDROP, FlowerColor.WHITE)),
                    ),
                    FlowerRequest.Count(3),
                    "Pick 3 flowers!",
                )
                else -> FlowerPuzzle(
                    rung, v, 3, 4, LOOP_4X3, emptySet(), Cell(2, 0),
                    listOf(
                        PlacedFlower(Cell(2, 1), FlowerSpec(FlowerKind.ROSE, FlowerColor.RED)),
                        PlacedFlower(Cell(2, 3), FlowerSpec(FlowerKind.DAISY, FlowerColor.WHITE)),
                        PlacedFlower(Cell(0, 1), FlowerSpec(FlowerKind.SNOWDROP, FlowerColor.WHITE)),
                        PlacedFlower(Cell(0, 3), FlowerSpec(FlowerKind.SUNFLOWER, FlowerColor.YELLOW)),
                    ),
                    FlowerRequest.Count(2),
                    "Pick 2 flowers!",
                )
            }

            FlowerRung.ORDER -> when (v) {
                0 -> FlowerPuzzle(
                    rung, v, 3, 4, LOOP_4X3, emptySet(), Cell(0, 0),
                    listOf(
                        PlacedFlower(Cell(0, 1), FlowerSpec(FlowerKind.TULIP, FlowerColor.RED)),
                        PlacedFlower(Cell(1, 3), FlowerSpec(FlowerKind.DAISY, FlowerColor.WHITE)),
                        PlacedFlower(Cell(2, 1), FlowerSpec(FlowerKind.SUNFLOWER, FlowerColor.YELLOW)),
                    ),
                    FlowerRequest.Order(listOf(FlowerSpec(FlowerKind.TULIP, FlowerColor.RED), FlowerSpec(FlowerKind.DAISY, FlowerColor.WHITE))),
                    "First tulip, then daisy!",
                )
                1 -> FlowerPuzzle(
                    rung, v, 3, 4, LOOP_4X3, setOf(Cell(1, 0), Cell(2, 0)), Cell(0, 0),
                    listOf(
                        PlacedFlower(Cell(0, 2), FlowerSpec(FlowerKind.SUNFLOWER, FlowerColor.YELLOW)),
                        PlacedFlower(Cell(2, 3), FlowerSpec(FlowerKind.ROSE, FlowerColor.RED)),
                        PlacedFlower(Cell(2, 1), FlowerSpec(FlowerKind.SNOWDROP, FlowerColor.WHITE)),
                    ),
                    FlowerRequest.Order(listOf(FlowerSpec(FlowerKind.SUNFLOWER, FlowerColor.YELLOW), FlowerSpec(FlowerKind.ROSE, FlowerColor.RED))),
                    "First sunflower, then rose!",
                )
                2 -> FlowerPuzzle(
                    rung, v, 3, 4, LOOP_4X3_CROSS, setOf(Cell(1, 1), Cell(1, 2)), Cell(0, 0),
                    listOf(
                        PlacedFlower(Cell(0, 2), FlowerSpec(FlowerKind.SNOWDROP, FlowerColor.WHITE)),
                        PlacedFlower(Cell(1, 3), FlowerSpec(FlowerKind.TULIP, FlowerColor.YELLOW)),
                        PlacedFlower(Cell(2, 1), FlowerSpec(FlowerKind.ROSE, FlowerColor.RED)),
                    ),
                    FlowerRequest.Order(listOf(FlowerSpec(FlowerKind.SNOWDROP, FlowerColor.WHITE), FlowerSpec(FlowerKind.TULIP, FlowerColor.YELLOW))),
                    "First snowdrop, then tulip!",
                )
                else -> FlowerPuzzle(
                    rung, v, 3, 4, LOOP_4X3, emptySet(), Cell(2, 0),
                    listOf(
                        PlacedFlower(Cell(2, 2), FlowerSpec(FlowerKind.DAISY, FlowerColor.WHITE)),
                        PlacedFlower(Cell(0, 3), FlowerSpec(FlowerKind.SUNFLOWER, FlowerColor.YELLOW)),
                        PlacedFlower(Cell(0, 1), FlowerSpec(FlowerKind.TULIP, FlowerColor.RED)),
                    ),
                    FlowerRequest.Order(listOf(FlowerSpec(FlowerKind.DAISY, FlowerColor.WHITE), FlowerSpec(FlowerKind.SUNFLOWER, FlowerColor.YELLOW))),
                    "First daisy, then sunflower!",
                )
            }

            FlowerRung.PATTERN -> when (v) {
                0 -> {
                    val r = FlowerSpec(FlowerKind.TULIP, FlowerColor.RED)
                    val y = FlowerSpec(FlowerKind.TULIP, FlowerColor.YELLOW)
                    val pk = FlowerSpec(FlowerKind.TULIP, FlowerColor.PINK)
                    FlowerPuzzle(
                        rung, v, 3, 4, LOOP_4X3, emptySet(), Cell(0, 0),
                        listOf(PlacedFlower(Cell(0, 2), r), PlacedFlower(Cell(2, 1), pk), PlacedFlower(Cell(2, 3), y)),
                        FlowerRequest.Pattern(listOf(r, y, r), y),
                        "Red, yellow, red. What comes next?",
                    )
                }
                1 -> {
                    val r = FlowerSpec(FlowerKind.TULIP, FlowerColor.RED)
                    val y = FlowerSpec(FlowerKind.TULIP, FlowerColor.YELLOW)
                    val w = FlowerSpec(FlowerKind.SNOWDROP, FlowerColor.WHITE)
                    FlowerPuzzle(
                        rung, v, 3, 4, LOOP_4X3, setOf(Cell(1, 3), Cell(2, 3)), Cell(0, 0),
                        listOf(PlacedFlower(Cell(0, 3), y), PlacedFlower(Cell(2, 1), r), PlacedFlower(Cell(2, 3), w)),
                        FlowerRequest.Pattern(listOf(y, r, y), r),
                        "Yellow, red, yellow. What comes next?",
                    )
                }
                2 -> {
                    val r = FlowerSpec(FlowerKind.ROSE, FlowerColor.RED)
                    val w = FlowerSpec(FlowerKind.SNOWDROP, FlowerColor.WHITE)
                    val y = FlowerSpec(FlowerKind.SUNFLOWER, FlowerColor.YELLOW)
                    FlowerPuzzle(
                        rung, v, 3, 4, LOOP_4X3_CROSS, setOf(Cell(1, 1), Cell(1, 2)), Cell(0, 0),
                        listOf(PlacedFlower(Cell(0, 2), r), PlacedFlower(Cell(2, 1), y), PlacedFlower(Cell(2, 3), w)),
                        FlowerRequest.Pattern(listOf(r, w, r), w),
                        "Red, white, red. What comes next?",
                    )
                }
                else -> {
                    val y = FlowerSpec(FlowerKind.SUNFLOWER, FlowerColor.YELLOW)
                    val w = FlowerSpec(FlowerKind.DAISY, FlowerColor.WHITE)
                    val r = FlowerSpec(FlowerKind.ROSE, FlowerColor.RED)
                    FlowerPuzzle(
                        rung, v, 3, 4, LOOP_4X3, emptySet(), Cell(2, 0),
                        listOf(PlacedFlower(Cell(0, 1), w), PlacedFlower(Cell(0, 3), y), PlacedFlower(Cell(2, 2), r)),
                        FlowerRequest.Pattern(listOf(y, w, y), w),
                        "Yellow, white, yellow. What comes next?",
                    )
                }
            }

            FlowerRung.BASKETS -> when (v) {
                // Size is the ONLY sorting rule: every flower on a board shares one flower type & color.
                0 -> FlowerPuzzle(
                    rung, v, 3, 4, LOOP_4X3, emptySet(), Cell(0, 0),
                    listOf(
                        PlacedFlower(Cell(0, 3), FlowerSpec(FlowerKind.DAISY, FlowerColor.WHITE, FlowerSize.BIG)),
                        PlacedFlower(Cell(2, 1), FlowerSpec(FlowerKind.DAISY, FlowerColor.WHITE, FlowerSize.BIG)),
                        PlacedFlower(Cell(2, 0), FlowerSpec(FlowerKind.DAISY, FlowerColor.WHITE, FlowerSize.SMALL)),
                    ),
                    FlowerRequest.SortBaskets,
                    BASKETS_INTRO,
                )
                1 -> FlowerPuzzle(
                    rung, v, 3, 4, LOOP_4X3, setOf(Cell(1, 0), Cell(2, 0)), Cell(0, 0),
                    listOf(
                        PlacedFlower(Cell(0, 2), FlowerSpec(FlowerKind.TULIP, FlowerColor.RED, FlowerSize.BIG)),
                        PlacedFlower(Cell(2, 3), FlowerSpec(FlowerKind.TULIP, FlowerColor.RED, FlowerSize.SMALL)),
                        PlacedFlower(Cell(2, 1), FlowerSpec(FlowerKind.TULIP, FlowerColor.RED, FlowerSize.SMALL)),
                    ),
                    FlowerRequest.SortBaskets,
                    BASKETS_INTRO,
                )
                2 -> FlowerPuzzle(
                    rung, v, 3, 4, LOOP_4X3_CROSS, setOf(Cell(1, 1), Cell(1, 2)), Cell(0, 0),
                    listOf(
                        PlacedFlower(Cell(0, 3), FlowerSpec(FlowerKind.SUNFLOWER, FlowerColor.YELLOW, FlowerSize.BIG)),
                        PlacedFlower(Cell(2, 0), FlowerSpec(FlowerKind.SUNFLOWER, FlowerColor.YELLOW, FlowerSize.SMALL)),
                        PlacedFlower(Cell(2, 3), FlowerSpec(FlowerKind.SUNFLOWER, FlowerColor.YELLOW, FlowerSize.BIG)),
                    ),
                    FlowerRequest.SortBaskets,
                    BASKETS_INTRO,
                )
                else -> FlowerPuzzle(
                    rung, v, 3, 4, LOOP_4X3, emptySet(), Cell(2, 0),
                    listOf(
                        PlacedFlower(Cell(0, 1), FlowerSpec(FlowerKind.ROSE, FlowerColor.RED, FlowerSize.SMALL)),
                        PlacedFlower(Cell(0, 3), FlowerSpec(FlowerKind.ROSE, FlowerColor.RED, FlowerSize.BIG)),
                        PlacedFlower(Cell(2, 2), FlowerSpec(FlowerKind.ROSE, FlowerColor.RED, FlowerSize.SMALL)),
                    ),
                    FlowerRequest.SortBaskets,
                    BASKETS_INTRO,
                )
            }

            FlowerRung.TWO_RULES -> when (v) {
                0 -> FlowerPuzzle(
                    rung, v, 3, 4, LOOP_4X3, setOf(Cell(1, 0), Cell(2, 0)), Cell(0, 0),
                    listOf(
                        PlacedFlower(Cell(0, 2), FlowerSpec(FlowerKind.SUNFLOWER, FlowerColor.YELLOW, FlowerSize.SMALL)),
                        PlacedFlower(Cell(1, 3), FlowerSpec(FlowerKind.DAISY, FlowerColor.WHITE, FlowerSize.SMALL)),
                        PlacedFlower(Cell(2, 1), FlowerSpec(FlowerKind.ROSE, FlowerColor.RED, FlowerSize.BIG)),
                        PlacedFlower(Cell(2, 3), FlowerSpec(FlowerKind.SUNFLOWER, FlowerColor.YELLOW, FlowerSize.BIG)),
                    ),
                    FlowerRequest.TwoRules(FlowerColor.YELLOW, FlowerSize.BIG, FlowerSpec(FlowerKind.SUNFLOWER, FlowerColor.YELLOW, FlowerSize.BIG)),
                    "Get a yellow flower that is big!",
                )
                1 -> FlowerPuzzle(
                    rung, v, 3, 4, LOOP_4X3, emptySet(), Cell(0, 0),
                    listOf(
                        PlacedFlower(Cell(0, 3), FlowerSpec(FlowerKind.ROSE, FlowerColor.RED, FlowerSize.BIG)),
                        PlacedFlower(Cell(2, 1), FlowerSpec(FlowerKind.TULIP, FlowerColor.RED, FlowerSize.SMALL)),
                        PlacedFlower(Cell(2, 3), FlowerSpec(FlowerKind.SUNFLOWER, FlowerColor.YELLOW, FlowerSize.SMALL)),
                        PlacedFlower(Cell(1, 0), FlowerSpec(FlowerKind.SNOWDROP, FlowerColor.WHITE, FlowerSize.BIG)),
                    ),
                    FlowerRequest.TwoRules(FlowerColor.RED, FlowerSize.SMALL, FlowerSpec(FlowerKind.TULIP, FlowerColor.RED, FlowerSize.SMALL)),
                    "Get a red flower that is small!",
                )
                2 -> FlowerPuzzle(
                    rung, v, 3, 4, LOOP_4X3_CROSS, setOf(Cell(1, 1), Cell(1, 2)), Cell(0, 0),
                    listOf(
                        PlacedFlower(Cell(0, 2), FlowerSpec(FlowerKind.SNOWDROP, FlowerColor.WHITE, FlowerSize.SMALL)),
                        PlacedFlower(Cell(1, 3), FlowerSpec(FlowerKind.SUNFLOWER, FlowerColor.YELLOW, FlowerSize.BIG)),
                        PlacedFlower(Cell(2, 1), FlowerSpec(FlowerKind.DAISY, FlowerColor.WHITE, FlowerSize.BIG)),
                        PlacedFlower(Cell(2, 3), FlowerSpec(FlowerKind.ROSE, FlowerColor.RED, FlowerSize.SMALL)),
                    ),
                    FlowerRequest.TwoRules(FlowerColor.WHITE, FlowerSize.BIG, FlowerSpec(FlowerKind.DAISY, FlowerColor.WHITE, FlowerSize.BIG)),
                    "Get a white flower that is big!",
                )
                else -> FlowerPuzzle(
                    rung, v, 3, 4, LOOP_4X3, emptySet(), Cell(2, 0),
                    listOf(
                        PlacedFlower(Cell(0, 1), FlowerSpec(FlowerKind.TULIP, FlowerColor.YELLOW, FlowerSize.SMALL)),
                        PlacedFlower(Cell(0, 3), FlowerSpec(FlowerKind.SUNFLOWER, FlowerColor.YELLOW, FlowerSize.BIG)),
                        PlacedFlower(Cell(2, 2), FlowerSpec(FlowerKind.ROSE, FlowerColor.RED, FlowerSize.SMALL)),
                        PlacedFlower(Cell(1, 3), FlowerSpec(FlowerKind.SNOWDROP, FlowerColor.WHITE, FlowerSize.BIG)),
                    ),
                    FlowerRequest.TwoRules(FlowerColor.YELLOW, FlowerSize.SMALL, FlowerSpec(FlowerKind.TULIP, FlowerColor.YELLOW, FlowerSize.SMALL)),
                    "Get a yellow flower that is small!",
                )
            }
        }
    }

    private fun step(c: Cell, cmd: Cmd): Cell = when (cmd) {
        Cmd.UP -> Cell(c.row - 1, c.col)
        Cmd.DOWN -> Cell(c.row + 1, c.col)
        Cmd.LEFT -> Cell(c.row, c.col - 1)
        Cmd.RIGHT -> Cell(c.row, c.col + 1)
        else -> c
    }

    /**
     * Simulate a plan starting from [from] (usually [p.start], or Rory's current cell on Rung 6 Baskets).
     * [alreadySorted] holds flowers already sorted into baskets on Rung 6.
     */
    fun run(
        p: FlowerPuzzle,
        plan: List<Cmd>,
        from: Cell = p.start,
        alreadySorted: Set<Cell> = emptySet(),
        targetSize: FlowerSize? = null,
    ): FlowerOutcome {
        val trace = mutableListOf(from)
        val picked = mutableListOf<PlacedFlower>()
        val pickedCells = alreadySorted.toMutableSet()
        var pos = from

        for (cmd in plan) {
            val next = step(pos, cmd)
            if (next !in p.stones) {
                return FlowerOutcome.Stopped(trace, picked, FlowerStopWhy.OFF_PATH, bumped = next)
            }
            pos = next
            trace += pos

            val fl = p.flowerAt(pos)
            if (fl != null && pos !in pickedCells) {
                when (val req = p.request) {
                    is FlowerRequest.OneKind,
                    is FlowerRequest.ByColor,
                    is FlowerRequest.Pattern,
                    is FlowerRequest.TwoRules -> {
                        // Single-pick rungs: landing on a matching flower wins when it's the final step,
                        // OR if we pass through/land on a matching flower we pick it!
                        // Wait: what if Rory walks PAST a wrong flower on the way to the right flower?
                        // On a perimeter loop, you can always choose the other direction OR walk past:
                        // only the flower Rory STOPS on is picked for single-pick rungs!
                    }
                    is FlowerRequest.Count -> {
                        pickedCells += pos
                        picked += fl
                        if (picked.size >= req.target) {
                            return FlowerOutcome.Won(trace, picked)
                        }
                    }
                    is FlowerRequest.Order -> {
                        val expected = req.sequence[picked.size]
                        if (fl.spec.kind == expected.kind && fl.spec.color == expected.color) {
                            pickedCells += pos
                            picked += fl
                            if (picked.size >= req.sequence.size) {
                                return FlowerOutcome.Won(trace, picked)
                            }
                        } else if (req.sequence.any { it.kind == fl.spec.kind && it.color == fl.spec.color }) {
                            // Stepped on the second flower before the first!
                            return FlowerOutcome.Stopped(trace, picked, FlowerStopWhy.WRONG_ORDER)
                        }
                    }
                    is FlowerRequest.SortBaskets -> {
                        // Pick the flower we stop on (handled after loop) — or if we pass over an unpicked flower?
                        // Better: stop on a flower to pick it for the basket!
                    }
                }
            }
        }

        // End of plan evaluation
        return when (val req = p.request) {
            is FlowerRequest.OneKind,
            is FlowerRequest.ByColor,
            is FlowerRequest.Pattern,
            is FlowerRequest.TwoRules -> {
                val landed = p.flowerAt(pos)
                when {
                    landed != null && matchesSingle(req, landed.spec) ->
                        FlowerOutcome.Won(trace, listOf(landed))
                    landed != null ->
                        FlowerOutcome.Stopped(trace, emptyList(), FlowerStopWhy.WRONG_FLOWER)
                    else ->
                        FlowerOutcome.Stopped(trace, emptyList(), FlowerStopWhy.SHORT)
                }
            }
            is FlowerRequest.Count ->
                if (picked.size >= req.target) FlowerOutcome.Won(trace, picked)
                else FlowerOutcome.Stopped(trace, picked, FlowerStopWhy.SHORT)
            is FlowerRequest.Order ->
                if (picked.size >= req.sequence.size) FlowerOutcome.Won(trace, picked)
                else FlowerOutcome.Stopped(trace, picked, FlowerStopWhy.SHORT)
            is FlowerRequest.SortBaskets -> {
                val landed = p.flowerAt(pos)
                val want = targetSize ?: nextBasketTarget(p, alreadySorted)
                when {
                    landed == null || landed.cell in alreadySorted ->
                        FlowerOutcome.Stopped(trace, emptyList(), FlowerStopWhy.SHORT)
                    want == null || landed.spec.size == want -> {
                        if (alreadySorted.size + 1 >= p.flowers.size) FlowerOutcome.Won(trace, listOf(landed))
                        else FlowerOutcome.SortedIntoBasket(trace, listOf(landed), landed)
                    }
                    else ->
                        FlowerOutcome.Stopped(trace, emptyList(), FlowerStopWhy.WRONG_SIZE, wrongFlower = landed)
                }
            }
        }
    }

    /** BFS solver: finds a shortest winning plan (for Rung 6, a shortest plan to a flower matching [targetSize]). */
    fun solve(
        p: FlowerPuzzle,
        from: Cell = p.start,
        alreadySorted: Set<Cell> = emptySet(),
        targetSize: FlowerSize? = null,
    ): List<Cmd>? {
        val dirs = listOf(Cmd.UP, Cmd.DOWN, Cmd.LEFT, Cmd.RIGHT)
        data class State(val cell: Cell, val mask: Int)
        val startState = State(from, 0)
        val q = ArrayDeque<Pair<State, List<Cmd>>>()
        val seen = HashSet<State>()
        q.add(startState to emptyList())
        seen.add(startState)
        val maxLen = p.maxSlots
        while (q.isNotEmpty()) {
            val (st, path) = q.removeFirst()
            if (path.isNotEmpty()) {
                val out = run(p, path, from, alreadySorted, targetSize)
                if (out is FlowerOutcome.Won || out is FlowerOutcome.SortedIntoBasket) return path
            }
            if (path.size >= maxLen) continue
            for (d in dirs) {
                val next = step(st.cell, d)
                if (next !in p.stones) continue
                val idx = p.flowers.indexOfFirst { it.cell == next }
                var nm = st.mask
                if (idx >= 0) {
                    when (val req = p.request) {
                        is FlowerRequest.Count -> nm = nm or (1 shl idx)
                        is FlowerRequest.Order -> {
                            val pickedCount = st.mask.countOneBits()
                            if (pickedCount < req.sequence.size && (st.mask and (1 shl idx)) == 0) {
                                val exp = req.sequence[pickedCount]
                                val fl = p.flowers[idx].spec
                                if (fl.kind == exp.kind && fl.color == exp.color) nm = nm or (1 shl idx)
                                else if (req.sequence.any { it.kind == fl.kind && it.color == fl.color }) continue
                            }
                        }
                        else -> {}
                    }
                }
                val ns = State(next, nm)
                if (seen.add(ns)) q.add(ns to (path + d))
            }
        }
        return null
    }

    /** Same gentle real-attempt rule as Path Steps: 1-arrow exploratory taps don't count as misses. */
    fun isRealAttempt(p: FlowerPuzzle, plan: List<Cmd>, outcome: FlowerOutcome.Stopped): Boolean {
        if (plan.isEmpty()) return false
        if (outcome.why == FlowerStopWhy.SHORT) {
            val best = solve(p)?.size ?: 0
            if (plan.size < 2 && best >= 3) return false
        }
        return true
    }
}
