package com.zeronolidge.speechapp.ui.art

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import com.zeronolidge.speechapp.logic.Titan
import com.zeronolidge.speechapp.logic.TitanLook
import com.zeronolidge.speechapp.logic.TitanScene
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * test64: the paper art for Titan Slither. Every size comes from [TitanGeom] (the screen split into
 * three lanes, each a full third of its height), so phones and tablets draw the same scene.
 */
class TitanGeom(val w: Float, val h: Float) {
    /** Each lane's tap band: exactly a third of the screen. */
    val band = h / Titan.LANES
    /** The snake's middle line in lane [l] (a float between lanes while gliding). */
    fun laneY(l: Float) = band * l + band * 0.70f
    fun laneAt(y: Float): Int = (y / band).toInt().coerceIn(0, Titan.LANES - 1)
    /** The size unit: a lane's height, but no more than 0.62 of the width (a narrow phone). */
    val u = min(band, w * 0.62f)
    /** The snake's body radius (its thickest), and its head's. */
    val r = u * 0.12f
    val headR = r * 1.42f
    val headX = w * Titan.HEAD_X
    /** Rory riding, his box height (his face is the top 45% of it), and Bear's. */
    val roryH = u * 0.6f
    val roryW = roryH / 1.4f
    /** Rory's head width ("1.0H" for sizes): his screen-face head is 56% of his box width. */
    val roryHead = roryW * 0.56f
    val bearH = roryH * 0.74f
    val bearW = bearH / 1.4f
    val roryCx = headX - headR * 0.75f - roryW * 0.42f
    val bearCx = roryCx - roryW * 0.45f - bearW * 0.30f
    /** Word fish: at least 1.0H wide (1.35H). */
    val fishW = roryHead * 1.35f
    /** Where something [ahead] screen widths ahead of the head is. */
    fun xAt(ahead: Float) = headX + ahead * w
    /** Where a waiting word fish is drawn: its spot ahead of the head, kept whole on screen. */
    val fishWaitX get() = min(xAt(Titan.FISH_WAIT), w - fishW * 0.75f)
    /** The horizon: the far bank's foot. */
    val horizon = laneY(0f) - band * 0.42f

    /** How thick the body is [d] px behind the head (it tapers toward the tail). */
    fun bodyR(d: Float): Float {
        val len = max(headX + w * 0.12f, band * 4.5f)
        val f = (d / len).coerceIn(0f, 1f)
        return r * (1f - 0.62f * f.pow(1.6f))
    }
}

private val SnakeGreen = Color(0xFF5DAE4B)
private val SnakeDark = Color(0xFF3E8A33)
private val SnakeBelly = Color(0xFFD8ECB0)
private val SnakeSpot = Color(0xFFB4DE95)
private val Water = Color(0xFF5EB3C9)
private val WaterDeep = Color(0xFF3F94AE)

/** test67: one look's colours (lanes, buttons and the card spot never move). */
private class SwampLook(
    val skyTop: Color, val sky: Color, val tree: Color, val trunk: Color, val moss: Color,
    val bank: Color, val water: Color, val deep: Color,
)

private fun swampLook(look: TitanLook) = when (look) {
    TitanLook.SUNNY -> SwampLook(Color(0xFFCDEBF3), Color(0xFFCDEBF3), Color(0xFF6E9E57), Color(0xFF8D6E63), Color(0xFFA9C79A), Color(0xFF7FB069), Water, WaterDeep)
    TitanLook.RAINY -> SwampLook(Color(0xFFAFC2CF), Color(0xFFC6D4DD), Color(0xFF6A9161), Color(0xFF7E675C), Color(0xFF9DB79A), Color(0xFF739F68), Color(0xFF5AA7BC), Color(0xFF3F8EA6))
    // Sunset: the orange is in the sky (and warm glints); the water stays teal.
    TitanLook.SUNSET -> SwampLook(Color(0xFFFFB877), Color(0xFFFFDDA6), Color(0xFF6C9450), Color(0xFF8A6656), Color(0xFFB3C48E), Color(0xFF79A85F), Water, WaterDeep)
    TitanLook.MISTY -> SwampLook(Color(0xFFD9E4E8), Color(0xFFE6EEF0), Color(0xFF86A986), Color(0xFF8F7C72), Color(0xFFBCCFB9), Color(0xFF8DB27E), Color(0xFF68B2C2), Color(0xFF4B9AAE))
    TitanLook.JUNGLE -> SwampLook(Color(0xFFBFE3C4), Color(0xFFD5EED6), Color(0xFF4E8D45), Color(0xFF7A5A43), Color(0xFF8FBF7A), Color(0xFF5E9E4F), Color(0xFF52ADB0), Color(0xFF3A9196))
}

/**
 * Sky, the far bank's swamp trees, and the river in three lanes (soft ripple lines between).
 * test67: [look] picks one of five scenes. Rain and fireflies are drawn here, behind everything
 * else, and kept off [keepOut] (the word card, Rory's close-up and Rory himself).
 */
