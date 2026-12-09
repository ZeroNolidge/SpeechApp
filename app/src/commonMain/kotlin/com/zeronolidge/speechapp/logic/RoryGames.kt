package com.zeronolidge.speechapp.logic

import kotlin.math.abs
import kotlin.random.Random

/**
 * test67: the two robot games, redrawn so a toddler can tell them apart.
 * "Rory's Path": Rory hops stone to stone in a garden with four coloured arrows.
 * "Rory's Car": Rory drives a red toy car round a sandy town with GO and steering wheels; no
 * arrows anywhere in it. Both still run on [RobotSim] (Path = screen arrows, Car = relative).
 */
object RoryGames {
    const val PATH_TITLE = "Rory's Path"
    const val CAR_TITLE = "Rory's Car"
    /** Rory's Car opens once this many Path puzzles are solved. */
    const val CAR_UNLOCK = 3
    /** Path: pale off-path stones (wrong-way choices) from this many solved puzzles. */
    const val PATH_DECOYS_FROM = 3
    /** Car: the left steering wheel appears from this many solved Car puzzles. */
    const val CAR_LEFT_FROM = 3
    const val LOCKED_LINE = "Path first, then car!"

    fun carUnlocked(pathSolved: Int) = pathSolved >= CAR_UNLOCK

    /** What is drawn on a button or a plan-strip square. */
    enum class Icon(val isArrow: Boolean) {
        ARROW_UP(true), ARROW_DOWN(true), ARROW_LEFT(true), ARROW_RIGHT(true),
        /** A gray road square with a dashed centre line and a little red car front. */
        ROAD_GO(false),
        WHEEL_RIGHT(false), WHEEL_LEFT(false),
    }

    fun icon(cmd: Cmd): Icon = when (cmd) {
        Cmd.UP -> Icon.ARROW_UP
        Cmd.DOWN -> Icon.ARROW_DOWN
        Cmd.LEFT -> Icon.ARROW_LEFT
        Cmd.RIGHT -> Icon.ARROW_RIGHT
        Cmd.FORWARD -> Icon.ROAD_GO
        Cmd.TURN_RIGHT -> Icon.WHEEL_RIGHT
        Cmd.TURN_LEFT -> Icon.WHEEL_LEFT
    }

    /** What Rory says for a button: Path "Up!" "Down!" "Left!" "Right!"; Car only "Go!" and "Turn!". */
    fun line(cmd: Cmd): String = when (cmd) {
        Cmd.UP -> "Up!"
        Cmd.DOWN -> "Down!"
        Cmd.LEFT -> "Left!"
        Cmd.RIGHT -> "Right!"
        Cmd.FORWARD -> "Go!"
        Cmd.TURN_LEFT, Cmd.TURN_RIGHT -> "Turn!"
    }

    /** Path's four buttons, in their cross: up blue, down purple, left orange, right pink. */
    val pathButtons = listOf(Cmd.UP, Cmd.DOWN, Cmd.LEFT, Cmd.RIGHT)
    /** One fixed colour per button (ARGB): the footprint a hop leaves is the same colour. */
    fun color(cmd: Cmd): Long = when (cmd) {
        Cmd.UP -> 0xFF4F8FE8
        Cmd.DOWN -> 0xFF9B6AD8
        Cmd.LEFT -> 0xFFF28C28
        Cmd.RIGHT -> 0xFFEC5FA0
        Cmd.FORWARD -> 0xFF8C9399
        Cmd.TURN_RIGHT -> 0xFFF28C28
        Cmd.TURN_LEFT -> 0xFF4F8FE8
    }

    /** Car's buttons: GO and the right wheel; the left wheel too after a few puzzles. */
    fun carButtons(carSolved: Int): List<Cmd> =
        if (carSolved >= CAR_LEFT_FROM) listOf(Cmd.FORWARD, Cmd.TURN_LEFT, Cmd.TURN_RIGHT) else listOf(Cmd.FORWARD, Cmd.TURN_RIGHT)

    fun buttons(level: RobotLevel, carSolved: Int = CAR_LEFT_FROM): List<Cmd> =
        if (level.relative) carButtons(carSolved) else pathButtons

    // ------------------------------------------------------------ Rory's Path

    /** A garden: the stepping stones of the path (start to goal) and pale off-path stones. */
    data class PathBoard(val rows: Int, val cols: Int, val path: List<Cell>, val decoys: Set<Cell> = emptySet()) {
        val start get() = path.first()
        val goal get() = path.last()
        val stones: Set<Cell> get() = path.toSet() + decoys
        fun level(): RobotLevel {
            val all = (0 until rows).flatMap { r -> (0 until cols).map { c -> Cell(r, c) } }
            return RobotLevel(rows, cols, start, Dir.DOWN, goal, all.filter { it !in stones }.toSet())
        }
    }

    private fun c(r: Int, col: Int) = Cell(r, col)

