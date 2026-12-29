package com.zeronolidge.speechapp.ui.challenge

import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zeronolidge.speechapp.logic.Cmd
import com.zeronolidge.speechapp.logic.FlowerColor
import com.zeronolidge.speechapp.logic.FlowerKind
import com.zeronolidge.speechapp.logic.FlowerSize
import com.zeronolidge.speechapp.logic.FlowerSpec
import com.zeronolidge.speechapp.logic.OddShape
import com.zeronolidge.speechapp.logic.OddThing
import com.zeronolidge.speechapp.logic.OddTint
import com.zeronolidge.speechapp.logic.RoryGames
import com.zeronolidge.speechapp.logic.SignColor
import com.zeronolidge.speechapp.logic.SignRule
import com.zeronolidge.speechapp.logic.Species
import com.zeronolidge.speechapp.ui.art.Critter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun oddTintColor(t: OddTint): Color = when (t) {
    OddTint.RED -> Color(0xFFE53946)
    OddTint.BLUE -> Color(0xFF4F8FE8)
    OddTint.YELLOW -> Color(0xFFFFCA28)
    OddTint.PINK -> Color(0xFFF078B6)
    OddTint.GREEN -> Color(0xFF5AA84A)
    OddTint.PURPLE -> Color(0xFF8E5BD0)
    OddTint.ORANGE -> Color(0xFFF28C28)
    OddTint.WHITE -> Color(0xFFFFFFFF)
}

internal fun signColor(c: SignColor): Color = when (c) {
    SignColor.BLUE -> Color(0xFF6EA5EB)
    SignColor.RED -> Color(0xFFEB7878)
    SignColor.YELLOW -> Color(0xFFF5D76E)
}

private fun darker(c: Color, k: Float = 0.72f) = Color(c.red * k, c.green * k, c.blue * k, 1f)

/** One Odd One Out thing, centred at [ctr], about [r] big. */
internal fun DrawScope.drawOddThing(t: OddThing, ctr: Offset, r: Float) {
    val scale = when (t.size) {
        FlowerSize.BIG -> 1.2f
        FlowerSize.SMALL -> 0.58f
        FlowerSize.NORMAL -> 1f
    }
    if (t.count > 1) {
        val rr = r * 0.5f
        val spots = when (t.count) {
            2 -> listOf(Offset(-0.5f, 0f), Offset(0.5f, 0f))
            else -> listOf(Offset(-0.55f, 0.35f), Offset(0.55f, 0.35f), Offset(0f, -0.45f))
        }
        for (s in spots) drawOneThing(t, ctr + Offset(s.x * r, s.y * r), rr)
        return
    }
    drawOneThing(t, ctr, r * scale)
}

private fun DrawScope.drawOneThing(t: OddThing, c: Offset, r: Float) {
    val col = oddTintColor(t.tint)
    when (t.shape) {
        OddShape.TULIP, OddShape.DAISY, OddShape.SUNFLOWER -> {
            val kind = when (t.shape) { OddShape.TULIP -> FlowerKind.TULIP; OddShape.DAISY -> FlowerKind.DAISY; else -> FlowerKind.SUNFLOWER }
            val fc = when (t.tint) {
                OddTint.RED -> FlowerColor.RED
                OddTint.PINK -> FlowerColor.PINK
                OddTint.YELLOW -> FlowerColor.YELLOW
                OddTint.WHITE -> FlowerColor.WHITE
                else -> null
            }
            if (fc != null) {
                drawFlower(FlowerSpec(kind, fc), c, r)
            } else {
                // Blue flower: the same tulip/daisy shape, painted blue.
                drawStem(c, r)
                if (kind == FlowerKind.DAISY) {
                    for (k in 0 until 8) {
                        val a = k * PI.toFloat() / 4f
                        drawCircle(col, r * 0.34f, c + Offset(cos(a) * r * 0.5f, sin(a) * r * 0.5f))
                    }
                    drawCircle(Color(0xFFFFCA28), r * 0.3f, c)
                } else {
                    val cup = Path().apply {
                        moveTo(c.x - r * 0.55f, c.y - r * 0.35f)
                        lineTo(c.x - r * 0.3f, c.y - r * 0.05f)
                        lineTo(c.x - r * 0.18f, c.y - r * 0.5f)
                        lineTo(c.x, c.y - r * 0.1f)
                        lineTo(c.x + r * 0.18f, c.y - r * 0.5f)
                        lineTo(c.x + r * 0.3f, c.y - r * 0.05f)
                        lineTo(c.x + r * 0.55f, c.y - r * 0.35f)
                        quadraticTo(c.x + r * 0.55f, c.y + r * 0.5f, c.x, c.y + r * 0.5f)
                        quadraticTo(c.x - r * 0.55f, c.y + r * 0.5f, c.x - r * 0.55f, c.y - r * 0.35f)
                        close()
                    }
                    drawPath(cup, col)
                    drawPath(cup, darker(col), style = Stroke(r * 0.06f))
                }
            }
        }
        OddShape.SNAKE -> drawAwakeSnake(c, r, col)
        OddShape.FROG -> drawFrog(c, r, col)
        OddShape.APPLE -> drawApple(c, r, col)
        OddShape.BERRIES -> drawBerry(c, r, col)
        OddShape.STAR -> drawStar(c, r, col)
    }
}

