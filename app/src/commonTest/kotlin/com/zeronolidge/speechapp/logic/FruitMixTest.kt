package com.zeronolidge.speechapp.logic

import com.zeronolidge.speechapp.logic.VoiceStories.FruitPicker
import kotlin.math.hypot
import kotlin.test.Test
import kotlin.test.assertTrue

class FruitMixTest {
    private val all = FruitMix.shown(true, 3, 5, 8, true, true)

    private fun fork(swirl: Float) = kotlin.math.cos(swirl) * 0.42f to kotlin.math.sin(swirl) * 0.42f

    @Test
    fun piecesDoNotShareOneTransformWhileMixing() {
        val a = FruitMix.poses(all, 0.6f, true, fork(0.6f).first, fork(0.6f).second).associateBy { it.id }
        val b = FruitMix.poses(all, 2.1f, true, fork(2.1f).first, fork(2.1f).second).associateBy { it.id }
        var changed = 0
        var pairs = 0
        val ids = all.map { it.id }
        for (i in ids.indices) for (j in i + 1 until ids.size) {
            val p = a.getValue(ids[i]); val q = a.getValue(ids[j])
            val r = b.getValue(ids[i]); val s = b.getValue(ids[j])
            val d0 = hypot(p.x - q.x, p.y - q.y)
            val d1 = hypot(r.x - s.x, r.y - s.y)
            pairs++
            if (kotlin.math.abs(d1 - d0) > 0.015f) changed++
        }
        assertTrue(changed > pairs / 3, "only $changed of $pairs pairwise distances changed")
        val bananas = all.filter { it.fruit == FruitPicker.Fruit.BANANA }.map { it.id }
        var bananaChanged = false
        for (i in bananas.indices) for (j in i + 1 until bananas.size) {
            val d0 = hypot(a.getValue(bananas[i]).x - a.getValue(bananas[j]).x, a.getValue(bananas[i]).y - a.getValue(bananas[j]).y)
            val d1 = hypot(b.getValue(bananas[i]).x - b.getValue(bananas[j]).x, b.getValue(bananas[i]).y - b.getValue(bananas[j]).y)
            if (kotlin.math.abs(d1 - d0) > 0.01f) bananaChanged = true
        }
        assertTrue(bananaChanged, "banana slices kept the same spacing")
    }

    @Test
    fun piecesStayInsideTheBowl() {
        for (k in 0..48) {
            val sw = k * 0.37f
            val f = fork(sw)
            val poses = FruitMix.poses(all, sw, true, f.first, f.second)
            for (pose in poses) {
                assertTrue(FruitMix.insideBowl(pose), "piece OUT left the bowl at swirl $sw")
            }
        }
    }

    @Test
    fun everyFruitHasATopLayerPieceAndBlueberriesStayScattered() {
        checkFrame("rest", FruitMix.poses(all, 0f, false, 0.42f, 0f))
        for (k in 0..120) {
            val sw = k * 0.15f
            val f = fork(sw)
            checkFrame("stir $sw", FruitMix.poses(all, sw, true, f.first, f.second))
        }
        for (k in 1..12) {
            val sw = k * 1.37f
            checkFrame("settled $sw", FruitMix.poses(all, sw, false, 0.42f, 0f, motion = 0f))
        }
    }

    private fun checkFrame(label: String, poses: List<FruitMix.Pose>, expected: List<FruitMix.Piece> = all) {
        val top = FruitMix.topLayer(poses)
        for (fruit in expected.map { it.fruit }.toSet()) {
            val count = top.count { it.fruit == fruit }
            assertTrue(count >= 1, "$label: $fruit has no top-layer piece")
            assertTrue(count >= 2, "$label: only $count $fruit pieces on the top layer")
        }
        if (expected.any { it.fruit == FruitPicker.Fruit.BLUEBERRY }) {
            val blue = top.count { it.fruit == FruitPicker.Fruit.BLUEBERRY }
            assertTrue(blue in 2..3, "$label: $blue blueberries on the top layer")
        }
    }

    @Test
    fun eachFruitTypeGetsATurnOnTop() {
        val leaders = mutableSetOf<FruitPicker.Fruit>()
        val exposedBlue = mutableSetOf<Int>()
        for (k in 0..120) {
            val sw = k * 0.15f
            val poses = FruitMix.poses(all, sw, true, fork(sw).first, fork(sw).second)
            leaders.add(poses.last { it.fruit != FruitPicker.Fruit.BLUEBERRY }.fruit)
            exposedBlue.addAll(FruitMix.topLayer(poses).filter { it.fruit == FruitPicker.Fruit.BLUEBERRY }.map { it.id })
        }
        for (f in all.map { it.fruit }.toSet().filter { it != FruitPicker.Fruit.BLUEBERRY }) {
            assertTrue(f in leaders, "$f never reached the top: $leaders")
        }
        assertTrue(exposedBlue.size >= 6, "blueberries did not take turns: $exposedBlue")
    }

