package com.zeronolidge.speechapp.ui.art

import androidx.compose.ui.layout.boundsInWindow

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.animation.core.LinearEasing
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import com.zeronolidge.speechapp.logic.KitchenCut
import com.zeronolidge.speechapp.logic.FruitSwipe
import com.zeronolidge.speechapp.logic.FruitDrag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.drawBehind
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zeronolidge.speechapp.logic.Backdrop
import com.zeronolidge.speechapp.logic.Cosmetic
import com.zeronolidge.speechapp.logic.KitchenEndStage
import com.zeronolidge.speechapp.logic.KitchenFlow
import com.zeronolidge.speechapp.logic.KitchenLayout
import com.zeronolidge.speechapp.logic.KitchenPour
import com.zeronolidge.speechapp.logic.KitchenBubbles
import com.zeronolidge.speechapp.logic.KitchenButter
import com.zeronolidge.speechapp.logic.KitchenHandful
import com.zeronolidge.speechapp.logic.Land
import com.zeronolidge.speechapp.logic.Light
import com.zeronolidge.speechapp.logic.Move
import com.zeronolidge.speechapp.logic.Prop
import com.zeronolidge.speechapp.logic.Slot
import com.zeronolidge.speechapp.logic.Species
import com.zeronolidge.speechapp.logic.VoiceBeat
import com.zeronolidge.speechapp.logic.VoiceStories.FruitPicker
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * Voice stories, drawn from data: any beat is a backdrop, a prop and a move (logic/VoiceStories.kt).
 * The moves are shared and driven by his voice: [f] is how far the move has gone (0 to 1, pushed
 * by loudness and by how long he keeps it up), [strength] how big the flourish is (his loudest
 * moment), and [push] how hard he is pushing right now (a live wobble). New stories reuse all of
 * it; a new prop needs only its paper art in [PropArt].
 */

private fun bump(f: Float) = sin(PI.toFloat() * f.coerceIn(0f, 1f))
private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

/** Where a move puts its prop, as parts of the scene's width and height, and how it's turned and sized. */
class Pose(val x: Float, val y: Float, val scale: Float = 1f, val rotation: Float = 0f, val alpha: Float = 1f)

/** Props that show "grow" themselves (the balloon fills, the sail bellies out) instead of just
 * getting bigger: the gap balloon inflates with his pop, in place, rather than the whole prop
 * scaling up (see [Prop.GAP_BALLOON]). */
private fun growsInside(p: Prop) = p == Prop.BALLOON || p == Prop.SAIL || p == Prop.GAP_BALLOON

/** The shared moves. [wobble] is a 0 to 1 clock for the shake and the live wobble. */
fun pose(move: Move, prop: Prop, f: Float, strength: Float, push: Float, wobble: Float): Pose {
    val live = push * 7f * sin(wobble * 2f * PI.toFloat() * 6f)
    val owl = prop == Prop.OWL || prop == Prop.SLEEPY_OWL
    return when (move) {
        // The sun is the sky's own sun (Scenery's `sun`): the glow and the wind aim where it is.
        Move.RISE -> if (prop == Prop.SUN) Pose(0.85f, lerp(0.5f, 0.15f, f)) else if (prop == Prop.MOON) Pose(0.18f, lerp(0.5f, 0.2f, f)) else Pose(0.5f, lerp(0.74f, 0.3f, f) - 0.04f * bump(f) * strength, rotation = live)
        Move.SINK -> Pose(0.5f, lerp(0.3f, 0.64f, f), rotation = live + 10f * bump(f) * strength)
        // test56: the owl story's leaves lie on the path itself (its near, wide part, below Rory's
        // feet), not standing up in mid-air off to the side, and blow off it onto the grass.
        Move.SLIDE -> if (prop == Prop.LEAVES) Pose(lerp(0.5f, 0.22f, f), lerp(0.86f, 0.74f, f) - 0.1f * bump(f) * strength, rotation = live)
        else Pose(lerp(0.22f, 0.66f, f), 0.6f - 0.06f * bump(f) * strength, rotation = live - 6f * bump(f))
        Move.POP -> Pose(0.5f, 0.45f, scale = if (prop == Prop.BUBBLE) 1f else 1f + 0.3f * f, alpha = if (prop == Prop.BUBBLE) 1f else 1f - f, rotation = live)
        // test57: Owl stands on the ground at the side (where he stands as the still prop), not
        // hovering over the hills in the middle; only "Fly up high" (RISE) takes him into the air.
        Move.GROW -> Pose(if (owl) 0.8f else 0.5f, if (owl) 0.7f else 0.52f, scale = if (growsInside(prop)) 1f else if (owl) 0.92f + 0.08f * f else 0.62f + (0.38f + 0.2f * strength) * f, rotation = live)
        Move.SHAKE -> {
            // A wobble that's biggest while he's pushing, settling as the move finishes, then a little hop.
            val amp = (8f + 16f * push) * (1f - 0.6f * f) * (0.6f + 0.4f * strength)
            Pose(if (owl) 0.8f else 0.5f, (if (owl) 0.7f else 0.5f) - 0.06f * bump(f) * strength, rotation = amp * sin(wobble * 2f * PI.toFloat() * 4f))
        }
    }
}

/** Where the thing his word moves is right now: it glows while he listens, and the wind strips aim at it. */
fun voiceTarget(beat: VoiceBeat, f: Float, strength: Float = 1f): Offset {
    // The owl story's berries hang on their bush, which stands on the ground (test57).
    if (beat.prop == Prop.BERRIES && beat.backdrop != Backdrop.KITCHEN) return Offset(BERRY_BUSH_X, BERRY_BUSH_GROUND - 0.06f)
    val p = pose(beat.move, beat.prop, f, strength, 0f, 0f)
    return Offset(p.x, p.y)
}

/** test57: the owl story's berry bush: where it stands (centre x), where the ground under it is
 * (both parts of the scene), and how far down its own box its base is. */
private const val BERRY_BUSH_X = 0.8f

/**
 * The cupcake's box, as a part of Bear's balloon's box. test59 (Ruby): on a phone the cupcake
 * itself (the emoji fills about 0.7 of its box) is about two-thirds the width of Bear's head
 * (about 0.26 of the balloon's box): 0.25 * 0.7 = 0.175, 0.175 / 0.26 = 0.67.
 */
private const val CUPCAKE_OF_BALLOON = 0.25f
private const val BERRY_BUSH_GROUND = 0.86f
private const val BERRY_BUSH_BASE = 0.94f

/** Where a still prop stands: under a falling thing to catch it, otherwise off to the side. */
private fun stillSpot(move: Move) = if (move == Move.SINK) Offset(0.5f, 0.8f) else Offset(0.8f, 0.74f)

/** How big each prop is, as a part of the scene's size. */
private fun propSize(p: Prop) = when (p) {
    Prop.BOAT -> 0.32f
    Prop.SAIL -> 0.38f
    Prop.BUBBLE -> 0.3f
    Prop.DUCK, Prop.BIRD -> 0.15f
    Prop.SUN -> 0.26f
    Prop.OWL, Prop.SLEEPY_OWL -> 0.26f
    Prop.LEAVES -> 0.28f
    Prop.BERRIES -> 0.24f
    Prop.BALLOON -> 0.44f
    Prop.CUPCAKE -> 0.13f
    Prop.MOON -> 0.2f
    Prop.GAP_BALLOON -> 0.22f
    // K3c: the bowl and pan each got their own narrower station on the counter (clear of Rory's
    // lane, see KitchenLayout), so these five had to shrink to fit inside them without the two
    // stations' props reaching into each other or into Rory -- the old sizes (up to 0.34 for the
    // pan) were sized for the wider, Rory-straddling band K3b used, not K3c's two slimmer ones.
    // K6: bowl/batter/milk shrank further still, to make room for milk's own ingredient station
    // (KitchenLayout.ingredientBox) beside the bowl's -- a real screenshot showed the milk carton
    // drawn right on top of the bowl, hiding it completely.
    Prop.BOWL -> 0.14f
    Prop.MILK -> 0.12f
    Prop.BATTER -> 0.14f
    Prop.PAN -> 0.16f
    Prop.PANCAKE -> 0.15f
    Prop.STEAM -> 0.14f
    // K6: the butter-cutting mini-sequence's own plate, on the same ingredient station milk uses
    // (by the time it plays, milk's long since poured).
    Prop.BUTTER -> 0.14f
    // Rory's Fruit Salad: the banana's own plate (its own station, KitchenLayout.bananaBox; see
    // kitchenPropSize for the real on-screen size kitchen beats actually use), and the mixing
    // bowl itself (same bowl station as Prop.BOWL/Prop.BATTER).
    Prop.BANANA -> 0.16f
    Prop.FRUIT_BOWL -> 0.22f
    // Rory's Fruit Salad's own picker: the strawberries/grapes draw as a row of small tappable
    // items instead (see FruitCountRow), never through this generic single-prop size; the
    // blueberry box is the only one of the three drawn this way (KitchenFlow.FLIP, one plain tap).
    Prop.STRAWBERRY, Prop.GRAPE -> 0.16f
    Prop.BLUEBERRY_BOX -> 0.18f
    Prop.ORANGE, Prop.APPLE -> 0.18f
    Prop.FLOUR_BAG -> 0.2f
    Prop.CAKE_BOWL -> 0.22f
    Prop.OVEN, Prop.CAKE -> 0.26f
}

/** [Prop.BUBBLE]'s own [propSize] (0.3) is shared with the River story's bubble-pop beat, where
 * it floats free in open air -- too big for Rory's Kitchen's pan station ([KitchenLayout], K3c:
 * 0.2 of the scene's width), where it's the pancake's own bubbles popping on the counter. Kitchen
 * beats use this instead of [propSize] directly; every other backdrop is unaffected.
 *
 * K7: Timothy's ask -- the bowl, its batter and the butter plate read about 1.6x bigger in
 * landscape now that the counter's own framing no longer shrinks/jumps between steps (see
 * VoiceStoryScreen's own `isKitchen`), with the pan a little smaller to leave them the room (its
 * own station, [KitchenLayout.panBox], narrows to match in landscape). Portrait was unaffected
 * then: [propSize]'s own baseline, same as before.
 *
 * K8: Timothy's own measured screenshots still showed the bowl small next to Rory's now-bigger
 * size in both orientations -- BOWL/BATTER grow again (landscape further still; portrait, which
 * K7 never touched, gets its own real boost now that [KitchenLayout]'s own bowl/ing/pan stations
 * have room for it, see `bowlRight`/`ingLeft`/`panLeft` there). These numbers are the exact
 * fractions [KitchenLayout]'s own bowl/ingredient stations were widened to fit (see that file's
 * own K8 notes on `bowlRight`/`ingLeft`/`ingRight`) -- a bigger one here without a matching
 * station there would spill the natural (unclamped) box into the next station over, the K3c bug in
 * a new place.
 *
 * K9: a real landscape screenshot of the butter-cutting step showed the butter plate tiny (about
 * 40px on an iPad-size stage) next to a now much bigger bowl/Rory/counter -- BUTTER now matches
 * BOWL/BATTER's own size instead of its old, much smaller one (~0.2 of the scene's width, Ruby's
 * own ask: "about the bowl's size, so the cut line reads clearly"), in both orientations. Its
 * station ([KitchenLayout.ingredientBox]) is narrower than the bowl's own, so the plate's natural
 * (unclamped) width now reaches a little past its own station into the gap before the pan's --
 * harmless, since nothing else ever shares the counter with the butter plate (by the time it
 * shows, milk and the berries are long since poured/counted).
 *
 * K9: portrait's own share bumped too (0.17 to 0.19), alongside the same step's wider counter
 * stations ([KitchenLayout]'s own `bowlLeft`/`bowlRight` etc.): Ruby's "bowl/berries/butter
 * proportionally bigger" portrait ask.
 *
 * K-fruit: [Prop.BANANA] (Rory's Fruit Salad) grows from its old, generic [propSize] (0.16, sized
 * for a prop sharing the wider BUTTER-era band) to [Prop.FRUIT_BOWL]'s own size exactly -- a real
 * screenshot still showed it small next to the bowl even after an earlier bump to a touch under
 * the bowl's own 0.2533/0.215, since its old station ([KitchenLayout.ingredientBox]) clamped its
 * on-screen centring tight; now that it has its own wider station
 * ([KitchenLayout.bananaBox]) there's room for it to actually read as "about the bowl's width",
 * matched here exactly rather than a touch under it. */
private fun kitchenPropSize(
    p: Prop,
    landscape: Boolean,
    sceneW: Float = 0f,
    sceneH: Float = 0f,
    cookingFocus: Boolean = false,
): Float {
    if (sceneW > 0f && sceneH > 0f) {
        val heads = when {
            cookingFocus && p in setOf(Prop.PAN, Prop.BUBBLE) -> KitchenLayout.PAN_HEADS
            cookingFocus && p == Prop.PANCAKE -> KitchenLayout.PANCAKE_HEADS
            p == Prop.BLUEBERRY_BOX -> KitchenLayout.BLUEBERRY_BOX_HEADS
            else -> null
        }
        if (heads != null) return KitchenLayout.sizeHeadsFraction(heads, sceneW, sceneH, landscape)
    }
    return when (p) {
    Prop.BUBBLE -> if (landscape) 0.22f else 0.19f
    Prop.BOWL, Prop.BATTER, Prop.FRUIT_BOWL, Prop.BANANA -> if (landscape) 0.2533f else 0.215f
    Prop.BUTTER -> 0.40f
    Prop.PAN -> if (landscape) 0.22f else 0.19f
    Prop.PANCAKE -> if (landscape) 0.22f else 0.19f
    Prop.STEAM -> if (landscape) 0.18f else 0.17f
    // The blueberry box is 1.0H when scene size is known; this fallback is for logs without a stage.
    Prop.BLUEBERRY_BOX -> if (landscape) 0.2f else 0.18f
    // test44: the orange/apple are about the bowl's own size on the work station.
    Prop.ORANGE, Prop.APPLE -> if (landscape) 0.2f else 0.18f
    // Bruno's Birthday Cake: the bowl matches the fruit salad's exactly (the shared finger stir
    // is centred on that bowl), the oven and the cake on its stand are the big focal objects.
    Prop.CAKE_BOWL -> if (landscape) 0.2533f else 0.215f
    Prop.FLOUR_BAG -> if (landscape) 0.3f else 0.22f
    Prop.OVEN -> if (landscape) 0.4f else 0.3f
    Prop.CAKE -> if (landscape) 0.54f else 0.42f
    else -> propSize(p)
    }
}

/** [kitchenPropSize], exposed for Rory's Kitchen's own "KITCHEN props" log (`VoiceStory.kt`,
 * K3b): the exact size fraction a kitchen prop renders at, so the logged/tested box
 * ([com.zeronolidge.speechapp.logic.KitchenLayout.propBox]) matches what's actually drawn. */
fun kitchenPropSizeFraction(
    prop: Prop,
    landscape: Boolean,
    sceneW: Float = 0f,
    sceneH: Float = 0f,
    cookingFocus: Boolean = false,
): Float = kitchenPropSize(prop, landscape, sceneW, sceneH, cookingFocus)

/** A balloon's colour, shared by the puzzle (see `BalloonPatternPuzzle` in VoiceStory.kt) and the
 * one that joins the scene once it's solved ([Prop.GAP_BALLOON]). */
fun balloonColor(word: String): Color = when (word) {
    "blue" -> Color(0xFF42A5F5)
    "pink" -> Color(0xFFEC6FA0)
    "brown" -> Color(0xFF8D6E63)
    "purple" -> Color(0xFF9575CD)
    else -> Color(0xFFBDBDBD)
}

/** One paper balloon: a round body on a thin string, filling the drawing area. */
fun DrawScope.paperBalloon(color: Color) {
    val r = size.minDimension * 0.36f
    val c = Offset(size.width / 2f, size.height * 0.42f)
    paperOval(color, Offset(c.x - r, c.y - r * 1.15f), Size(r * 2f, r * 2.3f))
    drawLine(Color(0xFF6D4C41), Offset(c.x, c.y + r * 1.1f), Offset(c.x, size.height * 0.94f), 1.5.dp.toPx())
}

/** One paper blueberry, radius [r] about [center]: a dark round body, a lighter highlight dot,
 * and a tiny five-point star calyx pressed into its top (no stem, no leaf). Shared by Rory's
 * Kitchen's berries beat and its "count the berries" tap tiles (see [BlueberryArt]). */
fun DrawScope.paperBlueberry(center: Offset, r: Float) {
    paperCircle(Color(0xFF2E3F8F), r, center)
    paperCircle(Color(0xFF6E82D6), r * 0.22f, Offset(center.x - r * 0.32f, center.y - r * 0.34f))
    val calyxCenter = Offset(center.x, center.y - r * 0.7f)
    val calyxR = r * 0.34f
    val star = Path().apply {
        for (i in 0 until 5) {
            val outerA = -PI.toFloat() / 2f + i * (2f * PI.toFloat() / 5f)
            val ox = calyxCenter.x + cos(outerA) * calyxR
            val oy = calyxCenter.y + sin(outerA) * calyxR
            if (i == 0) moveTo(ox, oy) else lineTo(ox, oy)
            val innerA = outerA + PI.toFloat() / 5f
            lineTo(calyxCenter.x + cos(innerA) * calyxR * 0.42f, calyxCenter.y + sin(innerA) * calyxR * 0.42f)
        }
        close()
    }
    paperPath(star, Color(0xFF241B52))
}

/** A single paper blueberry, sized for Rory's Kitchen's "count the berries" tap tiles (see
 * `KitchenTapRow` in VoiceStory.kt): blueberries, not strawberries or cherries (Ruby, K2a). */
@Composable
fun BlueberryArt(boxSize: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(boxSize)) { paperBlueberry(center, this.size.minDimension * 0.4f) }
}

/** Something placed by its centre at ([x], [y]) (parts of the scene), moved while drawing.
 * [onRect] (K3e), when given, reports this Box's own real drawn bounds (window coordinates) every
 * time it's placed -- for Rory's Kitchen's "KITCHEN props" log (VoiceStory.kt), which used to print
 * a hand-recomputed box ([com.zeronolidge.speechapp.logic.KitchenLayout.propBox]) that could drift
 * from what this function actually draws; reading it straight from the real node closes that gap
 * for good, whatever either formula does later. */
@Composable
private fun BoxWithConstraintsScope.Item(
    size: Dp,
    x: () -> Float,
    y: () -> Float,
    alpha: () -> Float = { 1f },
    rotation: () -> Float = { 0f },
    scale: () -> Float = { 1f },
    onRect: ((androidx.compose.ui.layout.LayoutCoordinates) -> Unit)? = null,
    pivotX: () -> Float = { 0.5f },
    pivotY: () -> Float = { 0.5f },
    content: @Composable () -> Unit,
) = Item(size, size, x, y, alpha, rotation, scale, onRect, pivotX, pivotY, content)

@Composable
private fun BoxWithConstraintsScope.Item(
    width: Dp,
    height: Dp,
    x: () -> Float,
    y: () -> Float,
    alpha: () -> Float = { 1f },
    rotation: () -> Float = { 0f },
    scale: () -> Float = { 1f },
    onRect: ((androidx.compose.ui.layout.LayoutCoordinates) -> Unit)? = null,
    pivotX: () -> Float = { 0.5f },
    pivotY: () -> Float = { 0.5f },
    content: @Composable () -> Unit,
) {
    val wPx = constraints.maxWidth
    val hPx = constraints.maxHeight
    Box(
        Modifier
            .offset { IntOffset((x() * wPx - width.toPx() / 2).roundToInt(), (y() * hPx - height.toPx() / 2).roundToInt()) }
            .size(width, height)
            .let { m -> if (onRect == null) m else m.onGloballyPositioned(onRect) }
            .graphicsLayer {
                this.alpha = alpha().coerceIn(0f, 1f)
                rotationZ = rotation()
                scaleX = scale()
                scaleY = scale()
                transformOrigin = TransformOrigin(pivotX(), pivotY())
                clip = false
            },
        contentAlignment = Alignment.Center,
    ) { content() }
}

@Composable
private fun Emoji(e: String, size: Dp) = Text(e, fontSize = (size.value * 0.72f).sp)

/**
 * One beat of a voice story: its backdrop (with the light changing as the move happens), a still
 * prop for company, and the prop his voice moves. [f] and [push] are read only while drawing.
 */
/** Window position of the milk carton's visible spout tip, updated while it pours. */
private val milkSpoutInWindow = androidx.compose.runtime.mutableStateOf<Offset?>(null)

@Composable
fun VoiceBeatScene(
    beat: VoiceBeat,
    f: () -> Float,
    strength: Float,
    push: () -> Float,
    modifier: Modifier = Modifier,
    puzzleSafe: Boolean = false,
    landscape: Boolean = false,
    /** Rory's Kitchen only: his mouth follows this while he models a word (Ruby, K2b). */
    kitchenTalking: Boolean = false,
    /** Rory's Kitchen only: he hides while the big listening Rory takes over (`listenLookGone`),
     * so the two Rorys are never both shown. */
    kitchenRoryVisible: Boolean = true,
    /** Rory's Kitchen only (K3a): a small hand near his mouth while he says "Say it out loud!",
     * so the cue to talk is seen as well as heard. */
    kitchenPointing: Boolean = false,
    /** Rory's Kitchen only (K3a): a paper speech-bubble beside him for the whole of a talk-type
     * beat (never a tap step), the same visual anchor the hint hand already is for a tap step. */
    kitchenSpeechBubble: Boolean = false,
    /** Rory's Kitchen only (K-f): his "f" mouth pose, held for about a second while he models a
     * word starting with the "f" sound -- see [KitchenRory]'s own `fPose`. */
    kitchenFPose: Boolean = false,
    /** test63 / #7: a short action-praise bounce after the blueberry box is emptied. */
    roryCelebrate: Boolean = false,
    /** Rory's Kitchen only (K6): [Prop.BUTTER] draws as two slid-apart pieces once the
     * butter-cutting step's swipe has fired (or, in the beat right after it, already cut), one
     * pat before that. */
    butterCut: Boolean = false,
    /** Rory's Kitchen only (K6): the counting beat's berries already hopped into the bowl, and
     * the tap handler for the three waiting on the counter (null on every other beat). */
    countHopped: Set<Int> = emptySet(),
    onBerryTap: ((Int) -> Unit)? = null,
    /** Rory's Kitchen only (K6): the swipe-to-cut step is live (dotted line, hint, knife). */
    onCut: (() -> Unit)? = null,
    /** Rory's Kitchen only: tapping the pancake bubbles pops them too. */
    onBubbleTap: (() -> Unit)? = null,
    /** Rory's Fruit Salad only: [Prop.BANANA] draws as round slices once the swipe-to-slice step
     * has fired (or any beat after it). */
    fruitSliced: Boolean = false,
    /** Rory's Fruit Salad only: the banana slices have been dragged into [Prop.FRUIT_BOWL] (the
     * banana's own plate empties out as this turns true). */
    fruitInBowl: Boolean = false,
    /** Rory's Fruit Salad only: how many blueberries are in [Prop.FRUIT_BOWL] (0 when none). */
    fruitBerriesIn: Int = 0,
    /** Rory's Fruit Salad's own picker only: the strawberries/grapes have gone into [Prop.FRUIT_BOWL]. */
    strawberryIn: Boolean = false,
    grapeIn: Boolean = false,
    /** Rory's Fruit Salad only: a big fork stirs [Prop.FRUIT_BOWL]. */
    fruitStirring: Boolean = false,
    /** test40: the fork finale's stir is live (he stirs with his finger); fires once when done. */
    onStirDone: ((Boolean) -> Unit)? = null,
    /** Rory's Fruit Salad only: the swipe-to-slice step is live (a swipe hint over the banana). */
    onSlice: (() -> Unit)? = null,
    /** Rory's Fruit Salad only: the drag-to-bowl step is live (a drag hint over the slices); fires
     * once per slice sent, with that slice's own index (K-fruit: four slices, not one). */
    onDragToBowl: ((Int) -> Unit)? = null,
    /** test37: which slices the story has actually counted into the bowl (the source of truth,
     * so the art can never fly a slice away that the step didn't count). */
    dragSent: Set<Int>? = null,
    /** Rory's Kitchen only (K6): a big numeral popped up beside the bowl/butter ("2"). */
    bigNumeral: String? = null,
    /** Rory's Kitchen only (K6): each on-counter tap target's window centre, for the KITCHEN log. */
    onKitchenTarget: ((Int, Offset) -> Unit)? = null,
    /** Rory's Kitchen only: reports the scene's own on-screen box, for the KITCHEN rects log. */
    onSceneRect: ((androidx.compose.ui.layout.LayoutCoordinates) -> Unit)? = null,
    /** Rory's Kitchen only (K3e): reports each kitchen prop's own real drawn box (window
     * coordinates), straight from the node `Item` actually places -- see [Item]'s own `onRect`. */
    onKitchenPropRect: ((Prop, androidx.compose.ui.layout.LayoutCoordinates) -> Unit)? = null,
    /** Bruno's Birthday Cake: the main prop itself is the tap target (flour bag, oven, the cake to
     * blow), with a bouncing hand over it when [propTapHint]. */
    onPropTap: (() -> Unit)? = null,
    propTapHint: Boolean = true,
    /** Bruno's Birthday Cake: Rory and Bruno lean in toward the cake (0 to 1) for the blow. */
    cakeLean: Float = 0f,
) {
    val still = LocalReduceMotion.current
    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "beat")
    val wobble by t.loop(0f, 1f, 4000, mode = androidx.compose.animation.core.RepeatMode.Restart, easing = androidx.compose.animation.core.LinearEasing, label = "wobble")
    // test56 (Timothy: "the sun is oddly placed in front of the scene and there's two suns"):
    // the sky's own sun is the one his word moves. "Wake up, sun!" brings it up from behind the
    // hilltop; "Good night" (the moon rising) takes it down behind the hills. No second sun.
    val skySun: (() -> Float)? = when (beat.prop) {
        Prop.SUN -> f
        // Setting all the way down: below 0 it's fully behind the hills, not peeking (test57).
        Prop.MOON -> { { 1f - 1.5f * f() } }
        else -> null
    }
    Scenery(
        beat.backdrop.land, modifier.fillMaxSize(), seed = 30 + beat.backdrop.ordinal * 7,
        sun = skySun, footpath = beat.backdrop == Backdrop.PATH,
        // test57: the moon is the sky's own too, rising from behind the hills (not a disc in front).
        moon = if (beat.prop == Prop.MOON) f else null,
        clearSun = beat.prop == Prop.SUN,
        clearMoon = beat.prop == Prop.MOON,
    ) {
        BoxWithConstraints(
            Modifier.fillMaxSize().let { m -> if (onSceneRect == null) m else m.onGloballyPositioned(onSceneRect) },
        ) {
            val unit = minOf(maxWidth, maxHeight * 1.4f)
            val isKitchen = beat.backdrop == Backdrop.KITCHEN
            // K3e: a kitchen prop stands up from the counter, which (in landscape) leaves only a
            // short "wall" band actually visible above the counter line -- [unit] above is tuned
            // for open-air floating props and, in a wide landscape stage, is dominated by the
            // scene's own WIDTH (its *1.4 boost makes height lose that min() almost every time a
            // screen is wider than it is tall), so sizing a counter prop off it cross-multiplies by
            // the stage's own aspect ratio and inflates its height well past the counter (a real
            // iPad screenshot showed the berries reaching almost to the screen's own top, over the
            // wall and the caption). Sizing kitchen props off the plain smaller side instead keeps
            // a prop's on-screen height a direct, un-amplified fraction of the scene's own height
            // in both orientations (portrait is unaffected: [maxWidth] was already the smaller side
            // there either way).
            val kitchenUnit = minOf(maxWidth, maxHeight)
            // Rory's Kitchen draws its own backdrop in three layers, Rory sandwiched behind the
            // counter (K2f; see KitchenRory/KitchenCounterFront): every other backdrop is one
            // flat layer (BackdropExtras).
            // The light changes with the move: the sun comes up (dawn) or night falls (dusk). On the
            // backdrop only, under Bear, Rory and the props, so they stay fully lit (test54: Ruby's
            // night is about 30% deep navy, never black).
            val lightWash = @Composable {
                if (beat.light != Light.SAME) {
                    Canvas(Modifier.fillMaxSize()) {
                        val a = if (beat.light == Light.DAWN) 0.55f * (1f - f()) else 0.3f * f()
                        val wash = com.zeronolidge.speechapp.ui.art.NightNavy.copy(alpha = a)
                        if (beat.prop == Prop.MOON) {
                            // test58 (Ruby): the moon stays warm cream at dusk: the dimming leaves
                            // a hole for the moon's own disc (above the hilltop only, so the hills
                            // in front of it as it rises still dim with everything else).
                            val (c, r) = moonDisc(size, f())
                            val hole = Path().apply { addOval(androidx.compose.ui.geometry.Rect(c, r * 1.08f)) }
                            val sky = Path().apply { addRect(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height * MOON_HORIZON)) }
                            val cut = Path().apply { op(hole, sky, androidx.compose.ui.graphics.PathOperation.Intersect) }
                            val all = Path().apply { addRect(androidx.compose.ui.geometry.Rect(0f, 0f, size.width, size.height)) }
                            drawPath(Path().apply { op(all, cut, androidx.compose.ui.graphics.PathOperation.Difference) }, wash)
                        } else drawRect(wash)
                    }
                }
            }
            if (isKitchen) {
                KitchenWall(landscape)
                lightWash()
                KitchenRory(landscape, kitchenTalking, kitchenRoryVisible, kitchenPointing, kitchenSpeechBubble, kitchenFPose, lean = cakeLean, celebrate = roryCelebrate)
                KitchenCounterFront(landscape)
            } else {
                BackdropExtras(beat.backdrop)
                lightWash()
            }
            // Rory's Kitchen's own props always sit on the counter (K3b): the generic open-air
            // `stillSpot`/`pose` positions below (built for the boat/owl/balloon scenes) put the
            // bowl up over the wall, near Bear, on a real iPad, because they know nothing about
            // where the counter actually is. KitchenLayout.propBox does, from the counter's own
            // geometry, so kitchen props use that instead, for both the still prop and the moving
            // one; every other backdrop is unchanged.
            val sw = maxWidth.value
            val sh = maxHeight.value
            val kitchenH = if (isKitchen) KitchenLayout.roryHeadWidth(sw, sh, landscape) else 0f
            val cookingFocus = beat.kitchen == KitchenFlow.BUBBLES || beat.kitchen == KitchenFlow.FLIP
            fun sizeOf(prop: Prop) = kitchenPropSize(prop, landscape, sw, sh, cookingFocus)
            fun kitchenItemSize(prop: Prop): Pair<Dp, Dp> {
                val hDp = kitchenH.dp
                return when {
                    prop == Prop.MILK -> (hDp * KitchenLayout.MILK_WIDTH_HEADS) to (hDp * KitchenLayout.MILK_HEIGHT_HEADS)
                    cookingFocus && prop in setOf(Prop.PAN, Prop.BUBBLE, Prop.STEAM) ->
                        (hDp * (KitchenLayout.PAN_HEADS + KitchenLayout.PAN_HANDLE_HEADS)) to
                            (hDp * KitchenLayout.PAN_HEADS * KitchenLayout.PAN_OVAL_RATIO)
                    cookingFocus && prop == Prop.PANCAKE ->
                        (hDp * KitchenLayout.PANCAKE_HEADS) to
                            (hDp * KitchenLayout.PANCAKE_HEADS * KitchenLayout.PAN_OVAL_RATIO)
                    else -> {
                        val s = kitchenUnit * sizeOf(prop)
                        s to s
                    }
                }
            }
            fun kitchenCenter(prop: Prop): Pair<Float, Float> {
                val box = when {
                    cookingFocus && prop in setOf(Prop.PAN, Prop.BUBBLE, Prop.STEAM) ->
                        KitchenLayout.cookingPanWithHandleBox(sw, sh, landscape)
                    cookingFocus && prop == Prop.PANCAKE ->
                        KitchenLayout.cookingPancakeBox(sw, sh, landscape)
                    else -> KitchenLayout.propBox(prop, landscape, sizeOf(prop), sw, sh)
                }
                return (box.l + box.r) / 2f to (box.t + box.b) / 2f
            }
            // test58 (Ruby): in portrait Rory and his listening glow fill the middle, so Owl stands
            // on open grass clear of it (see phonePortrait below), fully visible, on the ground,
            // and on step 5 clear of the berry bush.
            val portrait = maxWidth < maxHeight
            val owlMain = (beat.prop == Prop.OWL || beat.prop == Prop.SLEEPY_OWL) && beat.move != Move.RISE
            // test58: the cupcake ends resting in Bear's paw at the basket's rim. The balloon's box
            // is lifted so the basket stands on the ground inside the scene (its bottom was off
            // screen in landscape, Bear's paw with it).
            val cupcakeBeat = beat.prop == Prop.CUPCAKE && beat.still == Prop.BALLOON
            val balloonS = unit.value * propSize(Prop.BALLOON) * 0.8f
            val balloonCy = minOf(0.8f, 0.95f - balloonS / 2f / sh)
            val pawX = 0.5f + 0.12f * balloonS / sw
            val pawY = balloonCy - balloonS / 2f / sh + 0.96f * balloonS / sh - 0.3f * CUPCAKE_OF_BALLOON * balloonS / sh
            // Rory's listening glow covers the middle band (Talk.kt listenSpot: up to 0.75 of the
            // width, around 0.64 of the height), so on a phone Owl stands on the near grass below
            // it, at the bottom centre between the child and the ▶ button; on a tablet in portrait
            // there's room at the right edge.
            val phonePortrait = sw / sh < 0.62f
            fun groundY(sizeDp: Float) = 0.965f - sizeDp / 2f / sh
            beat.still?.let { sp ->
                val (sx, sy) = if (isKitchen) kitchenCenter(sp)
                else if (portrait && sp == Prop.OWL && beat.prop == Prop.BERRIES) 0.5f to groundY(unit.value * propSize(sp) * 0.8f)
                else if (cupcakeBeat) 0.5f to balloonCy
                else stillSpot(beat.move).let { (if (portrait && (sp == Prop.OWL || sp == Prop.SLEEPY_OWL)) 0.86f else it.x) to it.y }
                val (stillW, stillH) = if (isKitchen) kitchenItemSize(sp) else (unit * propSize(sp) * 0.8f).let { it to it }
                Item(
                    stillW, stillH, { sx }, { sy },
                    onRect = if (!isKitchen) null else { c -> onKitchenPropRect?.invoke(sp, c) },
                ) {
                    val stillF: () -> Float = when {
                        sp == Prop.BOWL && beat.prop == Prop.MILK -> f
                        sp == Prop.PAN && beat.prop == Prop.BATTER -> f
                        else -> ({ 1f })
                    }
                    CompositionLocalProvider(LocalKitchenH provides kitchenH) {
                        PropArt(sp, stillF, null, beat, butterCut, fruitSliced, fruitInBowl, fruitBerriesIn, strawberryIn, grapeIn, fruitStirring)
                    }
                }
            }
            fun now() = pose(beat.move, beat.prop, f(), strength, push(), if (still) 0f else wobble)
            val kitchenPropCenter = if (isKitchen) kitchenCenter(beat.prop) else null
            val pouringMilk = isKitchen && beat.prop == Prop.MILK && beat.move == Move.SINK && beat.still == Prop.BOWL
            val pouringBatter = isKitchen && beat.prop == Prop.BATTER && beat.move == Move.SINK && beat.still == Prop.PAN
            val pourAim = when {
                pouringMilk -> KitchenPour.milk(landscape, sw, sh, sizeOf(Prop.MILK), sizeOf(Prop.BOWL))
                pouringBatter -> KitchenPour.batter(landscape, sw, sh, sizeOf(Prop.BATTER), sizeOf(Prop.PAN))
                else -> null
            }
            // K6: the counting beat draws its own three waiting berries right on the counter
            // (`KitchenCountRow` in VoiceStory.kt), beside the bowl -- the generic single-pile
            // render below would draw a 4th, separate pile centred on the bowl itself instead.
            val suppressed = isKitchen && beat.kitchen == KitchenFlow.COUNT
            val bushBerries = beat.prop == Prop.BERRIES && !isKitchen
            // While the pattern puzzle is up, the beat's own prop is tucked into a safe corner,
            // clear of the pattern row above the choice strip (it used to sit left-of-centre and
            // cover the row's first balloon); it stays small but visible, Bear and all. Rory's
            // Kitchen's own choice strip never needs this: its counter position is already clear
            // of it (K3b).
            // The sun is the sky's own (drawn behind the hills by Scenery above), never a prop.
            val (moveW, moveH) = when {
                isKitchen -> kitchenItemSize(beat.prop)
                cupcakeBeat -> (balloonS * CUPCAKE_OF_BALLOON).dp.let { it to it }
                else -> (unit * propSize(beat.prop) * (if (puzzleSafe) 0.7f else 1f)).let { it to it }
            }
            if (!suppressed && beat.prop != Prop.SUN && beat.prop != Prop.MOON) Item(
                moveW, moveH,
                x = {
                    val aim = pourAim
                    if (aim != null) KitchenPour.lerp(aim.restX, aim.pourX, KitchenPour.lift(f()))
                    else kitchenPropCenter?.first ?: if (puzzleSafe) 0.82f else if (bushBerries) BERRY_BUSH_X else if (owlMain && phonePortrait) 0.5f else if (owlMain && portrait) 0.88f else if (cupcakeBeat) 0.5f + (pawX - 0.5f) * f() else now().x
                },
                // The owl story's berry bush stands with its base on the ground (test57).
                y = {
                    val aim = pourAim
                    if (aim != null) KitchenPour.lerp(aim.restY, aim.pourY, KitchenPour.lift(f()))
                    else kitchenPropCenter?.second ?: if (puzzleSafe) 0.8f else if (bushBerries) BERRY_BUSH_GROUND - (unit * propSize(beat.prop) * BERRY_BUSH_BASE - unit * propSize(beat.prop) / 2) / maxHeight else if (cupcakeBeat) 0.3f + (pawY - 0.3f) * f() * f() else if (owlMain && phonePortrait) groundY(unit.value * propSize(beat.prop)) + (now().y - 0.7f) else now().y
                },
                alpha = { now().alpha },
                rotation = {
                    val aim = pourAim
                    if (aim != null) aim.tilt * KitchenPour.lift(f())
                    else if (isKitchen) 0f
                    else now().rotation
                },
                scale = { now().scale },
                pivotX = { pourAim?.pivotLx ?: 0.5f },
                pivotY = { pourAim?.pivotLy ?: 0.5f },
                onRect = if (!isKitchen) null else { c ->
                    if (beat.prop == Prop.CAKE) CakeScene.cakeAt.value = c.boundsInWindow().center
                    onKitchenPropRect?.invoke(beat.prop, c)
                },
            ) { CompositionLocalProvider(LocalKitchenH provides kitchenH) {
                PropArt(beat.prop, f, beat.propEmoji, beat, butterCut, fruitSliced, fruitInBowl, fruitBerriesIn, strawberryIn, grapeIn, fruitStirring)
            } }
            // test63: the stream is drawn in scene space (never rotated with the carton) so it
            // falls straight down from the spout into the bowl or pan opening.
            val pour = pourAim
            if (pour != null) {
                val liftNow = KitchenPour.lift(f())
                if (liftNow > 0.2f) {
                    val tipWindow = milkSpoutInWindow.value
                    val streamOrigin = remember { androidx.compose.runtime.mutableStateOf(Offset.Zero) }
                    Canvas(Modifier.fillMaxSize().onGloballyPositioned { c -> streamOrigin.value = c.positionInWindow() }) {
                        val a = ((liftNow - 0.2f) / 0.25f).coerceIn(0f, 1f)
                        val (spout, endV) = KitchenPour.stream(pour, liftNow)
                        val origin = streamOrigin.value
                        val start = if (pouringMilk && tipWindow != null && tipWindow != Offset.Zero) {
                            Offset(tipWindow.x - origin.x, tipWindow.y - origin.y)
                        } else {
                            Offset(size.width * spout.x, size.height * spout.y)
                        }
                        val overBowl = start.x in (size.width * pour.openLeft)..(size.width * pour.openRight)
                        if (overBowl) {
                            val end = Offset(start.x, size.height * endV.y)
                            val col = if (pouringMilk) Color.White else Color(0xFFFFE082)
                            val thick = maxOf(size.minDimension * 0.028f, 8.dp.toPx())
                            drawLine(col.copy(alpha = 0.95f * a), start, end, thick, cap = StrokeCap.Round)
                            drawLine(Color.White.copy(alpha = 0.7f * a), start, end, thick * 0.45f, cap = StrokeCap.Round)
                        }
                    }
                }
            }
            if (isKitchen && beat.kitchen == KitchenFlow.COUNT) when (beat.prop) {
                Prop.STRAWBERRY -> StrawberryBoard(landscape, countHopped, onBerryTap, onKitchenTarget)
                Prop.GRAPE -> GrapeBunch(landscape, countHopped, onBerryTap, onKitchenTarget)
                Prop.ORANGE, Prop.APPLE -> kitchenPropCenter?.let { (cx, cy) -> FruitPrepTarget(beat.prop, kitchenUnit * sizeOf(beat.prop), cx, cy, countHopped, onBerryTap, onKitchenTarget) }
                Prop.CAKE -> kitchenPropCenter?.let { (cx, cy) -> CakeCandles(kitchenUnit * sizeOf(Prop.CAKE), cx, cy, countHopped, onBerryTap, onKitchenTarget) }
                else -> KitchenCountRow(landscape, countHopped, onBerryTap, onKitchenTarget)
            }
            if (isKitchen && beat.kitchen == KitchenFlow.HANDFUL) KitchenHandfulLayer(landscape, countHopped)
            // The blueberry box is its own tap target, drawn after Bear so nothing covers it.
            if (isKitchen && onPropTap != null && beat.kitchen != KitchenFlow.HANDFUL) kitchenPropCenter?.let { (cx, cy) ->
                PropTapTarget(kitchenUnit * sizeOf(beat.prop), cx, cy, propTapHint, onPropTap) { i, o ->
                    if (beat.prop == Prop.CAKE) CakeScene.cakeAt.value = o
                    onKitchenTarget?.invoke(i, o)
                }
            }
            if (isKitchen && onSlice != null) FruitSliceOverlay(landscape, onSlice, onKitchenTarget)
            if (isKitchen && onStirDone != null) FruitStirOverlay(landscape, onStirDone, onKitchenTarget)
            if (isKitchen && beat.prop == Prop.BANANA && fruitSliced && !fruitInBowl) FruitDragOverlay(landscape, onDragToBowl, dragSent ?: emptySet(), onKitchenTarget)
            // the "how many berries?" ask keeps the three berries in the bowl, with no numeral
            // (it would give the answer away)
            if (isKitchen && beat.kitchen == KitchenFlow.ASK && beat.prop == Prop.BATTER) KitchenCountRow(landscape, setOf(0, 1, 2), null, null, showCount = false)
            if (isKitchen && onCut != null) KitchenCutOverlay(landscape, onCut, onKitchenTarget)
            if (isKitchen && bigNumeral != null) KitchenNumeral(bigNumeral, if (beat.prop == Prop.BUTTER) KitchenLayout.butterBox(landscape) else KitchenLayout.bowlBox(landscape), landscape)
            // Bear sits in front of the counter and its props (K2f), drawn last so his lean
            // never disappears behind anything on it.
            if (beat.backdrop == Backdrop.KITCHEN) KitchenBear(landscape, cakeLean, nosePuff = CakeScene.nosePuff.value && beat.prop in setOf(Prop.FLOUR_BAG, Prop.CAKE_BOWL))
            if (isKitchen && beat.kitchen == KitchenFlow.HANDFUL && onPropTap != null) kitchenPropCenter?.let { (cx, cy) ->
                val s = kitchenUnit * KitchenHandful.tapSize(sizeOf(beat.prop))
                PropTapTarget(s, cx, cy, propTapHint, onPropTap) { i, o -> onKitchenTarget?.invoke(i, o) }
            }
            if (isKitchen && onBubbleTap != null) {
                val cake = KitchenLayout.cookingPancakeBox(sw, sh, landscape)
                val boxW = cake.r - cake.l
                val boxH = cake.b - cake.t
                val tap = KitchenBubbles.TAP_MIN_DP.dp
                KitchenBubbles.SPOTS.forEach { (lx, ly) ->
                    val x = maxWidth * (cake.l + lx * boxW) - tap / 2f
                    val y = maxHeight * (cake.t + ly * boxH) - tap / 2f
                    Box(Modifier.offset(x, y).size(tap).clickable(onClick = onBubbleTap))
                }
            }
        }
    }
}

