package com.zeronolidge.speechapp.ui.challenge

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zeronolidge.speechapp.logic.FlowerColor
import com.zeronolidge.speechapp.logic.FlowerKind
import com.zeronolidge.speechapp.logic.FlowerPuzzle
import com.zeronolidge.speechapp.logic.FlowerRequest
import com.zeronolidge.speechapp.logic.FlowerSize
import com.zeronolidge.speechapp.logic.FlowerSpec
import com.zeronolidge.speechapp.logic.Species
import com.zeronolidge.speechapp.ui.art.Critter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal fun flowerFillColor(c: FlowerColor, picked: Boolean): Color = if (picked) {
    Color(0xFFBDB9B2)
} else when (c) {
    FlowerColor.YELLOW -> Color(0xFFFFCA28)
    FlowerColor.RED -> Color(0xFFE53946)
    FlowerColor.WHITE -> Color(0xFFFFFFFF)
    FlowerColor.PINK -> Color(0xFFF078B6)
}

internal fun flowerDarkColor(c: FlowerColor, picked: Boolean): Color = if (picked) {
    Color(0xFF8E8A84)
} else when (c) {
    FlowerColor.YELLOW -> Color(0xFFD99A14)
    FlowerColor.RED -> Color(0xFFAD1F2C)
    FlowerColor.WHITE -> Color(0xFFC9C5BD)
    FlowerColor.PINK -> Color(0xFFC44F8C)
}

/**
 * Draw one of the 5 distinct flowers centered around [center] with bounding radius [radius].
 * - SNOWDROP is drawn as a white bell hanging down from a curved arching stem (never like the flat star daisy).
 * - DAISY is a flat white star of petals with a bright yellow center.
 * - SUNFLOWER is a big yellow petal ring with a large dark-brown center.
 * - ROSE is a lush round crimson bloom with spiral petals.
 * - TULIP is a 3-pointed cup bloom.
 * When [picked] is true, the flower is muted gray with a drawn gray checkmark badge (never green).
 */
