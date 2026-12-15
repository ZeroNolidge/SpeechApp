package com.zeronolidge.speechapp.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** test64: Titan Slither's lanes, bonks, word bursts and missed-question returns. */
class TitanTest {
    private fun run(vararg items: Titan.Item, end: Float = 5f, lane: Int = 1) = TitanRun(items.toList(), end, lane)

    private fun TitanRun.go(ms: Long, step: Long = 16): List<TitanRun.Event> {
        val out = mutableListOf<TitanRun.Event>()
        var t = 0L
        while (t < ms) { out += step(step); t += step }
        return out
    }

    // ---------------- lanes

    @Test fun threeLanesTapOnly() {
        val r = run()
        assertTrue(r.tapLane(0)); assertEquals(0, r.lane)
        assertTrue(r.tapLane(2)); assertEquals(2, r.lane)
        assertFalse(r.tapLane(3)); assertFalse(r.tapLane(-1))
        assertEquals(2, r.lane)
    }

    @Test fun headGlidesToTheTappedLane() {
        val r = run()
        r.tapLane(0)
        r.step(100)
        assertTrue(r.laneY < 1f && r.laneY > 0f, "part way after 100 ms: ${r.laneY}")
        r.go(Titan.GLIDE_MS.toLong() + 50)
        assertEquals(0f, r.laneY)
        // Two lanes in one tap: a straight glide, about twice as long.
        r.tapLane(2)
        r.go(Titan.GLIDE_MS.toLong())
        assertTrue(r.laneY in 0.9f..1.1f, "half way: ${r.laneY}")
        r.go(Titan.GLIDE_MS.toLong() + 50)
        assertEquals(2f, r.laneY)
    }

    @Test fun laneGlideEasesInAndOut() {
        val r = run()
        r.tapLane(2) // one lane, 600 ms
        r.step(50)
        val early = r.laneY
        val linear = 1f + 50f / Titan.GLIDE_MS
        assertTrue(early < linear, "eases in: $early vs linear $linear")
        assertTrue(early > 1f)
        r.go(Titan.GLIDE_MS.toLong() + 50)
        assertEquals(2f, r.laneY)
        assertEquals(1f, Titan.easeInOut(1f))
        assertEquals(0f, Titan.easeInOut(0f))
        assertEquals(0.5f, Titan.easeInOut(0.5f), 0.0001f)
        // Midway in time is halfway in distance (smoothstep is symmetric).
        assertTrue(Titan.easeInOut(0.2f) < 0.2f)
        assertTrue(Titan.easeInOut(0.8f) > 0.8f)
    }

    @Test fun noTurtleItemsOnTheCourse() {
        for (b in Titan.beatWords.indices) {
            assertTrue(Titan.course(b).none { it.kind.name == "TURTLE" })
        }
    }

    @Test fun laneCountsOnlyOnceMostlyThere() {
        val r = run()
        r.tapLane(2)
        r.go((Titan.GLIDE_MS / 2f).toLong())
        assertNull(r.laneNow())
        r.go(Titan.GLIDE_MS.toLong() + 50)
        assertEquals(2, r.laneNow())
    }

    @Test fun lanesAreAThirdOfTheScreenEach() {
        // The screen's tap bands (TitanArt.laneAt) are exact thirds: each at least 1/3 tall.
        for (h in listOf(844f, 820f, 740f)) {
            val band = h / Titan.LANES
            assertTrue(band >= h / 3f - 0.01f)
        }
    }

    // ---------------- obstacles

    @Test fun bonkWobblesAndRestartsFromTheSameSpot() {
        val log = Titan.Item(1, Titan.Kind.LOG, 1, 1f)
        val r = run(log)
        val ev = r.go(8000)
        val bonk = ev.filterIsInstance<TitanRun.Event.Bonk>().first()
        assertEquals(1, bonk.bonks)
        assertTrue(r.dist < 1f, "back before the log: ${r.dist}")
        assertTrue(r.dist >= 1f - Titan.RESTART_BACK - 0.01f)
    }

    @Test fun obstacleSinksAsideAfterTwoBonks() {
        val log = Titan.Item(1, Titan.Kind.VINE, 1, 1f)
        val r = run(log, end = 2f)
        val ev = r.go(30000)
        val bonks = ev.filterIsInstance<TitanRun.Event.Bonk>()
        assertEquals(2, bonks.size)
        assertEquals(1, ev.filterIsInstance<TitanRun.Event.Sunk>().size)
        assertTrue(1 in r.sunk)
        assertTrue(ev.last() is TitanRun.Event.Done, "the run always gets through")
    }