fun DrawScope.titanSwamp(g: TitanGeom, scroll: Float, t: Float, look: TitanLook = TitanLook.SUNNY, keepOut: List<Titan.Box> = emptyList()) {
    val w = size.width
    val h = size.height
    val L = swampLook(look)
    drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(L.skyTop, L.sky), 0f, g.horizon), Offset.Zero, Size(w, g.horizon + 4f))
    if (look == TitanLook.SUNSET) {
        // A low friendly sun behind the trees.
        drawCircle(Color(0xFFFFE0A0), g.band * 0.30f, Offset(w * 0.78f, g.horizon - g.band * 0.12f))
        drawCircle(Color(0xFFFFC266), g.band * 0.22f, Offset(w * 0.78f, g.horizon - g.band * 0.12f))
    }
    if (look == TitanLook.RAINY) {
        // Soft paper clouds.
        for (k in 0 until 4) {
            val cx = ((k * 0.29f + 0.1f) * w - scroll * 0.1f * w) % (w * 1.2f)
            val x = if (cx < -w * 0.1f) cx + w * 1.2f else cx
            paperOval(Color(0xFFE8EEF2), Offset(x - g.band * 0.3f, g.horizon * 0.12f + (k % 2) * g.band * 0.05f), Size(g.band * 0.6f, g.band * 0.16f))
        }
    }
    // Far bank: a mossy strip with paper cypress trees, drifting slower than the water.
    val bankTop = g.horizon - g.band * 0.16f
    val par = (scroll * 0.35f * w)
    val treeGap = g.band * (if (look == TitanLook.JUNGLE) 0.42f else 0.62f)
    var i = -1
    while (true) {
        val x = i * treeGap - (par % treeGap)
        if (x > w + treeGap) break
        val k = ((i + (par / treeGap).toInt()) % 5 + 5) % 5
        val th = g.band * (0.42f + 0.08f * k) * (if (look == TitanLook.JUNGLE) 1.12f else 1f)
        paperRoundRect(L.trunk, Offset(x - g.band * 0.03f, bankTop - th * 0.55f), Size(g.band * 0.06f, th * 0.6f), CornerRadius(4f))
        paperOval(L.tree, Offset(x - th * 0.32f, bankTop - th), Size(th * 0.64f, th * 0.62f))
        drawLine(L.moss, Offset(x - th * 0.12f, bankTop - th * 0.5f), Offset(x - th * 0.14f, bankTop - th * 0.3f), 3f, cap = StrokeCap.Round)
        drawLine(L.moss, Offset(x + th * 0.15f, bankTop - th * 0.48f), Offset(x + th * 0.16f, bankTop - th * 0.32f), 3f, cap = StrokeCap.Round)
        i++
    }
    paperRect(L.bank, Offset(-10f, bankTop), Size(w + 20f, g.horizon - bankTop + 6f))
    if (look == TitanLook.MISTY) {
        // Soft mist bands over the far bank (never over the lanes' middles).
        for (k in 0 until 3) {
            val y = bankTop - g.band * (0.05f + k * 0.12f)
            val x = -((scroll * 0.2f * w + k * w * 0.3f) % w)
            drawOval(Color(0x66FFFFFF), Offset(x, y), Size(w * 0.9f, g.band * 0.12f))
            drawOval(Color(0x66FFFFFF), Offset(x + w, y), Size(w * 0.9f, g.band * 0.12f))
        }
    }
    // The river: deeper toward the front.
    drawRect(L.water, Offset(0f, g.horizon), Size(w, h - g.horizon))
    for (l in 0 until Titan.LANES) {
        val top = if (l == 0) g.horizon else g.band * l
        drawRect(if (l % 2 == 1) Color(0x10FFFFFF) else Color(0x0A003040), Offset(0f, top), Size(w, g.band * (l + 1) - top))
    }
    drawRect(L.deep.copy(alpha = 0.35f), Offset(0f, h - g.band * 0.35f), Size(w, g.band * 0.35f))
    // Lane edges: dashed paper ripples sliding with the river.
    val dash = g.band * 0.3f
    for (l in 1 until Titan.LANES) {
        val y = g.band * l
        var x = -(scroll * w % (dash * 2f))
        while (x < w) {
            drawLine(Color(0x55FFFFFF), Offset(x, y + 2f * sin(t * 2f + x * 0.02f)), Offset(x + dash, y + 2f * sin(t * 2f + (x + dash) * 0.02f)), 4f, cap = StrokeCap.Round)
            x += dash * 2f
        }
    }
    // Little ripples on the water (warm glints at sunset).
    val glint = if (look == TitanLook.SUNSET) Color(0x99FFD08A) else Color(0x40FFFFFF)
    for (k in 0 until 14) {
        val rx = ((k * 0.37f + 0.11f * (k % 3)) % 1f) * w * 1.2f - scroll * w % (w * 1.2f)
        val xx = (rx + w * 1.2f) % (w * 1.2f) - w * 0.1f
        val yy = g.horizon + (h - g.horizon) * ((k * 0.53f) % 1f)
        drawLine(glint, Offset(xx, yy), Offset(xx + g.band * 0.12f, yy), 3f, cap = StrokeCap.Round)
    }
    if (look == TitanLook.JUNGLE) {
        // The bottom bank, with mangrove roots arching up from it (all inside the bottom lane).
        val bankH = g.band * 0.07f
        val lane = Titan.LANES - 1
        val (top, _) = TitanScene.rootSpan(lane, g.band)
        // Sizes follow the lane but are capped by the screen width (tall phone lanes).
        val u = min(g.band, w * 0.24f)
        val gap = u * 1.25f
        var x = -(scroll * w % gap) - gap
        while (x < w + gap) {
            val k = ((x + scroll * w) / gap).toInt()
            val hgt = u * (0.22f + 0.06f * ((k % 3 + 3) % 3))
            val peak = max(top + u * 0.1f, h - bankH - hgt)
            val foot = h - bankH * 0.4f
            rootArch(Offset(x - gap * 0.05f, foot), Offset(x + gap * 0.5f, foot), peak, u * 0.1f)
            rootArch(Offset(x + gap * 0.2f, foot), Offset(x + gap * 0.68f, foot), peak + u * 0.06f, u * 0.085f)
            // A leafy tuft where the roots meet.
            val tx = x + gap * 0.33f
            jungleLeaf(Offset(tx, peak + u * 0.02f), u * 0.17f, -155f, Color(0xFF5DAA45))
            jungleLeaf(Offset(tx, peak + u * 0.02f), u * 0.19f, -100f, Color(0xFF4E9A3E))
            jungleLeaf(Offset(tx, peak + u * 0.02f), u * 0.17f, -35f, Color(0xFF66B24C))
            x += gap
        }
        paperRect(Color(0xFF6B8F47), Offset(-10f, h - bankH), Size(w + 20f, bankH + 10f))
        // Big jungle leaves hanging into the sky's corners (clear of the buttons' middles).
        for ((cx, ang) in listOf(w * 0.12f to 70f, w * 0.2f to 110f, w * 0.8f to 75f, w * 0.88f to 115f)) {
            jungleLeaf(Offset(cx, -g.band * 0.02f), min(g.band, w * 0.24f) * 0.26f, ang, Color(0xFF4E9A3E))
        }
    }
    if (look == TitanLook.RAINY) {
        // Sparse, slow rain and soft rings on the water, behind everything else.
        for (d in TitanScene.rain(w, h, t, keepOut)) {
            drawLine(Color(0x99FFFFFF), Offset(d.x, d.y), Offset(d.x - d.len * 0.15f, d.y + d.len), 2.5f, cap = StrokeCap.Round)
        }
        for (k in 0 until 6) {
            val ph = ((t * 0.5f + k * 0.37f) % 1f)
            val cx = ((k * 0.61f + 0.2f) % 1f) * w
            val cy = g.horizon + (h - g.horizon) * ((k * 0.43f + 0.15f) % 1f)
            if (keepOut.any { it.overlaps(Titan.Box(cx - 30f, cy - 10f, 60f, 20f), 6f) }) continue
            drawOval(Color.White.copy(alpha = 0.35f * (1f - ph)), Offset(cx - 14f - ph * 26f, cy - 4f - ph * 7f), Size(28f + ph * 52f, 8f + ph * 14f), style = Stroke(2f))
        }
    }
    if (look == TitanLook.MISTY) {
        // Slow, soft fireflies (warm yellow dots, never on the card or Rory's face).
        for (f in TitanScene.fireflies(w, h, g.horizon, t, keepOut)) {
            val a = 0.55f + 0.35f * sin(t * 1.6f + f.x * 0.01f)
            drawCircle(Color(0xFFFFF59D).copy(alpha = a * 0.35f), f.r * 2.6f, Offset(f.x, f.y))
            drawCircle(Color(0xFFFFEE58).copy(alpha = a), f.r, Offset(f.x, f.y))
        }
    }
}

/**
 * A brown paper mangrove root: a tapered arch from foot [a] up to [topY] and down to foot [b],
 * thickest over the top (like a prop root), with a white cut edge and a light top highlight.
 */
private fun DrawScope.rootArch(a: Offset, b: Offset, topY: Float, thick: Float) {
    val n = 28
    // The control height that puts the curve's peak at topY.
    val cy = a.y + (topY - a.y) / 0.75f
    fun pt(u: Float): Offset {
        val v = 1f - u
        val x = v * v * v * a.x + 3 * v * v * u * a.x + 3 * v * u * u * b.x + u * u * u * b.x
        val y = v * v * v * a.y + 3 * v * v * u * cy + 3 * v * u * u * cy + u * u * u * b.y
        return Offset(x, y)
    }
    val pts = List(n + 1) { pt(it / n.toFloat()) }
    val left = ArrayList<Offset>(); val right = ArrayList<Offset>()
    for (i in 0..n) {
        val p0 = pts[(i - 1).coerceAtLeast(0)]; val p1 = pts[(i + 1).coerceAtMost(n)]
        val dx = p1.x - p0.x; val dy = p1.y - p0.y
        val len = hypot(dx, dy).coerceAtLeast(0.001f)
        val nx = -dy / len; val ny = dx / len
        val u = i / n.toFloat()
        val w = thick * (0.55f + 0.6f * sin(PI.toFloat() * u)) / 2f
        left += Offset(pts[i].x + nx * w, pts[i].y + ny * w)
        right += Offset(pts[i].x - nx * w, pts[i].y - ny * w)
    }
    val path = Path().apply {
        moveTo(left[0].x, left[0].y)
        left.drop(1).forEach { lineTo(it.x, it.y) }
        right.asReversed().forEach { lineTo(it.x, it.y) }
        close()
    }
    drawPath(path, Color.White, style = Stroke(thick * 0.22f, join = StrokeJoin.Round))
    drawPath(path, Color(0xFF7A5634))
    val hi = Path().apply {
        val q = left.subList(n / 5, n * 4 / 5)
        moveTo(q[0].x, q[0].y)
        q.drop(1).forEach { lineTo(it.x, it.y) }
    }
    drawPath(hi, Color(0xFFA47B52), style = Stroke(thick * 0.18f, cap = StrokeCap.Round))
}