internal fun DrawScope.drawFlower(
    spec: FlowerSpec,
    center: Offset,
    radius: Float,
    picked: Boolean = false,
    faded: Boolean = false,
) {
    val scale = when (spec.size) {
        FlowerSize.BIG -> 1.18f
        FlowerSize.SMALL -> 0.66f
        FlowerSize.NORMAL -> 1.0f
    }
    val r = radius * scale
    val muted = picked || faded
    val stemCol = if (muted) Color(0xFFC2BEB7) else Color(0xFF3E8E35)
    val leafCol = if (muted) Color(0xFFCCC8C1) else Color(0xFF4CA341)
    val baseY = center.y + r * 0.82f

    when (spec.kind) {
        FlowerKind.SUNFLOWER -> {
            val head = Offset(center.x, center.y - r * 0.14f)
            // Stem + leaf
            drawLine(stemCol, Offset(head.x, head.y + r * 0.35f), Offset(head.x, baseY), strokeWidth = r * 0.14f, cap = StrokeCap.Round)
            drawOval(leafCol, Offset(head.x + r * 0.02f, head.y + r * 0.44f), Size(r * 0.42f, r * 0.22f))
            // 12 golden petals
            val petFill = flowerFillColor(FlowerColor.YELLOW, muted)
            val petEdge = flowerDarkColor(FlowerColor.YELLOW, muted)
            val pr = r * 0.56f
            for (k in 0 until 12) {
                val deg = k * 30f
                rotate(deg, head) {
                    drawOval(petFill, Offset(head.x - r * 0.14f, head.y - pr - r * 0.12f), Size(r * 0.28f, r * 0.42f))
                    drawOval(petEdge, Offset(head.x - r * 0.14f, head.y - pr - r * 0.12f), Size(r * 0.28f, r * 0.42f), style = Stroke(r * 0.025f))
                }
            }
            // Big rich brown center
            val ctrCol = if (muted) Color(0xFF8C8880) else Color(0xFF6B3E1E)
            val ctrHi = if (muted) Color(0xFFA09C94) else Color(0xFF87522B)
            drawCircle(ctrCol, r * 0.34f, head)
            drawCircle(ctrHi, r * 0.18f, head - Offset(r * 0.06f, r * 0.06f))
        }

        FlowerKind.SNOWDROP -> {
            // Ruby's art note: white bell hanging down from a curved arching stem,
            // clearly different from the flat white star daisy!
            val stemX = center.x - r * 0.24f
            val archTop = Offset(center.x + r * 0.04f, center.y - r * 0.72f)
            val bellTop = Offset(center.x + r * 0.26f, center.y - r * 0.36f)
            // Graceful arching green stem
            val stemPath = Path().apply {
                moveTo(stemX, baseY)
                cubicTo(stemX - r * 0.06f, center.y - r * 0.52f, archTop.x - r * 0.06f, archTop.y, bellTop.x, bellTop.y)
            }
            drawPath(stemPath, stemCol, style = Stroke(r * 0.12f, cap = StrokeCap.Round))
            // Slim upright blade leaf on the left side of the stem
            val leafPath = Path().apply {
                moveTo(stemX, baseY - r * 0.05f)
                quadraticTo(stemX - r * 0.36f, center.y + r * 0.10f, stemX - r * 0.20f, center.y - r * 0.38f)
                quadraticTo(stemX - r * 0.04f, center.y + r * 0.05f, stemX + r * 0.04f, baseY - r * 0.05f)
                close()
            }
            drawPath(leafPath, leafCol)
            // Little green ovary / calyx cap at the top of the hanging bell
            drawOval(stemCol, Offset(bellTop.x - r * 0.12f, bellTop.y - r * 0.06f), Size(r * 0.24f, r * 0.20f))
            // Hanging white bell (3 drooping white petals curving down into a bell silhouette)
            val whiteFill = if (muted) Color(0xFFD2CEC7) else Color(0xFFFFFFFF)
            val bellEdge = if (muted) Color(0xFF96928B) else Color(0xFFB5B2AA)
            val innerTip = if (muted) Color(0xFFA6A29B) else Color(0xFF81C784)
            val bellY = bellTop.y + r * 0.10f
            // Center inner bell skirt with soft green tip
            val innerBell = Path().apply {
                moveTo(bellTop.x - r * 0.14f, bellY)
                lineTo(bellTop.x - r * 0.20f, bellY + r * 0.50f)
                quadraticTo(bellTop.x, bellY + r * 0.62f, bellTop.x + r * 0.20f, bellY + r * 0.50f)
                lineTo(bellTop.x + r * 0.14f, bellY)
                close()
            }
            drawPath(innerBell, whiteFill)
            drawPath(innerBell, bellEdge, style = Stroke(r * 0.04f, join = StrokeJoin.Round))
            // Soft green crescent mark near bottom of inner bell
            drawOval(innerTip, Offset(bellTop.x - r * 0.10f, bellY + r * 0.40f), Size(r * 0.20f, r * 0.11f))
            // Left drooping outer white petal
            val leftPetal = Path().apply {
                moveTo(bellTop.x - r * 0.04f, bellY)
                cubicTo(bellTop.x - r * 0.36f, bellY + r * 0.08f, bellTop.x - r * 0.44f, bellY + r * 0.38f, bellTop.x - r * 0.26f, bellY + r * 0.60f)
                quadraticTo(bellTop.x - r * 0.10f, bellY + r * 0.34f, bellTop.x - r * 0.02f, bellY + r * 0.04f)
                close()
            }
            drawPath(leftPetal, whiteFill)
            drawPath(leftPetal, bellEdge, style = Stroke(r * 0.045f, join = StrokeJoin.Round))
            // Right drooping outer white petal
            val rightPetal = Path().apply {
                moveTo(bellTop.x + r * 0.04f, bellY)
                cubicTo(bellTop.x + r * 0.36f, bellY + r * 0.08f, bellTop.x + r * 0.44f, bellY + r * 0.38f, bellTop.x + r * 0.26f, bellY + r * 0.60f)
                quadraticTo(bellTop.x + r * 0.10f, bellY + r * 0.34f, bellTop.x + r * 0.02f, bellY + r * 0.04f)
                close()
            }
            drawPath(rightPetal, whiteFill)
            drawPath(rightPetal, bellEdge, style = Stroke(r * 0.045f, join = StrokeJoin.Round))
        }

        FlowerKind.ROSE -> {
            val head = Offset(center.x, center.y - r * 0.16f)
            drawLine(stemCol, Offset(head.x, head.y + r * 0.35f), Offset(head.x, baseY), strokeWidth = r * 0.13f, cap = StrokeCap.Round)
            drawOval(leafCol, Offset(head.x + r * 0.02f, head.y + r * 0.44f), Size(r * 0.40f, r * 0.20f))
            val fill = flowerFillColor(spec.color, muted)
            val dark = flowerDarkColor(spec.color, muted)
            val hi = if (muted) Color(0xFFD0CCC5) else Color(0xFFF46D78)
            // Outer scalloped rose bloom
            for (k in 0 until 5) {
                val a = k * 2f * PI.toFloat() / 5f
                drawCircle(fill, r * 0.32f, head + Offset(cos(a) * r * 0.20f, sin(a) * r * 0.20f))
            }
            drawCircle(fill, r * 0.44f, head)
            drawCircle(dark, r * 0.44f, head, style = Stroke(r * 0.04f))
            // Classic rose spiral arcs inside
            drawArc(dark, 20f, 220f, false, Offset(head.x - r * 0.30f, head.y - r * 0.30f), Size(r * 0.60f, r * 0.60f), style = Stroke(r * 0.075f, cap = StrokeCap.Round))
            drawArc(dark, 180f, 230f, false, Offset(head.x - r * 0.18f, head.y - r * 0.18f), Size(r * 0.36f, r * 0.36f), style = Stroke(r * 0.07f, cap = StrokeCap.Round))
            drawCircle(hi, r * 0.09f, head - Offset(r * 0.04f, r * 0.04f))
        }

        FlowerKind.DAISY -> {
            // Flat white star with bright yellow center
            val head = Offset(center.x, center.y - r * 0.16f)
            drawLine(stemCol, Offset(head.x, head.y + r * 0.35f), Offset(head.x, baseY), strokeWidth = r * 0.12f, cap = StrokeCap.Round)
            drawOval(leafCol, Offset(head.x + r * 0.02f, head.y + r * 0.46f), Size(r * 0.38f, r * 0.19f))
            val petFill = if (muted) Color(0xFFD2CEC7) else Color(0xFFFFFFFF)
            val petEdge = if (muted) Color(0xFF96928B) else Color(0xFFC4C0B8)
            for (k in 0 until 8) {
                val deg = k * 45f
                rotate(deg, head) {
                    drawOval(petFill, Offset(head.x - r * 0.15f, head.y - r * 0.64f), Size(r * 0.30f, r * 0.48f))
                    drawOval(petEdge, Offset(head.x - r * 0.15f, head.y - r * 0.64f), Size(r * 0.30f, r * 0.48f), style = Stroke(r * 0.03f))
                }
            }
            val yellowCtr = if (muted) Color(0xFFA8A49C) else Color(0xFFFFCA28)
            val yellowRim = if (muted) Color(0xFF8C8880) else Color(0xFFE09F18)
            drawCircle(yellowCtr, r * 0.25f, head)
            drawCircle(yellowRim, r * 0.25f, head, style = Stroke(r * 0.03f))
        }

        FlowerKind.TULIP -> {
            val head = Offset(center.x, center.y - r * 0.16f)
            drawLine(stemCol, Offset(head.x, head.y + r * 0.34f), Offset(head.x, baseY), strokeWidth = r * 0.13f, cap = StrokeCap.Round)
            drawOval(leafCol, Offset(head.x + r * 0.02f, head.y + r * 0.44f), Size(r * 0.40f, r * 0.20f))
            val fill = flowerFillColor(spec.color, muted)
            val dark = flowerDarkColor(spec.color, muted)
            val cup = Path().apply {
                moveTo(head.x - r * 0.42f, head.y - r * 0.46f)
                lineTo(head.x - r * 0.16f, head.y - r * 0.18f)
                lineTo(head.x, head.y - r * 0.54f)
                lineTo(head.x + r * 0.16f, head.y - r * 0.18f)
                lineTo(head.x + r * 0.42f, head.y - r * 0.46f)
                cubicTo(head.x + r * 0.46f, head.y + r * 0.28f, head.x + r * 0.26f, head.y + r * 0.44f, head.x, head.y + r * 0.44f)
                cubicTo(head.x - r * 0.26f, head.y + r * 0.44f, head.x - r * 0.46f, head.y + r * 0.28f, head.x - r * 0.42f, head.y - r * 0.46f)
                close()
            }
            drawPath(cup, fill)
            drawPath(cup, dark, style = Stroke(r * 0.045f, join = StrokeJoin.Round))
        }
    }

    if (picked) {
        // Gray checkmark badge (never green)
        val br = radius * 0.34f
        val bc = Offset(center.x + radius * 0.48f, center.y - radius * 0.44f)
        drawCircle(Color(0xFFE4E1DA), br, bc)
        drawCircle(Color(0xFF96928A), br, bc, style = Stroke(br * 0.18f))
        val ck = Path().apply {
            moveTo(bc.x - br * 0.44f, bc.y + br * 0.04f)
            lineTo(bc.x - br * 0.10f, bc.y + br * 0.38f)
            lineTo(bc.x + br * 0.48f, bc.y - br * 0.36f)
        }
        drawPath(ck, Color(0xFF66625B), style = Stroke(br * 0.26f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** Small blue trapezoid vase in the top bar that fills with picked flowers. */
@Composable
internal fun FlowerVase(picked: List<FlowerSpec>, modifier: Modifier = Modifier) {
    Canvas(modifier.size(width = 56.dp, height = 56.dp)) {
        val w = size.width
        val h = size.height
        // Draw up to 4 picked flowers peeking out of the vase rim
        val shown = picked.takeLast(4)
        shown.forEachIndexed { idx, spec ->
            val frac = if (shown.size == 1) 0.5f else 0.26f + 0.48f * idx / (shown.size - 1)
            val fx = w * frac
            val fy = h * (if (idx % 2 == 0) 0.26f else 0.20f)
            drawFlower(spec.copy(size = FlowerSize.NORMAL), Offset(fx, fy), w * 0.20f, picked = false)
        }
        // Blue trapezoid vase (Ruby's storyboard)
        val vase = Path().apply {
            moveTo(w * 0.18f, h * 0.42f)
            lineTo(w * 0.82f, h * 0.42f)
            lineTo(w * 0.70f, h * 0.94f)
            lineTo(w * 0.30f, h * 0.94f)
            close()
        }
        drawPath(vase, Color(0xFF6DA6D8))
        drawPath(vase, Color(0xFF477BA8), style = Stroke(w * 0.045f, join = StrokeJoin.Round))
        // Soft vase highlight
        drawLine(Color(0xFF9AC5EB), Offset(w * 0.30f, h * 0.52f), Offset(w * 0.36f, h * 0.84f), strokeWidth = w * 0.06f, cap = StrokeCap.Round)
    }
}

/** Practice menu tile picture for "Rory's Flower Path": Rory on a stone with a big sunflower. */
@Composable
internal fun FlowerTilePicture(side: Dp) {
    Box(Modifier.size(side), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val s = size.minDimension
            val o = Offset((size.width - s) / 2, (size.height - s) / 2)
            fun p(x: Float, y: Float) = o + Offset(x * s, y * s)
            drawCircle(Color(0xFFFFFBF0), s * 0.5f, p(0.5f, 0.5f))
            drawCircle(Color(0xFF8CCB5E), s * 0.47f, p(0.5f, 0.5f))
            // Two stones on a path: Rory + big sunflower on the main stone
            val s1 = p(0.46f, 0.68f)
            drawOval(Color(0xFF9C8A72), s1 - Offset(s * 0.30f, s * 0.12f), Size(s * 0.60f, s * 0.28f))
            drawOval(Color(0xFFD9C7AA), s1 - Offset(s * 0.30f, s * 0.15f), Size(s * 0.60f, s * 0.28f))
            val s2 = p(0.76f, 0.36f)
            drawOval(Color(0xFF9C8A72), s2 - Offset(s * 0.15f, s * 0.07f), Size(s * 0.30f, s * 0.17f))
            drawOval(Color(0xFFD9C7AA), s2 - Offset(s * 0.15f, s * 0.095f), Size(s * 0.30f, s * 0.17f))
            // Big bright sunflower on Rory's stone
            drawFlower(FlowerSpec(FlowerKind.SUNFLOWER, FlowerColor.YELLOW), p(0.66f, 0.48f), s * 0.24f)
        }
        Box(Modifier.align(Alignment.Center).offset(x = -side * 0.14f, y = -side * 0.04f).size(side * 0.42f)) {
            Critter(Species.ROBOT, Modifier.fillMaxSize(), Color(0xFFFFCC80), animate = false)
        }
    }
}

/** Picture card above the board showing Rory's current request (no reading needed). */
@Composable
internal fun FlowerRequestCard(puzzle: FlowerPuzzle, compact: Boolean = false, modifier: Modifier = Modifier) {
    val isTwoRules = puzzle.request is FlowerRequest.TwoRules
    val cardH = if (isTwoRules) (if (compact) 58.dp else 74.dp) else (if (compact) 54.dp else 66.dp)
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .height(cardH)
            .shadow(2.dp, shape)
            .clip(shape)
            .background(Color.White)
            .border(2.dp, Color(0xFFD2C0A2), shape)
            .padding(horizontal = if (compact) 12.dp else 16.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        when (val req = puzzle.request) {
            is FlowerRequest.OneKind -> {
                Canvas(Modifier.size(cardH - 12.dp)) {
                    drawFlower(req.spec, center, size.minDimension * 0.44f)
                }
            }
            is FlowerRequest.ByColor -> {
                Canvas(Modifier.size(cardH - 14.dp)) {
                    val col = flowerFillColor(req.color, false)
                    val edge = flowerDarkColor(req.color, false)
                    drawCircle(col, size.minDimension * 0.40f, center)
                    drawCircle(edge, size.minDimension * 0.40f, center, style = Stroke(size.minDimension * 0.07f))
                }
            }
            is FlowerRequest.Count -> {
                Text(
                    "${req.target}",
                    fontSize = if (compact) 30.sp else 36.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF3E342A),
                )
            }
            is FlowerRequest.Order -> {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    req.sequence.forEachIndexed { idx, spec ->
                        Canvas(Modifier.size(cardH - 14.dp)) {
                            drawFlower(spec, center, size.minDimension * 0.44f)
                        }
                        if (idx < req.sequence.lastIndex) {
                            Canvas(Modifier.size(16.dp)) {
                                val p = Path().apply {
                                    moveTo(size.width * 0.15f, size.height * 0.5f)
                                    lineTo(size.width * 0.80f, size.height * 0.5f)
                                    moveTo(size.width * 0.55f, size.height * 0.22f)
                                    lineTo(size.width * 0.85f, size.height * 0.5f)
                                    lineTo(size.width * 0.55f, size.height * 0.78f)
                                }
                                drawPath(p, Color(0xFF9C8A72), style = Stroke(3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                            }
                        }
                    }
                }
            }
            is FlowerRequest.Pattern -> {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    req.shown.forEach { spec ->
                        Canvas(Modifier.size(cardH - 16.dp)) {
                            drawFlower(spec, center, size.minDimension * 0.44f)
                        }
                    }
                    Box(
                        Modifier
                            .size(cardH - 14.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(2.5.dp, Color(0xFFF2B33D), RoundedCornerShape(10.dp))
                            .background(Color(0xFFFFFCF2)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("?", fontSize = if (compact) 24.sp else 28.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFE09F18))
                    }
                }
            }
            is FlowerRequest.SortBaskets -> {
                // Two mini basket icons (big + small)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Canvas(Modifier.size(cardH - 12.dp)) {
                        drawFlower(FlowerSpec(FlowerKind.SUNFLOWER, FlowerColor.YELLOW, FlowerSize.BIG), center, size.minDimension * 0.38f)
                    }
                    Canvas(Modifier.size(cardH - 12.dp)) {
                        drawFlower(FlowerSpec(FlowerKind.DAISY, FlowerColor.WHITE, FlowerSize.SMALL), center, size.minDimension * 0.42f)
                    }
                }
            }
            is FlowerRequest.TwoRules -> {
                val wantBig = req.size == FlowerSize.BIG
                val dotSize = cardH - 22.dp
                val bigBox = cardH - 10.dp
                val smallBox = cardH - 16.dp
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    // Rule 1: Color dot
                    Canvas(Modifier.size(dotSize)) {
                        val col = flowerFillColor(req.color, false)
                        val edge = flowerDarkColor(req.color, false)
                        drawCircle(col, size.minDimension * 0.40f, center)
                        drawCircle(edge, size.minDimension * 0.40f, center, style = Stroke(size.minDimension * 0.075f))
                    }
                    // Subtle vertical separator between color rule and size rule
                    Box(Modifier.width(1.5.dp).height(cardH - 22.dp).background(Color(0xFFE2D8C8)))
                    // Rule 2: Big flower beside small flower; requested size ringed, other faded
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
                        Canvas(Modifier.size(bigBox)) {
                            if (wantBig) {
                                drawCircle(Color(0xFFFFF8E1), size.minDimension * 0.47f, center)
                                drawCircle(Color(0xFFF2B33D), size.minDimension * 0.47f, center, style = Stroke(size.minDimension * 0.075f))
                            }
                            drawFlower(req.preview.copy(size = FlowerSize.NORMAL), center, size.minDimension * 0.39f, faded = !wantBig)
                        }
                        Canvas(Modifier.size(smallBox)) {
                            val sc = Offset(center.x, center.y + size.height * 0.08f)
                            if (!wantBig) {
                                drawCircle(Color(0xFFFFF8E1), size.minDimension * 0.45f, sc)
                                drawCircle(Color(0xFFF2B33D), size.minDimension * 0.45f, sc, style = Stroke(size.minDimension * 0.08f))
                            }
                            drawFlower(req.preview.copy(size = FlowerSize.NORMAL), sc, size.minDimension * 0.23f, faded = wantBig)
                        }
                    }
                }
            }
        }
    }
}

