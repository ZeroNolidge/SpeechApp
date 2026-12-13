package com.zeronolidge.speechapp.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** test68b: every ambient animal stays out of the open water lanes, in every scene, size and drift. */
class AnimalShoreTest {
    private val screens = listOf("ipad" to (1180f to 820f), "phone" to (390f to 844f), "small phone" to (360f to 640f), "tablet" to (1366f to 1024f))

    @Test fun animalsNeverEnterTheOpenWater() {
        var checked = 0
        for ((name, wh) in screens) {
            val (w, h) = wh
            val band = h / Titan.LANES
            val horizon = band * 0.70f - band * 0.42f
            val water = TitanAnimals.openWater(h, band, horizon)
            for (a in Animal.entries) for (seed in 1..60) for (idx in 0..1) {
                var scroll = 0f
                while (scroll <= 6f) {
                    var t = 0f
                    while (t <= 240f) {
                        val box = TitanAnimals.bounds(a, idx, seed, w, h, band, horizon, scroll, t)
                        assertFalse(box.overlaps(water), "$name: ${a.id} seed $seed scroll $scroll t $t box $box in water $water")
                        checked++
                        t += 3.7f
                    }
                    scroll += 0.37f
                }
            }
        }
        assertTrue(checked > 100_000)
    }

    @Test fun crocIsPinnedToTheBottomShore() {
        for (seed in 0..200) assertEquals(AnimalHome.NEAR_BANK, TitanAnimals.home(Animal.CROC, seed))
        val band = 820f / 3
        val horizon = band * 0.28f
        for (seed in 0..50) {
            val box = TitanAnimals.bounds(Animal.CROC, 0, seed, 1180f, 820f, band, horizon, 1.3f, 5f)
            assertTrue(box.y >= 820f - band * TitanAnimals.SHORE_H, "croc top ${box.y}")
        }
    }

    @Test fun frogPadStaysOnTheFarBankAboveTheWater() {
        for ((_, wh) in screens) {
            val (w, h) = wh
            val band = h / 3
            val horizon = band * 0.28f
            for (seed in 0..50) for (t in 0..60) {
                val box = TitanAnimals.bounds(Animal.FROG, 0, seed, w, h, band, horizon, t * 0.1f, t.toFloat())
                assertTrue(box.bottom <= horizon + 0.01f, "frog bottom ${box.bottom} > horizon $horizon")
            }
        }
    }

    @Test fun fliersStayInTheSkyOverTheFarBank() {
        val band = 844f / 3
        val horizon = band * 0.28f
        for (a in listOf(Animal.BUTTERFLY, Animal.DRAGONFLY)) for (seed in 0..30) for (t in 0..400) {
            val box = TitanAnimals.bounds(a, 0, seed, 390f, 844f, band, horizon, 0f, t.toFloat())
            assertTrue(box.bottom <= horizon + 0.01f, "$a bottom ${box.bottom}")
        }
    }
}