/** A jungle leaf (a pointed paper oval with a midrib), pointing along [angle] degrees. */
private fun DrawScope.jungleLeaf(c: Offset, len: Float, angle: Float, color: Color) {
    rotate(angle, c) {
        val p = Path().apply {
            moveTo(c.x, c.y)
            quadraticTo(c.x + len * 0.5f, c.y - len * 0.32f, c.x + len, c.y)
            quadraticTo(c.x + len * 0.5f, c.y + len * 0.32f, c.x, c.y)
            close()
        }
        drawPath(p, Color.White, style = Stroke(len * 0.05f, join = StrokeJoin.Round))
        drawPath(p, color)
        drawLine(Color(0x55FFFFFF), c, Offset(c.x + len * 0.9f, c.y), len * 0.03f, cap = StrokeCap.Round)
    }
}

/** test67 rainy look: a cluster of friendly mossy rocks. */
fun DrawScope.titanRocks(c: Offset, g: TitanGeom, t: Float, wob: Float) {
    val r = g.band * 0.16f
    rotate(wob, c) {
        val rocks = listOf(Offset(-r * 0.9f, r * 0.1f) to 0.9f, Offset(r * 0.7f, r * 0.15f) to 0.8f, Offset(0f, -r * 0.2f) to 1.1f)
        rocks.forEach { (o, s) ->
            val p = c + o
            paperOval(Color(0xFF8E9AA3), Offset(p.x - r * s, p.y - r * 0.75f * s), Size(r * 2f * s, r * 1.5f * s))
            drawOval(Color(0xFFA7B2BA), Offset(p.x - r * s * 0.6f, p.y - r * 0.6f * s), Size(r * 0.9f * s, r * 0.4f * s))
            // A moss cap.
            drawArc(Color(0xFF7CB342), 190f, 160f, true, Offset(p.x - r * s * 0.95f, p.y - r * 0.78f * s), Size(r * 1.9f * s, r * 0.9f * s))
        }
    }
    drawOval(Color(0x33FFFFFF), Offset(c.x - r * 2f, c.y + r * 0.55f), Size(r * 4f, r * 0.5f))
}

/** test67 jungle look: mangrove roots arching up from the water, all inside their lane. */
fun DrawScope.titanRoot(c: Offset, lane: Int, g: TitanGeom, wob: Float) {
    val (laneTop, feet) = TitanScene.rootSpan(lane, g.band)
    // On tall phone lanes keep the root a sensible size (still inside its lane).
    val u = min(g.band, size.width * 0.24f)
    val top = max(laneTop, feet - u * 0.77f)
    val half = u * 0.34f
    rotate(wob * 0.5f, Offset(c.x, feet)) {
        drawOval(Color(0x33FFFFFF), Offset(c.x - half * 1.25f, feet - g.band * 0.035f), Size(half * 2.5f, g.band * 0.07f))
        rootArch(Offset(c.x - half * 1.1f, feet), Offset(c.x + half * 0.3f, feet), top + (feet - top) * 0.12f, u * 0.11f)
        rootArch(Offset(c.x - half * 0.2f, feet), Offset(c.x + half * 1.1f, feet), top, u * 0.12f)
        rootArch(Offset(c.x - half * 0.7f, feet), Offset(c.x + half * 0.55f, feet), top + (feet - top) * 0.38f, u * 0.09f)
        // A little leafy tuft where they meet.
        jungleLeaf(Offset(c.x, top + u * 0.03f), u * 0.16f, -150f, Color(0xFF5DAA45))
        jungleLeaf(Offset(c.x, top + u * 0.03f), u * 0.16f, -30f, Color(0xFF4E9A3E))
    }
}

/**
 * The titanoboa: a long tapering green body along [centerY] (x to y, screen px) from the left
 * edge to the head at [TitanGeom.headX], light spots on its back, a pale belly, its lower third
 * under the water line; a big friendly head with round eyes and a small smile. [clipTop]: draw
 * only below that line (the strip that covers the riders' legs, so they sit on it).
 */