/** Neutral 5-petal blossom badge for the Flower Path top bar (not a sunflower or any specific game flower). */
@Composable
internal fun NeutralFlowerChip(modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(999.dp)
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
        Canvas(Modifier.size(26.dp)) {
            val r = size.minDimension * 0.46f
            val petFill = Color(0xFFC9B6E4) // soft neutral pastel lavender blossom
            val petEdge = Color(0xFF9B84BC)
            for (k in 0 until 5) {
                val a = (k * 72f - 90f) * PI.toFloat() / 180f
                val pc = center + Offset(cos(a) * r * 0.52f, sin(a) * r * 0.52f)
                drawCircle(petFill, r * 0.36f, pc)
                drawCircle(petEdge, r * 0.36f, pc, style = Stroke(r * 0.08f))
            }
            drawCircle(Color(0xFFFFF7E6), r * 0.28f, center)
            drawCircle(Color(0xFFB59F7E), r * 0.28f, center, style = Stroke(r * 0.07f))
        }
    }
}

/**
 * Wooden BIG and SMALL sorting baskets for Rung 6 (display-only, no basket tap):
 * - Big basket is ~1.5x wider & taller than small basket, with size-matched emblems of the board's flower type.
 * - The active target basket has a STEADY warm glow (no pulsing/flashing); the inactive basket is dimmed.
 */
