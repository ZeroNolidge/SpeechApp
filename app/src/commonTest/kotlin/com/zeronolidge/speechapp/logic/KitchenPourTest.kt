package com.zeronolidge.speechapp.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** test63: milk/batter pour aiming, butter quarter cut, blueberry handful queue. */
class KitchenPourTest {

    @Test
    fun liftRisesHoldsAndReturns() {
        assertEquals(0f, KitchenPour.lift(0f), 0.001f)
        assertEquals(1f, KitchenPour.lift(0.5f), 0.001f)
        assertEquals(0f, KitchenPour.lift(1f), 0.001f)
        assertTrue(KitchenPour.lift(0.1f) in 0.4f..0.7f)
        assertEquals(1f, KitchenPour.lift(0.22f), 0.001f)
        assertEquals(1f, KitchenPour.lift(0.8f), 0.001f)
        assertTrue(KitchenPour.lift(0.91f) in 0.4f..0.7f)
    }

    private fun checkAim(aim: KitchenPour.Aim, label: String) {
        val spout = KitchenPour.spout(aim, 1f)
        assertTrue(spout.x in aim.openLeft..aim.openRight, "$label spout x ${spout.x} not over opening ${aim.openLeft}..${aim.openRight}")
        assertTrue(spout.y < aim.openTop, "$label spout y ${spout.y} should sit above the rim ${aim.openTop}")
        assertEquals(aim.streamEndX, spout.x, 0.0001f, "$label stream must fall straight down (same x)")
        assertTrue(aim.streamEndY in aim.openTop..aim.openBottom, "$label stream end ${aim.streamEndY} not inside opening ${aim.openTop}..${aim.openBottom}")
        assertTrue(aim.streamEndY > spout.y, "$label stream must fall downward")
        // Rest is on the counter, pour position is a lift (smaller y in scene fractions).
        assertTrue(aim.pourY < aim.restY, "$label carton/bowl should lift up (pourY ${aim.pourY} < restY ${aim.restY})")
    }

    @Test
    fun milkStreamFallsIntoTheBowlOnAPhonePortrait() {
        val aim = KitchenPour.milk(landscape = false, sceneW = 390f, sceneH = 844f, milkFrac = 0.12f, bowlFrac = 0.215f)
        checkAim(aim, "phone")
    }

    @Test
    fun milkStreamFallsIntoTheBowlOnAnIpadLandscape() {
        val aim = KitchenPour.milk(landscape = true, sceneW = 1180f, sceneH = 820f, milkFrac = 0.12f, bowlFrac = 0.2533f)
        checkAim(aim, "ipad")
    }

    @Test
    fun milkStreamFallsIntoTheBowlOnAClassicIpadLandscape() {
        val aim = KitchenPour.milk(landscape = true, sceneW = 1024f, sceneH = 768f, milkFrac = 0.12f, bowlFrac = 0.2533f)
        checkAim(aim, "ipad1024")
    }

    @Test
    fun batterStreamFallsIntoThePanOnPhoneAndIpad() {
        checkAim(KitchenPour.batter(false, 390f, 844f, 0.215f, 0.19f), "batter-phone")
        checkAim(KitchenPour.batter(true, 1180f, 820f, 0.2533f, 0.22f), "batter-ipad")
    }
}

class KitchenButterTest {
    @Test
    fun cutIsAtTheEndQuarterNotTheMiddle() {
        val cut = KitchenButter.cutXInBox()
        val mid = KitchenButter.STICK_LEFT + KitchenButter.STICK_WIDTH * 0.5f
        assertEquals(KitchenButter.STICK_LEFT + KitchenButter.STICK_WIDTH * 0.75f, cut, 0.0001f)
        assertTrue(cut > mid, "quarter mark must be right of centre: cut=$cut mid=$mid")
        assertEquals(0.75f, KitchenButter.CUT_ALONG, 0.0001f)
        assertEquals(KitchenButter.STICK_WIDTH * 0.25f, KitchenButter.quarterWidth(), 0.0001f)
        assertEquals(KitchenButter.STICK_WIDTH * 0.75f, KitchenButter.remainWidth(), 0.0001f)
    }