fun DrawScope.titanSnake(g: TitanGeom, centerY: (Float) -> Float, wobble: Float, t: Float, bodyOnlyFrom: Float? = null, bodyOnlyTo: Float? = null) {
    val step = 6f
    val xs = generateSequence(-g.w * 0.12f) { it + step }.takeWhile { it < g.headX }.toList() + g.headX
    fun rAt(x: Float) = g.bodyR(g.headX - x)
    // Offset along the spine's normal so a steep lane-change still has a thick rounded tube
    // (a vertical Y-only offset collapsed to a thin line on a tight bend).
    val tops = Array(xs.size) { Offset.Zero }
    val bottom = Array(xs.size) { Offset.Zero }
    xs.forEachIndexed { i, x ->
        val y = centerY(x)
        val r = rAt(x)
        val x0 = xs[(i - 1).coerceAtLeast(0)]
        val x1 = xs[(i + 1).coerceAtMost(xs.lastIndex)]
        val dx = x1 - x0
        val dy = centerY(x1) - centerY(x0)
        val len = hypot(dx, dy).coerceAtLeast(0.001f)
        // Clockwise normal of the +x spine: (0, -1) on a flat stretch, so "top" is screen-up.
        val nx = dy / len
        val ny = -dx / len
        tops[i] = Offset(x + nx * r, y + ny * r)
        bottom[i] = Offset(x - nx * r, y - ny * r)
    }
    val top = Path()
    tops.forEachIndexed { i, p -> if (i == 0) top.moveTo(p.x, p.y) else top.lineTo(p.x, p.y) }
    val body = Path().apply {
        addPath(top)
        // Rounded neck into the head, using the last normal so the tube meets the oval.
        val hy = centerY(g.headX)
        val neck = tops.last() - Offset(g.headX, hy)
        lineTo(g.headX + g.r * 0.4f + neck.x * 0.2f, hy - g.r * 0.92f)
        lineTo(g.headX + g.r * 0.4f, hy + g.r * 0.92f)
        bottom.reversed().forEach { lineTo(it.x, it.y) }
        close()
    }
    val only = bodyOnlyFrom != null && bodyOnlyTo != null
    if (!only) {
        // Soft shadow on the water, then a white cut edge.
        translate(0f, g.r * 0.18f) { drawPath(body, Color(0x26000000)) }
        drawPath(body, Color.White, style = Stroke(5f, join = StrokeJoin.Round))
    }
    drawPath(body, SnakeGreen)
    // Back stripe (darker) and belly (lighter).
    val belly = Path()
    xs.forEachIndexed { i, _ ->
        val midX = (tops[i].x + bottom[i].x) * 0.5f
        val midY = (tops[i].y + bottom[i].y) * 0.5f
        val bx = midX + (bottom[i].x - midX) * 0.38f
        val by = midY + (bottom[i].y - midY) * 0.38f
        if (i == 0) belly.moveTo(bx, by) else belly.lineTo(bx, by)
    }
    bottom.reversed().forEach { belly.lineTo(it.x, it.y) }
    belly.close()
    drawPath(belly, SnakeBelly)
    // Light spots, fixed on the body (they ride along with it).
    var d = g.headR * 1.3f
    var k = 0
    while (d < g.headX + g.w * 0.12f) {
        val x = g.headX - d
        val rr = rAt(x)
        val y = centerY(x) - rr * (if (k % 2 == 0) 0.35f else 0.05f)
        drawOval(SnakeSpot, Offset(x - rr * 0.42f, y - rr * 0.22f), Size(rr * 0.84f, rr * 0.44f))
        drawOval(SnakeDark.copy(alpha = 0.5f), Offset(x - rr * 0.42f, y - rr * 0.22f), Size(rr * 0.84f, rr * 0.44f), style = Stroke(1.5f))
        d += rr * 1.45f
        k++
    }
    // The water line: its lower third under the river.
    val sub = Path()
    xs.forEachIndexed { i, _ ->
        val midX = (tops[i].x + bottom[i].x) * 0.5f
        val midY = (tops[i].y + bottom[i].y) * 0.5f
        val sx = midX + (bottom[i].x - midX) * 0.42f
        val sy = midY + (bottom[i].y - midY) * 0.42f
        if (i == 0) sub.moveTo(sx, sy) else sub.lineTo(sx, sy)
    }
    bottom.reversed().forEach { sub.lineTo(it.x, it.y + 3f) }
    sub.close()
    drawPath(sub, Water.copy(alpha = 0.62f))
    xs.forEachIndexed { i, _ ->
        if (i % 5 == 0) {
            val midX = (tops[i].x + bottom[i].x) * 0.5f
            val midY = (tops[i].y + bottom[i].y) * 0.5f
            val sx = midX + (bottom[i].x - midX) * 0.42f
            val sy = midY + (bottom[i].y - midY) * 0.42f
            drawLine(Color(0xAAFFFFFF), Offset(sx - 5f, sy), Offset(sx + 5f, sy + 1.5f * sin(t * 3f + i)), 2.5f, cap = StrokeCap.Round)
        }
    }
    if (only) return
    // The head: a big rounded paper head, a little lifted, nodding with any wobble.
    val hy = centerY(g.headX)
    val hc = Offset(g.headX + g.headR * 0.55f, hy - g.r * 0.25f)
    rotate(wobble * 8f, hc) {
        val hw = g.headR * 2.3f
        val hh = g.headR * 1.7f
        drawOval(Color.White, Offset(hc.x - hw / 2 - 2.5f, hc.y - hh / 2 - 2.5f), Size(hw + 5f, hh + 5f))
        paperOval(SnakeGreen, Offset(hc.x - hw / 2, hc.y - hh / 2), Size(hw, hh))
        drawOval(SnakeBelly, Offset(hc.x - hw * 0.30f, hc.y + hh * 0.08f), Size(hw * 0.78f, hh * 0.38f))
        drawOval(SnakeSpot, Offset(hc.x - hw * 0.25f, hc.y - hh * 0.38f), Size(hw * 0.28f, hh * 0.18f))
        // Big round eyes (the far one peeking behind), looking ahead.
        val er = g.headR * 0.42f
        val e1 = Offset(hc.x + hw * 0.08f, hc.y - hh * 0.30f)
        val e2 = Offset(hc.x + hw * 0.30f, hc.y - hh * 0.36f)
        for ((e, s) in listOf(e2 to 0.82f, e1 to 1f)) {
            drawCircle(SnakeDark, er * s + 3f, e)
            drawCircle(Color.White, er * s, e)
            drawCircle(Color(0xFF263238), er * s * 0.52f, e + Offset(er * s * 0.22f, er * s * 0.05f))
            drawCircle(Color.White, er * s * 0.18f, e + Offset(er * s * 0.06f, -er * s * 0.2f))
        }
        // Nostril and a small smile.
        drawCircle(SnakeDark, g.headR * 0.07f, Offset(hc.x + hw * 0.44f, hc.y - hh * 0.02f))
        drawArc(
            Color(0xFF2E5E28), 20f, 120f, false,
            Offset(hc.x + hw * 0.06f, hc.y - hh * 0.02f), Size(hw * 0.34f, hh * 0.3f),
            style = Stroke(g.headR * 0.09f, cap = StrokeCap.Round),
        )
        // The head's own ripple where it meets the water.
        drawLine(Color(0xCCFFFFFF), Offset(hc.x - hw * 0.35f, hc.y + hh * 0.48f), Offset(hc.x + hw * 0.5f, hc.y + hh * 0.46f), 3f, cap = StrokeCap.Round)
    }
}

/** A floating log, half under the water at the lane's water line, bobbing gently. */
fun DrawScope.titanLog(c: Offset, g: TitanGeom, t: Float, tilt: Float) {
    val lw = g.band * 0.62f
    val lh = g.band * 0.2f
    val y = c.y + sin(t * 2.2f) * 2f
    rotate(tilt, Offset(c.x, y)) {
        paperRoundRect(Color(0xFF8D6E63), Offset(c.x - lw / 2, y - lh / 2), Size(lw, lh), CornerRadius(lh / 2))
        drawLine(Color(0xFF6D4C41), Offset(c.x - lw * 0.35f, y - lh * 0.12f), Offset(c.x + lw * 0.25f, y - lh * 0.12f), 3f, cap = StrokeCap.Round)
        paperOval(Color(0xFFD7B48A), Offset(c.x + lw / 2 - lh * 0.55f, y - lh / 2), Size(lh * 0.55f, lh))
        drawOval(Color(0xFFA1887F), Offset(c.x + lw / 2 - lh * 0.42f, y - lh * 0.28f), Size(lh * 0.3f, lh * 0.56f), style = Stroke(2f))
        // a small leafy twig
        drawLine(Color(0xFF6D4C41), Offset(c.x - lw * 0.1f, y - lh / 2), Offset(c.x - lw * 0.02f, y - lh * 1.05f), 3f, cap = StrokeCap.Round)
        drawOval(Color(0xFF7CB342), Offset(c.x - lw * 0.02f, y - lh * 1.25f), Size(lh * 0.5f, lh * 0.3f))
    }
    // the water line across its lower half
    drawRect(Water.copy(alpha = 0.6f), Offset(c.x - lw / 2 - 4f, y + lh * 0.1f), Size(lw + 8f, lh * 0.5f))
    drawLine(Color(0xCCFFFFFF), Offset(c.x - lw / 2 - 6f, y + lh * 0.1f), Offset(c.x + lw / 2 + 6f, y + lh * 0.1f), 3f, cap = StrokeCap.Round)
}

/** A cluster of lily pads lying flat on the water, with a pink flower. */
fun DrawScope.titanLily(c: Offset, g: TitanGeom, t: Float) {
    val pw = g.band * 0.34f
    val ph = pw * 0.36f
    val pads = listOf(Offset(-pw * 0.55f, ph * 0.1f), Offset(pw * 0.35f, -ph * 0.15f), Offset(0f, ph * 0.55f))
    pads.forEachIndexed { i, o ->
        val p = c + o + Offset(0f, sin(t * 1.8f + i) * 1.5f)
        paperArc(Color(if (i == 1) 0xFF7CB342 else 0xFF8BC34A), 20f + i * 40f, 320f, true, Offset(p.x - pw / 2, p.y - ph / 2), Size(pw, ph))
        drawLine(Color(0xFF558B2F), p, p + Offset(pw * 0.3f, 0f), 2f)
    }
    val f = c + Offset(pw * 0.32f, -ph * 0.55f)
    for (k in 0 until 5) {
        val a = (k * 72f - 90f) * PI.toFloat() / 180f
        drawOval(Color(0xFFF48FB1), Offset(f.x + cos(a) * pw * 0.09f - pw * 0.07f, f.y + sin(a) * ph * 0.25f - pw * 0.07f), Size(pw * 0.14f, pw * 0.14f))
    }
    drawCircle(Color(0xFFFFE082), pw * 0.05f, f)
}

/** Vines hanging from an overhanging branch down to the water in lane [c]. */
fun DrawScope.titanVine(c: Offset, g: TitanGeom, t: Float, sway: Float) {
    val topY = c.y - g.band * 0.86f
    paperRoundRect(Color(0xFF6D4C41), Offset(c.x - g.band * 0.4f, topY - g.band * 0.06f), Size(g.band * 0.8f, g.band * 0.08f), CornerRadius(8f))
    for (k in -1..1) {
        val x0 = c.x + k * g.band * 0.13f
        val p = Path().apply {
            moveTo(x0, topY)
            val sw = (sin(t * 1.5f + k) * 4f + sway * 10f)
            quadraticTo(x0 + sw, (topY + c.y) / 2, x0 + sw * 0.5f, c.y - g.r * 0.1f)
        }
        drawPath(p, Color(0xFF558B2F), style = Stroke(5f, cap = StrokeCap.Round))
        for (j in 1..4) {
            val y = topY + (c.y - topY) * j / 5f
            val x = x0 + (sin(t * 1.5f + k) * 4f + sway * 10f) * (j / 5f) * 1.2f
            drawOval(Color(0xFF7CB342), Offset(x + (if (j % 2 == 0) 2f else -14f), y - 5f), Size(12f, 8f))
        }
    }
}

