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

    /** All rule-obeying walks (revisits allowed) of up to [limit] arrows, as plans. */
    private fun ruleObeyingPlans(p: SignsPuzzle, limit: Int = 8): List<List<Cmd>> {
        val out = mutableListOf<List<Cmd>>()
        fun walk(pos: Cell, plan: List<Cmd>) {
            if (plan.isNotEmpty()) out += plan
            if (plan.size >= limit) return
            val rule = SignsPath.ruleLeaving(p, pos)
            for (a in arrows) {
                if (rule != null && rule.arrow != a) continue
                val to = pos.step(PathLadder.dir(a))
                if (to in p.stones) walk(to, plan + a)
            }
        }
        walk(p.start, emptyList())
        return out
    }

    @Test
    fun signsRungsThreeAndFourEveryWinVisitsBothSignStones() {
        for (rung in listOf(SignsRung.TWO_RULES, SignsRung.NOT)) for (v in 0..3) {
            val p = SignsPath.puzzle(rung, v)
            var wins = 0
            var goalWithoutBoth = 0
            for (plan in ruleObeyingPlans(p)) {
                val o = SignsPath.run(p, plan)
                if (o is SignsOutcome.Won) {
                    wins++
                    assertTrue(p.ruleStones.all { it.cell in o.path }, "$rung v$v win $plan skipped a sign stone")
                }
                if (o is SignsOutcome.Stopped && o.why == SignsStopWhy.MISSED_SIGNS) {
                    goalWithoutBoth++
                    assertEquals(p.goal, o.path.last())
                }
                // Reaching the goal is never a win unless both sign stones were visited.
                if (plan.isNotEmpty() && o.path.last() == p.goal && p.ruleStones.any { it.cell !in o.path }) {
                    assertFalse(o is SignsOutcome.Won, "$rung v$v")
                }
            }
            assertTrue(wins > 0, "$rung v$v has winning routes")
            val solved = SignsPath.solve(p)
            assertNotNull(solved)
            assertTrue(SignsPath.run(p, solved) is SignsOutcome.Won, "$rung v$v solver plan wins")
            println("SIGNS $rung v$v wins=$wins goalWithoutBoth=$goalWithoutBoth")
        }
    }

    @Test
    fun oddOneOutBoardsHaveNoButterfliesOrObjectScenery() {
        for (rung in OddRung.entries) for (v in 0..3) {
            val p = OddOneOutPath.puzzle(rung, v)
            val sc = PathScenery.forOdd(p.rows, p.cols, p.stones, 400 + rung.ordinal * 10 + p.variant)
            assertEquals(0, sc.items.count { it.kind == DecorKind.BUTTERFLY }, "$rung v$v butterflies")
            assertTrue(sc.items.all { it.kind == DecorKind.CLOVER || it.kind == DecorKind.FERN }, "$rung v$v only clover and ferns: ${sc.items.map { it.kind }}")
        }
    }

    @Test
    fun signsYesNoHasBothYesAndNoBoards() {
        val yesBoards = (0..3).map { SignsPath.puzzle(SignsRung.YES_NO, it) }
        assertTrue(yesBoards.any { it.answerYes }, "YES_NO has yes boards")
        assertTrue(yesBoards.any { !it.answerYes }, "YES_NO has no boards")
        for (p in yesBoards) {
            assertEquals(p.askedColor == SignColor.BLUE, p.answerYes, "v${p.variant} answerYes matches blue check")
            assertTrue(p.spoken.contains("Is this stone blue?"), "v${p.variant} asks about blue")
        }
    }

    @Test
    fun signsRuleIntrosStateGoalAndUseConcreteFirstPersonOnEveryBoard() {
        for (rung in listOf(SignsRung.ONE_RULE, SignsRung.TWO_RULES, SignsRung.NOT)) {
            for (v in 0..7) {
                val p = SignsPath.puzzle(rung, v)
                val expected = p.rules.joinToString(" ") { SignsPath.ruleLine(it) } + " Get me to the flower!"
                assertEquals(expected, p.spoken, "$rung v$v")
                assertTrue(p.spoken.startsWith("When I'm "), p.spoken)
                assertFalse(p.spoken.contains("Rory"), p.spoken)
                for (rule in p.rules) {
                    val line = SignsPath.ruleLine(rule)
                    assertTrue(line.contains(SignsPath.colorWord(rule.color)), line)
                    assertTrue(line.endsWith("I go " + SignsPath.word(rule.arrow) + " next!"), line)
                    if (rule.negated) {
                        assertTrue(line.startsWith("When I'm on the yellow stone, that's NOT " + SignsPath.colorWord(rule.color) + ", so I go "), line)
                        assertFalse(p.spoken.contains("When I'm NOT on"), p.spoken)
                    }
                }
            }
            val demo = SignsPath.demoLine(rung)
            assertNotNull(demo, "$rung has demo line")
            assertTrue(demo.startsWith("Watch me!"), demo)
            assertTrue(demo.contains("When I'm "), demo)
            assertFalse(demo.contains("Rory") || demo.contains(" he "), demo)
            assertNotNull(SignsPath.solve(SignsPath.puzzle(rung, 0)), "$rung v0 has demo plan")
        }
        assertEquals("Watch me! This means NOT blue. When I'm on the yellow stone, that's NOT blue, so I go right! Blue stones, you pick my next step!", SignsPath.demoLine(SignsRung.NOT))
        assertEquals("Your turn! Get me to the flower!", SignsPath.DEMO_HANDOFF)
        assertEquals("It's blue, so the rule doesn't count. You pick my next step!", SignsPath.freeLine(SignColor.BLUE))
        assertEquals("I need to step on the blue stone and the red stone!", SignsPath.MISSED_BLUE_RED_LINE)
        assertEquals("I need to step on the blue stone and the yellow stone!", SignsPath.MISSED_BLUE_YELLOW_LINE)
        assertEquals("I need flowers for my baskets! Fill the glowing basket.", FlowerPath.BASKETS_INTRO)
        assertEquals("I need a few more steps!", FlowerPath.SHORT_LINE)
        assertEquals("I need a few more steps!", SignsPath.SHORT_LINE)
    }

    @Test
    fun signsMissedStonesLineNamesBoardColors() {
        for (v in 0..3) {
            val p2 = SignsPath.puzzle(SignsRung.TWO_RULES, v)
            val l2 = SignsPath.missedSignsLine(p2)
            assertTrue(l2.contains("blue") && l2.contains("red"), "TWO_RULES v$v names blue and red: $l2")
            val p4 = SignsPath.puzzle(SignsRung.NOT, v)
            val l4 = SignsPath.missedSignsLine(p4)
            assertTrue(l4.contains("blue") && l4.contains("yellow"), "NOT v$v names blue and yellow: $l4")
        }
    }

    @Test
    fun oddOneOutLinesIncludeWalkMe() {
        assertEquals("Which one doesn't belong? Walk me to it!", OddOneOutPath.INTRO)
        assertEquals("Look again! Which one doesn't belong? Walk me to it!", OddOneOutPath.WRONG_LINE)
    }

    @Test
    fun signsVariantsDiffer() {
        for (rung in SignsRung.entries) {
            val sigs = (0..3).map { SignsPath.puzzle(rung, it).let { p -> "${p.start}|${p.stones}|${p.ruleStones}|${p.rules}|${p.goal}|${p.askedColor}|${p.yes}" } }.toSet()
            assertEquals(4, sigs.size, "$rung 4 variants")
        }
    }
}
