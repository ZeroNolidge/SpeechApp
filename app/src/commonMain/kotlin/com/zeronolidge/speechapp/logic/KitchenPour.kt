package com.zeronolidge.speechapp.logic

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * test63: kitchen pour aiming. The carton (or batter bowl) is lifted over the target so its
 * spout sits above the opening; the stream falls straight down (gravity) into the interior.
 * [lift] rises, holds, and returns so the vessel sits back on the counter as the move finishes.
 */
object KitchenPour {
    const val LIFT_IN = 0.18f
    const val LIFT_OUT = 0.90f

    /** 0 at rest, 1 held over the target, back to 0 as [f] finishes. */
    fun lift(f: Float): Float {
        val x = f.coerceIn(0f, 1f)
        return when {
            x <= 0f -> 0f
            x < LIFT_IN -> x / LIFT_IN
            x <= LIFT_OUT -> 1f
            x >= 1f -> 0f
            else -> (1f - x) / (1f - LIFT_OUT)
        }
    }

    data class Vec(val x: Float, val y: Float)

    /**
     * A pour at a given screen size. All positions are scene fractions (0-1).
     * [spoutX]/[spoutY] are at lift=1; use [spout] for the moving spout during the lift.
     */
    data class Aim(
        val restX: Float,
        val restY: Float,
        val pourX: Float,
        val pourY: Float,
        val tilt: Float,
        val boxW: Float,
        val boxH: Float,
        val spoutLx: Float,
        val spoutLy: Float,
        val pivotLx: Float,
        val pivotLy: Float,
        val spoutX: Float,
        val spoutY: Float,
        val streamEndX: Float,
        val streamEndY: Float,
        val openLeft: Float,
        val openRight: Float,
        val openTop: Float,
        val openBottom: Float,
    )

    /** Compose/Android rotationZ: positive is clockwise, y grows downward. */
    fun rotate(x: Float, y: Float, ox: Float, oy: Float, deg: Float): Vec {
        val rad = deg * PI.toFloat() / 180f
        val c = cos(rad)
        val s = sin(rad)
        val dx = x - ox
        val dy = y - oy
        return Vec(ox + dx * c - dy * s, oy + dx * s + dy * c)
    }

    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    fun center(prop: Prop, landscape: Boolean, sizeFrac: Float, sceneW: Float, sceneH: Float): Vec {
        val b = KitchenLayout.propBox(prop, landscape, sizeFrac, sceneW, sceneH)
        return Vec((b.l + b.r) / 2f, (b.t + b.b) / 2f)
    }

    fun boxSize(sizeFrac: Float, sceneW: Float, sceneH: Float): Vec {
        val unit = minOf(sceneW, sceneH)
        return Vec(unit * sizeFrac / sceneW, unit * sizeFrac / sceneH)
    }

    fun boxSize(widthFrac: Float, heightFrac: Float, sceneW: Float, sceneH: Float): Vec {
        val unit = minOf(sceneW, sceneH)
        return Vec(unit * widthFrac / sceneW, unit * heightFrac / sceneH)
    }

    /** Resting centre of a possibly non-square prop: centred in its station, bottom on the counter. */
    fun restCenter(prop: Prop, landscape: Boolean, widthFrac: Float, heightFrac: Float, sceneW: Float, sceneH: Float): Vec {
        val slot = KitchenLayout.propSlot(prop, landscape)
        val unit = minOf(sceneW, sceneH)
        val boxH = unit * heightFrac / sceneH
        return Vec((slot.l + slot.r) / 2f, slot.t - boxH / 2f)
    }

    /** A gravity stream: always vertical from the current spout down to [aim.streamEndY]. */
    fun stream(aim: Aim, lift: Float): Pair<Vec, Vec> {
        val s = spout(aim, lift)
        return s to Vec(s.x, aim.streamEndY)
    }

    private fun localToScene(lx: Float, ly: Float, cx: Float, cy: Float, boxW: Float, boxH: Float): Vec =
        Vec(cx + (lx - 0.5f) * boxW, cy + (ly - 0.5f) * boxH)

    /** Spout in scene fractions at the given [lift] (0 = rest pose, 1 = pouring pose). */
    fun spout(aim: Aim, lift: Float): Vec {
        val cx = lerp(aim.restX, aim.pourX, lift)
        val cy = lerp(aim.restY, aim.pourY, lift)
        val tilt = aim.tilt * lift
        val pivot = localToScene(aim.pivotLx, aim.pivotLy, cx, cy, aim.boxW, aim.boxH)
        val raw = localToScene(aim.spoutLx, aim.spoutLy, cx, cy, aim.boxW, aim.boxH)
        return rotate(raw.x, raw.y, pivot.x, pivot.y, tilt)
    }