/** An orange fish (swimming, its back above water) with a little word-picture flag on its fin. */
fun DrawScope.titanFish(c: Offset, g: TitanGeom, t: Float, jump: Float, word: String? = null) {
    val fw = g.fishW
    val fh = fw * 0.5f
    val y = c.y - jump * g.band * 0.22f + sin(t * 4f) * 2f
    val body = Offset(c.x - fw / 2, y - fh / 2)
    // tail (pointing back, toward the snake: it swims ahead of us)
    val tail = Path().apply {
        moveTo(c.x - fw * 0.38f, y)
        lineTo(c.x - fw * 0.66f, y - fh * 0.42f)
        lineTo(c.x - fw * 0.66f, y + fh * 0.42f)
        close()
    }
    paperPath(tail, Color(0xFFFF8A3D))
    paperOval(Color(0xFFFFA65C), body, Size(fw, fh))
    drawOval(Color(0xFFFFE0B2), Offset(c.x - fw * 0.25f, y + fh * 0.02f), Size(fw * 0.6f, fh * 0.34f))
    drawCircle(Color.White, fh * 0.16f, Offset(c.x + fw * 0.26f, y - fh * 0.1f))
    drawCircle(Color(0xFF263238), fh * 0.09f, Offset(c.x + fw * 0.28f, y - fh * 0.1f))
    drawArc(Color(0xFF8D3B0A), 10f, 120f, false, Offset(c.x + fw * 0.3f, y - fh * 0.02f), Size(fw * 0.14f, fh * 0.2f), style = Stroke(2.5f, cap = StrokeCap.Round))
    // the little word flag on its back fin, with a tiny picture of that fish's word
    drawLine(Color(0xFF8D6E63), Offset(c.x - fw * 0.05f, y - fh * 0.45f), Offset(c.x - fw * 0.05f, y - fh * 1.15f), 3f, cap = StrokeCap.Round)
    val flag = Offset(c.x - fw * 0.05f, y - fh * 1.22f)
    val flagW = fw * 0.55f
    val flagH = fh * 0.52f
    paperRoundRect(Color(0xFFFFF8E1), flag, Size(flagW, flagH), CornerRadius(5f))
    if (word != null) {
        clipRect(flag.x + 2f, flag.y + 2f, flag.x + flagW - 2f, flag.y + flagH - 2f) {
            titanWordPic(word, Offset(flag.x + 3f, flag.y + 3f), flagW - 6f, flagH - 6f, t)
        }
    }
    if (jump < 0.05f) {
        drawRect(Water.copy(alpha = 0.55f), Offset(c.x - fw * 0.7f, y + fh * 0.18f), Size(fw * 1.4f, fh * 0.4f))
        drawLine(Color(0xCCFFFFFF), Offset(c.x - fw * 0.7f, y + fh * 0.18f), Offset(c.x + fw * 0.6f, y + fh * 0.18f), 3f, cap = StrokeCap.Round)
    } else {
        // splash drops
        for (k in 0 until 4) drawCircle(Color(0xCCFFFFFF), 4f, Offset(c.x - fw * 0.4f + k * fw * 0.25f, c.y - jump * fh * (0.4f + 0.3f * (k % 2))))
    }
}

/** Speed lines and spray behind the snake during a burst ([k] 0..1 strength). */
fun DrawScope.titanBurst(g: TitanGeom, centerY: (Float) -> Float, k: Float, t: Float) {
    if (k <= 0f) return
    for (i in 0 until 6) {
        val x = g.headX - g.w * (0.1f + 0.12f * i) - (t * 900f % (g.w * 0.12f))
        val y = centerY(g.headX) - g.r * 1.6f + i % 3 * g.r * 1.4f
        drawLine(Color.White.copy(alpha = 0.9f * k), Offset(x, y), Offset(x - g.w * 0.1f, y), g.r * 0.22f, cap = StrokeCap.Round)
    }
    val hy = centerY(g.headX)
    // the bow wave: a white wake fanning back from the snout
    val nose = Offset(g.headX + g.headR * 1.7f, hy + g.r * 0.5f)
    for (s in listOf(-1f, 1f)) drawLine(Color.White.copy(alpha = 0.85f * k), nose, nose + Offset(-g.w * 0.22f, s * g.r * 0.9f + g.r * 0.3f), g.r * 0.16f, cap = StrokeCap.Round)
    for (i in 0 until 5) {
        val a = i / 4f
        drawCircle(Color.White.copy(alpha = 0.8f * k), g.r * 0.18f, Offset(g.headX + g.headR * (1.6f + 0.3f * sin(t * 20f + i)), hy + g.r * (0.6f - a * 1.4f)))
    }
}

/**
 * A paper school bus seen from the side, [len] px long (body, windows, wheels on the ground at
 * [ground]); about 40 feet, the same as the titanoboa beside it.
 */
fun DrawScope.titanBus(left: Float, ground: Float, len: Float) {
    val bh = len * 0.25f
    val wheelR = bh * 0.17f
    val top = ground - wheelR - bh
    paperRoundRect(Color(0xFFFFC107), Offset(left, top), Size(len, bh), CornerRadius(bh * 0.18f))
    drawRect(Color(0xFF263238), Offset(left, top + bh * 0.62f), Size(len, bh * 0.05f))
    val n = 8
    val ww = len * 0.075f
    for (i in 0 until n) {
        val x = left + len * 0.04f + i * (len * 0.86f / n)
        drawRoundRect(Color(0xFFB3E5FC), Offset(x, top + bh * 0.14f), Size(ww, bh * 0.32f), CornerRadius(4f))
    }
    drawRoundRect(Color(0xFF90A4AE), Offset(left + len * 0.93f, top + bh * 0.14f), Size(len * 0.05f, bh * 0.6f), CornerRadius(4f))
    for (x in listOf(left + len * 0.17f, left + len * 0.8f)) {
        drawCircle(Color(0xFF37474F), wheelR, Offset(x, ground - wheelR))
        drawCircle(Color(0xFFB0BEC5), wheelR * 0.45f, Offset(x, ground - wheelR))
    }
}

/**
 * The titanoboa laid out straight on the bank for measuring, [len] px from tail tip to snout,
 * its middle line at [y] (a gentle S at the tail; the measured length is the straight run).
 */
fun DrawScope.titanLaidOut(left: Float, y: Float, len: Float) {
    val r = len * 0.04f
    val body = Path()
    val pts = (0..60).map { i ->
        val f = i / 60f
        Offset(left + f * (len - r * 2.4f), y + sin(f * PI.toFloat() * 3f) * r * 0.25f) to r * (0.25f + 0.75f * min(1f, f * 2.5f))
    }
    pts.forEachIndexed { i, (p, rr) -> if (i == 0) body.moveTo(p.x, p.y - rr) else body.lineTo(p.x, p.y - rr) }
    pts.asReversed().forEach { (p, rr) -> body.lineTo(p.x, p.y + rr) }
    body.close()
    drawPath(body, Color.White, style = Stroke(5f, join = StrokeJoin.Round))
    drawPath(body, SnakeGreen)
    pts.forEachIndexed { i, (p, rr) -> if (i % 5 == 2) drawOval(SnakeSpot, Offset(p.x - rr * 0.5f, p.y - rr * 0.55f), Size(rr, rr * 0.5f)) }
    val hx = left + len - r * 1.3f
    drawOval(Color.White, Offset(hx - r * 1.4f - 2f, y - r * 1.1f - 2f), Size(r * 2.8f + 4f, r * 2.2f + 4f))
    paperOval(SnakeGreen, Offset(hx - r * 1.4f, y - r * 1.1f), Size(r * 2.8f, r * 2.2f))
    drawCircle(Color.White, r * 0.45f, Offset(hx + r * 0.1f, y - r * 0.4f))
    drawCircle(Color(0xFF263238), r * 0.24f, Offset(hx + r * 0.2f, y - r * 0.38f))
    drawArc(Color(0xFF2E5E28), 20f, 120f, false, Offset(hx - r * 0.1f, y - r * 0.1f), Size(r * 1.1f, r * 0.7f), style = Stroke(r * 0.12f, cap = StrokeCap.Round))
}