    @Test fun otherLaneSlidesPast() {
        val r = run(Titan.Item(1, Titan.Kind.LILY, 1, 1f), end = 2f)
        r.tapLane(0)
        val ev = r.go(15000)
        assertTrue(ev.none { it is TitanRun.Event.Bonk })
        assertTrue(ev.last() is TitanRun.Event.Done)
    }

    @Test fun obstacleStaysAHeadWidthAheadOfTheHead() {
        val log = Titan.Item(1, Titan.Kind.LOG, 1, 1f)
        val r = run(log, end = 2f)
        var closest = 99f
        var t = 0L
        while (r.phase != TitanRun.Phase.DONE && t < 20000) {
            r.step(16); t += 16
            if (1 !in r.sunk) closest = minOf(closest, log.at - r.dist)
            if (r.wobbleLeft > 0) break
        }
        // At the first bonk, the log's centre is still at least HIT_HALF + HEAD_CLEAR ahead.
        assertTrue(closest >= Titan.HIT_HALF + Titan.HEAD_CLEAR - 0.02f, "closest $closest")
        assertTrue(r.dist <= log.at - Titan.HIT_HALF - Titan.HEAD_CLEAR + 0.02f)
    }

    // ---------------- word fish and bursts

    @Test fun fishWaitsForOneTapThenCardThenBurst() {
        val r = run(Titan.Item(1, Titan.Kind.FISH, 2, 1f, word = 0), end = 3f)
        val ev = r.go(10000)
        assertTrue(ev.any { it is TitanRun.Event.FishWaiting })
        assertEquals(TitanRun.Phase.FISH, r.phase)
        val d = r.dist
        r.go(3000)
        assertEquals(d, r.dist, "the river waits for the tap")
        assertNull(r.tapCard(), "no card before the fish is caught")
        assertNotNull(r.tapFish())
        assertEquals(0, r.cardWord)
        assertEquals(0f, r.speed)
        assertNull(r.tapFish(), "one tap catches it")
        assertEquals(TitanRun.WordStage.APPROACH, r.wordStage)
        assertNull(r.tapCard(), "a tap before Your turn is not a try")
        r.setWordStage(TitanRun.WordStage.TURN)
        val burst = r.tapCard()
        assertTrue(burst is TitanRun.Event.Burst && burst.word == 0)
        assertEquals(Titan.SPEED * Titan.BURST, r.speed)
        r.go(Titan.BURST_MS + 50)
        assertEquals(Titan.SPEED, r.speed)
    }

    @Test fun noTryMovesOnWithNoPenalty() {
        val r = run(Titan.Item(1, Titan.Kind.FISH, 2, 1f, word = 0), end = 3f)
        r.go(10000)
        r.tapFish()
        assertEquals(TitanRun.Phase.CARD, r.phase)
        val d = r.dist
        assertNotNull(r.passOn())
        assertEquals(TitanRun.Phase.RUN, r.phase)
        assertEquals(d, r.dist)
        assertEquals(0L, r.burstLeft)
        assertEquals(Titan.SPEED, r.speed)
    }

    @Test fun burstIsNotGradedAndOnlyOncePerCard() {
        val r = run(Titan.Item(1, Titan.Kind.FISH, 0, 0.5f, word = 3), end = 3f)
        r.go(5000)
        r.tapFish()
        r.setWordStage(TitanRun.WordStage.TURN)
        assertNotNull(r.tapCard())
        assertNull(r.tapCard())
    }

    @Test fun bonkEndsABurst() {
        val r = run(Titan.Item(1, Titan.Kind.FISH, 1, 0.5f, word = 0), Titan.Item(2, Titan.Kind.LOG, 1, 1.2f), end = 3f)
        r.go(5000)
        r.tapFish(); r.setWordStage(TitanRun.WordStage.TURN); r.tapCard()
        val ev = r.go(3000)
        assertTrue(ev.any { it is TitanRun.Event.Bonk })
        assertEquals(0L, r.burstLeft)
    }

