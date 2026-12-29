package com.zeronolidge.speechapp.logic

/**
 * Odd One Out (logic game A): four things sit on stones, and Nathan walks Rory to the one that
 * doesn't belong. Only the stone where the route ends counts, so walking past a thing never picks it.
 * Rungs (Aida): 1 color, 2 kind, 3 size or number, 4 category (animals vs food).
 */
enum class OddRung(val title: String) {
    COLOR("Color"),
    KIND("Kind"),
    SIZE("Size or number"),
    GROUP("Group"),
}

enum class OddShape { TULIP, DAISY, SUNFLOWER, SNAKE, FROG, APPLE, BERRIES, STAR }

enum class OddTint { RED, BLUE, YELLOW, PINK, GREEN, PURPLE, ORANGE, WHITE }

/** One thing on a stone. [count] > 1 draws that many small copies (the number rungs). */
data class OddThing(
    val shape: OddShape,
    val tint: OddTint,
    val size: FlowerSize = FlowerSize.NORMAL,
    val count: Int = 1,
)

data class OddSpot(val cell: Cell, val thing: OddThing)

data class OddPuzzle(
    val rung: OddRung,
    val variant: Int,
    val rows: Int,
    val cols: Int,
    val stones: Set<Cell>,
    val start: Cell,
    val spots: List<OddSpot>,
    /** Index into [spots] of the one that doesn't belong. */
    val oddIndex: Int,
    /** What Rory says on a correct pick: the reason. */
    val why: String,
    val spoken: String,
) {
    val odd: OddSpot get() = spots[oddIndex]
    fun spotAt(c: Cell): OddSpot? = spots.firstOrNull { it.cell == c }
}

enum class OddStopWhy { WRONG_ONE, NO_THING, BUMP }

sealed interface OddOutcome {
    val path: List<Cell>
    data class Won(override val path: List<Cell>) : OddOutcome
    data class Stopped(override val path: List<Cell>, val why: OddStopWhy) : OddOutcome
}

object OddOneOutPath {
    const val TITLE = "Rory's Odd One Out"
    const val SPOKEN_TITLE = "Rory's Odd One Out!"
    const val INTRO = "Which one doesn't belong? Walk Rory to it!"
    const val WRONG_LINE = "Look again! Which one doesn't belong? Walk Rory to it!"
    const val NO_THING_LINE = "Walk Rory to one of the pictures!"

    val WIN_LINES = listOf("You planned it!", "You thought it through!", "You checked your plan!")

    val arrows = listOf(Cmd.UP, Cmd.DOWN, Cmd.LEFT, Cmd.RIGHT)

    private fun dir(cmd: Cmd) = PathLadder.dir(cmd)
    private fun c(r: Int, col: Int) = Cell(r, col)

    /** Follows [plan]; only the stone where Rory stops is judged. */
    fun run(p: OddPuzzle, plan: List<Cmd>): OddOutcome {
        val path = mutableListOf(p.start)
        var pos = p.start
        for (cmd in plan) {
            val to = pos.step(dir(cmd))
            if (to !in p.stones) return OddOutcome.Stopped(path, OddStopWhy.BUMP)
            pos = to
            path += pos
        }
        val spot = p.spotAt(pos)
        return when {
            spot == null -> OddOutcome.Stopped(path, OddStopWhy.NO_THING)
            spot == p.odd -> OddOutcome.Won(path)
            else -> OddOutcome.Stopped(path, OddStopWhy.WRONG_ONE)
        }
    }

    /** Shortest plan that ends on the odd one (breadth first). */
    fun solve(p: OddPuzzle): List<Cmd>? {
        val prev = HashMap<Cell, Pair<Cell, Cmd>?>()
        prev[p.start] = null
        var frontier = listOf(p.start)
        while (frontier.isNotEmpty()) {
            val next = mutableListOf<Cell>()
            for (n in frontier) {
                if (n == p.odd.cell) {
                    val out = mutableListOf<Cmd>()
                    var k: Cell? = n
                    while (k != null) {
                        val pr = prev[k] ?: break
                        out += pr.second
                        k = pr.first
                    }
                    return out.reversed()
                }
                for (a in arrows) {
                    val to = n.step(dir(a))
                    if (to in p.stones && to !in prev) {
                        prev[to] = n to a
                        next += to
                    }
                }
            }
            frontier = next
        }
        return null
    }

    /**
     * Real misses: stopping on one of the three that belong. Stopping on an empty stone, or a
     * bump after a single exploratory arrow, is not a miss.
     */
    fun isRealAttempt(p: OddPuzzle, plan: List<Cmd>, outcome: OddOutcome.Stopped): Boolean {
        if (plan.isEmpty()) return false
        if (outcome.why == OddStopWhy.NO_THING) return false
        if (outcome.why == OddStopWhy.BUMP && plan.size < 2) return false
        return true
    }

