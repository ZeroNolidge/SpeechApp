package com.zeronolidge.speechapp.logic

import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RainTest {
    private val w = 1024f
    private val h = 768f

    private fun correlation(a: List<Float>, b: List<Float>): Double {
        val ma = a.average()
        val mb = b.average()
        var ab = 0.0
        var aa = 0.0
        var bb = 0.0
        for (i in a.indices) {
            val x = a[i] - ma
            val y = b[i] - mb
            ab += x * y
            aa += x * x
            bb += y * y
        }
        return ab / sqrt(aa * bb)
    }

    @Test fun rainIsScatteredWithoutDiagonalLinesOrEvenSpacing() {
        val initial = TitanScene.rain(w, h, 0f, emptyList())
        assertEquals(22, TitanScene.RAIN_DROPS)
        assertEquals(22, initial.size)

        // Pool several moments: with only 22 drops, one random frame can show a chance correlation.
        val indices = ArrayList<Float>()
        val xs = ArrayList<Float>()
        val ys = ArrayList<Float>()
        for (k in 0 until 20) {
            val drops = TitanScene.rain(w, h, k * 1.37f, emptyList())
            assertEquals(22, drops.size)
            for (i in drops.indices) {
                indices += i.toFloat()
                xs += drops[i].x / w
                ys += drops[i].y / h
            }
        }
        assertTrue(abs(correlation(indices, xs)) < 0.2, "x correlates with index over time")
        assertTrue(abs(correlation(xs, ys)) < 0.2, "rain forms a diagonal band: ${correlation(xs, ys)}")

        val gaps = initial.zipWithNext { a, b -> abs(b.x - a.x) / w }
        val mean = gaps.average()
        val deviation = sqrt(gaps.map { (it - mean) * (it - mean) }.average())
        assertTrue(deviation > 0.08, "consecutive drops are evenly spaced: ${gaps}")
        val sortedGaps = initial.map { it.x / w }.sorted().zipWithNext { a, b -> b - a }
        assertTrue(sortedGaps.max() - sortedGaps.min() > 0.06f, "spatial spacing is too even: ${sortedGaps}")
        assertTrue(xs.any { it < 0.25f } && xs.any { it > 0.75f })
    }

    @Test fun rainIsDeterministicAndFallsAtVariedGentleSpeeds() {
        for ((width, height) in listOf(1024f to 768f, 390f to 844f)) {
            val a = TitanScene.rain(width, height, 0f, emptyList())
            assertEquals(a, TitanScene.rain(width, height, 0f, emptyList()))
            val b = TitanScene.rain(width, height, 0.05f, emptyList())
            val speeds = ArrayList<Float>()
            for (i in a.indices) {
                val d = a[i]
                val ratio = d.len / (height * 0.035f)
                assertTrue(ratio in 0.699f..1.301f, "length ${ratio}")
                assertTrue(d.alpha in (TitanScene.RAIN_ALPHA * 0.849f)..(TitanScene.RAIN_ALPHA * 1.151f))
                val dy = b[i].y - d.y
                val dx = b[i].x - d.x
                if (dy > 0f && dx <= 0f) {
                    val speed = dy / (0.05f * TitanScene.RAIN_SPEED * (height + 2f * d.len))
                    assertTrue(speed in 0.74f..1.26f, "speed ${speed}")
                    speeds += speed
                    // Every drop moves along the same slant.
                    assertEquals(-TitanScene.RAIN_SLANT, dx / dy, 0.01f)
                }
            }
            assertTrue(speeds.toSet().size > 10)
            assertTrue(a.map { it.len }.toSet().size > 10)
            assertTrue(a.map { it.alpha }.toSet().size > 10)
        }
    }

    @Test fun wrappedDropsReturnAtNewPositionsAndOnlyOffscreen() {
        val starts = Array(22) { ArrayList<Float>() }
        var previous = TitanScene.rain(w, h, 0f, emptyList())
        for (step in 1..4000) {
            val now = TitanScene.rain(w, h, step * 0.01f, emptyList())
            for (i in now.indices) {
                val a = previous[i]
                val b = now[i]
                assertTrue(b.y >= -b.len - 0.01f && b.y <= h + b.len + 0.01f, "${b}")
                if (b.y < a.y) {
                    assertTrue(a.y > h - 4f, "left the screen visibly at the bottom: ${a}")
                    assertTrue(b.y + b.len < 4f, "entered visibly below the top: ${b}")
                    starts[i] += b.x
                } else if (b.x > a.x) {
                    // Crossing a side edge: both ends of the jump are offscreen.
                    assertTrue(a.x < 4f, "jumped visibly from the left: ${a}")
                    assertTrue(b.x - b.len * TitanScene.RAIN_SLANT > w - 4f, "jumped visibly to the right: ${b}")
                }
            }
            previous = now
        }
        for (i in starts.indices) {
            assertTrue(starts[i].size >= 3, "drop ${i} did not wrap")
            assertTrue(starts[i].toSet().size > 1, "drop ${i} always returns to the same x")
        }
    }
}
