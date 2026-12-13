package com.zeronolidge.speechapp.logic

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** test67: Titan Slither's variety (looks, facts, words) and the scene effects' rules. */
class VarietyTest {
    /** Never on a card any more (hard to picture as one word). */
    private val CROC_FACT = 15
    private val dropped = listOf("kiss", "sniff", "snap", "spot", "hiss", "moss", "stone")

    @Test fun deckDealsEveryCardBeforeAnyRepeatAndNeverTwiceInARow() {
        for (seed in 0 until 40) {
            val rnd = Random(seed)
            var deck = TitanDeck(5)
            val dealt = mutableListOf<Int>()
            repeat(60) {
                dealt += deck.deal(rnd)
                // Save and load every so often: the rules hold across reloads.
                if (it % 7 == 3) deck = TitanDeck.load(5, deck.save())
            }
            dealt.chunked(5).forEach { assertEquals((0 until 5).toSet(), it.toSet(), "seed $seed") }
            dealt.zipWithNext().forEach { (a, b) -> assertNotEquals(a, b, "seed $seed") }
        }
    }

    @Test fun sceneDeckNeverRepeatsALook() {
        for (seed in 0 until 30) {
            val rnd = Random(seed)
            var v = TitanVariety()
            val looks = mutableListOf<TitanLook>()
            repeat(40) {
                looks += v.nextPlan(rnd).look
                v = TitanVariety.load(v.save())
            }
            looks.zipWithNext().forEach { (a, b) -> assertNotEquals(a, b) }
            looks.chunked(TitanLook.entries.size).filter { it.size == TitanLook.entries.size }.forEach { assertEquals(TitanLook.entries.toSet(), it.toSet()) }
        }
    }

    @Test fun obstaclesPerLook() {
        assertEquals(
            listOf(Titan.Kind.LOG, Titan.Kind.ROCK, Titan.Kind.LILY, Titan.Kind.LOG, Titan.Kind.ROOT),
            listOf(TitanLook.SUNNY, TitanLook.RAINY, TitanLook.SUNSET, TitanLook.MISTY, TitanLook.JUNGLE).map { it.obstacle },
        )
        for (look in TitanLook.entries) {
            val c = Titan.course(0, listOf(7, 8, 9), look)
            assertTrue(c.filter { it.obstacle }.all { it.kind == look.obstacle })
            assertEquals(listOf(7, 8, 9), c.filter { it.kind == Titan.Kind.FISH }.map { it.word })
        }
    }

    @Test fun factDeckTwoOrThreeAllBeforeRepeatNeverTwiceInARow() {
        for (seed in 0 until 30) {
            val rnd = Random(seed)
            var v = TitanVariety()
            val all = mutableListOf<Int>()
            repeat(50) {
                val p = v.nextPlan(rnd)
                assertTrue(p.facts.size in 2..3)
                assertEquals(p.facts.size, p.facts.distinct().size)
                all += p.facts
                v = TitanVariety.load(v.save())
            }
            all.zipWithNext().forEach { (a, b) -> assertNotEquals(a, b) }
            // The crocodile fact waits for a run that shows the croc (test68), so the rest cycle on their own.
            val rest = all.filter { it != CROC_FACT }
            rest.chunked(19).filter { it.size == 19 }.forEach { assertEquals(((0 until 20).toSet() - CROC_FACT), it.toSet()) }
        }
    }

    @Test fun noQuestionSaysScientistsThink() {
        Titan.facts.forEach { assertFalse(it.ask.contains("scientists think", ignoreCase = true), it.ask) }
        Titan.facts.forEach { assertFalse(it.reveal.contains("scientists think", ignoreCase = true), it.reveal) }
    }

    @Test fun eachRunHasFiveWordsThreeTargetsAReviewAndAnEasyWin() {
        for (seed in 0 until 30) {
            val rnd = Random(seed)
            val p = TitanWordPicker()
            repeat(40) {
                val pick = p.next(rnd)
                assertEquals(3, pick.targets.size)
                assertEquals(5, pick.all.distinct().size, "no repeats in a run: $pick")
                assertTrue(pick.targets.all { it in Titan.targetWords })
                assertTrue(pick.review in Titan.targetWords)
                assertTrue(pick.easy in Titan.easyWords)
                assertTrue(pick.all.none { it in dropped })
            }
        }
    }

    @Test fun droppedWordsAreGoneAndNewWordsAreIn() {
        val texts = Titan.words.map { it.text }
        for (w in dropped) assertFalse(w in texts, w)
        for (w in listOf("spoon", "soap", "stop", "saw", "swim", "spin", "sleep", "smile", "sand", "egg")) assertTrue(w in texts, w)
        // Every target word turns up within a few runs.
        val seen = mutableSetOf<String>()
        val p = TitanWordPicker()
        val rnd = Random(3)
        repeat(12) { seen += p.next(rnd).all }
        assertEquals(Titan.targetWords.toSet() + Titan.easyWords, seen)
    }