/**
 * Rory's Kitchen's own ending (Ruby's K2c): once Bear's had his bite, this replaces the usual
 * beat scene (no more moving prop to drive, no score or summary) with the stack of pancakes he's
 * eating ([PancakeStackArt]) in place on the counter, same backdrop and Rory as every other
 * kitchen beat. [leanAmount] (K2e) is how far into his lean-in-for-the-bite Bear currently is (0
 * to 1; animated in VoiceStory.kt during [KitchenEndStage.BITE] so he eases in then back), kept
 * separate from [bitten] (the pancake's own notch, which stays once it appears).
 */
@Composable
fun KitchenEndingScene(
    stage: KitchenEndStage,
    leanAmount: Float = 0f,
    landscape: Boolean = false,
    modifier: Modifier = Modifier,
    /** K2j's own KITCHEN bite measurement log: a formatted line, reported once bear-head,
     * bear-seat, stool and the counter's left edge are all known at full lean (see
     * [KitchenBear]'s own `onBiteRects`); the caller (VoiceStory.kt) decides whether/when to
     * actually print it. */
    onBiteRects: ((String) -> Unit)? = null,
    /** Rory's Fruit Salad's own ending (a sibling of Rory's Kitchen's): the finished bowl beside
     * Rory, the 3 fruits he actually picked all in, instead of the pancake stack. Empty for every
     * other kitchen-style story. */
    fruitSaladFruits: Set<FruitPicker.Fruit> = emptySet(),
    /** Bruno's Birthday Cake's own ending: the cake (candles out) beside Rory, confetti, and
     * Rory leaning in with Bruno ([roryLean]). */
    cake: Boolean = false,
    roryLean: Float = 0f,
) {
    val fruitSalad = fruitSaladFruits.isNotEmpty()
    val bitten = stage != KitchenEndStage.STACK
    Scenery(Land.MARKET, modifier.fillMaxSize(), seed = 30 + Backdrop.KITCHEN.ordinal * 7) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            KitchenWall(landscape)
            KitchenRory(landscape, talking = false, roryVisible = true, lean = roryLean)
            KitchenCounterFront(landscape)
            if (cake) {
                val sz = kitchenUnitOf(maxWidth, maxHeight) * kitchenPropSize(Prop.CAKE, landscape)
                val box = KitchenLayout.propBox(Prop.CAKE, landscape, kitchenPropSize(Prop.CAKE, landscape), maxWidth.value, maxHeight.value)
                Item(sz, { (box.l + box.r) / 2f }, { (box.t + box.b) / 2f }) { CakeArt(5, lit = false, blown = true) }
                KitchenBear(landscape, leanAmount)
                CakeConfetti()
                return@BoxWithConstraints
            }
            // K6: a real plate on the counter, next to Rory, about half his own height and as
            // wide as his body (Ruby's old version floated free, taller than Rory, no plate at
            // all) -- sized straight off his own real fitted box ([KitchenLayout.roryFittedBox]),
            // so it always reads as sitting beside him, whatever his own size ends up being.
            val rory = KitchenLayout.roryFittedBox(maxWidth.value, maxHeight.value, landscape)
            val ct = KitchenLayout.counterTop(landscape)
            val counterTopPx = maxHeight.value * ct
            val stackHeight = (rory.b - rory.t) * 0.5f
            val stackWidth = (rory.r - rory.l).coerceAtMost(maxWidth.value * 0.97f - rory.r)
            val stackLeft = (rory.r + maxWidth.value * 0.015f).coerceAtMost(maxWidth.value * 0.97f - stackWidth)
            val butterPx = minOf(maxWidth.value, maxHeight.value) * KitchenButter.PROP_SIZE
            val patWpx = butterPx * KitchenButter.quarterWidth()
            val patHpx = butterPx * KitchenButter.BLOCK_HEIGHT
            Box(
                // K7e: the plate's own drawn bottom is at 0.94 of the box -- drop the box so the plate
                // rests on the counter instead of floating just above it.
                Modifier.offset(x = stackLeft.dp, y = (counterTopPx - stackHeight * 0.94f + maxHeight.value * 0.012f).dp)
                    .size(stackWidth.dp, stackHeight.dp),
                // K-fruit: the fork keeps stirring right through the ending (stack/bite/sticker/
                // bye) -- it used to vanish the instant the fork beat's own ACT phase ended, so by
                // the time the cheer and sticker played, the bowl showed berries with no fork at
                // all (`fruitStirring = false` here, unconditionally, however the beat itself left it).
            ) {
                if (fruitSalad) {
                    FruitBowlArt(
                        bananaIn = FruitPicker.Fruit.BANANA in fruitSaladFruits,
                        strawberryIn = FruitPicker.Fruit.STRAWBERRY in fruitSaladFruits,
                        grapeIn = FruitPicker.Fruit.GRAPE in fruitSaladFruits,
                        blueberryIn = if (FruitPicker.Fruit.BLUEBERRY in fruitSaladFruits) KitchenHandful.MAX_IN_BOWL else 0,
                        fruitStirring = true,
                    )
                } else PancakeStackArt(bitten, landscape = landscape, patWidthPx = patWpx, patHeightPx = patHpx)
            }
            KitchenBear(landscape, leanAmount, onBiteRects)
        }
    }
}

/** The little extras that turn a land's scenery into a backdrop: water, an island, a path, sky
 * clouds. [Backdrop.KITCHEN] draws its own wall/counter split elsewhere (K2f: [KitchenWall],
 * [KitchenRory], [KitchenCounterFront], see [KitchenLayout]), with Rory sandwiched behind the
 * counter, so there's nothing for this function to do for it. */
@Composable
private fun BoxWithConstraintsScope.BackdropExtras(b: Backdrop) {
    val unit = minOf(maxWidth, maxHeight * 1.4f)
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        when (b) {
            Backdrop.RIVER, Backdrop.ISLAND -> {
                paperRect(Color(0xFF4FC3F7), Offset(0f, h * 0.62f), Size(w, h * 0.38f))
                listOf(0.7f, 0.8f, 0.9f).forEachIndexed { i, y ->
                    drawLine(Color.White.copy(alpha = 0.5f), Offset(w * (0.1f + i * 0.22f), h * y), Offset(w * (0.3f + i * 0.22f), h * y), 3.dp.toPx())
                }
                if (b == Backdrop.ISLAND) paperOval(Color(0xFFFFE0B2), Offset(w * 0.6f, h * 0.6f), Size(w * 0.36f, h * 0.13f))
            }
            // test56: the path is part of the ground now (Scenery's `footpath`), lying flat from
            // the bottom edge back to the tree line; it used to be a flat strip floating across
            // the hills here.
            Backdrop.PATH -> {}
            Backdrop.SKY -> {
                paperOval(Color.White.copy(alpha = 0.85f), Offset(w * 0.08f, h * 0.2f), Size(w * 0.18f, h * 0.08f))
                paperOval(Color.White.copy(alpha = 0.85f), Offset(w * 0.68f, h * 0.12f), Size(w * 0.2f, h * 0.09f))
            }
            // Rory's Kitchen draws its own wall/counter split as two separate layers with Rory
            // sandwiched between them (K2f; see KitchenWall/KitchenCounterFront below), so Rory
            // never needs this function at all.
            Backdrop.KITCHEN -> {}
            Backdrop.FOREST, Backdrop.MEADOW -> {}
        }
    }
    if (b == Backdrop.ISLAND) Item(unit * 0.16f, { 0.84f }, { 0.5f }) { Emoji("🌴", unit * 0.16f) }
}

/**
 * Rory's Kitchen's back-most layer (K2f): one flat cream wall/floor, covering the whole scene.
 * [KitchenCounterFront] paints over the counter's own share of it afterwards; because this is one
 * uninterrupted rect rather than two separately-positioned pieces meeting at the counter top line
 * (K2a to K2e's approach), there's no seam to line up at all. Drawn before [KitchenRory] so he
 * stands in front of the wall but behind the counter that follows him.
 *
 * K6: Timothy's landscape screenshot of a talk step (no choice strip -- `VoiceBeatScene` only
 * ever passes `landscape = true` here alongside the strip lift, see its own doc) showed a wide,
 * empty cream band above the counter. A small paper-art window (a pale sky patch with a plain
 * cross mullion) and a shelf with a jar or two fill that space without competing with anything
 * that moves: both sit well to the right of Rory and Bear's lanes (`WALL_LEFT`, clear of
 * [KitchenLayout.bearRight]/[KitchenLayout.roryLeft] at any width, even the widened `wide` ones)
 * and well above the counter top line, scaled to whatever share of the wall is actually on screen
 * ([ct]) so neither ever dips down into the counter itself.
 */
private const val WALL_LEFT = 0.56f
private const val WALL_RIGHT = 0.92f

@Composable
private fun KitchenWall(landscape: Boolean = false) {
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawRect(Color(0xFFFFF3E3))
        val ct = KitchenLayout.counterTop(landscape)
        val windowTop = ct * 0.08f
        val windowBottom = ct * 0.50f
        val wx0 = w * WALL_LEFT
        val wx1 = w * WALL_RIGHT
        // K7: a soft wallpaper band behind the window (a light tint, plus a few faint vertical
        // stripes), so the wall reads as a papered kitchen wall, not a bare colour fill, now that
        // it's clearly visible on every step (not just a lift-clipped sliver).
        val bandTop = windowTop * 0.5f
        val bandBottom = ct * 0.96f
        paperRect(Color(0xFFFFEFD1), Offset(wx0 - w * 0.02f, h * bandTop), Size((wx1 - wx0) + w * 0.04f, h * (bandBottom - bandTop)))
        val stripeCount = 5
        for (s in 0..stripeCount) {
            val sx = wx0 - w * 0.02f + ((wx1 - wx0) + w * 0.04f) * (s / stripeCount.toFloat())
            drawLine(Color(0xFFF5DDAE).copy(alpha = 0.6f), Offset(sx, h * bandTop), Offset(sx, h * bandBottom), 2.dp.toPx())
        }
        paperRoundRect(
            Color(0xFFBEE3F5), Offset(wx0, h * windowTop), Size(wx1 - wx0, h * (windowBottom - windowTop)),
            CornerRadius(w * 0.02f),
        )
        drawLine(Color(0xFFFFFFFF), Offset((wx0 + wx1) / 2f, h * windowTop), Offset((wx0 + wx1) / 2f, h * windowBottom), 3.dp.toPx())
        drawLine(Color(0xFFFFFFFF), Offset(wx0, h * (windowTop + windowBottom) / 2f), Offset(wx1, h * (windowTop + windowBottom) / 2f), 3.dp.toPx())
        drawRect(Color(0xFF9E7B52), Offset(wx0, h * windowTop), Size(wx1 - wx0, h * (windowBottom - windowTop)), style = Stroke(3.dp.toPx()))
        // K7: a sill just under the window (a thin ledge, a touch wider than the frame) and a
        // pair of soft paper curtains gathered at each side -- Timothy's ask for a "clearly drawn
        // wall", not just a plain window rect.
        val sillY = windowBottom + (ct * 0.02f)
        paperRect(Color(0xFFC9A36B), Offset(wx0 - w * 0.015f, h * sillY), Size((wx1 - wx0) + w * 0.03f, h * 0.012f))
        val curtainColor = Color(0xFFD98C7B)
        val curtainW = (wx1 - wx0) * 0.14f
        val curtainTop = windowTop * 0.4f
        listOf(wx0 - curtainW * 0.35f, wx1 - curtainW * 0.65f).forEach { cxLeft ->
            val curtain = Path().apply {
                moveTo(cxLeft, h * curtainTop)
                quadraticTo(cxLeft + curtainW * 0.3f, h * (curtainTop + windowBottom) / 2f, cxLeft + curtainW * 0.15f, h * sillY)
                lineTo(cxLeft + curtainW * 0.85f, h * sillY)
                quadraticTo(cxLeft + curtainW * 0.7f, h * (curtainTop + windowBottom) / 2f, cxLeft + curtainW, h * curtainTop)
                close()
            }
            paperPath(curtain, curtainColor)
        }
        // A little paper shelf below the sill, with jars and a small plant sitting on it.
        val shelfY = ct * 0.74f
        paperRect(Color(0xFF9E7B52), Offset(wx0, h * shelfY), Size(wx1 - wx0, h * 0.02f))
        listOf(0.14f, 0.45f).forEach { jx ->
            val jarW = (wx1 - wx0) * 0.16f
            val jarH = h * ct * 0.14f
            val jl = wx0 + (wx1 - wx0) * jx
            paperRoundRect(Color(0xFFDCEEDC), Offset(jl, h * shelfY - jarH), Size(jarW, jarH), CornerRadius(jarW * 0.2f))
            paperRect(Color(0xFFC9773A), Offset(jl + jarW * 0.2f, h * shelfY - jarH - jarH * 0.18f), Size(jarW * 0.6f, jarH * 0.2f))
        }
        // K7: a small potted plant, third item on the shelf (Timothy's ask for "2-3 jars/plants").
        run {
            val potW = (wx1 - wx0) * 0.16f
            val potH = h * ct * 0.09f
            val pl = wx0 + (wx1 - wx0) * 0.76f
            val potTop = h * shelfY - potH
            paperRoundRect(Color(0xFFC9773A), Offset(pl, potTop), Size(potW, potH), CornerRadius(potW * 0.1f))
            val leafColor = Color(0xFF6FA85C)
            listOf(-1f, 0f, 1f).forEach { k ->
                val leaf = Path().apply {
                    val bx = pl + potW * 0.5f
                    val by = potTop
                    moveTo(bx, by)
                    quadraticTo(bx + k * potW * 0.55f, by - potH * 1.3f, bx + k * potW * 0.15f, by - potH * 1.9f)
                    quadraticTo(bx + k * potW * 0.05f, by - potH * 1.1f, bx, by)
                    close()
                }
                paperPath(leaf, leafColor)
            }
        }
    }
}

/** Rory's Kitchen's counter, its front face only (K2f): drawn after [KitchenRory] so it paints
 * over his lower body, the way a real counter hides someone's legs, instead of the counter-shaped
 * redraw-over-Rory this needed before Rory moved behind it. Only runs from just right of Bear's
 * stool (K2e): left of that stays the plain wall colour from [KitchenWall], so the counter reads
 * as a real piece of furniture with its own left end beside him. Landscape draws a taller share of
 * the scene as counter (shorter wall), so it keeps most of the scene once VoiceStory's landscape
 * lift clips the top clear of the choice strip (Ruby, K2a). */
@Composable
private fun KitchenCounterFront(landscape: Boolean) {
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val ct = KitchenLayout.counterTop(landscape)
        val counterLeft = w * KitchenLayout.bearBox(landscape).r
        paperRect(KitchenCounterColor, Offset(counterLeft, h * ct), Size(w - counterLeft, h * (1f - ct)))
        paperRect(Color(0xFFE6C38E), Offset(counterLeft, h * ct), Size(w - counterLeft, h * 0.045f))
        drawLine(Color(0xFF8C5A3A), Offset(counterLeft, h * ct), Offset(counterLeft, h), 3.dp.toPx())
        listOf(0.28f, 0.52f, 0.76f).forEach { rel ->
            val py = ct + rel * (1f - ct)
            drawLine(Color(0xFF8C5A3A).copy(alpha = 0.55f), Offset(counterLeft, h * py), Offset(w, h * py), 2.dp.toPx())
        }
    }
}

/** Rory's Kitchen's counter-front colour ([KitchenCounterFront]'s own body colour). K8:
 * [KitchenStripFloor] below used to share this colour on purpose, so the choice strip's own band
 * read as a continuation of the counter -- Timothy's screenshot showed that read as a second
 * counter stacked under the first instead, so the strip now draws its own, different floor colour
 * ([KitchenFloorColor]) on purpose. */
private val KitchenCounterColor = Color(0xFFC9773A)

/** K7: the choice strip's own reserved band (VoiceStoryScreen's own `gameStrip`), kept the same
 * size on every kitchen step now, tap or talk alike (see that file's own doc), so the band reads
 * as something underfoot on a talk step, with no tiles of its own, instead of an empty gap under
 * it. [KitchenTapRow]'s wash-and-tiles strip draws right on top of this on a tap step, covering it
 * completely.
 *
 * K8 (Ruby's scene checklist): this used to be a plain stretch of [KitchenCounterColor] itself, so
 * it read as a second counter stacked under the first, not the floor the counter stands on --
 * [KitchenFloorColor] is a paler, cooler wood/tile tone instead, with a skirting board right under
 * the counter's own front (where the two surfaces actually meet) and a few faint plank seams. */
@Composable
fun KitchenStripFloor(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        drawRect(KitchenFloorColor)
        drawRect(KitchenSkirtingColor, Offset.Zero, Size(w, h * 0.12f))
        listOf(0.32f, 0.54f, 0.76f, 0.94f).forEach { rel ->
            drawLine(KitchenFloorSeamColor, Offset(0f, h * rel), Offset(w, h * rel), 1.5.dp.toPx())
        }
    }
}

/** [KitchenStripFloor]'s own floor colour: paler and cooler than [KitchenCounterColor], so the
 * strip reads as a different surface (the floor underfoot), not a continuation of the counter. */
private val KitchenFloorColor = Color(0xFFE3C9A0)

/** The skirting board where the counter front meets the floor (K8). */
private val KitchenSkirtingColor = Color(0xFF8C5A3A)

/** Faint plank/tile seams on the floor (K8). */
private val KitchenFloorSeamColor = Color(0x33704830)

/** Rory's Kitchen's own white paper toque (Ruby, K2b): a fixed prop, not an unlockable piece
 * (see Critter.kt's "hat_chef" case), so it never goes through the buddy's [Catalog]. */
private val ChefHat = Cosmetic("hat_chef", Slot.HAT, "Chef hat", 0xFFFFFFFF)

/** How far [KitchenRory] zooms in while its "f" pose shows (K-f): a close-up, Ruby's own
 * 1.6-1.8x ask. */
private const val FPoseZoom = 1.35f // K7e: portrait Rory is ~1.5x bigger now
private const val FPoseZoomLandscape = 1.45f

/**
 * A simple paper stool for Bear to sit on: a round padded seat on three warm-red legs, joined by a
 * rung partway down.
 *
 * K9: real screenshots showed this as a "red blob with three thin wires hanging off it" -- the
 * legs were pencil-thin ([w] * 0.1) and never visually joined to anything, which read badly once
 * the lane they're fitted into is tall and narrow (Bear's own portrait lane especially). Thicker
 * legs ([w] * 0.17) and a rung joining them about two thirds of the way down (a real stool's own
 * cross-brace) make it read as one sturdy piece of furniture standing on the floor, whatever the
 * canvas's own aspect ratio; a thin darker rim on the seat gives it a padded-disc look instead of a
 * flat colour patch.
 */
private fun DrawScope.paperStool() {
    val w = size.width
    val h = size.height
    val legColor = Color(0xFFB23A2E)
    val legW = w * 0.17f
    val seatY = h * 0.22f
    val legXs = listOf(w * 0.18f, w * 0.5f, w * 0.82f)
    legXs.forEach { x -> drawLine(legColor, Offset(x, seatY), Offset(x, h), legW, cap = StrokeCap.Round) }
    val rungY = seatY + (h - seatY) * 0.62f
    drawLine(legColor, Offset(legXs.first(), rungY), Offset(legXs.last(), rungY), legW * 0.55f, cap = StrokeCap.Round)
    // K6: the seat's own side margins (equal on both sides) are KitchenLayout's shared constant,
    // not a bare literal, so [KitchenLayout.stoolSeatCenterXFraction]'s own promise that the seat
    // is centred within this canvas stays true for however this margin is tuned later.
    val margin = KitchenLayout.STOOL_SEAT_SIDE_MARGIN
    val seatSize = Size(w * (1f - 2f * margin), seatY * 1.3f)
    val seatTopLeft = Offset(w * margin, 0f)
    paperOval(Color(0xFFD1492F), seatTopLeft, seatSize)
    drawOval(Color(0xFF8C3322), seatTopLeft, seatSize, style = Stroke(w * 0.025f))
}

/** Bear's constant "turned toward the pan" stance (K2e, widened at K2f): a clockwise lean and a
 * pseudo-3D turn (`rotationY`, [BearFacingTurnDeg]) toward the counter's props to his right,
 * rather than sitting square to the screen; his pupils shift the same way ([BearPanLookX]), in
 * every beat and the ending, since the paper puppet's own face is otherwise symmetric front-on. */
private const val BearFacingTiltDeg = 8f
private const val BearFacingTurnDeg = 20f
private const val BearPanLookX = 6f

/** How far [BearFacingTurnDeg]'s perspective turn reads before it starts to look flattened or
 * stretched instead of rotated: a bigger camera distance keeps the puppet's own paper cut-outs
 * looking flat-but-turned rather than warped. */
private const val BearTurnCameraDistance = 12f

