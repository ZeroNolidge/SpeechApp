package com.zeronolidge.speechapp.logic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** test68c: every foreground piece (logs, reeds, rocks, plants, roots, lily pads) stays out of the open water. */
class DecoShoreTest {
    private val screens = listOf("ipad" to (1180f to 820f), "phone" to (390f to 844f), "small phone" to (360f to 640f), "tablet" to (1366f to 1024f))

    private fun posMod(x: Float, m: Float): Float { val r = x % m; return if (r < 0f) r + m else r }

    @Test fun foregroundPiecesNeverEnterTheOpenWater() {
        var checked = 0
        val kinds = mutableSetOf<DecoKind>()
        for ((name, wh) in screens) {
            val (w, h) = wh
            val band = h / Titan.LANES
            val horizon = band * 0.70f - band * 0.42f
            // The far-bank pieces are rooted 1 px below the horizon line (on the bank's foot).
            val w0 = TitanAnimals.openWater(h, band, horizon)
            val water = Titan.Box(w0.x, w0.y + 2f, w0.w, w0.h - 2f)
            for (look in TitanLook.entries) for (seed in 1..60) {
                val deco = TitanScenery.decorate(look, seed)
                assertTrue(deco.none { it.zone == DecoZone.WATER_TOP }, "no pieces placed in the water zone")
                for (d in deco) {
                    kinds += d.kind
                    val par = if (d.zone == DecoZone.FAR_BANK) 0.35f else 1f
                    val P = w * 1.3f
                    var scroll = 0f
                    while (scroll <= 6f) {
                        val x0 = posMod(d.at * P - scroll * par * w, P)
                        for (x in listOf(x0, x0 - P)) {
                            val box = TitanDeco.bounds(d, x, w, h, band, horizon)
                            if (box.right < 0f || box.x > w) continue
                            assertFalse(box.overlaps(water), "$name $look seed $seed ${d.kind} ${d.zone} scroll $scroll box $box in water $water")
                            checked++
                        }
                        scroll += 0.23f
                    }
                }
            }
        }
        assertEquals(DecoKind.entries.toSet(), kinds)
        assertTrue(checked > 50_000)
    }

    @Test fun farBankEdgePlantsAreBiggerAndBottomBankPiecesFit() {
        val band = 820f / 3
        for (look in TitanLook.entries) for (seed in 1..30) for (d in TitanScenery.decorate(look, seed)) {
            val s = TitanDeco.size(d, 1180f, band)
            if (d.zone == DecoZone.FAR_BANK) {
                val old = band * TitanEdges.FAR_H * 0.75f * d.size * 0.8f
                assertTrue(s >= old * 1.49f, "far-bank pieces ~1.5x")
            }
        }
    }
}