private fun DrawScope.drawStem(c: Offset, r: Float) {
    drawLine(Color(0xFF3E8E35), Offset(c.x, c.y + r * 0.3f), Offset(c.x, c.y + r * 1.0f), r * 0.1f, StrokeCap.Round)
    drawOval(Color(0xFF4CA341), Offset(c.x + r * 0.02f, c.y + r * 0.55f), Size(r * 0.45f, r * 0.2f))
}

/** A friendly awake snake, coiled, with open eyes (the scenery snake sleeps and is not used here). */
internal fun DrawScope.drawAwakeSnake(c: Offset, r: Float, col: Color) {
    val outline = darker(col, 0.5f)
    val body = Path().apply {
        moveTo(c.x - r * 0.8f, c.y + r * 0.6f)
        cubicTo(c.x - r * 0.2f, c.y + r * 0.95f, c.x + r * 0.75f, c.y + r * 0.8f, c.x + r * 0.45f, c.y + r * 0.3f)
        cubicTo(c.x + r * 0.2f, c.y - r * 0.1f, c.x - r * 0.55f, c.y + r * 0.35f, c.x - r * 0.15f, c.y - r * 0.05f)
        cubicTo(c.x + r * 0.05f, c.y - r * 0.25f, c.x + r * 0.1f, c.y - r * 0.3f, c.x + r * 0.2f, c.y - r * 0.45f)
    }
    drawPath(body, outline, style = Stroke(r * 0.36f, cap = StrokeCap.Round))
    drawPath(body, col, style = Stroke(r * 0.26f, cap = StrokeCap.Round))
    val head = Offset(c.x + r * 0.28f, c.y - r * 0.55f)
    drawOval(outline, head - Offset(r * 0.36f, r * 0.28f), Size(r * 0.72f, r * 0.56f))
    drawOval(col, head - Offset(r * 0.31f, r * 0.23f), Size(r * 0.62f, r * 0.46f))
    for (dx in listOf(-0.12f, 0.14f)) {
        drawCircle(Color.White, r * 0.1f, head + Offset(r * dx, -r * 0.06f))
        drawCircle(Color(0xFF202020), r * 0.05f, head + Offset(r * dx, -r * 0.06f))
    }
    drawLine(Color(0xFFE53946), Offset(head.x + r * 0.3f, head.y + r * 0.05f), Offset(head.x + r * 0.55f, head.y + r * 0.05f), r * 0.05f, StrokeCap.Round)
}

