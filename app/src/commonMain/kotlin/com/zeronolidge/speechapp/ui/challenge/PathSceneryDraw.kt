package com.zeronolidge.speechapp.ui.challenge

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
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
            // A baby titanoboa from Titan Slither, curled up asleep in a tight loop: its own greens,
            // light spots and belly colour, closed eyes, no tongue.
            val w = r * 0.34f
            drawCircle(Color(0x22000000), r * 0.92f, Offset(x, y + r * 0.08f))
            drawCircle(Color.White, r * 0.95f, Offset(x, y))
            drawCircle(SnakeGreen, r * 0.88f, Offset(x, y))
            // Inner coil: the body spiralling in, with the tail tip tucked in the middle.
            drawCircle(SnakeDark, r * 0.56f, Offset(x, y + r * 0.04f), style = Stroke(w * 0.9f))
            drawCircle(SnakeGreen, r * 0.56f, Offset(x, y + r * 0.04f), style = Stroke(w * 0.62f))
            drawCircle(SnakeGreen, r * 0.2f, Offset(x + r * 0.02f, y + r * 0.06f))
            // Light spots along the outer coil.
            for (k in 0 until 7) {
                val t = (200f + k * 40f) * PI.toFloat() / 180f
                drawOval(SnakeSpot, Offset(x + r * 0.7f * cos(t) - r * 0.1f, y + r * 0.7f * sin(t) - r * 0.06f), Size(r * 0.2f, r * 0.12f))
            }
            // Head resting on the coil at the front, with the pale belly patch.
            val hc = Offset(x + r * 0.05f, y + r * 0.42f)
            drawOval(Color.White, Offset(hc.x - r * 0.5f, hc.y - r * 0.34f), Size(r * 1.0f, r * 0.68f))
            drawOval(SnakeGreen, Offset(hc.x - r * 0.46f, hc.y - r * 0.3f), Size(r * 0.92f, r * 0.6f))
            drawOval(SnakeBelly, Offset(hc.x - r * 0.26f, hc.y + r * 0.04f), Size(r * 0.52f, r * 0.2f))
            // Closed, sleeping eyes and a small smile.
            for (dx in listOf(-0.16f, 0.16f)) {
                drawArc(SnakeDark, 20f, 140f, false, Offset(hc.x + r * dx - r * 0.1f, hc.y - r * 0.2f), Size(r * 0.2f, r * 0.14f), style = Stroke(r * 0.05f, cap = StrokeCap.Round))
            }
            drawArc(SnakeSmile, 20f, 140f, false, Offset(hc.x - r * 0.1f, hc.y - r * 0.02f), Size(r * 0.2f, r * 0.14f), style = Stroke(r * 0.045f, cap = StrokeCap.Round))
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