@Composable
internal fun FlowerBasketsRow(
    emblemFlower: FlowerSpec,
    bigFlowers: List<FlowerSpec>,
    smallFlowers: List<FlowerSpec>,
    activeTarget: FlowerSize?,
    compact: Boolean = false,
    hintPulse: Float = 0f,
) {
    val bigW = if (compact) 100.dp else 132.dp
    val bigH = if (compact) 60.dp else 88.dp
    val smallW = if (compact) 66.dp else 88.dp
    val smallH = if (compact) 42.dp else 62.dp
    Row(
        horizontalArrangement = Arrangement.spacedBy(if (compact) 14.dp else 20.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        BasketCard(
            sizeKind = FlowerSize.BIG,
            emblem = emblemFlower.copy(size = FlowerSize.BIG),
            collected = bigFlowers,
            glow = activeTarget == FlowerSize.BIG,
            dimmed = activeTarget != null && activeTarget != FlowerSize.BIG,
            bw = bigW,
            bh = bigH,
            visualHeightFrac = 0.72f,
            pulse = if (activeTarget == FlowerSize.BIG) hintPulse else 0f,
        )
        BasketCard(
            sizeKind = FlowerSize.SMALL,
            emblem = emblemFlower.copy(size = FlowerSize.SMALL),
            collected = smallFlowers,
            glow = activeTarget == FlowerSize.SMALL,
            dimmed = activeTarget != null && activeTarget != FlowerSize.SMALL,
            bw = smallW,
            bh = smallH,
            visualHeightFrac = 0.68f,
            pulse = if (activeTarget == FlowerSize.SMALL) hintPulse else 0f,
        )
    }
}

@Composable
private fun BasketCard(
    sizeKind: FlowerSize,
    emblem: FlowerSpec,
    collected: List<FlowerSpec>,
    glow: Boolean,
    dimmed: Boolean,
    bw: Dp,
    bh: Dp,
    visualHeightFrac: Float,
    pulse: Float = 0f,
) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        Modifier
            .size(bw, bh)
            .alpha(if (dimmed) 0.42f else 1f)
            .graphicsLayer {
                val sc = 1f + 0.06f * pulse
                scaleX = sc
                scaleY = sc
            },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val bodyH = h * visualHeightFrac
            val topY = h - bodyH - h * 0.06f
            val left = w * 0.07f
            val bodyW = w * 0.86f

            // Warm golden glow behind the active target basket (gently expands on idle hint)
            if (glow) {
                val extra = 8f * pulse
                drawRoundRect(
                    Color(0xFFFFD54F).copy(alpha = 0.34f + 0.34f * pulse),
                    Offset(left - 8f - extra, topY - 8f - extra),
                    Size(bodyW + 16f + extra * 2f, bodyH + 16f + extra * 2f),
                    CornerRadius(18f + extra * 0.5f, 18f + extra * 0.5f),
                )
                drawRoundRect(
                    Color(0xFFFFCA28).copy(alpha = 0.60f + 0.28f * pulse),
                    Offset(left - 4f - extra * 0.5f, topY - 4f - extra * 0.5f),
                    Size(bodyW + 8f + extra, bodyH + 8f + extra),
                    CornerRadius(15f, 15f),
                )
            }

            // Collected flowers peeking above basket rim
            val shown = collected.takeLast(3)
            shown.forEachIndexed { idx, spec ->
                val frac = if (shown.size == 1) 0.5f else 0.28f + 0.44f * idx / (shown.size - 1)
                val fx = left + bodyW * frac
                drawFlower(spec.copy(size = FlowerSize.NORMAL), Offset(fx, topY - bodyH * 0.04f), bodyH * 0.34f)
            }

            // Wooden woven basket body
            drawRoundRect(Color(0xFFB57C47), Offset(left, topY), Size(bodyW, bodyH), CornerRadius(12f, 12f))
            val slats = if (sizeKind == FlowerSize.BIG) 6 else 4
            for (k in 1 until slats) {
                val x = left + bodyW * k / slats
                drawLine(Color(0xFF966132), Offset(x, topY + 3f), Offset(x, topY + bodyH - 3f), strokeWidth = 2f)
            }
            val borderCol = if (glow) Color(0xFFF2A91B) else Color(0xFF7D4E24)
            val borderW = if (glow) 5f else 3.5f
            drawRoundRect(borderCol, Offset(left, topY), Size(bodyW, bodyH), CornerRadius(12f, 12f), style = Stroke(borderW))

            // Size-matched flower emblem centered on basket front
            val er = if (sizeKind == FlowerSize.BIG) bodyH * 0.42f else bodyH * 0.27f
            drawFlower(emblem.copy(size = FlowerSize.NORMAL), Offset(left + bodyW * 0.5f, topY + bodyH * 0.52f), er)
        }
    }
}
