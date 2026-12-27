package com.zeronolidge.speechapp.ui.challenge

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import com.zeronolidge.speechapp.logic.DecorItem
import com.zeronolidge.speechapp.logic.DecorKind
import com.zeronolidge.speechapp.logic.Scenery
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

// Ruby's deco.py colours, kept soft and a little darker than the grass so the stones stay brightest.
private val CloverGreen = Color(0xFF5CA046)
private val CloverStem = Color(0xFF508C3C)
private val FernGreen = Color(0xFF549642)
private val PuffStem = Color(0xFF6EA050)
private val PuffWhite = Color(0xFFFAFAF5)
private val PuffMiddle = Color(0xFFEBEBE1)
private val FlowerBlue = Color(0xFF7896E1)
private val FlowerWhite = Color(0xFFF5F5F0)
private val FlowerPink = Color(0xFFE1A0C8)
private val FlowerMiddle = Color(0xFFF0E6BE)
private val WingTop = Color(0xFF968CE1)
private val WingBottom = Color(0xFF786EC8)
private val ButterflyBody = Color(0xFF50465A)
// Titan Slither's titanoboa colours.
private val SnakeGreen = Color(0xFF5DAE4B)
private val SnakeDark = Color(0xFF3E8A33)
private val SnakeBelly = Color(0xFFD8ECB0)
private val SnakeSpot = Color(0xFFB4DE95)
private val SnakeSmile = Color(0xFF2E5E28)

/** Grass shading and decorations, drawn on the grass before the stones and every gameplay layer. */
internal fun DrawScope.drawScenery(scenery: Scenery, cs: Float) {
    clipRect(0f, 0f, size.width, size.height) {
        for (p in scenery.patches) {
            val col = if (p.light) Color(0x1AFFFFD2) else Color(0x123C7828)
            // Soft edge: a few nested ellipses fading outward.
            for (k in 3 downTo 1) {
                val f = 1f + (k - 1) * 0.12f
                drawOval(col, Offset((p.x - p.rx * f) * cs, (p.y - p.ry * f) * cs), Size(p.rx * 2f * f * cs, p.ry * 2f * f * cs))
            }
        }
    }
    for (it in scenery.items) drawDecor(it, cs)
}