    @Test
    fun overlayCutLineMatchesTheStickQuarter() {
        // Overlay is 1.4× the prop, centred on it, so the item starts at 0.2/1.4 of the zone.
        val expected = (KitchenButter.ZONE_OVER_PROP - 1f) / (2f * KitchenButter.ZONE_OVER_PROP) + KitchenButter.cutXInBox() / KitchenButter.ZONE_OVER_PROP
        assertEquals(expected, KitchenButter.cutXInOverlay(), 0.0001f)
        assertTrue(KitchenButter.cutXInOverlay() in 0.55f..0.7f, "overlay cut ${KitchenButter.cutXInOverlay()} should sit right of centre")
    }

    @Test
    fun stackPatMatchesTheQuarterOnPhoneAndIpad() {
        // Landscape pancake 0.22, portrait 0.19 of kitchen unit; pat width is prop-relative.
        val land = KitchenButter.stackPatWidth(0.22f)
        val port = KitchenButter.stackPatWidth(0.19f)
        val quarterOfButter = KitchenButter.PROP_SIZE * KitchenButter.quarterWidth()
        assertEquals(quarterOfButter / 0.22f, land, 0.0001f)
        assertEquals(quarterOfButter / 0.19f, port, 0.0001f)
        assertTrue(land > 0.15f, "pat should be clearly larger than the old 0.10 halves: $land")
    }
}

class KitchenHandfulTest {
    @Test
    fun goalIsThreeToFourTapsAndLockoutIsUnder300ms() {
        assertTrue(KitchenHandful.GOAL in 3..4)
        assertTrue(KitchenHandful.LOCKOUT_MS < 300L)
        assertEquals(1.0f, KitchenHandful.MIN_TAP_WIDTH_OVER_HEIGHT)
        assertEquals(KitchenHandful.GOAL * KitchenHandful.BERRIES_PER, KitchenHandful.MAX_IN_BOWL)
    }

    @Test
    fun aTapDuringTheLockoutIsQueuedNotDropped() {
        val first = KitchenHandful.onTap(nowMs = 1000L, lastAcceptedMs = 0L, done = 0, queued = 0)
        assertTrue(first.start)
        assertEquals(0, first.queued)
        val second = KitchenHandful.onTap(nowMs = 1000L + 50L, lastAcceptedMs = first.acceptedAt, done = 1, queued = 0)
        assertFalse(second.start, "50ms is inside the lockout; this tap must wait")
        assertEquals(1, second.queued)
        val drained = KitchenHandful.drain(nowMs = first.acceptedAt + KitchenHandful.LOCKOUT_MS, lastAcceptedMs = first.acceptedAt, done = 1, queued = 1)
        assertTrue(drained.start)
        assertEquals(0, drained.queued)
    }

    @Test
    fun fourQuickTapsAllCount() {
        var done = 0
        var queued = 0
        var last = 0L
        var now = 10_000L
        repeat(4) {
            val d = KitchenHandful.onTap(now, last, done, queued)
            queued = d.queued
            last = d.acceptedAt
            if (d.start) done++
            now += 40L // faster than the lockout
        }
        // First started immediately; the other three are queued.
        assertEquals(1, done)
        assertEquals(3, queued)
        while (queued > 0) {
            now = last + KitchenHandful.LOCKOUT_MS
            val d = KitchenHandful.drain(now, last, done, queued)
            queued = d.queued
            last = d.acceptedAt
            if (d.start) done++
        }
        assertEquals(4, done)
        assertEquals(0, queued)
        val extra = KitchenHandful.onTap(last + 1000L, last, done, 0)
        assertFalse(extra.start)
        assertEquals(0, extra.queued)
    }

    @Test
    fun handfulDoesNotUseTheChoiceStrip() {
        assertFalse(KitchenFlow.HANDFUL.usesStrip())
        assertEquals(KitchenHandful.GOAL, KitchenFlow.HANDFUL.tapGoal(KitchenHandful.GOAL))
        assertEquals(0, KitchenFlow.HANDFUL.talkGoal(KitchenHandful.GOAL))
    }

    @Test
    fun tapAreaIsAtLeastAsWideAsItIsTall() {
        val box = 48f
        assertTrue(KitchenHandful.tapSize(box) >= box * KitchenHandful.MIN_TAP_WIDTH_OVER_HEIGHT)
    }
}