internal fun DrawScope.drawFrog(c: Offset, r: Float, col: Color) {
    val outline = darker(col, 0.55f)
    drawOval(col, Offset(c.x - r * 0.8f, c.y - r * 0.25f), Size(r * 1.6f, r * 1.05f))
    drawOval(outline, Offset(c.x - r * 0.8f, c.y - r * 0.25f), Size(r * 1.6f, r * 1.05f), style = Stroke(r * 0.06f))
    for (dx in listOf(-0.38f, 0.38f)) {
        drawCircle(outline, r * 0.3f, Offset(c.x + r * dx, c.y - r * 0.35f))
        drawCircle(col, r * 0.26f, Offset(c.x + r * dx, c.y - r * 0.35f))
        drawCircle(Color.White, r * 0.15f, Offset(c.x + r * dx, c.y - r * 0.37f))
        drawCircle(Color(0xFF202020), r * 0.08f, Offset(c.x + r * dx, c.y - r * 0.37f))
    }
    val smile = Path().apply {
        moveTo(c.x - r * 0.35f, c.y + r * 0.2f)
        quadraticTo(c.x, c.y + r * 0.55f, c.x + r * 0.35f, c.y + r * 0.2f)
    }
    drawPath(smile, outline, style = Stroke(r * 0.07f, cap = StrokeCap.Round))
}

internal fun DrawScope.drawApple(c: Offset, r: Float, col: Color) {
    drawCircle(col, r * 0.62f, Offset(c.x - r * 0.22f, c.y + r * 0.12f))
    drawCircle(col, r * 0.62f, Offset(c.x + r * 0.22f, c.y + r * 0.12f))
    drawCircle(col, r * 0.66f, Offset(c.x, c.y + r * 0.2f))
    drawLine(Color(0xFF6E4A2A), Offset(c.x, c.y - r * 0.35f), Offset(c.x + r * 0.08f, c.y - r * 0.8f), r * 0.09f, StrokeCap.Round)
    drawOval(Color(0xFF4CA341), Offset(c.x + r * 0.08f, c.y - r * 0.85f), Size(r * 0.45f, r * 0.22f))
    drawOval(Color(0x55FFFFFF), Offset(c.x - r * 0.5f, c.y - r * 0.15f), Size(r * 0.22f, r * 0.36f))
}

internal fun DrawScope.drawBerry(c: Offset, r: Float, col: Color) {
    drawCircle(col, r * 0.7f, c + Offset(0f, r * 0.1f))
    drawCircle(darker(col), r * 0.7f, c + Offset(0f, r * 0.1f), style = Stroke(r * 0.06f))
    for (k in 0 until 5) {
        val a = -PI.toFloat() / 2f + (k - 2) * 0.5f
        drawLine(Color(0xFF4CA341), c + Offset(0f, -r * 0.5f), c + Offset(cos(a) * r * 0.45f, -r * 0.5f + sin(a) * r * 0.3f), r * 0.1f, StrokeCap.Round)
    }
    drawCircle(Color(0x55FFFFFF), r * 0.14f, c + Offset(-r * 0.25f, -r * 0.1f))
}

internal fun DrawScope.drawStar(c: Offset, r: Float, col: Color) {
    val p = Path()
    for (k in 0 until 10) {
        val a = -PI.toFloat() / 2f + k * PI.toFloat() / 5f
        val rad = if (k % 2 == 0) r * 0.9f else r * 0.4f
        val q = c + Offset(cos(a) * rad, sin(a) * rad)
        if (k == 0) p.moveTo(q.x, q.y) else p.lineTo(q.x, q.y)
    }
    p.close()
    drawPath(p, col)
    drawPath(p, darker(col, 0.75f), style = Stroke(r * 0.06f))
}

