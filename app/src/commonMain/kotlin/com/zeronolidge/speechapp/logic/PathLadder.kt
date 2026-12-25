package com.zeronolidge.speechapp.logic

/**
 * t70: Rory's Path logic ladder, eight rungs, easiest first:
 * 1 berry first, 2 two ways, 3 fix Rory's plan, 4 plan then Go, 5 box budget,
 * 6 key before gate, 7 where will Rory land, 8 repeat stone.
 * Every route comes from a breadth-first search, so "shortest" is always right.
 */
enum class PathRung(val title: String) {
    BERRY("Berry first"),
    TWO_WAYS("Two ways"),
    FIX("Fix it"),
    PLAN_GO("Plan, then Go"),
    BOXES("Box budget"),
    KEY_GATE("Key before gate"),
    LAND("Where will Rory land?"),
    REPEAT("Repeat stone"),
}

data class LadderPuzzle(
    val rung: PathRung,
    val rows: Int,
    val cols: Int,
    val start: Cell,
    val goal: Cell,
    val stones: Set<Cell>,
    /** Pale stones: the long way round (two ways, box budget). */
    val pale: Set<Cell> = emptySet(),
    val berry: Cell? = null,
    val key: Cell? = null,
    val gate: Cell? = null,
    /** Fix it / where will Rory land: the plan already in the strip. */
    val prefill: List<Cmd> = emptyList(),
    /** Fix it: which prefilled arrow is wrong. */
    val wrongIndex: Int = -1,
    /** Box budget: how many boxes the strip shows. */
    val boxes: Int = 10,
    /** Where will Rory land: the ringed stones to choose from. */
    val choices: List<Cell> = emptyList(),
) {
    fun inside(c: Cell) = c.row in 0 until rows && c.col in 0 until cols
}

/** What happened when Rory followed a plan. */
sealed interface LadderOutcome {
    /** Reached the cookie (with the berry / key if the rung needs it). */
    data class Won(val path: List<Cell>, val shortest: Boolean) : LadderOutcome
    /** Stopped calmly: bumped, reached the cookie without the berry, met the locked gate, or stopped short. */
    data class Stopped(val path: List<Cell>, val why: StopWhy, val atStep: Int) : LadderOutcome
}

enum class StopWhy { BUMP, NO_BERRY, LOCKED_GATE, SHORT, WRONG_LANDING }

object PathLadder {
    val arrows = listOf(Cmd.UP, Cmd.DOWN, Cmd.LEFT, Cmd.RIGHT)

    fun dir(cmd: Cmd): Dir = when (cmd) {
        Cmd.UP -> Dir.UP
        Cmd.DOWN -> Dir.DOWN
        Cmd.LEFT -> Dir.LEFT
        else -> Dir.RIGHT
    }

    fun cmd(d: Dir): Cmd = when (d) {
        Dir.UP -> Cmd.UP
        Dir.DOWN -> Cmd.DOWN
        Dir.LEFT -> Cmd.LEFT
        Dir.RIGHT -> Cmd.RIGHT
    }

    private data class Node(val pos: Cell, val berry: Boolean, val key: Boolean)

    /**
     * Shortest plan from the start to the cookie, obeying the rung: the berry must be picked up
     * before the cookie, and the gate only opens once the key is carried. Breadth first.
     */
    fun solve(p: LadderPuzzle, from: Cell = p.start, berry: Boolean = false, key: Boolean = false): List<Cmd>? {
        val startNode = Node(from, berry || from == p.berry, key || from == p.key)
        val prev = HashMap<Node, Pair<Node, Cmd>?>()
        prev[startNode] = null
        var frontier = listOf(startNode)
        fun done(n: Node) = n.pos == p.goal && (p.berry == null || n.berry)
        while (frontier.isNotEmpty()) {
            val next = mutableListOf<Node>()
            for (n in frontier) {
                if (done(n)) {
                    val out = mutableListOf<Cmd>()
                    var k: Node? = n
                    while (k != null) {
                        val pr = prev[k] ?: break
                        out += pr.second
                        k = pr.first
                    }
                    return out.reversed()
                }
                for (c in arrows) {
                    val to = n.pos.step(dir(c))
                    if (to !in p.stones) continue
                    if (to == p.gate && !n.key) continue
                    val nn = Node(to, n.berry || to == p.berry, n.key || to == p.key)
                    if (nn !in prev) {
                        prev[nn] = n to c
                        next += nn
                    }
                }
            }
            frontier = next
        }
        return null
    }