/**
 * Bear, on a simple paper stool beside the counter's own left end (its left end starts just past
 * him; see [KitchenCounterFront]), turned toward the pan (K2e/K2f). [leanAmount] is the ending's
 * own (Ruby, K2c/K2e/K2g): 0 to 1, how far into his bite-lean Bear currently is, cheering (mouth
 * open for the bite) instead of just standing happy while it's above zero.
 *
 * K2j: Bear's resting graphicsLayer below keeps only his constant facing tilt/turn (never the
 * bite lean itself: his stool-seated lower body — legs, bottom, belly, the stool under him —
 * never moves at all, resting or leaning). The bite lean itself is [Critter]'s own `lean`/
 * `leanForward` (K2j), which rotates and shifts only his head+arms, about his neck: K2i rotated
 * and shifted the *whole* Critter about a bottom-centre pivot instead, which is how his whole
 * body (not just his head) ended up swinging past the counter and off the stool in real
 * screenshots, even though a unit test of that same rotation's math passed. [KitchenLayout.bearLean]
 * works out how far his head can lean before it would pass the counter's own left edge, the one
 * thing left to cap now that his body itself never moves. [onBiteRects], if given, reports a
 * formatted KITCHEN bite log line once his head, his own on-screen box ("seat"), the stool and
 * the counter's left edge are all known at full lean (VoiceStory.kt decides whether to print it).
 *
 * Bear's own height here used to be handed to [Critter] unconditionally at 85%: in a lane
 * narrower than Critter's own 100-wide/140-tall art ratio needs for that height (K2e's portrait
 * ending), [Modifier.fillMaxHeight] and the aspect ratio inside [Critter] fight over the lane's
 * width, and [Critter] is measured taller than its own art can fill at that width — its puppet
 * only draws the top slice of that extra-tall canvas, leaving empty space below his feet and
 * reading as Bear floating above the stool (K2g). K8: this fitted box (capped by the lane's width,
 * not just its height) is now [KitchenLayout.bearFittedBox] (shared with the tests, see its own
 * doc), not re-derived here, so his measured box and his drawn art stay the same size, his feet
 * always land on the box's own bottom edge, right where the stool's seat is, and that same box (in
 * the scene's own px) is what's handed to [KitchenLayout.bearLean].
 *
 * K2k: fitted to a slice of the lane narrower than the lane itself
 * ([KitchenLayout.BEAR_SHIFT_FRACTION]) and pinned to the lane's own left edge (not centred), so
 * he and his stool sit further left, with a real gap before the counter his lean can't eat back
 * up (see [KitchenLayout.BEAR_SHIFT_FRACTION]'s own doc for why: screenshots at full lean still
 * showed his head about 25px past the counter on an iPad-size stage). [onHeadBounds]'s real
 * measured position still gets a runtime check of its own below (`runtimeLeanScale`): his lean
 * backs off and remeasures if his head crosses the counter's real measured left edge regardless,
 * since that drift is between the modelled head circle and Critter's real drawn art, not
 * something either box's own numbers alone can promise away.
 */
@Composable
private fun BoxWithConstraintsScope.KitchenBear(
    landscape: Boolean,
    leanAmount: Float = 0f,
    onBiteRects: ((String) -> Unit)? = null,
    /** Bruno's Birthday Cake: a silly little flour puff on his nose. */
    nosePuff: Boolean = false,
) {
    val w = maxWidth.value
    val h = maxHeight.value
    val bear = KitchenLayout.bearBox(landscape)
    // K8: his real drawn box is now KitchenLayout's own shared `bearFittedBox` (the fit, the
    // K2k left-shift and the left-pin all live there now, so `KitchenLayoutTest`'s own bite-lean
    // checks and this draw can never quietly drift apart again) -- see its own doc for why this
    // is a slice of the lane (`bear`) above, not the lane itself.
    val fitted = KitchenLayout.bearFittedBox(w, h, landscape)
    val laneLeft = fitted.l
    val bearWidth = fitted.r - fitted.l
    val bearHeight = fitted.b - fitted.t
    val seatY = fitted.b
    val floorY = h * KitchenLayout.BEAR_FLOOR
    val bearBox = fitted
    val counterLeftX = w * bear.r
    val lean = KitchenLayout.bearLean(bearBox, counterLeftX)
    // K2j's own measurement log: real on-screen boxes (device px), not a second model of them,
    // collected once leanAmount reaches its held maximum (see KitchenEnding's own animateTo(1f)
    // then hold, VoiceStory.kt) and reported together once every piece is in (see the
    // LaunchedEffect below).
    val wantRects = onBiteRects != null && leanAmount >= 1f
    var seatRect by remember { mutableStateOf<Rect?>(null) }
    var stoolRect by remember { mutableStateOf<Rect?>(null) }
    var localHeadRect by remember { mutableStateOf<Rect?>(null) }
    var critterOrigin by remember { mutableStateOf<Offset?>(null) }
    var counterLeftPx by remember { mutableStateOf<Float?>(null) }
    // K2k's own runtime safety net, on top of the static shift above: if his real measured head
    // still ends up past the counter's real measured left edge at full lean, back the lean off a
    // little and remeasure (the LaunchedEffect below re-fires on its own since this is one of its
    // keys), rather than trusting the model alone. Normal sizes never need this.
    var runtimeLeanScale by remember { mutableStateOf(1f) }
    if (wantRects) {
        // A zero-size marker at the counter's own left edge (same dp-value coordinate space as
        // [counterLeftX]), measured the same way as everything else here (`positionInWindow`),
        // so the final log line never mixes dp-value numbers with device px (which would be
        // wrong whenever density != 1).
        Box(Modifier.offset(x = counterLeftX.dp, y = (h * bear.t).dp).onGloballyPositioned { c -> counterLeftPx = c.positionInWindow().x })
    }
    // K4: a tall stool, its own box from Bear's seat down to the real floor (KitchenLayout.BEAR_FLOOR),
    // separate from his body box below -- so his seat reads at counter height while his stool's
    // legs still reach the ground, instead of the two being the same point (K2e to K3's own
    // low-stool look, where his seat sat far below the counter).
    // K4b: its top starts a few px ABOVE seatY (KitchenLayout.stoolTop), not at seatY itself, so
    // Bear's own bottom (drawn below, at seatY, and on top of this Canvas in draw order) always
    // overlaps the stool's own drawn seat by that much instead of merely touching it (a real
    // screenshot showed a hairline gap between the two that read as him floating).
    val stoolTopY = h * KitchenLayout.stoolTop(landscape)
    val LocalKitchenCharZoomValue = LocalKitchenCharZoom.current
    Box(
        Modifier.offset(x = laneLeft.dp, y = stoolTopY.dp).size(bearWidth.dp, (floorY - stoolTopY).dp)
            .graphicsLayer { val z = LocalKitchenCharZoomValue; scaleX = z; transformOrigin = TransformOrigin(0.5f, 1f) },
        // K6: Timothy's screenshot showed the stool's own seat sitting well left of Bear's own
        // body -- this canvas used to default to `Alignment.TopStart` (a plain `Box`'s own
        // default), pinning it to this box's LEFT edge instead of centring it the way Bear's own
        // puppet below fills the whole box; `Alignment.TopCenter` keeps
        // [KitchenLayout.stoolSeatCenterXFraction]'s own promise (always 0.5, Bear's own centre)
        // true for any width.
        contentAlignment = Alignment.TopCenter,
    ) {
        Canvas(
            Modifier.fillMaxWidth(KitchenLayout.STOOL_CANVAS_WIDTH_FRACTION).fillMaxHeight()
                .let { m -> if (!wantRects) m else m.onGloballyPositioned { c -> stoolRect = c.windowRect() } },
        ) { paperStool() }
    }
    val charZoom = LocalKitchenCharZoom.current
    Box(Modifier.offset(x = laneLeft.dp, y = (seatY - bearHeight).dp).size(bearWidth.dp, bearHeight.dp)
        .graphicsLayer { scaleX = charZoom; scaleY = charZoom; transformOrigin = TransformOrigin(0.5f, 1f) }) {
        Critter(
            Species.BEAR,
            Modifier.fillMaxSize()
                .graphicsLayer {
                    // Bear's constant "turned toward the pan" stance (K2e/K2f) only: the bite
                    // lean itself is Critter's own `lean`/`leanForward` below, which moves only
                    // his head+arms, never this whole-puppet layer (K2i's bug).
                    rotationZ = BearFacingTiltDeg
                    rotationY = BearFacingTurnDeg
                    cameraDistance = BearTurnCameraDistance * density
                    transformOrigin = TransformOrigin(0.5f, 1f)
                }
                .let { m -> if (!wantRects) m else m.onGloballyPositioned { c -> critterOrigin = c.positionInWindow(); seatRect = c.windowRect() } },
            mood = if (leanAmount > 0.1f) Mood.CHEER else Mood.HAPPY,
            animate = false, lookX = BearPanLookX,
            lean = lean.angleDeg * leanAmount * runtimeLeanScale,
            leanForward = lean.forwardUnits * leanAmount * runtimeLeanScale,
            onHeadBounds = if (!wantRects) null else { r -> localHeadRect = r },
        )
        if (nosePuff) Canvas(Modifier.fillMaxSize()) {
            val nx = size.width * BearNosePuffX
            val ny = size.height * BearNosePuffY
            val r = size.width * 0.055f
            listOf(Offset(0f, 0f) to 1f, Offset(-0.9f, -0.5f) to 0.7f, Offset(0.9f, -0.6f) to 0.75f, Offset(0.2f, -1.1f) to 0.6f, Offset(-0.4f, 0.7f) to 0.5f).forEach { (o, k) ->
                drawCircle(Color.White, r * k, Offset(nx + o.x * r, ny + o.y * r))
                drawCircle(Color(0xFFE0D8C8), r * k, Offset(nx + o.x * r, ny + o.y * r), style = Stroke(1.dp.toPx()))
            }
        }
    }
    if (wantRects) {
        LaunchedEffect(seatRect, stoolRect, localHeadRect, critterOrigin, counterLeftPx, runtimeLeanScale) {
            val seat = seatRect
            val stool = stoolRect
            val headLocal = localHeadRect
            val origin = critterOrigin
            val counterLeft = counterLeftPx
            if (seat != null && stool != null && headLocal != null && origin != null && counterLeft != null) {
                val head = Rect(origin.x + headLocal.left, origin.y + headLocal.top, origin.x + headLocal.right, origin.y + headLocal.bottom)
                if (head.right > counterLeft + 0.5f && runtimeLeanScale > 0.05f) {
                    runtimeLeanScale *= 0.85f
                } else {
                    fun fmt(r: Rect) = "${r.left.roundToInt()},${r.top.roundToInt()},${r.right.roundToInt()},${r.bottom.roundToInt()}"
                    onBiteRects?.invoke("KITCHEN bite bear-head=${fmt(head)} bear-seat=${fmt(seat)} stool=${fmt(stool)} counterLeft=${counterLeft.roundToInt()}")
                }
            }
        }
    }
}

/**
 * A small paper speech-bubble (K3a): a rounded cream shape with a little tail and three dots, the
 * same "someone is talking" shorthand a comic uses, drawn with the shared paper helpers (never a
 * raw `drawRoundRect`/`drawPath`) so it keeps the torn-edge paper look everything else here has.
 * Shown beside Rory for the whole of a kitchen talk turn (see [KitchenRory]'s own `speechBubble`),
 * so a child who can't read the caption still sees that this step is him talking, not a tap.
 */
@Composable
private fun KitchenSpeechBubble(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val bodyH = size.height * 0.74f
        paperRoundRect(Color.White, Offset.Zero, Size(w, bodyH), CornerRadius(w * 0.32f, w * 0.32f))
        val tail = Path().apply {
            moveTo(w * 0.16f, bodyH * 0.9f)
            lineTo(w * 0.06f, size.height)
            lineTo(w * 0.42f, bodyH * 0.9f)
            close()
        }
        paperPath(tail, Color.White)
        val dot = w * 0.09f
        listOf(0.3f, 0.5f, 0.7f).forEach { fx -> paperCircle(PaperStyle.ink, dot, Offset(w * fx, bodyH * 0.46f)) }
    }
}

private fun androidx.compose.ui.layout.LayoutCoordinates.windowRect(): Rect {
    val p = positionInWindow()
    return Rect(p.x, p.y, p.x + size.width, p.y + size.height)
}

/**
 * Rory, standing behind the counter in his chef's hat (Ruby, K2b; K2f draws him behind it, not
 * merely above it): his box (see [KitchenLayout.roryBox]) now reaches down past the counter top
 * line on purpose, since [KitchenCounterFront] is drawn after him and paints over his lower body,
 * the way a real counter hides someone's legs. [talking] follows his mouth while he models a
 * word; [roryVisible] hides him while the big listening Rory takes over (`listenLookGone()` at
 * the call site), so the two Rorys are never both shown. [pointing] and [speechBubble] (K3a) are
 * only ever true alongside [roryVisible] (a talk-type beat's own MODEL/LISTEN phases): a small
 * hand near his mouth for the "Say it out loud!" cue, and a paper speech-bubble beside him for the
 * whole talk turn, so a child who can't read the caption still sees, not just hears, that this is
 * his turn to talk. K3d: [pointing] now poses his own arm (`Critter(pointMouth = true)`, a paper
 * hand raised to his mouth) instead of a separate floating hand icon beside him.
 */
/** test38: phone-landscape fruit salad draws Rory and Bear bigger, scaled about their own
 * grounded line (counter top / seat), so nothing floats. 1f everywhere else. */
val LocalKitchenCharZoom = androidx.compose.runtime.staticCompositionLocalOf { 1f }

/** Rory's head width H, in scene Dp units (maxWidth.value space). */
val LocalKitchenH = androidx.compose.runtime.staticCompositionLocalOf { 0f }

@Composable
private fun BoxWithConstraintsScope.KitchenRory(
    landscape: Boolean,
    talking: Boolean,
    roryVisible: Boolean,
    pointing: Boolean = false,
    speechBubble: Boolean = false,
    /** True while Rory models a word starting with the "f" sound (K-f): his face shows the "f"
     * mouth pose (see `Critter`'s own `fPose`) and his lane zooms in close, scaled from near its
     * own top so his head barely moves while the rest grows down into the counter (which already
     * hides his lower body), keeping his face fully on screen. */
    fPose: Boolean = false,
    /** Bruno's Birthday Cake: leaning in toward the cake (0 to 1). */
    lean: Float = 0f,
    /** test63 / #7: action praise — a short hop, no spoken line. */
    celebrate: Boolean = false,
) {
    val w = maxWidth.value
    val h = maxHeight.value
    val rory = KitchenLayout.roryBox(landscape)
    val laneLeft = w * rory.l
    val laneTop = h * rory.t
    val laneWidth = w * (rory.r - rory.l)
    val laneHeight = h * (rory.b - rory.t)
    val still = LocalReduceMotion.current
    val cheer = remember { Animatable(0f) }
    LaunchedEffect(celebrate) {
        if (!celebrate) { cheer.snapTo(0f); return@LaunchedEffect }
        if (still) { cheer.snapTo(0f); return@LaunchedEffect }
        cheer.snapTo(0f)
        cheer.animateTo(1f, tween(180))
        cheer.animateTo(0f, tween(320))
    }
    val zoom by animateFloatAsState(if (fPose) (if (landscape) FPoseZoomLandscape else FPoseZoom) else 1f, tween(if (still) 0 else 350), label = "fPoseZoom")
    // K7d: zoom about the bottom of his face screen, so the screen grows UP and the body grows
    // down behind the counter (the scene box clips anything below it, so no feet). Landscape has
    // little headroom above him (its top is clipped by the lift), so it zooms less and stays put;
    // portrait has a tall wall above, so it zooms more and lifts the face to ~40% of the scene.
    val fit0 = KitchenLayout.roryFittedBox(w, h, landscape)
    val faceY = fit0.t + (fit0.b - fit0.t) * 0.40f
    val faceX = (fit0.l + fit0.r) / 2f
    val zf = ((zoom - 1f) / (FPoseZoom - 1f)).coerceIn(0f, 1f)
    val liftPx = if (landscape) 0f else (h * 0.40f - faceY) * zf
    val shiftPx = (w * (if (landscape) 0.30f else 0.36f) - faceX).coerceAtLeast(0f) * zf
    val charZoom = LocalKitchenCharZoom.current
    Box(
        Modifier.offset(x = laneLeft.dp, y = laneTop.dp).size(laneWidth.dp, laneHeight.dp)
            .graphicsLayer {
                val hop = 1f + 0.10f * cheer.value
                scaleX = zoom * charZoom * hop
                scaleY = zoom * charZoom * hop
                transformOrigin = if (charZoom > 1f) TransformOrigin(
                    ((faceX - laneLeft) / laneWidth).coerceIn(0f, 1f),
                    ((h * KitchenLayout.counterTop(landscape) - laneTop) / laneHeight).coerceIn(0f, 1f),
                ) else TransformOrigin(
                    ((faceX - laneLeft) / laneWidth).coerceIn(0f, 1f),
                    ((faceY - laneTop) / laneHeight).coerceIn(0f, 1f),
                )
                translationY = (liftPx - cheer.value * laneHeight * 0.06f) * density
                translationX = shiftPx * density + lean * laneWidth * 0.08f * density
                rotationZ = lean * 7f
            },
    ) {
        if (roryVisible) {
            // K4b: fitted to his lane's own width (KitchenLayout.roryFittedBox), not drawn with
            // Modifier.fillMaxHeight(): in a lane narrower than his art needs for the lane's
            // nominal height (portrait's tall, narrow lane especially), fillMaxHeight() plus
            // Critter's own aspectRatio modifier measured him shorter than the lane and left him
            // top-anchored there, his real feet well short of the counter top line -- a real
            // portrait screenshot (768x1024) showed his whole body standing above the counter
            // instead of behind it. [KitchenLayout.roryFittedBox] anchors his feet to the counter
            // top line directly, by his own fitted height, so he always emerges from behind it by
            // the same proportion however much the lane narrows him.
            // K-fruit8: on a short phone in landscape the scene's top (~liftTop) is lifted off
            // and clipped, which cut off his chef hat and head; shrink him (feet still behind the
            // counter at the same line) so his hat and antenna stay below that visible top.
            val fitted = KitchenLayout.roryFittedBox(w, h, landscape).let { f ->
                val visTop = if (landscape) (h * 0.18f).coerceAtLeast(128f) + 6f else 0f
                // the toque and antenna rise ~12% of his height above the canvas top
                val need = visTop + (f.b - f.t) * 0.12f
                if (!landscape || f.t >= need) f else {
                    val newH = ((f.b - need) / 0.88f).coerceAtLeast((f.b - f.t) * 0.72f)
                    val k = newH / (f.b - f.t)
                    val cx = (f.l + f.r) / 2f
                    val hw = (f.r - f.l) * k / 2f
                    KitchenLayout.Rect(cx - hw, f.b - newH, cx + hw, f.b)
                }
            }
            Critter(
                Species.ROBOT,
                // K7e: the fitted canvas may be wider than the lane in portrait (its transparent
                // padding spills past, see KitchenLayout.roryBodyWidthFraction), so it must not be
                // clamped to the lane's own width (that shrank and floated him).
                Modifier.offset(x = (fitted.l - laneLeft).dp, y = (fitted.t - laneTop).dp)
                    .wrapContentSize(Alignment.TopStart, unbounded = true)
                    .requiredSize((fitted.r - fitted.l).dp, (fitted.b - fitted.t).dp),
                Color(0xFFFFCC80),
                outfit = Outfit(hat = ChefHat), mood = Mood.HAPPY, talking = talking, pointMouth = pointing,
                fPose = fPose,
            )
            if (speechBubble && !fPose) {
                val bubbleW = (fitted.r - fitted.l) * 0.38f
                val bubbleH = bubbleW / 1.1f
                val bubbleX = (fitted.r - laneLeft - bubbleW * 0.30f).coerceAtMost(laneWidth - bubbleW * 0.15f)
                val liftTop = if (landscape) (h * 0.18f).coerceAtLeast(128f) else 0f
                val visibleTop = maxOf(fitted.t, liftTop + 8f)
                val bubbleY = (visibleTop - laneTop + (fitted.b - fitted.t) * 0.06f)
                KitchenSpeechBubble(
                    Modifier.offset(x = bubbleX.dp, y = bubbleY.dp).requiredSize(bubbleW.dp, bubbleH.dp),
                )
            }
        }
    }
}

/**
 * The paper art for each prop. [f] (read while drawing) lets a prop show its own paper motion as
 * the move goes: the sail bellies out, the balloon fills, the bubble's layers burst apart, the
 * leaves flip to their darker side, Owl wakes up. [emoji] shows his own word instead.
 */
