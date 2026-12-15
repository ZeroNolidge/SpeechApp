package com.zeronolidge.speechapp.ui.layout

import androidx.compose.runtime.Composable
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min

/**
 * t69: the one responsive layout system every screen uses.
 *
 * [KidLayoutMath.compute] turns the window size and the device's safe-area insets (notch,
 * camera cutout, rounded corners, home bar, browser toolbars) into one [KidLayoutMath.Spec]: the
 * safe rectangle everything sits inside, the sizes of every kind of control, and named zones for
 * the navigation buttons, characters, speech cards, instructions, interactive objects, progress
 * and the bottom action. All numbers are dp (= CSS px on the web), as plain floats so the math is
 * unit-tested. [LocalKidLayout] carries the current spec down the tree; the app root recomputes
 * it whenever the window resizes or rotates (no screen restarts: only sizes change).
 */
object KidLayoutMath {
    data class Insets(val left: Float = 0f, val top: Float = 0f, val right: Float = 0f, val bottom: Float = 0f) {
        companion object { val Zero = Insets() }
    }

    data class Rect(val x: Float, val y: Float, val w: Float, val h: Float) {
        val right get() = x + w
        val bottom get() = y + h
        val cx get() = x + w / 2f
        val cy get() = y + h / 2f
        fun contains(o: Rect, slack: Float = 0.01f) =
            o.x >= x - slack && o.y >= y - slack && o.right <= right + slack && o.bottom <= bottom + slack
        fun overlaps(o: Rect) = x < o.right && o.x < right && y < o.bottom && o.y < bottom
        fun inset(l: Float, t: Float, r: Float, b: Float) = Rect(x + l, y + t, max(0f, w - l - r), max(0f, h - t - b))
    }

    enum class Form { PHONE_PORTRAIT, PHONE_LANDSCAPE, TABLET_PORTRAIT, TABLET_LANDSCAPE, DESKTOP }

    /** The smallest a major toddler-facing control may be (CSS px / dp). */
    const val MIN_TARGET = 64f

    /** The primary action (the big green arrow) is never under this. */
    const val MIN_PRIMARY = 80f

    data class Spec(
        /** The whole window (dp). */
        val width: Float,
        val height: Float,
        /** The device's own unsafe edges (cutout, rounded corners, home bar). */
        val insets: Insets,
        val form: Form,
        /** Gap between the safe edge and anything drawn or tappable. */
        val edge: Float,
        /** Spacing between neighbouring controls. */
        val gap: Float,
        /** 🏠 / 🔊 corner buttons. */
        val corner: Float,
        /** ⬅️ next to 🏠. */
        val back: Float,
        /** The big green continue / go arrow. */
        val primary: Float,
        /** Answer tiles, word chips, speech panel buttons: never smaller than this. */
        val target: Float,
        /** The window minus the insets (what the screen draws into). */
        val frame: Rect,
        /** [frame] minus [edge] on every side: nothing tappable outside this. */
        val safe: Rect,
        /** The top strip with 🏠 left, 🔊 right and the progress strip between. */
        val nav: Rect,
        /** Footprints / progress chips: between the corner buttons. */
        val progress: Rect,
        /** Everything below the nav strip. */
        val body: Rect,
        /** The bottom-right home of the primary action (continue / go). */
        val action: Rect,
        /** The tallest a standing character may be (keeps feet on screen, head below the nav). */
        val characterMax: Float,
        /** Room under the nav for the activity (body minus the action's row on narrow screens). */
        val content: Rect,
    ) {
        val landscape get() = width > height
        val phone get() = form == Form.PHONE_PORTRAIT || form == Form.PHONE_LANDSCAPE
        /** A short landscape phone: everything stacks sideways, never vertically. */
        val compactHeight get() = frame.h < 480f
        /** t69b: story-scene characters (the buddy, Rory) are drawn this much bigger on a tablet or a
         * desktop than their phone share of the stage; they keep their true shape. */
        val castScale get() = if (form == Form.PHONE_PORTRAIT || form == Form.PHONE_LANDSCAPE) 1f else 1.25f
        /** Side by side (scene left, activity right) instead of stacked. */
        val sideBySide get() = frame.w > 700f || frame.w > frame.h
        val navHeight get() = nav.h
    }

    fun formOf(w: Float, h: Float): Form {
        val short = min(w, h)
        val landscape = w > h
        return when {
            short < 500f -> if (landscape) Form.PHONE_LANDSCAPE else Form.PHONE_PORTRAIT
            w >= 1200f && short >= 700f -> Form.DESKTOP
            else -> if (landscape) Form.TABLET_LANDSCAPE else Form.TABLET_PORTRAIT
        }
    }

    private fun clamp(v: Float, lo: Float, hi: Float) = max(lo, min(hi, v))