    /** Shortest number of hops from [a] to [b] over the stones (gate open), or null. */
    fun distance(p: LadderPuzzle, a: Cell, b: Cell): Int? {
        val seen = mutableSetOf(a)
        var frontier = listOf(a)
        var d = 0
        while (frontier.isNotEmpty()) {
            if (b in frontier) return d
            d++
            frontier = frontier.flatMap { c -> Dir.entries.map { c.step(it) } }.filter { it in p.stones && seen.add(it) }
        }
        return null
    }

    /** Follows [plan] hop by hop and says how it ends. [path] holds the start and every stone landed on. */
    fun run(p: LadderPuzzle, plan: List<Cmd>, guess: Cell? = null): LadderOutcome {
        val path = mutableListOf(p.start)
        var pos = p.start
        var berry = pos == p.berry
        var key = pos == p.key
        for ((i, c) in plan.withIndex()) {
            val to = pos.step(dir(c))
            if (to !in p.stones) return LadderOutcome.Stopped(path, StopWhy.BUMP, i)
            if (to == p.gate && !key) return LadderOutcome.Stopped(path, StopWhy.LOCKED_GATE, i)
            pos = to
            path += pos
            if (pos == p.berry) berry = true
            if (pos == p.key) key = true
            if (pos == p.goal) {
                if (p.berry != null && !berry) return LadderOutcome.Stopped(path, StopWhy.NO_BERRY, i)
                if (p.rung == PathRung.LAND && guess != null && guess != pos) return LadderOutcome.Stopped(path, StopWhy.WRONG_LANDING, i)
                val best = solve(p)?.size ?: plan.size
                return LadderOutcome.Won(path, plan.size <= best)
            }
        }
        if (p.rung == PathRung.LAND && guess != null && guess != pos) return LadderOutcome.Stopped(path, StopWhy.WRONG_LANDING, plan.size)
        return LadderOutcome.Stopped(path, StopWhy.SHORT, plan.size)
    }

    /** Repeat stone: runs of the same arrow become one box (arrow, count). */
    fun merge(plan: List<Cmd>): List<Pair<Cmd, Int>> {
        val out = mutableListOf<Pair<Cmd, Int>>()
        for (c in plan) {
            val last = out.lastOrNull()
            if (last != null && last.first == c) out[out.size - 1] = c to last.second + 1
            else out += c to 1
        }
        return out
    }

    fun expand(boxes: List<Pair<Cmd, Int>>): List<Cmd> = boxes.flatMap { (c, n) -> List(n) { c } }

    private fun c(r: Int, col: Int) = Cell(r, col)
    private fun all(rows: Int, cols: Int) = (0 until rows).flatMap { r -> (0 until cols).map { c(r, it) } }.toSet()