@Composable
private fun PropArt(
    prop: Prop, f: () -> Float, emoji: String?, beat: VoiceBeat, butterCut: Boolean = false,
    fruitSliced: Boolean = false, fruitInBowl: Boolean = false, fruitBerriesIn: Int = 0,
    strawberryIn: Boolean = false, grapeIn: Boolean = false, fruitStirring: Boolean = false,
) {
    val berriesInBatter = beat.backdrop == Backdrop.KITCHEN && com.zeronolidge.speechapp.logic.VoiceStories.kitchen.beats.let { b ->
        val berryBeat = b.indexOfFirst { it.prop == Prop.BERRIES }
        berryBeat >= 0 && b.indexOf(beat) > berryBeat
    }
    if (emoji != null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(emoji, fontSize = 44.sp) }
        return
    }
    val moving = prop == beat.prop
    when (prop) {
        Prop.BOAT -> Box(Modifier.fillMaxSize()) {
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawLine(Color(0xFF5D4037), Offset(w * 0.55f, h * 0.12f), Offset(w * 0.55f, h * 0.72f), 4.dp.toPx())
                val sail = Path().apply {
                    moveTo(w * 0.57f, h * 0.14f)
                    quadraticTo(w * 0.8f, h * 0.38f, w * 0.9f, h * 0.68f)
                    lineTo(w * 0.57f, h * 0.68f)
                    close()
                }
                paperPath(sail, Color(0xFFFFF8E1))
                val hull = Path().apply {
                    moveTo(w * 0.05f, h * 0.7f)
                    lineTo(w * 0.95f, h * 0.7f)
                    lineTo(w * 0.8f, h * 0.92f)
                    lineTo(w * 0.2f, h * 0.92f)
                    close()
                }
                paperPath(hull, Color(0xFF26A69A))
            }
            val sleepy = beat.light == Light.DUSK
            // Pip sits in the boat: feet on the deck (the hull's top edge), left of the mast.
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val bw = maxWidth
                val bh = maxHeight
                Critter(
                    Species.PUPPY,
                    Modifier.offset(x = bw * 0.16f, y = bh * 0.34f).size(bw * 0.34f, bh * 0.4f),
                    mood = if (sleepy) Mood.SLEEP else Mood.HAPPY,
                )
            }
        }
        Prop.SAIL -> Box(Modifier.fillMaxSize()) {
            // The whole boat, with Pip in it (a sail on its own looked odd): the sail is droopy,
            // then fills and bellies out with his breath, and a wake streams out behind.
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val fl = if (moving) f() else 1f
                drawLine(Color(0xFF5D4037), Offset(w * 0.55f, h * 0.06f), Offset(w * 0.55f, h * 0.72f), 5.dp.toPx())
                val tipX = w * (0.6f + 0.33f * fl)
                val tipY = h * (0.68f - 0.04f * (1f - fl))
                val belly = 0.16f * fl
                val sail = Path().apply {
                    moveTo(w * 0.57f, h * 0.08f)
                    quadraticTo(w * (0.6f + 0.3f * fl + belly), h * (0.36f - belly * 0.4f), tipX, tipY)
                    lineTo(w * 0.57f, h * 0.68f)
                    close()
                }
                paperPath(sail, Color(0xFFFFF8E1))
                // The wake: white streaks behind the boat, longer as it speeds up.
                if (fl > 0.05f) repeat(3) { i ->
                    val y = h * (0.8f + i * 0.05f)
                    drawLine(Color.White.copy(alpha = 0.75f), Offset(w * (0.12f - 0.1f * fl * (1 + i % 2)), y), Offset(w * 0.12f, y), 3.dp.toPx())
                }
                val hull = Path().apply {
                    moveTo(w * 0.05f, h * 0.7f)
                    lineTo(w * 0.95f, h * 0.7f)
                    lineTo(w * 0.8f, h * 0.92f)
                    lineTo(w * 0.2f, h * 0.92f)
                    close()
                }
                paperPath(hull, Color(0xFF26A69A))
            }
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val bw = maxWidth
                val bh = maxHeight
                Critter(
                    Species.PUPPY,
                    Modifier.offset(x = bw * 0.16f, y = bh * 0.34f).size(bw * 0.34f, bh * 0.4f),
                    mood = Mood.HAPPY,
                )
            }
        }
        // Rory's Kitchen's "pop the bubbles" beat (K4): the generic open-air bubble below (pale
        // blue paper rings bursting apart) was built for the River story's own floating bubble,
        // not a pancake on a pan -- on Rory's Kitchen's counter it read as a pale plate, not
        // bubbles cooking. [KitchenPancakeBubbles] draws the real picture instead: the same dark
        // pan and golden pancake as [Prop.PAN]/[Prop.PANCAKE] (so this beat's "still" pan, already
        // drawn underneath, is never seen as a mismatched second pan), with a few bubbles that pop
        // on his voice.
        Prop.BUBBLE -> if (beat.backdrop == Backdrop.KITCHEN) {
            KitchenPancakeBubbles(moving, beat, f)
        } else Canvas(Modifier.fillMaxSize()) {
            // Three paper layers: whole, then bursting apart, each flying its own way.
            val burst = if (moving && beat.move == Move.POP) ((f() - 0.55f) / 0.45f).coerceIn(0f, 1f) else 0f
            val swell = if (moving && beat.move == Move.POP) 1f + 0.18f * (f() / 0.55f).coerceIn(0f, 1f) else 1f
            val r0 = size.minDimension / 2 * 0.8f * swell
            listOf(Color(0xFFE1F5FE), Color(0xFFB3E5FC), Color.White).forEachIndexed { i, c ->
                val a = i * 2.1f + 0.4f
                val d = size.minDimension * 0.5f * burst * (1f + 0.3f * i)
                val r = r0 * (1f - 0.22f * i) * (1f - 0.4f * burst)
                val at = center + Offset(cos(a) * d, sin(a) * d)
                if (burst < 0.98f) {
                    paperCircle(c.copy(alpha = (0.75f - 0.15f * i) * (1f - burst)), r, at)
                    drawCircle(Color.White.copy(alpha = 1f - burst), r, at, style = Stroke(3.dp.toPx()))
                }
            }
        }
        Prop.DUCK -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("🦆", fontSize = 40.sp) }
        Prop.BIRD -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("🐦", fontSize = 40.sp) }
        Prop.CUPCAKE -> CupcakeArt(f)
        Prop.BERRIES -> if (beat.backdrop == Backdrop.KITCHEN) {
            // Rory's Kitchen: blueberries tumbling in, not cherries (Ruby, K2a; the owl story's
            // berries, Backdrop.FOREST, keep their cherry look below). K5: the lowest berry's own
            // centre+radius are KitchenLayout's shared constants (summing to 1f, its own bottom
            // on the box's bottom edge) -- a real screenshot showed the whole pile floating well
            // short of the counter; the other two keep their original offset from this one.
            Canvas(Modifier.fillMaxSize()) {
                val r = size.minDimension * KitchenLayout.BERRIES_RADIUS_FRACTION
                val lowest = KitchenLayout.BERRIES_LOWEST_CENTER_Y
                listOf(Offset(0.32f, lowest - 0.12f), Offset(0.58f, lowest - 0.26f), Offset(0.68f, lowest)).forEach { spot ->
                    paperBlueberry(Offset(size.width * spot.x, size.height * spot.y), r)
                }
            }
        } else {
            // test57: the owl story's berries grow on a paper bush standing on the ground, each
            // cherry pair hanging from its stem (they used to be two 🍒 floating in mid-air). His
            // "more" shakes three pairs loose: they drop straight down (falling faster and faster)
            // and come to rest on the ground at the bush's foot, rolling a little toward Owl.
            Canvas(Modifier.fillMaxSize()) {
                val s = size.width
                val ground = s * BERRY_BUSH_BASE
                val dark = Color(0xFF2F6B35)
                val mid = Color(0xFF3F8A42)
                paperCircle(dark, s * 0.24f, Offset(s * 0.27f, s * 0.7f))
                paperCircle(dark, s * 0.24f, Offset(s * 0.73f, s * 0.7f))
                paperCircle(mid, s * 0.3f, Offset(s * 0.5f, s * 0.62f))
                paperCircle(androidx.compose.ui.graphics.lerp(mid, Color.White, 0.2f), s * 0.12f, Offset(s * 0.56f, s * 0.5f))
                val br = s * 0.05f
                val stem = Color(0xFF5D4037)
                val pairs = listOf(Offset(0.3f, 0.6f), Offset(0.5f, 0.46f), Offset(0.7f, 0.58f), Offset(0.42f, 0.74f), Offset(0.62f, 0.76f))
                val p = if (moving) f() else 0f
                pairs.forEachIndexed { i, a ->
                    val top = Offset(s * a.x, s * a.y)
                    val hang = Offset(top.x, top.y + s * 0.09f)
                    // Pairs 0, 2 and 3 fall, one after another; 1 and 4 stay on the bush.
                    val k = listOf(0, -1, 1, 2, -1)[i]
                    val t = if (k < 0) 0f else ((p - k * 0.15f) / 0.55f).coerceIn(0f, 1f)
                    if (t <= 0f) drawLine(stem, top, hang, 1.6.dp.toPx())
                    val restY = ground - br
                    val c = if (t <= 0f) hang else {
                        val fall = (t / 0.7f).coerceAtMost(1f)
                        val roll = ((t - 0.7f) / 0.3f).coerceIn(0f, 1f)
                        Offset(hang.x - s * (0.12f + 0.06f * k) * roll, hang.y + (restY - hang.y) * fall * fall)
                    }
                    if (t > 0f) drawLine(stem, Offset(c.x, c.y - br * 1.8f), Offset(c.x - br * 0.5f, c.y - br * 0.4f), 1.4.dp.toPx())
                    paperCircle(Color(0xFFD32F2F), br, Offset(c.x - br * 0.75f, c.y))
                    paperCircle(Color(0xFFE53935), br, Offset(c.x + br * 0.75f, c.y + br * 0.15f))
                    drawCircle(Color.White.copy(alpha = 0.6f), br * 0.25f, Offset(c.x - br * 1.0f, c.y - br * 0.35f))
                }
            }
        }
        Prop.SUN -> Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension * 0.32f
            for (k in 0 until 8) {
                val a = k * PI.toFloat() / 4f
                drawLine(Color(0xFFFFCA28), center + Offset(cos(a) * r * 1.2f, sin(a) * r * 1.2f), center + Offset(cos(a) * r * 1.55f, sin(a) * r * 1.55f), 5.dp.toPx())
            }
            paperCircle(Color(0xFFFFD54F), r, center)
        }
        Prop.MOON -> Canvas(Modifier.fillMaxSize()) { paperCircle(Color(0xFFFFF9C4), size.minDimension * 0.4f, center) }
        Prop.OWL, Prop.SLEEPY_OWL -> {
            // A sleepy owl wakes once his voice has moved it halfway.
            val asleep = prop == Prop.SLEEPY_OWL && !(moving && f() > 0.5f)
            Critter(Species.OWL, Modifier.fillMaxSize(), mood = if (asleep) Mood.SLEEP else Mood.HAPPY)
        }
        Prop.LEAVES -> BoxWithConstraints(Modifier.fillMaxSize()) {
            listOf(0.2f, 0.5f, 0.8f).forEachIndexed { i, x ->
                // Lying down on the ground (turned on their sides, test56); his "sss" tumbles them (a half
                // turn, so they land lying down again) off the path onto the grass beside it.
                val lying = listOf(-78f, 84f, -70f)[i]
                Item(maxWidth * 0.32f, { x }, { 0.55f + 0.1f * (i % 2) }, rotation = { lying + (if (moving) f() else 0f) * 180f * (if (i == 0) -1f else 1f) }) {
                    // A paper leaf that flips over to its darker side as it blows away.
                    Canvas(Modifier.fillMaxSize().graphicsLayer { scaleX = cos(PI.toFloat() * (if (moving) f() else 0f)) }) {
                        val flipped = moving && f() > 0.5f
                        val leaf = Path().apply {
                            moveTo(size.width * 0.5f, size.height * 0.05f)
                            quadraticTo(size.width * 0.98f, size.height * 0.45f, size.width * 0.5f, size.height * 0.95f)
                            quadraticTo(size.width * 0.02f, size.height * 0.45f, size.width * 0.5f, size.height * 0.05f)
                            close()
                        }
                        paperPath(leaf, if (flipped) Color(0xFF8D4E1C) else Color(0xFFE59A3C))
                        drawLine(Color(0xFF6D3A12), Offset(size.width * 0.5f, size.height * 0.1f), Offset(size.width * 0.5f, size.height * 0.92f), 2.dp.toPx())
                    }
                }
            }
        }
        Prop.BALLOON -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            // The balloon fills with his "blow"; Bear rides in the basket below.
            val fill = { if (moving && beat.move == Move.GROW) f() else 1f }
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val r = w * (0.08f + 0.24f * fill())
                val c = Offset(w / 2, h * 0.62f - r)
                drawLine(Color(0xFF6D4C41), Offset(c.x - r * 0.5f, c.y + r * 0.8f), Offset(w * 0.4f, h * 0.72f), 2.dp.toPx())
                drawLine(Color(0xFF6D4C41), Offset(c.x + r * 0.5f, c.y + r * 0.8f), Offset(w * 0.6f, h * 0.72f), 2.dp.toPx())
                paperCircle(Color(0xFFAB47BC), r, c)
                paperOval(Color(0xFFFFD54F), Offset(c.x - r * 0.25f, c.y - r), Size(r * 0.5f, r * 2f))
            }
            Box(Modifier.fillMaxWidth(0.42f).fillMaxHeight(0.36f), contentAlignment = Alignment.BottomCenter) {
                Critter(Species.BEAR, Modifier.fillMaxWidth(0.85f).fillMaxHeight(0.95f), mood = if (beat.light == Light.DUSK) Mood.SLEEP else Mood.HAPPY)
                Canvas(Modifier.fillMaxWidth().fillMaxHeight(0.28f)) {
                    paperRect(Color(0xFF8D6E63), Offset(size.width * 0.12f, 0f), Size(size.width * 0.76f, size.height))
                }
            }
        }
        // The puzzle's picked colour (see VoiceBeat.gapColor): his colour talk turn slides it
        // into place flat (Move.SLIDE); it only inflates once he says "pop" himself, in the
        // second talk turn (Move.GROW) - never before.
        Prop.GAP_BALLOON -> {
            val inflate = when {
                !moving -> 1f
                beat.move == Move.GROW -> 0.4f + 0.6f * f()
                else -> 0.4f
            }
            Canvas(Modifier.fillMaxSize().graphicsLayer { scaleX = inflate; scaleY = inflate }) {
                paperBalloon(balloonColor(beat.gapColor ?: "blue"))
            }
        }
        // Rory's Kitchen: a mixing bowl, side view (a wide rim over a rounded body). K5: the rim
        // and control points are KitchenLayout's own shared constants, not bare literals, so the
        // bowl's own lowest drawn point ([KitchenLayout.symmetricQuadApexY]) stays exactly on the
        // box's bottom edge (1f) -- a real screenshot showed it floating well short of the
        // counter, 38% of the box's own height empty below it.
        Prop.BOWL -> Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val body = Path().apply {
                moveTo(w * 0.1f, h * KitchenLayout.BOWL_RIM_Y)
                quadraticTo(w * 0.5f, h * KitchenLayout.BOWL_OUTER_CONTROL_Y, w * 0.9f, h * KitchenLayout.BOWL_RIM_Y)
                quadraticTo(w * 0.5f, h * KitchenLayout.BOWL_INNER_CONTROL_Y, w * 0.1f, h * KitchenLayout.BOWL_RIM_Y)
                close()
            }
            paperPath(body, Color(0xFFFFF3E0))
            drawPath(body, Color(0xFFC8B6A6), style = Stroke(2.dp.toPx()))
            paperOval(
                Color(0xFFFFFDF7),
                Offset(w * 0.06f, h * KitchenLayout.BOWL_INNER_RIM_TOP),
                Size(w * 0.88f, h * KitchenLayout.BOWL_INNER_RIM_HEIGHT),
            )
            drawOval(
                Color(0xFFD7CCC8),
                Offset(w * 0.06f, h * KitchenLayout.BOWL_INNER_RIM_TOP),
                Size(w * 0.88f, h * KitchenLayout.BOWL_INNER_RIM_HEIGHT),
                style = Stroke(1.5.dp.toPx()),
            )
            // test63: the milk level rises with the pour and stays once the carton returns.
            if (beat.prop == Prop.MILK && beat.still == Prop.BOWL) {
                val fill = f().coerceIn(0f, 1f)
                if (fill > 0.02f) {
                    val top = KitchenLayout.BOWL_INNER_RIM_TOP + KitchenLayout.BOWL_INNER_RIM_HEIGHT * (1f - 0.82f * fill)
                    val hgt = KitchenLayout.BOWL_INNER_RIM_TOP + KitchenLayout.BOWL_INNER_RIM_HEIGHT - top
                    val inset = 0.10f * (1f - fill)
                    paperOval(Color(0xFFD9ECFA), Offset(w * (0.10f + inset), h * top), Size(w * (0.80f - 2f * inset), h * hgt))
                    drawOval(Color(0xFFB8D4EA).copy(alpha = 0.55f), Offset(w * (0.10f + inset), h * top), Size(w * (0.80f - 2f * inset), h * hgt), style = Stroke(1.2.dp.toPx()))
                }
            }
        }
        // K3b: a classic gable-top milk carton, not a plain jug (which read as a grey blob on a
        // real iPad) -- a white body, a blue label band with a milk-drop mark, a blue-ridged
        // gable top and a thin grey outline, so it reads as milk at a glance. K7: while it pours
        // (its own beat's move, Move.SINK, into the bowl) it tilts over from the side, and a
        // white stream arcs toward the bowl's own station, which sits just to its left.
        Prop.MILK -> {
            // Tilt is applied on the Item (around the spout pivot) so the rotated carton
            // is not clipped to the upright box and the stream can start at the visible tip.
            BoxWithConstraints(Modifier.fillMaxSize()) {
                Canvas(Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val bodyLeft = w * 0.26f
                    val bodyRight = w * 0.74f
                    // K5: shifted down 8% so the carton's own drawn bottom
                    // ([KitchenLayout.MILK_ART_BOTTOM]) lands exactly on the box's bottom edge,
                    // not floating short of the counter.
                    val gableTop = h * 0.14f
                    val shoulder = h * 0.36f
                    val bottom = h * KitchenLayout.MILK_ART_BOTTOM
                    val ridgeX = w * 0.5f
                    val carton = Path().apply {
                        moveTo(bodyLeft, bottom)
                        lineTo(bodyLeft, shoulder)
                        lineTo(ridgeX, gableTop)
                        lineTo(bodyRight, shoulder)
                        lineTo(bodyRight, bottom)
                        close()
                    }
                    paperPath(carton, Color(0xFFFFFFFF))
                    // The gable's own fold lines and a thin grey outline, so the white body still
                    // reads against a pale wall instead of melting into it.
                    drawPath(carton, Color(0xFF9E9E9E), style = Stroke(1.5.dp.toPx()))
                    drawLine(Color(0xFFBDBDBD), Offset(bodyLeft, shoulder), Offset(bodyRight, shoulder), 1.5.dp.toPx())
                    drawLine(Color(0xFFBDBDBD), Offset(ridgeX, gableTop), Offset(ridgeX, shoulder), 1.dp.toPx())
                    // A blue label band around the middle, with a small white milk drop (a
                    // cow-spot would read the same at this size) so it's unmistakably milk, not
                    // juice or water.
                    val labelTop = h * 0.50f
                    val labelBottom = h * 0.76f
                    paperRect(Color(0xFF2E7BD6), Offset(bodyLeft, labelTop), Size(bodyRight - bodyLeft, labelBottom - labelTop))
                    val dropR = (labelBottom - labelTop) * 0.22f
                    val dropTop = labelTop + (labelBottom - labelTop) * 0.22f
                    val drop = Path().apply {
                        moveTo(ridgeX, dropTop)
                        quadraticTo(ridgeX + dropR, dropTop + dropR * 1.3f, ridgeX, dropTop + dropR * 2.1f)
                        quadraticTo(ridgeX - dropR, dropTop + dropR * 1.3f, ridgeX, dropTop)
                        close()
                    }
                    paperPath(drop, Color(0xFFFFFFFF))
                }
                // Invisible 1px marker at the gable peak, so the scene-space stream can start
                // exactly at the visible spout after the Item rotates around the pour pivot.
                val spoutX = maxWidth * KitchenPour.MILK_SPOUT_LX
                val spoutY = maxHeight * KitchenPour.MILK_SPOUT_LY
                Box(
                    Modifier
                        .offset(spoutX, spoutY)
                        .size(1.dp)
                        .onGloballyPositioned { c ->
                            milkSpoutInWindow.value = c.positionInWindow()
                        },
                )
            }
        }
        // The bowl, now with pale batter inside (reuses the grounded bowl shape).
        Prop.BATTER -> {
            val kitchenHDp = LocalKitchenH.current
            Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val body = Path().apply {
                moveTo(w * 0.1f, h * KitchenLayout.BOWL_RIM_Y)
                quadraticTo(w * 0.5f, h * KitchenLayout.BOWL_OUTER_CONTROL_Y, w * 0.9f, h * KitchenLayout.BOWL_RIM_Y)
                quadraticTo(w * 0.5f, h * KitchenLayout.BOWL_INNER_CONTROL_Y, w * 0.1f, h * KitchenLayout.BOWL_RIM_Y)
                close()
            }
            paperPath(body, Color(0xFFFFF3E0))
            drawPath(body, Color(0xFFC8B6A6), style = Stroke(2.dp.toPx()))
            val batterLeft = if (beat.prop == Prop.BATTER && beat.move == Move.SINK && beat.still == Prop.PAN) (1f - f()).coerceIn(0f, 1f) else 1f
            if (batterLeft > 0.04f) {
                val inset = 0.10f * (1f - batterLeft)
                val top = KitchenLayout.BOWL_INNER_RIM_TOP + KitchenLayout.BOWL_INNER_RIM_HEIGHT * (1f - 0.82f * batterLeft)
                val hgt = KitchenLayout.BOWL_INNER_RIM_TOP + KitchenLayout.BOWL_INNER_RIM_HEIGHT - top
                paperOval(
                    Color(0xFFFFE082),
                    Offset(w * (0.06f + inset), h * top),
                    Size(w * (0.88f - 2f * inset), h * hgt),
                )
            }
            drawOval(
                Color(0xFFD7CCC8),
                Offset(w * 0.06f, h * KitchenLayout.BOWL_INNER_RIM_TOP),
                Size(w * 0.88f, h * KitchenLayout.BOWL_INNER_RIM_HEIGHT),
                style = Stroke(1.5.dp.toPx()),
            )
            // K7e: once the berries beat is done, its three berries stay IN the batter (Timothy's
            // "berries inside the bowl"; the "How many berries?" ask needs them countable).
            if (berriesInBatter && batterLeft > 0.2f) {
                val berryY = KitchenLayout.BOWL_INNER_RIM_TOP + KitchenLayout.BOWL_INNER_RIM_HEIGHT * 0.45f
                val berryR = if (kitchenHDp > 0f) kitchenHDp.dp.toPx() * KitchenLayout.BERRY_IN_BOWL_HEADS / 2f else w * 0.095f
                listOf(0.30f, 0.50f, 0.70f).forEachIndexed { i, x ->
                    paperBlueberry(Offset(w * x, h * (berryY + 0.02f * (i % 2))), berryR)
                }
            }
        }
        }
        // A flat frying pan (side view, no dials or flame): a dark oval with one handle. K5: top
        // offset/height are KitchenLayout's shared constants (summing to 1f) so the pan's own
        // drawn bottom sits exactly on the box's bottom edge -- a real screenshot showed it
        // floating about 15px above the counter during the bubbles beat.
        Prop.PAN -> Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawKitchenPan(w, h)
            if (beat.prop == Prop.BATTER && beat.still == Prop.PAN) {
                val fill = f().coerceIn(0f, 1f)
                if (fill > 0.05f) {
                    val g = kitchenPanGeom(w, h)
                    val inset = 0.08f * (1f - fill)
                    val pl = g.left + g.width * (0.10f + inset)
                    val pw = g.width * (0.80f - 2f * inset)
                    val top = g.top + g.height * (0.18f + 0.10f * (1f - fill))
                    val hh = g.height * (0.62f * fill)
                    paperOval(Color(0xFFFFE082), Offset(pl, top), Size(pw, hh))
                }
            }
        }
        // A golden pancake, two shades for a browned edge. K5: same shared-constant fix as the pan.
        Prop.PANCAKE -> Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawKitchenPancake(
                w * KitchenLayout.PANCAKE_ART_LEFT,
                h * KitchenLayout.PANCAKE_ART_TOP,
                w * KitchenLayout.PANCAKE_ART_WIDTH,
                h * KitchenLayout.PANCAKE_ART_HEIGHT,
            )
            drawPancakeDimples(
                w * KitchenLayout.PANCAKE_ART_LEFT,
                h * KitchenLayout.PANCAKE_ART_TOP,
                w * KitchenLayout.PANCAKE_ART_WIDTH,
                h * KitchenLayout.PANCAKE_ART_HEIGHT,
            )
        }
        // Soft paper steam wisps, rising.
        Prop.STEAM -> Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            listOf(0.3f, 0.5f, 0.7f).forEachIndexed { i, x ->
                val wisp = Path().apply {
                    moveTo(w * x, h * 0.92f)
                    quadraticTo(w * (x - 0.1f), h * 0.6f, w * x, h * 0.4f)
                    quadraticTo(w * (x + 0.1f), h * 0.2f, w * x, h * 0.04f)
                }
                drawPath(wisp, Color.White.copy(alpha = 0.55f - i * 0.1f), style = Stroke(4.dp.toPx()))
            }
        }
        // test63 / #6: one stick, end quarter shaded; after the cut the quarter slides right
        // and loses its blue tint, the other three quarters stay put.
        Prop.BUTTER -> {
            val sep by animateFloatAsState(if (butterCut) 1f else 0f, tween(450), label = "butterSep")
            Canvas(Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                // Rectangular white/blue ceramic butter dish grounded at 1.0f (BUTTER_PLATE_TOP + BUTTER_PLATE_HEIGHT == 1f)
                val dishTop = h * KitchenLayout.BUTTER_PLATE_TOP
                val dishH = h * KitchenLayout.BUTTER_PLATE_HEIGHT
                paperRoundRect(Color(0xFFFAFAFA), Offset(w * 0.04f, dishTop), Size(w * 0.92f, dishH), CornerRadius(w * 0.04f))
                drawRoundRect(Color(0xFF90CAF9), Offset(w * 0.04f, dishTop), Size(w * 0.92f, dishH), CornerRadius(w * 0.04f), style = Stroke(2.5.dp.toPx()))
                drawRoundRect(Color(0xFFBBDEFB), Offset(w * 0.09f, dishTop + dishH * 0.18f), Size(w * 0.82f, dishH * 0.64f), CornerRadius(w * 0.025f), style = Stroke(1.5.dp.toPx()))
                // 3D rectangular stick of butter (or two distinct 3D rectangular pats when cut)
                val remainW = w * KitchenButter.remainWidth()
                val quarterW = w * KitchenButter.quarterWidth()
                val blockH = h * KitchenButter.BLOCK_HEIGHT
                val frontTop = h * 0.58f
                val dx = w * 0.05f
                val dy = -h * 0.07f
                val gap = w * KitchenButter.SLIDE * sep
                val leftX = w * KitchenButter.STICK_LEFT // 3/4 stay put
                val rightX = leftX + remainW + gap
                fun drawButterPrism(x0: Float, width: Float, shadeBlue: Boolean) {
                    val topFace = Path().apply {
                        moveTo(x0, frontTop)
                        lineTo(x0 + dx, frontTop + dy)
                        lineTo(x0 + width + dx, frontTop + dy)
                        lineTo(x0 + width, frontTop)
                        close()
                    }
                    val sideFace = Path().apply {
                        moveTo(x0 + width, frontTop)
                        lineTo(x0 + width + dx, frontTop + dy)
                        lineTo(x0 + width + dx, frontTop + blockH + dy)
                        lineTo(x0 + width, frontTop + blockH)
                        close()
                    }
                    paperPath(topFace, Color(0xFFFFF59D))
                    paperPath(sideFace, Color(0xFFFBC02D))
                    paperRect(Color(0xFFFFE066), Offset(x0, frontTop), Size(width, blockH))
                    val stroke = Stroke(1.8.dp.toPx())
                    val outline = Color(0xFF8D6E63)
                    drawPath(topFace, outline, style = stroke)
                    drawPath(sideFace, outline, style = stroke)
                    drawRect(outline, Offset(x0, frontTop), Size(width, blockH), style = stroke)
                    if (shadeBlue) {
                        val blueTop = Path().apply {
                            moveTo(x0, frontTop)
                            lineTo(x0 + dx, frontTop + dy)
                            lineTo(x0 + width + dx, frontTop + dy)
                            lineTo(x0 + width, frontTop)
                            close()
                        }
                        paperPath(blueTop, Color(0xFFE3F2FD))
                        paperRect(Color(0xFFBBDEFB), Offset(x0, frontTop), Size(width, blockH))
                        drawPath(blueTop, Color(0xFF64B5F6), style = stroke)
                        drawRect(Color(0xFF64B5F6), Offset(x0, frontTop), Size(width, blockH), style = stroke)
                    }
                }
                if (sep < 0.02f) {
                    drawButterPrism(leftX, remainW, shadeBlue = false)
                    drawButterPrism(leftX + remainW, quarterW, shadeBlue = true)
                    val outline = Color(0xFF8D6E63)
                    for (t in 1..3) {
                        val tx = leftX + (remainW + quarterW) * (t / 4f)
                        drawLine(outline, Offset(tx, frontTop + blockH * 0.72f), Offset(tx, frontTop + blockH), 1.5.dp.toPx())
                    }
                } else {
                    drawButterPrism(leftX, remainW, shadeBlue = false)
                    drawButterPrism(rightX, quarterW, shadeBlue = false)
                }
            }
        }
        // Rory's Fruit Salad: a banana on a small plate -- whole until the swipe-to-slice step
        // fires, then shown as round slices; fades out as those slices move into the bowl (see
        // Prop.FRUIT_BOWL below), both driven by the same `fruitInBowl` flag so the two always agree.
        Prop.BANANA -> {
            val slicedLook by animateFloatAsState(if (fruitSliced) 1f else 0f, tween(400), label = "bananaSliced")
            val movedOut by animateFloatAsState(if (fruitInBowl) 1f else 0f, tween(500), label = "bananaToBowl")
            Canvas(Modifier.fillMaxSize().graphicsLayer { alpha = 1f - movedOut }) {
                val w = size.width
                val h = size.height
                // K-fruit: the plate's own drawn bottom is flush with the box's bottom (1f), the
                // same rule every other kitchen prop's art follows (BUTTER_PLATE_TOP/HEIGHT,
                // MILK_ART_BOTTOM, PAN_ART_TOP/HEIGHT in KitchenLayout.kt) -- the old 0.80+0.18
                // left it a visible 2% short of the counter, reading as floating just above it.
                val plateTop = h * KitchenLayout.BANANA_PLATE_TOP
                val plateH = h * KitchenLayout.BANANA_PLATE_HEIGHT
                paperOval(Color(0xFFFAFAFA), Offset(w * 0.06f, plateTop), Size(w * 0.88f, plateH))
                drawOval(Color(0xFFD7CCC8), Offset(w * 0.06f, plateTop), Size(w * 0.88f, plateH), style = Stroke(1.5.dp.toPx()))
                if (slicedLook < 0.5f) {
                    // K-fruit11: a real curved banana -- a crescent whose two ends taper and curve
                    // up, convex underside resting on the plate, brown stem (left), dark tip (right).
                    val rest = plateTop + plateH * 0.55f
                    val thick = w * 0.34f
                    val x0 = w * 0.04f
                    val x1 = w * 0.96f
                    val endY = rest - thick * 1.15f
                    val banana = Path().apply {
                        moveTo(x0 + w * 0.04f, endY)
                        // underside: a deep convex curve down to the plate and back up
                        cubicTo(w * 0.16f, rest + thick * 0.15f, w * 0.84f, rest + thick * 0.15f, x1, endY - thick * 0.05f)
                        // tip end, then the inner (top) curve, much shallower so it's fat in the middle
                        quadraticTo(x1 - w * 0.02f, endY + thick * 0.2f, x1 - w * 0.06f, endY + thick * 0.18f)
                        cubicTo(w * 0.74f, rest - thick * 0.55f, w * 0.26f, rest - thick * 0.55f, x0 + w * 0.09f, endY + thick * 0.22f)
                        close()
                    }
                    paperPath(banana, Color(0xFFF4D35E))
                    drawPath(banana, Color(0xFFB8860B), style = Stroke(1.8.dp.toPx()))
                    val stripe = Path().apply {
                        moveTo(w * 0.2f, rest - thick * 0.42f)
                        cubicTo(w * 0.36f, rest - thick * 0.02f, w * 0.64f, rest - thick * 0.02f, w * 0.8f, rest - thick * 0.42f)
                    }
                    drawPath(stripe, Color(0xFFFFF1A8), style = Stroke(thick * 0.12f, cap = StrokeCap.Round))
                    val ridge = Path().apply {
                        moveTo(w * 0.16f, rest - thick * 0.75f)
                        cubicTo(w * 0.34f, rest - thick * 0.2f, w * 0.66f, rest - thick * 0.2f, w * 0.86f, rest - thick * 0.75f)
                    }
                    drawPath(ridge, Color(0xFFD9A93A).copy(alpha = 0.6f), style = Stroke(1.4.dp.toPx(), cap = StrokeCap.Round))
                    // test40: the stem cap grows straight out of the banana's own end (one shape)
                    val stem = Path().apply {
                        moveTo(x0 + w * 0.035f, endY - thick * 0.02f)
                        lineTo(x0 - w * 0.025f, endY - thick * 0.36f)
                        lineTo(x0 + w * 0.012f, endY - thick * 0.46f)
                        lineTo(x0 + w * 0.10f, endY + thick * 0.2f)
                        close()
                    }
                    paperPath(stem, Color(0xFF8A8A3A))
                    drawPath(stem, Color(0xFF5D5A1F), style = Stroke(1.2.dp.toPx()))
                    drawCircle(Color(0xFF5D4037), thick * 0.075f, Offset(x0 - w * 0.008f, endY - thick * 0.42f))
                    drawCircle(Color(0xFF3E2723), thick * 0.08f, Offset(x1 - w * 0.015f, endY + thick * 0.0f))
                    // 4 faint slice marks; the ones he has already cut turn dark
                    val cuts = BananaCuts.intValue
                    listOf(0.30f, 0.43f, 0.57f, 0.70f).forEachIndexed { i, x ->
                        val cut = i < cuts
                        drawLine(
                            if (cut) Color(0xFF7A5A12) else Color(0xFFB8860B).copy(alpha = 0.32f),
                            Offset(w * x, rest - thick * 0.42f), Offset(w * x - w * 0.01f, rest + thick * 0.05f),
                            if (cut) 2.4.dp.toPx() else 1.4.dp.toPx(), cap = StrokeCap.Round,
                            pathEffect = if (cut) null else PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx())),
                        )
                    }
                } else {
                    // K-fruit8: the four (now big) slices are drawn by FruitDragOverlay itself, right
                    // where their own tap targets are, so art and targets can never drift apart.
                    Unit
                }
            }
        }
        // Rory's Fruit Salad: the mixing bowl, same shared art as the ending scene's own.
        Prop.FRUIT_BOWL -> FruitBowlArt(fruitInBowl, strawberryIn, grapeIn, fruitBerriesIn, fruitStirring)
        // Rory's Fruit Salad's own picker: strawberries/grapes draw as a row of tappable items
        // instead (see FruitCountRow, wired above beat.kitchen == KitchenFlow.COUNT), never here.
        Prop.STRAWBERRY, Prop.GRAPE, Prop.ORANGE, Prop.APPLE -> Unit
        // test63 / #7: the punnet is one tap target; as handfuls leave it empties, then fades
        // with a grey check once the bowl has enough (never a green check).
        Prop.BLUEBERRY_BOX -> {
            val done = fruitBerriesIn >= KitchenHandful.MAX_IN_BOWL
            val fade by animateFloatAsState(if (done) 0.38f else 1f, tween(450), label = "boxFade")
            Canvas(Modifier.fillMaxSize().graphicsLayer { alpha = fade }) {
                val w = size.width
                val h = size.height
                val boxTop = h * KitchenLayout.BANANA_PLATE_TOP
                val boxH = h * KitchenLayout.BANANA_PLATE_HEIGHT
                val boxLeft = w * 0.14f
                val boxW = w * 0.72f
                paperRect(Color(0xFFE8D4A0), Offset(boxLeft, boxTop - boxH * 0.55f), Size(boxW, boxH * 1.5f))
                drawRect(Color(0xFFB08D57), Offset(boxLeft, boxTop - boxH * 0.55f), Size(boxW, boxH * 1.5f), style = Stroke(1.5.dp.toPx()))
                for (tick in 1..3) {
                    val x = boxLeft + boxW * (tick / 4f)
                    drawLine(Color(0xFFB08D57).copy(alpha = 0.6f), Offset(x, boxTop - boxH * 0.55f), Offset(x, boxTop + boxH * 0.95f), 1.2.dp.toPx())
                }
                val dots = listOf(0.22f to 0.0f, 0.38f to 0.18f, 0.55f to -0.08f, 0.68f to 0.12f, 0.8f to -0.02f)
                val left = (dots.size - fruitBerriesIn / KitchenHandful.BERRIES_PER).coerceAtLeast(0)
                dots.take(left).forEach { (x, dy) -> paperBlueberry(Offset(boxLeft + boxW * x, boxTop - boxH * (0.15f - dy)), w * 0.045f) }
                if (done) {
                    // Grey check badge, same language as used fruit tiles.
                    val c = Offset(w * 0.5f, h * 0.42f)
                    val r = w * 0.16f
                    drawCircle(Color.White, r, c)
                    drawCircle(Color(0xFF9E9E9E), r * 0.86f, c)
                    val pth = Path().apply {
                        moveTo(c.x - r * 0.42f, c.y)
                        lineTo(c.x - r * 0.10f, c.y + r * 0.36f)
                        lineTo(c.x + r * 0.48f, c.y - r * 0.38f)
                    }
                    drawPath(pth, Color.White, style = Stroke(r * 0.22f, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                }
            }
        }
        Prop.FLOUR_BAG -> FlourBagArt()
        Prop.CAKE_BOWL -> CakeBowlArt()
        Prop.OVEN -> OvenArt()
        Prop.CAKE -> CakeArt(5, lit = CakeScene.lit.value, blown = CakeScene.blown.value)
    }
}

/**
 * Rory's Fruit Salad's own mixing bowl (the same grounded bowl shape as Prop.BOWL/Prop.BATTER),
 * with each picked fruit's own pile added the moment its own tap step finishes (K-fruit picker:
 * never all 4 at once -- he only ever picks 3 of the 4 -- so each of the 4 is its own independent
 * flag, never guessed from a fixed beat index), and a big fork stirring once he says "Fork!".
 * Shared by [PropArt]'s own [Prop.FRUIT_BOWL] and [KitchenEndingScene] (the finished bowl, beside
 * Rory, in place of the pancake stack Rory's Kitchen's own ending shows).
 */
@Composable
private fun FruitBowlArt(bananaIn: Boolean, strawberryIn: Boolean, grapeIn: Boolean, blueberryIn: Int, fruitStirring: Boolean) {
    val grapesShown = if (grapeIn) 5 else GrapesInBowl.intValue
    val strawShown = if (strawberryIn) 3 else StrawberriesInBowl.intValue
    val autoSwirl = rememberInfiniteTransition(label = "autoSwirl").animateFloat(0f, 2f * PI.toFloat(), infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart), label = "as")
    val stirLive = FruitStir.live.value
    val swirl = if (!fruitStirring) 0f else if (stirLive) FruitStir.swirl.floatValue else autoSwirl.value
    val finger = FruitStir.finger.value
    // K-fruit10: a small wiggle around a 45-degree base, not side to side around upright -- a
    // fork standing nearly straight up and swinging like a windshield wiper didn't read as
    // stirring into the bowl at all.
    val stir = rememberInfiniteTransition(label = "stir").animateFloat(-8f, 8f, infiniteRepeatable(tween(260), RepeatMode.Reverse), label = "spoonAngle")
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        // test47: soft grounded shadow so the empty bowl never reads as floating/see-through on phone
        drawOval(Color.Black.copy(alpha = 0.14f), Offset(w * 0.14f, h * 0.88f), Size(w * 0.72f, h * 0.1f))
        val body = Path().apply {
            moveTo(w * 0.1f, h * KitchenLayout.BOWL_RIM_Y)
            quadraticTo(w * 0.5f, h * KitchenLayout.BOWL_OUTER_CONTROL_Y, w * 0.9f, h * KitchenLayout.BOWL_RIM_Y)
            quadraticTo(w * 0.5f, h * KitchenLayout.BOWL_INNER_CONTROL_Y, w * 0.1f, h * KitchenLayout.BOWL_RIM_Y)
            close()
        }
        paperPath(body, Color(0xFFFFF3E0))
        drawPath(body, Color(0xFFC8B6A6), style = Stroke(2.dp.toPx()))
        paperOval(
            Color(0xFFFFFDF7),
            Offset(w * 0.06f, h * KitchenLayout.BOWL_INNER_RIM_TOP),
            Size(w * 0.88f, h * KitchenLayout.BOWL_INNER_RIM_HEIGHT),
        )
        drawOval(
            Color(0xFFD7CCC8),
            Offset(w * 0.06f, h * KitchenLayout.BOWL_INNER_RIM_TOP),
            Size(w * 0.88f, h * KitchenLayout.BOWL_INNER_RIM_HEIGHT),
            style = Stroke(1.5.dp.toPx()),
        )
        val contentY = KitchenLayout.BOWL_INNER_RIM_TOP + KitchenLayout.BOWL_INNER_RIM_HEIGHT * 0.45f
        // K-fruit8: the fruit is a mounded pile nestled *inside* the bowl -- clipped to the bowl's
        // opening (its inner rim oval, plus the space above it for the mound), so nothing ever sits
        // in front of the front rim or floats. Banana slices and 6 blueberries of slightly different
        // sizes are mixed together, each berry with a highlight and a little crown so it reads as a
        // blueberry, not a flat dark dot.
        val rimTop = h * KitchenLayout.BOWL_INNER_RIM_TOP
        val rimH = h * KitchenLayout.BOWL_INNER_RIM_HEIGHT
        val rimMid = rimTop + rimH / 2f
        val inside = Path().apply {
            addOval(Rect(Offset(w * 0.08f, rimTop + rimH * 0.04f), Size(w * 0.84f, rimH * 0.92f)))
            addRect(Rect(w * 0.13f, 0f, w * 0.87f, rimMid))
        }
        clipPath(inside) {
            val filled = FruitScene.inBowl.value.size
            val base = rimMid + rimH * (0.12f - 0.07f * (filled - 1).coerceIn(0, 5))
            // Mound height at x (0..1): highest in the middle, sinking toward the sides.
            fun mound(x: Float) = base - rimH * 0.55f * (1f - ((x - 0.5f) / 0.36f).let { it * it }).coerceAtLeast(0f)
            fun swx(ph: Float) = sin(swirl + ph) * w * 0.07f
            fun swy(ph: Float) = cos(swirl + ph) * rimH * 0.12f
            if (bananaIn) translate(swx(0f), swy(0f)) {
                val sliceR = w * 0.075f
                listOf(0.22f to 0.15f, 0.36f to 0.0f, 0.5f to 0.25f, 0.64f to 0.05f).forEach { (x, dy) ->
                    val c = Offset(w * x, mound(x) + rimH * dy)
                    paperCircle(Color(0xFFFFF3C4), sliceR, c)
                    drawCircle(Color(0xFFE8B74B), sliceR, c, style = Stroke(1.2.dp.toPx()))
                    drawCircle(Color(0xFFF3E2A0), sliceR * 0.35f, c)
                }
            }
            if (strawShown > 0) translate(swx(2.1f), swy(2.1f)) {
                // test40: plump hearts lying on their sides, tops off, nestled in the fruit
                val bw = w * 0.17f
                listOf(0.20f to 0.30f, 0.44f to 0.16f, 0.62f to 0.34f).take(strawShown).forEach { (x, dy) ->
                    paperStrawberrySide(w * x, mound(x + 0.08f) + rimH * dy + bw * 0.4f, bw, capped = false)
                }
            }
            if (grapesShown > 0) translate(swx(4.2f), swy(4.2f)) {
                // test37: nestled down INSIDE the bowl (the inner rim's own oval clips their
                // lower halves), one more each time he pops one off the bunch.
                val r = w * 0.05f
                listOf(0.30f, 0.62f, 0.46f, 0.38f, 0.54f).take(grapesShown).forEachIndexed { i, x ->
                    val c = Offset(w * x, rimMid + rimH * (0.22f - 0.12f * (i / 2)))
                    drawOval(Color(0xFF6A3D9A), c - Offset(r * 0.85f, r), Size(r * 1.7f, r * 2f))
                    drawOval(Color(0xFF8E5BC4), c - Offset(r * 0.7f, r * 0.95f), Size(r * 1.3f, r * 1.6f))
                    drawCircle(Color.White.copy(alpha = 0.6f), r * 0.18f, c + Offset(-r * 0.3f, -r * 0.45f))
                }
            }
            val inSet = FruitScene.inBowl.value
            if (FruitPicker.Fruit.ORANGE in inSet) translate(swx(1.0f), swy(1.0f)) {
                // test44: orange segments (crescents) with a pale pith edge
                listOf(0.28f to 0.05f, 0.47f to -0.06f, 0.70f to 0.10f, 0.58f to 0.30f).forEachIndexed { i, (x, dy) ->
                    drawOrangeSegment(Offset(w * x, mound(x) + rimH * dy), w * 0.085f, (i * 50f - 30f))
                }
            }
            if (FruitPicker.Fruit.APPLE in inSet) translate(swx(3.1f), swy(3.1f)) {
                // test44 (Ruby): cream apple chunks with red skin edges
                listOf(0.36f to 0.02f, 0.56f to 0.18f, 0.24f to 0.26f, 0.74f to 0.0f).forEachIndexed { i, (x, dy) ->
                    drawAppleChunk(Offset(w * x, mound(x) + rimH * dy), w * 0.07f, i * 37f - 20f)
                }
            }
            if (blueberryIn > 0) translate(swx(5.5f), swy(5.5f)) {
                // (x, depth below the mound line as a fraction of the rim height, radius scale)
                listOf(
                    Triple(0.34f, 0.18f, 1.0f), Triple(0.52f, 0.10f, 1.12f), Triple(0.66f, 0.30f, 0.9f),
                    Triple(0.40f, 0.42f, 0.95f), Triple(0.58f, 0.48f, 1.05f), Triple(0.24f, 0.40f, 0.85f),
                    Triple(0.72f, 0.22f, 0.88f), Triple(0.46f, 0.34f, 1.0f),
                ).take(blueberryIn).forEach { (x, dy, sc) ->
                    val r = w * 0.052f * sc
                    val c = Offset(w * x, mound(x) + rimH * dy)
                    drawCircle(Color(0xFF2E3A8C), r, c)
                    drawCircle(Color(0xFF4A5BB8), r * 0.72f, c + Offset(-r * 0.12f, -r * 0.12f))
                    drawCircle(Color(0xFF1B2260), r, c, style = Stroke(1.dp.toPx()))
                    // highlight
                    drawCircle(Color.White.copy(alpha = 0.75f), r * 0.2f, c + Offset(-r * 0.42f, -r * 0.42f))
                    // little crown (the blossom end): a tiny dark star near the top
                    val cc = c + Offset(r * 0.15f, -r * 0.3f)
                    for (k in 0 until 5) {
                        val ang = (k * 72f - 90f) * PI.toFloat() / 180f
                        drawLine(Color(0xFF121640), cc, cc + Offset(cos(ang) * r * 0.26f, sin(ang) * r * 0.26f), 1.4.dp.toPx(), cap = StrokeCap.Round)
                    }
                }
            }
        }
        // test37: the bowl's own front inner wall, drawn OVER the fruit, so everything in it reads
        // as sitting down inside the bowl, never perched on the rim.
        val ovL = w * 0.06f
        val ovR = w * 0.94f
        val lipPath = Path().apply {
            moveTo(ovL, rimMid)
            quadraticTo(w * 0.5f, rimTop + rimH * 1.0f + rimH * 0.5f, ovR, rimMid)
            quadraticTo(w * 0.5f, rimMid + rimH * 0.75f, ovL, rimMid)
            close()
        }
        paperPath(lipPath, Color(0xFFFFF3E0))
        drawArc(Color(0xFFD7CCC8), 0f, 180f, false, Offset(ovL, rimTop), Size(ovR - ovL, rimH), style = Stroke(1.5.dp.toPx()))
        if (fruitStirring) {
            // test48: a real spoon, its bowl down in the fruit, handle sticking up out of the
            // bowl at a slant; it follows his finger while he stirs, or circles by itself.
            val tines = if (finger != null) Offset(w * finger.x, h * finger.y)
                else Offset(w * 0.5f + cos(swirl) * w * 0.2f, rimMid + sin(swirl) * rimH * 0.28f)
            paperSpoon(tines, tines + Offset(w * 0.36f, -h * 0.62f), w * 0.55f)
        }
    }
}