    fun compute(width: Float, height: Float, insets: Insets = Insets.Zero): Spec {
        val w = max(1f, width)
        val h = max(1f, height)
        val frame = Rect(insets.left, insets.top, max(1f, w - insets.left - insets.right), max(1f, h - insets.top - insets.bottom))
        val short = min(frame.w, frame.h)
        val form = formOf(frame.w, frame.h)
        // Rounded display corners with no reported inset still bite ~10 px: never under 10.
        val edge = clamp(short * 0.03f, 10f, 20f)
        val gap = clamp(short * 0.025f, 8f, 16f)
        val corner = clamp(short * 0.18f, MIN_TARGET, 80f)
        val back = clamp(corner * 0.9f, MIN_TARGET, 72f)
        val primary = clamp(short * 0.24f, MIN_PRIMARY, 112f)
        val target = clamp(short * 0.2f, MIN_TARGET, 96f)
        val safe = frame.inset(edge, edge, edge, edge)
        val navH = corner + 8f
        val nav = Rect(safe.x, safe.y, safe.w, navH)
        val progress = Rect(safe.x + corner + gap, safe.y, max(0f, safe.w - 2 * (corner + gap)), navH)
        val body = Rect(safe.x, nav.bottom + gap, safe.w, max(0f, safe.bottom - nav.bottom - gap))
        // The action sits in the body's bottom-right; the pointing hand beside it gets 0.8 x more.
        val actionW = primary * 1.8f
        val action = Rect(body.right - actionW, body.bottom - primary, actionW, primary)
        // A standing character: head below the nav, feet on screen, never more than 45% of the body
        // (60% on a short landscape phone, where the body is all there is).
        val characterMax = body.h * (if (frame.h < 480f) 0.6f else 0.45f)
        val content = if (form == Form.PHONE_PORTRAIT) Rect(body.x, body.y, body.w, max(0f, body.h - primary - gap)) else Rect(body.x, body.y, max(0f, body.w - actionW - gap), body.h)
        return Spec(w, h, insets, form, edge, gap, corner, back, primary, target, frame, safe, nav, progress, body, action, characterMax, content)
    }

    /**
     * The biggest box of aspect [ratio] (width / height) that fits in [maxW] x [maxH]: characters
     * keep their true shape whatever box they're given (never stretched, never past its bottom).
     */
    fun fit(ratio: Float, maxW: Float, maxH: Float): Pair<Float, Float> {
        if (!maxW.isFinite() && !maxH.isFinite()) return Pair(Float.NaN, Float.NaN)
        val wFromH = if (maxH.isFinite()) maxH * ratio else Float.POSITIVE_INFINITY
        val fw = min(maxW, wFromH)
        return Pair(fw, fw / ratio)
    }

    /**
     * A grid for [n] equal tiles in [w] x [h] with [gap]: the column count that gives the biggest
     * tile (each at most [maxTile], at least [minTile]); returns (columns, tile size).
     */
    fun grid(n: Int, w: Float, h: Float, gap: Float, minTile: Float, maxTile: Float): Pair<Int, Float> {
        if (n <= 0) return 1 to minTile
        var best = 1 to 0f
        for (cols in 1..n) {
            val rows = (n + cols - 1) / cols
            val tw = (w - gap * (cols - 1)) / cols
            val th = (h - gap * (rows - 1)) / rows
            val t = min(tw, th)
            if (t > best.second) best = cols to t
        }
        return best.first to clamp(best.second, minTile, maxTile)
    }
}

/** The current layout spec (computed once at the app root from the window and insets). */
val LocalKidLayout = staticCompositionLocalOf { KidLayoutMath.compute(1024f, 768f) }

/** Short accessors in dp for composables. */
object KidSize {
    val spec: KidLayoutMath.Spec @Composable get() = LocalKidLayout.current
    val edge: Dp @Composable get() = LocalKidLayout.current.edge.dp
    val gap: Dp @Composable get() = LocalKidLayout.current.gap.dp
    val corner: Dp @Composable get() = LocalKidLayout.current.corner.dp
    val back: Dp @Composable get() = LocalKidLayout.current.back.dp
    val primary: Dp @Composable get() = LocalKidLayout.current.primary.dp
    val target: Dp @Composable get() = LocalKidLayout.current.target.dp
}

/**
 * t69: a screen part that keeps its state when a resize or rotation moves it to another layout
 * branch (portrait column <-> landscape row). Without this, the part called from the other branch
 * starts fresh: a puzzle's misses, a speaking step's progress.
 */
@Composable
fun <T> rememberMovable(content: @Composable (T) -> Unit): @Composable (T) -> Unit {
    val latest = rememberUpdatedState(content)
    return remember { movableContentOf<T> { t -> latest.value(t) } }
}

@Composable
fun <A, B> rememberMovable2(content: @Composable (A, B) -> Unit): @Composable (A, B) -> Unit {
    val latest = rememberUpdatedState(content)
    return remember { movableContentOf<A, B> { a, b -> latest.value(a, b) } }
}