    @Test fun lastRunsWordsAreLessLikely() {
        var overlap = 0
        var runs = 0
        for (seed in 0 until 20) {
            val rnd = Random(seed)
            val p = TitanWordPicker()
            var last = emptySet<String>()
            repeat(40) {
                val now = p.next(rnd)
                val ws = (now.targets + now.review).toSet()
                if (it > 0) { overlap += (ws intersect last).size; runs++ }
                last = ws
            }
        }
        // Picked at random, 4 of 21 words would share about 0.76 a run with the last run.
        assertTrue(overlap.toFloat() / runs < 0.35f, "overlap ${overlap.toFloat() / runs}")
    }

    @Test fun everyNewWordComesBackWithinThreeRuns() {
        for (seed in 0 until 30) {
            val rnd = Random(seed)
            var p = TitanWordPicker()
            val history = mutableListOf<Set<String>>()
            repeat(60) {
                val pick = p.next(rnd)
                history += (pick.targets + pick.review).toSet()
                p = TitanWordPicker.load(p.save())
            }
            for (v in 0 until history.size - 3) for (w in history[v]) {
                val before = (maxOf(0, v - 3) until v).any { w in history[it] }
                if (!before) assertTrue((v + 1..v + 3).any { w in history[it] }, "seed $seed: $w new on run $v did not come back")
            }
        }
    }

    @Test fun easyWinsTakeTurns() {
        val p = TitanWordPicker()
        val rnd = Random(9)
        val easy = List(20) { p.next(rnd).easy }
        easy.zipWithNext().forEach { (a, b) -> assertNotEquals(a, b) }
        easy.chunked(5).forEach { assertEquals(Titan.easyWords.toSet(), it.toSet()) }
    }

    @Test fun wordStateRoundTrips() {
        val rnd = Random(5)
        val p = TitanWordPicker()
        repeat(7) { p.next(rnd) }
        val copy = TitanWordPicker.load(p.save())
        assertEquals(p.save(), copy.save())
        assertEquals(p.next(Random(11)), copy.next(Random(11)))
        val v = TitanVariety()
        repeat(4) { v.nextPlan(rnd) }
        val v2 = TitanVariety.load(v.save())
        assertEquals(v.save(), v2.save())
        assertEquals(v.nextPlan(Random(2)), v2.nextPlan(Random(2)))
        // A blank or broken save starts fresh.
        TitanVariety.load(null).nextPlan(rnd)
        TitanVariety.load("garbage#1;2|x").nextPlan(rnd)
    }

    @Test fun planStartsWithTheSssWarmUpAndSplitsWordsOverTheBeats() {
        val rnd = Random(1)
        val v = TitanVariety()
        repeat(20) {
            val p = v.nextPlan(rnd)
            assertEquals(Titan.WARMUP, Titan.words[p.words[0]].text)
            assertEquals(6, p.words.size)
            assertEquals(6, p.words.distinct().size)
            assertEquals(p.facts.size, p.beatWords.size)
            assertEquals(p.words, p.beatWords.flatten())
            assertTrue(p.beatWords.all { it.size in 1..3 })
        }
    }

    @Test fun everyCardPromptsOneWordWithAMouthCue() {
        for (w in Titan.words) {
            assertTrue(Titan.mouthCues(w.text).isNotEmpty())
            assertEquals(1, Titan.words.count { it.text == w.text })
        }
    }

    // ---------------- scene effects

    @Test fun rainAndFirefliesStayOffTheCardAndRorysFace() {
        val w = 1180f; val h = 820f
        val card = Titan.Box(600f, 120f, 300f, 260f)
        val face = Titan.Box(300f, 300f, 120f, 170f)
        val keep = listOf(card, face)
        var drops = 0
        var t = 0f
        while (t < 30f) {
            for (d in TitanScene.rain(w, h, t, keep)) {
                drops++
                val b = Titan.Box(d.x - 2f, d.y, 4f, d.len)
                assertTrue(keep.none { it.overlaps(b) }, "drop at $d")
            }
            for (f in TitanScene.fireflies(w, h, 200f, t, keep)) {
                val b = Titan.Box(f.x - f.r * 3, f.y - f.r * 3, f.r * 6, f.r * 6)
                assertTrue(keep.none { it.overlaps(b) }, "firefly at $f")
            }
            t += 0.25f
        }
        assertTrue(drops > 0)
        // Sparse.
        assertTrue(TitanScene.rain(w, h, 1f, emptyList()).size <= TitanScene.RAIN_DROPS)
    }

    @Test fun mangroveRootsStayInOneLane() {
        for (band in listOf(100f, 273.3f, 281f)) for (lane in 0 until Titan.LANES) {
            val (top, feet) = TitanScene.rootSpan(lane, band)
            assertTrue(top < feet)
            assertEquals(lane, TitanScene.laneOf(top, band))
            assertEquals(lane, TitanScene.laneOf(feet, band))
            assertTrue(top >= band * lane && feet <= band * (lane + 1))
        }
    }
}
