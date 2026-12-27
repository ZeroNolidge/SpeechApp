package com.zeronolidge.speechapp.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PathLadderTest {
    private fun puzzle(r: PathRung, n: Int = 0) = PathLadder.puzzle(r, n)

    @Test
    fun everyPuzzleIsSolvableAndShortestMatchesWalk() {
        for (r in PathRung.entries) for (n in 0..3) {
            val p = puzzle(r, n)
            val s = PathLadder.solve(p)
            assertTrue(s != null, "$r $n solvable")
            val o = PathLadder.run(p, s!!)
            assertTrue(o is LadderOutcome.Won, "$r $n solver plan wins: $o")
            // No shorter plan exists: every plan one hop shorter fails.
            assertEquals(s.size, (o as LadderOutcome.Won).path.size - 1)
        }
    }

    @Test
    fun berryMustComeFirst() {
        val p = puzzle(PathRung.BERRY)
        // Right, right, down, down reaches the cookie without the berry.
        val o = PathLadder.run(p, listOf(Cmd.RIGHT, Cmd.RIGHT, Cmd.DOWN, Cmd.DOWN))
        assertTrue(o is LadderOutcome.Stopped && o.why == StopWhy.NO_BERRY, "$o")
        val good = PathLadder.run(p, listOf(Cmd.RIGHT, Cmd.DOWN, Cmd.RIGHT, Cmd.DOWN))
        assertTrue(good is LadderOutcome.Won, "$good")
        assertEquals(4, PathLadder.solve(p)!!.size)
    }

    @Test
    fun twoWaysShortestIsShortAndLongStillWins() {
        val p = puzzle(PathRung.TWO_WAYS)
        assertEquals(3, PathLadder.solve(p)!!.size)
        val short = PathLadder.run(p, listOf(Cmd.RIGHT, Cmd.RIGHT, Cmd.RIGHT))
        assertTrue(short is LadderOutcome.Won && short.shortest)
        val long = PathLadder.run(p, listOf(Cmd.DOWN, Cmd.DOWN, Cmd.RIGHT, Cmd.RIGHT, Cmd.RIGHT, Cmd.UP, Cmd.UP))
        assertTrue(long is LadderOutcome.Won && !long.shortest, "$long")
        assertEquals("Six steps!", PathLadder.countLine(6))
        assertEquals("One step!", PathLadder.countLine(1))
    }

    @Test
    fun fixPlanHasOneWrongArrowAndFixedPlanWins() {
        for (n in 0..1) {
            val p = puzzle(PathRung.FIX, n)
            val o = PathLadder.run(p, p.prefill)
            assertTrue(o is LadderOutcome.Stopped, "prefilled plan stops: $o")
            assertTrue(o.path.last() != p.goal, "stops beside the cookie")
            val fixed = p.prefill.toMutableList()
            val good = PathLadder.solve(p)!!
            fixed[p.wrongIndex] = good[p.wrongIndex]
            assertTrue(PathLadder.run(p, fixed) is LadderOutcome.Won, "fixed $n")
            assertEquals(1, p.prefill.indices.count { p.prefill[it] != good.getOrNull(it) })
        }
        assertEquals(Cmd.DOWN, PathLadder.cycle(Cmd.RIGHT))
        assertEquals(Cmd.RIGHT, PathLadder.cycle(Cmd.UP))
    }

    @Test
    fun boxBudgetFitsShortestOnly() {
        val p = puzzle(PathRung.BOXES)
        assertEquals(PathLadder.solve(p)!!.size, p.boxes)
        val long = PathLadder.puzzle(PathRung.BOXES, 1)
        assertTrue(long.boxes < 6, "long way of 6 doesn't fit in ${long.boxes}")
    }

    @Test
    fun gateNeedsKey() {
        val p = puzzle(PathRung.KEY_GATE)
        val through = PathLadder.run(p, listOf(Cmd.RIGHT, Cmd.RIGHT))
        assertTrue(through is LadderOutcome.Stopped && through.why == StopWhy.LOCKED_GATE, "$through")
        val withKey = PathLadder.run(p, listOf(Cmd.RIGHT, Cmd.DOWN, Cmd.UP, Cmd.RIGHT, Cmd.RIGHT))
        assertTrue(withKey is LadderOutcome.Won, "$withKey")
        val around = PathLadder.run(p, listOf(Cmd.RIGHT, Cmd.DOWN, Cmd.RIGHT, Cmd.RIGHT, Cmd.UP))
        assertTrue(around is LadderOutcome.Won, "around: $around")
    }

    @Test
    fun landingGuess() {
        val p = puzzle(PathRung.LAND)
        val end = PathLadder.endOf(p, p.prefill)
        assertTrue(end in p.choices)
        assertEquals(3, p.choices.size)
        assertTrue(PathLadder.run(p, p.prefill, end) is LadderOutcome.Won)
        val wrong = p.choices.first { it != end }
        val o = PathLadder.run(p, p.prefill, wrong)
        assertTrue(o is LadderOutcome.Stopped && o.why == StopWhy.WRONG_LANDING, "$o")
    }

    @Test
    fun repeatMergeAndExpand() {
        val plan = listOf(Cmd.RIGHT, Cmd.RIGHT, Cmd.RIGHT, Cmd.DOWN, Cmd.DOWN, Cmd.LEFT)
        val m = PathLadder.merge(plan)
        assertEquals(listOf(Cmd.RIGHT to 3, Cmd.DOWN to 2, Cmd.LEFT to 1), m)
        assertEquals(plan, PathLadder.expand(m))
        // Delete removes one hop from the last box: x3 -> x2.
        val afterDelete = PathLadder.merge(plan.dropLast(1) + emptyList())
        assertEquals(plan.dropLast(1), PathLadder.expand(afterDelete))
        val two = plan.dropLast(1).dropLast(1)
        assertEquals(Cmd.DOWN to 1, PathLadder.merge(two).last())
    }

    @Test
    fun planThenGoLightsUpWithOneArrow() {
        assertFalse(PathLadder.goReady(0))
        assertTrue(PathLadder.goReady(1), "one arrow is enough, even if the plan is not complete")
        assertTrue(PathLadder.goReady(2))
    }

    @Test
    fun repeatMergeSaysTimes() {
        assertEquals("Two times!", PathLadder.timesLine(2))
        assertEquals("Three times!", PathLadder.timesLine(3))
        assertEquals(null, PathLadder.timesLine(1))
    }

    @Test
    fun landingRungLinesDoNotMentionCookie() {
        assertFalse(PathLadder.LAND_LINE.contains("cookie"))
        assertFalse(PathLadder.LANDED.contains("cookie"))
    }

    @Test
    fun adaptiveUpAndDown() {
        var s = LadderProgress()
        s = s.solved(true).solved(true)
        assertEquals(0, s.rung)
        assertTrue(s.passed(0))
        s = s.solved(true)
        assertEquals(1, s.rung)
        assertTrue(s.passed(0))
        // Gentler drop-back: takes 3 misses in a row to drop a rung.
        s = s.missed()
        assertEquals(1, s.rung)
        s = s.missed()
        assertEquals(1, s.rung)
        s = s.missed()
        assertEquals(0, s.rung)
        s = s.missed().missed().missed()
        assertEquals(0, s.rung, "never below the first rung")
        var top = LadderProgress(7)
        top = top.solved(true).solved(true).solved(true)
        assertEquals(7, top.rung, "never above the last rung")
        // A long-way win is not easy: it doesn't move up, and preserves any in-progress easy streak.
        var l = LadderProgress(1, easy = 2).solved(false)
        assertEquals(1, l.rung)
        assertEquals(2, l.easy)
        assertTrue(l.passed(1))
        // A single miss doesn't wipe an in-progress streak; a second miss steps it back by at most 1.
        var m = LadderProgress(1, easy = 2).missed()
        assertEquals(2, m.easy)
        assertEquals(1, m.misses)
        m = m.missed()
        assertEquals(1, m.easy)
        assertEquals(2, m.misses)
        // Picking a rung jumps straight there, sets the floor so auto-drop never goes below it, and keeps passed checks.
        var picked = s.pick(3)
        assertEquals(3, picked.rung)
        assertEquals(3, picked.floor)
        assertTrue(picked.passed(0))
        picked = picked.missed().missed().missed()
        assertEquals(3, picked.rung, "never drops below the picked rung")
    }

    @Test
    fun plainExploratoryGoIsNotARealMiss() {
        val berry = puzzle(PathRung.BERRY, 0)
        // Single-arrow exploratory tap on a 4-step puzzle is not a real miss.
        val shortPlan = listOf(Cmd.RIGHT)
        val shortOut = PathLadder.run(berry, shortPlan) as LadderOutcome.Stopped
        assertFalse(PathLadder.isRealAttempt(berry, shortPlan, shortOut))
        // Multi-step short attempt or hitting the cookie without berry IS a real attempt.
        val twoSteps = listOf(Cmd.RIGHT, Cmd.DOWN)
        val twoOut = PathLadder.run(berry, twoSteps) as LadderOutcome.Stopped
        assertTrue(PathLadder.isRealAttempt(berry, twoSteps, twoOut))
        val noBerry = listOf(Cmd.RIGHT, Cmd.RIGHT, Cmd.DOWN, Cmd.DOWN)
        val noBerryOut = PathLadder.run(berry, noBerry) as LadderOutcome.Stopped
        assertTrue(PathLadder.isRealAttempt(berry, noBerry, noBerryOut))
        // Fix it: tapping Go without changing the prefilled broken plan is not a miss.
        val fix = puzzle(PathRung.FIX, 0)
        val unchanged = PathLadder.run(fix, fix.prefill) as LadderOutcome.Stopped
        assertFalse(PathLadder.isRealAttempt(fix, fix.prefill, unchanged))
    }

    @Test
    fun eachRungHasFourDistinctVariants() {
        for (r in PathRung.entries) {
            val boards = (0..3).map { puzzle(r, it) }.toSet()
            assertEquals(4, boards.size, "$r should have 4 distinct boards, got ${boards.size}")
        }
    }
}
