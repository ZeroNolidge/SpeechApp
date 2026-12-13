package com.zeronolidge.speechapp.ui.art

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import com.zeronolidge.speechapp.logic.Animal
import com.zeronolidge.speechapp.logic.AnimalHome
import com.zeronolidge.speechapp.logic.Deco
import com.zeronolidge.speechapp.logic.DecoKind
import com.zeronolidge.speechapp.logic.DecoZone
import com.zeronolidge.speechapp.logic.FarKind
import com.zeronolidge.speechapp.logic.TimeOfDay
import com.zeronolidge.speechapp.logic.Titan
import com.zeronolidge.speechapp.logic.TitanEdges
import com.zeronolidge.speechapp.logic.TitanLook
import com.zeronolidge.speechapp.logic.TitanScenery
import com.zeronolidge.speechapp.logic.TitanScene
import com.zeronolidge.speechapp.logic.WaterTint
import com.zeronolidge.speechapp.logic.Weather
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private fun mix(a: Color, b: Color, f: Float) = lerp(a, b, f.coerceIn(0f, 1f))
private fun fract(x: Float) = x - floor(x)
private fun hashf(n: Float) = fract(abs(sin(n * 12.9898f) * 43758.547f))
private fun posMod(x: Float, m: Float): Float { val r = x % m; return if (r < 0f) r + m else r }

/** test68: one run's colours: a base look's land colours under a time of day, weather and water tint. */
private class Scene(
    val skyTop: Color, val sky: Color, val tree: Color, val trunk: Color, val moss: Color,
    val bank: Color, val water: Color, val deep: Color,
)

private fun scene(sc: TitanScenery): Scene {
    var tree: Color; var trunk: Color; var moss: Color; var bank: Color
    when (sc.look) {
        TitanLook.SUNNY -> { tree = Color(0xFF6E9E57); trunk = Color(0xFF8D6E63); moss = Color(0xFFA9C79A); bank = Color(0xFF7FB069) }
        TitanLook.RAINY -> { tree = Color(0xFF6A9161); trunk = Color(0xFF7E675C); moss = Color(0xFF9DB79A); bank = Color(0xFF739F68) }
        TitanLook.SUNSET -> { tree = Color(0xFF6C9450); trunk = Color(0xFF8A6656); moss = Color(0xFFB3C48E); bank = Color(0xFF79A85F) }
        TitanLook.MISTY -> { tree = Color(0xFF86A986); trunk = Color(0xFF8F7C72); moss = Color(0xFFBCCFB9); bank = Color(0xFF8DB27E) }
        TitanLook.JUNGLE -> { tree = Color(0xFF4E8D45); trunk = Color(0xFF7A5A43); moss = Color(0xFF8FBF7A); bank = Color(0xFF5E9E4F) }
        TitanLook.MARSH -> { tree = Color(0xFF8DAA4F); trunk = Color(0xFF8A7A4A); moss = Color(0xFFC2CF8A); bank = Color(0xFF94B45C) }
        TitanLook.MEADOW -> { tree = Color(0xFF7DB35F); trunk = Color(0xFF9A7B5C); moss = Color(0xFFB7D88F); bank = Color(0xFF8CC15F) }
    }
    var skyTop: Color; var sky: Color
    when (sc.time) {
        TimeOfDay.MORNING -> { skyTop = Color(0xFFFFC9B4); sky = Color(0xFFFFEAD0) }
        TimeOfDay.DAY -> { skyTop = Color(0xFFB5E2F0); sky = Color(0xFFD5EEF5) }
        TimeOfDay.SUNSET -> { skyTop = Color(0xFFFFB877); sky = Color(0xFFFFDDA6) }
        TimeOfDay.DUSK -> { skyTop = Color(0xFF8186C9); sky = Color(0xFFE6B8D4) }
    }
    val sw = when (sc.weather) { Weather.CLOUDY -> 0.35f; Weather.RAIN -> 0.6f; Weather.MIST -> 0.5f; Weather.CLEAR -> 0f }
    val swColor = when (sc.weather) { Weather.MIST -> Color(0xFFE6EEF0); Weather.RAIN -> Color(0xFFA9B6C0); else -> Color(0xFFCFD6DB) }
    skyTop = mix(skyTop, swColor, sw); sky = mix(sky, swColor, sw)
    val (w0, d0) = when (sc.water) {
        WaterTint.TEAL -> Color(0xFF5EB3C9) to Color(0xFF3F94AE)
        WaterTint.BLUE -> Color(0xFF5C9DD8) to Color(0xFF3E7DB8)
        WaterTint.GREEN -> Color(0xFF6AB89A) to Color(0xFF45966F)
        WaterTint.TURQUOISE -> Color(0xFF4FC6C8) to Color(0xFF2FA4AB)
    }
    var water = mix(w0, sky, 0.07f); var deep = d0
    fun tintAll(c: Color, f: Float) { water = mix(water, c, f); deep = mix(deep, c, f * 0.8f); tree = mix(tree, c, f); trunk = mix(trunk, c, f); moss = mix(moss, c, f); bank = mix(bank, c, f) }
    when (sc.time) {
        TimeOfDay.DUSK -> tintAll(Color(0xFF3C4F8C), 0.2f)
        TimeOfDay.SUNSET -> tintAll(Color(0xFFFF9A5A), 0.1f)
        TimeOfDay.MORNING -> tintAll(Color(0xFFFFC9A8), 0.08f)
        TimeOfDay.DAY -> {}
    }
    when (sc.weather) {
        Weather.RAIN -> tintAll(Color(0xFF6F8590), 0.18f)
        Weather.CLOUDY -> tintAll(Color(0xFF8795A0), 0.08f)
        Weather.MIST -> tintAll(Color(0xFFE3EDEA), 0.2f)
        Weather.CLEAR -> {}
    }
    return Scene(skyTop, sky, tree, trunk, moss, bank, water, deep)
}