private fun DrawScope.drawDecor(item: DecorItem, cs: Float) {
    val x = item.x * cs
    val y = item.y * cs
    // Shapes in deco.py span about s around (x, y); fit that span inside the item radius.
    val r = item.radius * cs
    when (item.kind) {
        DecorKind.CLOVER -> {
            val s = r / 1.0f
            for (a in listOf(90f, 210f, 330f)) {
                val t = a * PI.toFloat() / 180f
                drawCircle(CloverGreen, s * 0.36f, Offset(x + s * 0.42f * cos(t), y - s * 0.12f - s * 0.42f * sin(t)))
            }
            drawLine(CloverStem, Offset(x, y + s * 0.1f), Offset(x + s * 0.18f, y + s * 0.85f), s * 0.09f, StrokeCap.Round)
        }
        DecorKind.FLOWERS_BLUE, DecorKind.FLOWERS_WHITE, DecorKind.FLOWERS_PINK -> {
            val col = when (item.kind) { DecorKind.FLOWERS_BLUE -> FlowerBlue; DecorKind.FLOWERS_WHITE -> FlowerWhite; else -> FlowerPink }
            val s = r / 1.05f
            val ox = x - s * 0.6f; val oy = y - s * 0.6f
            for ((dx, dy) in listOf(Triple(0f, 0f, 0), Triple(0.9f, 0.3f, 0), Triple(0.3f, 0.9f, 0)).map { it.first to it.second }) {
                val cx = ox + s * dx; val cy = oy + s * dy
                for (k in 0 until 5) {
                    val t = (k * 72f - 90f) * PI.toFloat() / 180f
                    drawCircle(col, s * 0.2f, Offset(cx + s * 0.3f * cos(t), cy + s * 0.3f * sin(t)))
                }
                drawCircle(FlowerMiddle, s * 0.13f, Offset(cx, cy))
            }
        }
        DecorKind.FERN -> {
            val s = r / 1.05f
            drawLine(FernGreen, Offset(x - s * 0.15f, y + s * 0.95f), Offset(x + s * 0.15f, y - s * 0.95f), s * 0.1f, StrokeCap.Round)
            for (i in 0 until 5) {
                val t = i / 5f
                val px = x - s * 0.15f + s * 0.3f * t
                val py = y + s * 0.95f - s * 1.9f * t
                val len = s * 0.6f * (1f - t * 0.6f)
                drawLine(FernGreen, Offset(px, py), Offset(px - len, py - len * 0.4f), s * 0.08f, StrokeCap.Round)
                drawLine(FernGreen, Offset(px, py), Offset(px + len, py - len * 0.5f), s * 0.08f, StrokeCap.Round)
            }
        }
        DecorKind.DANDELION_PUFF -> {
            val s = r / 1.1f
            drawLine(PuffStem, Offset(x, y - s * 0.1f), Offset(x, y + s * 1.0f), s * 0.08f, StrokeCap.Round)
            for (k in 0 until 12) {
                val t = k * 30f * PI.toFloat() / 180f
                drawLine(PuffWhite, Offset(x, y - s * 0.35f), Offset(x + s * 0.6f * cos(t), y - s * 0.35f + s * 0.6f * sin(t)), s * 0.06f, StrokeCap.Round)
            }
            drawCircle(PuffMiddle, s * 0.12f, Offset(x, y - s * 0.35f))
        }
        DecorKind.SNAKE -> {
            // A baby titanoboa from Titan Slither, curled up asleep: its own greens, light spots and
            // belly colour. A spiral coil with a darker stripe along its back, and a clear head
            // resting on the front of the coil with two closed sleepy eyes and a small sleepy smile.
            // Slightly darker outline so the sleeping snake is easy to spot at full board size.
            val outline = Color(0xFF1F4F1A)
            val stripe = Color(0xFF3E8A33)
            // Coil centre a little up and left, leaving room for the head at the lower right.
            val cx = x - r * 0.08f
            val cy = y - r * 0.12f
            val n = 72
            val turns = 1.65f
            val a0 = 100f * PI.toFloat() / 180f
            val pts = (0..n).map { i ->
                val t = i / n.toFloat()
                val a = a0 + t * turns * 2f * PI.toFloat()
                val rad = r * (0.70f - 0.50f * t)
                Offset(cx + rad * cos(a), cy + rad * 0.86f * sin(a))
            }
            fun path(points: List<Offset>) = androidx.compose.ui.graphics.Path().apply {
                moveTo(points[0].x, points[0].y)
                for (q in points.drop(1)) lineTo(q.x, q.y)
            }
            val coil = path(pts)
            val bodyW = r * 0.30f
            // Soft shadow, then a darker outline so the coil reads against the grass.
            translate(0f, r * 0.06f) { drawPath(coil, Color(0x26000000), style = Stroke(bodyW + r * 0.07f, cap = StrokeCap.Round)) }
            drawPath(coil, outline, style = Stroke(bodyW + r * 0.09f, cap = StrokeCap.Round))
            drawPath(coil, SnakeGreen, style = Stroke(bodyW, cap = StrokeCap.Round))
            // Darker stripe running along the coil.
            drawPath(coil, stripe, style = Stroke(bodyW * 0.30f, cap = StrokeCap.Round))
            // Tail tip tucked in the middle.
            drawCircle(SnakeGreen, bodyW * 0.42f, pts.last())
            // Clear light spots along the outer part of the coil, either side of the stripe.
            for (k in 0 until 6) {
                val i = 4 + k * 7
                val q = pts[i]
                val side = if (k % 2 == 0) 1f else -1f
                val nx = q.x - cx
                val ny = q.y - cy
                val len = kotlin.math.hypot(nx, ny).coerceAtLeast(0.001f)
                drawCircle(SnakeSpot, r * 0.055f, Offset(q.x + nx / len * bodyW * 0.28f * side, q.y + ny / len * bodyW * 0.28f * side))
            }
            // Head: a rounded oval resting on the lower front of the coil, facing right.
            val hc = Offset(x + r * 0.30f, y + r * 0.52f)
            val hw = r * 0.78f
            val hh = r * 0.58f
            drawOval(Color(0x26000000), Offset(hc.x - hw / 2, hc.y - hh / 2 + r * 0.06f), Size(hw, hh))
            drawOval(outline, Offset(hc.x - hw / 2 - r * 0.045f, hc.y - hh / 2 - r * 0.045f), Size(hw + r * 0.09f, hh + r * 0.09f))
            drawOval(SnakeGreen, Offset(hc.x - hw / 2, hc.y - hh / 2), Size(hw, hh))
            drawOval(SnakeBelly, Offset(hc.x - hw * 0.22f, hc.y + hh * 0.10f), Size(hw * 0.62f, hh * 0.34f))
            drawOval(SnakeSpot, Offset(hc.x - hw * 0.30f, hc.y - hh * 0.40f), Size(hw * 0.26f, hh * 0.16f))
            // Two closed eyes, drawn as sleepy downward curves.
            for (dx in listOf(-0.12f, 0.17f)) {
                drawArc(
                    Color(0xFF23491E), 15f, 150f, false,
                    Offset(hc.x + hw * dx - hw * 0.11f, hc.y - hh * 0.26f), Size(hw * 0.22f, hh * 0.22f),
                    style = Stroke(r * 0.045f, cap = StrokeCap.Round),
                )
            }
            // Small sleepy smile.
            drawArc(
                Color(0xFF23491E), 20f, 140f, false,
                Offset(hc.x + hw * 0.02f, hc.y + hh * 0.02f), Size(hw * 0.26f, hh * 0.22f),
                style = Stroke(r * 0.04f, cap = StrokeCap.Round),
            )
            // Nostril.
            drawCircle(outline, r * 0.025f, Offset(hc.x + hw * 0.40f, hc.y - hh * 0.02f))
        }
        DecorKind.BUTTERFLY -> {
            val s = r / 1.0f
            fun wing(x0: Float, y0: Float, x1: Float, y1: Float, c: Color) =
                drawOval(c, Offset(x + x0 * s, y + y0 * s), Size((x1 - x0) * s, (y1 - y0) * s))
            wing(-1f, -0.8f, 0f, 0.1f, WingTop); wing(0f, -0.8f, 1f, 0.1f, WingTop)
            wing(-0.75f, -0.05f, 0f, 0.6f, WingBottom); wing(0f, -0.05f, 0.75f, 0.6f, WingBottom)
            drawRoundRect(ButterflyBody, Offset(x - s * 0.07f, y - s * 0.7f), Size(s * 0.14f, s * 1.3f), CornerRadius(s * 0.07f))
        }
    }
}