/** Solid colored rule stone with the same raised look as the other stones. [free] = open dashed look (NOT rung blue). */
internal fun DrawScope.drawRuleStone(ctr: Offset, cs: Float, color: Color, free: Boolean) {
    val w = cs * 0.8f
    val hh = cs * 0.62f
    val tl = ctr - Offset(w / 2f, hh / 2f)
    drawOval(darker(color, 0.7f), tl + Offset(0f, cs * 0.03f), Size(w, hh))
    drawOval(Color.White, tl - Offset(cs * 0.035f, cs * 0.035f), Size(w + cs * 0.07f, hh + cs * 0.07f))
    drawOval(darker(color, 0.7f), tl + Offset(0f, cs * 0.03f), Size(w, hh))
    drawOval(color, tl, Size(w, hh))
    drawOval(Color(color.red + (1f - color.red) * 0.35f, color.green + (1f - color.green) * 0.35f, color.blue + (1f - color.blue) * 0.35f), tl + Offset(w * 0.15f, hh * 0.12f), Size(w * 0.5f, hh * 0.35f))
    if (free) {
        // Free choice: dashed ring plus a tiny 4-way arrow mark ("any way").
        drawOval(
            Color.White.copy(alpha = 0.95f), tl + Offset(w * 0.08f, hh * 0.1f), Size(w * 0.84f, hh * 0.8f),
            style = Stroke(cs * 0.035f, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(cs * 0.08f, cs * 0.06f))),
        )
        val arm = cs * 0.15f
        val head = cs * 0.065f
        val sw = cs * 0.032f
        val wc = Color.White.copy(alpha = 0.95f)
        drawLine(wc, ctr - Offset(arm, 0f), ctr + Offset(arm, 0f), sw, StrokeCap.Round)
        drawLine(wc, ctr - Offset(0f, arm), ctr + Offset(0f, arm), sw, StrokeCap.Round)
        // Tiny arrowheads on all four ends
        drawLine(wc, ctr + Offset(arm - head, -head * 0.75f), ctr + Offset(arm, 0f), sw, StrokeCap.Round)
        drawLine(wc, ctr + Offset(arm - head, head * 0.75f), ctr + Offset(arm, 0f), sw, StrokeCap.Round)
        drawLine(wc, ctr + Offset(-arm + head, -head * 0.75f), ctr + Offset(-arm, 0f), sw, StrokeCap.Round)
        drawLine(wc, ctr + Offset(-arm + head, head * 0.75f), ctr + Offset(-arm, 0f), sw, StrokeCap.Round)
        drawLine(wc, ctr + Offset(-head * 0.75f, -arm + head), ctr + Offset(0f, -arm), sw, StrokeCap.Round)
        drawLine(wc, ctr + Offset(head * 0.75f, -arm + head), ctr + Offset(0f, -arm), sw, StrokeCap.Round)
        drawLine(wc, ctr + Offset(-head * 0.75f, arm - head), ctr + Offset(0f, arm), sw, StrokeCap.Round)
        drawLine(wc, ctr + Offset(head * 0.75f, arm - head), ctr + Offset(0f, arm), sw, StrokeCap.Round)
    }
}

internal fun DrawScope.drawCheckOrX(ctr: Offset, cs: Float, yes: Boolean) {
    val s = cs * 0.42f
    val col = if (yes) Color(0xFF3E78C8) else Color(0xFFE07B1F)
    drawRoundRect(Color.White, ctr - Offset(s / 2f, s / 2f), Size(s, s), CornerRadius(s * 0.22f))
    drawRoundRect(col, ctr - Offset(s / 2f, s / 2f), Size(s, s), CornerRadius(s * 0.22f), style = Stroke(s * 0.08f))
    val w = s * 0.13f
    if (yes) {
        drawLine(col, ctr + Offset(-s * 0.26f, 0f), ctr + Offset(-s * 0.06f, s * 0.22f), w, StrokeCap.Round)
        drawLine(col, ctr + Offset(-s * 0.06f, s * 0.22f), ctr + Offset(s * 0.28f, -s * 0.22f), w, StrokeCap.Round)
    } else {
        drawLine(col, ctr + Offset(-s * 0.22f, -s * 0.22f), ctr + Offset(s * 0.22f, s * 0.22f), w, StrokeCap.Round)
        drawLine(col, ctr + Offset(-s * 0.22f, s * 0.22f), ctr + Offset(s * 0.22f, -s * 0.22f), w, StrokeCap.Round)
    }
}