    @Test fun wordsInStoryOrderWithMouthShapes() {
        // test67: the old seven keep their indexes (the screenshot hooks use them).
        assertEquals(listOf("big", "tail", "fish", "sss", "swim", "snake", "swamp"), Titan.words.take(7).map { it.text })
        assertEquals((0..6).toList(), Titan.beatWords.flatten())
        val m = Titan.words.associate { it.text to it.mouth }
        assertEquals("s", m["swim"]); assertEquals("s", m["snake"]); assertEquals("s", m["swamp"]); assertEquals("s", m["sss"])
        assertEquals("f", m["fish"]); assertEquals("b", m["big"]); assertEquals("t", m["tail"])
        Titan.words.forEach { assertNotNull(SkillTree.byId(it.node), it.node) }
        assertEquals(SkillBranch.TALKING, SkillTree.byId("talk:sh")!!.branch)
        assertEquals(3, Titan.words.first { it.text == "fish" }.level, "fish practises sh at the end")
        assertNotNull(SkillTree.byId("story:titan"))
    }

    @Test fun everyCourseCanBeFinishedAndCatchesItsWords() {
        for (b in Titan.beatWords.indices) {
            val r = TitanRun(Titan.course(b), Titan.courseEnd(b))
            val seen = mutableListOf<Int>()
            var t = 0
            while (r.phase != TitanRun.Phase.DONE && t < 200000) {
                r.step(16); t += 16
                if (r.phase == TitanRun.Phase.FISH) {
                    r.tapFish(); seen += r.cardWord!!
                    r.setWordStage(TitanRun.WordStage.TURN)
                    r.tapCard()
                }
            }
            assertEquals(TitanRun.Phase.DONE, r.phase, "beat $b")
            assertEquals(Titan.beatWords[b], seen)
        }
    }

    @Test fun nothingHidesAWordFish() {
        for (b in Titan.beatWords.indices) {
            val c = Titan.course(b)
            c.filter { it.kind == Titan.Kind.FISH }.forEach { f ->
                c.filter { it.kind != Titan.Kind.FISH && it.lane == f.lane }.forEach { o ->
                    assertTrue(kotlin.math.abs(o.at - f.at) > 0.5f, "beat $b: ${o.kind} ${o.at} near fish ${f.at} in lane ${f.lane}")
                }
            }
        }
    }

    @Test fun courseObstaclesAreSpacedForRestarts() {
        for (b in Titan.beatWords.indices) {
            val obs = Titan.course(b).filter { it.obstacle }.sortedBy { it.at }
            assertTrue(obs.first().at >= Titan.HEAD_CLEAR + Titan.HIT_HALF, "first obstacle too close on beat $b")
            obs.zipWithNext().forEach { (a, c) -> assertTrue(c.at - a.at > Titan.RESTART_BACK + 2 * Titan.HIT_HALF) }
        }
    }

    // ---------------- facts and missed questions

    private fun TitanFlow.throughRun() { runDone(); factDone() }

    @Test fun allRightGoesStraightThrough() {
        val f = TitanFlow()
        repeat(4) { b ->
            assertEquals(TitanFlow.Step.Run(b), f.step)
            f.throughRun()
            assertEquals(TitanFlow.Step.Question(b, false), f.step)
            f.answered(false)
        }
        assertEquals(TitanFlow.Step.HowLong, f.step)
        f.howLongDone()
        assertEquals(TitanFlow.Step.End, f.step)
    }

    @Test fun missedQuestionComesBackOneQuestionLater() {
        val f = TitanFlow()
        f.throughRun(); f.answered(true) // fact 0 missed
        assertEquals(TitanFlow.Step.Run(1), f.step, "never the very next thing")
        f.throughRun(); f.answered(false)
        assertEquals(TitanFlow.Step.Question(0, true), f.step)
        f.answered(false)
        assertEquals(TitanFlow.Step.Run(2), f.step)
        assertTrue(f.missed.isEmpty())
    }

    @Test fun missedAgainIsNotAskedAThirdTime() {
        val f = TitanFlow()
        f.throughRun(); f.answered(true)
        f.throughRun(); f.answered(false)
        assertEquals(TitanFlow.Step.Question(0, true), f.step)
        f.answered(true)
        assertEquals(TitanFlow.Step.Run(2), f.step)
        f.throughRun(); f.answered(false)
        assertEquals(TitanFlow.Step.Run(3), f.step)
    }

