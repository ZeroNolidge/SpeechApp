package com.zeronolidge.speechapp.ui.layout

import com.zeronolidge.speechapp.ui.layout.KidLayoutMath.Insets
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * t69: the one layout rule every screen uses. On every audited viewport (and with notch / home-bar
 * insets) the safe frame stays inside the window and its insets, the toddler targets are thumb size,
 * the nav, body and action areas don't overlap, and a character box keeps its true shape.
 */
class KidLayoutTest {
    private val viewports = listOf(
        360f to 800f, 390f to 844f, 412f to 915f, 800f to 360f, 844f to 390f,
        768f to 1024f, 1024f to 768f, 1280f to 800f, 1366f to 768f, 1920f to 1080f,
    )
    private val insetCases = listOf(
        Insets.Zero,
        Insets(0f, 47f, 0f, 34f), // iPhone portrait: notch + home bar
        Insets(47f, 0f, 47f, 21f), // iPhone landscape: cutout on both sides
        Insets(0f, 24f, 0f, 48f), // Android status + gesture bar
    )

    private fun inside(inner: KidLayoutMath.Rect, outer: KidLayoutMath.Rect) =
        inner.x >= outer.x - 0.01f && inner.y >= outer.y - 0.01f && inner.right <= outer.right + 0.01f && inner.bottom <= outer.bottom + 0.01f

    @Test fun targetsAreThumbSizeEverywhere() {
        for ((w, h) in viewports) for (ins in insetCases) {
            val s = KidLayoutMath.compute(w, h, ins)
            val at = "${w.toInt()}x${h.toInt()} $ins"
            assertTrue(s.corner >= 64f && s.corner <= 80f, "corner ${s.corner} at $at")
            assertTrue(s.back >= 64f && s.back <= 72f, "back ${s.back} at $at")
            assertTrue(s.target >= 64f && s.target <= 96f, "target ${s.target} at $at")
            assertTrue(s.primary >= 80f && s.primary <= 112f && s.primary >= s.target, "primary ${s.primary} at $at")
            assertTrue(s.edge in 10f..20f, "edge ${s.edge} at $at")
            assertTrue(s.gap in 8f..16f, "gap ${s.gap} at $at")
        }
    }

    @Test fun safeAreasNestAndKeepOffInsets() {
        for ((w, h) in viewports) for (ins in insetCases) {
            val s = KidLayoutMath.compute(w, h, ins)
            val at = "${w.toInt()}x${h.toInt()} $ins"
            val window = KidLayoutMath.Rect(0f, 0f, w, h)
            assertTrue(inside(s.frame, window), "frame in window at $at")
            assertTrue(s.frame.x >= ins.left && s.frame.y >= ins.top && s.frame.right <= w - ins.right + 0.01f && s.frame.bottom <= h - ins.bottom + 0.01f, "frame off insets at $at")
            assertTrue(inside(s.safe, s.frame), "safe in frame at $at")
            assertTrue(s.safe.x - s.frame.x >= s.edge - 0.01f, "edge margin at $at")
            assertTrue(inside(s.nav, s.safe), "nav in safe at $at")
            assertTrue(inside(s.body, s.safe), "body in safe at $at")
            assertTrue(inside(s.action, s.body), "action in body at $at")
            assertTrue(inside(s.content, s.body), "content in body at $at")
            assertTrue(!s.nav.overlaps(s.body), "nav and body apart at $at")
            assertTrue(!s.content.overlaps(s.action), "content clear of the action at $at")
            assertTrue(s.characterMax > 0f && s.characterMax <= s.body.h, "character fits body at $at")
        }
    }

    @Test fun formsMatchDevices() {
        assertEquals(KidLayoutMath.Form.PHONE_PORTRAIT, KidLayoutMath.compute(390f, 844f).form)
        assertEquals(KidLayoutMath.Form.PHONE_LANDSCAPE, KidLayoutMath.compute(844f, 390f).form)
        assertEquals(KidLayoutMath.Form.TABLET_PORTRAIT, KidLayoutMath.compute(768f, 1024f).form)
        assertEquals(KidLayoutMath.Form.TABLET_LANDSCAPE, KidLayoutMath.compute(1024f, 768f).form)
        assertEquals(KidLayoutMath.Form.DESKTOP, KidLayoutMath.compute(1920f, 1080f).form)
        assertTrue(KidLayoutMath.compute(800f, 360f).compactHeight)
        assertTrue(!KidLayoutMath.compute(1366f, 768f).compactHeight)
    }

    @Test fun rotationOnlySwapsTheAxes() {
        // Same device either way up: the same thumb sizes, so nothing jumps in size on rotation.
        for ((w, h) in listOf(390f to 844f, 768f to 1024f)) {
            val a = KidLayoutMath.compute(w, h)
            val b = KidLayoutMath.compute(h, w)
            assertEquals(a.corner, b.corner); assertEquals(a.primary, b.primary); assertEquals(a.target, b.target); assertEquals(a.edge, b.edge)
        }
    }

    @Test fun fitKeepsTrueShapeAndFits() {
        val ratio = 100f / 140f // a Critter
        for ((mw, mh) in listOf(300f to 200f, 80f to 400f, 120f to 168f, 1000f to 50f)) {
            val (fw, fh) = KidLayoutMath.fit(ratio, mw, mh)
            assertTrue(fw <= mw + 0.01f && fh <= mh + 0.01f, "fits $mw x $mh")
            assertTrue(abs(fw / fh - ratio) < 0.001f, "keeps ratio in $mw x $mh")
            assertTrue(abs(fw - mw) < 0.01f || abs(fh - mh) < 0.01f, "touches one side in $mw x $mh")
        }
        // Unbounded height: width decides.
        val (fw, fh) = KidLayoutMath.fit(ratio, 100f, Float.POSITIVE_INFINITY)
        assertEquals(100f, fw); assertTrue(abs(fh - 140f) < 0.01f)
    }

    @Test fun gridFitsAndPicksBiggestTiles() {
        // 15 practice tiles on a phone: 3 columns; on a wide screen more.
        val (cPhone, tPhone) = KidLayoutMath.grid(15, 340f, 650f, 8f, 0f, 180f)
        assertEquals(3, cPhone)
        assertTrue(tPhone >= 92f)
        val (cWide, tWide) = KidLayoutMath.grid(15, 1300f, 600f, 12f, 0f, 180f)
        assertTrue(cWide >= 5)
        val rows = (15 + cWide - 1) / cWide
        assertTrue(cWide * tWide + (cWide - 1) * 12f <= 1300.01f && rows * tWide + (rows - 1) * 12f <= 600.01f, "grid fits")
        // Clamped to the given range.
        assertEquals(64f, KidLayoutMath.grid(5, 100f, 100f, 16f, 64f, 104f).second)
        assertEquals(104f, KidLayoutMath.grid(2, 1000f, 1000f, 16f, 64f, 104f).second)
    }
}