/** Picture rule cards: color dot (slashed if NOT), then-arrow, direction arrow in its arrow-card color. */
@Composable
internal fun RuleCards(rules: List<SignRule>, question: Boolean, height: Dp, dot: Boolean = true) {
    // The stone is twice as wide as before, in the same shape as the board stones.
    // Keep the connecting arrow and direction card at their original size.
    val stoneW = height * (0.8f * 0.98f * 2f)
    val stoneH = stoneW * (0.62f / 0.80f)
    val stoneSlot = stoneW + height * (if (rules.size > 1) 0.04f else 0.12f)
    val pad = height * (if (!question && rules.size > 1) 0.10f else 0.15f)
    val sepSlot = height * (if (rules.size > 1) 0.14f else 0.24f)
    val thenSlot = height * (if (rules.size > 1) 0.45f else 0.52f)
    // 1.5 times the previous size. The top of Rory's drawing box is transparent,
    // so offset it upward to use the card's empty space without much extra height.
    val roryH = height * (0.72f * 1.5f)
    val roryTop = height * -0.13f
    val stoneTop = roryTop + roryH - stoneH * 0.43f
    val cardH = if (question) height else stoneTop + stoneH + height * 0.14f
    val parts: Float = if (question) (if (dot) 2f else 1f) else rules.size * 3f + (rules.size - 1) * 0.3f
    val w = if (question) height * (parts * 0.8f + 0.3f)
        else pad * 2f + (stoneSlot + thenSlot + height * 0.8f) * rules.size + sepSlot * (rules.size - 1)
    Box(Modifier.size(w, cardH)) {
    Canvas(Modifier.fillMaxSize()) {
        val h = height.toPx()
        val fullH = size.height
        drawRoundRect(Color(0xFFDCCDB4), Offset(0f, h * 0.05f), size, CornerRadius(h * 0.22f))
        drawRoundRect(Color.White, Offset.Zero, Size(size.width, fullH - h * 0.05f), CornerRadius(h * 0.22f))
        drawRoundRect(Color(0xFFDCCDB4), Offset.Zero, Size(size.width, fullH - h * 0.05f), CornerRadius(h * 0.22f), style = Stroke(h * 0.04f))
        val tw = h * 0.8f
        var x = pad.toPx()
        val mid = if (question) h * 0.47f else (fullH - h * 0.05f) / 2f
        fun dot(color: Color, slash: Boolean) {
            val r = tw * 0.32f
            val c = Offset(x + tw / 2f, mid)
            drawCircle(color, r, c)
            drawCircle(darker(color), r, c, style = Stroke(r * 0.1f))
            if (slash) drawLine(Color(0xFF463223), Offset(c.x - r * 1.15f, c.y + r * 1.15f), Offset(c.x + r * 1.15f, c.y - r * 1.15f), r * 0.28f, StrokeCap.Round)
            x += tw
        }
        if (question) {
            if (dot) { if (rules.isNotEmpty()) dot(signColor(rules[0].color), false) else dot(signColor(SignColor.BLUE), false) }
            // drawn ? via strokes
            val c = Offset(x + tw / 2f, mid)
            val q = Path().apply {
                moveTo(c.x - tw * 0.14f, c.y - tw * 0.12f)
                quadraticTo(c.x - tw * 0.14f, c.y - tw * 0.3f, c.x, c.y - tw * 0.3f)
                quadraticTo(c.x + tw * 0.16f, c.y - tw * 0.3f, c.x + tw * 0.14f, c.y - tw * 0.12f)
                quadraticTo(c.x + tw * 0.1f, c.y, c.x, c.y + tw * 0.04f)
                lineTo(c.x, c.y + tw * 0.1f)
            }
            drawPath(q, Color(0xFF6E5A46), style = Stroke(tw * 0.08f, cap = StrokeCap.Round))
            drawCircle(Color(0xFF6E5A46), tw * 0.05f, Offset(c.x, c.y + tw * 0.24f))
            return@Canvas
        }
        rules.forEachIndexed { i, rule ->
            if (i > 0) {
                drawLine(Color(0xFFDCCDB4), Offset(x + sepSlot.toPx() / 2f, fullH * 0.18f), Offset(x + sepSlot.toPx() / 2f, fullH * 0.78f), h * 0.035f)
                x += sepSlot.toPx()
            }
            val color = signColor(rule.color)
            val sw = stoneW.toPx()
            val sh = stoneH.toPx()
            val stone = Offset(x + stoneSlot.toPx() / 2f, (stoneTop + stoneH / 2f).toPx())
            // Draw order: stone, then the slash on the stone, then Rory (overlaid below).
            drawRuleStone(stone, sw / 0.8f, color, free = false)
            if (rule.negated) {
                val outline = Path().apply {
                    addOval(androidx.compose.ui.geometry.Rect(stone - Offset(sw / 2f, sh / 2f), Size(sw, sh)))
                }
                clipPath(outline) {
                    val from = stone + Offset(-sw * 0.36f, sh * 0.24f)
                    val to = stone + Offset(sw * 0.36f, -sh * 0.02f)
                    drawLine(Color.White, from, to, h * 0.115f, StrokeCap.Round)
                    drawLine(Color(0xFF463223), from, to, h * 0.065f, StrokeCap.Round)
                }
            }
            x += stoneSlot.toPx()
            // then arrow
            val c = Offset(x + thenSlot.toPx() / 2f, mid)
            val tc = Color(0xFF8C7864)
            drawLine(tc, Offset(c.x - tw * 0.25f, c.y), Offset(c.x + tw * 0.2f, c.y), tw * 0.08f, StrokeCap.Round)
            drawLine(tc, Offset(c.x + tw * 0.05f, c.y - tw * 0.16f), Offset(c.x + tw * 0.22f, c.y), tw * 0.08f, StrokeCap.Round)
            drawLine(tc, Offset(c.x + tw * 0.05f, c.y + tw * 0.16f), Offset(c.x + tw * 0.22f, c.y), tw * 0.08f, StrokeCap.Round)
            x += thenSlot.toPx()
            // direction arrow card
            val col = Color(RoryGames.color(rule.arrow))
            drawRoundRect(col, Offset(x + tw * 0.08f, mid - tw * 0.4f), Size(tw * 0.84f, tw * 0.8f), CornerRadius(tw * 0.16f))
            drawArrowShape(Offset(x + tw / 2f, mid), tw * 0.28f, rule.arrow)
            x += tw
        }
    }
    if (!question) {
        rules.forEachIndexed { i, rule ->
            val tw = height * 0.8f
            val x = pad + (stoneSlot + thenSlot + tw + sepSlot) * i
            val roryW = tw * (0.82f * 1.5f)
            Critter(
                Species.ROBOT,
                Modifier.offset(x = x + (stoneSlot - roryW) / 2f, y = roryTop).size(roryW, roryH),
                Color(0xFFFFCC80), animate = false,
            )
        }
    }
    }
}