    @Test
    fun smallerPickedSaladsAlsoKeepEveryFruitVisible() {
        val salads = listOf(
            FruitMix.shown(true, 3, 0, 8, true, false),
            FruitMix.shown(true, 0, 5, 8, false, true),
            FruitMix.shown(true, 3, 5, 0, false, false),
            FruitMix.shown(true, 0, 0, 8, true, true),
        )
        for (salad in salads) for (k in 0..20) {
            val sw = k * 0.7f
            val poses = FruitMix.poses(salad, sw, true, fork(sw).first, fork(sw).second)
            checkFrame("subset stir $sw", poses, salad)
            assertTrue(poses.all { FruitMix.insideBowl(it) }, "subset piece left the bowl")
        }
    }

    @Test
    fun movingTheForkNeverMakesFruitJump() {
        for (k in 1..30) {
            val sw = k * 0.53f
            val a = FruitMix.poses(all, sw, true, -0.45f, 0f).associateBy { it.id }
            val b = FruitMix.poses(all, sw, true, 0.45f, 0f).associateBy { it.id }
            val c = FruitMix.poses(all, sw + 0.02f, true, -0.45f, 0f).associateBy { it.id }
            for (id in a.keys) {
                val forkShift = hypot(a.getValue(id).x - b.getValue(id).x, a.getValue(id).y - b.getValue(id).y)
                val step = hypot(a.getValue(id).x - c.getValue(id).x, a.getValue(id).y - c.getValue(id).y)
                assertTrue(forkShift < 0.16f, "fork moved piece $id by $forkShift at $sw")
                assertTrue(step < 0.12f, "piece $id jumped $step at $sw")
            }
        }
        assertTrue(FruitMix.poses(all, 3f, true, 0f, 0f) == FruitMix.poses(all, 3f, true, 0f, 0f))
    }


    @Test
    fun fruitTypesStayInterleavedAndDoNotFollowTheSpoon() {
        for (k in 0..40) {
            val sw = k * 0.35f
            val f = fork(sw)
            val poses = FruitMix.poses(all, sw, k != 0, f.first, f.second, motion = if (k == 0) 0f else 1f)
            for (fruit in all.map { it.fruit }.toSet()) {
                val group = poses.filter { it.fruit == fruit }
                if (group.size < 2) continue
                var same = 0f
                var any = 0f
                for (p in group) {
                    var nearestSame = Float.MAX_VALUE
                    var nearestAny = Float.MAX_VALUE
                    for (q in poses) {
                        if (q.id == p.id) continue
                        val d = hypot(p.x - q.x, p.y - q.y)
                        if (d < nearestAny) nearestAny = d
                        if (q.fruit == fruit && d < nearestSame) nearestSame = d
                    }
                    same += nearestSame
                    any += nearestAny
                }
                same /= group.size
                any /= group.size
                assertTrue(
                    same >= any * 1.25f,
                    "swirl $sw: $fruit clusters (same-type neighbor $same vs any neighbor $any)",
                )
                val cx = group.map { it.x }.average().toFloat()
                val cy = group.map { it.y }.average().toFloat()
                val fromCenter = hypot(cx, cy)
                val fromSpoon = hypot(cx - f.first, cy - f.second)
                assertTrue(fromCenter < 0.32f, "swirl $sw: $fruit centroid is $fromCenter from the bowl center")
                assertTrue(fromSpoon > fromCenter, "swirl $sw: $fruit centroid follows the spoon")
            }
        }
    }

    @Test
    fun stoppingKeepsAMixedScatter() {
        val start = FruitMix.poses(all, 0f, false, 0.42f, 0f).associateBy { it.id }
        val stopped = FruitMix.poses(all, 3.4f, false, 0.42f, 0f).associateBy { it.id }
        val moved = all.count { piece ->
            val a = start.getValue(piece.id)
            val b = stopped.getValue(piece.id)
            hypot(a.x - b.x, a.y - b.y) > 0.04f
        }
        assertTrue(moved > all.size / 2, "stopped layout returned to the start: only $moved moved")
    }
}