    /** The puzzle for [rung]; [n] picks a variant so later visits aren't identical. */
    fun puzzle(rung: PathRung, n: Int = 0): LadderPuzzle {
        val v = ((n % 2) + 2) % 2
        return when (rung) {
            PathRung.BERRY -> if (v == 0) LadderPuzzle(
                rung, 3, 3, c(0, 0), c(2, 2), all(3, 3), berry = c(1, 1),
            ) else LadderPuzzle(
                rung, 3, 4, c(2, 0), c(0, 3), all(3, 4), berry = c(1, 2),
            )
            PathRung.TWO_WAYS -> if (v == 0) LadderPuzzle(
                rung, 3, 4, c(0, 0), c(0, 3),
                stones = setOf(c(0, 0), c(0, 1), c(0, 2), c(0, 3), c(1, 0), c(1, 3), c(2, 0), c(2, 1), c(2, 2), c(2, 3)),
                pale = setOf(c(1, 0), c(1, 3), c(2, 0), c(2, 1), c(2, 2), c(2, 3)),
            ) else LadderPuzzle(
                rung, 3, 3, c(0, 0), c(0, 2),
                stones = all(3, 3),
                pale = setOf(c(1, 0), c(1, 1), c(1, 2), c(2, 0), c(2, 1), c(2, 2)),
            )
            PathRung.FIX -> {
                val base = LadderPuzzle(rung, 3, 3, c(0, 0), c(2, 2), all(3, 3))
                val good = solve(base)!!
                // One wrong arrow near the end: swap it for a turn that ends beside the cookie.
                val idx = if (v == 0) good.size - 1 else 1
                fun endOfPlan(plan: List<Cmd>) = run(base, plan).let { o -> when (o) { is LadderOutcome.Won -> o.path.last(); is LadderOutcome.Stopped -> o.path.last() } }
                fun beside(e: Cell) = e != base.goal && kotlin.math.abs(e.row - base.goal.row) + kotlin.math.abs(e.col - base.goal.col) == 1
                // Prefer a wrong arrow that leaves Rory right beside the cookie.
                val wrong = arrows.firstOrNull { w -> w != good[idx] && beside(endOfPlan(good.toMutableList().also { it[idx] = w })) }
                    ?: arrows.first { w ->
                        w != good[idx] && run(base, good.toMutableList().also { it[idx] = w }).let { o ->
                            o is LadderOutcome.Stopped && o.path.last() != base.goal
                        }
                    }
                base.copy(prefill = good.toMutableList().also { it[idx] = wrong }, wrongIndex = idx)
            }
            PathRung.PLAN_GO -> if (v == 0) LadderPuzzle(
                rung, 3, 3, c(0, 0), c(2, 2), setOf(c(0, 0), c(0, 1), c(1, 1), c(2, 1), c(2, 2)),
            ) else LadderPuzzle(
                rung, 3, 3, c(2, 0), c(0, 2), all(3, 3),
            )
            PathRung.BOXES -> {
                val b = if (v == 0) LadderPuzzle(
                    rung, 3, 4, c(0, 0), c(1, 3),
                    stones = setOf(c(0, 0), c(0, 1), c(0, 2), c(1, 2), c(1, 3), c(1, 0), c(2, 0), c(2, 1), c(2, 2), c(2, 3), c(2, 3)),
                    pale = setOf(c(1, 0), c(2, 0), c(2, 1), c(2, 2), c(2, 3)),
                ) else LadderPuzzle(
                    rung, 3, 4, c(0, 0), c(0, 3),
                    stones = setOf(c(0, 0), c(0, 1), c(0, 2), c(0, 3), c(1, 0), c(1, 3), c(2, 0), c(2, 1), c(2, 2), c(2, 3)),
                    pale = setOf(c(1, 0), c(1, 3), c(2, 0), c(2, 1), c(2, 2), c(2, 3)),
                )
                // Grow slowly: later visits get one spare box.
                b.copy(boxes = solve(b)!!.size + if (n >= 2) 1 else 0)
            }
            PathRung.KEY_GATE -> if (v == 0) LadderPuzzle(
                rung, 2, 4, c(0, 0), c(0, 3), all(2, 4) - c(1, 0) - c(1, 3), key = c(1, 1), gate = c(0, 2),
            ).let { it.copy(stones = it.stones + c(1, 2) + c(1, 3)) } else LadderPuzzle(
                rung, 3, 4, c(0, 0), c(0, 3), all(3, 4), key = c(2, 1), gate = c(0, 2),
            )
            PathRung.LAND -> {
                val b = if (v == 0) LadderPuzzle(rung, 3, 3, c(0, 0), c(2, 1), all(3, 3), prefill = listOf(Cmd.RIGHT, Cmd.DOWN, Cmd.DOWN))
                else LadderPuzzle(rung, 3, 4, c(2, 0), c(1, 3), all(3, 4), prefill = listOf(Cmd.RIGHT, Cmd.RIGHT, Cmd.UP))
                val end = endOf(b, b.prefill)
                val others = b.stones.filter { it != end && it != b.start }.sortedBy { distance(b, end, it) ?: 99 }.take(2)
                b.copy(choices = (listOf(end) + others).sortedWith(compareBy({ it.row }, { it.col })))
            }
            PathRung.REPEAT -> if (v == 0) LadderPuzzle(
                rung, 3, 4, c(0, 0), c(1, 3), setOf(c(0, 0), c(0, 1), c(0, 2), c(0, 3), c(1, 3)),
            ) else LadderPuzzle(
                rung, 3, 4, c(2, 0), c(0, 2), setOf(c(2, 0), c(2, 1), c(2, 2), c(1, 2), c(0, 2)),
            )
        }
    }