private fun DrawScope.drawArrowShape(c: Offset, s: Float, cmd: Cmd) {
    val ang = when (cmd) { Cmd.RIGHT -> 0f; Cmd.DOWN -> 90f; Cmd.LEFT -> 180f; else -> 270f }
    val a = ang * PI.toFloat() / 180f
    val pts = listOf(1f to 0f, 0f to -0.8f, 0f to -0.35f, -1f to -0.35f, -1f to 0.35f, 0f to 0.35f, 0f to 0.8f)
    val p = Path()
    pts.forEachIndexed { i, (px, py) ->
        val x = c.x + (px * cos(a) - py * sin(a)) * s
        val y = c.y + (px * sin(a) + py * cos(a)) * s
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    drawPath(p, Color.White)
}

/** Odd One Out prompt card (Ruby): three matching flat gray circles plus one amber star in a row. */
@Composable
internal fun OddPromptCard(height: Dp) {
    val w = height * 2.55f
    Canvas(Modifier.size(w, height)) {
        val h = size.height
        drawRoundRect(Color(0xFFDCCDB4), Offset(0f, h * 0.05f), size, CornerRadius(h * 0.22f))
        drawRoundRect(Color.White, Offset.Zero, Size(size.width, h * 0.95f), CornerRadius(h * 0.22f))
        drawRoundRect(Color(0xFFDCCDB4), Offset.Zero, Size(size.width, h * 0.95f), CornerRadius(h * 0.22f), style = Stroke(h * 0.04f))
        val midY = h * 0.475f
        val pad = h * 0.34f
        val span = size.width - pad * 2f
        val r = h * 0.175f
        val grayFill = Color(0xFFB8B0A4)
        val grayEdge = Color(0xFF8C8478)
        for (i in 0 until 3) {
            val cx = pad + span * (i / 3f)
            drawCircle(grayFill, r, Offset(cx, midY))
            drawCircle(grayEdge, r, Offset(cx, midY), style = Stroke(r * 0.12f))
        }
        // Fourth slot: warm amber 5-point star
        val sx = pad + span
        val outer = r * 1.28f
        val inner = outer * 0.46f
        val star = Path()
        for (k in 0 until 10) {
            val a = (-90.0 + k * 36.0) * PI / 180.0
            val rad = if (k % 2 == 0) outer else inner
            val px = sx + cos(a).toFloat() * rad
            val py = midY + sin(a).toFloat() * rad
            if (k == 0) star.moveTo(px, py) else star.lineTo(px, py)
        }
        star.close()
        drawPath(star, Color(0xFFF2A922))
        drawPath(star, Color(0xFFC47E0E), style = Stroke(r * 0.11f))
    }
}

@Composable
internal fun OddTilePicture(side: Dp) {
    Box(Modifier.size(side), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val s = size.minDimension
            val o = Offset((size.width - s) / 2, (size.height - s) / 2)
            fun p(x: Float, y: Float) = o + Offset(x * s, y * s)
            drawCircle(Color(0xFFFFFBF0), s * 0.5f, p(0.5f, 0.5f))
            drawCircle(Color(0xFF8CCB5E), s * 0.47f, p(0.5f, 0.5f))
            for ((x, y) in listOf(0.62f to 0.3f, 0.84f to 0.55f, 0.62f to 0.8f)) {
                drawOval(Color(0xFF9C8A72), p(x, y) - Offset(s * 0.13f, s * 0.05f), Size(s * 0.26f, s * 0.13f))
                drawOval(Color(0xFFD9C7AA), p(x, y) - Offset(s * 0.13f, s * 0.07f), Size(s * 0.26f, s * 0.13f))
            }
            drawOddThing(OddThing(OddShape.TULIP, OddTint.RED), p(0.62f, 0.27f), s * 0.1f)
            drawOddThing(OddThing(OddShape.TULIP, OddTint.RED), p(0.62f, 0.77f), s * 0.1f)
            drawOddThing(OddThing(OddShape.TULIP, OddTint.BLUE), p(0.84f, 0.52f), s * 0.1f)
        }
        Box(Modifier.align(Alignment.Center).offset(x = -side * 0.18f, y = side * 0.02f).size(side * 0.42f)) {
            Critter(Species.ROBOT, Modifier.fillMaxSize(), Color(0xFFFFCC80), animate = false)
        }
    }
}

