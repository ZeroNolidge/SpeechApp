package com.zeronolidge.speechapp.logic

import com.zeronolidge.speechapp.logic.VoiceStories.FruitPicker
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Fruit-salad bowl pieces. Each piece has its own place, swirl phase, radius and speed,
 * so a stir moves the pieces separately instead of sliding each fruit type as one block.
 * Coordinates are in bowl radii: the inside of the bowl is the unit disk.
 */
object FruitMix {
    const val DEFAULT_SEED = 44

    data class Piece(
        val id: Int,
        val fruit: FruitPicker.Fruit,
        val x: Float,
        val y: Float,
        val size: Float,
        val radiusFactor: Float,
        val speedFactor: Float,
        val phase: Float,
        /** Blueberries nestle beside this larger piece. -1 = free. */
        val host: Int = -1,
    )

    data class Pose(
        val id: Int,
        val fruit: FruitPicker.Fruit,
        val x: Float,
        val y: Float,
        val rotationDeg: Float,
        val depth: Float,
        val size: Float,
        val round: Boolean,
    )

    private fun p(
        id: Int,
        fruit: FruitPicker.Fruit,
        x: Float,
        y: Float,
        size: Float,
        host: Int = -1,
    ): Piece {
        val radiusFactor = 0.84f + 0.32f * ((id * 7) % 11) / 10f
        val speedFactor = 0.84f + 0.32f * ((id * 5) % 11) / 10f
        return Piece(id, fruit, x, y, size, radiusFactor, speedFactor, id * 2.399963f, host)
    }

    val pieces: List<Piece> = listOf(
        // Golden-angle slots over the whole bowl, with fruit types interleaved so
        // pieces of one type do not start next to each other.
        p(0, FruitPicker.Fruit.BANANA, -0.1214f, 0.4514f, 0.160f),
        p(1, FruitPicker.Fruit.BANANA, 0.5021f, 0.1834f, 0.160f),
        p(2, FruitPicker.Fruit.BANANA, -0.7664f, 0.0317f, 0.160f),
        p(3, FruitPicker.Fruit.BANANA, 0.5590f, -0.5563f, 0.160f),
        p(4, FruitPicker.Fruit.STRAWBERRY, -0.3830f, -0.0677f, 0.150f),
        p(5, FruitPicker.Fruit.STRAWBERRY, 0.2518f, -0.5381f, 0.150f),
        p(6, FruitPicker.Fruit.STRAWBERRY, 0.1861f, 0.5933f, 0.150f),
        p(7, FruitPicker.Fruit.GRAPE, 0.0253f, -0.2888f, 0.120f),
        p(8, FruitPicker.Fruit.GRAPE, 0.2087f, 0.2722f, 0.120f),
        p(9, FruitPicker.Fruit.GRAPE, -0.5609f, -0.3250f, 0.120f),
        p(10, FruitPicker.Fruit.GRAPE, 0.6580f, -0.1447f, 0.120f),
        p(11, FruitPicker.Fruit.GRAPE, -0.4016f, 0.5712f, 0.120f),
        p(12, FruitPicker.Fruit.ORANGE, 0.1297f, 0.0000f, 0.150f),
        p(13, FruitPicker.Fruit.ORANGE, -0.2314f, -0.4456f, 0.150f),
        p(14, FruitPicker.Fruit.ORANGE, -0.5224f, 0.2156f, 0.150f),
        p(15, FruitPicker.Fruit.ORANGE, 0.5695f, 0.4800f, 0.150f),
        p(16, FruitPicker.Fruit.APPLE, -0.1656f, 0.1517f, 0.150f),
        p(17, FruitPicker.Fruit.APPLE, 0.3628f, -0.2308f, 0.150f),
        p(18, FruitPicker.Fruit.APPLE, -0.0928f, -0.7159f, 0.150f),
        p(19, FruitPicker.Fruit.APPLE, -0.0374f, 0.8088f, 0.150f),
        p(20, FruitPicker.Fruit.BLUEBERRY, 0.2597f, 0.0000f, 0.072f, host = 12),
        p(21, FruitPicker.Fruit.BLUEBERRY, -0.7509f, -0.3250f, 0.072f, host = 9),
        p(22, FruitPicker.Fruit.BLUEBERRY, -0.5142f, 0.6362f, 0.072f, host = 11),
        p(23, FruitPicker.Fruit.BLUEBERRY, 0.0717f, -0.8109f, 0.072f, host = 18),
        p(24, FruitPicker.Fruit.BLUEBERRY, 0.2811f, 0.7578f, 0.072f, host = 6),
        p(25, FruitPicker.Fruit.BLUEBERRY, 0.7530f, -0.3092f, 0.072f, host = 10),
        p(26, FruitPicker.Fruit.BLUEBERRY, -0.3180f, 0.0449f, 0.072f, host = 4),
        p(27, FruitPicker.Fruit.BLUEBERRY, 0.7081f, 0.4000f, 0.072f, host = 15),
    )