    /**
     * Place the vessel so that, at lift=1 and [tilt], its spout sits at ([targetX], [targetY]).
     */
    fun aim(
        rest: Vec,
        targetX: Float,
        targetY: Float,
        boxW: Float,
        boxH: Float,
        spoutLx: Float,
        spoutLy: Float,
        pivotLx: Float,
        pivotLy: Float,
        tilt: Float,
        openLeft: Float,
        openRight: Float,
        openTop: Float,
        openBottom: Float,
        streamEndY: Float,
    ): Aim {
        val pivot0 = localToScene(pivotLx, pivotLy, 0f, 0f, boxW, boxH)
        val raw0 = localToScene(spoutLx, spoutLy, 0f, 0f, boxW, boxH)
        val delta = rotate(raw0.x, raw0.y, pivot0.x, pivot0.y, tilt)
        val pourX = targetX - delta.x
        val pourY = targetY - delta.y
        val spoutAt = Vec(targetX, targetY)
        return Aim(
            restX = rest.x, restY = rest.y,
            pourX = pourX, pourY = pourY,
            tilt = tilt,
            boxW = boxW, boxH = boxH,
            spoutLx = spoutLx, spoutLy = spoutLy,
            pivotLx = pivotLx, pivotLy = pivotLy,
            spoutX = spoutAt.x, spoutY = spoutAt.y,
            streamEndX = targetX, streamEndY = streamEndY,
            openLeft = openLeft, openRight = openRight,
            openTop = openTop, openBottom = openBottom,
        )
    }

    // Carton: tip ~120° about a lower-right hold so the gable opening points down.
    // The spout tip is the gable peak (ridge), matching the carton art in VoiceScenes.kt.
    const val MILK_TILT = -120f
    const val MILK_SPOUT_LX = 0.50f
    const val MILK_SPOUT_LY = 0.14f
    const val MILK_PIVOT_LX = 0.62f
    const val MILK_PIVOT_LY = 0.90f

    // Batter bowl: tip left from the near rim so batter leaves over the left lip.
    const val BATTER_TILT = -42f
    const val BATTER_SPOUT_LX = 0.18f
    const val BATTER_SPOUT_LY = 0.50f
    const val BATTER_PIVOT_LX = 0.55f
    const val BATTER_PIVOT_LY = 0.88f

    private fun opening(center: Vec, boxW: Float, boxH: Float, innerLeft: Float, innerRight: Float, innerTop: Float, innerH: Float): FloatArray {
        val l = center.x + (innerLeft - 0.5f) * boxW
        val r = center.x + (innerRight - 0.5f) * boxW
        val t = center.y + (innerTop - 0.5f) * boxH
        val b = center.y + (innerTop + innerH - 0.5f) * boxH
        return floatArrayOf(l, r, t, b)
    }

    fun milk(landscape: Boolean, sceneW: Float, sceneH: Float, milkFrac: Float, bowlFrac: Float): Aim {
        val h = KitchenLayout.roryHeadWidth(sceneW, sceneH, landscape)
        val unit = minOf(sceneW, sceneH)
        val milkWFrac = KitchenLayout.MILK_WIDTH_HEADS * h / unit
        val milkHFrac = KitchenLayout.MILK_HEIGHT_HEADS * h / unit
        val rest = restCenter(Prop.MILK, landscape, milkWFrac, milkHFrac, sceneW, sceneH)
        val bowlC = center(Prop.BOWL, landscape, bowlFrac, sceneW, sceneH)
        val milkBox = boxSize(milkWFrac, milkHFrac, sceneW, sceneH)
        val bowlBox = boxSize(bowlFrac, sceneW, sceneH)
        val open = opening(bowlC, bowlBox.x, bowlBox.y, 0.10f, 0.90f, KitchenLayout.BOWL_INNER_RIM_TOP, KitchenLayout.BOWL_INNER_RIM_HEIGHT)
        val targetX = (open[0] + open[1]) / 2f
        // Lift the spout clearly above the rim so the carton reads as held and pouring.
        val targetY = open[2] - milkBox.y * 0.35f
        val endY = open[2] + (open[3] - open[2]) * 0.70f
        return aim(rest, targetX, targetY, milkBox.x, milkBox.y, MILK_SPOUT_LX, MILK_SPOUT_LY, MILK_PIVOT_LX, MILK_PIVOT_LY, MILK_TILT, open[0], open[1], open[2], open[3], endY)
    }

    fun batter(landscape: Boolean, sceneW: Float, sceneH: Float, batterFrac: Float, panFrac: Float): Aim {
        val rest = center(Prop.BATTER, landscape, batterFrac, sceneW, sceneH)
        val panC = center(Prop.PAN, landscape, panFrac, sceneW, sceneH)
        val batterBox = boxSize(batterFrac, sceneW, sceneH)
        val panBox = boxSize(panFrac, sceneW, sceneH)
        // Pan art oval: PAN_ART_LEFT/WIDTH, top PAN_ART_TOP, height PAN_ART_HEIGHT.
        val openL = panC.x + (KitchenLayout.PAN_ART_LEFT - 0.5f) * panBox.x
        val openR = panC.x + (KitchenLayout.PAN_ART_LEFT + KitchenLayout.PAN_ART_WIDTH - 0.5f) * panBox.x
        val openT = panC.y + (KitchenLayout.PAN_ART_TOP - 0.5f) * panBox.y
        val openB = panC.y + (KitchenLayout.PAN_ART_TOP + KitchenLayout.PAN_ART_HEIGHT - 0.5f) * panBox.y
        val targetX = (openL + openR) / 2f
        val targetY = openT - batterBox.y * 0.12f
        val endY = openT + (openB - openT) * 0.55f
        return aim(rest, targetX, targetY, batterBox.x, batterBox.y, BATTER_SPOUT_LX, BATTER_SPOUT_LY, BATTER_PIVOT_LX, BATTER_PIVOT_LY, BATTER_TILT, openL, openR, openT, openB, endY)
    }
}