@Composable
internal fun SignsTilePicture(side: Dp) {
    Box(Modifier.size(side), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val s = size.minDimension
            val o = Offset((size.width - s) / 2, (size.height - s) / 2)
            fun p(x: Float, y: Float) = o + Offset(x * s, y * s)
            drawCircle(Color(0xFFFFFBF0), s * 0.5f, p(0.5f, 0.5f))
            drawCircle(Color(0xFF8CCB5E), s * 0.47f, p(0.5f, 0.5f))
            drawRuleStone(p(0.66f, 0.72f), s * 0.42f, signColor(SignColor.BLUE), false)
            // sign post with a rule card
            drawLine(Color(0xFF8A6A45), p(0.8f, 0.62f), p(0.8f, 0.2f), s * 0.035f, StrokeCap.Round)
            drawRoundRect(Color.White, p(0.5f, 0.12f), Size(s * 0.44f, s * 0.2f), CornerRadius(s * 0.04f))
            drawCircle(signColor(SignColor.BLUE), s * 0.055f, p(0.6f, 0.22f))
            drawRoundRect(Color(RoryGames.color(Cmd.UP)), p(0.72f, 0.15f), Size(s * 0.15f, s * 0.14f), CornerRadius(s * 0.03f))
            drawArrowShape(p(0.795f, 0.22f), s * 0.05f, Cmd.UP)
        }
        Box(Modifier.align(Alignment.Center).offset(x = -side * 0.18f, y = side * 0.06f).size(side * 0.42f)) {
            Critter(Species.ROBOT, Modifier.fillMaxSize(), Color(0xFFFFCC80), animate = false)
        }
    }
}