    private val originalById = pieces.associateBy { it.id }
    private val blueberryOrder = intArrayOf(0, 4, 1, 5, 2, 6, 3, 7)
    private val largeFruits = listOf(
        FruitPicker.Fruit.BANANA, FruitPicker.Fruit.STRAWBERRY, FruitPicker.Fruit.GRAPE,
        FruitPicker.Fruit.ORANGE, FruitPicker.Fruit.APPLE,
    )
    private val sampleCos = FloatArray(25) { i -> if (i == 0) 0f else cos(((i - 1) % 12) * 2f * PI.toFloat() / 12f) }
    private val sampleSin = FloatArray(25) { i -> if (i == 0) 0f else sin(((i - 1) % 12) * 2f * PI.toFloat() / 12f) }
    private val sampleRad = FloatArray(25) { i -> if (i == 0) 0f else if (i <= 12) 0.55f else 0.85f }

    fun round(fruit: FruitPicker.Fruit) =
        fruit == FruitPicker.Fruit.BLUEBERRY || fruit == FruitPicker.Fruit.GRAPE

    fun shown(
        banana: Boolean,
        strawberry: Int,
        grapes: Int,
        blueberries: Int,
        orange: Boolean,
        apple: Boolean,
    ): List<Piece> {
        val counts = mapOf(
            FruitPicker.Fruit.BANANA to if (banana) 4 else 0,
            FruitPicker.Fruit.STRAWBERRY to strawberry.coerceIn(0, 3),
            FruitPicker.Fruit.GRAPE to grapes.coerceIn(0, 5),
            FruitPicker.Fruit.BLUEBERRY to blueberries.coerceIn(0, 8),
            FruitPicker.Fruit.ORANGE to if (orange) 4 else 0,
            FruitPicker.Fruit.APPLE to if (apple) 4 else 0,
        )
        val seen = mutableMapOf<FruitPicker.Fruit, Int>()
        return pieces.filter { piece ->
            val n = seen[piece.fruit] ?: 0
            seen[piece.fruit] = n + 1
            n < (counts[piece.fruit] ?: 0)
        }
    }

