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
        assertEquals(1f, KitchenPour.lift(0.90f), 0.001f)
        assertTrue(KitchenPour.lift(0.95f) in 0.4f..0.7f)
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

    @Test
    fun roryHeadWidthIsSixtyPercentOfFittedCanvas() {
        val sizes = listOf(390f to 844f, 1180f to 820f, 1024f to 768f, 768f to 1024f)
        for ((w, h) in sizes) {
            val landscape = w > h
            val fitted = KitchenLayout.roryFittedBox(w, h, landscape)
            val expected = (fitted.r - fitted.l) * (KitchenLayout.RORY_HEAD_DIAMETER_IN_ART / KitchenLayout.CRITTER_ART_WIDTH)
            assertEquals(expected, KitchenLayout.roryHeadWidth(w, h, landscape), 0.01f, "H at ${w}x$h")
        }
    }

    @Test
    fun cookingPanIs1_2HFlatOvalWith1_0HPancakeInsideAnd0_5HHandle() {
        assertTrue(KitchenLayout.PAN_OVAL_RATIO in 0.35f..0.40f, "pan oval ratio should be 0.35-0.4, was ${KitchenLayout.PAN_OVAL_RATIO}")
        val sizes = listOf(390f to 844f, 1180f to 820f, 1024f to 768f, 768f to 1024f)
        for ((w, h) in sizes) {
            val landscape = w > h
            val H = KitchenLayout.roryHeadWidth(w, h, landscape)
            val pan = KitchenLayout.cookingPanBodyBox(w, h, landscape)
            val cake = KitchenLayout.cookingPancakeBox(w, h, landscape)
            val held = KitchenLayout.cookingPanWithHandleBox(w, h, landscape)
            val panW = (pan.r - pan.l) * w
            val panHgt = (pan.b - pan.t) * h
            val cakeW = (cake.r - cake.l) * w
            val cakeHgt = (cake.b - cake.t) * h
            assertEquals(KitchenLayout.PAN_HEADS * H, panW, 0.5f, "pan width at ${w}x$h")
            assertEquals(KitchenLayout.PAN_HEADS * H * KitchenLayout.PAN_OVAL_RATIO, panHgt, 0.5f, "pan height at ${w}x$h")
            assertEquals(KitchenLayout.PAN_OVAL_RATIO, panHgt / panW, 0.002f, "pan not the 3/4 oval ratio at ${w}x$h")
            assertEquals(KitchenLayout.PANCAKE_HEADS * H, cakeW, 0.5f, "pancake width at ${w}x$h")
            assertEquals(KitchenLayout.PANCAKE_HEADS * H * KitchenLayout.PAN_OVAL_RATIO, cakeHgt, 0.5f, "pancake height at ${w}x$h")
            assertEquals((pan.l + pan.r) / 2f, (cake.l + cake.r) / 2f, 0.0001f, "pancake not centred in pan at ${w}x$h")
            assertEquals((pan.t + pan.b) / 2f, (cake.t + cake.b) / 2f, 0.0001f, "pancake not vertically centred at ${w}x$h")
            assertTrue(cake.l > pan.l && cake.r < pan.r && cake.t > pan.t && cake.b < pan.b, "pancake does not leave a rim at ${w}x$h")
            assertEquals(KitchenLayout.PAN_HANDLE_HEADS * H, (held.r - pan.r) * w, 0.5f, "handle length at ${w}x$h")
            val bowl = KitchenLayout.bowlBox(landscape)
            val bowlCx = (bowl.l + bowl.r) / 2f
            val panCx = (pan.l + pan.r) / 2f
            // Prefer the bowl station; a small shift to clear Rory is allowed.
            assertTrue(kotlin.math.abs(panCx - bowlCx) < 0.12f, "pan not at the bowl at ${w}x$h: cx=$panCx bowl=$bowlCx")
            assertTrue(pan.l + 0.0001f >= KitchenLayout.roryClearLeft(landscape), "pan overlaps Rory at ${w}x$h: left=${pan.l}")
            assertTrue(pan.t >= KitchenLayout.shelfY(landscape) + 0.02f, "pan overlaps the shelf at ${w}x$h: pan.t=${pan.t} shelfY=${KitchenLayout.shelfY(landscape)}")
            assertTrue(pan.l >= 0f && held.r <= 1.05f, "pan/handle off screen at ${w}x$h")
        }
    }

    @Test
    fun berriesAre0_11HBeforeAndAfterCounting() {
        val sizes = listOf(390f to 844f, 1180f to 820f, 1024f to 768f, 768f to 1024f)
        for ((w, h) in sizes) {
            val landscape = w > h
            val H = KitchenLayout.roryHeadWidth(w, h, landscape)
            for (i in 0..2) {
                val box = KitchenLayout.berryBox(i, landscape, w, h)
                assertEquals(0.11f * H, (box.r - box.l) * w, 0.5f, "waiting berry $i width at ${w}x$h")
                assertEquals(0.11f * H, (box.b - box.t) * h, 0.5f, "waiting berry $i height at ${w}x$h")
            }
            assertEquals(0.11f, KitchenLayout.BERRY_IN_BOWL_HEADS, 0.0001f)
            assertTrue(KitchenLayout.BERRY_TAP_MIN_DP >= 48f)
        }
    }

    @Test
    fun milkCartonIs0_35HBy0_5HAndStreamStaysVertical() {
        val sizes = listOf(390f to 844f, 1180f to 820f, 1024f to 768f)
        for ((w, h) in sizes) {
            val landscape = w > h
            val H = KitchenLayout.roryHeadWidth(w, h, landscape)
            val unit = minOf(w, h)
            val aim = KitchenPour.milk(landscape, w, h, 0f, if (landscape) 0.2533f else 0.215f)
            assertEquals(0.35f * H / w, aim.boxW, 0.002f, "carton width at ${w}x$h")
            assertEquals(0.5f * H / h, aim.boxH, 0.002f, "carton height at ${w}x$h")
            for (lift in listOf(0.3f, 0.5f, 0.85f, 1f)) {
                val (start, end) = KitchenPour.stream(aim, lift)
                assertEquals(start.x, end.x, 0.0001f, "stream not vertical at lift=$lift ${w}x$h")
                assertTrue(end.y > start.y, "stream must fall downward at lift=$lift")
            }
            val spout = KitchenPour.spout(aim, 1f)
            val (start, _) = KitchenPour.stream(aim, 1f)
            assertEquals(spout.x, start.x, 0.0001f, "stream does not start at the spout tip x at ${w}x$h")
            assertEquals(spout.y, start.y, 0.0001f, "stream does not start at the spout tip y at ${w}x$h")
            assertTrue(spout.x in aim.openLeft..aim.openRight, "spout not over the bowl at ${w}x$h")
            assertTrue(spout.y < aim.openTop, "spout not lifted above the rim at ${w}x$h")
        }
        assertEquals(-120f, KitchenPour.MILK_TILT, 0.01f)
        assertEquals(0.50f, KitchenPour.MILK_SPOUT_LX, 0.0001f)
        assertEquals(0.14f, KitchenPour.MILK_SPOUT_LY, 0.0001f)
    }

    @Test
    fun fruitSaladBlueberryBoxIs1_0H() {
        val sizes = listOf(390f to 844f, 1180f to 820f, 1024f to 768f, 768f to 1024f)
        for ((w, h) in sizes) {
            val landscape = w > h
            val H = KitchenLayout.roryHeadWidth(w, h, landscape)
            val frac = KitchenLayout.sizeHeadsFraction(KitchenLayout.BLUEBERRY_BOX_HEADS, w, h, landscape)
            val box = KitchenLayout.propBox(Prop.BLUEBERRY_BOX, landscape, frac, w, h)
            // propBox may clamp into the banana station; the unclamped size must be 1.0H.
            val natural = KitchenLayout.propNaturalBox(Prop.BLUEBERRY_BOX, landscape, frac, w, h)
            assertEquals(KitchenLayout.BLUEBERRY_BOX_HEADS * H, (natural.r - natural.l) * w, 0.5f, "box width at ${w}x$h")
        }
    }

    @Test
    fun bubbleTapsAreAtLeast48dpAndLockoutIsUnder300ms() {
        assertTrue(KitchenBubbles.TAP_MIN_DP >= 48f)
        assertTrue(KitchenBubbles.SPOTS.size >= 3)
        assertTrue(KitchenHandful.LOCKOUT_MS < 300L)
    }

    @Test
    fun panAndPancakeArtTouchTheBoxBottom() {
        assertEquals(1f, KitchenLayout.PAN_ART_TOP + KitchenLayout.PAN_ART_HEIGHT, 0.0001f)
        assertEquals(1f, KitchenLayout.PANCAKE_ART_TOP + KitchenLayout.PANCAKE_ART_HEIGHT, 0.0001f)
        assertTrue(KitchenLayout.PANCAKE_IN_PAN < 1f)
        assertEquals(KitchenLayout.PANCAKE_HEADS / KitchenLayout.PAN_HEADS, KitchenLayout.PANCAKE_IN_PAN, 0.0001f)
    }
}