/**
 * Rory's Kitchen's own "pop the bubbles" beat (K4): a real frying pan (dark, seen from a slight
 * side angle, with its handle) holding a golden pancake, with a few bubbles that pop into view on
 * his voice -- reuses [Prop.PAN]'s and [Prop.PANCAKE]'s own shapes so the pan this beat draws
 * always matches the one its "still" prop drew underneath, then adds the bubbles themselves
 * (small raised paper circles, not the generic open-air bubble's pale rings).
 */
/** A flattened 3/4-view pan lying on the counter (same perspective as the bowl and plate).
 * When the box includes the 0.5H handle, the pan body is a 1.2H-wide ellipse of height
 * 1.2H * [KitchenLayout.PAN_OVAL_RATIO] on the left, and the handle lies flat to the right.
 * In a square box (pour-batter still), the same oval sits flush on the bottom with a short stub. */
private data class KitchenPanGeom(val left: Float, val top: Float, val width: Float, val height: Float, val handleLeft: Float, val handleTop: Float, val handleW: Float, val handleH: Float)

private fun kitchenPanGeom(w: Float, h: Float): KitchenPanGeom {
    val ratio = KitchenLayout.PAN_OVAL_RATIO
    val includeHandle = w > h / ratio * 1.15f
    val panW = if (includeHandle) h / ratio else minOf(w, h) * KitchenLayout.PAN_ART_WIDTH
    val panH = panW * ratio
    val panLeft = if (includeHandle) 0f else (w - panW) / 2f
    val panTop = h - panH
    val handleLeft = panLeft + panW - panH * 0.12f
    val handleW = if (includeHandle) (w - handleLeft) else panW * 0.18f
    val handleH = panH * 0.22f
    val handleTop = panTop + panH * 0.48f
    return KitchenPanGeom(panLeft, panTop, panW, panH, handleLeft, handleTop, handleW, handleH)
}

private fun DrawScope.drawKitchenPan(w: Float, h: Float) {
    val g = kitchenPanGeom(w, h)
    paperOval(Color(0xFF2E2E2E), Offset(g.left, g.top), Size(g.width, g.height))
    paperOval(
        Color(0xFF424242),
        Offset(g.left + g.width * 0.06f, g.top + g.height * 0.10f),
        Size(g.width * 0.88f, g.height * 0.80f),
    )
    // Handle lying flat, pointing right, attached at mid-ellipse height.
    paperRoundRect(Color(0xFF5D4037), Offset(g.handleLeft, g.handleTop), Size(g.handleW, g.handleH), CornerRadius(g.handleH * 0.5f))
    paperOval(Color(0xFF4E342E), Offset(g.handleLeft + g.handleW - g.handleH * 0.85f, g.handleTop - g.handleH * 0.08f), Size(g.handleH * 1.15f, g.handleH * 1.16f))
}

private fun DrawScope.drawKitchenPancake(left: Float, top: Float, width: Float, height: Float) {
    paperOval(Color(0xFFD08A3E), Offset(left, top), Size(width, height))
    paperOval(Color(0xFFF2C06B), Offset(left + width * 0.12f, top + height * 0.12f), Size(width * 0.76f, height * 0.58f))
}

private fun DrawScope.drawPancakeDimples(left: Float, top: Float, width: Float, height: Float) {
    KitchenBubbles.SPOTS.forEach { (sx, sy) ->
        val at = Offset(left + width * sx, top + height * sy)
        val rw = width * 0.055f
        val rh = rw * 0.85f
        drawOval(Color(0xFFB8722A).copy(alpha = 0.55f), Offset(at.x - rw, at.y - rh), Size(rw * 2f, rh * 2f))
        drawOval(Color(0xFF8A4E16).copy(alpha = 0.35f), Offset(at.x - rw * 0.65f, at.y - rh * 0.35f), Size(rw * 1.3f, rh * 1.3f))
    }
}

@Composable
private fun KitchenPancakeBubbles(moving: Boolean, beat: VoiceBeat, f: () -> Float) {
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawKitchenPan(w, h)
        val g = kitchenPanGeom(w, h)
        // 1.0H pancake in a 1.2H pan, same 3/4 ellipse, centred, rim on all sides.
        val cakeW = g.width * KitchenLayout.PANCAKE_IN_PAN
        val cakeH = cakeW * KitchenLayout.PAN_OVAL_RATIO
        val cakeLeft = g.left + (g.width - cakeW) / 2f
        val cakeTop = g.top + (g.height - cakeH) / 2f
        drawKitchenPancake(cakeLeft, cakeTop, cakeW, cakeH)
        drawPancakeDimples(cakeLeft, cakeTop, cakeW, cakeH)
        val popping = moving && beat.move == Move.POP
        val along = if (popping) (f() / 0.55f).coerceIn(0f, 1f) else 0f
        val burst = if (popping) ((f() - 0.8f) / 0.2f).coerceIn(0f, 1f) else 0f
        KitchenBubbles.SPOTS.forEachIndexed { i, (sx, sy) ->
            val grow = 0.65f + 0.35f * (along * KitchenBubbles.SPOTS.size - i).coerceIn(0f, 1f)
            if (burst < 1f) {
                val rw = cakeW * 0.07f * grow * (1f - burst)
                val rh = rw * 0.85f
                val at = Offset(cakeLeft + cakeW * sx, cakeTop + cakeH * sy)
                drawOval(Color(0xFFFFF5C0).copy(alpha = 0.98f * (1f - burst)), Offset(at.x - rw, at.y - rh), Size(rw * 2f, rh * 2f))
                drawOval(Color(0xFFA85E1A).copy(alpha = 0.85f * (1f - burst)), Offset(at.x - rw, at.y - rh), Size(rw * 2f, rh * 2f), style = Stroke(2.dp.toPx()))
                drawOval(Color.White.copy(alpha = 0.75f * (1f - burst)), Offset(at.x - rw * 0.7f, at.y - rh * 0.7f), Size(rw * 0.55f, rh * 0.55f))
            }
        }
    }
}

/** Soft paper steam, rising and fading in a gentle loop (Rory's Kitchen's ending, Ruby's K2c):
 * 3 wavy wisps, each a little behind the last, fading as it nears the top. */
@Composable
private fun PancakeSteam(modifier: Modifier = Modifier, topY: Float = 0.42f, maxTopY: Float = 0.36f) {
    val still = LocalReduceMotion.current
    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "pancakeSteam")
    val phase by t.loop(0f, 1f, 2200, mode = androidx.compose.animation.core.RepeatMode.Restart, easing = androidx.compose.animation.core.LinearEasing, label = "steamPhase")
    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val p = if (still) 0f else phase
        // Two short wisps just above the top pancake, never reaching the shelf (maxTopY).
        listOf(0.42f, 0.58f).forEachIndexed { i, x ->
            val rise = (p + i / 2f) % 1f
            val y0 = h * (topY - 0.01f - rise * 0.01f)
            val y1 = maxOf(h * maxTopY, y0 - h * 0.06f)
            val wisp = Path().apply {
                moveTo(w * x, y0)
                quadraticTo(w * (x - 0.05f), (y0 + y1) / 2f, w * (x + 0.02f), y1)
            }
            drawPath(wisp, Color.White.copy(alpha = 0.55f * (1f - rise * 0.5f)), style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}

/**
 * The stack of pancakes Bear's about to eat (Rory's Kitchen's ending, Ruby's K2c): three golden
 * pancakes, each the same flattened 3/4 ellipse with fully rounded ends, stacked on a shared
 * centre with only a 2-3px wobble. A small flat square pat (same size as the cut quarter, seen
 * as a squashed rhombus) sits in a glossy amber pool on the top pancake, with 2-3 short drips
 * over the front edge (no longer than one pancake's thickness, never reaching the plate).
 * Two short steam wisps stay below the shelf. Once [bitten], the top pancake carries a bite
 * from its left edge (nearest Bear).
 */
@Composable
fun PancakeStackArt(bitten: Boolean, modifier: Modifier = Modifier, landscape: Boolean = true, patWidthPx: Float? = null, patHeightPx: Float? = null) {
    Box(modifier.fillMaxSize()) {
        PancakeSteam(Modifier.fillMaxSize(), topY = 0.40f, maxTopY = 0.355f)
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Wide, flat plate sitting on the counter. The bottom pancake rests on its surface.
            val plateW = w * 0.92f
            val plateH = h * 0.16f
            val plateLeft = (w - plateW) / 2f
            val plateTop = h * 0.80f
            paperOval(Color.White, Offset(plateLeft, plateTop), Size(plateW, plateH))
            paperOval(Color(0xFFE0E0E0), Offset(plateLeft + plateW * 0.08f, plateTop + plateH * 0.28f), Size(plateW * 0.84f, plateH * 0.50f))
            val plateSurface = plateTop + plateH * 0.28f

            // All three pancakes are the same flattened ellipse (3/4, fully rounded ends).
            val cakeW = w * 0.80f
            val cakeH = cakeW * 0.26f
            val thickness = maxOf(cakeH * 0.22f, 8.dp.toPx())
            val cx0 = w * 0.5f
            // Bottom pancake's underside sits on the plate; each layer rises by one thickness.
            val cy0 = plateSurface - cakeH / 2f - thickness * 0.35f
            val wobble = listOf(2f, -2.5f, 1.5f)
            for (i in 0..2) {
                val cx = cx0 + wobble[i]
                val cy = cy0 - i * thickness
                val left = cx - cakeW / 2f
                val top = cy - cakeH / 2f
                // Darker edge (the pancake's thickness) slightly below the top surface.
                paperOval(Color(0xFFB56A2A), Offset(left, top + thickness * 0.55f), Size(cakeW, cakeH))
                val base = Color(0xFFD08A3E)
                val hi = Color(0xFFF2C06B)
                if (bitten && i == 2) {
                    val oval = Rect(Offset(left, top), Size(cakeW, cakeH))
                    val highlight = Rect(Offset(left + cakeW * 0.14f, top + cakeH * 0.10f), Size(cakeW * 0.72f, cakeH * 0.55f))
                    val biteTotalW = cakeW * 0.35f
                    val scallopD = cakeH * 0.70f
                    val scallopR = scallopD / 2f
                    val edgeX = oval.left
                    val centerY = oval.top + oval.height * 0.45f
                    val step = (biteTotalW - scallopD) / 2f
                    val scallops = listOf(
                        Offset(edgeX, centerY - scallopR * 0.3f),
                        Offset(edgeX + step, centerY + scallopR * 0.35f),
                        Offset(edgeX + step * 2f, centerY - scallopR * 0.15f),
                    )
                    val bite = Path().apply {
                        scallops.forEach { c -> addOval(Rect(Offset(c.x - scallopR, c.y - scallopR), Size(scallopD, scallopD))) }
                    }
                    paperPath(Path().apply { op(Path().apply { addOval(oval) }, bite, PathOperation.Difference) }, base)
                    paperPath(Path().apply { op(Path().apply { addOval(highlight) }, bite, PathOperation.Difference) }, hi)
                } else {
                    paperOval(base, Offset(left, top), Size(cakeW, cakeH))
                    paperOval(hi, Offset(left + cakeW * 0.14f, top + cakeH * 0.10f), Size(cakeW * 0.72f, cakeH * 0.55f))
                }
            }

            // Top pancake surface (for syrup, pat, drips).
            val topCy = cy0 - 2f * thickness
            val topLeft = cx0 + wobble[2] - cakeW / 2f
            val topTop = topCy - cakeH / 2f

            // Glossy amber pool on the top pancake, with 2-3 short drips over the front edge.
            val syrup = Color(0xFFC4842A)
            val syrupShine = Color(0xFFE8B45A)
            val poolW = cakeW * 0.42f
            val poolH = cakeH * 0.48f
            val poolLeft = cx0 + wobble[2] - poolW / 2f
            val poolTop = topTop + cakeH * 0.22f
            paperOval(syrup, Offset(poolLeft, poolTop), Size(poolW, poolH))
            paperOval(syrupShine.copy(alpha = 0.55f), Offset(poolLeft + poolW * 0.18f, poolTop + poolH * 0.12f), Size(poolW * 0.50f, poolH * 0.40f))
            val frontY = poolTop + poolH * 0.85f
            val dripLen = thickness * 0.95f
            val dripXs = listOf(poolLeft + poolW * 0.32f, poolLeft + poolW * 0.52f, poolLeft + poolW * 0.70f)
            val dripWidths = listOf(cakeW * 0.022f, cakeW * 0.028f, cakeW * 0.018f)
            dripXs.forEachIndexed { i, dx ->
                val drip = Path().apply {
                    moveTo(dx, frontY)
                    quadraticTo(dx + cakeW * 0.01f, frontY + dripLen * 0.55f, dx - cakeW * 0.005f, frontY + dripLen)
                }
                drawPath(drip, syrup, style = Stroke(dripWidths[i], cap = StrokeCap.Round))
            }

            // Flat square pat in 3/4 (a squashed rounded rhombus), same width as the cut quarter,
            // with a soft melt puddle around it. Ignore the standing-block height.
            val patW = patWidthPx ?: (minOf(w, h) * KitchenButter.stackPatWidth(kitchenPropSize(Prop.PANCAKE, landscape)))
            val patH = patW * 0.42f
            val patCx = cx0 + wobble[2] + cakeW * 0.04f
            val patCy = poolTop + poolH * 0.42f
            val patLeft = patCx - patW / 2f
            val patTop = patCy - patH / 2f
            // Soft melt puddle under and around the pat.
            paperOval(Color(0xFFFFE066).copy(alpha = 0.7f), Offset(patLeft - patW * 0.12f, patTop + patH * 0.15f), Size(patW * 1.24f, patH * 0.95f))
            val skew = patW * 0.22f
            val pat = Path().apply {
                val r = minOf(patW, patH) * 0.18f
                // Back edge (further, higher) and front edge (closer, lower): a 3/4 rounded rhombus.
                moveTo(patLeft + r, patTop)
                lineTo(patLeft + patW - r + skew * 0.15f, patTop)
                quadraticTo(patLeft + patW + skew * 0.15f, patTop, patLeft + patW + skew * 0.35f, patTop + r)
                lineTo(patLeft + patW + skew, patTop + patH - r)
                quadraticTo(patLeft + patW + skew, patTop + patH, patLeft + patW + skew - r, patTop + patH)
                lineTo(patLeft + r, patTop + patH)
                quadraticTo(patLeft, patTop + patH, patLeft, patTop + patH - r)
                lineTo(patLeft + skew * 0.15f, patTop + r)
                quadraticTo(patLeft + skew * 0.15f, patTop, patLeft + r, patTop)
                close()
            }
            paperPath(pat, Color(0xFFFFE066))
            paperPath(
                Path().apply {
                    addOval(Rect(Offset(patLeft + patW * 0.16f, patTop + patH * 0.12f), Size(patW * 0.42f, patH * 0.32f)))
                },
                Color(0xFFFFF3B0),
            )
        }
    }
}

/**
 * What shows over the dimmed scene while he talks: the thing to move glows gold with paper
 * sparkles turning round it, and his voice is three torn cream paper "wind strips" streaming from
 * Rory ([fromX], [fromY]) toward it, longer and brighter the louder he is ([push], read while drawing).
 */
@Composable
fun VoiceListenExtras(target: () -> Offset, fromX: Float, fromY: Float, glowing: Boolean, push: () -> Float, modifier: Modifier = Modifier) {
    val still = LocalReduceMotion.current
    val t = androidx.compose.animation.core.rememberInfiniteTransition(label = "extras")
    val spin by t.loop(0f, 1f, 2400, mode = androidx.compose.animation.core.RepeatMode.Restart, easing = androidx.compose.animation.core.LinearEasing, label = "spin")
    val flow by t.loop(0f, 1f, 700, mode = androidx.compose.animation.core.RepeatMode.Restart, easing = androidx.compose.animation.core.LinearEasing, label = "flow")
    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val tg = target()
        val c = Offset(tg.x * w, tg.y * h)
        val u = size.minDimension
        if (glowing) {
            // The glow and its paper sparkles.
            drawCircle(Color(0xFFFFE082).copy(alpha = 0.45f), u * 0.11f, c)
            for (k in 0 until 3) {
                val a = 2f * PI.toFloat() * ((if (still) 0f else spin) + k / 3f)
                star(c + Offset(cos(a) * u * 0.12f, sin(a) * u * 0.12f), u * 0.022f, Color(0xFFFFF59D))
            }
        }
        val v = push()
        if (v > 0f) {
            // Three torn paper strips, flowing from Rory toward the target.
            val from = Offset(fromX * w, fromY * h)
            val dx = c.x - from.x
            val dy = c.y - from.y
            val len = kotlin.math.sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
            val nx = -dy / len
            val ny = dx / len
            for (k in 0 until 3) {
                val lane = (k - 1) * u * 0.035f
                val phase = ((if (still) 0.5f else flow) + k * 0.33f) % 1f
                val along = 0.15f + 0.6f * phase
                val stripLen = len * (0.12f + 0.18f * v)
                val start = from + Offset(dx * along + nx * lane, dy * along + ny * lane)
                val end = start + Offset(dx / len * stripLen, dy / len * stripLen)
                val path = Path().apply {
                    // A slightly ragged paper strip: two wavy long edges.
                    val thick = u * (0.012f + 0.01f * v)
                    moveTo(start.x + nx * thick, start.y + ny * thick)
                    quadraticTo((start.x + end.x) / 2 + nx * thick * 2.2f, (start.y + end.y) / 2 + ny * thick * 2.2f, end.x + nx * thick * 0.5f, end.y + ny * thick * 0.5f)
                    lineTo(end.x - nx * thick * 0.5f, end.y - ny * thick * 0.5f)
                    quadraticTo((start.x + end.x) / 2 - nx * thick * 0.4f, (start.y + end.y) / 2 - ny * thick * 0.4f, start.x - nx * thick, start.y - ny * thick)
                    close()
                }
                paperPath(path, Color(0xFFFFF3D6).copy(alpha = (0.55f + 0.45f * v) * (1f - kotlin.math.abs(phase - 0.5f))))
            }
        }
    }
}

/**
 * Hole-punch paper confetti: little paper circles burst from ([at], parts of the scene) when his
 * word succeeds, fall and fade, and are gone within 1.6 s ([f] 0 to 1 over that time).
 */
@Composable
fun HolePunchConfetti(at: Offset, f: () -> Float, modifier: Modifier = Modifier) {
    val colors = listOf(Color(0xFFFFD54F), Color(0xFF4FC3F7), Color(0xFFAB47BC), Color(0xFF81C784), Color(0xFFFFB74D), Color.White)
    Canvas(modifier.fillMaxSize()) {
        val t = f()
        if (t <= 0f || t >= 1f) return@Canvas
        val u = size.minDimension
        for (k in 0 until 22) {
            val a = k * 2.4f
            val speed = 0.18f + 0.12f * ((k * 37) % 10) / 10f
            val d = u * speed * kotlin.math.sqrt(t)
            val c = Offset(size.width * at.x + cos(a) * d, size.height * at.y + sin(a) * d * 0.7f + u * 0.25f * t * t)
            paperCircle(colors[k % colors.size].copy(alpha = 1f - t), u * 0.011f, c)
        }
    }
}

/** K6: the counting beat's three big berries, waiting in a row on the counter beside the bowl
 * (the pan isn't out yet, so they use the ingredient and pan stations together, see
 * [KitchenLayout.berrySlot]); a tap hops one into the bowl in an arc, where it stays, sitting IN
 * the batter.
 *
 * K7: Timothy's screenshot showed a hopped berry floating well clear of the batter's own surface
 * (visibly above the bowl, not in it) -- [bowlTop] now settles it just below where
 * [Prop.BATTER]'s own highlight oval sits (that oval's local y is 0.2 to 0.42 of its box, centre
 * ~0.31; [bowlTop] targets the box's own local 0.5, a touch lower still, so it's unmistakably
 * inside, not balanced right on the rim), and the batter's own highlight is redrawn once more,
 * on top of the berries, after they've settled (see the `Canvas` after the loop below) -- the
 * same paper piece [Prop.BATTER] already draws, so the bowl's own near rim always matches it,
 * never a second, separately-tuned shape that could drift out of sync. The three WAITING berries
 * (not yet tapped) now sit at [KitchenLayout.berrySlot]'s own centres instead of a bare
 * `0.66 + i * 0.1` guess that drifted into the pan station once K7 widened it -- same tested
 * layout the counting beat's own tap targets already use. */
@Composable
private fun BoxWithConstraintsScope.KitchenCountRow(landscape: Boolean, hopped: Set<Int>, onTap: ((Int) -> Unit)?, onTarget: ((Int, Offset) -> Unit)?, showCount: Boolean = true) {
    val sw = maxWidth.value
    val sh = maxHeight.value
    val kitchenH = KitchenLayout.roryHeadWidth(sw, sh, landscape)
    val berryDp = kitchenH.dp * KitchenLayout.BERRY_IN_BOWL_HEADS
    val tapDp = maxOf(KitchenLayout.BERRY_TAP_MIN_DP.dp, berryDp)
    val bowl = KitchenLayout.bowlBox(landscape)
    val counter = KitchenLayout.counterTop(landscape) + KitchenLayout.PROPS_MARGIN
    val berryFracY = berryDp / maxHeight
    val berryFracX = berryDp / maxWidth
    val bowlCx = (bowl.l + bowl.r) / 2f
    val bowlH = (minOf(maxWidth, maxHeight) * kitchenPropSize(Prop.BATTER, landscape)) / maxHeight
    val batterCenterY = KitchenLayout.BOWL_INNER_RIM_TOP + KitchenLayout.BOWL_INNER_RIM_HEIGHT * 0.45f
    val bowlTop = bowl.t - bowlH * (1f - batterCenterY)
    val pulse = rememberInfiniteTransition(label = "berryPulse").animateFloat(
        1f, 1.12f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "p",
    )
    val next = (0..2).firstOrNull { it !in hopped }
    // A small dish under the three waiting berries so the tiny 0.11H fruit still have a
    // visible home on the counter; each berry keeps its own 48dp+ invisible tap target.
    if (hopped.size < 3 && onTap != null) {
        val left = KitchenLayout.berrySlot(0, landscape)
        val right = KitchenLayout.berrySlot(2, landscape)
        val dishW = maxWidth * (right.r - left.l) * 0.95f
        val dishH = maxOf(berryDp * 1.6f, 20.dp)
        val dishX = (left.l + right.r) / 2f
        val dishY = counter - (dishH / maxHeight) * 0.35f
        Item(dishW, dishH, { dishX }, { dishY }) {
            Canvas(Modifier.fillMaxSize()) {
                paperOval(Color(0xFFE8D5B5), Offset(size.width * 0.04f, size.height * 0.15f), Size(size.width * 0.92f, size.height * 0.75f))
                paperOval(Color(0xFFF6EBD8), Offset(size.width * 0.12f, size.height * 0.28f), Size(size.width * 0.76f, size.height * 0.42f))
            }
        }
    }
    for (i in 0..2) {
        val slot = KitchenLayout.berrySlot(i, landscape)
        val restX = (slot.l + slot.r) / 2f
        val restY = counter - berryFracY * 0.5f
        val inX = bowlCx + (i - 1) * berryFracX * 1.2f
        val inY = bowlTop
        val t by animateFloatAsState(if (i in hopped) 1f else 0f, tween(550), label = "hop$i")
        val x = restX + (inX - restX) * t
        val y = restY + (inY - restY) * t - 0.18f * kotlin.math.sin(kotlin.math.PI.toFloat() * t)
        val s = if (i in hopped) 1f else if (i == next) pulse.value else 1f
        // Invisible 48dp+ tap target, with the visible 0.11H berry centred in it.
        Item(tapDp, { x }, { y }, scale = { if (i in hopped) s else 1f }) {
            Box(
                Modifier.fillMaxSize().onGloballyPositioned { c ->
                    val pos = c.positionInWindow()
                    onTarget?.invoke(i, Offset(pos.x + c.size.width / 2f, pos.y + c.size.height / 2f))
                }.let { m ->
                    if (onTap == null || i in hopped) m
                    else m.clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { onTap(i) }
                },
                contentAlignment = Alignment.Center,
            ) { BigBerry(Modifier.size(berryDp), pulse = if (i == next && i !in hopped) s else 1f) }
        }
    }

    val count = hopped.size
    if (count > 0 && showCount) KitchenNumeral(count.toString(), bowl, landscape, key = count)
}


/** test63 / #7: each accepted tap sends a small handful hopping from the box into the fruit bowl, with a bounce. */
@Composable
private fun BoxWithConstraintsScope.KitchenHandfulLayer(landscape: Boolean, hopped: Set<Int>) {
    val box = KitchenLayout.propBox(Prop.BLUEBERRY_BOX, landscape, kitchenPropSize(Prop.BLUEBERRY_BOX, landscape, maxWidth.value, maxHeight.value), maxWidth.value, maxHeight.value)
    val bowl = KitchenLayout.propBox(Prop.FRUIT_BOWL, landscape, kitchenPropSize(Prop.FRUIT_BOWL, landscape), maxWidth.value, maxHeight.value)
    val hopSize = KitchenLayout.roryHeadWidth(maxWidth.value, maxHeight.value, landscape).dp * 0.25f
    val boxCx = (box.l + box.r) / 2f
    val boxCy = (box.t + box.b) / 2f
    val bowlCx = (bowl.l + bowl.r) / 2f
    val bowlH = (bowl.b - bowl.t)
    val bowlInY = bowl.t + bowlH * (KitchenLayout.BOWL_INNER_RIM_TOP + KitchenLayout.BOWL_INNER_RIM_HEIGHT * 0.45f)
    for (i in 0 until KitchenHandful.GOAL) {
        val t by animateFloatAsState(if (i in hopped) 1f else 0f, tween(500), label = "handful$i")
        if (t <= 0.01f) continue
        val wobble = (i - 1.5f) * 0.04f
        val x = boxCx + (bowlCx + wobble - boxCx) * t
        val y = boxCy + (bowlInY - boxCy) * t - 0.16f * kotlin.math.sin(kotlin.math.PI.toFloat() * t)
        val s = 0.7f + 0.3f * (1f - t)
        Item(hopSize, { x }, { y }, scale = { s }, alpha = { if (t > 0.85f) ((1f - t) / 0.15f).coerceIn(0f, 1f) else 1f }) {
            Canvas(Modifier.fillMaxSize()) {
                val r = this.size.minDimension * 0.22f
                paperBlueberry(Offset(this.size.width * 0.38f, this.size.height * 0.55f), r)
                paperBlueberry(Offset(this.size.width * 0.62f, this.size.height * 0.48f), r * 0.9f)
            }
        }
    }
}

@Composable
private fun BigBerry(modifier: Modifier, pulse: Float = 1f) = Canvas(modifier.graphicsLayer { scaleX = pulse; scaleY = pulse }) {
    val r = size.minDimension * 0.48f
    val c = Offset(size.width / 2f, size.height * 0.52f)
    drawCircle(Color(0xFF3949AB), r, c)
    drawCircle(Color(0xFF5C6BC0), r * 0.82f, c.copy(y = c.y - r * 0.08f))
    drawCircle(Color.White.copy(alpha = 0.55f), r * 0.2f, Offset(c.x - r * 0.38f, c.y - r * 0.38f))
    // the little crown on top
    for (k in -1..1) drawLine(Color(0xFF283593), Offset(c.x, c.y - r * 0.72f), Offset(c.x + k * r * 0.28f, c.y - r * 0.98f), r * 0.12f, cap = StrokeCap.Round)
}

/** A small paper strawberry: a red wedge with a tiny green leafy top, the "top" [FruitPicker.Fruit.STRAWBERRY]'s own tap step pops off one at a time. */
@Composable
private fun BigStrawberry(modifier: Modifier) = Canvas(modifier) {
    val r = size.minDimension * 0.4f
    val c = Offset(size.width / 2f, size.height * 0.58f)
    val wedge = Path().apply {
        moveTo(c.x, c.y - r * 1.1f)
        quadraticTo(c.x + r * 1.05f, c.y - r * 0.3f, c.x, c.y + r * 1.0f)
        quadraticTo(c.x - r * 1.05f, c.y - r * 0.3f, c.x, c.y - r * 1.1f)
        close()
    }
    drawPath(wedge, Color(0xFFE94B5A))
    drawPath(wedge, Color(0xFFB3273A), style = Stroke(1.5.dp.toPx()))
    for (k in -1..1) drawLine(Color(0xFFFFE9B0), c + Offset(k * r * 0.35f, -r * 0.4f), c + Offset(k * r * 0.35f, r * 0.4f), r * 0.07f, cap = StrokeCap.Round)
    // the green top
    for (a in -2..2) {
        val ang = a * 0.4f
        val tip = Offset(c.x + sin(ang) * r * 0.65f, c.y - r * 1.1f - cos(ang) * r * 0.5f)
        drawLine(Color(0xFF4CAF50), Offset(c.x, c.y - r * 1.05f), tip, r * 0.22f, cap = StrokeCap.Round)
    }
}

/** A small paper grape: a round purple body, [FruitPicker.Fruit.GRAPE]'s own tap step pops one off the stem at a time. */
@Composable
private fun BigGrape(modifier: Modifier) = Canvas(modifier) {
    val r = size.minDimension * 0.4f
    val c = Offset(size.width / 2f, size.height * 0.55f)
    drawCircle(Color(0xFF6A3D9A), r, c)
    drawCircle(Color(0xFF8E5BC4), r * 0.8f, c.copy(y = c.y - r * 0.08f))
    drawCircle(Color.White.copy(alpha = 0.55f), r * 0.2f, Offset(c.x - r * 0.35f, c.y - r * 0.35f))
}