    fun endOf(p: LadderPuzzle, plan: List<Cmd>): Cell {
        var pos = p.start
        for (c in plan) {
            val to = pos.step(dir(c))
            if (to in p.stones) pos = to
        }
        return pos
    }

    /** Fix it: the next arrow when he taps a plan arrow (right, down, left, up, ...). */
    fun cycle(c: Cmd): Cmd {
        val order = listOf(Cmd.RIGHT, Cmd.DOWN, Cmd.LEFT, Cmd.UP)
        return order[(order.indexOf(c) + 1) % order.size]
    }

    /** Lines Rory says. Every one is recorded in marin. */
    fun countLine(steps: Int): String = if (steps == 1) "One step!" else "${numberWord(steps).replaceFirstChar { it.uppercase() }} steps!"

    private fun numberWord(n: Int) = listOf("zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten").getOrElse(n) { "$n" }

    const val BERRY_LINE = "Grab the berry on the way to the cookie!"
    const val NEED_BERRY = "I need the berry first!"
    const val TWO_WAYS_LINE = "There are two ways to the cookie!"
    const val SHORTEST = "Shortest way!"
    const val SHORTER = "Can you find a shorter way?"
    const val FIX_LINE = "My plan has a mistake. Can you fix it?"
    const val PLANNED = "You planned it!"
    const val PLAN_GO_LINE = "Fill in every arrow first, then tap Go!"
    const val BOXES_LINE = "Only a few boxes. Pick the way that fits!"
    const val NO_ROOM = "No more boxes!"
    const val KEY_LINE = "Get the key first. The gate opens when I carry it!"
    const val LOCKED = "The gate is locked. I need the key!"
    const val LAND_LINE = "Where will I land? Tap the stone, then tap Go!"
    const val LANDED = "That's where I landed!"
    const val REPEAT_LINE = "Tap an arrow twice to make it x2!"
    const val TWO_TIMES = "Two times!"
    const val THREE_TIMES = "Three times!"

    /** Go is ready as soon as the plan has at least one arrow (plan, then Go included). */
    fun goReady(planSize: Int): Boolean = planSize >= 1

    /** Repeat stone: what Rory says when the same arrow merges into a box of [count]. */
    fun timesLine(count: Int): String? = when (count) {
        2 -> TWO_TIMES
        3 -> THREE_TIMES
        else -> null
    }

    fun intro(r: PathRung): String = when (r) {
        PathRung.BERRY -> BERRY_LINE
        PathRung.TWO_WAYS -> TWO_WAYS_LINE
        PathRung.FIX -> FIX_LINE
        PathRung.PLAN_GO -> PLAN_GO_LINE
        PathRung.BOXES -> BOXES_LINE
        PathRung.KEY_GATE -> KEY_LINE
        PathRung.LAND -> LAND_LINE
        PathRung.REPEAT -> REPEAT_LINE
    }
}

/** Adaptive ladder: up a rung after 3 easy solves in a row, quietly back after 2 misses in a row. */
data class LadderProgress(val rung: Int = 0, val easy: Int = 0, val misses: Int = 0) {
    fun solved(wasEasy: Boolean): LadderProgress {
        if (!wasEasy) return copy(easy = 0, misses = 0)
        val e = easy + 1
        return if (e >= 3 && rung < PathRung.entries.size - 1) LadderProgress(rung + 1, 0, 0)
        else copy(easy = if (e >= 3) 0 else e, misses = 0)
    }

    fun missed(): LadderProgress {
        val m = misses + 1
        return if (m >= 2 && rung > 0) LadderProgress(rung - 1, 0, 0)
        else copy(misses = if (m >= 2) 0 else m, easy = 0)
    }
}
