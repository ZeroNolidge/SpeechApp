package com.zeronolidge.speechapp.logic

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** test68d: fireflies (with their glow) stay in the sky band above the far bank, and clear of the corner buttons. */
class FireflySkyTest {
    private val screens = listOf("ipad" to (1180f to 820f), "phone" to (390f to 844f), "small phone" to (360f to 640f), "tablet" to (1366f to 1024f))

    @Test fun firefliesStayInTheSkyBandInEveryScene() {
        var drawn = 0
        val scenes = mutableSetOf<TitanLook>()
        for ((name, wh) in screens) {
            val (w, h) = wh
            val band = h / Titan.LANES
            val horizon = band * 0.70f - band * 0.42f
            val water = TitanAnimals.openWater(h, band, horizon)
            val bar = band * 0.45f
            val buttons = listOf(Titan.Box(0f, 0f, bar, bar), Titan.Box(w - bar, 0f, bar, bar))
            for (look in TitanLook.entries) for (time in TimeOfDay.entries) for (weather in Weather.entries) for (seed in 1..12) {
                val sc = TitanScenery(look, time, weather, WaterTint.TEAL, seed)
                if (!sc.fireflies) continue
                scenes += look
                var t = 0f
                while (t <= 300f) {
                    for (f in TitanScene.fireflies(w, h, horizon, t, buttons)) {
                        val box = TitanScene.flyBox(f)
                        assertFalse(box.overlaps(water), "$name $look $time $weather seed $seed t $t firefly $f in water")
                        assertTrue(box.bottom <= horizon && box.y >= 0f, "$name firefly $f outside sky band (horizon $horizon)")
                        assertTrue(buttons.none { it.overlaps(box) }, "$name firefly $f on a corner button")
                        drawn++
                    }
                    t += 1.3f
                }
            }
        }
        assertTrue(drawn > 1000, "fireflies were drawn: $drawn")
        assertTrue(TitanLook.MISTY in scenes)
    }
}