/** Top-bar chip for Rory's Signs: a drawn signpost (the 🪧 emoji is not in the app's emoji font and showed as a "0"). */
@Composable
internal fun SignsChip(modifier: Modifier = Modifier) {
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(999.dp)
    Box(
        modifier
            .height(40.dp)
            .shadow(2.dp, shape)
            .clip(shape)
            .background(Color(0xFFFFFBF2))
            .border(1.5.dp, Color(0xFFE0D4BE), shape)
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(28.dp)) {
            val s = size.minDimension
            val post = Color(0xFF8A6A45)
            drawLine(post, Offset(s * 0.5f, s * 0.2f), Offset(s * 0.5f, s * 0.95f), s * 0.09f, StrokeCap.Round)
            // Upper sign pointing right
            val a = Path().apply {
                moveTo(s * 0.12f, s * 0.14f); lineTo(s * 0.72f, s * 0.14f); lineTo(s * 0.9f, s * 0.29f)
                lineTo(s * 0.72f, s * 0.44f); lineTo(s * 0.12f, s * 0.44f); close()
            }
            drawPath(a, Color(0xFF6EA5EB))
            drawPath(a, Color(0xFF3E6FB0), style = Stroke(s * 0.04f))
            // Lower sign pointing left
            val b = Path().apply {
                moveTo(s * 0.88f, s * 0.52f); lineTo(s * 0.28f, s * 0.52f); lineTo(s * 0.1f, s * 0.67f)
                lineTo(s * 0.28f, s * 0.82f); lineTo(s * 0.88f, s * 0.82f); close()
            }
            drawPath(b, Color(0xFFF5D76E))
            drawPath(b, Color(0xFFB89A3A), style = Stroke(s * 0.04f))
        }
    }
}

/** Always-visible goal: a steady golden ring and a small flag, with the existing gentle pulse. */
internal fun DrawScope.drawSignsGoal(col: Int, row: Int, cols: Int, cs: Float, pulse: Float) {
    val stone = Offset((col + 0.5f) * cs, (row + 0.5f) * cs)
    val side = if (col == cols - 1) -1f else 1f
    val ctr = stone - Offset(0f, cs * 0.06f)
    val w = cs * (0.90f + 0.08f * pulse)
    val h = cs * (0.76f + 0.08f * pulse)
    val tl = stone - Offset(w / 2f, h / 2f)
    drawOval(Color(0xFFFFD54F).copy(alpha = 0.28f + 0.27f * pulse), tl, Size(w, h))
    drawOval(Color(0xFFFFF6D5), tl, Size(w, h), style = Stroke(cs * 0.085f))
    drawOval(Color(0xFFD9A21B), tl, Size(w, h), style = Stroke(cs * 0.05f))
    val x = stone.x + side * cs * 0.23f
    val bottom = stone.y + cs * 0.18f
    val top = stone.y - cs * (0.40f + 0.03f * pulse)
    drawLine(Color(0xFF5D432C), Offset(x, bottom), Offset(x, top), cs * 0.035f, StrokeCap.Round)
    val flag = Path().apply {
        moveTo(x, top)
        lineTo(x + side * cs * 0.22f, top + cs * 0.09f)
        lineTo(x, top + cs * 0.18f)
        close()
    }
    drawPath(flag, Color(0xFFE85D4A))
    drawPath(flag, Color(0xFF5D432C), style = Stroke(cs * 0.018f))
    drawFlower(FlowerSpec(FlowerKind.DAISY), ctr - Offset(side * cs * 0.10f, 0f), cs * 0.24f * (1f + 0.14f * pulse))
}