/**
 * test63 / #6: the butter is cut at the end quarter, not in half. The right-hand quarter is
 * shaded before the cut, the knife comes down on that line, then the quarter slides right and
 * loses its blue tint; the other three quarters stay put. The finished stack's single pat is
 * this same quarter.
 */
object KitchenButter {
    const val STICK_LEFT = 0.22f
    const val STICK_WIDTH = 0.56f
    const val CUT_ALONG = 0.75f
    const val ZONE_OVER_PROP = 1.4f
    const val BLOCK_HEIGHT = 0.24f
    const val SLIDE = 0.085f
    const val PROP_SIZE = 0.40f

    /** Cut line in the butter prop box (0-1 of its width). */
    fun cutXInBox(): Float = STICK_LEFT + STICK_WIDTH * CUT_ALONG

    /** Cut line in the swipe overlay, which is [ZONE_OVER_PROP] times the prop and centred on it. */
    fun cutXInOverlay(): Float {
        val itemLeftInZone = (ZONE_OVER_PROP - 1f) / (2f * ZONE_OVER_PROP)
        return itemLeftInZone + cutXInBox() / ZONE_OVER_PROP
    }

    fun quarterWidth(): Float = STICK_WIDTH * 0.25f
    fun remainWidth(): Float = STICK_WIDTH * 0.75f

    /** Pat size as a fraction of the pancake-stack prop box, matching the cut quarter. */
    fun stackPatWidth(stackSizeFrac: Float): Float = PROP_SIZE * quarterWidth() / stackSizeFrac
    fun stackPatHeight(stackSizeFrac: Float): Float = PROP_SIZE * BLOCK_HEIGHT / stackSizeFrac
}

/**
 * test63 / #7 (Ruby): the blueberry box is one tap target, at least as wide as it is tall.
 * Each tap drops a small handful (the bowl fills over [GOAL] taps). Taps during an animation
 * are queued, never dropped; any lockout is under 300ms. When the bowl has enough, the box
 * fades with a grey check and Rory gives action praise (no spoken praise).
 */
object KitchenHandful {
    const val GOAL = 4
    const val LOCKOUT_MS = 180L
    const val MIN_TAP_WIDTH_OVER_HEIGHT = 1.0f
    const val BERRIES_PER = 2
    const val MAX_IN_BOWL = GOAL * BERRIES_PER
    const val CELEBRATE_MS = 700L

    data class Intake(val queued: Int, val start: Boolean, val acceptedAt: Long)

    /** A new tap arrived at [nowMs]. Starts it at once when the lockout is clear, otherwise queues it. */
    fun onTap(nowMs: Long, lastAcceptedMs: Long, done: Int, queued: Int): Intake {
        if (done >= GOAL) return Intake(0, false, lastAcceptedMs)
        val cap = GOAL - done
        val pending = (queued + 1).coerceAtMost(cap)
        val free = lastAcceptedMs == 0L || nowMs - lastAcceptedMs >= LOCKOUT_MS
        return if (free && pending > 0) Intake(pending - 1, true, nowMs) else Intake(pending, false, lastAcceptedMs)
    }

    /** Drain one queued tap once the lockout has passed. */
    fun drain(nowMs: Long, lastAcceptedMs: Long, done: Int, queued: Int): Intake {
        if (queued <= 0 || done >= GOAL) return Intake(queued.coerceAtLeast(0), false, lastAcceptedMs)
        val free = lastAcceptedMs == 0L || nowMs - lastAcceptedMs >= LOCKOUT_MS
        return if (free) Intake(queued - 1, true, nowMs) else Intake(queued, false, lastAcceptedMs)
    }

    fun berriesInBowl(tapsDone: Int): Int = (tapsDone * BERRIES_PER).coerceIn(0, MAX_IN_BOWL)

    fun tapSize(propSize: Float): Float = propSize * MIN_TAP_WIDTH_OVER_HEIGHT
}

/**
 * test63: "pop the bubbles" -- each bubble is its own tap target, at least 48dp, and leaves a
 * dimple on the pancake. Positions are fractions of the 1.2H pan box, sitting on the 1.0H pancake.
 */
object KitchenBubbles {
    const val TAP_MIN_DP = 48f
    val SPOTS = listOf(
        0.32f to 0.58f,
        0.45f to 0.70f,
        0.52f to 0.52f,
        0.64f to 0.66f,
        0.70f to 0.54f,
    )
}