/** Draws [block] at [alpha] as one soft layer (so overlapping parts of an animal don't show through each other). */
private inline fun DrawScope.faded(alpha: Float, box: Titan.Box, block: DrawScope.() -> Unit) {
    val paint = Paint().apply { this.alpha = alpha }
    drawContext.canvas.saveLayer(Rect(box.x, box.y, box.right, box.bottom), paint)
    block()
    drawContext.canvas.restore()
}

/**
 * Sky, the far-off pieces (hills, a smoking volcano, palm clusters), the far bank's trees, the river in
 * three lanes, the edge foreground, rain/mist/fireflies and the ambient animals, all behind the game.
 * test68: [sc] mixes a base look with a time of day, weather and water tint. Rain and fireflies keep off
 * [keepOut]; the animals fade out near any [avoid] box (Rory, Bear, the cards, buttons, "Got it").
 * The foreground only sits along the top and bottom edges, never over the lanes' middles.
 */
fun DrawScope.titanSwamp(
    g: TitanGeom, scroll: Float, t: Float, sc: TitanScenery,
    keepOut: List<Titan.Box> = emptyList(), avoid: List<Titan.Box> = emptyList(), calm: Boolean = false,
) {
    val w = size.width
    val h = size.height
    val L = scene(sc)
    val look = sc.look
    TitanWater.color = L.water
    val b = g.band
    val u = min(b, w * 0.24f)
    drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(L.skyTop, L.sky), 0f, g.horizon), Offset.Zero, Size(w, g.horizon + 4f))

    // Sun, moon and stars.
    val sunVis = when (sc.weather) { Weather.RAIN -> 0f; Weather.CLOUDY -> 0.5f; Weather.MIST -> 0.6f; Weather.CLEAR -> 1f }
    val skyY = g.horizon - b * 0.12f
    when (sc.time) {
        TimeOfDay.MORNING -> if (sunVis > 0f) { drawCircle(Color(0xFFFFE6B0).copy(alpha = sunVis), b * 0.28f, Offset(w * 0.22f, skyY)); drawCircle(Color(0xFFFFC98A).copy(alpha = sunVis), b * 0.2f, Offset(w * 0.22f, skyY)) }
        TimeOfDay.DAY -> if (sunVis > 0f) { drawCircle(Color(0xFFFFF6C2).copy(alpha = sunVis), b * 0.24f, Offset(w * 0.6f, g.horizon - b * 0.16f)); drawCircle(Color(0xFFFFE680).copy(alpha = sunVis), b * 0.16f, Offset(w * 0.6f, g.horizon - b * 0.16f)) }
        TimeOfDay.SUNSET -> if (sunVis > 0f) { drawCircle(Color(0xFFFFE0A0).copy(alpha = sunVis), b * 0.30f, Offset(w * 0.78f, skyY)); drawCircle(Color(0xFFFFC266).copy(alpha = sunVis), b * 0.22f, Offset(w * 0.78f, skyY)) }
        TimeOfDay.DUSK -> {
            if (sc.weather != Weather.RAIN) {
                val mc = Offset(w * 0.36f, g.horizon - b * 0.08f)
                drawCircle(Color(0xFFF6F1D6), b * 0.12f, mc)
                drawCircle(L.skyTop, b * 0.1f, Offset(mc.x + b * 0.05f, mc.y - b * 0.02f))
                for (k in 0 until 8) {
                    val sx = hashf(k * 3f + sc.seed) * w
                    val sy = hashf(k * 5f + 2f + sc.seed) * g.horizon * 0.8f
                    drawCircle(Color(0xFFFFF8E0).copy(alpha = 0.8f), b * 0.01f + 1.2f, Offset(sx, sy))
                }
            }
        }
    }
    // Clouds (paper ovals, three shape sets), drifting very slowly.
    val cloudCol = when {
        sc.weather == Weather.RAIN -> Color(0xFFB7C3CC)
        sc.weather == Weather.CLOUDY -> Color(0xFFDDE5EA)
        sc.time == TimeOfDay.SUNSET -> Color(0xFFFFE2C4)
        sc.time == TimeOfDay.MORNING -> Color(0xFFFFEEE6)
        sc.time == TimeOfDay.DUSK -> Color(0xFFD3C2E4)
        else -> Color(0xFFF6FAFC)
    }
    for (k in 0 until sc.clouds) {
        val period = w * 1.3f
        val cx = posMod((k * 0.29f + 0.1f) * w - scroll * 0.1f * w - (if (calm) 0f else t) * w * 0.004f, period) - w * 0.15f
        val cy = g.horizon * 0.1f + (k % 2) * b * 0.06f
        when (sc.cloudStyle) {
            0 -> { paperOval(cloudCol, Offset(cx - b * 0.3f, cy), Size(b * 0.6f, b * 0.16f)); paperOval(cloudCol, Offset(cx - b * 0.12f, cy - b * 0.07f), Size(b * 0.3f, b * 0.17f)) }
            1 -> { paperOval(cloudCol, Offset(cx - b * 0.45f, cy + b * 0.02f), Size(b * 0.9f, b * 0.07f)); paperOval(cloudCol, Offset(cx - b * 0.2f, cy - b * 0.025f), Size(b * 0.5f, b * 0.06f)) }
            else -> { for (j in 0..2) paperCircle(cloudCol, b * (0.07f + 0.02f * (j % 2)), Offset(cx + (j - 1) * b * 0.12f, cy + b * 0.06f - (j % 2) * b * 0.03f)) }
        }
    }

    // Far-off pieces: soft hills, a friendly smoking volcano, palm clusters. They stand on the far bank
    // (the sky strip is short), hazy like distance, and the trees step aside for them.
    val bankTop = g.horizon - b * 0.16f
    val par = (scroll * 0.35f * w)
    val farP = w * 1.3f
    val farSpots = sc.far.map { fp -> Triple(fp, posMod(w * (0.2f + 0.6f * fp.at) - par + w * 0.15f, farP) - w * 0.15f, b * 0.3f * fp.size) }
    // Far bank: a mossy strip with paper trees (or cattails, or flowery bushes), drifting slower than the water.
    val treeGap = b * (when (look) { TitanLook.JUNGLE -> 0.42f; TitanLook.MEADOW -> 0.5f; TitanLook.MARSH -> 0.36f; else -> 0.62f })
    var i = -1
    while (true) {
        val x = i * treeGap - (par % treeGap)
        if (x > w + treeGap) break
        val k = ((i + (par / treeGap).toInt()) % 5 + 5) % 5
        val th = b * (0.42f + 0.08f * k) * (if (look == TitanLook.JUNGLE) 1.12f else 1f)
        if (farSpots.any { abs(it.second - x) < it.third }) { i++; continue }
        when (look) {
            TitanLook.MARSH -> {
                val hh = th * 0.75f
                for (j in -1..1) {
                    val sx = x + j * b * 0.05f
                    drawLine(L.tree, Offset(sx, bankTop + 2f), Offset(sx + j * b * 0.03f, bankTop - hh * (0.75f + 0.12f * (j + 1))), 3.5f, cap = StrokeCap.Round)
                }
                paperRoundRect(Color(0xFF8D5A3A), Offset(x - b * 0.022f, bankTop - hh * 0.98f), Size(b * 0.044f, b * 0.12f), CornerRadius(8f))
            }
            TitanLook.MEADOW -> {
                val bh = th * 0.5f
                paperOval(L.tree, Offset(x - bh * 0.6f, bankTop - bh * 0.9f), Size(bh * 1.2f, bh))
                for (j in 0 until 4) drawCircle(if (j % 2 == 0) Color(0xFFF48FB1) else Color(0xFFFFF176), b * 0.014f, Offset(x - bh * 0.35f + j * bh * 0.22f, bankTop - bh * (0.7f - 0.1f * (j % 2))))
            }
            else -> {
                paperRoundRect(L.trunk, Offset(x - b * 0.03f, bankTop - th * 0.55f), Size(b * 0.06f, th * 0.6f), CornerRadius(4f))
                paperOval(L.tree, Offset(x - th * 0.32f, bankTop - th), Size(th * 0.64f, th * 0.62f))
                drawLine(L.moss, Offset(x - th * 0.12f, bankTop - th * 0.5f), Offset(x - th * 0.14f, bankTop - th * 0.3f), 3f, cap = StrokeCap.Round)
                drawLine(L.moss, Offset(x + th * 0.15f, bankTop - th * 0.48f), Offset(x + th * 0.16f, bankTop - th * 0.32f), 3f, cap = StrokeCap.Round)
            }
        }
        i++
    }
    for ((fp, fx, _) in farSpots) {
        val base0 = bankTop + b * 0.05f
        val z = fp.size
        val haze = 0.35f
        when (fp.kind) {
            FarKind.HILLS -> {
                drawOval(mix(L.bank, L.sky, 0.5f), Offset(fx - b * 0.55f * z, base0 - b * 0.2f * z), Size(b * 1.1f * z, b * 0.4f * z))
                drawOval(mix(L.bank, L.sky, 0.3f), Offset(fx + b * 0.1f * z, base0 - b * 0.15f * z), Size(b * 0.9f * z, b * 0.32f * z))
            }
            FarKind.VOLCANO -> {
                val vh = b * 0.17f * z; val vw = b * 0.34f * z
                val cone = Path().apply { moveTo(fx - vw, base0); lineTo(fx - vw * 0.2f, base0 - vh); lineTo(fx + vw * 0.2f, base0 - vh); lineTo(fx + vw, base0); close() }
                drawPath(cone, mix(Color(0xFF9A8C86), L.sky, haze))
                drawRect(mix(Color(0xFF7C6F6A), L.sky, haze), Offset(fx - vw * 0.2f, base0 - vh - 1f), Size(vw * 0.4f, 4f))
                // Soft smoke puffs rising and fading, slowly.
                for (k in 0 until 4) {
                    val ph = fract((if (calm) 0f else t) * 0.05f + k * 0.25f)
                    drawCircle(Color(0xFFF3F4F5).copy(alpha = 0.75f * (1f - ph)), b * (0.03f + 0.035f * ph), Offset(fx + sin(ph * 5f + k) * b * 0.02f + ph * b * 0.05f, base0 - vh - ph * b * 0.12f))
                }
            }
            FarKind.PALMS -> for (j in 0..2) {
                val px = fx + (j - 1) * b * 0.15f * z
                val ph = b * (0.15f + 0.03f * (j % 2)) * z
                val trunk = Path().apply { moveTo(px, base0); quadraticTo(px + ph * 0.15f * (1 - j), base0 - ph * 0.5f, px + ph * 0.1f * (j - 1), base0 - ph) }
                drawPath(trunk, mix(L.trunk, L.sky, 0.2f), style = Stroke(b * 0.02f, cap = StrokeCap.Round))
                val top = Offset(px + ph * 0.1f * (j - 1), base0 - ph)
                for (a2 in listOf(-165f, -130f, -90f, -50f, -15f)) jungleLeaf(top, ph * 0.55f, a2, mix(L.tree, Color(0xFF3F8A3C), 0.35f))
            }
        }
    }
    paperRect(L.bank, Offset(-10f, bankTop), Size(w + 20f, g.horizon - bankTop + 6f))
    if (sc.mist) {
        for (k in 0 until 3) {
            val y = bankTop - b * (0.05f + k * 0.12f)
            val x = -((scroll * 0.2f * w + k * w * 0.3f) % w)
            drawOval(Color(0x66FFFFFF), Offset(x, y), Size(w * 0.9f, b * 0.12f))
            drawOval(Color(0x66FFFFFF), Offset(x + w, y), Size(w * 0.9f, b * 0.12f))
        }
    }
    // Far-bank foreground props (edge only: standing on the horizon, at most FAR_H tall).
    val P = w * 1.3f
    fun strip(d: Deco, shift: Float, block: (Float) -> Unit) {
        val x = posMod(d.at * P - shift, P)
        block(x); block(x - P)
    }
    for (d in sc.deco) if (d.zone == DecoZone.FAR_BANK) strip(d, scroll * 0.35f * w) { x ->
        if (x > -b && x < w + b) drawDeco(d, Offset(x, g.horizon + 1f), b * TitanEdges.FAR_H * 0.75f * d.size * 0.8f, L, g, u)
    }

    // The river: deeper toward the front.
    drawRect(L.water, Offset(0f, g.horizon), Size(w, h - g.horizon))
    for (l in 0 until Titan.LANES) {
        val top = if (l == 0) g.horizon else b * l
        drawRect(if (l % 2 == 1) Color(0x10FFFFFF) else Color(0x0A003040), Offset(0f, top), Size(w, b * (l + 1) - top))
    }
    drawRect(L.deep.copy(alpha = 0.35f), Offset(0f, h - b * 0.35f), Size(w, b * 0.35f))
    val dash = b * 0.3f
    for (l in 1 until Titan.LANES) {
        val y = b * l
        var x = -(scroll * w % (dash * 2f))
        while (x < w) {
            drawLine(Color(0x55FFFFFF), Offset(x, y + 2f * sin(t * 2f + x * 0.02f)), Offset(x + dash, y + 2f * sin(t * 2f + (x + dash) * 0.02f)), 4f, cap = StrokeCap.Round)
            x += dash * 2f
        }
    }
    val glint = when (sc.time) { TimeOfDay.SUNSET, TimeOfDay.MORNING -> Color(0x99FFD08A); TimeOfDay.DUSK -> Color(0x66E6D4FF); else -> Color(0x40FFFFFF) }
    for (k in 0 until 14) {
        val rx = ((k * 0.37f + 0.11f * (k % 3)) % 1f) * w * 1.2f - scroll * w % (w * 1.2f)
        val xx = (rx + w * 1.2f) % (w * 1.2f) - w * 0.1f
        val yy = g.horizon + (h - g.horizon) * ((k * 0.53f) % 1f)
        drawLine(glint, Offset(xx, yy), Offset(xx + b * 0.12f, yy), 3f, cap = StrokeCap.Round)
    }
    // Shore-edge lily pads, reeds and rocks (just under the far bank, small, drifting with the river).
    for (d in sc.deco) if (d.zone == DecoZone.WATER_TOP) strip(d, scroll * w) { x ->
        if (x > -b && x < w + b) drawDeco(d, Offset(x, g.horizon + b * TitanEdges.EDGE_Y + b * TitanEdges.EDGE_H * 0.5f), b * TitanEdges.EDGE_H * 0.8f * d.size * 0.8f, L, g, u)
    }

    // The near bank: a thin strip along the bottom edge with low props (and the jungle's little mangrove roots).
    val bankH = b * 0.05f
    val nearBank = mix(L.bank, Color(0xFF3F6B3A), 0.25f)
    for (d in sc.deco) if (d.zone == DecoZone.NEAR_BANK) strip(d, scroll * w) { x ->
        if (x > -b && x < w + b) drawDeco(d, Offset(x, h - bankH * 0.6f), min(b, w * 0.5f) * 0.19f * d.size, L, g, u)
    }
    paperRect(nearBank, Offset(-10f, h - bankH), Size(w + 20f, bankH + 10f))
    if (look == TitanLook.JUNGLE) {
        for ((cx, ang) in listOf(w * 0.12f to 70f, w * 0.2f to 110f, w * 0.8f to 75f, w * 0.88f to 115f)) {
            jungleLeaf(Offset(cx, -b * 0.02f), u * 0.26f, ang, Color(0xFF4E9A3E))
        }
    }

    if (sc.rain) {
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
    if (sc.fireflies) {
        for (f in TitanScene.fireflies(w, h, g.horizon, t, keepOut)) {
            val a = 0.55f + 0.35f * sin(t * 1.6f + f.x * 0.01f)
            drawCircle(Color(0xFFFFF59D).copy(alpha = a * 0.35f), f.r * 2.6f, Offset(f.x, f.y))
            drawCircle(Color(0xFFFFEE58).copy(alpha = a), f.r, Offset(f.x, f.y))
        }
    }

    // The ambient animals: on the banks, the shore's edge pad, or in the air; never in a lane.
    val at = if (calm) 0f else t
    sc.animals.forEachIndexed { idx, a -> drawAnimal(a, idx, sc, g, scroll, at, avoid, L, u) }
}

