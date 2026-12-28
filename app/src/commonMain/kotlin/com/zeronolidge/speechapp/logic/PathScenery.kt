package com.zeronolidge.speechapp.logic

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/** Decorative extras on the green Path boards (Ruby's set, plus a sleeping baby titanoboa on about 1 board in 3). */
enum class DecorKind { CLOVER, FLOWERS_BLUE, FLOWERS_WHITE, FLOWERS_PINK, FERN, DANDELION_PUFF, BUTTERFLY, SNAKE }

/**
 * One decoration. [x], [y] and [radius] are in board cells; the item's drawn shape stays inside
 * the circle of [radius] around ([x], [y]).
 */
data class DecorItem(val kind: DecorKind, val x: Float, val y: Float, val radius: Float, val variant: Int = 0)

/** A very soft lighter or darker grass patch, in board cells. */
data class GrassPatch(val x: Float, val y: Float, val rx: Float, val ry: Float, val light: Boolean)

data class Scenery(val items: List<DecorItem>, val patches: List<GrassPatch>)

/**
 * Picks decorations for a Path board from a seed made of the board itself, so they stay put during
 * play, on rotation and on resize, but differ between puzzles. Items only go in empty grass: clear of
 * every stone (pale stones too), rings, Rory standing on any stone, and the board edge.
 */
object PathScenery {
    /** Half a stone: stones are 0.8 cells wide, so an item is at most 0.4 cells across. */
    const val MAX_RADIUS = 0.20f
    /** Snake on open grass: diameter about 0.6 of a stone (0.8 cell wide). */
    const val SNAKE_MAX_RADIUS = 0.24f
    /** Smallest item radius worth drawing (gaps between stones on full boards). */
    const val MIN_RADIUS = 0.10f
    private const val MARGIN = 0.04f

    fun seedOf(rows: Int, cols: Int, stones: Collection<Cell>, rings: Collection<Cell> = emptyList(), salt: Int = 0): Int {
        var h = 17 + salt * 131 + rows * 31 + cols
        for (c in stones.sortedWith(compareBy({ it.row }, { it.col }))) h = h * 37 + c.row * 7 + c.col + 1
        for (c in rings.sortedWith(compareBy({ it.row }, { it.col }))) h = h * 41 + c.row * 5 + c.col + 3
        return h
    }

    fun forLadder(p: LadderPuzzle): Scenery =
        place(p.rows, p.cols, p.stones, p.choices, seedOf(p.rows, p.cols, p.stones, p.choices, p.rung.ordinal + 1))

    /** Flower Path boards: no decorative flowers, no snake (word card), at most 1 butterfly (clover, ferns, grass patches + <=1 butterfly). */
    fun forFlower(rows: Int, cols: Int, stones: Set<Cell>, salt: Int): Scenery =
        place(rows, cols, stones, emptyList(), seedOf(rows, cols, stones, salt = 200 + salt), allowFlowers = false, allowSnake = false, maxButterflies = 1)

    /** Odd One Out boards: only clover and ferns, no butterflies or any other animal or object-like scenery. */
    fun forOdd(rows: Int, cols: Int, stones: Set<Cell>, salt: Int): Scenery {
        val sc = place(rows, cols, stones, emptyList(), seedOf(rows, cols, stones, salt = 200 + salt), allowFlowers = false, allowSnake = false, maxButterflies = 0)
        return sc.copy(items = sc.items.filter { it.kind == DecorKind.CLOVER || it.kind == DecorKind.FERN })
    }

    fun forPath(level: RobotLevel, pale: Set<Cell>): Scenery {
        val stones = (0 until level.rows).flatMap { r -> (0 until level.cols).map { c -> Cell(r, c) } }.filter { level.open(it) }.toSet() + pale
        return place(level.rows, level.cols, stones, emptyList(), seedOf(level.rows, level.cols, stones, salt = 50))
    }

    /** Signed distance from a point to an ellipse boundary (negative inside). */
    private fun ellipseDist(px: Float, py: Float, cx: Float, cy: Float, rx: Float, ry: Float): Float {
        val dx = px - cx; val dy = py - cy
        val k = hypot(dx / rx, dy / ry)
        if (k < 1e-6f) return -min(rx, ry)
        return hypot(dx, dy) * (1f - 1f / k)
    }

    private fun rectDist(px: Float, py: Float, x0: Float, x1: Float, y0: Float, y1: Float): Float {
        val dx = max(max(x0 - px, 0f), px - x1)
        val dy = max(max(y0 - py, 0f), py - y1)
        if (dx == 0f && dy == 0f) return -1f
        return hypot(dx, dy)
    }

    /** Largest item radius that fits at ([x], [y]) without touching anything. */
    fun clearance(x: Float, y: Float, rows: Int, cols: Int, stones: Set<Cell>, rings: Collection<Cell>): Float {
        var best = min(min(x, y), min(cols - x, rows - y)) - 0.04f
        for (s in stones) {
            // Stone oval 0.8 x 0.62 plus its white outline.
            best = min(best, ellipseDist(x, y, s.col + 0.5f, s.row + 0.5f, 0.435f, 0.345f) - MARGIN)
        }
        for (s in rings) {
            best = min(best, ellipseDist(x, y, s.col + 0.5f, s.row + 0.5f, 0.515f, 0.425f) - MARGIN)
        }
        for (s in stones) {
            // Rory standing on this stone: body, head and antenna.
            best = min(best, rectDist(x, y, s.col + 0.2f, s.col + 0.8f, s.row - 0.2f, s.row + 0.5f) - 0.02f)
        }
        return best
    }

