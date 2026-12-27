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
                    // Verify every flower can be reached and sorted sequentially
                    var from = p.start
                    val sorted = mutableSetOf<Cell>()
                    repeat(p.flowers.size) {
                        val plan = FlowerPath.solve(p, from, sorted)
                        assertNotNull(plan, "$rung v$v flower #${sorted.size + 1} must be reachable from $from")
                        val out = FlowerPath.run(p, plan, from, sorted)
                        assertTrue(out is FlowerOutcome.PickedForBasket, "$rung v$v expected PickedForBasket")
                        sorted += out.flower.cell
                        from = out.flower.cell
                    }
                    assertEquals(p.flowers.size, sorted.size)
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
}