/**
 * Rory's Fruit Salad's own picker (K-fruit picker): the active fruit's own [total] items (3
 * strawberries, 5 grapes), waiting in its own work area ([KitchenLayout.fruitWorkSlot]), hopping
 * into the bowl one at a time as he taps each -- the same shape as [KitchenCountRow]'s own 3
 * berries, generalised to any count and any item art so strawberries and grapes can share it.
 */
@Composable
private fun BoxWithConstraintsScope.FruitCountRow(
    landscape: Boolean,
    total: Int,
    hopped: Set<Int>,
    onTap: ((Int) -> Unit)?,
    onTarget: ((Int, Offset) -> Unit)?,
    art: @Composable (Modifier) -> Unit,
) {
    val bowl = KitchenLayout.bowlBox(landscape)
    val counter = KitchenLayout.counterTop(landscape) + KitchenLayout.PROPS_MARGIN
    val size = minOf(maxWidth * 0.085f, maxHeight * 0.11f, 84.dp)
    val sizeFracY = size / maxHeight
    val sizeFracX = size / maxWidth
    val bowlCx = (bowl.l + bowl.r) / 2f
    val bowlH = (minOf(maxWidth, maxHeight) * kitchenPropSize(Prop.BATTER, landscape)) / maxHeight
    val batterCenterY = KitchenLayout.BOWL_INNER_RIM_TOP + KitchenLayout.BOWL_INNER_RIM_HEIGHT * 0.45f
    val bowlTop = bowl.t - bowlH * (1f - batterCenterY)
    val pulse = rememberInfiniteTransition(label = "fruitPulse").animateFloat(
        1f, 1.12f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "p",
    )
    val next = (0 until total).firstOrNull { it !in hopped }
    for (i in 0 until total) {
        val slot = KitchenLayout.fruitWorkSlot(i, total, landscape)
        val restX = (slot.l + slot.r) / 2f
        val restY = counter - sizeFracY * 0.5f
        val inX = bowlCx + (i - total / 2f) * sizeFracX * 0.4f
        val inY = bowlTop
        val t by animateFloatAsState(if (i in hopped) 1f else 0f, tween(550), label = "fruitHop$i")
        val x = restX + (inX - restX) * t
        val y = restY + (inY - restY) * t - 0.18f * kotlin.math.sin(kotlin.math.PI.toFloat() * t)
        val s = if (i in hopped) 1f else if (i == next) pulse.value else 1f
        Item(size, { x }, { y }, scale = { s }) {
            Box(
                Modifier.fillMaxSize().onGloballyPositioned { c ->
                    val pos = c.positionInWindow()
                    onTarget?.invoke(i, Offset(pos.x + c.size.width / 2f, pos.y + c.size.height / 2f))
                }.let { m ->
                    if (onTap == null || i in hopped) m
                    else m.clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { onTap(i) }
                },
            ) { art(Modifier.fillMaxSize()) }
        }
    }
    val count = hopped.size
    if (count > 0) KitchenNumeral(count.toString(), bowl, landscape, key = count)
}

/**
 * test37: the grapes as a real bunch lying on its side ON the counter (3 resting on the counter
 * surface, 2 nestled on top, a brown stem), never a row balanced on anything. Any tap on the
 * bunch pops the top-most grape left (top row first, so what's left is always resting on
 * something), which drops in an arc INTO the bowl's opening and stays there, small, inside the
 * rim. Big targets: each grape is its own >= 64dp-ish touch box; tapping anywhere on any of them
 * counts as "the next one".
 */
private val GrapesInBowl = androidx.compose.runtime.mutableIntStateOf(0)

/** test40: how many strawberries have landed in the bowl so far (one at a time as he taps). */
private val StrawberriesInBowl = androidx.compose.runtime.mutableIntStateOf(0)

/** test40: how many of the banana's 4 faint slice marks he has cut so far. */
private val BananaCuts = androidx.compose.runtime.mutableIntStateOf(0)

/** test40: the fork finale's live stir -- [swirl] is the fruit's accumulated swirl angle
 * (radians), [finger] where the fork's tines are (a fraction of the bowl prop's own box), null
 * when nobody is touching (then the fork circles by itself). */
private object FruitStir {
    val swirl = androidx.compose.runtime.mutableFloatStateOf(0f)
    val finger = mutableStateOf<Offset?>(null)
    val live = mutableStateOf(false)
}

/** test40: a plump rounded-heart strawberry LYING ON ITS SIDE (tip to the right, shoulders and
 * leafy calyx to the left), its lowest point flush with [bottom]. [bw] is its length. */
private fun DrawScope.paperStrawberrySide(left: Float, bottom: Float, bw: Float, capped: Boolean, body: Boolean = true) {
    val W = bw
    val H = bw * 0.82f
    val x0 = left
    val y0 = bottom - H
    fun P(x: Float, y: Float) = Offset(x0 + W * x, y0 + H * y)
    if (body) {
        val path = Path().apply {
            val a = P(0.92f, 0.47f); moveTo(a.x, a.y)
            val c1 = P(0.70f, 0.02f); val c2 = P(0.30f, -0.04f); val e = P(0.17f, 0.24f)
            cubicTo(c1.x, c1.y, c2.x, c2.y, e.x, e.y)
            val d1 = P(0.10f, 0.38f); val d2 = P(0.15f, 0.50f); val e2 = P(0.20f, 0.53f)
            cubicTo(d1.x, d1.y, d2.x, d2.y, e2.x, e2.y)
            val f1 = P(0.10f, 0.62f); val f2 = P(0.12f, 1.0f); val e3 = P(0.38f, 1.0f)
            cubicTo(f1.x, f1.y, f2.x, f2.y, e3.x, e3.y)
            val g1 = P(0.62f, 1.0f); val g2 = P(0.84f, 0.80f); val e4 = P(0.93f, 0.64f)
            cubicTo(g1.x, g1.y, g2.x, g2.y, e4.x, e4.y)
            val q = P(1.0f, 0.55f)
            quadraticTo(q.x, q.y, a.x, a.y)
            close()
        }
        paperPath(path, Color(0xFFE53935))
        drawPath(path, Color(0xFFB71C1C), style = Stroke(W * 0.025f))
        // soft shoulder highlight
        drawOval(Color.White.copy(alpha = 0.35f), P(0.26f, 0.12f), Size(W * 0.26f, H * 0.12f))
        listOf(0.36f to 0.36f, 0.52f to 0.26f, 0.68f to 0.36f, 0.44f to 0.56f, 0.60f to 0.54f, 0.78f to 0.52f,
            0.34f to 0.78f, 0.52f to 0.80f, 0.70f to 0.70f, 0.84f to 0.58f).forEach { (x, y) ->
            drawOval(Color(0xFFFFEB3B), P(x, y) - Offset(W * 0.018f, H * 0.024f), Size(W * 0.036f, H * 0.048f))
        }
    }
    if (capped) {
        val c = P(0.19f, 0.53f)
        // short stem poking out to the left
        drawLine(Color(0xFF558B2F), c, P(-0.04f, 0.46f), W * 0.07f, cap = StrokeCap.Round)
        // wide flat leaf cap spread over the shoulders
        for (k in 0 until 6) {
            val ang = (115f + k * 26f) * PI.toFloat() / 180f
            val tip = c + Offset(cos(ang) * W * 0.20f, sin(ang) * H * 0.42f)
            drawLine(Color(0xFF2E7D32), c, tip, W * 0.11f, cap = StrokeCap.Round)
            drawLine(Color(0xFF66BB6A), c, c + (tip - c) * 0.8f, W * 0.06f, cap = StrokeCap.Round)
        }
        drawCircle(Color(0xFF33691E), W * 0.05f, c)
    }
}

/** test48: a real kitchen spoon (the stir word is "Spoon!" now, not "Fork!"): its oval steel
 * bowl sits at [tines] (down in the fruit) and its handle runs out to [handleEnd]. */
private fun DrawScope.paperSpoon(tines: Offset, handleEnd: Offset, unit: Float) {
    val d0 = tines - handleEnd
    val len = d0.getDistance().coerceAtLeast(1f)
    val d = Offset(d0.x / len, d0.y / len)
    val headLen = unit * 0.30f
    val headW = unit * 0.20f
    val neck = tines - d * (headLen * 0.5f)
    // handle: a slim steel strip, a little wider towards the end you hold
    drawLine(Color(0xFF8E8E8E), handleEnd, neck, unit * 0.075f, cap = StrokeCap.Round)
    drawLine(Color(0xFFD6D6D6), handleEnd, neck, unit * 0.04f, cap = StrokeCap.Round)
    drawCircle(Color(0xFF8E8E8E), unit * 0.055f, handleEnd)
    drawCircle(Color(0xFFD6D6D6), unit * 0.035f, handleEnd)
    // the oval bowl of the spoon, along the handle's line
    val angle = (kotlin.math.atan2(d.y, d.x) * 180f / PI.toFloat())
    rotate(angle, pivot = tines) {
        drawOval(Color(0xFF8E8E8E), Offset(tines.x - headLen / 2f, tines.y - headW / 2f), Size(headLen, headW))
        drawOval(Color(0xFFCFD8DC), Offset(tines.x - headLen / 2f + unit * 0.02f, tines.y - headW / 2f + unit * 0.02f), Size(headLen - unit * 0.04f, headW - unit * 0.04f))
        drawOval(Color.White.copy(alpha = 0.8f), Offset(tines.x - headLen * 0.25f, tines.y - headW * 0.3f), Size(headLen * 0.28f, headW * 0.2f))
    }
}


@Composable
private fun BoxWithConstraintsScope.GrapeBunch(
    landscape: Boolean,
    hopped: Set<Int>,
    onTap: ((Int) -> Unit)?,
    onTarget: ((Int, Offset) -> Unit)?,
) {
    // test40: exactly 5 slightly oval grapes, an upside-down triangle (3 on top, 2 below,
    // slightly overlapping) hanging from a thick woody stem across the top (small curl, one
    // leaf, a short twig to each grape), the whole bunch lying on a small plate on the counter.
    // Each grape's own hit box is >= 60dp even where they overlap; any tap pops the next one
    // (top row first), and its twig stays behind so the bunch visibly shrinks.
    val total = 5
    val bowl = KitchenLayout.bowlBox(landscape)
    val counter = KitchenLayout.counterTop(landscape) + KitchenLayout.PROPS_MARGIN
    val old = minOf(maxWidth * 0.085f, maxHeight * 0.11f, 84.dp)
    val g = old * 0.62f // grape width
    val gh = g * 1.18f
    val hit = maxOf(60.dp, g * 1.25f)
    val fy = 1f / maxHeight.value
    val fx = 1f / maxWidth.value
    val mid = KitchenLayout.fruitWorkSlot(2, total, landscape)
    val cx = (mid.l + mid.r) / 2f
    val plateH = g * 0.34f
    val plateSurface = counter - plateH.value * 0.55f * fy
    // grape centres in dp from (cx, plateSurface): top row first (0,1,2), then the bottom two
    // test43 (Timothy): the stem runs down the MIDDLE -- a woody main stem with a short stub and
    // a leaf at the top, small twigs branching left/right to each grape, grapes 2-2-1 tapering
    // symmetrically around it (top pair first).
    val spots = listOf(-0.55f to -2.45f, 0.55f to -2.45f, -0.55f to -1.5f, 0.55f to -1.5f, 0f to -0.58f)
    val bowlCx = (bowl.l + bowl.r) / 2f
    val bowlW = bowl.r - bowl.l
    val bowlH = (minOf(maxWidth, maxHeight) * kitchenPropSize(Prop.BATTER, landscape)) / maxHeight
    val rimMidFrac = KitchenLayout.BOWL_INNER_RIM_TOP + KitchenLayout.BOWL_INNER_RIM_HEIGHT * 0.62f
    val inY = bowl.t - bowlH * (1f - rimMidFrac)
    val next = (0 until total).firstOrNull { it !in hopped }
    val landed = hopped.size
    val visit = com.zeronolidge.speechapp.logic.FruitVisits.id
    androidx.compose.runtime.LaunchedEffect(landed, visit) {
        if (landed > 0) kotlinx.coroutines.delay(560)
        com.zeronolidge.speechapp.logic.BowlLanding.countIfCurrent(visit, com.zeronolidge.speechapp.logic.FruitVisits.id, landed)
            ?.let { GrapesInBowl.intValue = it }
    }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { GrapesInBowl.intValue = 0 } }
    val pulse = rememberInfiniteTransition(label = "grapePulse").animateFloat(1f, 1.1f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "p")
    // plate + stem + twigs + leaf: one static layer, bottom flush with the counter
    val layer = g * 4.4f
    Item(layer, { cx }, { counter - layer.value * fy * 0.5f }) {
        Canvas(Modifier.fillMaxSize()) {
            val u = g.toPx()
            val L = size.width
            val ox = L / 2f
            // the plate
            paperOval(Color(0xFFFAFAFA), Offset(ox - u * 1.9f, L - plateH.toPx()), Size(u * 3.8f, plateH.toPx()))
            drawOval(Color(0xFFD7CCC8), Offset(ox - u * 1.9f, L - plateH.toPx()), Size(u * 3.8f, plateH.toPx()), style = Stroke(1.5.dp.toPx()))
        }
    }
    // test47: woody stem + twigs + leaf track the grapes still on the bunch (never a tall bare
    // stem with one oversized grape). Twigs only to grapes that have not hopped yet.
    Item(layer, { cx }, { counter - layer.value * fy * 0.5f }) {
        Canvas(Modifier.fillMaxSize()) {
            val u = g.toPx()
            val L = size.width
            val ox = L / 2f
            val surf = L - plateH.toPx() * 0.55f
            fun at(dx: Float, dy: Float) = Offset(ox + dx * u, surf + dy * u)
            val remain = spots.filterIndexed { i, _ -> i !in hopped }
            val brown = Color(0xFF4E342E)
            if (remain.isNotEmpty()) {
                val topDy = remain.minOf { it.second } - 0.55f
                val botDy = remain.maxOf { it.second } - 0.15f
                // main stem from a short stub above the top remaining grape down toward the lowest
                drawLine(brown, at(0f, topDy), at(0f, botDy), u * 0.2f, cap = StrokeCap.Round)
                remain.forEach { (dx, dy) ->
                    drawLine(Color(0xFF6D4C41), at(0f, dy - 0.35f), at(dx * 0.75f, dy - 0.3f), u * 0.09f, cap = StrokeCap.Round)
                }
                val leaf = Path().apply {
                    val a = at(0.05f, topDy + 0.25f); moveTo(a.x, a.y)
                    val c1 = at(0.4f, topDy - 0.55f); val e = at(1.0f, topDy - 0.2f)
                    quadraticTo(c1.x, c1.y, e.x, e.y)
                    val c2 = at(0.65f, topDy + 0.4f)
                    quadraticTo(c2.x, c2.y, a.x, a.y)
                    close()
                }
                paperPath(leaf, Color(0xFF7CB342))
                drawPath(leaf, Color(0xFF558B2F), style = Stroke(1.2.dp.toPx()))
            }
        }
    }
    for (i in 0 until total) {
        val (dx, dy) = spots[i]
        val restX = cx + dx * g.value * fx
        val restY = plateSurface + dy * g.value * fy
        val inX = bowlCx + (i - 2) * bowlW * 0.09f
        val inYi = inY + (if (i % 2 == 0) 0f else g.value * fy * 0.1f)
        val t by animateFloatAsState(if (i in hopped) 1f else 0f, tween(600), label = "grapeHop$i")
        val x = restX + (inX - restX) * t
        val y = restY + (inYi - restY) * t - 0.2f * kotlin.math.sin(kotlin.math.PI.toFloat() * t)
        val sc = if (i in hopped) 1f - 0.4f * t else if (i == next && onTap != null) pulse.value else 1f
        Item(hit, { x }, { y }, alpha = { if (t > 0.85f) ((1f - t) / 0.15f).coerceIn(0f, 1f) else 1f }, scale = { sc }) {
            Box(
                Modifier.fillMaxSize().onGloballyPositioned { c ->
                    val pos = c.positionInWindow()
                    onTarget?.invoke(i, Offset(pos.x + c.size.width / 2f, pos.y + c.size.height / 2f))
                }.let { m ->
                    if (onTap == null || i in hopped) m
                    else m.clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { next?.let(onTap) }
                },
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    val gw = g.toPx(); val ghh = gh.toPx()
                    val tl = Offset(center.x - gw / 2f, center.y - ghh / 2f)
                    drawOval(Color(0xFF5E3590), tl, Size(gw, ghh))
                    drawOval(Color(0xFF8E5BC4), tl + Offset(gw * 0.1f, ghh * 0.06f), Size(gw * 0.74f, ghh * 0.76f))
                    drawOval(Color(0xFF3F2266), tl, Size(gw, ghh), style = Stroke(1.dp.toPx()))
                    drawOval(Color.White.copy(alpha = 0.6f), tl + Offset(gw * 0.22f, ghh * 0.16f), Size(gw * 0.2f, ghh * 0.14f))
                }
            }
        }
    }
    val count = hopped.size
    if (count > 0) KitchenNumeral(count.toString(), bowl, landscape, key = count)
}

/**
 * test40: three plump strawberries lying on their sides on a small wooden cutting board that
 * sits flush on the counter, each about the bowl's own height. Tapping one (anywhere on it,
 * calyx included -- the whole berry is the target) pops its leafy top off (it flips up and
 * fades), then the berry rolls in an arc down INTO the bowl and stays there.
 */
@Composable
private fun BoxWithConstraintsScope.StrawberryBoard(
    landscape: Boolean,
    hopped: Set<Int>,
    onTap: ((Int) -> Unit)?,
    onTarget: ((Int, Offset) -> Unit)?,
) {
    val total = 3
    val bowl = KitchenLayout.bowlBox(landscape)
    val counter = KitchenLayout.counterTop(landscape) + KitchenLayout.PROPS_MARGIN
    val bowlDp = minOf(maxWidth, maxHeight) * kitchenPropSize(Prop.BATTER, landscape)
    val bw = minOf(maxWidth * 0.11f, bowlDp * 0.62f, 104.dp)
    val box = maxOf(bw * 1.1f, 64.dp)
    val fy = 1f / maxHeight.value
    val boardH = bw * 0.16f
    val boardTop = counter - boardH.value * fy
    val s0 = KitchenLayout.fruitWorkSlot(0, total, landscape)
    val s2 = KitchenLayout.fruitWorkSlot(total - 1, total, landscape)
    val boardL = s0.l
    val boardR = s2.r
    val bowlCx = (bowl.l + bowl.r) / 2f
    val bowlW = bowl.r - bowl.l
    val bowlH = bowlDp / maxHeight
    val inY = bowl.t - bowlH * (1f - (KitchenLayout.BOWL_INNER_RIM_TOP + KitchenLayout.BOWL_INNER_RIM_HEIGHT * 0.5f))
    val landed = hopped.size
    val visit = com.zeronolidge.speechapp.logic.FruitVisits.id
    androidx.compose.runtime.LaunchedEffect(landed, visit) {
        if (landed > 0) kotlinx.coroutines.delay(900)
        com.zeronolidge.speechapp.logic.BowlLanding.countIfCurrent(visit, com.zeronolidge.speechapp.logic.FruitVisits.id, landed)
            ?.let { StrawberriesInBowl.intValue = it }
    }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { StrawberriesInBowl.intValue = 0 } }
    val next = (0 until total).firstOrNull { it !in hopped }
    val pulse = rememberInfiniteTransition(label = "berryPulse").animateFloat(1f, 1.08f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "p")
    // the cutting board, flush on the counter
    val boardW = (boardR - boardL) * maxWidth.value
    Box(
        Modifier.offset(x = (boardL * maxWidth.value).dp, y = (boardTop / fy).dp).size(boardW.dp, boardH),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawRoundRect(Color(0xFFD7A86E), Offset.Zero, size, CornerRadius(size.height * 0.45f))
            drawRoundRect(Color(0xFF9C6B3C), Offset.Zero, size, CornerRadius(size.height * 0.45f), style = Stroke(1.5.dp.toPx()))
            drawLine(Color(0xFFE9C795), Offset(size.width * 0.06f, size.height * 0.35f), Offset(size.width * 0.94f, size.height * 0.35f), size.height * 0.12f, cap = StrokeCap.Round)
        }
    }
    for (i in 0 until total) {
        val slot = KitchenLayout.fruitWorkSlot(i, total, landscape)
        val restX = (slot.l + slot.r) / 2f
        // the berry's own lowest point rests on the board top: the box is centred on it
        val restY = boardTop - (box.value * 0.5f) * fy
        val inX = bowlCx + (i - 1) * bowlW * 0.16f
        val gone = i in hopped
        val cap by animateFloatAsState(if (gone) 1f else 0f, tween(380), label = "calyx$i")
        val t by animateFloatAsState(if (gone) 1f else 0f, tween(620, delayMillis = 280), label = "berryHop$i")
        val x = restX + (inX - restX) * t
        val y = restY + (inY - restY) * t - 0.16f * kotlin.math.sin(kotlin.math.PI.toFloat() * t)
        // the popped calyx: flips up and away, fading
        if (cap > 0f && cap < 1f) Item(box, { restX - 0.02f * cap }, { restY - 0.12f * cap }, alpha = { 1f - cap }, rotation = { -140f * cap }) {
            Canvas(Modifier.fillMaxSize()) {
                paperStrawberrySide((size.width - bw.toPx()) / 2f, size.height, bw.toPx(), capped = true, body = false)
            }
        }
        val sc = if (gone) 1f - 0.4f * t else if (i == next && onTap != null) pulse.value else 1f
        Item(box, { x }, { y }, alpha = { if (t > 0.88f) ((1f - t) / 0.12f).coerceIn(0f, 1f) else 1f }, rotation = { 300f * t }, scale = { sc }) {
            Box(
                Modifier.fillMaxSize().onGloballyPositioned { c ->
                    val pos = c.positionInWindow()
                    onTarget?.invoke(i, Offset(pos.x + c.size.width / 2f, pos.y + c.size.height / 2f))
                }.let { m ->
                    if (onTap == null || gone) m
                    else m.clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { onTap(i) }
                },
            ) {
                Canvas(Modifier.fillMaxSize()) {
                    paperStrawberrySide((size.width - bw.toPx()) / 2f, size.height, bw.toPx(), capped = !gone)
                }
            }
        }
    }
    val count = hopped.size
    if (count > 0) KitchenNumeral(count.toString(), bowl, landscape, key = count)
}

/**
 * test40: the fork finale's own stir. Rory's fork stands in the bowl; he stirs by moving his
 * finger round and round over it -- the accumulated angle of his finger about the bowl's centre
 * is what counts (wobbly, partial, either direction all count; about 2.5 circles finishes it).
 * A plain tap gives a small swirl but never finishes it. A circular arrow and a hand circling
 * it hint until his first touch; ~4 s with no touch and Rory stirs it himself, so it can never
 * get stuck. [onDone] gets true when he finished it himself.
 */
@Composable
private fun BoxWithConstraintsScope.FruitStirOverlay(landscape: Boolean, onDone: (Boolean) -> Unit, onTarget: ((Int, Offset) -> Unit)?) {
    val density = LocalDensity.current
    val wPx = constraints.maxWidth.toFloat()
    val hPx = constraints.maxHeight.toFloat()
    val bb = KitchenLayout.propBox(Prop.FRUIT_BOWL, landscape, kitchenPropSize(Prop.FRUIT_BOWL, landscape), maxWidth.value, maxHeight.value)
    val bl = bb.l * wPx
    val bt = bb.t * hPx
    val bwp = (bb.r - bb.l) * wPx
    val bhp = (bb.b - bb.t) * hPx
    val rimTopF = KitchenLayout.BOWL_INNER_RIM_TOP
    val rimHF = KitchenLayout.BOWL_INNER_RIM_HEIGHT
    // test44: Rory's Fruit Salad stirs in a big top-down view of the bowl (the fruit really
    // inside it, swirling round with the fork); the cake keeps the side view.
    val topDown = FruitScene.topDown.value
    // test49: an upright phone gets a slightly smaller bowl pushed to the right edge, so the
    // close-up never covers Rory's eyes and mouth (it hid half his face in test48).
    val upright = wPx < hPx * 0.75f
    val tdD = if (upright) wPx * 0.4f else minOf(hPx * 0.66f, wPx * 0.44f)
    val zone = if (topDown) tdD * 1.15f else maxOf(bwp * 1.8f, with(density) { 220.dp.toPx() })
    // test46: on a short phone the popup sits further right, clear of Rory's body and face
    val c = if (topDown && upright) Offset(wPx - zone / 2f - with(density) { 4.dp.toPx() }, hPx * 0.54f)
        else if (topDown) Offset((wPx * (if (maxHeight < 480.dp) 0.73f else 0.64f)).coerceIn(tdD * 0.6f, wPx - tdD * 0.6f), hPx * 0.54f) else Offset(bl + bwp / 2f, bt + bhp * (rimTopF + rimHF * 0.5f))
    var fingerPx by remember { mutableStateOf<Offset?>(null) }
    if (topDown) Box(Modifier.offset { IntOffset((c.x - zone / 2f).roundToInt(), (c.y - zone / 2f).roundToInt()) }.size(with(density) { zone.toDp() })) {
        TopDownBowl(FruitScene.inBowl.value, { FruitStir.swirl.floatValue }, { fingerPx })
    }
    val goal = 2.5f * 2f * PI.toFloat()
    var progress by remember { mutableStateOf(0f) }
    var touched by remember { mutableStateOf(false) }
    var touchKey by remember { mutableStateOf(0) }
    var holding by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf(false) }
    var logged by remember { mutableStateOf(0) }
    val doneCb by androidx.compose.runtime.rememberUpdatedState(onDone)
    androidx.compose.runtime.DisposableEffect(Unit) {
        FruitStir.live.value = true
        onDispose { FruitStir.live.value = false; FruitStir.finger.value = null }
    }
    fun finish(byChild: Boolean) {
        if (done) return
        done = true
        FruitStir.finger.value = null
        println("KITCHEN stir done by=${if (byChild) "child" else "rory"} progress=${(progress / goal * 100).roundToInt()}")
        doneCb(byChild)
    }
    androidx.compose.runtime.LaunchedEffect(touchKey) {
        kotlinx.coroutines.delay(4000)
        if (done || holding) return@LaunchedEffect
        println("KITCHEN stir autohelp")
        FruitStir.finger.value = null
        val start = FruitStir.swirl.floatValue
        val a = Animatable(0f)
        a.animateTo(1f, tween(2200)) { FruitStir.swirl.floatValue = start + value * 2f * PI.toFloat() * 1.5f }
        finish(false)
    }
    val spin = rememberInfiniteTransition(label = "stirHint").animateFloat(0f, 2f * PI.toFloat(), infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart), label = "sp")
    val pulse = rememberInfiniteTransition(label = "stirPulse").animateFloat(0.5f, 1f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "pp")
    Box(
        Modifier.offset { IntOffset((c.x - zone / 2f).roundToInt(), (c.y - zone / 2f).roundToInt()) }.size(with(density) { zone.toDp() })
            .onGloballyPositioned { cc ->
                val p = cc.positionInWindow()
                onTarget?.invoke(0, Offset(p.x + cc.size.width / 2f, p.y + cc.size.height / 2f))
                if (logged == 0 && !touched) println("KITCHEN stir zone=${(p.x + cc.size.width / 2f).roundToInt()},${(p.y + cc.size.height / 2f).roundToInt()} r=${with(density) { (zone * 0.3f).toDp().value.roundToInt() }} hit=${with(density) { (zone / 2f).toDp().value.roundToInt() }}")
            }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    touched = true
                    holding = true
                    touchKey++
                    val ctr = Offset(zone / 2f, zone / 2f)
                    fun setFinger(p: Offset) {
                        fingerPx = p
                        val gx = p.x - zone / 2f + c.x
                        val gy = p.y - zone / 2f + c.y
                        FruitStir.finger.value = Offset(((gx - bl) / bwp).coerceIn(0.2f, 0.8f), ((gy - bt) / bhp).coerceIn(rimTopF + rimHF * 0.1f, rimTopF + rimHF * 0.9f))
                    }
                    setFinger(down.position)
                    FruitStir.swirl.floatValue += 0.5f
                    var prev = down.position
                    while (!done) {
                        val ev = awaitPointerEvent()
                        val ch = ev.changes.firstOrNull() ?: break
                        if (!ch.pressed) break
                        val p = ch.position
                        val r = (p - ctr).getDistance()
                        if (r > 6.dp.toPx() && (prev - ctr).getDistance() > 6.dp.toPx()) {
                            var d = kotlin.math.atan2(p.y - ctr.y, p.x - ctr.x) - kotlin.math.atan2(prev.y - ctr.y, prev.x - ctr.x)
                            if (d > PI.toFloat()) d -= 2f * PI.toFloat()
                            if (d < -PI.toFloat()) d += 2f * PI.toFloat()
                            val dd = kotlin.math.abs(d).coerceAtMost(0.8f)
                            progress += dd
                            FruitStir.swirl.floatValue += dd
                            val q = (progress / goal * 4f).toInt()
                            if (q > logged) { logged = q; println("KITCHEN stir progress=${q * 25}") }
                        }
                        ch.consume()
                        prev = p
                        setFinger(p)
                        if (progress >= goal) finish(true)
                    }
                    FruitStir.finger.value = null
                    fingerPx = null
                    holding = false
                    touchKey++
                }
            },
    ) {
        if (!touched && !done) Canvas(Modifier.fillMaxSize()) {
            val r = size.width * 0.3f
            val ctr = Offset(size.width / 2f, size.height / 2f)
            val col = Color(0xFFE65100).copy(alpha = 0.55f + 0.45f * pulse.value)
            drawArc(col, 20f, 300f, false, ctr - Offset(r, r * 0.6f), Size(r * 2f, r * 1.2f), style = Stroke(size.width * 0.025f, cap = StrokeCap.Round))
            // arrowhead at the arc's end (20 degrees)
            val endA = 20f * PI.toFloat() / 180f
            val e = ctr + Offset(cos(endA) * r, sin(endA) * r * 0.6f)
            drawLine(col, e, e + Offset(-size.width * 0.05f, size.width * 0.01f), size.width * 0.025f, cap = StrokeCap.Round)
            drawLine(col, e, e + Offset(size.width * 0.005f, -size.width * 0.05f), size.width * 0.025f, cap = StrokeCap.Round)
            val hp = ctr + Offset(cos(spin.value) * r, sin(spin.value) * r * 0.6f)
            paperPointingHandDown(hp - Offset(0f, size.width * 0.06f), size.width * 0.12f, pulse.value)
        }
    }
}

/** K6: a big numeral that pops up above [box] (scene fractions), counting as it changes. */
@Composable
private fun BoxWithConstraintsScope.KitchenNumeral(text: String, box: KitchenLayout.Rect, landscape: Boolean, key: Any = text) {
    val pop = remember(key) { Animatable(0.3f) }
    LaunchedEffect(key) { pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 300f)) }
    val size = minOf(maxWidth * 0.12f, maxHeight * 0.16f, 120.dp)
    val cx = (box.l + box.r) / 2f
    // Above the prop itself (props stand on the counter line, box.t), never over it.
    val propH = (minOf(maxWidth, maxHeight) * kitchenPropSize(Prop.BATTER, landscape)) / maxHeight
    val cy = (box.t - propH * 1.15f - (size / maxHeight) * 0.5f).coerceAtLeast(0.08f)
    Item(size, { cx }, { cy }, scale = { pop.value }) {
        Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.92f), CircleShape), contentAlignment = Alignment.Center) {
            Text(text, fontSize = (size.value * 0.6f).sp, fontWeight = FontWeight.Black, color = Color(0xFFE65100))
        }
    }
}

/** K7: a small drawn cartoon hand (palm, thumb, one extended index finger pointing down the way
 * it's swiping), [unit]-sized about its own palm, at [alpha] -- the butter-cutting step's own
 * one-time swipe hint ([KitchenCutOverlay]), in place of a bare sweeping dot: a child who can't
 * read the caption beside the line reads "a hand, dragging down" far more clearly than a dot. */
private fun DrawScope.paperPointingHandDown(center: Offset, unit: Float, alpha: Float) {
    if (alpha <= 0f) return
    // test48: Rory's own paper-robot hand (tan cardboard like his body, three boxy fingers,
    // cyan cuff + rivet, white cut-out edge), finger pointing down at [center].
    val w = unit * 1.5f
    val h = unit * 2f
    rotate(180f, pivot = center) {
        drawRoryHandAt(Offset(center.x - w / 2f, center.y - h * 0.1f), w, h, alpha)
    }
}

private fun DrawScope.drawRoryHandAt(o: Offset, w: Float, h: Float, alpha: Float) =
    com.zeronolidge.speechapp.ui.components.drawRoryHandOn(this, o, w, h, alpha)

/** K6: the swipe-to-cut step: a glowing dotted line over the butter, a one-time hand-swipe hint,
 * and a rounded wooden toy knife that follows the finger only while cutting. Any drag of at least
 * [KitchenCut.THRESHOLD_DP] counts, any direction; a tap on the line is the backup. */