// ---------------------------------------------------------------- foreground props

private fun leafGreen(tone: Int) = when (tone) { 0 -> Color(0xFF5E9E4F); 1 -> Color(0xFF76B35A); else -> Color(0xFF4E8D45) }

/** One prop standing at ground point [c], about [s] px tall. */
private fun DrawScope.drawDeco(d: Deco, c: Offset, s: Float, L: Scene, g: TitanGeom, u: Float) {
    val sx = if (d.flip) -1f else 1f
    when (d.kind) {
        DecoKind.PLANT -> for ((ang, f) in listOf(-135f to 0.75f, -108f to 1f, -82f to 0.95f, -52f to 0.75f)) jungleLeaf(c, s * f * 1.1f, ang, leafGreen(d.tone))
        DecoKind.REED -> {
            for (j in -1..1) {
                val top = Offset(c.x + j * s * 0.22f * sx, c.y - s * (1.2f + 0.2f * (j + 1)))
                drawLine(Color(0xFF6E9A4A), c.copy(x = c.x + j * s * 0.08f), top, max(2.5f, s * 0.07f), cap = StrokeCap.Round)
                if (j == 0 && d.tone != 2) paperRoundRect(Color(0xFF8D5A3A), Offset(top.x - s * 0.07f, top.y - s * 0.05f), Size(s * 0.14f, s * 0.36f), CornerRadius(6f))
            }
        }
        DecoKind.ROCK -> {
            paperOval(Color(0xFF8E9AA3), Offset(c.x - s * 0.7f, c.y - s * 0.6f), Size(s * 1.4f, s * 0.7f))
            drawOval(Color(0xFFA7B2BA), Offset(c.x - s * 0.4f, c.y - s * 0.52f), Size(s * 0.6f, s * 0.22f))
            drawArc(Color(0xFF7CB342), 190f, 160f, true, Offset(c.x - s * 0.62f, c.y - s * 0.62f), Size(s * 1.24f, s * 0.5f))
        }
        DecoKind.LOG -> {
            paperRoundRect(Color(0xFF8B6B4F), Offset(c.x - s * 0.9f, c.y - s * 0.5f), Size(s * 1.8f, s * 0.5f), CornerRadius(s * 0.25f))
            drawOval(Color(0xFFD9B98C), Offset(c.x + s * 0.62f, c.y - s * 0.5f), Size(s * 0.36f, s * 0.5f))
            drawLine(Color(0x33000000), Offset(c.x - s * 0.7f, c.y - s * 0.28f), Offset(c.x + s * 0.5f, c.y - s * 0.28f), 2f, cap = StrokeCap.Round)
        }
        DecoKind.LILY -> {
            drawArc(Color(0xFF8CC863), 18f, 324f, true, Offset(c.x - s * 0.7f, c.y - s * 0.35f), Size(s * 1.4f, s * 0.42f))
            drawArc(Color(0x55FFFFFF), 18f, 324f, false, Offset(c.x - s * 0.7f, c.y - s * 0.35f), Size(s * 1.4f, s * 0.42f), style = Stroke(1.5f))
            if (d.tone == 0) drawCircle(Color(0xFFF48FB1), s * 0.14f, Offset(c.x + s * 0.12f * sx, c.y - s * 0.28f))
        }
        DecoKind.ROOT -> {
            val half = s * 0.55f
            val top = c.y - s * 0.95f
            rootArch(Offset(c.x - half, c.y), Offset(c.x + half * 0.3f, c.y), top + s * 0.12f, s * 0.2f)
            rootArch(Offset(c.x - half * 0.1f, c.y), Offset(c.x + half, c.y), top, s * 0.22f)
            jungleLeaf(Offset(c.x, top + s * 0.03f), s * 0.4f, -150f, Color(0xFF5DAA45))
            jungleLeaf(Offset(c.x, top + s * 0.03f), s * 0.4f, -30f, Color(0xFF4E9A3E))
        }
    }
}