    private fun smooth(value: Float): Float {
        val t = value.coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    private data class Orbit(val x: Float, val y: Float, val delta: Float)

    private fun limit(x: Float, y: Float, size: Float): Pair<Float, Float> {
        val d = hypot(x, y)
        val lim = 0.98f - size
        return if (d > lim && d > 0f) Pair(x * lim / d, y * lim / d) else Pair(x, y)
    }

    private fun orbit(
        piece: Piece,
        swirl: Float,
        forkX: Float,
        forkY: Float,
        motion: Float,
    ): Orbit {
        val base = atan2(piece.y, piece.x)
        val br = hypot(piece.x, piece.y)
        val env = smooth(abs(swirl) / 0.8f)
        // Each piece drifts ahead and behind its neighbours without leaving the mound.
        var delta = swirl +
            (piece.speedFactor - 1f) / 0.65f * (sin(0.65f * swirl + piece.phase) - sin(piece.phase)) -
            0.05f * br * (1f - cos(swirl))
        var radius = br * (1f + (piece.radiusFactor - 1f) * 0.5f * env) +
            0.015f * env * motion * sin(swirl * 1.6f + piece.phase)
        radius = radius.coerceIn(0f, 0.98f - piece.size)

        // The fork carries nearby fruit a little farther along; pieces at the edge respond less.
        // This is a bounded offset, so moving the fork never rewrites the whole trajectory.
        val px = cos(base + delta) * radius
        val py = sin(base + delta) * radius
        val d2 = (px - forkX) * (px - forkX) + (py - forkY) * (py - forkY)
        // Small falloff and a small nudge: the spoon pushes nearby pieces and releases them,
        // instead of carrying a whole fruit type along with it.
        val near = exp(-d2 / 0.055f)
        val edge = 1f - 0.65f * radius.coerceIn(0f, 1f)
        delta += env * motion * 0.028f * near * edge
        return Orbit(cos(base + delta) * radius, sin(base + delta) * radius, delta)
    }

    /**
     * [swirl] is the stir angle. [motion] eases the small wobbles and bobbing to rest after stirring.
     * [seed] changes the individual phases deterministically.
     */
    fun poses(
        shown: List<Piece>,
        swirl: Float,
        mixing: Boolean,
        forkX: Float,
        forkY: Float,
        motion: Float = 1f,
        seed: Int = DEFAULT_SEED,
    ): List<Pose> {
        val sw = swirl
        val env = smooth(abs(sw) / 0.8f)
        val byId = shown.associateBy { it.id }
        val large = shown.filter { it.fruit != FruitPicker.Fruit.BLUEBERRY }
        val berries = shown.filter { it.fruit == FruitPicker.Fruit.BLUEBERRY }
        val orbits = HashMap<Int, Orbit>()
        for (piece in large) orbits[piece.id] = orbit(piece, sw, forkX, forkY, motion)

        // One blueberry slips beneath the fruit before another rises, leaving 2 or 3 on top.
        val exposure = HashMap<Int, Float>()
        if (berries.size <= 3) {
            for (b in berries) exposure[b.id] = 1f
        } else {
            val order = blueberryOrder.map { 20 + it }.filter { it in byId }
            val n = order.size
            val q = abs(sw) / 1.55f
            val turn = floor(q).toInt()
            val u = q - turn
            for (id in order) exposure[id] = 0f
            for (j in 0 until 3) exposure[order[(turn + j) % n]] = 1f
            val leaving = order[turn % n]
            val entering = order[(turn + 3) % n]
            if (u < 0.5f) {
                exposure[leaving] = 1f - smooth(u / 0.5f)
            } else {
                exposure[leaving] = 0f
                exposure[entering] = smooth((u - 0.5f) / 0.5f)
            }
        }

        val usedHosts = berries.mapNotNull { if (it.host in byId) it.host else null }.toMutableSet()
        val hosts = HashMap<Int, Piece>()
        for (b in berries) {
            val preferred = byId[b.host]
            if (preferred != null) {
                hosts[b.id] = preferred
            } else if (large.isNotEmpty()) {
                val available = large.firstOrNull { it.id !in usedHosts }
                    ?: large[(b.id - 20) % large.size]
                hosts[b.id] = available
                usedHosts.add(available.id)
            }
        }

        // Each fruit type takes its turn rising to the top as the stir progresses.
        val presentTypes = largeFruits.filter { f -> large.any { it.fruit == f } }
        val cycle = abs(sw) / 1.25f
        val leadingType = if (presentTypes.isEmpty()) null else presentTypes[floor(cycle).toInt() % presentTypes.size]

        val hiddenBlue = ArrayList<Pose>()
        val exposedBlue = ArrayList<Pose>()
        val middle = ArrayList<Pose>()
        val seedOffset = if (seed == DEFAULT_SEED) 0f else (seed % 997) * 0.173f

        for (piece in shown) {
            val phase = piece.phase + seedOffset
            var x: Float
            var y: Float
            val isBlue = piece.fruit == FruitPicker.Fruit.BLUEBERRY
            val host = if (isBlue) hosts[piece.id] else null
            if (host != null) {
                val ho = orbits.getValue(host.id)
                val original = originalById.getValue(piece.host)
                val dx0 = piece.x - original.x
                val dy0 = piece.y - original.y
                val direction = atan2(dy0, dx0) + ho.delta +
                    0.10f * env * motion * sin(sw * 1.3f + phase)
                val e = exposure[piece.id] ?: 0f
                val tucked = host.size - piece.size * 0.40f
                val exposed = host.size + piece.size * 0.95f
                val distance = tucked + (exposed - tucked) * e
                x = ho.x + cos(direction) * distance
                y = ho.y + sin(direction) * distance
            } else {
                val o = orbits[piece.id] ?: orbit(piece, sw, forkX, forkY, motion)
                x = o.x
                y = o.y
            }
            val isRound = round(piece.fruit)
            if (isRound) y += 0.010f * env * motion * sin(sw * 2.1f + phase)
            val bounded = limit(x, y, piece.size)
            x = bounded.first
            y = bounded.second
            val rotation = if (isRound) 0f else
                20f * (sin(sw * 1.05f + phase) - sin(phase)) * 0.5f

            var depth = sin(phase + sw * 0.9f)
            if (!isBlue && piece.fruit == leadingType && sw > 0f) {
                // Lift the leading fruit type smoothly during its turn.
                depth += 1.6f * sin(PI.toFloat() * (cycle - floor(cycle)))
            }
            val pose = Pose(piece.id, piece.fruit, x, y, rotation, depth, piece.size, isRound)
            when {
                !isBlue -> middle.add(pose)
                (exposure[piece.id] ?: 0f) > 0.5f -> exposedBlue.add(pose)
                else -> hiddenBlue.add(pose)
            }
        }

        val orderBy = compareBy<Pose> { it.depth }.thenBy { it.id }
        val ordered = ArrayList<Pose>(shown.size)
        ordered.addAll(hiddenBlue.sortedWith(orderBy))
        ordered.addAll(middle.sortedWith(orderBy))
        ordered.addAll(exposedBlue)

        // Keep at least two pieces of every larger fruit clearly visible on the surface.
        fun visible(p: Pose): Boolean {
            val i = ordered.indexOfFirst { it.id == p.id }
            return coveredFrom(p, ordered, i + 1) < 0.40f
        }
        val ranked = presentTypes.sortedBy { f -> middle.count { it.fruit == f && visible(it) } }
        for (f in ranked) {
            val group = middle.filter { it.fruit == f }
            val wanted = minOf(2, group.size)
            for (attempt in 0 until wanted) {
                if (group.count { visible(it) } >= wanted) break
                val candidates = group.filter { !visible(it) }
                if (candidates.isEmpty()) break
                var best = candidates.first()
                var bestScore = -Float.MAX_VALUE
                for (candidate in candidates) {
                    var damage = 0f
                    for (o in ordered) {
                        if (o.id == candidate.id || hiddenBlue.any { it.id == o.id }) continue
                        val c = covered(o, candidate)
                        damage += c * if (o.fruit == FruitPicker.Fruit.BLUEBERRY) 3f else 1f
                    }
                    val score = -damage + candidate.depth.coerceIn(-1f, 1f) * 0.25f
                    if (score > bestScore) {
                        bestScore = score
                        best = candidate
                    }
                }
                ordered.removeAll { it.id == best.id }
                ordered.add(ordered.size - exposedBlue.size, best)
            }
        }
        return ordered.mapIndexed { i, pose -> pose.copy(depth = i.toFloat()) }
    }

    /** A piece is on the top layer when later pieces cover less than 45% of it. */
    fun topLayer(poses: List<Pose>): List<Pose> {
        val ordered = poses.sortedWith(compareBy<Pose> { it.depth }.thenBy { it.id })
        return ordered.filterIndexed { i, q -> coveredFrom(q, ordered, i + 1) < 0.45f }
    }

    private fun intersects(x: Float, y: Float, o: Pose): Boolean {
        val dx = x - o.x
        val dy = y - o.y
        val r = o.size * 0.95f
        return dx * dx + dy * dy < r * r
    }

    private fun far(a: Pose, b: Pose): Boolean {
        val dx = a.x - b.x
        val dy = a.y - b.y
        val r = a.size + b.size
        return dx * dx + dy * dy >= r * r
    }

    private fun covered(q: Pose, o: Pose): Float {
        if (far(q, o)) return 0f
        var hit = 0
        for (i in sampleRad.indices) {
            val x = q.x + sampleCos[i] * q.size * sampleRad[i]
            val y = q.y + sampleSin[i] * q.size * sampleRad[i]
            if (intersects(x, y, o)) hit++
        }
        return hit.toFloat() / sampleRad.size
    }

    private fun coveredFrom(q: Pose, ordered: List<Pose>, start: Int): Float {
        var hit = 0
        val nearby = ArrayList<Pose>()
        for (j in start until ordered.size) {
            if (!far(q, ordered[j])) nearby.add(ordered[j])
        }
        if (nearby.isEmpty()) return 0f
        for (i in sampleRad.indices) {
            val x = q.x + sampleCos[i] * q.size * sampleRad[i]
            val y = q.y + sampleSin[i] * q.size * sampleRad[i]
            for (o in nearby) {
                if (intersects(x, y, o)) {
                    hit++
                    break
                }
            }
        }
        return hit.toFloat() / sampleRad.size
    }

    fun insideBowl(pose: Pose): Boolean = hypot(pose.x, pose.y) + pose.size <= 1.001f
}