@Composable
private fun BoxWithConstraintsScope.KitchenCutOverlay(landscape: Boolean, onCut: () -> Unit, onTarget: ((Int, Offset) -> Unit)?) {
    val box = KitchenLayout.butterBox(landscape)
    val density = LocalDensity.current
    val wPx = constraints.maxWidth.toFloat()
    val hPx = constraints.maxHeight.toFloat()
    val cx = (box.l + box.r) / 2f * wPx
    val butter = with(density) { (minOf(maxWidth, maxHeight) * kitchenPropSize(Prop.BUTTER, landscape)).toPx() }
    val cy = box.t * hPx - butter * 0.35f
    val zone = butter * 1.4f
    var done by remember { mutableStateOf(false) }
    var knife by remember { mutableStateOf<Offset?>(null) }
    var dragged by remember { mutableStateOf(0f) }
    val glow = rememberInfiniteTransition(label = "cutGlow").animateFloat(0.45f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "g")
    val hint = remember { Animatable(0f) }
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(600); hint.animateTo(1f, tween(1300)) }
    // The knife stays visible above the dotted line from the start, and follows his finger or tap.
    fun fire() { if (!done) { done = true; onCut() } }
    Box(
        Modifier.offset { IntOffset((cx - zone / 2f).roundToInt(), (cy - zone / 2f).roundToInt()) }.size(with(density) { zone.toDp() })
            .onGloballyPositioned { c ->
                val pos = c.positionInWindow()
                onTarget?.invoke(0, Offset(pos.x + c.size.width / 2f, pos.y + c.size.height / 2f))
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { knife = it; dragged = 0f },
                    onDragEnd = {
                        if (!done && dragged >= 16f * density.density) fire()
                        knife = null
                    },
                    onDragCancel = { knife = null },
                ) { change, amount ->
                    knife = change.position
                    dragged += amount.getDistance()
                    if (dragged >= 24f * density.density || KitchenCut.crossed(dragged, density.density)) fire()
                }
            }
            .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) {
                knife = Offset(zone * KitchenButter.cutXInOverlay(), zone * 0.58f); fire()
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            if (!done) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(size.width * 0.05f, size.width * 0.04f))
                val cutX = size.width * KitchenButter.cutXInOverlay()
                val top = Offset(cutX, size.height * 0.18f)
                val bot = Offset(cutX, size.height * 0.85f)
                drawLine(Color(0xFFFFF59D).copy(alpha = 0.65f * glow.value), top, bot, size.width * 0.06f, cap = StrokeCap.Round)
                drawLine(Color(0xFFE65100).copy(alpha = glow.value), top, bot, size.width * 0.025f, cap = StrokeCap.Round, pathEffect = dash)
            }
            // Friendly butter knife is always visible above the dashed line from the start of the step
            val k = knife ?: Offset(size.width * KitchenButter.cutXInOverlay(), size.height * (0.28f + 0.04f * glow.value))
            val bladeW = size.width * 0.085f
            drawLine(Color(0xFFE0E0E0), k.copy(y = k.y + size.height * 0.02f), k.copy(y = k.y - size.height * 0.18f), bladeW, cap = StrokeCap.Round)
            drawLine(Color(0xFF90A4AE), k.copy(y = k.y + size.height * 0.02f), k.copy(y = k.y - size.height * 0.18f), bladeW * 0.35f, cap = StrokeCap.Round)
            drawLine(Color(0xFF8D6E63), k.copy(y = k.y - size.height * 0.20f), k.copy(y = k.y - size.height * 0.35f), bladeW * 0.78f, cap = StrokeCap.Round)
            val h = hint.value
            if (!done && knife == null && h > 0f && h < 1f) {
                val p = Offset(size.width * KitchenButter.cutXInOverlay() + size.width * 0.06f, size.height * (0.20f + 0.55f * h))
                val a = kotlin.math.sin(kotlin.math.PI.toFloat() * h)
                paperPointingHandDown(p, size.width * 0.20f, a)
            }
        }
    }
}

/** A chunky, friendly fruit cutter (Rory's Fruit Salad's own "no sharp blade" slicer, K2's ask,
 * same spirit as [KitchenCutOverlay]'s rounded wooden butter knife): a wide rounded paddle on a
 * short handle, drawn horizontally (the banana's own swipe line runs left-right, not up-down like
 * the butter's), always visible above the dashed line from the start of the step -- a child who
 * can't read "Swipe to slice!" reads a cutter sitting right there far more clearly than a bare
 * dashed line. [center] is where it rests (or follows the finger while dragging). */
private fun DrawScope.paperFruitCutter(center: Offset, unit: Float) {
    val paddleW = unit * 0.85f
    val paddleH = unit * 0.3f
    val paddleLeft = center.x - paddleW / 2f
    val paddleTop = center.y - paddleH / 2f
    val corner = CornerRadius(paddleH / 2f)
    drawRoundRect(Color(0xFFE0E0E0), Offset(paddleLeft, paddleTop), Size(paddleW, paddleH), corner)
    drawRoundRect(Color(0xFF90A4AE), Offset(paddleLeft, paddleTop), Size(paddleW, paddleH * 0.4f), corner)
    val handleW = unit * 0.22f
    val handleH = unit * 0.22f
    drawRoundRect(
        Color(0xFF8D6E63),
        Offset(center.x - handleW / 2f, center.y + paddleH / 2f - unit * 0.03f),
        Size(handleW, handleH),
        CornerRadius(handleW * 0.3f),
    )
}

/**
 * Rory's Fruit Salad's own swipe-to-slice step ([KitchenFlow.SWIPE]): a glowing dashed line over
 * the banana on its plate (the ingredient station), a forgiving gesture -- any drag of at least
 * [FruitSwipe.THRESHOLD_DP] (K-fruit9: much shorter than the butter-cutting step's own
 * [KitchenCut.THRESHOLD_DP], since a real screenshot showed only a long swipe actually slicing
 * it), any direction, or a plain tap (always the backup, never gated behind any delay), counts --
 * with a chunky cutter ([paperFruitCutter], no sharp blade) always visible beside the banana, and
 * a pulsing paper hand hinting the swipe until the first touch.
 */
@Composable
private fun BoxWithConstraintsScope.FruitSliceOverlay(landscape: Boolean, onSlice: () -> Unit, onTarget: ((Int, Offset) -> Unit)?) {
    val box = KitchenLayout.ingredientBox(landscape)
    val density = LocalDensity.current
    val wPx = constraints.maxWidth.toFloat()
    val hPx = constraints.maxHeight.toFloat()
    val cx = (box.l + box.r) / 2f * wPx
    val bananaUnit = with(density) { (minOf(maxWidth, maxHeight) * kitchenPropSize(Prop.BANANA, landscape)).toPx() }
    val cy = box.t * hPx - bananaUnit * 0.4f
    // K-fruit8: a single tap or a short swipe anywhere on (or near) the banana slices it.
    val zone = maxOf(bananaUnit * 1.9f, with(density) { 140.dp.toPx() })
    var done by remember { mutableStateOf(false) }
    var cutter by remember { mutableStateOf<Offset?>(null) }
    var dragged by remember { mutableStateOf(0f) }
    val glow = rememberInfiniteTransition(label = "sliceGlow").animateFloat(0.45f, 1f, infiniteRepeatable(tween(700), RepeatMode.Reverse), label = "g")
    // K-fruit9: a hand that keeps pulsing (not a one-shot fade like the butter's own hint) until
    // the first touch, so a child who doesn't notice the dashed line right away still gets a
    // steady hint, not just a brief flash.
    val handPulse = rememberInfiniteTransition(label = "sliceHandPulse").animateFloat(0.4f, 1f, infiniteRepeatable(tween(650), RepeatMode.Reverse), label = "hp")
    androidx.compose.runtime.LaunchedEffect(Unit) { BananaCuts.intValue = 0; println("KITCHEN slicezone size=${with(density) { zone.toDp().value.roundToInt() }}") }
    var cutThisDrag by remember { mutableStateOf(false) }
    fun fire() {
        if (done) return
        BananaCuts.intValue = (BananaCuts.intValue + 1).coerceAtMost(4)
        println("KITCHEN slicecut n=${BananaCuts.intValue}")
        if (BananaCuts.intValue >= 4) { done = true; onSlice() }
    }
    Box(
        Modifier.offset { IntOffset((cx - zone / 2f).roundToInt(), (cy - zone / 2f).roundToInt()) }.size(with(density) { zone.toDp() })
            .onGloballyPositioned { c ->
                val pos = c.positionInWindow()
                onTarget?.invoke(0, Offset(pos.x + c.size.width / 2f, pos.y + c.size.height / 2f))
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { cutter = it; dragged = 0f; cutThisDrag = false },
                    onDragEnd = {
                        if (!done && !cutThisDrag && dragged >= FruitSwipe.THRESHOLD_DP * density.density) fire()
                        cutter = null
                    },
                    onDragCancel = { cutter = null },
                ) { change, amount ->
                    cutter = change.position
                    dragged += amount.getDistance()
                    if (!cutThisDrag && FruitSwipe.crossed(dragged, density.density)) { cutThisDrag = true; fire() }
                }
            }
            .clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) {
                fire()
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            if (!done) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(size.width * 0.05f, size.width * 0.04f))
                val left = Offset(size.width * 0.18f, size.height * 0.62f)
                val right = Offset(size.width * 0.82f, size.height * 0.62f)
                // test47: softer cut guide so the demo hand isn't washed out
                drawLine(Color(0xFFFFF59D).copy(alpha = 0.35f * glow.value), left, right, size.width * 0.04f, cap = StrokeCap.Round)
                drawLine(Color(0xFFE65100).copy(alpha = 0.75f * glow.value), left, right, size.width * 0.02f, cap = StrokeCap.Round, pathEffect = dash)
            }
            // The chunky cutter is always visible above the dashed line, following the finger
            // only while a drag is in progress.
            // test40: the cutter only appears under his finger while he swipes (never floating)
            cutter?.let { paperFruitCutter(it, size.width * 0.5f) }
            if (!done && cutter == null) {
                val p = Offset(size.width * 0.3f, size.height * 0.62f)
                rotate(-90f, p) { paperPointingHandDown(p, size.width * 0.16f, handPulse.value) }
            }
        }
    }
}

/**
 * Rory's Fruit Salad's drag-to-bowl step ([KitchenFlow.DRAG]; K-fruit9: drag-first, tap only as a
 * fallback -- it used to be the other way round, which read as "drag" but worked like a plain
 * tap): four big banana slices sit on the plate, each with a generous touch target (>= 88dp on
 * an iPad-sized screen, never overlapping). Any small nudge ([FruitDrag.THRESHOLD_DP], any
 * direction -- deliberately lenient, not just "toward the bowl") on or near a slice sends it
 * hopping in an arc into the bowl at once, the same as [FruitSliceOverlay]'s own short swipe.
 * A plain tap only works once [FruitDrag.FALLBACK_DELAY_MS] has passed with no drag at all (reset
 * every time a slice is sent, so each new slice gets its own fallback window); the next slice
 * pulses the moment that fallback opens, so a child who hasn't found the drag yet still gets a
 * clear hint. Drawn (non-interactive) whenever the slices are out, so the "Four!" count beat shows
 * the very same big slices.
 */
@Composable
private fun BoxWithConstraintsScope.FruitDragOverlay(landscape: Boolean, onTap: ((Int) -> Unit)?, sent: Set<Int>, onTarget: ((Int, Offset) -> Unit)?) {
    val density = LocalDensity.current
    val wPx = constraints.maxWidth.toFloat()
    val hPx = constraints.maxHeight.toFloat()
    val bowl = KitchenLayout.bowlBox(landscape)
    val bananaBox = KitchenLayout.propBox(Prop.BANANA, landscape, kitchenPropSize(Prop.BANANA, landscape), maxWidth.value, maxHeight.value)
    val plateCx = (bananaBox.l + bananaBox.r) / 2f * wPx
    val plateCy = (bananaBox.t + (bananaBox.b - bananaBox.t) * (KitchenLayout.BANANA_PLATE_TOP + KitchenLayout.BANANA_PLATE_HEIGHT * 0.5f)) * hPx
    // >= 88dp on a screen big enough to be an iPad, same floor as before.
    val zone = with(density) { (if (maxWidth < 500.dp) 56.dp else if (maxHeight < 500.dp) 64.dp else 88.dp).toPx() }
    val cols = if (zone * 4f <= wPx * 0.6f) 4 else 2
    val rows = 4 / cols
    val gridW = zone * cols
    val gridH = zone * rows
    val gx = (plateCx - gridW / 2f).coerceIn(0f, wPx - gridW)
    val gy = (plateCy - gridH + zone / 2f).coerceIn(0f, hPx - gridH)
    val centers = (0 until 4).map { i -> Offset(gx + zone * (i % cols + 0.5f), gy + zone * (i / cols + 0.5f)) }
    val target = Offset((bowl.l + bowl.r) / 2f * wPx, (bowl.t + (bowl.b - bowl.t) * 0.55f) * hPx)
    val hops = remember { List(4) { Animatable(0f) } }
    // test37: slices fly only once the story has counted them (see `sent`); any touch counts --
    // a ~40dp nudge in any direction, or a plain tap, no waiting.
    for (i in 0 until 4) {
        val isSent = i in sent
        LaunchedEffect(isSent) { if (isSent) hops[i].animateTo(1f, tween(520)) else hops[i].snapTo(0f) }
    }
    val fallbackReady = onTap != null
    val pulse = rememberInfiniteTransition(label = "slicePulse").animateFloat(1f, 1.18f, infiniteRepeatable(tween(520), RepeatMode.Reverse), label = "p")
    val onTapNow = androidx.compose.runtime.rememberUpdatedState(onTap)
    val sentNow = androidx.compose.runtime.rememberUpdatedState(sent)
    fun send(at: Offset) {
        val cb = onTapNow.value ?: return
        val pick = centers.indices.filter { it !in sentNow.value }.minByOrNull { (centers[it] - at).getDistance() } ?: return
        cb(pick)
    }
    // test45: one big swipe/tap zone over all the slices (>= 120dp each way), snapping to the
    // nearest slice still on the plate.
    val pad = maxOf(zone * 0.6f, (with(density) { 124.dp.toPx() } - gridH) / 2f)
    LaunchedEffect(Unit) { with(density) { println("KITCHEN dragzone w=${(gridW + pad * 2f).toDp().value.roundToInt()} h=${(gridH + pad * 2f).toDp().value.roundToInt()} snap=nearest") } }
    Box(
        Modifier.offset { IntOffset((gx - pad).roundToInt(), (gy - pad).roundToInt()) }
            .size(with(density) { (gridW + pad * 2f).toDp() }, with(density) { (gridH + pad * 2f).toDp() })
            .pointerInput(Unit) {
                // test37: real iPad touch -- fire on the finger's very first contact (a tap, a
                // nudge, a drag, even a gesture the browser later cancels all count), using the
                // LATEST `sent` set via sendNow so the gesture never picks a stale slice.
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    send(Offset(down.position.x + gx - pad, down.position.y + gy - pad))
                    down.consume()
                    while (true) {
                        val event = awaitPointerEvent()
                        event.changes.forEach { it.consume() }
                        if (event.changes.none { it.pressed }) break
                    }
                }
            },
    )
    centers.forEachIndexed { i, c ->
        Box(
            Modifier.offset { IntOffset((c.x - zone / 2f).roundToInt(), (c.y - zone / 2f).roundToInt()) }.size(with(density) { zone.toDp() })
                .onGloballyPositioned { lc ->
                    val pos = lc.positionInWindow()
                    onTarget?.invoke(i, Offset(pos.x + lc.size.width / 2f, pos.y + lc.size.height / 2f))
                },
        )
    }
    val nextHint = centers.indices.firstOrNull { it !in sent }
    Canvas(Modifier.fillMaxSize()) {
        centers.forEachIndexed { i, c ->
            val t = hops[i].value
            if (t >= 1f) return@forEachIndexed
            val p = Offset(c.x + (target.x - c.x) * t, c.y + (target.y - c.y) * t - sin(t * PI.toFloat()) * zone * 1.6f)
            val sc = (1f - 0.45f * t) * (if (fallbackReady && i == nextHint && t == 0f) pulse.value else 1f)
            val r = zone * 0.40f * sc
            if (fallbackReady && i == nextHint && t == 0f) drawCircle(Color(0xFFFFF59D).copy(alpha = 0.7f), r * 1.35f, p)
            // test47: solid banana coins (no apple-like seed ring)
            paperCircle(Color(0xFFFFF3C4), r, p)
            drawCircle(Color(0xFFE8B74B), r, p, style = Stroke(2.dp.toPx()))
            drawOval(Color(0xFFFFF8E1), p - Offset(r * 0.35f, r * 0.2f), Size(r * 0.55f, r * 0.35f))
        }
    }
}

// ------------------------------------------------------------------ Bruno's Birthday Cake (test41)

/** Bruno's Birthday Cake (test41): what the cake story's own props show right now. Set by
 * VoiceStory.kt from which step he's on (same idea as [FruitStir]), read only while drawing. */
object CakeScene {
    val pouring = mutableStateOf(false)
    val flourIn = mutableStateOf(false)
    val mixed = mutableStateOf(false)
    val baking = mutableStateOf(false)
    val baked = mutableStateOf(false)
    val lit = mutableStateOf(false)
    val blown = mutableStateOf(false)
    val nosePuff = mutableStateOf(false)
    /** test42: Rory's demo puff -- the flames lean hard over without going out. */
    val gust = mutableStateOf(false)
    /** test45: the cake's own centre (window px), for the blow button centred under it. */
    val cakeAt = mutableStateOf(Offset(-1f, -1f))
    fun reset() {
        gust.value = false
        pouring.value = false; flourIn.value = false; mixed.value = false; baking.value = false
        baked.value = false; lit.value = false; blown.value = false; nosePuff.value = false
    }
}

/** The flour bag: a paper sack with a drawn wheat ear on its label (no letters), tipping over
 * and pouring a white stream to its left (into the bowl) once tapped. */
@Composable
private fun FlourBagArt() {
    val pouring = CakeScene.pouring.value
    val poured = CakeScene.flourIn.value
    val still = LocalReduceMotion.current
    val tip by animateFloatAsState(if (pouring) 1f else 0f, tween(if (still) 0 else 450), label = "flourTip")
    val fall = rememberInfiniteTransition(label = "flourFall").animateFloat(0f, 1f, infiniteRepeatable(tween(700, easing = LinearEasing), RepeatMode.Restart), label = "ff")
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        rotate(-38f * tip, pivot = Offset(w * 0.24f, h * 0.97f)) {
            val bag = Path().apply {
                moveTo(w * 0.26f, h * 0.30f)
                lineTo(w * 0.74f, h * 0.30f)
                lineTo(w * 0.78f, h * 0.97f)
                lineTo(w * 0.22f, h * 0.97f)
                close()
            }
            paperPath(bag, Color(0xFFF3E7CF))
            drawPath(bag, Color(0xFFB79B6B), style = Stroke(1.6.dp.toPx()))
            // the folded-over top
            paperRect(Color(0xFFE2CFA6), Offset(w * 0.25f, h * 0.24f), Size(w * 0.50f, h * 0.09f))
            drawRect(Color(0xFFB79B6B), Offset(w * 0.25f, h * 0.24f), Size(w * 0.50f, h * 0.09f), style = Stroke(1.4.dp.toPx()))
            if (!poured) paperOval(Color.White, Offset(w * 0.32f, h * 0.18f), Size(w * 0.36f, h * 0.09f))
            // the label: a whole wheat ear, well inside the bag (never cut off at an edge)
            val lx = w * 0.33f
            val ly = h * 0.46f
            val lw = w * 0.34f
            val lh = h * 0.36f
            paperRoundRect(Color(0xFFFFFBF2), Offset(lx, ly), Size(lw, lh), CornerRadius(w * 0.04f))
            drawRoundRect(Color(0xFFD9A441), Offset(lx, ly), Size(lw, lh), CornerRadius(w * 0.04f), style = Stroke(1.4.dp.toPx()))
            val cx = lx + lw / 2f
            drawLine(Color(0xFFB07D1E), Offset(cx, ly + lh * 0.92f), Offset(cx, ly + lh * 0.16f), 2.dp.toPx(), cap = StrokeCap.Round)
            for (k in 0 until 4) {
                val gy = ly + lh * (0.22f + 0.16f * k)
                val gw = lw * 0.16f
                val gh = lh * 0.11f
                rotate(-30f, pivot = Offset(cx, gy)) { drawOval(Color(0xFFE0A93A), Offset(cx - gw, gy - gh / 2f), Size(gw, gh)) }
                rotate(30f, pivot = Offset(cx, gy)) { drawOval(Color(0xFFE0A93A), Offset(cx, gy - gh / 2f), Size(gw, gh)) }
            }
            drawOval(Color(0xFFE0A93A), Offset(cx - lw * 0.05f, ly + lh * 0.08f), Size(lw * 0.1f, lh * 0.13f))
        }
        if (pouring && tip > 0.6f) {
            // the white stream, from the tipped bag's mouth down-left into the bowl
            val from = Offset(w * 0.02f, h * 0.36f)
            val to = Offset(-w * 0.9f, h * 0.85f)
            val ctl = Offset(-w * 0.45f, h * 0.15f)
            for (k in 0 until 14) {
                val t = ((k / 14f) + fall.value) % 1f
                val u = 1f - t
                val p = from * (u * u) + ctl * (2f * u * t) + to * (t * t)
                val r = w * (0.05f + 0.02f * t)
                drawCircle(Color.White, r, p)
                drawCircle(Color(0xFFE6DDCB), r, p, style = Stroke(1.dp.toPx()))
            }
        }
    }
}

/** The mixing bowl (the same grounded bowl shape as the fruit salad's): empty at the start, a
 * white flour mound once poured (flour only — no egg yolk), then smooth batter while (and after)
 * he stirs; a wooden spoon follows his finger during the stir (the shared [FruitStir] state). */
@Composable
private fun CakeBowlArt() {
    val flourIn = CakeScene.flourIn.value
    val mixed = CakeScene.mixed.value
    val stirLive = FruitStir.live.value
    val swirl = if (stirLive) FruitStir.swirl.floatValue else 0f
    val finger = FruitStir.finger.value
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val body = Path().apply {
            moveTo(w * 0.1f, h * KitchenLayout.BOWL_RIM_Y)
            quadraticTo(w * 0.5f, h * KitchenLayout.BOWL_OUTER_CONTROL_Y, w * 0.9f, h * KitchenLayout.BOWL_RIM_Y)
            quadraticTo(w * 0.5f, h * KitchenLayout.BOWL_INNER_CONTROL_Y, w * 0.1f, h * KitchenLayout.BOWL_RIM_Y)
            close()
        }
        paperPath(body, Color(0xFFE3F2FD))
        drawPath(body, Color(0xFF9EB8CC), style = Stroke(2.dp.toPx()))
        val rimTop = h * KitchenLayout.BOWL_INNER_RIM_TOP
        val rimH = h * KitchenLayout.BOWL_INNER_RIM_HEIGHT
        val rimMid = rimTop + rimH / 2f
        paperOval(Color(0xFFFFFDF7), Offset(w * 0.06f, rimTop), Size(w * 0.88f, rimH))
        drawOval(Color(0xFFB0C4D4), Offset(w * 0.06f, rimTop), Size(w * 0.88f, rimH), style = Stroke(1.5.dp.toPx()))
        val inside = Path().apply {
            addOval(Rect(Offset(w * 0.08f, rimTop + rimH * 0.04f), Size(w * 0.84f, rimH * 0.92f)))
            addRect(Rect(w * 0.13f, 0f, w * 0.87f, rimMid))
        }
        clipPath(inside) {
            if (mixed || stirLive) {
                drawOval(Color(0xFFF2D49B), Offset(w * 0.08f, rimTop + rimH * 0.12f), Size(w * 0.84f, rimH * 0.84f))
                // the swirl in the batter turns as he stirs
                val c = Offset(w * 0.5f, rimMid + rimH * 0.08f)
                for (k in 0 until 3) {
                    val a0 = swirl * 57.3f + k * 120f
                    drawArc(Color(0xFFDDB46E), a0, 80f, false, c - Offset(w * (0.12f + 0.08f * k), rimH * (0.12f + 0.07f * k)),
                        Size(w * (0.24f + 0.16f * k), rimH * (0.24f + 0.14f * k)), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                }
                if (stirLive && !mixed) {
                    // a few white flour flecks still being mixed in
                    for (k in 0 until 5) {
                        val a = swirl + k * 1.3f
                        drawCircle(Color.White, w * 0.022f, Offset(w * 0.5f + cos(a) * w * 0.22f, rimMid + sin(a) * rimH * 0.25f))
                    }
                }
            } else {
                // test47: empty bowl at the flour step; flour is the only thing in it until mix.
                // Never a premature egg yolk (that taught the wrong recipe order).
                drawOval(Color(0xFFFFFFF2), Offset(w * 0.1f, rimTop + rimH * 0.2f), Size(w * 0.8f, rimH * 0.7f))
                if (flourIn) {
                    val mound = Path().apply {
                        moveTo(w * 0.22f, rimMid + rimH * 0.28f)
                        quadraticTo(w * 0.5f, rimTop - rimH * 0.45f, w * 0.78f, rimMid + rimH * 0.28f)
                        close()
                    }
                    paperPath(mound, Color(0xFFFBF8F1))
                    drawPath(mound, Color(0xFFE6DDCB), style = Stroke(1.2.dp.toPx()))
                }
            }
        }
        val ovL = w * 0.06f
        val ovR = w * 0.94f
        val lipPath = Path().apply {
            moveTo(ovL, rimMid)
            quadraticTo(w * 0.5f, rimTop + rimH * 1.5f, ovR, rimMid)
            quadraticTo(w * 0.5f, rimMid + rimH * 0.75f, ovL, rimMid)
            close()
        }
        paperPath(lipPath, Color(0xFFE3F2FD))
        drawArc(Color(0xFFB0C4D4), 0f, 180f, false, Offset(ovL, rimTop), Size(ovR - ovL, rimH), style = Stroke(1.5.dp.toPx()))
        if (stirLive) {
            val tip = if (finger != null) Offset(w * finger.x, h * finger.y)
                else Offset(w * 0.5f + cos(swirl) * w * 0.2f, rimMid + sin(swirl) * rimH * 0.28f)
            val top = tip + Offset(w * 0.34f, -h * 0.6f)
            drawLine(Color(0xFF8D6E63), tip, top, w * 0.05f, cap = StrokeCap.Round)
            drawLine(Color(0xFFBCAAA4), tip, top, w * 0.02f, cap = StrokeCap.Round)
            drawOval(Color(0xFF8D6E63), tip - Offset(w * 0.06f, h * 0.035f), Size(w * 0.12f, h * 0.07f))
        }
    }
}

/** The one-tap oven: a red paper oven with a window and a timer dial. Once tapped ([CakeScene.baking])
 * the window glows, the dial fills, "ding" (sparks by the dial), and a cake shows through the
 * window -- a bit small at first, then (after a second little bake) just right. */