    val pathBoards: List<PathBoard> = listOf(
        PathBoard(3, 3, listOf(c(1, 0), c(1, 1), c(1, 2))),
        PathBoard(3, 3, listOf(c(2, 1), c(1, 1), c(0, 1))),
        PathBoard(3, 3, listOf(c(0, 0), c(1, 0), c(2, 0), c(2, 1), c(2, 2))),
        PathBoard(3, 4, listOf(c(1, 0), c(1, 1), c(0, 1), c(0, 2), c(0, 3)), setOf(c(2, 1), c(1, 3))),
        PathBoard(4, 4, listOf(c(0, 0), c(0, 1), c(1, 1), c(2, 1), c(2, 2), c(3, 2)), setOf(c(0, 2), c(1, 0), c(2, 3))),
        PathBoard(4, 5, listOf(c(3, 0), c(2, 0), c(2, 1), c(2, 2), c(1, 2), c(1, 3), c(1, 4)), setOf(c(3, 1), c(0, 2), c(3, 3))),
    )

    /** The board for the next Path puzzle, after [solved] are done. */
    fun pathBoard(solved: Int, rnd: Random = Random.Default): PathBoard =
        pathBoards.getOrNull(solved) ?: randomPath(rnd, decoys = solved >= PATH_DECOYS_FROM)

    /** True when the path is the only shortest way and every stone is a single step apart. */
    fun valid(b: PathBoard): Boolean {
        val stepsOk = b.path.zipWithNext().all { (a, n) -> abs(a.row - n.row) + abs(a.col - n.col) == 1 }
        return stepsOk && b.path.distinct().size == b.path.size && RobotSim.shortestArrowPath(b.level()) == b.path.size - 1
    }

    fun randomPath(rnd: Random, decoys: Boolean, rows: Int = 4, cols: Int = 5): PathBoard {
        while (true) {
            var cur = Cell(rnd.nextInt(rows), rnd.nextInt(cols))
            val path = mutableListOf(cur)
            val len = rnd.nextInt(4, 8)
            var stuck = false
            while (path.size < len) {
                val opts = Dir.entries.map { cur.step(it) }.filter {
                    it.row in 0 until rows && it.col in 0 until cols && it !in path &&
                        // No touching an earlier stone (other than the one we came from): one clear way.
                        Dir.entries.map { d -> it.step(d) }.none { n -> n in path && n != cur }
                }
                if (opts.isEmpty()) { stuck = true; break }
                cur = opts[rnd.nextInt(opts.size)]
                path += cur
            }
            if (stuck) continue
            val ds = mutableSetOf<Cell>()
            if (decoys) {
                val cand = path.flatMap { p -> Dir.entries.map { p.step(it) } }
                    .filter { it.row in 0 until rows && it.col in 0 until cols && it !in path }.distinct().shuffled(rnd)
                for (d in cand) {
                    if (ds.size >= rnd.nextInt(2, 4)) break
                    val b = PathBoard(rows, cols, path, ds + d)
                    if (valid(b)) ds += d
                }
            }
            val b = PathBoard(rows, cols, path, ds)
            if (valid(b) && (!decoys || ds.isNotEmpty())) return b
        }
    }

    // ------------------------------------------------------------ Rory's Car

    /** A town: the road squares (everything else is sand, houses and trees). */
    data class CarBoard(val rows: Int, val cols: Int, val start: Cell, val facing: Dir, val goal: Cell, val roads: Set<Cell>) {
        fun level(): RobotLevel {
            val all = (0 until rows).flatMap { r -> (0 until cols).map { c -> Cell(r, c) } }
            return RobotLevel(rows, cols, start, facing, goal, all.filter { it !in roads }.toSet(), relative = true)
        }
    }

    val carBoards: List<CarBoard> = listOf(
        // GO + the right wheel only.
        CarBoard(3, 3, c(1, 0), Dir.RIGHT, c(1, 2), setOf(c(1, 0), c(1, 1), c(1, 2))),
        CarBoard(3, 3, c(2, 0), Dir.UP, c(0, 2), setOf(c(2, 0), c(1, 0), c(0, 0), c(0, 1), c(0, 2))),
        CarBoard(3, 3, c(0, 0), Dir.RIGHT, c(2, 2), setOf(c(0, 0), c(0, 1), c(0, 2), c(1, 2), c(2, 2))),
        // With the left wheel.
        CarBoard(3, 3, c(2, 0), Dir.RIGHT, c(0, 2), setOf(c(2, 0), c(2, 1), c(2, 2), c(1, 2), c(0, 2))),
        CarBoard(4, 4, c(3, 0), Dir.UP, c(0, 3), setOf(c(3, 0), c(2, 0), c(2, 1), c(2, 2), c(1, 2), c(0, 2), c(0, 3))),
        CarBoard(4, 4, c(0, 0), Dir.DOWN, c(3, 3), setOf(c(0, 0), c(1, 0), c(2, 0), c(2, 1), c(3, 1), c(3, 2), c(3, 3))),
    )

    fun carBoard(solved: Int, rnd: Random = Random.Default): CarBoard =
        carBoards.getOrNull(solved) ?: randomCar(rnd)

    fun randomCar(rnd: Random, rows: Int = 4, cols: Int = 4): CarBoard {
        while (true) {
            val p = randomPath(rnd, decoys = false, rows, cols)
            val first = p.path[1]
            val facing = Dir.entries.first { p.start.step(it) == first }
            val b = CarBoard(rows, cols, p.start, facing, p.goal, p.path.toSet())
            if (RobotSim.solve(b.level(), cmds = carButtons(CAR_LEFT_FROM)) != null) return b
        }
    }
}