    /** How far the soft edge of a drawn patch fades out past its ellipse (see drawScenery). */
    const val PATCH_FADE = 1.24f
    /** Clear grass kept between a light patch's faded edge and any stone's outline. */
    const val LIGHT_PATCH_MARGIN = 0.10f

    /** True when a light patch, including its soft faded edge, stays clear of every stone by the margin. */
    fun lightPatchClearOfStones(p: GrassPatch, stones: Set<Cell>): Boolean {
        val rx = p.rx * PATCH_FADE
        val ry = p.ry * PATCH_FADE
        val n = 72
        for (s in stones) {
            val cx = s.col + 0.5f
            val cy = s.row + 0.5f
            // Stone oval 0.8 x 0.62 plus its white outline, grown by the margin.
            val sx = 0.435f + LIGHT_PATCH_MARGIN
            val sy = 0.345f + LIGHT_PATCH_MARGIN
            if (hypot((cx - p.x) / rx, (cy - p.y) / ry) <= 1f) return false
            if (hypot((p.x - cx) / sx, (p.y - cy) / sy) <= 1f) return false
            for (k in 0 until n) {
                val a = k * 2f * PI.toFloat() / n
                val x = p.x + rx * cos(a)
                val y = p.y + ry * sin(a)
                if (hypot((x - cx) / sx, (y - cy) / sy) <= 1f) return false
                val x2 = cx + sx * cos(a)
                val y2 = cy + sy * sin(a)
                if (hypot((x2 - p.x) / rx, (y2 - p.y) / ry) <= 1f) return false
            }
        }
        return true
    }

    fun place(rows: Int, cols: Int, stones: Set<Cell>, rings: Collection<Cell>, seed: Int, allowFlowers: Boolean = true, allowSnake: Boolean = true, maxButterflies: Int = Int.MAX_VALUE): Scenery {
        val rnd = kotlin.random.Random(seed)
        data class Cand(val x: Float, val y: Float, val r: Float)
        val cands = mutableListOf<Cand>()
        val step = 0.04f
        var y = 0f
        while (y <= rows + 1e-4f) {
            var x = 0f
            while (x <= cols + 1e-4f) {
                val c = clearance(x, y, rows, cols, stones, rings)
                if (c >= MIN_RADIUS) cands += Cand(x, y, min(c, MAX_RADIUS))
                x += step
            }
            y += step
        }
        // Free grass area decides how many extras: 4 on tight boards, up to 9 on open ones.
        val free = cands.size
        val target = (4 + free / 220).coerceIn(4, 9)
        // Seeded order, favouring roomier spots a little.
        val order = cands.map { it to it.r + rnd.nextFloat() * 0.06f }.sortedByDescending { it.second }.map { it.first }
        val flowerDecor = setOf(DecorKind.FLOWERS_BLUE, DecorKind.FLOWERS_WHITE, DecorKind.FLOWERS_PINK, DecorKind.DANDELION_PUFF)
        val kinds = DecorKind.entries.filter { it != DecorKind.SNAKE && (allowFlowers || it !in flowerDecor) }.shuffled(rnd)
        val nonButterflyKinds = kinds.filter { it != DecorKind.BUTTERFLY }.ifEmpty { kinds }
        var butterflies = 0
        val items = mutableListOf<DecorItem>()
        for (c in order) {
            if (items.size >= target) break
            if (items.any { hypot(it.x - c.x, it.y - c.y) < it.radius + c.r + 0.08f }) continue
            var kind = kinds[items.size % kinds.size]
            if (kind == DecorKind.BUTTERFLY && butterflies >= maxButterflies) {
                kind = nonButterflyKinds[items.size % nonButterflyKinds.size]
            }
            if (kind == DecorKind.BUTTERFLY) butterflies++
            items += DecorItem(kind, c.x, c.y, c.r, rnd.nextInt(3))
        }
        // A baby titanoboa, curled up asleep, on about 1 board in 3 (seeded). It takes one item's place,
        // preferring a roomier spot, and there is never more than one.
        if (allowSnake && items.isNotEmpty() && rnd.nextInt(3) == 0) {
            val i = items.indices.maxByOrNull { items[it].radius } ?: 0
            // On open grass the snake may grow to about 0.6 of a stone (stone width 0.8 cell),
            // as long as it keeps the same clearance from stones, Rory, the edge and other items.
            val it0 = items[i]
            var room = clearance(it0.x, it0.y, rows, cols, stones, rings)
            items.forEachIndexed { j, o ->
                if (j != i) room = min(room, hypot(o.x - it0.x, o.y - it0.y) - o.radius - 0.08f)
            }
            items[i] = it0.copy(kind = DecorKind.SNAKE, radius = max(it0.radius, min(room, SNAKE_MAX_RADIUS)))
        }
        // Soft grass patches. Darker ones are only shading and may go anywhere, but lighter ones
        // stay out from under, and right next to, every stone (solid or pale), with a clear margin.
        val patches = mutableListOf<GrassPatch>()
        val nPatch = 4 + rnd.nextInt(3)
        for (i in 0 until nPatch) {
            val light = i % 2 == 0
            for (attempt in 0 until 60) {
                val px = rnd.nextFloat() * cols
                val py = rnd.nextFloat() * rows
                val rx = 0.45f + rnd.nextFloat() * 0.45f
                val patch = GrassPatch(px, py, rx, rx * 0.55f, light)
                if (!light || lightPatchClearOfStones(patch, stones)) {
                    patches += patch
                    break
                }
            }
        }
        return Scenery(items, patches)
    }
}