/**
 * The big picture on a word card: each drawing cues exactly one word (the letters are optional
 * decoration, never the thing a toddler has to read).
 */
fun DrawScope.titanWordPic(word: String, box: Offset, w: Float, h: Float, time: Float = 0f) {
    val c = Offset(box.x + w / 2f, box.y + h / 2f)
    // test67: the new paper pictures (sun, sand, ... and the redrawn swim) are drawables.
    TitanPics.get("w_$word")?.let { drawPicFit(it, box, w, h); return }
    when (word) {
        "big" -> {
            // One big fish next to a tiny one: same orange fill and dark outline, the tiny
            // fish about a third as wide, both sitting on the same baseline.
            fun fish(left: Float, baseline: Float, totalW: Float, color: Color, outline: Color) {
                val fw = totalW / 1.16f
                val fh = fw * 0.55f
                val at = Offset(left + fw * 0.66f, baseline - fh / 2f)
                val tail = Path().apply {
                    moveTo(at.x - fw * 0.38f, at.y)
                    lineTo(at.x - fw * 0.66f, at.y - fh * 0.42f)
                    lineTo(at.x - fw * 0.66f, at.y + fh * 0.42f)
                    close()
                }
                paperPath(tail, color)
                paperOval(color, Offset(at.x - fw / 2, at.y - fh / 2), Size(fw, fh))
                val stroke = max(1.5f, totalW * 0.03f)
                drawPath(tail, outline, style = Stroke(stroke, join = StrokeJoin.Round))
                drawOval(outline, Offset(at.x - fw / 2, at.y - fh / 2), Size(fw, fh), style = Stroke(stroke))
                drawCircle(Color.White, fh * 0.16f, Offset(at.x + fw * 0.22f, at.y - fh * 0.08f))
                drawCircle(Color(0xFF263238), fh * 0.09f, Offset(at.x + fw * 0.24f, at.y - fh * 0.08f))
            }
            val fill = Color(0xFFE65100)
            val outline = Color(0xFF4E1C00)
            val bigW = w * 0.70f
            val tinyW = bigW / 3f
            val gap = (w - bigW - tinyW).coerceAtLeast(w * 0.05f) * 0.35f + w * 0.04f
            val left = box.x + (w - bigW - gap - tinyW) / 2f
            val baseline = c.y + h * 0.12f
            fish(left, baseline, bigW, fill, outline)
            fish(left + bigW + gap, baseline, tinyW, fill, outline)
        }
        "tail" -> drawSideSnake(box, w, h, time, SideSnake.TAIL)
        "sss" -> drawSideSnake(box, w, h, time, SideSnake.SSS)
        "fish" -> {
            val fw = w * 0.7f
            val fh = fw * 0.5f
            val at = c
            val tail = Path().apply {
                moveTo(at.x - fw * 0.38f, at.y)
                lineTo(at.x - fw * 0.66f, at.y - fh * 0.42f)
                lineTo(at.x - fw * 0.66f, at.y + fh * 0.42f)
                close()
            }
            paperPath(tail, Color(0xFFFF8A3D))
            paperOval(Color(0xFFFFA65C), Offset(at.x - fw / 2, at.y - fh / 2), Size(fw, fh))
            drawCircle(Color.White, fh * 0.16f, Offset(at.x + fw * 0.26f, at.y - fh * 0.1f))
            drawCircle(Color(0xFF263238), fh * 0.09f, Offset(at.x + fw * 0.28f, at.y - fh * 0.1f))
        }
        "swim" -> {
            // The action: a fish half in the water, with a ripple wake, splash and bubble trail.
            val waterY = c.y + h * 0.06f
            val fw = w * 0.58f
            val fh = fw * 0.5f
            val at = Offset(c.x + w * 0.08f, waterY - fh * 0.08f)
            // wake and ripples, drawn first so the fish sits on top
            for (i in 0..3) {
                val rw = w * (0.16f - i * 0.025f)
                drawArc(Color(0xFF4E8EA3), 200f, 140f, false,
                    Offset(at.x - fw * 0.7f - i * w * 0.07f - rw, waterY - h * 0.04f),
                    Size(rw * 2f, h * 0.10f), style = Stroke(2.5f, cap = StrokeCap.Round))
            }
            for (i in 0..4) {
                val bx = box.x + w * 0.08f + i * w * 0.07f
                val by = waterY - h * 0.16f - (i % 3) * h * 0.06f
                drawCircle(Color(0xAAFFFFFF), h * (0.035f - i * 0.003f), Offset(bx, by))
                drawCircle(Color(0xFF90CAF9).copy(alpha = 0.5f), h * (0.035f - i * 0.003f), Offset(bx, by), style = Stroke(1.2f))
            }
            val tail = Path().apply {
                moveTo(at.x - fw * 0.38f, at.y)
                lineTo(at.x - fw * 0.66f, at.y - fh * 0.42f)
                lineTo(at.x - fw * 0.66f, at.y + fh * 0.42f)
                close()
            }
            paperPath(tail, Color(0xFF1E88E5))
            paperOval(Color(0xFF42A5F5), Offset(at.x - fw / 2, at.y - fh / 2), Size(fw, fh))
            drawCircle(Color.White, fh * 0.14f, Offset(at.x + fw * 0.22f, at.y - fh * 0.1f))
            drawCircle(Color(0xFF263238), fh * 0.08f, Offset(at.x + fw * 0.24f, at.y - fh * 0.1f))
            // waterline cuts across the fish (the lower half is in the water)
            drawRect(Color(0xAA5A9E6A), Offset(box.x, waterY), Size(w, box.y + h - waterY))
            drawLine(Color(0xCCE0F2F1), Offset(box.x + w * 0.04f, waterY), Offset(box.x + w * 0.96f, waterY), 3f, cap = StrokeCap.Round)
            // splash drops at the nose
            for (k in 0..3) {
                drawCircle(Color(0xEEFFFFFF), h * 0.03f, Offset(at.x + fw * 0.45f + k * w * 0.03f, waterY - h * 0.08f - (k % 2) * h * 0.05f))
            }
        }
        "snake" -> drawSideSnake(box, w, h, time, SideSnake.SNAKE)
        "swamp" -> {
            // Murky green water, reeds, cattails and a lily pad — no blue pool, no lollipop trees.
            val waterTop = c.y + h * 0.06f
            drawRect(Color(0xFF3E6B3C), Offset(box.x, waterTop), Size(w, box.y + h - waterTop))
            drawRect(Color(0x88324F2C), Offset(box.x, waterTop + h * 0.18f), Size(w, box.y + h - waterTop - h * 0.18f))
            drawLine(Color(0xAA8FBC6E), Offset(box.x, waterTop), Offset(box.x + w, waterTop), 3f, cap = StrokeCap.Round)
            // reeds
            for (i in 0..4) {
                val x = box.x + w * (0.08f + i * 0.08f)
                val top = box.y + h * (0.10f + (i % 3) * 0.06f)
                drawLine(Color(0xFF2E7D32), Offset(x, waterTop + h * 0.08f), Offset(x - w * 0.01f, top), max(2.5f, w * 0.018f), cap = StrokeCap.Round)
                drawLine(Color(0xFF66BB6A), Offset(x + w * 0.02f, waterTop + h * 0.06f), Offset(x + w * 0.04f, top + h * 0.08f), max(2f, w * 0.014f), cap = StrokeCap.Round)
            }
            // cattails
            for (i in 0..1) {
                val x = box.x + w * (0.62f + i * 0.16f)
                val top = box.y + h * (0.12f + i * 0.04f)
                drawLine(Color(0xFF6D4C41), Offset(x, waterTop + h * 0.1f), Offset(x, top), max(3f, w * 0.02f), cap = StrokeCap.Round)
                paperRoundRect(Color(0xFF8D4E2A), Offset(x - w * 0.035f, top), Size(w * 0.07f, h * 0.18f), CornerRadius(w * 0.03f))
            }
            // lily pad with a notch
            val lx = box.x + w * 0.38f
            val ly = waterTop + h * 0.10f
            val lr = w * 0.16f
            paperOval(Color(0xFF7CB342), Offset(lx - lr, ly - lr * 0.45f), Size(lr * 2f, lr * 1.15f))
            val notch = Path().apply {
                moveTo(lx + lr * 0.15f, ly)
                lineTo(lx + lr * 1.05f, ly - lr * 0.2f)
                lineTo(lx + lr * 0.15f, ly + lr * 0.15f)
                close()
            }
            drawPath(notch, Color(0xFF3E6B3C))
        }
        else -> {}
    }
}