/**
 * B85 faded / alternative stone: sunken beige stone at 85% opacity with a soft rim, highlight,
 * no drop shadow, no white edge, and small grass blades overlapping the bottom edge.
 */
internal fun DrawScope.drawPaleStone(tl: Offset, w: Float, hh: Float, cs: Float, seed: Int) {
    val ctr = tl + Offset(w / 2f, hh / 2f)
    val a = 0.85f
    drawOval(Color(0xFF8E8168).copy(alpha = 0.55f * a), tl, Size(w, hh), style = Stroke(cs * 0.018f))
    drawOval(Color(0xFFD2C0A2).copy(alpha = a), tl, Size(w, hh))
    drawOval(Color(0xFFE2D4BA).copy(alpha = a), tl + Offset(w * 0.15f, hh * 0.12f), Size(w * 0.5f, hh * 0.35f))
    fun blade(bx: Float, by: Float, lean: Float, len: Float, col: Color) {
        val tip = Offset(bx + lean * len, by - len)
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(bx, by)
            quadraticTo(bx + lean * len * 0.2f, by - len * 0.6f, tip.x, tip.y)
        }
        drawPath(path, col, style = Stroke(cs * 0.022f, cap = StrokeCap.Round))
    }
    val base = tl.y + hh
    val spots = listOf(-0.30f to 0.00f, -0.18f to 0.03f, -0.05f to 0.01f, 0.08f to 0.035f, 0.22f to 0.005f, 0.33f to 0.02f)
    spots.forEachIndexed { i, (fx, fy) ->
        val bx = ctr.x + fx * w
        val by = base + fy * hh + cs * 0.01f
        val lean = if ((i + seed) % 2 == 0) -0.35f else 0.35f
        val len = cs * (0.09f + 0.025f * ((i + seed) % 3))
        blade(bx + cs * 0.006f, by + cs * 0.006f, lean, len, Color(0xFF4F8532))
        blade(bx, by, lean, len, Color(0xFF6FA646))
    }
}
