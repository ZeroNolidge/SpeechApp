package com.zeronolidge.speechapp.logic

import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PathSceneryTest {
    private fun boards(): List<Triple<String, Scenery, Pair<LadderPuzzle?, RobotLevel?>>> = emptyList()

    @Test
    fun sceneryNeverOverlapsStonesOrItems() {
        var checked = 0
        for (rung in PathRung.entries) for (n in 0 until 4) {
            val p = PathLadder.puzzle(rung, n)
            val sc = PathScenery.forLadder(p)
            for (it in sc.items) {
                val clear = PathScenery.clearance(it.x, it.y, p.rows, p.cols, p.stones, p.choices)
                assertTrue(clear >= it.radius - 1e-3f, "$rung/$n ${it.kind} at ${it.x},${it.y} r=${it.radius} clear=$clear")
                // Only the sleeping snake may grow past the usual size, up to about 0.6 of a stone.
                val cap = if (it.kind == DecorKind.SNAKE) PathScenery.SNAKE_MAX_RADIUS else PathScenery.MAX_RADIUS
                assertTrue(it.radius <= cap + 1e-4f, "$rung/$n ${it.kind} r=${it.radius}")
                checked++
            }
            for (i in sc.items.indices) for (j in i + 1 until sc.items.size) {
                val a = sc.items[i]; val b = sc.items[j]
                assertTrue(hypot(a.x - b.x, a.y - b.y) >= a.radius + b.radius, "$rung/$n items overlap")
            }
        }
        for (b in RoryGames.pathBoards) {
            val level = b.level()
            val sc = PathScenery.forPath(level, emptySet())
            val stones = (0 until level.rows).flatMap { r -> (0 until level.cols).map { c -> Cell(r, c) } }.filter { level.open(it) }.toSet()
            for (it in sc.items) {
                val clear = PathScenery.clearance(it.x, it.y, level.rows, level.cols, stones, emptyList())
                assertTrue(clear >= it.radius - 1e-3f, "path ${it.kind} clear=$clear r=${it.radius}")
                checked++
            }
        }
        assertTrue(checked > 0)
    }

    @Test
    fun sceneryIsStableForASeedAndVariesBetweenPuzzles() {
        for (rung in PathRung.entries) {
            val p = PathLadder.puzzle(rung, 0)
            assertEquals(PathScenery.forLadder(p), PathScenery.forLadder(p))
            assertEquals(PathScenery.forLadder(p), PathScenery.forLadder(p.copy()))
        }
        val layouts = PathRung.entries.flatMap { r -> (0 until 2).map { n -> PathScenery.forLadder(PathLadder.puzzle(r, n)).items.map { it.x to it.y } } }
        assertTrue(layouts.toSet().size >= layouts.size - 2, "puzzles should get different scenery")
    }

    @Test
    fun lightGrassPatchesStayClearOfEveryStoneSolidOrPale() {
        var light = 0
        var paleBoards = 0
        fun check(name: String, sc: Scenery, stones: Set<Cell>) {
            for (p in sc.patches.filter { it.light }) {
                light++
                assertTrue(PathScenery.lightPatchClearOfStones(p, stones), "$name light patch at ${p.x},${p.y} rx=${p.rx} is under or next to a stone")
                // Independent check: sample the patch (with its faded edge) and every stone (with its margin).
                val rx = p.rx * PathScenery.PATCH_FADE
                val ry = p.ry * PathScenery.PATCH_FADE
                for (s in stones) {
                    val cx = s.col + 0.5f; val cy = s.row + 0.5f
                    for (i in 0..20) for (j in 0..20) {
                        val u = i / 10f - 1f; val v = j / 10f - 1f
                        if (u * u + v * v > 1f) continue
                        val x = p.x + rx * u; val y = p.y + ry * v
                        val dx = (x - cx) / (0.435f + PathScenery.LIGHT_PATCH_MARGIN)
                        val dy = (y - cy) / (0.345f + PathScenery.LIGHT_PATCH_MARGIN)
                        assertTrue(dx * dx + dy * dy > 1f, "$name light patch reaches stone $s")
                    }
                }
            }
        }
        for (rung in PathRung.entries) for (n in 0 until 6) {
            val p = PathLadder.puzzle(rung, n)
            if (p.pale.isNotEmpty()) paleBoards++
            check("$rung/$n", PathScenery.forLadder(p), p.stones + p.pale)
        }
        for (b in RoryGames.pathBoards) {
            val level = b.level()
            val open = (0 until level.rows).flatMap { r -> (0 until level.cols).map { c -> Cell(r, c) } }.filter { level.open(it) }.toSet()
            if (b.decoys.isNotEmpty()) paleBoards++
            check("path", PathScenery.forPath(level, b.decoys), open + b.decoys)
        }
        assertTrue(light > 0, "no light patches placed at all")
        assertTrue(paleBoards > 0, "no boards with pale stones were checked")
    }

    @Test
    fun boardsGetFourToNineExtras() {
        for (rung in PathRung.entries) for (n in 0 until 2) {
            val count = PathScenery.forLadder(PathLadder.puzzle(rung, n)).items.size
            assertTrue(count in 4..9, "$rung/$n has $count extras")
        }
    }
}

class PathScenerySnakeTest {
    private fun boards(): List<Scenery> {
        val out = mutableListOf<Scenery>()
        for (rung in PathRung.entries) for (n in 0 until 6) out += PathScenery.forLadder(PathLadder.puzzle(rung, n))
        for (b in RoryGames.pathBoards) out += PathScenery.forPath(b.level(), b.decoys)
        return out
    }

    @Test
    fun butterflyIsBackAndSnakeIsTheOnlyOtherAnimal() {
        assertEquals(
            setOf("CLOVER", "FLOWERS_BLUE", "FLOWERS_WHITE", "FLOWERS_PINK", "FERN", "DANDELION_PUFF", "BUTTERFLY", "SNAKE"),
            DecorKind.entries.map { it.name }.toSet(),
        )
    }

    @Test
    fun atMostOneSleepingSnakeAndOnAboutOneBoardInThree() {
        val all = boards()
        for (sc in all) assertTrue(sc.items.count { it.kind == DecorKind.SNAKE } <= 1, "more than one snake on a board")
        val withSnake = all.count { sc -> sc.items.any { it.kind == DecorKind.SNAKE } }
        val share = withSnake.toFloat() / all.size
        assertTrue(share in 0.15f..0.5f, "snake on $withSnake of ${all.size} boards")
    }

    @Test
    fun snakeKeepsTheSamePlacementRules() {
        for (rung in PathRung.entries) for (n in 0 until 6) {
            val p = PathLadder.puzzle(rung, n)
            for (it in PathScenery.forLadder(p).items.filter { it.kind == DecorKind.SNAKE }) {
                val clear = PathScenery.clearance(it.x, it.y, p.rows, p.cols, p.stones, p.choices)
                assertTrue(clear >= it.radius - 1e-3f, "$rung/$n snake clear=$clear r=${it.radius}")
            }
        }
    }
}