private enum class SideSnake { SNAKE, TAIL, SSS }

/**
 * One side-view S-snake for the snake, tail and sss cards (and their fish-flag mini pictures):
 * game green, light spots, pale belly, the same big googly eyes. [SideSnake.SNAKE] has a closed
 * smile and a small forked tongue; [SideSnake.TAIL] is the same bright snake with its tail tip
 * wagging, two motion lines and one arrow at the tip; [SideSnake.SSS] has an open mouth and
 * three air puffs, no tongue.
 */
private fun DrawScope.drawSideSnake(box: Offset, w: Float, h: Float, time: Float, kind: SideSnake) {
    val n = 90
    val freq = 1.4f
    val phase = 2.3f
    val wag = if (kind == SideSnake.TAIL) sin(time * 6.5f) * 0.040f else 0f
    val basePts = Array(n + 1) { i ->
        val t = i / n.toFloat()
        val x = 0.02f + t * 0.62f
        val y = 0.52f + 0.185f * sin(2f * PI.toFloat() * freq * t + phase)
        Offset(x, y)
    }
    fun tangent(pts: Array<Offset>, i: Int): Offset {
        val i0 = (i - 1).coerceAtLeast(0)
        val i1 = (i + 1).coerceAtMost(pts.lastIndex)
        val dx = pts[i1].x - pts[i0].x
        val dy = pts[i1].y - pts[i0].y
        val len = hypot(dx, dy).coerceAtLeast(0.0001f)
        return Offset(dx / len, dy / len)
    }
    val pts = Array(n + 1) { i ->
        val t = i / n.toFloat()
        val u = tangent(basePts, i)
        val px = -u.y
        val py = u.x
        val infl = (1f - t / 0.20f).coerceIn(0f, 1f).pow(1.3f)
        Offset(basePts[i].x + px * wag * infl, basePts[i].y + py * wag * infl)
    }
    // test67 (Ruby): a thicker body on every snake card.
    fun rad(t: Float) = 0.082f * t.pow(0.6f)

    val tops = Array(n + 1) { Offset.Zero }
    val bots = Array(n + 1) { Offset.Zero }
    val norms = Array(n + 1) { Offset.Zero }
    val tans = Array(n + 1) { Offset.Zero }
    for (i in 0..n) {
        val t = i / n.toFloat()
        val u = tangent(pts, i)
        val nx = u.y
        val ny = -u.x
        val r = rad(t)
        tops[i] = Offset(pts[i].x + nx * r, pts[i].y + ny * r)
        bots[i] = Offset(pts[i].x - nx * r, pts[i].y - ny * r)
        norms[i] = Offset(nx, ny)
        tans[i] = u
    }
    val neck = pts[n]
    val uEnd = tans[n]
    val nEnd = norms[n]
    val hc = Offset(neck.x + uEnd.x * 0.09f, neck.y + uEnd.y * 0.09f)
    val hw = 0.26f
    val hh = 0.20f
    val rn = rad(1f) * 0.62f
    val extTop = Offset(hc.x + nEnd.x * rn, hc.y + nEnd.y * rn)
    val extBot = Offset(hc.x - nEnd.x * rn, hc.y - nEnd.y * rn)
    val tip = pts[0]

    // Bounds hug the drawn snake (eyes, tongue, arrow, puffs) so it can fill ~75% of the card.
    val extras = mutableListOf<Offset>()
    extras += Offset(hc.x - 0.02f, hc.y - 0.15f) // googly eyes sit on top of the head
    extras += Offset(hc.x + hw * 0.50f + 0.08f, hc.y + hh * 0.16f) // tongue tip
    if (kind == SideSnake.TAIL) {
        extras += Offset(tip.x - 0.20f, tip.y + 0.22f) // the fat arrow, from below-left
        extras += Offset(tip.x - 0.12f, tip.y - 0.10f)
    }
    if (kind == SideSnake.SSS) {
        extras += Offset(hc.x + hw * 0.48f + 0.22f, hc.y - 0.12f)
        extras += Offset(hc.x + hw * 0.48f + 0.22f, hc.y + 0.10f)
    }
    var minX = Float.POSITIVE_INFINITY
    var maxX = Float.NEGATIVE_INFINITY
    var minY = Float.POSITIVE_INFINITY
    var maxY = Float.NEGATIVE_INFINITY
    fun include(p: Offset) {
        minX = min(minX, p.x); maxX = max(maxX, p.x)
        minY = min(minY, p.y); maxY = max(maxY, p.y)
    }
    tops.forEach(::include)
    bots.forEach(::include)
    extras.forEach(::include)
    val dw = (maxX - minX).coerceAtLeast(0.01f)
    val dh = (maxY - minY).coerceAtLeast(0.01f)
    // About 75% of the card: the picture box is the top 88% of the card.
    val fill = 0.94f
    val scale = min(w * fill / dw, h * fill / dh)
    val ox = box.x + (w - dw * scale) / 2f - minX * scale
    val oy = box.y + (h - dh * scale) / 2f - minY * scale
    fun P(p: Offset) = Offset(ox + p.x * scale, oy + p.y * scale)

    val body = Path()
    val bodyTop = tops.toList() + extTop
    val bodyBot = bots.toList() + extBot
    bodyTop.forEachIndexed { i, p ->
        val q = P(p)
        if (i == 0) body.moveTo(q.x, q.y) else body.lineTo(q.x, q.y)
    }
    bodyBot.asReversed().forEach { p ->
        val q = P(p)
        body.lineTo(q.x, q.y)
    }
    body.close()

    val headC = P(hc)
    val headW = hw * scale
    val headH = hh * scale
    val ow = max(2.2f, 0.012f * scale)
    // White cut edge of body and head, then green on top so the neck joins cleanly.
    drawPath(body, Color.White, style = Stroke(ow * 2f, join = StrokeJoin.Round, cap = StrokeCap.Round))
    drawOval(Color.White, Offset(headC.x - headW / 2f - ow, headC.y - headH / 2f - ow), Size(headW + ow * 2f, headH + ow * 2f))
    drawPath(body, SnakeGreen)
    drawOval(SnakeGreen, Offset(headC.x - headW / 2f, headC.y - headH / 2f), Size(headW, headH))

    val belly = Path()
    for (i in 0..n) {
        val mx = (tops[i].x + bots[i].x) * 0.5f
        val my = (tops[i].y + bots[i].y) * 0.5f
        val bx = mx + (bots[i].x - mx) * 0.34f
        val by = my + (bots[i].y - my) * 0.34f
        val q = P(Offset(bx, by))
        if (i == 0) belly.moveTo(q.x, q.y) else belly.lineTo(q.x, q.y)
    }
    for (i in n downTo 0) {
        val q = P(bots[i])
        belly.lineTo(q.x, q.y)
    }
    belly.close()
    drawPath(belly, SnakeBelly)

    // Spots all along the back (Ruby: a clearly spotted body).
    for (t in listOf(0.14f, 0.24f, 0.34f, 0.44f, 0.54f, 0.64f, 0.74f, 0.84f)) {
        val i = (t * n).toInt()
        val r = rad(t)
        if (r < 0.015f) continue
        val mid = pts[i]
        val up = norms[i]
        val sc = P(Offset(mid.x + up.x * r * 0.3f, mid.y + up.y * r * 0.3f))
        val sw = r * 0.46f * scale
        val sh = r * 0.30f * scale
        drawOval(SnakeSpot, Offset(sc.x - sw, sc.y - sh), Size(sw * 2f, sh * 2f))
    }

    // Chin and a spot on the back of the head, same as the titanoboa.
    drawOval(
        SnakeBelly,
        Offset(headC.x + 0.01f * scale, headC.y + 0.01f * scale),
        Size(hw * 0.46f * scale, hh * 0.42f * scale),
    )
    drawOval(
        SnakeSpot,
        Offset(headC.x - hw * 0.40f * scale, headC.y - hh * 0.16f * scale),
        Size(hw * 0.30f * scale, hh * 0.24f * scale),
    )

    fun eye(ex: Float, ey: Float, s: Float) {
        val er = 0.060f * s * scale
        val e = P(Offset(hc.x + ex, hc.y + ey))
        val ring = max(1.4f, 0.0055f * scale)
        drawCircle(SnakeDark, er + ring, e)
        drawCircle(Color.White, er, e)
        val pupil = e + Offset(er * 0.14f, er * 0.05f)
        drawCircle(Color(0xFF1E1E1E), er * 0.50f, pupil)
        drawCircle(Color.White, er * 0.20f, e + Offset(-er * 0.20f, -er * 0.32f))
    }
    eye(-0.01f, -0.075f, 0.86f)
    eye(0.055f, -0.058f, 1.05f)

    if (kind == SideSnake.SSS) {
        val m = P(Offset(hc.x + hw * 0.26f, hc.y + hh * 0.08f))
        drawOval(Color(0xFF60302A), m, Size(0.085f * scale, 0.065f * scale))
        drawOval(Color(0xFFBC4E4E), Offset(m.x + 0.018f * scale, m.y + 0.02f * scale), Size(0.050f * scale, 0.035f * scale))
        // test67 (Ruby): bigger, darker sss puffs.
        val puffs = listOf(
            Triple(0.08f, -0.01f, 1.0f),
            Triple(0.17f, -0.09f, 0.9f),
            Triple(0.17f, 0.07f, 0.85f),
        )
        for ((px, py, s) in puffs) {
            val q = P(Offset(hc.x + hw * 0.48f + px, hc.y + py))
            val rr = 0.05f * s * scale
            drawArc(
                Color(0xFF1F5A6E), 210f, 220f, false,
                Offset(q.x - rr, q.y - rr * 0.75f), Size(rr * 2f, rr * 1.5f),
                style = Stroke(max(3f, 0.014f * scale), cap = StrokeCap.Round),
            )
        }
    } else {
        val sm = P(Offset(hc.x + 0.02f, hc.y + 0.005f))
        drawArc(
            Color(0xFF2E5E28), 20f, 125f, false,
            Offset(sm.x, sm.y), Size(0.10f * scale, 0.06f * scale),
            style = Stroke(max(1.6f, 0.008f * scale), cap = StrokeCap.Round),
        )
        val mouth = P(Offset(hc.x + hw * 0.50f, hc.y + hh * 0.04f))
        val mid = P(Offset(hc.x + hw * 0.50f + 0.035f, hc.y + hh * 0.06f))
        val tip1 = P(Offset(hc.x + hw * 0.50f + 0.07f, hc.y - hh * 0.05f))
        val tip2 = P(Offset(hc.x + hw * 0.50f + 0.075f, hc.y + hh * 0.16f))
        val tw = max(1.5f, 0.0065f * scale)
        val tongue = Color(0xFFC62828)
        drawLine(tongue, mouth, mid, tw, cap = StrokeCap.Round)
        drawLine(tongue, mid, tip1, tw, cap = StrokeCap.Round)
        drawLine(tongue, mid, tip2, tw, cap = StrokeCap.Round)
    }

    if (kind == SideSnake.TAIL) {
        // test67 (Ruby): a thick SOLID orange arrow (about a quarter of the card wide), from
        // below-left pointing at the tail tip, and bold wiggle lines beside the tip.
        val end = P(Offset(tip.x - 0.015f, tip.y + 0.03f))
        val len = w * 0.25f
        val dir = Offset(0.62f, -0.78f)
        val start = Offset(end.x - dir.x * len, end.y - dir.y * len)
        val nrm = Offset(-dir.y, dir.x)
        val shaft = len * 0.16f
        val headL = len * 0.42f
        val headW = len * 0.36f
        val neckP = Offset(end.x - dir.x * headL, end.y - dir.y * headL)
        val arrow = Path().apply {
            moveTo(start.x + nrm.x * shaft, start.y + nrm.y * shaft)
            lineTo(neckP.x + nrm.x * shaft, neckP.y + nrm.y * shaft)
            lineTo(neckP.x + nrm.x * headW, neckP.y + nrm.y * headW)
            lineTo(end.x, end.y)
            lineTo(neckP.x - nrm.x * headW, neckP.y - nrm.y * headW)
            lineTo(neckP.x - nrm.x * shaft, neckP.y - nrm.y * shaft)
            lineTo(start.x - nrm.x * shaft, start.y - nrm.y * shaft)
            close()
        }
        drawPath(arrow, Color.White, style = Stroke(max(3f, len * 0.07f), join = StrokeJoin.Round))
        drawPath(arrow, Color(0xFFEF6C00))
        val motion = Color(0xFF2E6E37)
        val bold = max(3.5f, 0.016f * scale)
        for (off in listOf(-0.075f, 0.075f)) {
            val wig = Path()
            for (k in 0..12) {
                val u = k / 12f
                val q = P(Offset(tip.x - 0.10f + u * 0.07f, tip.y + off * (1f - u * 0.4f) + 0.012f * sin(u * 2f * PI.toFloat() * 1.5f)))
                if (k == 0) wig.moveTo(q.x, q.y) else wig.lineTo(q.x, q.y)
            }
            drawPath(wig, motion, style = Stroke(bold, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}


/**
 * test67: the Titan paper pictures (composeResources/drawable/titan_*.png), loaded once by the
 * Titan screen; keys drop the "titan_" prefix ("w_sun", "f04", "q_city").
 */
object TitanPics {
    /** State, so a picture drawn before it finished loading is redrawn once it arrives. */
    var map: Map<String, androidx.compose.ui.graphics.ImageBitmap> by androidx.compose.runtime.mutableStateOf(emptyMap())
    fun get(key: String) = map[key]?.takeIf { it.width > 1 }
}

/** [img] scaled to fit inside the box (keeping its shape), centred. */
fun DrawScope.drawPicFit(img: androidx.compose.ui.graphics.ImageBitmap, box: Offset, w: Float, h: Float) {
    val k = min(w / img.width, h / img.height)
    val dw = img.width * k
    val dh = img.height * k
    drawImage(
        img,
        dstOffset = androidx.compose.ui.unit.IntOffset((box.x + (w - dw) / 2f).toInt(), (box.y + (h - dh) / 2f).toInt()),
        dstSize = androidx.compose.ui.unit.IntSize(dw.toInt(), dh.toInt()),
        filterQuality = androidx.compose.ui.graphics.FilterQuality.High,
    )
}