// ---------------------------------------------------------------- ambient animals

private fun DrawScope.drawAnimal(a: Animal, idx: Int, sc: TitanScenery, g: TitanGeom, scroll: Float, t: Float, avoid: List<Titan.Box>, L: Scene, u: Float) {
    val w = size.width
    val h = size.height
    val b = g.band
    val ph = hashf(sc.seed * 0.37f + a.ordinal * 7.1f + idx)
    val home = a.home(sc.seed)
    val P = w * 1.3f
    val eye = Color(0xFF263238)
    fun place(bx: Float, by: Float, bw: Float, bh: Float, base: Float, body: DrawScope.() -> Unit) {
        val box = Titan.Box(bx, by, bw, bh)
        val vis = TitanScenery.clearance(box, avoid) * base
        if (vis < 0.03f) return
        faded(vis, Titan.Box(box.x - 6f, box.y - 6f, box.w + 12f, box.h + 12f), body)
    }
    // Horizontal spot along the bank that slides slowly with it (far bank is parallax-slow).
    fun bankX(par: Float): Float = posMod(w * (0.2f + 0.6f * ph) - scroll * par * w + w * 0.15f, P) - w * 0.15f
    when (a) {
        Animal.HERON -> {
            val H = b * 0.34f
            val x = bankX(0.35f)
            val foot = g.horizon + b * 0.06f
            val dir = if (ph > 0.5f) 1f else -1f
            val dip = sin(t * 0.25f + ph * 6f).coerceAtLeast(0f) * H * 0.04f
            place(x - H * 0.3f, foot - H, H * 0.6f, H * 1.05f, 0.82f) {
                scale(dir, 1f, Offset(x, foot)) {
                    // Legs, body, tail, S-neck, head and long beak.
                    drawLine(Color(0xFFD9A441), Offset(x - H * 0.02f, foot - H * 0.36f), Offset(x - H * 0.02f, foot), max(2f, H * 0.018f), cap = StrokeCap.Round)
                    drawLine(Color(0xFFD9A441), Offset(x + H * 0.05f, foot - H * 0.36f), Offset(x + H * 0.06f, foot), max(2f, H * 0.018f), cap = StrokeCap.Round)
                    drawOval(Color(0x33FFFFFF), Offset(x - H * 0.14f, foot - H * 0.02f), Size(H * 0.3f, H * 0.05f), style = Stroke(1.5f))
                    rotate(-14f, Offset(x, foot - H * 0.45f)) { drawOval(Color(0xFFB8C6D2), Offset(x - H * 0.2f, foot - H * 0.55f), Size(H * 0.4f, H * 0.2f)) }
                    drawOval(Color(0xFF8FA3B5), Offset(x - H * 0.19f, foot - H * 0.5f), Size(H * 0.26f, H * 0.1f))
                    val neck = Path().apply {
                        moveTo(x + H * 0.14f, foot - H * 0.5f)
                        cubicTo(x + H * 0.26f, foot - H * 0.62f, x + H * 0.02f, foot - H * 0.72f, x + H * 0.16f, foot - H * (0.9f - dip / H))
                    }
                    drawPath(neck, Color(0xFFD6E0E8), style = Stroke(H * 0.045f, cap = StrokeCap.Round))
                    val hc = Offset(x + H * 0.16f, foot - H * (0.92f) + dip)
                    drawCircle(Color(0xFFEDF2F5), H * 0.05f, hc)
                    drawLine(Color(0xFFF2B84B), Offset(hc.x + H * 0.03f, hc.y), Offset(hc.x + H * 0.21f, hc.y + H * 0.03f), max(2f, H * 0.02f), cap = StrokeCap.Round)
                    drawCircle(eye, max(1.4f, H * 0.012f), Offset(hc.x + H * 0.015f, hc.y - H * 0.008f))
                }
            }
        }
        Animal.FROG -> {
            // A frog on a lily pad at the shore's edge, floating with the river.
            val s = b * 0.24f
            val x = posMod(w * (0.2f + 0.6f * ph) - scroll * 0.35f * w + w * 0.15f, P) - w * 0.15f
            val y = g.horizon + b * TitanEdges.EDGE_Y + b * 0.05f + sin(t * 1.1f + ph * 5f) * s * 0.015f
            val blink = if (fract(t / 5f + ph) < 0.04f) 0.2f else 1f
            val puff = 1f + 0.08f * sin(t * 2.2f)
            place(x - s * 0.8f, y - s * 0.9f, s * 1.6f, s * 1.1f, 0.85f) {
                drawArc(Color(0xFF8CC863), 18f, 324f, true, Offset(x - s * 0.75f, y - s * 0.12f), Size(s * 1.5f, s * 0.36f))
                drawOval(Color(0xFF7AB656), Offset(x - s * 0.42f, y - s * 0.58f), Size(s * 0.84f * puff, s * 0.6f))
                drawOval(Color(0xFFC9E6A0), Offset(x - s * 0.24f, y - s * 0.3f), Size(s * 0.48f, s * 0.28f))
                for (sgn in listOf(-1f, 1f)) {
                    drawCircle(Color(0xFF7AB656), s * 0.17f, Offset(x + sgn * s * 0.22f, y - s * 0.64f))
                    drawCircle(Color.White, s * 0.11f, Offset(x + sgn * s * 0.22f, y - s * 0.65f))
                    drawOval(eye, Offset(x + sgn * s * 0.22f - s * 0.05f, y - s * 0.65f - s * 0.05f * blink), Size(s * 0.1f, s * 0.1f * blink))
                }
                drawArc(Color(0xFF3E7A35), 20f, 140f, false, Offset(x - s * 0.17f, y - s * 0.5f), Size(s * 0.34f, s * 0.14f), style = Stroke(max(1.5f, s * 0.03f), cap = StrokeCap.Round))
                drawOval(Color(0xFF6BA84C), Offset(x - s * 0.5f, y - s * 0.12f), Size(s * 0.24f, s * 0.12f))
                drawOval(Color(0xFF6BA84C), Offset(x + s * 0.26f, y - s * 0.12f), Size(s * 0.24f, s * 0.12f))
            }
        }
        Animal.DRAGONFLY, Animal.BUTTERFLY -> {
            // Hovers slowly in the air over the far bank (the top edge of the picture).
            val butter = a == Animal.BUTTERFLY
            val sp = if (butter) 0.045f else 0.06f
            val x = w * (0.5f + 0.38f * sin(t * sp + ph * 6.28f))
            val yTop = b * 0.05f; val span = g.horizon + b * 0.05f - yTop
            val y = yTop + span * (0.5f + 0.4f * sin(t * sp * 1.7f + ph * 9f)) + sin(t * 1.3f) * b * 0.008f
            val dir = if (cos(t * sp + ph * 6.28f) >= 0f) 1f else -1f
            val s = b * (if (butter) 0.14f else 0.2f)
            place(x - s, y - s * 0.7f, s * 2f, s * 1.4f, 0.8f) {
                scale(dir, 1f, Offset(x, y)) {
                    if (butter) {
                        val flap = 0.35f + 0.65f * abs(sin(t * 3.2f))
                        val wc = if (ph > 0.5f) Color(0xFFF9E27A) else Color(0xFFF7A8C4)
                        for (sgn in listOf(-1f, 1f)) {
                            drawOval(wc, Offset(x + sgn * s * 0.45f * flap - s * 0.3f * flap, y - s * 0.55f), Size(s * 0.6f * flap, s * 0.55f))
                            drawOval(mix(wc, Color.White, 0.3f), Offset(x + sgn * s * 0.38f * flap - s * 0.22f * flap, y - s * 0.02f), Size(s * 0.44f * flap, s * 0.42f))
                            drawCircle(Color(0xFFFFFFFF).copy(alpha = 0.7f), s * 0.05f, Offset(x + sgn * s * 0.45f * flap, y - s * 0.28f))
                        }
                        drawOval(Color(0xFF5D4037), Offset(x - s * 0.04f, y - s * 0.3f), Size(s * 0.08f, s * 0.62f))
                        drawLine(Color(0xFF5D4037), Offset(x, y - s * 0.3f), Offset(x - s * 0.12f, y - s * 0.5f), 1.6f)
                        drawLine(Color(0xFF5D4037), Offset(x, y - s * 0.3f), Offset(x + s * 0.12f, y - s * 0.5f), 1.6f)
                    } else {
                        val flap = 0.8f + 0.2f * sin(t * 7f)
                        val wing = Color(0xCCDCF2FA)
                        for (sx in listOf(-0.15f, 0.15f)) for (sgn in listOf(-1f, 1f)) {
                            rotate(sgn * 8f, Offset(x + sx * s, y - s * 0.02f)) {
                                drawOval(wing, Offset(x + sx * s - s * 0.1f, y - s * 0.02f - (if (sgn < 0) s * 0.38f * flap else 0f)), Size(s * 0.2f, s * 0.38f * flap))
                            }
                        }
                        drawLine(Color(0xFF3FA7B8), Offset(x - s * 0.55f, y), Offset(x + s * 0.3f, y), max(2.5f, s * 0.07f), cap = StrokeCap.Round)
                        drawCircle(Color(0xFF2E8FA3), s * 0.1f, Offset(x + s * 0.38f, y))
                        drawCircle(Color(0xFFFFFFFF), s * 0.04f, Offset(x + s * 0.42f, y - s * 0.03f))
                    }
                }
            }
        }
        Animal.CROC, Animal.TURTLE, Animal.BUNNY -> {
            val far = home == AnimalHome.FAR_BANK
            val par = if (far) 0.35f else 0.5f
            val base = if (far) g.horizon + b * 0.02f else h - b * 0.04f
            val s = if (far) b * 0.16f else min(b, w * 0.5f) * 0.19f
            val x = bankX(par)
            when (a) {
                Animal.CROC -> {
                    // A crocodile cousin sunning itself on the bank: small, round-eyed, smiling, eyes shut-ish happy.
                    val L2 = s * 2.6f
                    place(x - L2 * 0.5f, base - s * 0.9f, L2 * 1.05f, s, 0.78f) {
                        val body = Color(0xFF86A862)
                        drawOval(body, Offset(x - L2 * 0.5f, base - s * 0.62f), Size(L2 * 0.78f, s * 0.6f))
                        val tail = Path().apply { moveTo(x - L2 * 0.46f, base - s * 0.34f); quadraticTo(x - L2 * 0.8f, base - s * 0.1f + sin(t * 0.8f) * s * 0.05f, x - L2 * 0.95f, base - s * 0.04f); lineTo(x - L2 * 0.42f, base - s * 0.1f); close() }
                        drawPath(tail, body)
                        drawOval(body, Offset(x + L2 * 0.12f, base - s * 0.66f), Size(L2 * 0.4f, s * 0.46f))
                        drawOval(Color(0xFFB8D18A), Offset(x + L2 * 0.2f, base - s * 0.42f), Size(L2 * 0.3f, s * 0.2f))
                        for (k in 0 until 4) drawCircle(Color(0xFF6F9150), s * 0.07f, Offset(x - L2 * 0.3f + k * L2 * 0.14f, base - s * 0.62f))
                        drawCircle(Color.White, s * 0.1f, Offset(x + L2 * 0.26f, base - s * 0.68f))
                        drawCircle(eye, s * 0.05f, Offset(x + L2 * 0.28f, base - s * 0.68f))
                        drawArc(Color(0xFF3E5E2C), 10f, 150f, false, Offset(x + L2 * 0.32f, base - s * 0.5f), Size(L2 * 0.17f, s * 0.14f), style = Stroke(max(1.5f, s * 0.04f), cap = StrokeCap.Round))
                        drawCircle(Color(0x55F48FB1), s * 0.07f, Offset(x + L2 * 0.2f, base - s * 0.52f))
                        drawOval(Color(0xFF6F9150), Offset(x - L2 * 0.1f, base - s * 0.14f), Size(L2 * 0.1f, s * 0.14f))
                        drawOval(Color(0xFF6F9150), Offset(x + L2 * 0.18f, base - s * 0.14f), Size(L2 * 0.1f, s * 0.14f))
                    }
                }
                Animal.TURTLE -> {
                    // A turtle sunning on a little log on the bank.
                    place(x - s * 1.1f, base - s * 1.0f, s * 2.2f, s * 1.0f, 0.8f) {
                        paperRoundRect(Color(0xFF8B6B4F), Offset(x - s * 1.0f, base - s * 0.32f), Size(s * 2f, s * 0.32f), CornerRadius(s * 0.16f))
                        drawOval(Color(0xFFD9B98C), Offset(x + s * 0.8f, base - s * 0.32f), Size(s * 0.2f, s * 0.32f))
                        drawArc(Color(0xFF6F9A5C), 180f, 180f, true, Offset(x - s * 0.5f, base - s * 0.78f), Size(s * 1.0f, s * 0.95f))
                        for (k in 0 until 3) drawArc(Color(0xFF55804A), 200f + k * 45f, 25f, false, Offset(x - s * 0.34f + k * s * 0.02f, base - s * 0.7f), Size(s * 0.68f, s * 0.6f), style = Stroke(max(1.5f, s * 0.04f)))
                        drawCircle(Color(0xFF9CC27A), s * 0.2f, Offset(x + s * 0.62f, base - s * 0.44f + sin(t * 0.6f) * s * 0.01f))
                        drawCircle(eye, s * 0.035f, Offset(x + s * 0.7f, base - s * 0.48f))
                        drawArc(Color(0xFF3E5E2C), 20f, 120f, false, Offset(x + s * 0.62f, base - s * 0.42f), Size(s * 0.16f, s * 0.08f), style = Stroke(max(1.2f, s * 0.03f), cap = StrokeCap.Round))
                        drawOval(Color(0xFF9CC27A), Offset(x - s * 0.3f, base - s * 0.14f), Size(s * 0.24f, s * 0.14f))
                        drawOval(Color(0xFF9CC27A), Offset(x + s * 0.18f, base - s * 0.14f), Size(s * 0.24f, s * 0.14f))
                    }
                }
                else -> {
                    // A small bunny in the ferns, ears twitching very slowly.
                    place(x - s * 0.7f, base - s * 1.2f, s * 1.4f, s * 1.25f, 0.85f) {
                        val fur = Color(0xFFB59678)
                        val twitch = sin(t * 0.9f + ph * 7f).coerceAtLeast(0.6f) * 3f - 2f
                        drawOval(fur, Offset(x - s * 0.45f, base - s * 0.6f), Size(s * 0.9f, s * 0.6f))
                        drawCircle(Color(0xFFF2E8DC), s * 0.1f, Offset(x - s * 0.45f, base - s * 0.3f))
                        drawCircle(fur, s * 0.28f, Offset(x + s * 0.3f, base - s * 0.62f))
                        for (sgn in listOf(0f, 1f)) rotate(-8f + sgn * 16f + twitch, Offset(x + s * 0.28f + sgn * s * 0.08f, base - s * 0.8f)) {
                            drawOval(fur, Offset(x + s * 0.2f + sgn * s * 0.12f, base - s * 1.2f), Size(s * 0.14f, s * 0.46f))
                            drawOval(Color(0xFFF2B8C6), Offset(x + s * 0.23f + sgn * s * 0.12f, base - s * 1.1f), Size(s * 0.08f, s * 0.3f))
                        }
                        drawCircle(eye, s * 0.035f, Offset(x + s * 0.4f, base - s * 0.66f))
                        drawCircle(Color(0xFFF2B8C6), s * 0.04f, Offset(x + s * 0.55f, base - s * 0.58f))
                        // Fern fronds in front of it.
                        for ((ang, f) in listOf(-125f to 0.9f, -95f to 1.0f, -60f to 0.8f)) jungleLeaf(Offset(x - s * 0.1f, base), s * f, ang, Color(0xFF5E9E4F))
                    }
                }
            }
        }
    }
}