    @Test fun lastMissedComesBackBeforeHowLong() {
        val f = TitanFlow()
        repeat(3) { f.throughRun(); f.answered(false) }
        f.throughRun(); f.answered(true)
        assertEquals(TitanFlow.Step.Question(3, true), f.step)
        f.answered(false)
        assertEquals(TitanFlow.Step.HowLong, f.step)
    }

    @Test fun retrySwapsTheRightPicturesSide() {
        val f = TitanFlow()
        for (q in 0..3) assertTrue(f.rightOnLeft(q, false) != f.rightOnLeft(q, true))
        assertTrue(f.rightOnLeft(0, false) != f.rightOnLeft(1, false))
    }

    @Test fun twentyShortFacts() {
        assertEquals(20, Titan.facts.size)
        assertEquals("Scientists think it had no venom.", Titan.facts[9].line)
        assertEquals("q_fossil", Titan.facts[3].right.pic)
        assertEquals("q_city", Titan.facts[3].wrong.pic)
        Titan.facts.forEach {
            assertTrue(it.right != it.wrong)
            assertTrue(it.line.split(" ").size <= 8, it.line)
            assertFalse(it.ask.contains("Scientists think", ignoreCase = true), it.ask)
        }
    }

    // ---------------- mouth shapes on the word card

    @Test fun mouthShapesAreDistinctAndHeld() {
        fun at(word: String, cue: Int) = Titan.mouthAt(word, Titan.mouthCueElapsed(word, cue))
        assertEquals("b", at("big", 0)); assertEquals("open", at("big", 1))
        assertEquals("t", at("tail", 0))
        assertEquals("f", at("fish", 0))
        assertEquals("s", at("sss", 0))
        assertEquals("s", at("swim", 0)); assertEquals("w", at("swim", 1))
        assertEquals("s", at("swamp", 0)); assertEquals("w", at("swamp", 1))
        // "snake" keeps the slight sss smile for the whole word (no second shape).
        assertEquals(1, Titan.mouthCues("snake").size)
        assertEquals("s", at("snake", 0))
        assertEquals("s", at("snake", 1))
        assertEquals("s", Titan.mouthAt("snake", Titan.MOUTH_HOLD * 4))
        // After the last cue, the last shape is held (it doesn't loop).
        assertEquals("open", Titan.mouthAt("big", Titan.MOUTH_HOLD * 4))
        assertEquals("w", Titan.mouthAt("swim", Titan.MOUTH_HOLD * 4))
        // Each shape is held long enough to read.
        assertTrue(Titan.MOUTH_HOLD >= 1000L)
        // The first and second shapes of a two-shape word are different.
        listOf("big", "swim", "swamp").forEach { w ->
            assertTrue(at(w, 0) != at(w, 1), w)
        }
    }

    @Test fun hudKeepsTheCloseupOffTheCardAndTheButtons() {
        // Phone portrait and iPad landscape, as in the screenshot sheet.
        for ((sw, sh) in listOf(390f to 844f, 1180f to 820f)) {
            val bar = 80f + 26f
            val corner = 80f
            val cardW = minOf(sw * 0.42f, 240f)
            val cardH = cardW * 0.66f
            val bubble = minOf(sw, sh) * 0.28f
            val gotW = 120f
            val gotH = 64f
            val fish = Titan.Box(sw * 0.7f, sh * 0.7f, 96f, 96f)
            val headY = sh * 0.35f
            val headR = 30f
            val head = Titan.Box(sw * 0.5f - headR, headY - headR * 1.2f, headR * 2.6f, headR * 2.4f)
            val rory = Titan.Box(sw * 0.42f, headY - 80f, 70f, 90f)
            val bear = Titan.Box(sw * 0.32f, headY - 70f, 55f, 80f)
            val hud = Titan.hud(sw, sh, bar, corner, cardW, cardH, bubble, gotW, gotH, sw * 0.5f, headY, headR, fish, listOf(head, rory, bear))
            assertTrue(hud.closeup.y >= bar, "close-up under the buttons $sw")
            assertTrue(!hud.closeup.overlaps(hud.card, 4f), "close-up on the card $sw")
            assertTrue(!hud.gotIt.overlaps(hud.card, 4f), "got it on the card $sw")
            assertTrue(!hud.gotIt.overlaps(fish, 4f), "got it on the fish $sw")
            assertTrue(!hud.closeup.overlaps(hud.gotIt, 4f), "close-up on got it $sw")
            assertTrue(hud.gotIt.h >= 64f, "got it at least 64 dp (t69b)")
            assertTrue(hud.gotIt.x >= 8f && hud.gotIt.right <= sw - 8f && hud.gotIt.bottom <= sh - 8f, "got it inside the safe area $sw")
            assertTrue(hud.card.y >= bar && hud.gotIt.bottom <= sh && hud.closeup.right <= sw)
            // The close-up stays below the snake and off the riders.
            assertTrue(hud.closeup.y + 4f >= head.bottom || !hud.closeup.overlaps(head, 8f), "close-up over the head $sw")
            assertTrue(!hud.closeup.overlaps(head, 8f), "close-up overlaps the head $sw")
            assertTrue(!hud.closeup.overlaps(rory, 8f), "close-up overlaps Rory $sw")
            assertTrue(!hud.closeup.overlaps(bear, 8f), "close-up overlaps Bear $sw")
            // The top-left and top-right corners (home and sound) stay clear.
            val home = Titan.Box(0f, 0f, corner, corner)
            val hear = Titan.Box(sw - corner, 0f, corner, corner)
            assertTrue(!hud.card.overlaps(home) && !hud.closeup.overlaps(home) && !hud.gotIt.overlaps(home))
            assertTrue(!hud.card.overlaps(hear) && !hud.closeup.overlaps(hear) && !hud.gotIt.overlaps(hear))
        }
    }

