package com.zeronolidge.speechapp.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class FlowerPathTest {

    @Test
    fun allSevenRungsAndAllFourVariantsAreSolvable() {
        for (rung in FlowerRung.entries) {
            for (v in 0..3) {
                val p = FlowerPath.puzzle(rung, v)
                assertTrue(p.start in p.stones, "$rung v$v start must be on a stone")
                assertTrue(p.flowers.all { it.cell in p.stones }, "$rung v$v every flower must sit on a stone")
                assertEquals(p.flowers.map { it.cell }.toSet().size, p.flowers.size, "$rung v$v flowers must be on distinct stones")
                if (rung == FlowerRung.BASKETS) {
                    // Verify full alternating big/small target-basket sequence solves every flower and ends in Won
                    var from = p.start
                    val sorted = mutableSetOf<Cell>()
                    var lastSize: FlowerSize? = null
                    repeat(p.flowers.size) { stepIdx ->
                        val target = FlowerPath.nextBasketTarget(p, sorted, lastSize)
                        assertNotNull(target, "$rung v$v step $stepIdx target must not be null")
                        val plan = FlowerPath.solve(p, from, sorted, target)
                        assertNotNull(plan, "$rung v$v flower #${stepIdx + 1} ($target) must be reachable from $from")
                        val out = FlowerPath.run(p, plan, from, sorted, target)
                        if (stepIdx < p.flowers.size - 1) {
                            assertTrue(out is FlowerOutcome.SortedIntoBasket, "$rung v$v step $stepIdx expected SortedIntoBasket, got $out")
                            assertEquals(target, out.flower.spec.size)
                            sorted += out.flower.cell
                            from = out.flower.cell
                            lastSize = out.flower.spec.size
                        } else {
                            assertTrue(out is FlowerOutcome.Won, "$rung v$v final step expected Won, got $out")
                            assertEquals(target, out.picked.single().spec.size)
                            sorted += out.picked.single().cell
                        }
                    }
                    assertEquals(p.flowers.size, sorted.size)
                    assertEquals(null, FlowerPath.nextBasketTarget(p, sorted, lastSize))
                } else {
                    val plan = FlowerPath.solve(p)
                    assertNotNull(plan, "$rung v$v must have a winning BFS plan")
                    val out = FlowerPath.run(p, plan)
                    assertTrue(out is FlowerOutcome.Won, "$rung v$v BFS plan must win, got $out")
                }
            }
        }
    }

    @Test
    fun rightNumberOfCorrectAnswersPerRung() {
        for (v in 0..3) {
            assertEquals(1, FlowerPath.correctAnswerCount(FlowerPath.puzzle(FlowerRung.GET_ONE, v)), "GET_ONE v$v")
            assertEquals(2, FlowerPath.correctAnswerCount(FlowerPath.puzzle(FlowerRung.BY_COLOR, v)), "BY_COLOR v$v has 2 right answers")
            val cnt = FlowerPath.puzzle(FlowerRung.COUNT, v)
            val target = (cnt.request as FlowerRequest.Count).target
            assertTrue(target in 2..3 && cnt.flowers.size >= target + 1, "COUNT v$v has spare flowers")
            assertEquals(2, FlowerPath.correctAnswerCount(FlowerPath.puzzle(FlowerRung.ORDER, v)), "ORDER v$v")
            assertEquals(1, FlowerPath.correctAnswerCount(FlowerPath.puzzle(FlowerRung.PATTERN, v)), "PATTERN v$v")
            val bsk = FlowerPath.puzzle(FlowerRung.BASKETS, v)
            assertEquals(1, bsk.flowers.map { it.spec.kind }.toSet().size, "BASKETS v$v all flowers must share one type")
            assertEquals(1, bsk.flowers.map { it.spec.color }.toSet().size, "BASKETS v$v all flowers must share one color")
            assertTrue(bsk.flowers.any { it.spec.size == FlowerSize.BIG } && bsk.flowers.any { it.spec.size == FlowerSize.SMALL }, "BASKETS v$v has both big and small")
            assertEquals(1, FlowerPath.correctAnswerCount(FlowerPath.puzzle(FlowerRung.TWO_RULES, v)), "TWO_RULES v$v has exactly 1 match")
        }
    }

    @Test
    fun rungsVaryAcrossFourDistinctVariants() {
        for (rung in FlowerRung.entries) {
            val sigs = (0..3).map { v ->
                val p = FlowerPath.puzzle(rung, v)
                "${p.start}|${p.flowers}|${p.request}|${p.pale}"
            }.toSet()
            assertEquals(4, sigs.size, "$rung must have 4 distinct puzzle variants")
        }
    }

    @Test
    fun flowerBoardsNeverHaveDecorativeFlowersInScenery() {
        val forbidden = setOf(
            DecorKind.FLOWERS_BLUE,
            DecorKind.FLOWERS_WHITE,
            DecorKind.FLOWERS_PINK,
            DecorKind.DANDELION_PUFF,
        )
        for (rung in FlowerRung.entries) {
            for (v in 0..3) {
                val p = FlowerPath.puzzle(rung, v)
                val sc = PathScenery.forFlower(p.rows, p.cols, p.stones, rung.ordinal * 10 + v)
                assertTrue(sc.items.none { it.kind in forbidden }, "$rung v$v scenery must not contain decorative flowers")
                assertTrue(sc.items.none { it.kind == DecorKind.SNAKE }, "$rung v$v flower board must not contain a snake")
                assertTrue(sc.items.count { it.kind == DecorKind.BUTTERFLY } <= 1, "$rung v$v flower board must have at most 1 butterfly")
            }
        }
    }

    @Test
    fun snowdropAndAllFiveFlowersAppearAcrossGame() {
        val seen = FlowerRung.entries.flatMap { r -> (0..3).flatMap { v -> FlowerPath.puzzle(r, v).flowers.map { it.spec.kind } } }.toSet()
        assertEquals(FlowerKind.entries.toSet(), seen)
    }

    @Test
    fun gentlePacingAndRealAttemptOnFlowerPath() {
        val maxRung = FlowerRung.entries.lastIndex
        var prog = LadderProgress()
        repeat(3) { prog = prog.solved(true, maxRung = maxRung) }
        assertEquals(1, prog.rung)
        assertTrue(prog.passed(0))

        // Exploratory 1-arrow tap on a 3+ step puzzle is not a real miss
        val p = FlowerPath.puzzle(FlowerRung.GET_ONE, 0)
        val out = FlowerPath.run(p, listOf(Cmd.RIGHT)) as FlowerOutcome.Stopped
        assertFalse(FlowerPath.isRealAttempt(p, listOf(Cmd.RIGHT), out))
    }

    @Test
    fun rung6AnnouncesNextTargetAfterEverySort() {
        assertEquals("Now fill the big basket!", FlowerPath.nowFillBasketLine(FlowerSize.BIG))
        assertEquals("Now fill the small basket!", FlowerPath.nowFillBasketLine(FlowerSize.SMALL))
        assertEquals("Fill the big basket!", FlowerPath.fillBasketLine(FlowerSize.BIG))
        val p = FlowerPath.puzzle(FlowerRung.BASKETS, 0)
        // After sorting a big flower, the next target is small (switch) and gets announced.
        val big = p.flowers.first { it.spec.size == FlowerSize.BIG }
        assertEquals(FlowerSize.SMALL, FlowerPath.nextBasketTarget(p, setOf(big.cell), FlowerSize.BIG))
    }

    @Test
    fun rung6WrongSizeStopsWithWrongSizeAndLeavesFlowerPut() {
        val p = FlowerPath.puzzle(FlowerRung.BASKETS, 0) // BIG at (0,3),(2,1), SMALL at (2,0)
        // Target is BIG, but route ends on SMALL at (2,0)
        val planToSmall = listOf(Cmd.DOWN, Cmd.DOWN)
        val out = FlowerPath.run(p, planToSmall, from = p.start, alreadySorted = emptySet(), targetSize = FlowerSize.BIG)
        assertTrue(out is FlowerOutcome.Stopped, "Expected Stopped, got $out")
        assertEquals(FlowerStopWhy.WRONG_SIZE, out.why)
        assertEquals(FlowerSize.SMALL, out.wrongFlower?.spec?.size)
        assertTrue(out.picked.isEmpty(), "Wrong-size flower must not be picked")
        assertEquals(
            "That's a small daisy. Let's find a big one!",
            FlowerPath.wrongSizeLine(out.wrongFlower!!.spec.kind, out.wrongFlower!!.spec.size),
        )
    }

    @Test
    fun rung6PassingOverFlowerWithoutStoppingIsAllowed() {
        val p = FlowerPath.puzzle(FlowerRung.BASKETS, 0) // start (0,0), SMALL at (2,0), BIG at (2,1)
        // Walk DOWN, DOWN (passing over SMALL at (2,0)), RIGHT (ending on BIG at (2,1))
        val plan = listOf(Cmd.DOWN, Cmd.DOWN, Cmd.RIGHT)
        val out = FlowerPath.run(p, plan, from = p.start, alreadySorted = emptySet(), targetSize = FlowerSize.BIG)
        assertTrue(out is FlowerOutcome.SortedIntoBasket, "Passing over small flower to land on big must sort big, got $out")
        assertEquals(Cell(2, 1), out.flower.cell)
        assertEquals("A big daisy!", FlowerPath.sortedLine(out.flower.spec.kind, out.flower.spec.size))
    }

    @Test
    fun rung6SolveWorksFromEveryReachableState() {
        for (v in 0..3) {
            val p = FlowerPath.puzzle(FlowerRung.BASKETS, v)
            val n = p.flowers.size
            // Test every proper subset of alreadySorted flowers and every stone Rory could stand on
            for (mask in 0 until ((1 shl n) - 1)) {
                val sorted = p.flowers.indices.filter { (mask and (1 shl it)) != 0 }.map { p.flowers[it].cell }.toSet()
                val remSizes = p.flowers.filter { it.cell !in sorted }.map { it.spec.size }.toSet()
                val starts = listOf(p.start) + sorted.toList()
                for (from in starts) {
                    for (target in remSizes) {
                        val plan = FlowerPath.solve(p, from, sorted, target)
                        assertNotNull(plan, "BASKETS v$v must be solvable from $from with sorted=$sorted target=$target")
                        val out = FlowerPath.run(p, plan, from, sorted, target)
                        assertTrue(out is FlowerOutcome.SortedIntoBasket || out is FlowerOutcome.Won, "BASKETS v$v plan must succeed, got $out")
                    }
                }
            }
        }
    }
}
