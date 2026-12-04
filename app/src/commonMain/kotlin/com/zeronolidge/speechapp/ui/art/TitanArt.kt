package com.zeronolidge.speechapp.ui.art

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
import kotlin.math.PI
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

/** Sky, the far bank's swamp trees, and the river in three lanes (soft ripple lines between). */
fun DrawScope.titanSwamp(g: TitanGeom, scroll: Float, t: Float) {
    val w = size.width
    val h = size.height
    drawRect(Color(0xFFCDEBF3), Offset.Zero, Size(w, g.horizon + 4f))
    // Far bank: a mossy strip with paper cypress trees, drifting slower than the water.
    val bankTop = g.horizon - g.band * 0.16f
    val par = (scroll * 0.35f * w)
    val treeGap = g.band * 0.62f
    var i = -1
    while (true) {
        val x = i * treeGap - (par % treeGap)
        if (x > w + treeGap) break
        val k = ((i + (par / treeGap).toInt()) % 5 + 5) % 5
        val th = g.band * (0.42f + 0.08f * k)
        // Cypress: a trunk with a flared foot and a tall rounded crown, and hanging moss.
        paperRoundRect(Color(0xFF8D6E63), Offset(x - g.band * 0.03f, bankTop - th * 0.55f), Size(g.band * 0.06f, th * 0.6f), CornerRadius(4f))
        paperOval(Color(0xFF6E9E57).copy(alpha = 1f), Offset(x - th * 0.32f, bankTop - th), Size(th * 0.64f, th * 0.62f))
        drawLine(Color(0xFFA9C79A), Offset(x - th * 0.12f, bankTop - th * 0.5f), Offset(x - th * 0.14f, bankTop - th * 0.3f), 3f, cap = StrokeCap.Round)
        drawLine(Color(0xFFA9C79A), Offset(x + th * 0.15f, bankTop - th * 0.48f), Offset(x + th * 0.16f, bankTop - th * 0.32f), 3f, cap = StrokeCap.Round)
        i++
    }
    paperRect(Color(0xFF7FB069), Offset(-10f, bankTop), Size(w + 20f, g.horizon - bankTop + 6f))
    // The river: deeper toward the front.
    drawRect(Water, Offset(0f, g.horizon), Size(w, h - g.horizon))
    for (l in 0 until Titan.LANES) {
        val top = if (l == 0) g.horizon else g.band * l
        drawRect(if (l % 2 == 1) Color(0x10FFFFFF) else Color(0x0A003040), Offset(0f, top), Size(w, g.band * (l + 1) - top))
    }
    drawRect(WaterDeep.copy(alpha = 0.35f), Offset(0f, h - g.band * 0.35f), Size(w, g.band * 0.35f))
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
    // Little ripples on the water.
    for (k in 0 until 14) {
        val rx = ((k * 0.37f + 0.11f * (k % 3)) % 1f) * w * 1.2f - scroll * w % (w * 1.2f)
        val xx = (rx + w * 1.2f) % (w * 1.2f) - w * 0.1f
        val yy = g.horizon + (h - g.horizon) * ((k * 0.53f) % 1f)
        drawLine(Color(0x40FFFFFF), Offset(xx, yy), Offset(xx + g.band * 0.12f, yy), 3f, cap = StrokeCap.Round)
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
            titanWordPic(word, Offset(flag.x + 3f, flag.y + 3f), flagW - 6f, flagH - 6f)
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
fun DrawScope.titanWordPic(word: String, box: Offset, w: Float, h: Float) {
    val c = Offset(box.x + w / 2f, box.y + h / 2f)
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
        "tail" -> {
            // The whole small snake, faded; only its tail is bright and glowing.
            val faded = Color(0xFF5DAE4B).copy(alpha = 0.38f)
            val body = Path().apply {
                moveTo(box.x + w * 0.16f, c.y + h * 0.18f)
                quadraticTo(box.x + w * 0.22f, box.y + h * 0.12f, c.x - w * 0.02f, c.y - h * 0.02f)
                quadraticTo(box.x + w * 0.72f, c.y + h * 0.18f, box.x + w * 0.78f, c.y + h * 0.22f)
            }
            drawPath(body, faded, style = Stroke(h * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            paperOval(faded, Offset(box.x + w * 0.08f, c.y + h * 0.02f), Size(h * 0.28f, h * 0.24f))
            drawCircle(Color.White.copy(alpha = 0.45f), h * 0.04f, Offset(box.x + w * 0.16f, c.y + h * 0.12f))
            val tip = Offset(box.x + w * 0.86f, c.y + h * 0.20f)
            val glow = Path().apply {
                moveTo(box.x + w * 0.55f, c.y + h * 0.08f)
                quadraticTo(box.x + w * 0.72f, c.y + h * 0.18f, tip.x, tip.y)
            }
            drawPath(glow, Color(0xAAFFF59D), style = Stroke(h * 0.22f, cap = StrokeCap.Round))
            drawPath(glow, Color(0xFF7CB342), style = Stroke(h * 0.11f, cap = StrokeCap.Round))
            drawCircle(Color(0xCCFFF59D), h * 0.16f, tip)
            drawCircle(Color(0xFFFFF176), h * 0.08f, tip)
        }
        "sss" -> {
            // A hissing snake (the sound, not the whole word "snake").
            val body = Path().apply {
                moveTo(box.x + w * 0.12f, c.y + h * 0.18f)
                quadraticTo(c.x - w * 0.1f, box.y + h * 0.15f, c.x + w * 0.05f, c.y)
                quadraticTo(c.x + w * 0.22f, c.y + h * 0.22f, box.x + w * 0.7f, c.y - h * 0.05f)
            }
            drawPath(body, Color(0xFF5DAE4B), style = Stroke(h * 0.14f, cap = StrokeCap.Round))
            paperOval(Color(0xFF5DAE4B), Offset(box.x + w * 0.62f, c.y - h * 0.28f), Size(h * 0.42f, h * 0.36f))
            drawCircle(Color.White, h * 0.06f, Offset(box.x + w * 0.82f, c.y - h * 0.12f))
            drawCircle(Color(0xFF263238), h * 0.035f, Offset(box.x + w * 0.84f, c.y - h * 0.12f))
            // hiss lines
            for (i in 0..2) {
                val y = c.y - h * 0.28f + i * h * 0.1f
                drawLine(Color(0xFF8D6E63), Offset(box.x + w * 0.88f, y), Offset(box.x + w * 0.98f, y - h * 0.04f), 3f, cap = StrokeCap.Round)
            }
        }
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
        "snake" -> {
            // A whole coiled snake (not just a hiss or a tail).
            val coil = Path().apply {
                moveTo(box.x + w * 0.2f, c.y + h * 0.2f)
                quadraticTo(box.x + w * 0.1f, c.y - h * 0.05f, c.x, c.y - h * 0.05f)
                quadraticTo(box.x + w * 0.85f, c.y - h * 0.05f, box.x + w * 0.8f, c.y + h * 0.15f)
                quadraticTo(c.x, c.y + h * 0.32f, box.x + w * 0.28f, c.y + h * 0.12f)
            }
            drawPath(coil, Color(0xFF5DAE4B), style = Stroke(h * 0.13f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            paperOval(Color(0xFF5DAE4B), Offset(box.x + w * 0.16f, c.y - h * 0.02f), Size(h * 0.32f, h * 0.28f))
            drawCircle(Color.White, h * 0.05f, Offset(box.x + w * 0.26f, c.y + h * 0.06f))
            drawCircle(Color(0xFF263238), h * 0.03f, Offset(box.x + w * 0.27f, c.y + h * 0.06f))
        }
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