    @Test fun introOnlyOnTheFirstTwoRuns() {
        assertEquals(Titan.INTRO, Titan.introForRun(1))
        assertEquals(Titan.INTRO, Titan.introForRun(2))
        assertNull(Titan.introForRun(3))
        assertNull(Titan.introForRun(0))
        assertFalse("Hop on" in Titan.INTRO)
        assertEquals("Tap the fish.", Titan.FISH_LINE)
        assertEquals("Bonk!", Titan.BONK_LINE)
    }

    @Test fun wordLoopIgnoresTapsUntilYourTurn() {
        val r = run(Titan.Item(1, Titan.Kind.FISH, 1, 1f, word = 5), end = 3f)
        r.go(10000)
        assertNotNull(r.tapFish())
        assertEquals(TitanRun.Phase.CARD, r.phase)
        assertEquals(TitanRun.WordStage.APPROACH, r.wordStage)
        assertNull(r.tapFish(), "a second fish tap during the approach is ignored")
        assertEquals(TitanRun.Phase.CARD, r.phase)
        assertFalse(r.canReplayWord())
        assertFalse(r.canTryWord())

        r.setWordStage(TitanRun.WordStage.MODEL)
        assertNull(r.tapCard(), "taps during the two models are not a try")
        assertNull(r.tapFish())
        assertFalse(r.canReplayWord())
        assertEquals(TitanRun.Phase.CARD, r.phase)

        r.setWordStage(TitanRun.WordStage.TURN)
        assertTrue(r.canReplayWord())
        assertTrue(r.canTryWord())
        val burst = r.tapCard()
        assertTrue(burst is TitanRun.Event.Burst)
        assertEquals(TitanRun.Phase.RUN, r.phase)
    }

    @Test fun gotItStaysOffTheBottomLaneSnake() {
        for ((sw, sh) in listOf(390f to 844f, 1180f to 820f)) {
            val bar = 80f + 26f
            val corner = 80f
            val cardW = minOf(sw * 0.42f, 240f)
            val cardH = cardW * 0.88f
            val bubble = minOf(sw, sh) * 0.28f
            val gotW = 160f
            val gotH = 64f
            // Bottom lane: the snake runs along the bottom of the screen.
            val snake = Titan.Box(0f, sh * 0.78f, sw * 0.7f, sh * 0.20f)
            val headY = sh * 0.86f
            val hud = Titan.hud(sw, sh, bar, corner, cardW, cardH, bubble, gotW, gotH, sw * 0.4f, headY, 36f, null, emptyList(), snake)
            assertTrue(!hud.gotIt.overlaps(snake, 4f), "got it on the bottom-lane snake $sw")
            assertTrue(hud.gotIt.y >= bar, "got it under the top buttons $sw")
            assertTrue(hud.gotIt.x >= 8f && hud.gotIt.right <= sw - 8f && hud.gotIt.bottom <= sh - 8f, "got it inside safe area $sw")
        }
    }
}