    // Board: 3 rows x 4 cols, a ring of stones around the middle row, Rory on the left.
    private val ring = setOf(c(1, 0), c(0, 1), c(0, 2), c(0, 3), c(1, 1), c(1, 2), c(1, 3), c(2, 1), c(2, 2), c(2, 3))
    private val corners = listOf(c(0, 1), c(0, 3), c(2, 3), c(2, 1))

    private fun t(shape: OddShape, tint: OddTint, size: FlowerSize = FlowerSize.NORMAL, count: Int = 1) = OddThing(shape, tint, size, count)

    private class Spec(val same: OddThing, val odd: OddThing, val why: String)

    private fun spec(rung: OddRung, v: Int): Spec = when (rung) {
        OddRung.COLOR -> when (v) {
            0 -> Spec(t(OddShape.TULIP, OddTint.RED), t(OddShape.TULIP, OddTint.BLUE), "It's not red!")
            1 -> Spec(t(OddShape.DAISY, OddTint.PINK), t(OddShape.DAISY, OddTint.YELLOW), "It's not pink!")
            2 -> Spec(t(OddShape.SNAKE, OddTint.GREEN), t(OddShape.SNAKE, OddTint.PURPLE), "It's not green!")
            else -> Spec(t(OddShape.STAR, OddTint.YELLOW), t(OddShape.STAR, OddTint.BLUE), "It's not yellow!")
        }
        OddRung.KIND -> when (v) {
            0 -> Spec(t(OddShape.SNAKE, OddTint.GREEN), t(OddShape.DAISY, OddTint.WHITE), "It's not a snake!")
            1 -> Spec(t(OddShape.TULIP, OddTint.RED), t(OddShape.SNAKE, OddTint.GREEN), "It's not a flower!")
            2 -> Spec(t(OddShape.FROG, OddTint.GREEN), t(OddShape.STAR, OddTint.YELLOW), "It's not a frog!")
            else -> Spec(t(OddShape.SUNFLOWER, OddTint.YELLOW), t(OddShape.APPLE, OddTint.RED), "It's not a flower!")
        }
        OddRung.SIZE -> when (v) {
            0 -> Spec(t(OddShape.SUNFLOWER, OddTint.YELLOW, FlowerSize.BIG), t(OddShape.SUNFLOWER, OddTint.YELLOW, FlowerSize.SMALL), "It's the small one!")
            1 -> Spec(t(OddShape.SNAKE, OddTint.GREEN, FlowerSize.SMALL), t(OddShape.SNAKE, OddTint.GREEN, FlowerSize.BIG), "It's the big one!")
            2 -> Spec(t(OddShape.BERRIES, OddTint.PURPLE, count = 2), t(OddShape.BERRIES, OddTint.PURPLE, count = 3), "This one has three!")
            else -> Spec(t(OddShape.APPLE, OddTint.RED, count = 3), t(OddShape.APPLE, OddTint.RED, count = 1), "This one has one!")
        }
        OddRung.GROUP -> when (v) {
            0 -> Spec(t(OddShape.FROG, OddTint.GREEN), t(OddShape.APPLE, OddTint.RED), "It's not an animal!")
            1 -> Spec(t(OddShape.SNAKE, OddTint.GREEN), t(OddShape.BERRIES, OddTint.PURPLE, count = 3), "It's not an animal!")
            2 -> Spec(t(OddShape.FROG, OddTint.GREEN), t(OddShape.BERRIES, OddTint.RED, count = 3), "You can eat it!")
            else -> Spec(t(OddShape.SNAKE, OddTint.GREEN), t(OddShape.APPLE, OddTint.RED), "You can eat it!")
        }
    }

    /** Group rung mixes two animals, so the three animals don't all look the same. */
    private fun groupSame(v: Int, i: Int, oddAt: Int, s: Spec): OddThing {
        if (s.same.shape == OddShape.FROG && i == (oddAt + 2) % 4) return t(OddShape.SNAKE, OddTint.GREEN)
        if (s.same.shape == OddShape.SNAKE && i == (oddAt + 2) % 4) return t(OddShape.FROG, OddTint.GREEN)
        return s.same
    }

    fun puzzle(rung: OddRung, n: Int = 0): OddPuzzle {
        val v = ((n % 4) + 4) % 4
        val s = spec(rung, v)
        // The odd one moves around the four corners from variant to variant.
        val oddAt = (v + rung.ordinal) % 4
        val spots = corners.mapIndexed { i, cell ->
            OddSpot(cell, if (i == oddAt) s.odd else if (rung == OddRung.GROUP) groupSame(v, i, oddAt, s) else s.same)
        }
        // Start on the left middle; variant 3 starts Rory on the bottom-left stone instead.
        val start = c(1, 0)
        val stones = if (v == 3) ring + c(2, 0) else ring
        val st = if (v == 3) c(2, 0) else start
        return OddPuzzle(rung, v, 3, 4, stones, st, spots, oddAt, s.why, INTRO)
    }
}