@Composable
private fun OvenArt() {
    val baking = CakeScene.baking.value
    val baked = CakeScene.baked.value
    val still = LocalReduceMotion.current
    val prog = remember { Animatable(0f) }
    LaunchedEffect(baking, baked) {
        when {
            baked -> prog.snapTo(1f)
            baking -> { prog.snapTo(0f); prog.animateTo(1f, tween(if (still) 0 else 6500, easing = LinearEasing)) }
            else -> prog.snapTo(0f)
        }
    }
    val pulse = rememberInfiniteTransition(label = "ovenGlow").animateFloat(0.6f, 1f, infiniteRepeatable(tween(500), RepeatMode.Reverse), label = "og")
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val p = prog.value
        val on = baking || baked
        val timer = when { !on -> 0f; p < 0.3f -> p / 0.3f; p < 0.62f -> 1f; p < 0.85f -> (p - 0.62f) / 0.23f; else -> 1f }
        val heat = when { !on -> 0f; p < 0.3f -> p / 0.3f; p < 0.85f -> 0.8f; else -> 0.35f }
        val cakeShown = on && p >= 0.3f
        val cakeScale = when { p < 0.62f -> 0.55f; p < 0.85f -> 0.55f + 0.45f * ((p - 0.62f) / 0.23f); else -> 1f }
        // feet, body, panel
        drawRect(Color(0xFF5D4037), Offset(w * 0.12f, h * 0.94f), Size(w * 0.08f, h * 0.03f))
        drawRect(Color(0xFF5D4037), Offset(w * 0.80f, h * 0.94f), Size(w * 0.08f, h * 0.03f))
        paperRoundRect(Color(0xFFD9534F), Offset(w * 0.05f, h * 0.18f), Size(w * 0.90f, h * 0.77f), CornerRadius(w * 0.06f))
        drawRoundRect(Color(0xFF8E2B28), Offset(w * 0.05f, h * 0.18f), Size(w * 0.90f, h * 0.77f), CornerRadius(w * 0.06f), style = Stroke(2.dp.toPx()))
        paperRoundRect(Color(0xFFB83B37), Offset(w * 0.10f, h * 0.22f), Size(w * 0.80f, h * 0.13f), CornerRadius(w * 0.03f))
        drawCircle(Color(0xFFFFE0B2), w * 0.035f, Offset(w * 0.2f, h * 0.285f))
        drawCircle(Color(0xFFFFE0B2), w * 0.035f, Offset(w * 0.32f, h * 0.285f))
        // the timer dial: fills like a little pie
        val dc = Offset(w * 0.76f, h * 0.285f)
        val dr = h * 0.075f
        drawCircle(Color.White, dr, dc)
        if (timer > 0f) drawArc(Color(0xFFFFA726), -90f, 360f * timer, true, dc - Offset(dr * 0.82f, dr * 0.82f), Size(dr * 1.64f, dr * 1.64f))
        drawCircle(Color(0xFF8E2B28), dr, dc, style = Stroke(1.5.dp.toPx()))
        if (on && p in 0.3f..0.45f) for (k in 0 until 8) {
            val a = k * PI.toFloat() / 4f
            drawLine(Color(0xFFFFD54F), dc + Offset(cos(a) * dr * 1.25f, sin(a) * dr * 1.25f), dc + Offset(cos(a) * dr * 1.7f, sin(a) * dr * 1.7f), 2.5.dp.toPx(), cap = StrokeCap.Round)
        }
        // the door handle and window
        drawLine(Color(0xFFEEEEEE), Offset(w * 0.25f, h * 0.40f), Offset(w * 0.75f, h * 0.40f), h * 0.025f, cap = StrokeCap.Round)
        val wl = w * 0.17f
        val wt = h * 0.45f
        val ww = w * 0.66f
        val wh = h * 0.40f
        paperRoundRect(Color(0xFF3B2A2A), Offset(wl, wt), Size(ww, wh), CornerRadius(w * 0.04f))
        if (heat > 0f) drawRoundRect(Color(0xFFFF8A3D).copy(alpha = 0.6f * heat * pulse.value), Offset(wl, wt), Size(ww, wh), CornerRadius(w * 0.04f))
        // the tin, and what's in it
        val tinTop = wt + wh * 0.72f
        drawRect(Color(0xFF9E9E9E), Offset(w * 0.30f, tinTop), Size(w * 0.40f, wh * 0.14f))
        if (cakeShown) {
            val cw = w * 0.38f * cakeScale
            val ch = wh * 0.42f * cakeScale
            val cx = w * 0.5f
            paperRoundRect(Color(0xFFF0C27A), Offset(cx - cw / 2f, tinTop - ch), Size(cw, ch + wh * 0.02f), CornerRadius(cw * 0.3f, cw * 0.3f))
            drawRoundRect(Color(0xFFB9853F), Offset(cx - cw / 2f, tinTop - ch), Size(cw, ch + wh * 0.02f), CornerRadius(cw * 0.3f, cw * 0.3f), style = Stroke(1.2.dp.toPx()))
        } else {
            drawRect(Color(0xFFF2D49B), Offset(w * 0.31f, tinTop - wh * 0.04f), Size(w * 0.38f, wh * 0.05f))
        }
        drawRoundRect(Color(0xFF8E2B28), Offset(wl, wt), Size(ww, wh), CornerRadius(w * 0.04f), style = Stroke(2.dp.toPx()))
        // heat wiggles over the top while it's hot
        if (heat > 0.2f) for (k in 0 until 3) {
            val x = w * (0.35f + 0.15f * k)
            val path = Path().apply {
                moveTo(x, h * 0.16f)
                quadraticTo(x - w * 0.04f, h * 0.11f, x, h * 0.07f)
                quadraticTo(x + w * 0.04f, h * 0.03f, x, h * 0.0f)
            }
            drawPath(path, Color(0xFFFF7043).copy(alpha = 0.8f * pulse.value), style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}

private val CandleColors = listOf(Color(0xFFEF5350), Color(0xFF42A5F5), Color(0xFFFFCA28), Color(0xFF66BB6A), Color(0xFFAB47BC))
private val CandleXs = listOf(0.27f, 0.385f, 0.5f, 0.615f, 0.73f)

/** The birthday cake on its stand: pink icing with drips, [candles] candles on top (dashed spots
 * where the rest go when [spots]), each lit with a flickering flame when [lit], or a little smoke
 * curl once [blown]. [nextPulse] (0..1) pulses the next empty spot. */
private fun DrawScope.paperCake(candles: Int, lit: Boolean, blown: Boolean, spots: Boolean, flicker: Float, nextPulse: Float, gust: Boolean = false, low: Boolean = false) {
    val w = size.width
    val h = size.height
    // test46: on a phone the cake sits low on a short stand, right down on the counter
    val dy = if (low) h * 0.22f else 0f
    // the stand: plate, pedestal, foot (its foot flush with the bottom, on the counter)
    // test47: pedestal foot flush with the box bottom (no float above the counter)
    val ped = Path().apply {
        moveTo(w * 0.43f, h * (if (low) 0.86f else 0.64f)); lineTo(w * 0.57f, h * (if (low) 0.86f else 0.64f)); lineTo(w * 0.66f, h); lineTo(w * 0.34f, h); close()
    }
    paperPath(ped, Color(0xFFEDE7F6))
    drawPath(ped, Color(0xFFB39DDB), style = Stroke(1.4.dp.toPx()))
    paperOval(Color(0xFFEDE7F6), Offset(w * 0.28f, h * 0.955f), Size(w * 0.44f, h * 0.045f))
    translate(0f, dy) {
        paperOval(Color.White, Offset(w * 0.06f, h * 0.585f), Size(w * 0.88f, h * 0.07f))
        drawOval(Color(0xFFB39DDB), Offset(w * 0.06f, h * 0.585f), Size(w * 0.88f, h * 0.07f), style = Stroke(1.4.dp.toPx()))
        // the sponge, with a cream filling stripe
        paperRect(Color(0xFFF2C27E), Offset(w * 0.16f, h * 0.36f), Size(w * 0.68f, h * 0.25f))
        drawRect(Color(0xFFB9853F), Offset(w * 0.16f, h * 0.36f), Size(w * 0.68f, h * 0.25f), style = Stroke(1.2.dp.toPx()))
        drawLine(Color(0xFFFFF3E0), Offset(w * 0.17f, h * 0.49f), Offset(w * 0.83f, h * 0.49f), h * 0.025f)
        // pink icing with drips
        paperRoundRect(Color(0xFFF8A5C2), Offset(w * 0.145f, h * 0.30f), Size(w * 0.71f, h * 0.09f), CornerRadius(w * 0.04f))
        for (k in 0 until 6) drawCircle(Color(0xFFF8A5C2), w * 0.03f, Offset(w * (0.2f + 0.12f * k), h * 0.39f))
        val sprinkles = listOf(Color(0xFF42A5F5), Color(0xFFFFEB3B), Color(0xFF66BB6A), Color.White)
        for (k in 0 until 7) {
            val x = w * (0.2f + 0.1f * k)
            val y = h * (0.325f + 0.025f * (k % 2))
            drawLine(sprinkles[k % 4], Offset(x, y), Offset(x + w * 0.02f, y + h * 0.008f), 2.dp.toPx(), cap = StrokeCap.Round)
        }
        val baseY = h * 0.315f
        val ch = h * 0.13f
        val cw = w * 0.034f
        for (i in 0 until 5) {
            val x = w * CandleXs[i]
            if (i < candles) {
                paperRect(CandleColors[i], Offset(x - cw / 2f, baseY - ch), Size(cw, ch))
                for (s in 1..2) drawLine(Color.White.copy(alpha = 0.8f), Offset(x - cw / 2f, baseY - ch * (0.3f * s)), Offset(x + cw / 2f, baseY - ch * (0.3f * s) - ch * 0.12f), 1.5.dp.toPx())
                drawLine(Color(0xFF3E2723), Offset(x, baseY - ch), Offset(x, baseY - ch - h * 0.02f), 1.5.dp.toPx())
                if (lit) {
                    // test42: bigger, clearer flames (x1.6); a gust leans them hard right
                    val f = 1.6f * (0.85f + 0.3f * (((flicker * 7f + i * 0.37f) % 1f).let { if (it > 0.5f) 1f - it else it } * 2f))
                    val jx = sin(flicker * 2f * PI.toFloat() * 3f + i) * w * 0.006f + if (gust) w * 0.03f else 0f
                    val fc = Offset(x + jx, baseY - ch - h * 0.045f * f)
                    drawOval(Color(0xFFFFE082).copy(alpha = 0.45f), fc - Offset(w * 0.035f * f, h * 0.05f * f), Size(w * 0.07f * f, h * 0.1f * f))
                    val flame = Path().apply {
                        moveTo(fc.x, fc.y - h * 0.045f * f)
                        quadraticTo(fc.x + w * 0.028f * f, fc.y + h * 0.01f, fc.x, fc.y + h * 0.035f * f)
                        quadraticTo(fc.x - w * 0.028f * f, fc.y + h * 0.01f, fc.x, fc.y - h * 0.045f * f)
                        close()
                    }
                    drawPath(flame, Color(0xFFFF9800))
                    drawOval(Color(0xFFFFF176), Offset(fc.x - w * 0.009f, fc.y - h * 0.005f), Size(w * 0.018f, h * 0.03f * f))
                } else if (blown) {
                    val sy = baseY - ch - h * 0.02f
                    val smoke = Path().apply {
                        moveTo(x, sy)
                        quadraticTo(x - w * 0.025f, sy - h * 0.04f, x, sy - h * 0.07f)
                        quadraticTo(x + w * 0.025f, sy - h * 0.1f, x, sy - h * 0.13f)
                    }
                    drawPath(smoke, Color(0xFF9E9E9E).copy(alpha = 0.7f), style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
                }
            } else if (spots && i == candles) {
                // test47: only the next candle slot (no ghost circles for the rest)
                val r = w * 0.032f * (1f + 0.25f * nextPulse)
                drawCircle(Color(0xFFFFE0B2).copy(alpha = 0.85f), r, Offset(x, baseY - h * 0.01f))
                drawCircle(Color(0xFFE65100), r, Offset(x, baseY - h * 0.01f),
                    style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))))
            }
        }
    }
}

/** [paperCake] as a composable, with its own flame flicker. */
@Composable
private fun CakeArt(candles: Int, lit: Boolean, blown: Boolean, spots: Boolean = false) {
    val still = LocalReduceMotion.current
    val tr = rememberInfiniteTransition(label = "cakeFlicker")
    val flicker by tr.animateFloat(0f, 1f, infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart), label = "fl")
    val pulse by tr.animateFloat(0f, 1f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "np")
    val low = com.zeronolidge.speechapp.ui.components.LocalScreenHeight.current.let { it > 0.dp && it < 480.dp }
    Canvas(Modifier.fillMaxSize()) { paperCake(candles, lit, blown, spots, if (still) 0f else flicker, pulse, CakeScene.gust.value, low) }
}

/** The candles step (KitchenFlow.COUNT on [Prop.CAKE]): the whole cake is one big tap target --
 * each tap puts the next candle on (no aiming at small spots), counted aloud with a number bubble
 * off to the cake's right, well away from Rory's antenna. */
@Composable
private fun BoxWithConstraintsScope.CakeCandles(
    cakeSize: Dp, cx: Float, cy: Float, hopped: Set<Int>, onTap: ((Int) -> Unit)?, onTarget: ((Int, Offset) -> Unit)?,
) {
    val next = (0 until 5).firstOrNull { it !in hopped }
    val bob = rememberInfiniteTransition(label = "candleHand").animateFloat(0f, 1f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "ch")
    // test45: one candle tap target the size of the whole cake, never under 120dp (any tap on or
    // near the cake counts the next candle).
    val hit = maxOf(cakeSize * 1.2f, 120.dp)
    val lowDy = if (com.zeronolidge.speechapp.ui.components.LocalScreenHeight.current.let { it > 0.dp && it < 480.dp }) 0.22f else 0f
    LaunchedEffect(Unit) { println("KITCHEN candles target=${hit.value.roundToInt()}") }
    if (onTap != null && next != null) Item(hit, { cx }, { cy }) {
        Box(Modifier.fillMaxSize().clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) {
            (0 until 5).firstOrNull { it !in hopped }?.let { onTap(it) }
        })
    }
    Item(cakeSize, { cx }, { cy }) {
        Box(
            Modifier.fillMaxSize().onGloballyPositioned { c ->
                val p = c.positionInWindow()
                val ctr = Offset(p.x + c.size.width / 2f, p.y + c.size.height * 0.45f)
                for (i in 0 until 5) onTarget?.invoke(i, ctr)
            }.let { m ->
                if (onTap == null || next == null) m
                else m.clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { onTap(next) }
            },
        ) {
            CakeArt(hopped.size, lit = false, blown = false, spots = true)
            if (onTap != null && next != null) Canvas(Modifier.fillMaxSize()) {
                val x = this.size.width * CandleXs[next]
                paperPointingHandDown(Offset(x, this.size.height * (0.12f + lowDy + 0.04f * bob.value)), this.size.width * 0.09f, 1f)
            }
        }
    }
    val count = hopped.size
    if (count > 0) {
        val pop = remember(count) { Animatable(0.3f) }
        LaunchedEffect(count) { pop.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 300f)) }
        val ns = minOf(maxWidth * 0.1f, maxHeight * 0.14f, 96.dp)
        val nx = (cx + cakeSize.value * 0.42f / maxWidth.value).coerceAtMost(1f - ns.value / 2f / maxWidth.value)
        val ny = cy - cakeSize.value * 0.36f / maxHeight.value
        Item(ns, { nx }, { ny }, scale = { pop.value }) {
            Box(Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.92f), CircleShape), contentAlignment = Alignment.Center) {
                Text(count.toString(), fontSize = (ns.value * 0.6f).sp, fontWeight = FontWeight.Black, color = Color(0xFFE65100))
            }
        }
    }
}

/** A gentle bouncing hand over a prop the child can tap (the flour bag, the oven, the cake to
 * blow), plus the tap target itself: bigger than the prop, so a near miss still counts. */
@Composable
private fun BoxWithConstraintsScope.PropTapTarget(size: Dp, cx: Float, cy: Float, showHand: Boolean, onTap: () -> Unit, onTarget: ((Int, Offset) -> Unit)?) {
    val bob = rememberInfiniteTransition(label = "propHand").animateFloat(0f, 1f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "ph")
    val big = size * 1.25f
    var logged by remember { mutableStateOf("") }
    Item(big, { cx }, { cy }) {
        Box(
            Modifier.fillMaxSize().onGloballyPositioned { c ->
                val p = c.positionInWindow()
                val ctr = Offset(p.x + c.size.width / 2f, p.y + c.size.height / 2f)
                onTarget?.invoke(0, ctr)
                val key = "${ctr.x.roundToInt()},${ctr.y.roundToInt()}"
                if (key != logged) { logged = key; println("KITCHEN proptap target=$key") }
            }.clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { onTap() },
        ) {
            if (showHand) Canvas(Modifier.fillMaxSize()) {
                paperPointingHandDown(Offset(this.size.width * 0.5f, this.size.height * (0.14f + 0.05f * bob.value)), this.size.width * 0.12f, 1f)
            }
        }
    }
}

/** Falling paper confetti over the whole scene (the cake ending). */
@Composable
private fun CakeConfetti() {
    val still = LocalReduceMotion.current
    val t by rememberInfiniteTransition(label = "confetti").animateFloat(0f, 1f, infiniteRepeatable(tween(3200, easing = LinearEasing), RepeatMode.Restart), label = "cf")
    val cols = listOf(Color(0xFFEF5350), Color(0xFF42A5F5), Color(0xFFFFCA28), Color(0xFF66BB6A), Color(0xFFAB47BC), Color(0xFFFF8A65))
    Canvas(Modifier.fillMaxSize()) {
        for (k in 0 until 36) {
            val sx = ((k * 0.618f) % 1f)
            val ph = ((k * 0.377f) % 1f)
            val yy = ((if (still) ph else (t + ph)) % 1f)
            val x = size.width * sx + sin((yy * 6f + k).toDouble()).toFloat() * size.width * 0.02f
            val y = size.height * (yy * 1.05f - 0.05f)
            rotate(yy * 360f + k * 40f, pivot = Offset(x, y)) {
                drawRect(cols[k % cols.size], Offset(x - 5f, y - 3f), Size(10f, 6f))
            }
        }
    }
}

private fun kitchenUnitOf(w: Dp, h: Dp): Dp = minOf(w, h)

/** Where Bruno's nose sits in his own puppet box (fractions), for the cake story's flour puff. */
private const val BearNosePuffX = 0.56f
private const val BearNosePuffY = 0.63f

/** test44: Rory's Fruit Salad's own shared state (set by VoiceStory.kt, read only while drawing):
 * which fruits are in the bowl, and whether the fork stir shows the top-down bowl. */
object FruitScene {
    val inBowl = mutableStateOf<Set<FruitPicker.Fruit>>(emptySet())
    val topDown = mutableStateOf(false)
}

/** Starts a new visit, then drops leftover fruit-salad art so a late hop from the old visit cannot land. */
fun beginFruitVisit(): Int {
    val id = com.zeronolidge.speechapp.logic.FruitVisits.bump()
    resetFruitPlayArt()
    return id
}

/** The slice step starts from zero cuts, even if the last play had already finished the banana. */
fun clearBananaCuts() {
    BananaCuts.intValue = 0
}

private fun resetFruitPlayArt() {
    GrapesInBowl.intValue = 0
    StrawberriesInBowl.intValue = 0
    BananaCuts.intValue = 0
    FruitScene.inBowl.value = emptySet()
    FruitScene.topDown.value = false
    FruitStir.swirl.floatValue = 0f
    FruitStir.finger.value = null
    FruitStir.live.value = false
}

/** test44: one orange segment (a plump crescent with a pale pith edge), [r] long, at [angle]. */
private fun DrawScope.drawOrangeSegment(c: Offset, r: Float, angle: Float) {
    rotate(angle, c) {
        val p = Path().apply {
            moveTo(c.x - r, c.y)
            quadraticTo(c.x, c.y - r * 1.25f, c.x + r, c.y)
            quadraticTo(c.x, c.y + r * 0.12f, c.x - r, c.y)
            close()
        }
        paperPath(p, Color(0xFFFFA726))
        drawPath(p, Color(0xFFFFE0B2), style = Stroke(r * 0.12f))
        drawLine(Color(0xFFFFCC80), Offset(c.x - r * 0.5f, c.y - r * 0.3f), Offset(c.x + r * 0.4f, c.y - r * 0.35f), r * 0.06f, cap = StrokeCap.Round)
    }
}

/** test44 (Ruby): an apple chunk -- a cream wedge with its red skin along one curved edge. */
private fun DrawScope.drawAppleChunk(c: Offset, r: Float, angle: Float) {
    rotate(angle, c) {
        val p = Path().apply {
            moveTo(c.x - r, c.y + r * 0.45f)
            lineTo(c.x + r, c.y + r * 0.45f)
            quadraticTo(c.x + r * 0.9f, c.y - r * 0.8f, c.x - r * 0.1f, c.y - r * 0.75f)
            close()
        }
        paperPath(p, Color(0xFFFFF4D6))
        val skin = Path().apply {
            moveTo(c.x + r, c.y + r * 0.45f)
            quadraticTo(c.x + r * 0.9f, c.y - r * 0.8f, c.x - r * 0.1f, c.y - r * 0.75f)
        }
        drawPath(skin, Color(0xFFD32F2F), style = Stroke(r * 0.26f, cap = StrokeCap.Round))
        drawPath(p, Color(0xFFE0CFA0), style = Stroke(r * 0.05f))
        drawCircle(Color(0xFF6D4C41), r * 0.07f, c + Offset(-r * 0.1f, r * 0.05f))
    }
}

/** test44 (Ruby): a whole red apple with a brown stem and one green leaf, [r] its radius. */
fun DrawScope.paperApple(c: Offset, r: Float, shine: Float = 0f) {
    val body = Path().apply {
        moveTo(c.x, c.y - r * 0.72f)
        cubicTo(c.x + r * 0.5f, c.y - r * 1.05f, c.x + r * 1.15f, c.y - r * 0.6f, c.x + r * 0.98f, c.y + r * 0.15f)
        cubicTo(c.x + r * 0.85f, c.y + r * 0.8f, c.x + r * 0.4f, c.y + r * 1.02f, c.x, c.y + r * 0.88f)
        cubicTo(c.x - r * 0.4f, c.y + r * 1.02f, c.x - r * 0.85f, c.y + r * 0.8f, c.x - r * 0.98f, c.y + r * 0.15f)
        cubicTo(c.x - r * 1.15f, c.y - r * 0.6f, c.x - r * 0.5f, c.y - r * 1.05f, c.x, c.y - r * 0.72f)
        close()
    }
    paperPath(body, Color(0xFFE53935))
    drawPath(body, Color(0xFFB71C1C), style = Stroke(r * 0.05f))
    drawOval(Color.White.copy(alpha = 0.35f + 0.35f * shine), c + Offset(-r * 0.62f, -r * 0.45f), Size(r * 0.32f, r * 0.5f))
    drawLine(Color(0xFF5D4037), c + Offset(0f, -r * 0.65f), c + Offset(r * 0.12f, -r * 1.12f), r * 0.11f, cap = StrokeCap.Round)
    val leaf = Path().apply {
        val a = c + Offset(r * 0.1f, -r * 0.95f); moveTo(a.x, a.y)
        quadraticTo(c.x + r * 0.45f, c.y - r * 1.4f, c.x + r * 0.8f, c.y - r * 1.05f)
        quadraticTo(c.x + r * 0.45f, c.y - r * 0.8f, a.x, a.y)
        close()
    }
    paperPath(leaf, Color(0xFF7CB342))
    drawPath(leaf, Color(0xFF558B2F), style = Stroke(r * 0.035f))
}

/** test44: an orange, peel quarters still on = 4 - [peeled]; underneath, pale segments. */
private fun DrawScope.paperOrange(c: Offset, r: Float, peeled: Int) {
    // test47: peeled = a round peeled orange with clear segment lines (never a flat cross-section)
    paperCircle(Color(0xFFFFCC80), r * 0.96f, c)
    // soft sphere shading so it reads round, not a flat disc
    drawCircle(Color(0xFFFFA726).copy(alpha = 0.35f), r * 0.96f, c + Offset(r * 0.12f, r * 0.18f))
    drawCircle(Color(0xFFFFF3E0).copy(alpha = 0.55f), r * 0.28f, c + Offset(-r * 0.28f, -r * 0.3f))
    for (k in 0 until 8) {
        val a = k * 45f * PI.toFloat() / 180f
        drawLine(Color(0xFFE65100).copy(alpha = 0.55f), c, c + Offset(cos(a) * r * 0.88f, sin(a) * r * 0.88f), r * 0.045f)
    }
    drawCircle(Color(0xFFFFF8E1), r * 0.12f, c)
    drawCircle(Color(0xFFFFB74D), r * 0.96f, c, style = Stroke(r * 0.035f))
    // peel quarters still on (top-right first)
    for (q in 0 until 4) {
        if (q < peeled) continue
        val start = -90f + q * 90f
        drawArc(Color(0xFFF57C00), start, 90f, true, c - Offset(r, r), Size(r * 2f, r * 2f))
        val mid = (start + 45f) * PI.toFloat() / 180f
        for (d in 0 until 3) drawCircle(Color(0xFFEF6C00), r * 0.035f, c + Offset(cos(mid + (d - 1) * 0.35f) * r * (0.55f + 0.12f * d), sin(mid + (d - 1) * 0.35f) * r * (0.55f + 0.12f * d)))
    }
    if (peeled < 4) {
        drawCircle(Color(0xFFE65100), r, c, style = Stroke(r * 0.04f))
        drawLine(Color(0xFF5D4037), c + Offset(0f, -r * 0.95f), c + Offset(0f, -r * 1.12f), r * 0.08f, cap = StrokeCap.Round)
        drawOval(Color(0xFF7CB342), c + Offset(r * 0.02f, -r * 1.25f), Size(r * 0.4f, r * 0.2f))
    }
}

/** test44: the orange to peel / the apple to wash, standing on the work station. Each touch on
 * it -- a tap, or a short loose swipe or rub, however it moves -- counts once, so it can't go
 * wrong; the hand hint bobs over it until the first touch (auto-help taps it after a while via
 * the step's own glow/auto-help, like every COUNT step). */
@Composable
private fun BoxWithConstraintsScope.FruitPrepTarget(
    prop: Prop, propSize: Dp, cx: Float, cy: Float, hopped: Set<Int>, onTap: ((Int) -> Unit)?, onTarget: ((Int, Offset) -> Unit)?,
) {
    val goal = 4
    val next = (0 until goal).firstOrNull { it !in hopped }
    val n = hopped.size
    val bob = rememberInfiniteTransition(label = "prepHand").animateFloat(0f, 1f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "ph")
    val wiggle = remember(n) { Animatable(if (n > 0) 1f else 0f) }
    LaunchedEffect(n) { if (n > 0) wiggle.animateTo(0f, tween(380)) }
    val tapCb by androidx.compose.runtime.rememberUpdatedState(onTap)
    val nextNow by androidx.compose.runtime.rememberUpdatedState(next)
    val big = maxOf(propSize * 1.25f, 120.dp)
    // test45: the demo hand shows the motion -- a swipe across the orange (peel), a circle round
    // the apple (wash); a plain tap still counts.
    val demo = rememberInfiniteTransition(label = "prepDemo").animateFloat(0f, 1f, infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart), label = "pd")
    LaunchedEffect(prop) { println("KITCHEN prep target=${prop.name} size=${big.value.roundToInt()} demo=${if (prop == Prop.ORANGE) "swipe" else "circle"}") }
    Item(big, { cx }, { cy }) {
        Box(
            Modifier.fillMaxSize().onGloballyPositioned { c ->
                val p = c.positionInWindow()
                val ctr = Offset(p.x + c.size.width / 2f, p.y + c.size.height / 2f)
                for (i in 0 until goal) onTarget?.invoke(i, ctr)
            }.pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    // one count per touch, on lift, whatever the finger did in between
                    while (true) {
                        val ev = awaitPointerEvent()
                        if (ev.changes.none { it.pressed }) break
                    }
                    val i = nextNow
                    if (i != null) tapCb?.invoke(i)
                }
            },
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val r = size.width * 0.32f
                val c = Offset(size.width / 2f, size.height * 0.56f)
                // a small plate under it, flush with the bottom
                paperOval(Color(0xFFFAFAFA), Offset(size.width * 0.1f, size.height * 0.84f), Size(size.width * 0.8f, size.height * 0.12f))
                drawOval(Color(0xFFD7CCC8), Offset(size.width * 0.1f, size.height * 0.84f), Size(size.width * 0.8f, size.height * 0.12f), style = Stroke(1.5.dp.toPx()))
                rotate(sin(wiggle.value * 3f * PI.toFloat()) * 8f * wiggle.value, c) {
                    if (prop == Prop.ORANGE) {
                        paperOrange(c, r, n)
                    } else {
                        paperApple(c, r, shine = n / goal.toFloat())
                        // dusty spots fade as it's washed
                        val dust = (1f - n / goal.toFloat()) * 0.5f
                        if (dust > 0f) listOf(-0.3f to 0.1f, 0.35f to -0.15f, 0.1f to 0.45f, -0.45f to -0.3f).forEach { (x, y) ->
                            drawCircle(Color(0xFF8D6E63).copy(alpha = dust), r * 0.1f, c + Offset(x * r, y * r))
                        }
                    }
                }
                if (prop == Prop.APPLE) {
                    // soap bubbles and water drops, more with each rub
                    for (k in 0 until n * 3) {
                        val a = k * 1.9f
                        val rr = r * (1.0f + 0.12f * (k % 3))
                        drawCircle(Color(0xFF81D4FA).copy(alpha = 0.55f), r * (0.07f + 0.03f * (k % 2)), c + Offset(cos(a) * rr, sin(a) * rr * 0.9f))
                        drawCircle(Color.White.copy(alpha = 0.8f), r * 0.025f, c + Offset(cos(a) * rr - r * 0.02f, sin(a) * rr * 0.9f - r * 0.02f))
                    }
                } else {
                    // peeled-off peel strips on the plate (readable as peel, not scribbles)
                    for (k in 0 until n) {
                        val px = size.width * (0.16f + 0.18f * k)
                        val py = size.height * 0.82f
                        drawArc(Color(0xFFF57C00), 200f, 140f, false, Offset(px, py), Size(r * 0.5f, r * 0.28f), style = Stroke(r * 0.14f, cap = StrokeCap.Round))
                        drawArc(Color(0xFFFFB74D), 210f, 120f, false, Offset(px + r * 0.04f, py + r * 0.02f), Size(r * 0.42f, r * 0.22f), style = Stroke(r * 0.06f, cap = StrokeCap.Round))
                    }
                }
                if (tapCb != null && next != null) {
                    val t = demo.value
                    val hp = if (prop == Prop.ORANGE) {
                        // left-to-right stroke over the top of the orange, then a beat's rest
                        val k = (t / 0.75f).coerceAtMost(1f)
                        val e = k * k * (3f - 2f * k)
                        Offset(c.x - r * 0.9f + r * 1.8f * e, c.y - r * 0.55f - sin(e * PI.toFloat()) * r * 0.25f)
                    } else {
                        val a = t * 2f * PI.toFloat() - PI.toFloat() / 2f
                        Offset(c.x + cos(a) * r * 0.7f, c.y + sin(a) * r * 0.6f)
                    }
                    if (prop == Prop.ORANGE && t < 0.75f) drawLine(Color(0xFFE65100).copy(alpha = 0.45f), Offset(c.x - r * 0.9f, c.y - r * 0.55f), hp, r * 0.08f, cap = StrokeCap.Round)
                    if (prop == Prop.APPLE) drawArc(Color(0xFF29B6F6).copy(alpha = 0.45f), -90f, t * 360f, false, c - Offset(r * 0.7f, r * 0.6f), Size(r * 1.4f, r * 1.2f), style = Stroke(r * 0.08f, cap = StrokeCap.Round))
                    paperPointingHandDown(hp - Offset(0f, size.width * 0.06f), size.width * 0.2f, 0.7f + 0.3f * bob.value)
                }
            }
        }
    }
}

/** test44: the fork stir seen from straight above: a round bowl with every picked fruit
 * really inside it, swirling round as the fork circles (following his finger when touching). */
@Composable
private fun TopDownBowl(fruits: Set<FruitPicker.Fruit>, swirl: () -> Float, finger: () -> Offset?) {
    val auto = rememberInfiniteTransition(label = "tdAuto").animateFloat(0f, 2f * PI.toFloat(), infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart), label = "ta")
    Canvas(Modifier.fillMaxSize()) {
        val ctr = Offset(size.width / 2f, size.height / 2f)
        val R = size.width / 2f / 1.15f
        val sw = swirl()
        drawCircle(Color.Black.copy(alpha = 0.12f), R * 1.02f, ctr + Offset(R * 0.04f, R * 0.06f))
        paperCircle(Color(0xFFFFF3E0), R, ctr)
        drawCircle(Color(0xFFC8B6A6), R, ctr, style = Stroke(R * 0.025f))
        val inner = R * 0.84f
        drawCircle(Color(0xFFFFFDF7), inner, ctr)
        drawCircle(Color(0xFFD7CCC8), inner, ctr, style = Stroke(R * 0.015f))
        val list = fruits.toList()
        clipPath(Path().apply { addOval(Rect(ctr - Offset(inner, inner), Size(inner * 2f, inner * 2f))) }) {
            var k = 0
            for (f in list) {
                for (j in 0 until 5) {
                    val ph = k * 2.399f
                    val rad = inner * (0.2f + 0.6f * ((k * 37) % 10) / 10f)
                    val a = ph + sw * (1.1f - rad / inner * 0.5f)
                    val p = ctr + Offset(cos(a) * rad, sin(a) * rad)
                    val s = inner * 0.12f
                    when (f) {
                        FruitPicker.Fruit.BANANA -> { paperCircle(Color(0xFFFFF3C4), s, p); drawCircle(Color(0xFFE8B74B), s, p, style = Stroke(s * 0.12f)); drawCircle(Color(0xFFF3E2A0), s * 0.35f, p) }
                        FruitPicker.Fruit.STRAWBERRY -> { drawOval(Color(0xFFE53935), p - Offset(s, s * 0.8f), Size(s * 2f, s * 1.6f)); drawCircle(Color(0xFFFFEB3B), s * 0.08f, p + Offset(s * 0.3f, -s * 0.2f)); drawCircle(Color(0xFFFFEB3B), s * 0.08f, p + Offset(-s * 0.3f, s * 0.2f)) }
                        FruitPicker.Fruit.GRAPE -> { drawCircle(Color(0xFF6A3D9A), s * 0.8f, p); drawCircle(Color(0xFF8E5BC4), s * 0.55f, p - Offset(s * 0.1f, s * 0.1f)) }
                        FruitPicker.Fruit.BLUEBERRY -> { drawCircle(Color(0xFF2E3A8C), s * 0.6f, p); drawCircle(Color(0xFF4A5BB8), s * 0.4f, p - Offset(s * 0.1f, s * 0.1f)) }
                        FruitPicker.Fruit.ORANGE -> drawOrangeSegment(p, s * 1.1f, a * 57f)
                        FruitPicker.Fruit.APPLE -> drawAppleChunk(p, s * 0.95f, a * 57f)
                    }
                    k++
                }
            }
        }
        val fp = finger()
        val tines = fp ?: (ctr + Offset(cos(auto.value) * inner * 0.45f, sin(auto.value) * inner * 0.45f))
        paperSpoon(tines, tines + Offset(R * 0.55f, -R * 0.75f), R * 0.9f)
    }
}

/** test44 (Ruby): the apple picker tile -- a whole red apple with a stem and leaf. */
@Composable
fun AppleTileArt(modifier: Modifier = Modifier) {
    Canvas(modifier) { paperApple(Offset(size.width / 2f, size.height * 0.56f), size.minDimension * 0.36f) }
}

/** test47 (Ruby): the "Done!" button -- a spoon-and-check picture (test48: spoon, not fork) with a green ring, never a
 * second salad bowl (kids confused Done with the real counter bowl). */
@Composable
fun DoneBowlTileArt(fruits: Set<FruitPicker.Fruit>, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val c = Offset(w / 2f, h / 2f)
        val r = minOf(w, h) * 0.42f
        // green ring (the Done cue — distinct from every fruit tile)
        drawCircle(Color(0xFFC8E6C9), r * 1.08f, c)
        drawCircle(Color(0xFF2E7D32), r * 1.08f, c, style = Stroke(r * 0.12f))
        drawCircle(Color(0xFFFFF8E1), r * 0.92f, c)
        // spoon (handle up-right, bowl down-left)
        paperSpoon(c + Offset(-w * 0.06f, h * 0.08f), c + Offset(w * 0.28f, -h * 0.32f), w * 0.55f)
        // grey check badge (same language as used fruit tiles)
        val badge = Offset(c.x + r * 0.55f, c.y + r * 0.5f)
        val d = r * 0.55f
        drawCircle(Color.White, d / 2f, badge)
        drawCircle(Color(0xFF9E9E9E), d * 0.42f, badge)
        val pth = Path().apply {
            moveTo(badge.x - d * 0.22f, badge.y)
            lineTo(badge.x - d * 0.06f, badge.y + d * 0.16f)
            lineTo(badge.x + d * 0.24f, badge.y - d * 0.18f)
        }
        drawPath(pth, Color.White, style = Stroke(d * 0.13f, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
    }
}


/** test59 (Ruby): the cupcake, with a soft 1-second glow as it lands in Bear's paw on the basket rim. */
@Composable
private fun CupcakeArt(f: () -> Float) {
    val glow = remember { androidx.compose.animation.core.Animatable(0f) }
    LaunchedEffect(Unit) {
        // Only a real landing glows: it has to be seen falling first.
        androidx.compose.runtime.snapshotFlow { f() }.first { it < 0.5f }
        androidx.compose.runtime.snapshotFlow { f() }.first { it >= 0.999f }
        println("CUPCAKE landed: glow 1 s")
        glow.animateTo(1f, androidx.compose.animation.core.tween(250))
        glow.animateTo(0f, androidx.compose.animation.core.tween(750))
    }
    BoxWithConstraints(
        Modifier.fillMaxSize().drawBehind {
            val g = glow.value
            if (g > 0f) {
                val r = size.minDimension * 1.1f
                drawCircle(
                    androidx.compose.ui.graphics.Brush.radialGradient(
                        listOf(Color(0xFFFFF59D).copy(alpha = 0.9f * g), Color(0xFFFFE082).copy(alpha = 0.45f * g), Color(0x00FFE082)),
                        center, r,
                    ),
                    r, center,
                )
            }
        },
        contentAlignment = Alignment.Center,
    ) { Text("🧁", fontSize = (maxWidth.value * 0.7f).sp) }
}
