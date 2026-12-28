package com.zeronolidge.speechapp.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class LogicGamesTest {
    private val arrows = listOf(Cmd.UP, Cmd.DOWN, Cmd.LEFT, Cmd.RIGHT)

    @Test
    fun oddOneOutEveryVariantHasOneOddAndAWinningWalk() {
        for (rung in OddRung.entries) for (v in 0..3) {
            val p = OddOneOutPath.puzzle(rung, v)
            assertEquals(4, p.spots.size, "$rung v$v four things")
            assertTrue(p.start in p.stones)
            assertTrue(p.spots.all { it.cell in p.stones })
            assertTrue(p.spots.none { it.cell == p.start })
            // Exactly one differs: the other three share the majority look, or (group rung) are all animals.
            val others = p.spots.filterIndexed { i, _ -> i != p.oddIndex }.map { it.thing }
            if (rung == OddRung.GROUP) {
                assertTrue(others.all { it.shape == OddShape.SNAKE || it.shape == OddShape.FROG })
                assertTrue(p.odd.thing.shape == OddShape.APPLE || p.odd.thing.shape == OddShape.BERRIES)
            } else {
                assertEquals(1, others.toSet().size, "$rung v$v the three others look alike")
                assertTrue(p.odd.thing != others.first())
            }
            val plan = OddOneOutPath.solve(p)
            assertNotNull(plan, "$rung v$v solvable")
            assertTrue(OddOneOutPath.run(p, plan) is OddOutcome.Won)
            // Walking past the odd one and stopping elsewhere is not a win: only the end counts.
            for (s in p.spots.filter { it != p.odd }) {
                assertTrue(OddOneOutPath.run(p, OddOneOutPath.solve(p.copy(oddIndex = p.spots.indexOf(s)))!!) is OddOutcome.Stopped)
            }
        }
    }

    @Test
    fun oddOneOutVariantsDifferAndExploringIsNotAMiss() {
        for (rung in OddRung.entries) {
            val sigs = (0..3).map { OddOneOutPath.puzzle(rung, it).let { p -> "${p.start}|${p.spots}|${p.oddIndex}" } }.toSet()
            assertEquals(4, sigs.size, "$rung 4 variants")
        }
        val p = OddOneOutPath.puzzle(OddRung.COLOR, 0)
        val empty = OddOneOutPath.run(p, listOf(Cmd.RIGHT)) as OddOutcome.Stopped
        assertFalse(OddOneOutPath.isRealAttempt(p, listOf(Cmd.RIGHT), empty))
    }

    @Test
    fun signsEveryVariantIsSolvableAndObeysItsRules() {
        for (rung in SignsRung.entries) for (v in 0..3) {
            val p = SignsPath.puzzle(rung, v)
            assertTrue(p.start in p.stones, "$rung v$v start")
            assertTrue(p.ruleStones.all { it.cell in p.stones }, "$rung v$v rule stones on stones")
            val plan = SignsPath.solve(p)
            assertNotNull(plan, "$rung v$v solvable")
            assertTrue(SignsPath.run(p, plan) is SignsOutcome.Won, "$rung v$v solver plan wins")
            if (rung == SignsRung.YES_NO) {
                assertTrue(p.yes in p.stones && p.no in p.stones && p.asked in p.stones)
                val wrong = if (p.answerYes) p.no else p.yes
                assertNotNull(wrong)
            }
            if (rung == SignsRung.TWO_RULES) {
                val on = SignsPath.stonesOnSomeSolution(p)
                assertEquals(setOf(SignColor.BLUE, SignColor.RED), p.ruleStones.map { it.color }.toSet(), "$rung v$v blue and red")
                assertTrue(p.ruleStones.all { it.cell in on }, "$rung v$v a winning route crosses both colors")
            }
            if (rung == SignsRung.NOT) {
                val on = SignsPath.stonesOnSomeSolution(p)
                assertTrue(p.ruleStones.all { it.cell in on }, "$rung v$v route crosses yellow and blue")
                val blue = p.ruleStones.single { it.color == SignColor.BLUE }
                assertTrue(blue.free, "$rung v$v blue is free choice")
                assertEquals(null, SignsPath.ruleLeaving(p, blue.cell))
                val yellow = p.ruleStones.single { it.color == SignColor.YELLOW }
                assertNotNull(SignsPath.ruleLeaving(p, yellow.cell), "$rung v$v yellow follows the rule")
                assertEquals(1, p.rules.size, "no second rule")
            }
            if (rung == SignsRung.ONE_RULE) assertEquals(1, p.ruleStones.size)
        }
    }

    @Test
    fun signsBreakingARuleStopsAtThatStone() {
        val p = SignsPath.puzzle(SignsRung.ONE_RULE, 0) // blue, then up
        val out = SignsPath.run(p, listOf(Cmd.RIGHT, Cmd.DOWN))
        assertTrue(out is SignsOutcome.Stopped && out.why == SignsStopWhy.RULE, "got $out")
        assertEquals(Cell(1, 1), out.path.last())
    }

    @Test
    fun notRungBlueStoneAcceptsAnyNextArrow() {
        val p = SignsPath.puzzle(SignsRung.NOT, 0) // yellow (1,1) must go right; blue (1,2) free
        // right to yellow, right to blue, then up from blue is fine, and down too.
        for (a in listOf(Cmd.UP, Cmd.DOWN)) {
            val out = SignsPath.run(p, listOf(Cmd.RIGHT, Cmd.RIGHT, a))
            assertFalse(out is SignsOutcome.Stopped && out.why == SignsStopWhy.RULE, "blue free for $a: $out")
        }
        // yellow must go right: down from yellow breaks the rule.
        val bad = SignsPath.run(p, listOf(Cmd.RIGHT, Cmd.DOWN))
        assertTrue(bad is SignsOutcome.Stopped && bad.why == SignsStopWhy.RULE)
    }

    @Test
    fun signsVariantsDiffer() {
        for (rung in SignsRung.entries) {
            val sigs = (0..3).map { SignsPath.puzzle(rung, it).let { p -> "${p.start}|${p.stones}|${p.ruleStones}|${p.rules}|${p.goal}|${p.askedColor}|${p.yes}" } }.toSet()
            assertEquals(4, sigs.size, "$rung 4 variants")
        }
    }
}
