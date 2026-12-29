package com.zeronolidge.speechapp.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.graphicsLayer
import com.zeronolidge.speechapp.data.SpeechContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zeronolidge.speechapp.audio.VoiceTry
import com.zeronolidge.speechapp.logic.usesStrip
import com.zeronolidge.speechapp.logic.VoiceBeat
import com.zeronolidge.speechapp.logic.Backdrop
import com.zeronolidge.speechapp.logic.BalloonGame
import com.zeronolidge.speechapp.logic.Choice
import com.zeronolidge.speechapp.logic.GameBeatPhase
import com.zeronolidge.speechapp.logic.GameBeatState
import com.zeronolidge.speechapp.logic.KitchenBeatState
import com.zeronolidge.speechapp.logic.KitchenEndStage
import com.zeronolidge.speechapp.logic.KitchenEnding
import com.zeronolidge.speechapp.logic.KitchenFlow
import com.zeronolidge.speechapp.logic.hasWrongTaps
import com.zeronolidge.speechapp.logic.KitchenGame
import com.zeronolidge.speechapp.logic.KitchenLayout
import com.zeronolidge.speechapp.logic.KitchenPhase
import com.zeronolidge.speechapp.logic.KitchenHandful
import com.zeronolidge.speechapp.logic.Numbers
import com.zeronolidge.speechapp.logic.PatternRound
import com.zeronolidge.speechapp.logic.Prop
import com.zeronolidge.speechapp.logic.Species
import com.zeronolidge.speechapp.logic.VoiceStories
import com.zeronolidge.speechapp.logic.VoiceStories.FruitPicker
import com.zeronolidge.speechapp.logic.VoicePush
import com.zeronolidge.speechapp.logic.WordStat
import com.zeronolidge.speechapp.logic.talkGoal
import com.zeronolidge.speechapp.logic.tapGoal
import com.zeronolidge.speechapp.ui.Nav
import com.zeronolidge.speechapp.ui.Screen
import com.zeronolidge.speechapp.ui.placeKey
import com.zeronolidge.speechapp.ui.art.BlueberryArt
import com.zeronolidge.speechapp.ui.art.Critter
import com.zeronolidge.speechapp.ui.art.HeroWithPet
import com.zeronolidge.speechapp.ui.art.LocalReduceMotion
import com.zeronolidge.speechapp.ui.art.Mood
import com.zeronolidge.speechapp.ui.art.PaperStyle
import com.zeronolidge.speechapp.ui.art.VoiceBeatScene
import com.zeronolidge.speechapp.ui.art.KitchenEndingScene
import com.zeronolidge.speechapp.logic.Move
import com.zeronolidge.speechapp.ui.art.VoiceListenExtras
import com.zeronolidge.speechapp.ui.art.HolePunchConfetti
import com.zeronolidge.speechapp.ui.art.balloonColor
import com.zeronolidge.speechapp.ui.art.kitchenPropSizeFraction
import com.zeronolidge.speechapp.ui.art.KitchenStripFloor
import com.zeronolidge.speechapp.ui.art.loop
import com.zeronolidge.speechapp.ui.art.paperBalloon
import com.zeronolidge.speechapp.ui.art.voiceTarget
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.mutableFloatStateOf
import com.zeronolidge.speechapp.ui.art.paperCard
import com.zeronolidge.speechapp.ui.components.popIn
import com.zeronolidge.speechapp.ui.components.AnswerCard
import com.zeronolidge.speechapp.ui.components.ContinueAction
import com.zeronolidge.speechapp.ui.components.ContinueHost
import com.zeronolidge.speechapp.ui.components.ContinueReserve
import com.zeronolidge.speechapp.ui.components.ContinueSize
import com.zeronolidge.speechapp.ui.components.LocalApp
import com.zeronolidge.speechapp.ui.components.LocalScreenHeight
import com.zeronolidge.speechapp.ui.components.LocalScreenWidth
import com.zeronolidge.speechapp.ui.components.CornerButtonSize
import com.zeronolidge.speechapp.ui.components.PaperButton
import com.zeronolidge.speechapp.ui.components.PaperChip
import com.zeronolidge.speechapp.ui.components.PaperColorsUi
import com.zeronolidge.speechapp.ui.components.PointingHand
import com.zeronolidge.speechapp.ui.components.ScreenFrame
import com.zeronolidge.speechapp.ui.components.peelIn
import com.zeronolidge.speechapp.ui.components.revealLine
import com.zeronolidge.speechapp.ui.components.wiggleOnTap
import com.zeronolidge.speechapp.ui.platform.rememberMicPermission
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

private enum class VPhase { INTRO, MODEL, LISTEN, WAIT_TAP, ACT, END, GAME, KITCHEN }

/**
 * A voice story (logic/VoiceStories.kt): his word makes each thing happen. Every beat: Rory names
 * the problem, says the word three times (slower the third time), then the listening look (the
 * thing to move glows). His voice pushes the action live ([VoicePush]): louder pushes further,
 * holding the sound keeps it moving, shown as paper wind strips from Rory. Any voice finishes it
 * (the rest gently); a quiet try nudges it and Rory says "Again, together!"; the second try and
 * "I said it!" always finish it. Every success: hole-punch confetti, then Rory says it back and
 * adds one more ("Go! Go, boat!"). A calm goodbye beat, then a sticker.
 */
@Composable
fun VoiceStoryScreen(id: String, nav: Nav, firstBeat: Int = 0) {
    val app = LocalApp.current
    val p = app.progress
    val story = remember(id) { VoiceStories.ready(VoiceStories.byId(id) ?: VoiceStories.boat, p.customWords) }
    var beats by remember(id) { mutableStateOf(story.beats) }
    val mic = rememberMicPermission()
    val scope = rememberCoroutineScope()
    val still = LocalReduceMotion.current
    var index by remember { mutableIntStateOf(-1) }
    var phase by remember { mutableStateOf(VPhase.INTRO) }
    var strengths by remember { mutableStateOf(mapOf<Int, Float>()) }
    var session by remember { mutableIntStateOf(0) }
    var sticker by remember { mutableStateOf<WordStat?>(null) }
    /** The current beat's action, 0 to 1, moved live by his voice (see [VoicePush]). */
    val act = remember { Animatable(0f) }
    /** How hard his voice pushes right now (0 when quiet), for the paper wind strips. */
    var pushNow by remember { mutableFloatStateOf(0f) }
    /** Hole-punch confetti: where, and its 0 to 1 run (1.6 s). */
    var confettiAt by remember { mutableStateOf(Offset(0.5f, 0.5f)) }
    val confetti = remember { Animatable(1f) }
    val model = remember { arrayOf(VoicePush()) }
    /** Modelling on: the sound to model after this beat's move, and whether it was modelled already. */
    val modelSound = remember { arrayOf<String?>(null) }
    val modelledBeat = remember { arrayOf(false) }
    /** The sound whose mouth shape Rory shows while he models it. */
    var mouthCue by remember { mutableStateOf<String?>(null) }
    /** True after a first quiet try (Ruby + Aida's miss flow): Rory leans a little closer while
     * he listens again, instead of a full re-model. Cleared whenever a fresh talk turn starts. */
    var leaning by remember { mutableStateOf(false) }
    /** One pulse of the word chip per word Rory models (the slow third one bigger). */
    var chipBeat by remember { mutableIntStateOf(0) }
    var chipBig by remember { mutableStateOf(false) }
    val chipPulse = remember { Animatable(1f) }
    LaunchedEffect(chipBeat) {
        if (chipBeat > 0 && !still) {
            chipPulse.animateTo(if (chipBig) 1.25f else 1.12f, tween(if (chipBig) 420 else 160))
            chipPulse.animateTo(1f, tween(if (chipBig) 480 else 220))
        }
    }
    // The balloon colour-pattern puzzle (see GameBeat.kt), for the one beat with `game = true`.
    val gameRnd = remember(id) { Random(Random.nextLong()) }
    var puzzle by remember { mutableStateOf<PatternRound?>(null) }
    var gamePhase by remember { mutableStateOf(GameBeatState()) }
    var wrongChoice by remember { mutableIntStateOf(-1) }
    var wiggleBump by remember { mutableIntStateOf(0) }
    // The choice balloons' screen centres (CSS px), for the GAMEBEAT log the screenshot test reads.
    val choiceCenters = remember { arrayOf(Offset.Zero, Offset.Zero, Offset.Zero) }
    fun logGame(g: GameBeatState) {
        val round = puzzle ?: return
        val answerIndex = round.choice.options.indexOf(round.choice.answer)
        val pts = choiceCenters.joinToString(";") { "${it.x.toInt()},${it.y.toInt()}" }
        println("GAMEBEAT phase=${g.phase} choices=$pts answerIndex=$answerIndex")
    }
    // Rory's Kitchen's tap/talk flow (see KitchenBeatState), for the beats with `kitchen != null`.
    var kitchenPhase by remember { mutableStateOf(KitchenBeatState(KitchenFlow.FLIP)) }
    var kitchenRound by remember { mutableStateOf<Choice<String>?>(null) }
    var kitchenHopped by remember { mutableStateOf(setOf<Int>()) }
    var handfulQueued by remember { mutableIntStateOf(0) }
    var lastHandfulMs by remember { mutableLongStateOf(0L) }
    var roryCelebrate by remember { mutableStateOf(false) }
    val handfulOrigin = remember { kotlin.time.TimeSource.Monotonic.markNow() }
    fun handfulNow() = handfulOrigin.elapsedNow().inWholeMilliseconds + 1L
    var kitchenWrong by remember { mutableIntStateOf(-1) }
    var kitchenWiggleBump by remember { mutableIntStateOf(0) }
    // K3a: true for the moment Rory says "Say it out loud!" on a kitchen talk turn, before he
    // goes quiet and listens: his small corner Rory points to his own mouth and a paper speech
    // bubble shows beside him, so a child who can't read the caption still sees, not just hears,
    // that this is his turn to talk.
    var kitchenPointing by remember { mutableStateOf(false) }
    // K-f: Rory's "f" mouth pose (see Critter's own `fPose`), held ~1 s from the moment he starts
    // modelling a word beginning with the "f" sound (VoiceStories.isFWord), whichever beat it's
    // on -- or forced permanently on by the "&fpose=1" test hook (AppServices.testForceFPose), for
    // a screenshot check that can't catch a one-second flash.
    var fPoseFlash by remember { mutableStateOf(false) }
    val fPoseShown = fPoseFlash || app.testForceFPose
    LaunchedEffect(fPoseFlash) {
        if (fPoseFlash) {
            println("FPOSE on")
            delay(1000)
            fPoseFlash = false
            println("FPOSE off")
        }
    }
    // K3a: a tap step (bowl, berries, flip) replays its instruction once if nothing's tapped
    // within about 6 s; reset every time a fresh tap phase begins (see KitchenPhase.TAP's own
    // LaunchedEffect below).
    var kitchenTapReplayed by remember { mutableStateOf(false) }
    // K3d: a kitchen talk turn (mix/pop's own tries, or milk/pour/mmm's) replays its "your turn"
    // line once if nothing's said within about 6 s of listening starting, the same safety net
    // as [kitchenTapReplayed]'s own; reset once per beat (see `startBeat` below), not per try, so
    // it only ever fires once across the whole beat's talk turn(s).
    var kitchenTalkReplayed by remember { mutableStateOf(false) }
    // The kitchen tap tiles' screen centres (CSS px), for the KITCHEN log below. Sized for the
    // most any one flow ever needs at once: the drag step's own four slices (K-fruit).
    val kitchenCenters = remember { Array(8) { Offset.Zero } }
    fun logKitchen(k: KitchenBeatState) {
        val b = beats.getOrNull(index) ?: return
        val tiles = kitchenTiles(b, k.flow, kitchenRound)
        // K6: the counting berries and the cut line live on the counter itself, not in tiles.
        // K-fruit: the banana swipe is one target, same as the butter cut; the drag step is its
        // own four slice targets (kitchenCenters[0] to [3]), neither of which is a tile either.
        val n = when (k.flow) {
            KitchenFlow.COUNT -> k.goal.coerceIn(1, 6)
            KitchenFlow.CUT, KitchenFlow.SWIPE -> 1
            KitchenFlow.DRAG -> 4
            KitchenFlow.PICK -> tiles.size + 1
            KitchenFlow.HANDFUL -> 1
            else -> tiles.size
        }
        // K-fruit: the drag step's own four slice boxes stay put on screen (unlike a counted
        // berry, which hops away) however many have already been sent, so this always logs all
        // four slices' real centres, never zeroed out -- only COUNT's berries do that.
        val pts = (0 until n).joinToString(";") { i ->
            if (k.flow == KitchenFlow.COUNT && i in kitchenHopped) "0,0"
            else kitchenCenters.getOrElse(i) { Offset.Zero }.let { "${it.x.toInt()},${it.y.toInt()}" }
        }
        val cutSuffix = if (k.flow == KitchenFlow.CUT || k.flow == KitchenFlow.SWIPE) " cut=1" else ""
        println("KITCHEN step=$index phase=${k.phase} targets=$pts$cutSuffix")
    }
    // The counter's on-screen span, in landscape (Ruby, K2a): logged once per step AND again
    // whenever the phase changes (K3d), not just on the step's first frame -- a tap flow's own
    // fix (ACT) keeps the same strip-shown layout its tapping just used (see `stripShown` above),
    // but a screenshot check still needs the real drawn position re-measured there, not a stale
    // number from the TAP phase that happened to still read true at the time.
    var kitchenLayoutLoggedStep by remember { mutableStateOf<Pair<Int, VPhase>?>(null) }
    // Bear, Rory, the bowl, the pan and the choice strip's own on-screen boxes (CSS px), logged
    // once per kitchen beat AND again on every phase change (K3d), same reason as above.
    var kitchenRectsLoggedStep by remember { mutableStateOf<Pair<Int, VPhase>?>(null) }
    // Bear's bite lean (K2j): his real on-screen head/seat boxes, the stool and the counter's
    // left edge, logged once at full lean so a screenshot check can confirm his head never
    // actually passes the counter (not just that the math behind the lean says so).
    var kitchenBiteRectsLogged by remember { mutableStateOf(false) }
    // K3e: each kitchen prop's own real drawn box (window px), reported straight from the `Item`
    // node VoiceScenes.kt actually places (`onKitchenPropRect`), not recomputed from the same
    // formula the drawing itself uses -- a formula bug (or a future one) would otherwise agree
    // with itself and never show up in the "KITCHEN props" log. Plain mutable state (not Compose
    // state): written imperatively from a layout callback and only ever read from another one,
    // never used to drive recomposition.
    val kitchenPropRects = remember { mutableMapOf<Prop, androidx.compose.ui.geometry.Rect>() }
    fun logBiteRects(line: String) {
        if (kitchenBiteRectsLogged) return
        kitchenBiteRectsLogged = true
        println(line)
    }
    fun micOk() = p.useMic && app.voice.available && mic.granted()
    fun line(k: Int) = beats[k].line(p.speechStep)
    fun strength(k: Int) = strengths[k] ?: 0.7f

    // Rory's Kitchen's own ending (Ruby's K2c): the stack of pancakes, Bear's bite, the sticker's
    // flight into the backpack and the carry-on bye, in place of every other story's "tap the big
    // green arrow" wait (see KitchenEnding.kt). [kitchenEnd] null until the last beat's fix has
    // played; [kitchenSticker] is the sticker's 0 to 1 flight, [backpackBounce] its little landing
    // bounce, [backpackCenter] the backpack icon's own window position once it's drawn (see the
    // `top` row below), captured so the sticker can arc into exactly where it sits.
    // Rory's Fruit Salad is a sibling of Rory's Kitchen (same counter/bowl/Rory/Bear, same
    // ending), so both share every `isKitchenStory`-gated bit of this screen.
    // test41: Bruno's Birthday Cake is Rory's Fruit Salad's sibling (same kitchen, same finger
    // stir, idle help, hidden next button, Play again), so it rides every fruit-salad gate too.
    val isCakeStory = story.id == "birthdaycake"
    val isKitchenStory = story.id == "kitchen" || story.id == "fruitsalad" || isCakeStory
    val isFruitSaladStory = story.id == "fruitsalad" || isCakeStory
    var kitchenEnd by remember { mutableStateOf<KitchenEndStage?>(null) }
    // Rory's Fruit Salad's own ending (K-fruit): once the sticker's landed and the bowl's held
    // for a moment, this replaces the usual bye+auto-carry-on with one big "Play again" button
    // (no score, no number token) -- true once that hold is over.
    var fruitEndReady by remember { mutableStateOf(false) }
    val kitchenSticker = remember { Animatable(0f) }
    val backpackBounce = remember { Animatable(1f) }
    /** How far into leaning in for his bite Bear currently is, 0 to 1 (K2e): eases in then back
     * out within [KitchenEndStage.BITE]'s own span, so he visibly reaches for the stack and
     * settles again rather than just popping into a held lean. */
    val bearLean = remember { Animatable(0f) }
    var backpackCenter by remember { mutableStateOf<Offset?>(null) }
    var sceneOrigin by remember { mutableStateOf<Offset?>(null) }

    // Rory's Fruit Salad's own fruit picker (K-fruit picker): 3 of the 4 fruits, in the order he
    // picked them -- `beats` grows as each is picked (see `pickFruit` below), so this is the one
    // place that order is actually remembered (the spliced beats themselves carry no ordering of
    // their own once a later fruit's beats sit after them).
    var pickedFruits by remember(id) { mutableStateOf(listOf<FruitPicker.Fruit>()) }
    // A new visit (opening the story) drops any pieces a previous play left in the shared bowl.
    remember(id) { com.zeronolidge.speechapp.ui.art.beginFruitVisit() }

    // Rory's Fruit Salad's own recipe card (the 3 picked fruits, plus the fork), ticked off as
    // each step finishes: derived straight from which beat he's on and how far its own fix has
    // got, never a separate flag that could drift out of step with what's actually drawn (see
    // PropArt's own `fruitSliced`/`fruitInBowl`/`fruitBerriesIn`/`strawberryIn`/`grapeIn`/
    // `fruitStirring`, computed the same way below). The banana alone keeps its own 2-stage look
    // (sliced, then in the bowl); the other 3 fruits go straight from the counter to the bowl the
    // moment their own tap step's fix plays.
    val fruitSliceIndex = if (isFruitSaladStory) beats.indexOfFirst { it.kitchen == KitchenFlow.SWIPE } else -1
    val fruitDragIndex = if (isFruitSaladStory) beats.indexOfFirst { it.kitchen == KitchenFlow.DRAG } else -1
    val fruitSliced = isFruitSaladStory && fruitSliceIndex >= 0 && (index > fruitSliceIndex || (index == fruitSliceIndex && phase == VPhase.ACT))
    val fruitInBowl = isFruitSaladStory && fruitDragIndex >= 0 && (index > fruitDragIndex || (index == fruitDragIndex && phase == VPhase.ACT))
    fun fruitPrepped(fruit: FruitPicker.Fruit): Boolean =
        isFruitSaladStory && com.zeronolidge.speechapp.logic.FruitPick.inBowl(beats, index, phase == VPhase.ACT, fruit)
    val strawberryIn = fruitPrepped(FruitPicker.Fruit.STRAWBERRY)
    val grapeIn = fruitPrepped(FruitPicker.Fruit.GRAPE)
    val blueberryIn = fruitPrepped(FruitPicker.Fruit.BLUEBERRY)
    val blueberryCount = when {
        blueberryIn -> KitchenHandful.MAX_IN_BOWL
        beats.getOrNull(index)?.kitchen == KitchenFlow.HANDFUL -> KitchenHandful.berriesInBowl(kitchenHopped.size)
        else -> 0
    }
    val fruitDoneFlags = mapOf(
        FruitPicker.Fruit.BANANA to fruitInBowl, FruitPicker.Fruit.STRAWBERRY to strawberryIn,
        FruitPicker.Fruit.GRAPE to grapeIn, FruitPicker.Fruit.BLUEBERRY to blueberryIn,
        FruitPicker.Fruit.ORANGE to fruitPrepped(FruitPicker.Fruit.ORANGE), FruitPicker.Fruit.APPLE to fruitPrepped(FruitPicker.Fruit.APPLE),
    )
    // test44: how many of his own talk turns the picked fruits have used so far (max 2, + "Fork!")
    var fruitTalks by remember(id) { mutableStateOf(0) }
    // The fork beat is always the last one spliced in (once the 3rd fruit is picked), so this is
    // true only while ITS fix is playing -- never confused with a fruit's own fix (those are
    // never beats.lastIndex while the fork hasn't been spliced in yet, and once it has, no later
    // beat ever gets added). KitchenEndingScene (VoiceScenes.kt) draws its own ending-only
    // FruitBowlArt with `fruitStirring = true` hardcoded, independently of this flag, so the fork
    // keeps stirring through the cheer and the rest of the ending.
    val hasSpoonBeat = isFruitSaladStory && beats.isNotEmpty() && beats.last() == FruitPicker.spoon
    val fruitStirring = hasSpoonBeat && index == beats.lastIndex && phase == VPhase.ACT
    // test40: the fork finale's own finger stir (between the fork beat's fix and the ending)
    var bowlStirLive by remember(id) { mutableStateOf(false) }
    var spoonStirDone by remember(id) { mutableStateOf(false) }
    // read here (not only inside the effect) so this scope recomposes when the stir starts
    val stirLiveNow = bowlStirLive
    androidx.compose.runtime.SideEffect {
        if (isFruitSaladStory && !isCakeStory) {
            val inSet = fruitDoneFlags.filterValues { it }.keys
            if (com.zeronolidge.speechapp.ui.art.FruitScene.inBowl.value != inSet) com.zeronolidge.speechapp.ui.art.FruitScene.inBowl.value = inSet
            if (com.zeronolidge.speechapp.ui.art.FruitScene.topDown.value != stirLiveNow) {
                com.zeronolidge.speechapp.ui.art.FruitScene.topDown.value = stirLiveNow
                println("KITCHEN topdown=$stirLiveNow")
            }
        }
    }
    // test41: the cake's own props, derived from which step he's on (see CakeScene).
    var cakeStirDone by remember(id) { mutableStateOf(false) }
    val cakeI = if (isCakeStory) index else -99
    val cakeAct = phase == VPhase.ACT
    val cakeEnded = isCakeStory && (phase == VPhase.END || kitchenEnd != null)
    val cakePouring = cakeI == 0 && cakeAct
    val cakeFlourIn = cakeI >= 1 || cakePouring
    val cakeBaking = cakeI == 2 && cakeAct
    val cakeBaked = cakeI > 2
    val cakeLit = (cakeI == 4 && cakeAct) || (cakeI == 5 && !cakeAct && !cakeEnded)
    val cakeBlown = (cakeI == 5 && cakeAct) || cakeEnded
    val cakeNose = cakePouring || (cakeI == 1 && !bowlStirLive && !cakeStirDone)
    val cakeLeanTarget = if ((cakeI == 5 && phase != VPhase.INTRO) || cakeEnded) 1f else 0f
    val cakeLean by androidx.compose.animation.core.animateFloatAsState(cakeLeanTarget, tween(if (still) 0 else 700), label = "cakeLean")
    androidx.compose.runtime.SideEffect {
        if (isCakeStory) {
            com.zeronolidge.speechapp.ui.art.CakeScene.pouring.value = cakePouring
            com.zeronolidge.speechapp.ui.art.CakeScene.flourIn.value = cakeFlourIn
            com.zeronolidge.speechapp.ui.art.CakeScene.mixed.value = cakeStirDone
            com.zeronolidge.speechapp.ui.art.CakeScene.baking.value = cakeBaking
            com.zeronolidge.speechapp.ui.art.CakeScene.baked.value = cakeBaked
            com.zeronolidge.speechapp.ui.art.CakeScene.lit.value = cakeLit
            com.zeronolidge.speechapp.ui.art.CakeScene.blown.value = cakeBlown
            com.zeronolidge.speechapp.ui.art.CakeScene.nosePuff.value = cakeNose
        }
    }
    // test42: the blow turn -- ~10 s of listening in two halves; between them (if nothing's been
    // heard yet) Rory demos a big puff ("Watch me, whoosh!"). The big picture tap button (and the
    // hand on the cake) comes up 4 s into his turn and stays for the rest of it.
    var blowListenStarted by remember(id) { mutableStateOf(false) }
    var blowDemoDone by remember(id) { mutableStateOf(false) }
    var blowHint by remember(id) { mutableStateOf(false) }
    var blowBtnKey by remember(id) { mutableStateOf("") }
    LaunchedEffect(cakeI) {
        if (cakeI != 5) { blowListenStarted = false; blowDemoDone = false; blowHint = false }
    }
    LaunchedEffect(blowListenStarted) {
        if (blowListenStarted) { delay(4000); if (cakeI == 5 && (phase == VPhase.LISTEN || phase == VPhase.WAIT_TAP || phase == VPhase.MODEL)) { blowHint = true; println("KITCHEN blow backup shown") } }
    }
    val blowTurn = cakeI == 5 && blowListenStarted && (phase == VPhase.LISTEN || phase == VPhase.WAIT_TAP || phase == VPhase.MODEL)

    lateinit var startBeat: (Int) -> Unit
    lateinit var startKitchenTalk: () -> Unit
    lateinit var startKitchenEnding: () -> Unit

    fun finish() {
        p.finishVoiceStory(story.id)
        // The sticker for his collection (shiny).
        sticker = p.recordWord(story.sticker.first, story.sticker.second, clear = true, heard = false)
        phase = VPhase.END
        if (isKitchenStory) {
            startKitchenEnding()
        } else {
            app.celebrate(story.ending)
            app.rememberInstruction("${story.ending} Tap the big green arrow.")
        }
    }

    /** It worked: hole-punch confetti at the thing that moved (gone in under 2 s). */
    fun cheer(k: Int) {
        confettiAt = voiceTarget(beats[k], act.value, strength(k))
        scope.launch {
            confetti.snapTo(0f)
            confetti.animateTo(1f, tween(if (still) 0 else 1600))
        }
    }

    /** After the action: Rory says it back and adds one more, tells what happened, and the story goes on. */
    fun after(k: Int, heard: Boolean, micUsed: Boolean) {
        val s = session
        // Modelling on, after a confident near-miss: the move has played; now Rory models the
        // sound once, clearly, with his mouth shape, and listens for one more try (any try is fine).
        modelSound[0]?.let { id ->
            modelSound[0] = null
            modelledBeat[0] = true
            val target = SpeechContent.sounds.first { it.id == id }
            phase = VPhase.MODEL
            app.listening = false
            mouthCue = id
            app.speaker.say("Listen. ${target.modelSound}. ${line(k)}.")
            app.speaker.then("One more time!") {
                if (s != session) return@then
                mouthCue = null
                phase = VPhase.LISTEN
                app.listening = true
                val again = app.wordCheck(line(k), beats[k].sound, modeled = true)
                app.voice.listenTry(5000, onLevel = { app.listenLevel = it }, onVoice = null, words = again?.grammar,
                    onWords = { h -> again?.let { app.wordHeard(it, h) } }) { _ ->
                    if (s != session) return@listenTry
                    app.listening = false
                    app.listenLevel = 0f
                    after(k, heard, micUsed)
                }
            }
            return
        }
        phase = VPhase.ACT
        val b = beats[k]
        // The colour talk turn just finished: Rory models the pop once, then waits for his own
        // pop (see GameBeatPhase.MODEL_POP); nothing here records a word or a gem yet, since the
        // beat isn't done until he's popped it himself.
        if (b.game && gamePhase.phase == GameBeatPhase.TALK_COLOUR) {
            p.gameBeatResult(gamePhase.rightFirstTry)
            gamePhase = gamePhase.talked()
            logGame(gamePhase)
            return
        }
        // The pop talk turn just finished (his voice, or "I said it!"): the fix is about to play
        // (success line + sticker).
        if (b.game) {
            gamePhase = gamePhase.popped()
            logGame(gamePhase)
        }
        // A kitchen talk turn just finished (his voice, or "I said it!"): one more counted; a
        // flow with several tries (stir, bubbles) repeats the same listening turn, otherwise the
        // fix below plays, same as any other beat.
        if (b.kitchen != null) {
            val next = kitchenPhase.talked()
            kitchenPhase = next
            logKitchen(next)
            if (next.phase == KitchenPhase.TALK) {
                startKitchenTalk()
                return
            }
        }
        p.recordWord(b.word, b.emoji, clear = heard, heard = micUsed)
        p.skillSpeechTry(b.word, b.sound)
        p.skillTry("story:${story.id}")
        if (micUsed) p.speechResult(heard)
        p.addGem()?.let { app.showGift(it) }
        val originalBeat = com.zeronolidge.speechapp.logic.VoiceStories.byId(story.id)?.beats?.getOrNull(story.beats.indexOf(b))
        val successLine = com.zeronolidge.speechapp.logic.StoryPraise.line(b.success, voice = heard)
        val alternateSuccess = com.zeronolidge.speechapp.logic.StoryPraise.line(originalBeat?.success ?: "Good trying!", voice = heard)
        app.speaker.say(com.zeronolidge.speechapp.logic.StickerVoice.pick(app.speaker, successLine, alternateSuccess, successLine == alternateSuccess)) {
            if (s != session) return@say
            if (b.game) { gamePhase = gamePhase.closed(); logGame(gamePhase) }
            if (b.kitchen != null) { kitchenPhase = kitchenPhase.closed(); logKitchen(kitchenPhase) }
            if (b.backdrop == Backdrop.KITCHEN && b.kitchen == null) println("KITCHEN step=$k phase=DONE")
            when {
                isCakeStory && b == com.zeronolidge.speechapp.logic.VoiceStories.CakeSteps.flourTalk -> {
                    // test41: Rory's own "Mix!" while the child circles the bowl.
                    cakeStirDone = false
                    bowlStirLive = true
                    println("KITCHEN stir start")
                    app.speaker.say("Mix! Mix!")
                }
                k + 1 >= beats.size && isFruitSaladStory && b == FruitPicker.spoon -> {
                    spoonStirDone = false
                    bowlStirLive = true
                    println("KITCHEN stir start")
                }
                k + 1 >= beats.size -> finish()
                // After about 12 minutes of play: straight to the calm goodbye beat.
                !beats[k + 1].goodbye && app.sessionLong() -> startBeat(beats.lastIndex)
                else -> startBeat(k + 1)
            }
        }
    }

    /** The rest of the action at a gentle speed ("I said it!", or after a try), then confetti and Rory's echo. */
    fun finishGently(k: Int, heard: Boolean, micUsed: Boolean) {
        val s = session
        app.listening = false
        pushNow = 0f
        strengths = strengths + (k to model[0].strength)
        phase = VPhase.ACT
        scope.launch {
            if (act.value < 1f) act.animateTo(1f, tween(if (still) 0 else (1400 * (1f - act.value)).toInt().coerceAtLeast(250)))
            if (s != session) return@launch
            cheer(k)
            after(k, heard, micUsed)
        }
    }

    fun waitForTap(k: Int, ask: String) {
        phase = VPhase.WAIT_TAP
        // Rory still listens the same way, beside the "I said it!" button.
        app.listening = true
        app.speaker.say(ask)
        app.rememberInstruction("${line(k)}! $ask")
    }

    lateinit var listen: (Int) -> Unit
    listen = { k ->
        val s = session
        // Rory's Kitchen's plain talk-turn beats only (the flow beats log their own TALK through
        // KitchenBeatState/logKitchen); see the NAME log in startBeat and the DONE log in after().
        if (beats.getOrNull(k)?.let { it.backdrop == Backdrop.KITCHEN && it.kitchen == null } == true) println("KITCHEN step=$k phase=TALK")
        // K3e: the small kitchen Rory hides and the big listening Rory (cupped ear, `Mood.LISTEN`)
        // takes over as soon as a kitchen talk turn starts listening, mic or no mic (both branches
        // below set `app.listening = true`).
        if (beats.getOrNull(k)?.backdrop == Backdrop.KITCHEN) println("KITCHEN pose=CUP_EAR step=$k")
        val isBlow = isCakeStory && beats.getOrNull(k) == com.zeronolidge.speechapp.logic.VoiceStories.CakeSteps.blow
        if (isBlow) blowListenStarted = true
        val blowFirstHalf = isBlow && !blowDemoDone
        val win = when { blowFirstHalf -> 4500L; isBlow -> 5500L; else -> 3500L }
        fun warmAutoAdvance() {
            if (s != session || phase != VPhase.LISTEN) return
            if (blowFirstHalf) {
                // test42: nothing heard yet -- Rory shows him how (a big puff that makes the
                // flames lean right over), then listens again for the rest of the ~10 s.
                blowDemoDone = true
                app.listening = false
                app.listenLevel = 0f
                phase = VPhase.MODEL
                println("KITCHEN blow demo")
                com.zeronolidge.speechapp.ui.art.CakeScene.gust.value = true
                app.speaker.say("Watch me, whoosh!") {
                    com.zeronolidge.speechapp.ui.art.CakeScene.gust.value = false
                    if (s == session && phase == VPhase.MODEL) listen(k)
                }
                return
            }
            leaning = false
            app.listening = false
            app.listenLevel = 0f
            pushNow = 0f
            val fallback = beats[k].kitchenFallback
            if (fallback != null) {
                phase = VPhase.MODEL
                kitchenPointing = true
                println("KITCHEN fallback step=$k text=$fallback")
                app.speaker.say(fallback) {
                    kitchenPointing = false
                    if (s == session) finishGently(k, heard = false, micUsed = false)
                }
            } else {
                finishGently(k, heard = false, micUsed = false)
            }
        }
        if (!micOk()) {
            // Give a warm ~3.5 s listening window so the child can speak to Rory, then warmly
            // celebrate and advance (or tap "I said it!" at any moment to advance early).
            phase = VPhase.LISTEN
            app.listening = true
            scope.launch {
                delay(win)
                warmAutoAdvance()
            }
        } else {
            phase = VPhase.LISTEN
            app.listening = true
            var reached = false
            val listenStartedAt = kotlin.time.TimeSource.Monotonic.markNow()
            val check = app.wordCheck(line(k), beats[k].sound, modeled = !model[0].waiting)
            lateinit var handle: (VoiceTry) -> Unit
            // test42: the blow turn keeps its own clock (the mic's own window runs long while it
            // settles on the room), so the demo lands at ~4.5 s and the turn ends by ~10 s.
            var cut = false
            if (isBlow) scope.launch {
                delay(win)
                if (s == session && phase == VPhase.LISTEN) {
                    cut = true
                    app.voice.cancel()
                    println("VOICETURN story=${story.id} beat=$k counted=true why=warm-advance blowclock=$win")
                    warmAutoAdvance()
                }
            }
            app.voice.listenTry(
                win.toInt(),
                onLevel = { app.listenLevel = it },
                onVoice = {
                    // As soon as any vocal sound above ambient noise is heard, nudge the prop live
                    // and complete the turn promptly so the child never has to repeat himself.
                    if (s == session && phase == VPhase.LISTEN) {
                        scope.launch {
                            delay(250)
                            if (s == session && phase == VPhase.LISTEN) {
                                app.voice.cancel()
                                handle(VoiceTry.HEARD)
                            }
                        }
                    }
                },
                onPush = { push ->
                    if (s == session && phase == VPhase.LISTEN) {
                        pushNow = push
                        if (push > 0f && !reached) {
                            reached = model[0].feed(push, 50)
                            strengths = strengths + (k to model[0].strength)
                            val to = model[0].progress
                            scope.launch { act.animateTo(to, tween(if (still) 0 else 70)) }
                            if (reached) cheer(k)
                        }
                    }
                },
                words = check?.grammar,
                onWords = { heard -> check?.let { app.wordHeard(it, heard) } },
                mode = model[0].mode,
            ) { t -> handle(t) }
            handle = handle@{ t ->
                if (s != session || phase != VPhase.LISTEN || cut) return@handle
                app.listenLevel = 0f
                pushNow = 0f
                val countedAsHeard = t == VoiceTry.HEARD || t == VoiceTry.SOFT
                model[0].afterTry(heard = countedAsHeard, soft = false)
                val why = if (countedAsHeard) "voiced" else "warm-advance"
                println(
                    "VOICETURN story=${story.id} beat=$k try=${model[0].tries} peak=${app.voice.lastPeak} " +
                        "voicedMs=${app.voice.lastVoicedMs} room=${app.voice.room ?: 0f} threshold=${app.voice.threshold} " +
                        "counted=true why=$why",
                )
                if (countedAsHeard) {
                    leaning = false
                    if (reached) {
                        phase = VPhase.ACT
                        app.listening = false
                        after(k, heard = true, micUsed = true)
                    } else {
                        finishGently(k, heard = true, micUsed = true)
                    }
                } else {
                    // If the mic failed immediately (NO_MIC), still give the child the full ~3.5 s
                    // window to speak before warmly celebrating and advancing.
                    val elapsedMs = listenStartedAt.elapsedNow().inWholeMilliseconds
                    val remainingMs = (win - elapsedMs).coerceAtLeast(0L)
                    if (remainingMs > 100L) {
                        scope.launch {
                            delay(remainingMs)
                            warmAutoAdvance()
                        }
                    } else {
                        warmAutoAdvance()
                    }
                }
            }
        }
    }

    /** Rory's Kitchen's own talk turns (K3a): once he's said the word, a clear spoken "your turn"
     * cue, said once, before he goes quiet and listens, with his small corner Rory pointing to his
     * own mouth and a paper speech bubble beside him the whole time he's talking (both cleared
     * once listening starts: the big listening Rory, with his cupped ear, takes over). K3d: the
     * cue names the word itself ("Milk! Now you say it... milk!", [VoiceStories.kitchenYourTurnLine])
     * instead of the old one-size "Say it out loud!" every word shared, so a child who can't read
     * the caption still hears which word is his turn to say, not just that it's his turn. Shared
     * by [modelWord]'s first model and [modelKitchenWord]'s later tries (mix again, pop again). */
    fun kitchenSayItOutLoud(k: Int, s: Int) {
        if (s != session) return
        kitchenPointing = true
        println("KITCHEN pose=POINT_MOUTH step=$k")
        app.speaker.then(VoiceStories.kitchenYourTurnLine(beats[k].word)) {
            kitchenPointing = false
            if (s == session && phase == VPhase.MODEL) listen(k)
        }
    }

    /** K-f: flashes Rory's "f" mouth pose for about a second, right as he starts modelling [k]'s
     * word, when that word begins with the "f" sound. */
    fun triggerFPose(k: Int) {
        if (VoiceStories.isFWord(beats[k].word)) fPoseFlash = true
    }

    /** Rory says the word three times, slower the third time (the word chip pulses once as each
     * one starts, the slow third one bigger), then listens. Shared by every beat's model turn and,
     * once the puzzle below has picked a word, the game beat's own. */
    fun modelWord(k: Int, s: Int) {
        val say = line(k)
        triggerFPose(k)
        fun pulse(big: Boolean) { if (s == session) { chipBig = big; chipBeat++ } }
        pulse(false)
        if (beats[k].backdrop == Backdrop.KITCHEN) {
            // Kitchen (Aida, K3e): the "your turn" cue already opens by naming the word
            // ("Milk! Now you say it... milk!"), so it IS the model -- no separate plain-word
            // model first (that doubled up the word, same bug as the bubbles beat's "pop pop pop").
            pulse(true)
            kitchenSayItOutLoud(k, s)
            return
        }
        app.speaker.say(say) { pulse(false) }
        app.speaker.then(say) { pulse(true) }
        app.speaker.then(say, slow = true) { if (s == session && phase == VPhase.MODEL) listen(k) }
    }

    startBeat = { k ->
        session++
        val s = session
        index = k
        // A page reload carries on from this beat.
        app.notePlace(com.zeronolidge.speechapp.ui.Screen.VoiceStory(id, k).placeKey())
        model[0] = VoicePush(VoicePush.modeFor(beats[k].sound))
        modelSound[0] = null
        modelledBeat[0] = false
        leaning = false
        mouthCue = null
        pushNow = 0f
        scope.launch { act.snapTo(0f) }
        app.listening = false
        kitchenPointing = false
        kitchenTalkReplayed = false
        val b = beats[k]
        if (b.kitchen != null) {
            // Rory names the problem, then its tap or talk flow plays out (see KitchenBeatState);
            // the kitchen effect below drives it on from there.
            kitchenPhase = KitchenBeatState(flow = b.kitchen, goal = b.kitchenGoal)
            if (b.kitchen == com.zeronolidge.speechapp.logic.KitchenFlow.SWIPE) com.zeronolidge.speechapp.ui.art.clearBananaCuts()
            kitchenRound = if (b.kitchen == KitchenFlow.TAP_CHOICE) KitchenGame.tapRound(b.word, b.kitchenChoices.size + 1, gameRnd) else null
            kitchenHopped = emptySet()
            handfulQueued = 0
            lastHandfulMs = 0L
            roryCelebrate = false
            kitchenWrong = -1
            kitchenTapReplayed = false
            phase = VPhase.KITCHEN
            app.rememberInstruction(b.problem)
            b.caption?.let { println("KITCHEN cue step=$k text=$it") }
            logKitchen(kitchenPhase)
            app.speaker.say(b.problem) {
                if (s == session && kitchenPhase.phase == KitchenPhase.NAME) {
                    kitchenPhase = kitchenPhase.named()
                    logKitchen(kitchenPhase)
                    if (b.kitchen == KitchenFlow.PICK) println("KITCHEN picker")
                }
            }
        } else if (b.game) {
            // The puzzle comes first: Rory names it, then waits for a tap (see GameBeatState).
            // Which word he ends up saying isn't known until it's solved, so the usual "say the
            // word three times" wait till then.
            puzzle = BalloonGame.make(p.gamePatternStep, gameRnd)
            gamePhase = GameBeatState()
            wrongChoice = -1
            phase = VPhase.GAME
            app.rememberInstruction(b.problem)
            logGame(gamePhase)
            app.speaker.say(b.problem) { if (s == session) { gamePhase = gamePhase.named(); logGame(gamePhase) } }
        } else {
            phase = VPhase.MODEL
            app.rememberInstruction(
                if (b.backdrop == Backdrop.KITCHEN) "${b.problem} ${line(k)}! Say it out loud!"
                else "${b.problem} ${line(k)}. ${line(k)}. ${line(k)}.",
            )
            // Rory's Kitchen's plain talk-turn beats (milk, pour, "mmm") carry no KitchenFlow of
            // their own, but Ruby's K2c test script still drives them from the same KITCHEN log
            // the flow beats print (see `listen`/`after` below for TALK/DONE).
            if (b.backdrop == Backdrop.KITCHEN) {
                println("KITCHEN step=$k phase=NAME")
                b.caption?.let { println("KITCHEN cue step=$k text=$it") }
            }
            app.speaker.say(b.problem) { modelWord(k, s) }
        }
    }

    /** The puzzle is solved (right away, or after Rory showed the answer): the word to say is
     * now known, so the usual talk turn (full listening look, "I said it!") plays out exactly
     * like any other beat's. The balloon slides into the gap flat (Move.SLIDE); it won't inflate
     * until he pops it himself, in the second talk turn below. */
    fun startGameTalk() {
        val k = index
        val round = puzzle ?: return
        val word = BalloonGame.talkWord(round.choice.answer)
        val fixed = beats[k].copy(
            lines = BalloonGame.lines(word),
            sound = BalloonGame.sound(word),
            prop = Prop.GAP_BALLOON,
            gapColor = round.choice.answer,
        )
        beats = beats.toMutableList().also { it[k] = fixed }
        val s = session
        phase = VPhase.MODEL
        app.listening = false
        app.rememberInstruction("${fixed.line(p.speechStep)}. ${fixed.line(p.speechStep)}. ${fixed.line(p.speechStep)}.")
        modelWord(k, s)
    }

    /** Rory's asked for the pop once (see GameBeatPhase.MODEL_POP -> TALK_POP): the second talk
     * turn plays out just like any other beat's (full listening look, "I said it!" backup, the
     * same quiet/re-prompt rules), but never moves on by itself. Only his pop (or "I said it!")
     * inflates the balloon (Move.GROW; see VoiceBeatScene's Prop.GAP_BALLOON look). */
    fun startGamePop() {
        val k = index
        val fixed = beats[k].copy(lines = BalloonGame.popLines, sound = "p", move = Move.GROW, success = BalloonGame.success())
        beats = beats.toMutableList().also { it[k] = fixed }
        model[0] = VoicePush(VoicePush.modeFor("p"))
        modelSound[0] = null
        modelledBeat[0] = false
        leaning = false
        mouthCue = null
        pushNow = 0f
        scope.launch { act.snapTo(0f) }
        app.listening = false
        phase = VPhase.MODEL
        app.rememberInstruction("${fixed.line(p.speechStep)}! Say it out loud! Then tap the big green I said it button.")
        listen(k)
    }

    /** A kitchen talk turn's single model (K3e: the per-word "your turn" cue IS the model --
     * [VoiceStories.kitchenYourTurnLine] already opens by naming the word, "Pop!" -- so this no
     * longer says the plain word again first; that left the bubbles beat's own try sounding like
     * nothing but "pop" repeated with no audible "now you say it" at all). */
    fun modelKitchenWord(k: Int, s: Int) {
        triggerFPose(k)
        if (s == session) { chipBig = false; chipBeat++ }
        // K6: a "how many?" ask never says the answer first -- Rory's question (the beat's own
        // problem line, already said) is the cue; he just cups his ear and waits.
        if (beats[k].kitchen == KitchenFlow.ASK) { if (s == session && phase == VPhase.MODEL) listen(k); return }
        kitchenSayItOutLoud(k, s)
    }

    startKitchenTalk = {
        val k = index
        val s = session
        // A flow with several tries (stir, bubbles) calls this again for each one: a fresh push
        // and a fresh action, so each stir or pop plays out in full -- including its own 6 s
        // replay watchdog (K3e: without resetting this, only the FIRST stir/pop try could ever
        // get a replay if the mic hung; a later try stalling the same way would wait forever).
        kitchenTalkReplayed = false
        model[0] = VoicePush(VoicePush.modeFor(beats[k].sound))
        modelSound[0] = null
        modelledBeat[0] = false
        leaning = false
        mouthCue = null
        pushNow = 0f
        scope.launch { act.snapTo(0f) }
        app.listening = false
        phase = VPhase.MODEL
        app.rememberInstruction("${line(k)}! Say it out loud! Then tap the big green I said it button.")
        modelKitchenWord(k, s)
    }

    // Rory's Kitchen's own ending (Ruby's K2c): no tap needed anywhere in this sequence (see
    // KitchenEnding.kt for the timed stages); the story carries on by itself once Rory's bye line
    // finishes, same place every other story's "tap the big green arrow" would have sent him
    // (nav.go(Screen.Rest) when the sitting's run long, else nav.home()). 🏠 keeps working
    // throughout, since it's drawn by ScreenFrame, outside this whole sequence.
    startKitchenEnding = {
        val s = session
        kitchenEnd = KitchenEndStage.STACK
        println("KITCHEN end stage=STACK")
        scope.launch {
            delay(KitchenEnding.STACK_MS.toLong())
            if (s != session) return@launch
            kitchenEnd = KitchenEndStage.BITE
            println("KITCHEN end stage=BITE")
            bearLean.snapTo(0f)
            launch {
                bearLean.animateTo(1f, tween(if (still) 0 else KitchenEnding.LEAN_IN_MS))
                delay(if (still) 0L else KitchenEnding.LEAN_HOLD_MS.toLong())
                bearLean.animateTo(0f, tween(if (still) 0 else KitchenEnding.LEAN_SETTLE_MS))
            }
            if (isFruitSaladStory) {
                // K-fruit11: the cheer, then the bonus line, then hold the finished bowl, then
                // one big Play again -- no sticker flight / backpack token (it showed a stray
                // number chip that jumped to the map when tapped).
                val cheer = kotlinx.coroutines.CompletableDeferred<Unit>()
                println("KITCHEN end stage=CHEER")
                app.speaker.say(if (isCakeStory) "Happy birthday, Bruno!" else "Fruit salad!") { cheer.complete(Unit) }
                cheer.await()
                if (s != session) return@launch
                val yum = kotlinx.coroutines.CompletableDeferred<Unit>()
                println("KITCHEN end stage=YUM")
                app.speaker.say(if (isCakeStory) "You did it! Bruno loves his cake!" else "Yum! Bruno loves it!") { yum.complete(Unit) }
                yum.await()
                if (s != session) return@launch
                // Island story: Rory's one link line, taking the dish to the island party.
                com.zeronolidge.speechapp.logic.IslandStory.linkLines[story.id]?.let { line ->
                    val link = kotlinx.coroutines.CompletableDeferred<Unit>()
                    println("KITCHEN end stage=LINK")
                    app.speaker.say(line) { link.complete(Unit) }
                    link.await()
                    if (s != session) return@launch
                }
                println("KITCHEN end stage=HOLD")
                delay(KitchenEnding.FRUIT_HOLD_MS.toLong())
                if (s != session) return@launch
                fruitEndReady = true
                println("KITCHEN end stage=PLAY_AGAIN")
                return@launch
            }
            delay(KitchenEnding.BITE_MS.toLong())
            if (s != session) return@launch
            kitchenEnd = KitchenEndStage.STICKER_FLY
            println("KITCHEN end stage=STICKER_FLY")
            kitchenSticker.snapTo(0f)
            launch { kitchenSticker.animateTo(1f, tween(if (still) 0 else KitchenEnding.FLY_MS)) }
            delay(KitchenEnding.FLY_MS.toLong())
            if (s != session) return@launch
            kitchenEnd = KitchenEndStage.IN_BACKPACK
            println("KITCHEN end stage=IN_BACKPACK")
            launch {
                backpackBounce.snapTo(1f)
                backpackBounce.animateTo(1.35f, tween(if (still) 0 else 140))
                backpackBounce.animateTo(1f, tween(if (still) 0 else 160))
            }
            delay(KitchenEnding.BOUNCE_MS.toLong())
            if (s != session) return@launch
            // Rory's Fruit Salad: hold the finished bowl a moment, then offer one big "Play
            // again" button instead of carrying on by itself -- never a score or number token.
            // A long sitting still wraps up the usual way (home/rest), same as every other story.
            if (isFruitSaladStory && !app.sessionLong()) {
                println("KITCHEN end stage=HOLD")
                delay(KitchenEnding.FRUIT_HOLD_MS.toLong())
                if (s != session) return@launch
                fruitEndReady = true
                println("KITCHEN end stage=PLAY_AGAIN")
                return@launch
            }
            kitchenEnd = KitchenEndStage.BYE
            println("KITCHEN end stage=BYE")
            app.rememberInstruction(story.ending)
            app.speaker.say(story.ending) {
                if (s != session) return@say
                scope.launch {
                    delay(KitchenEnding.LEAVE_DELAY_MS.toLong())
                    if (s != session) return@launch
                    println("KITCHEN end stage=LEAVE")
                    if (app.sessionLong()) nav.go(Screen.Rest) else nav.home()
                }
            }
        }
    }

    /** Rory's Fruit Salad's own "Play again" (K-fruit): back to the first beat, with the ending
     * sequence's own animations reset so the next finish plays it fresh. */
    fun restartFruitSalad() {
        com.zeronolidge.speechapp.ui.art.beginFruitVisit()
        fruitEndReady = false
        kitchenEnd = null
        sticker = null
        pickedFruits = emptyList()
        fruitTalks = 0
        cakeStirDone = false
        spoonStirDone = false
        if (isCakeStory) com.zeronolidge.speechapp.ui.art.CakeScene.reset()
        beats = story.beats
        scope.launch {
            kitchenSticker.snapTo(0f)
            backpackBounce.snapTo(1f)
            bearLean.snapTo(0f)
        }
        startBeat(0)
    }

    /** A tap on one of the kitchen flow's tiles (ignored outside its TAP phase; see KitchenBeatState). */
    fun tapKitchen(i: Int) {
        // test37 freeze fix: a child who drags/taps the banana slices (or the grapes, the box)
        // while Rory is still saying the step's line (NAME) used to be silently ignored here while
        // the art had already flown the slice away -- empty plate, step never completes. An
        // early touch on a tap-only flow (no wrong answers) now just ends Rory's intro and counts.
        val f = beats.getOrNull(index)?.kitchen
        if (kitchenPhase.phase == KitchenPhase.NAME && f != null && !f.hasWrongTaps() && f != KitchenFlow.PICK) {
            kitchenPhase = kitchenPhase.named()
        }
        if (kitchenPhase.phase != KitchenPhase.TAP) return
        when (beats[index].kitchen) {
            KitchenFlow.TAP_CHOICE -> {
                val round = kitchenRound ?: return
                val right = round.options.getOrNull(i) == round.answer
                val next = kitchenPhase.tap(right)
                if (!right && next.phase == KitchenPhase.WIGGLE) kitchenWiggleBump++
                if (!right) kitchenWrong = i
                kitchenPhase = next
                logKitchen(next)
            }
            KitchenFlow.COUNT -> {
                if (i in kitchenHopped) return
                kitchenHopped = kitchenHopped + i
                val next = kitchenPhase.tap(true)
                kitchenPhase = next
                app.speaker.say(Numbers.word(next.tapsDone))
                logKitchen(next)
            }
            KitchenFlow.HANDFUL -> {
                val now = handfulNow()
                val d = KitchenHandful.onTap(now, lastHandfulMs, kitchenHopped.size, handfulQueued)
                handfulQueued = d.queued
                lastHandfulMs = d.acceptedAt
                if (d.start) {
                    val i = (0 until KitchenHandful.GOAL).first { it !in kitchenHopped }
                    kitchenHopped = kitchenHopped + i
                    val next = kitchenPhase.tap(true)
                    kitchenPhase = next
                    logKitchen(next)
                    if (next.phase == KitchenPhase.CLOSE) roryCelebrate = true
                }
            }
            KitchenFlow.FLIP, KitchenFlow.CUT -> {
                if (beats[index].kitchen == KitchenFlow.CUT) { app.sfx.chop(); println("KITCHEN cut step=$index") }
                val next = kitchenPhase.tap(true)
                kitchenPhase = next
                logKitchen(next)
            }
            KitchenFlow.SWIPE -> {
                app.sfx.chop()
                println("KITCHEN slice step=$index")
                val next = kitchenPhase.tap(true)
                kitchenPhase = next
                logKitchen(next)
            }
            KitchenFlow.DRAG -> {
                // K-fruit: four slices, each its own index (same dedup `kitchenHopped` set
                // KitchenFlow.COUNT already uses) -- a slice already sent can't be double-counted,
                // and the step itself only completes once all four have been.
                if (i in kitchenHopped) return
                kitchenHopped = kitchenHopped + i
                println("KITCHEN drag step=$index slice=$i")
                val next = kitchenPhase.tap(true)
                kitchenPhase = next
                logKitchen(next)
            }
            // K-fruit picker: which of the 4 on-counter fruits he tapped (an unpicked one is
            // always a fine choice -- no wrong answer) splices that fruit's own task beats in
            // right after the picker, then the picker again (or the fork, once this is his 3rd).
            KitchenFlow.PICK -> {
                // test44: the "Done!" bowl picture (index past the fruits, shown once 2 are in)
                // goes straight to the fork; otherwise the picker comes back after every fruit.
                if (i == FruitPicker.Fruit.entries.size) {
                    if (pickedFruits.size < FruitPicker.DONE_AFTER) return
                    println("KITCHEN pick done fruits=${pickedFruits.size}")
                    beats = beats.take(index + 1) + listOf(FruitPicker.spoon)
                } else {
                    val fruit = FruitPicker.Fruit.entries.getOrNull(i) ?: return
                    val picked = com.zeronolidge.speechapp.logic.FruitPick.pick(beats, index, pickedFruits, fruitTalks, fruit) ?: return
                    println("KITCHEN pick fruit=${fruit.name.lowercase()}")
                    pickedFruits = picked.picked
                    fruitTalks = picked.talks
                    beats = picked.beats
                }
                val next = kitchenPhase.tap(true)
                kitchenPhase = next
                logKitchen(next)
            }
            else -> {}
        }
    }

    // The kitchen flow's wiggle and shown-answer settle on their own, same as the balloon puzzle;
    // its talk turn (one model line, then listen) starts once its taps are done, or at once for
    // the stir/bubbles flows (no taps at all); the count flow has no talk turn, so its fix plays
    // here too, straight from its last tap.
    // test37 no-deadlock safety: if a tap-only kitchen step (banana slice/drag, grapes,
    // strawberries, the berry box) sits idle, Rory gently does the next bit himself -- 6 s for
    // the banana drag, 10 s for the rest -- so a step can never strand him with nothing to do.
    // test46: after that first nudge, if he still hasn't touched (~2 s more), Rory finishes the
    // whole rest of the step himself, one quick item after another; any touch of his own
    // (tapsDone moving past what Rory did) resets it to the full wait.
    var idleHelpAt by remember(id) { mutableStateOf(-1 to -1) }
    var idleAutoN by remember(id) { mutableStateOf(0) }
    LaunchedEffect(index, kitchenPhase.phase, kitchenPhase.tapsDone) {
        val s = session
        val b = beats.getOrNull(index) ?: return@LaunchedEffect
        val f = b.kitchen ?: return@LaunchedEffect
        if (!isFruitSaladStory || kitchenPhase.phase != KitchenPhase.TAP || f.hasWrongTaps() || f == KitchenFlow.PICK) return@LaunchedEffect
        val running = idleHelpAt.first == index && idleHelpAt.second == kitchenPhase.tapsDone
        if (!running) { idleHelpAt = -1 to -1; idleAutoN = 0 }
        val nudged = running
        delay(if (running) (if (idleAutoN <= 1) 2000L else 450L) else if (f == KitchenFlow.DRAG) 6000L else 10000L)
        if (s != session || kitchenPhase.phase != KitchenPhase.TAP) return@LaunchedEffect
        val next = (0 until maxOf(1, f.tapGoal(kitchenPhase.goal))).firstOrNull { it !in kitchenHopped } ?: 0
        println("KITCHEN autohelp step=$index item=$next${if (nudged) " finish" else " nudge"}")
        val before = kitchenPhase.tapsDone
        tapKitchen(next)
        idleAutoN++
        idleHelpAt = index to (if (kitchenPhase.tapsDone != before) kitchenPhase.tapsDone else before + 1)
    }

    LaunchedEffect(handfulQueued, kitchenHopped.size, lastHandfulMs) {
        if (handfulQueued <= 0) return@LaunchedEffect
        val wait = (KitchenHandful.LOCKOUT_MS - (handfulNow() - lastHandfulMs)).coerceAtLeast(0L)
        delay(wait)
        val d = KitchenHandful.drain(handfulNow(), lastHandfulMs, kitchenHopped.size, handfulQueued)
        handfulQueued = d.queued
        lastHandfulMs = d.acceptedAt
        if (d.start && kitchenPhase.phase == KitchenPhase.TAP) {
            val i = (0 until KitchenHandful.GOAL).firstOrNull { it !in kitchenHopped } ?: return@LaunchedEffect
            kitchenHopped = kitchenHopped + i
            val next = kitchenPhase.tap(true)
            kitchenPhase = next
            logKitchen(next)
            if (next.phase == KitchenPhase.CLOSE) roryCelebrate = true
        }
    }

    LaunchedEffect(kitchenPhase.phase) {
        val s = session
        val b = beats.getOrNull(index) ?: return@LaunchedEffect
        when (kitchenPhase.phase) {
            KitchenPhase.WIGGLE -> {
                app.speaker.say("Try again!")
                delay(650)
                if (s == session) {
                    kitchenPhase = kitchenPhase.wiggled()
                    logKitchen(kitchenPhase)
                }
            }
            KitchenPhase.SHOW_ANSWER -> {
                val answer = kitchenRound?.answer ?: b.word
                app.speaker.say(revealLine(answer)) {
                    if (s == session) {
                        kitchenPhase = kitchenPhase.shown()
                        logKitchen(kitchenPhase)
                    }
                }
            }
            KitchenPhase.TALK -> startKitchenTalk()
            KitchenPhase.CLOSE -> if (b.kitchen?.talkGoal(b.kitchenGoal) == 0) {
                // The count flow: no talk turn happened, so the fix plays straight from here.
                phase = VPhase.ACT
                fun advance() {
                    if (s == session) {
                        kitchenPhase = kitchenPhase.closed()
                        logKitchen(kitchenPhase)
                        when {
                            index + 1 >= beats.size -> finish()
                            !beats[index + 1].goodbye && app.sessionLong() -> startBeat(beats.lastIndex)
                            else -> startBeat(index + 1)
                        }
                    }
                }
                // The picker's own fix is silent (K-fruit picker): he's already seen which fruit
                // hopped away, and its own task names the problem right away -- a spoken success
                // line here would just be chatter between the pick and the very next thing said.
                // test63 / #7: the blueberry box finishes with action praise only (Rory hops, the
                // box fades with a grey check) — no spoken "good job" or success line.
                when {
                    b.kitchen == KitchenFlow.HANDFUL -> {
                        roryCelebrate = true
                        delay(KitchenHandful.CELEBRATE_MS)
                        advance()
                    }
                    b.success.isEmpty() -> advance()
                    else -> app.speaker.then(b.success) { advance() }
                }
            }
            else -> {}
        }
    }

    // K3a: a tap step (bowl, berries, flip) has no talk turn and no timer of its own, so if
    // nothing's tapped within about 6 s of the instruction, Rory says it once more (never a
    // second time: [kitchenTapReplayed]), the same way a talk turn's own miss flow already
    // re-prompts him.
    LaunchedEffect(index, kitchenPhase.phase) {
        val s = session
        val b = beats.getOrNull(index) ?: return@LaunchedEffect
        if (kitchenPhase.phase == KitchenPhase.TAP && !kitchenTapReplayed) {
            delay(6000)
            if (s == session && kitchenPhase.phase == KitchenPhase.TAP && !kitchenTapReplayed) {
                kitchenTapReplayed = true
                println("KITCHEN replay step=$index kind=tap")
                app.speaker.say(b.problem)
            }
        }
    }



    /** A tap on one of the puzzle's choice balloons (ignored outside the puzzle phase itself). */
    fun tapChoice(i: Int) {
        val round = puzzle ?: return
        if (gamePhase.phase != GameBeatPhase.PUZZLE) return
        val right = round.choice.options[i] == round.choice.answer
        val next = gamePhase.tap(right)
        if (!right && next.phase == GameBeatPhase.WIGGLE) wiggleBump++
        wrongChoice = if (!right) i else wrongChoice
        gamePhase = next
        logGame(next)
    }

    // The wiggle settles back to the puzzle (the right choice glowing), and a shown answer moves
    // on to the usual talk turn, entirely on their own: no tap needed.
    LaunchedEffect(gamePhase.phase) {
        val s = session
        when (gamePhase.phase) {
            GameBeatPhase.WIGGLE -> {
                app.speaker.say("Try again!")
                delay(650)
                if (s == session) {
                    gamePhase = gamePhase.wiggled()
                    logGame(gamePhase)
                }
            }
            GameBeatPhase.SHOW_ANSWER -> {
                val answer = puzzle?.choice?.answer ?: ""
                app.speaker.say(revealLine(answer)) {
                    if (s == session) {
                        gamePhase = gamePhase.shown()
                        logGame(gamePhase)
                    }
                }
            }
            GameBeatPhase.TALK_COLOUR -> startGameTalk()
            GameBeatPhase.MODEL_POP -> {
                val color = puzzle?.choice?.answer ?: ""
                app.speaker.say(BalloonGame.modelPop(color)) {
                    if (s == session) {
                        gamePhase = gamePhase.modeled()
                        logGame(gamePhase)
                    }
                }
            }
            GameBeatPhase.TALK_POP -> startGamePop()
            else -> {}
        }
    }

    LaunchedEffect(Unit) {
        app.rememberInstruction(story.setup)
        val s = session
        // The first talk turn of a sitting: a quick quiet check of the room before Rory talks.
        val first = firstBeat.coerceIn(0, beats.lastIndex)
        val go = {
            if (s == session) {
                // Ruby's K2c: the kitchen story's very first line, before any beat (story.setup
                // itself, unchanged from VoiceStories.kitchen).
                if (isKitchenStory) println("KITCHEN intro say=${story.setup}")
                app.speaker.say(story.setup) { if (s == session && phase == VPhase.INTRO) startBeat(first) }
            }
        }
        if (micOk()) app.voice.checkRoom(go) else go()
    }
    // K3a: no more barge-in watch here. It opened the microphone the moment Rory started
    // modelling a word, so a real iPad's audio session switched to play-and-record while his own
    // line was still playing -- which is why "Say milk!" and the other model lines sometimes
    // played silently. The mic now only ever opens once his line has fully finished (see `listen`,
    // called from each model's own onDone), and fully closes the moment each listening turn ends.
    DisposableEffect(Unit) {
        onDispose {
            // Bump the visit first so a hop already waiting out its delay cannot land afterwards.
            com.zeronolidge.speechapp.ui.art.beginFruitVisit()
            session++
            app.voice.cancel()
            app.voice.release()
            app.speaker.stop()
            app.listening = false
            app.listenLevel = 0f
        }
    }

    // K3a: "hear it again" on a talk turn whose mic is open (VPhase.LISTEN) closes it first,
    // replays, then reopens it as a fresh listen on the same beat -- replaying while the mic is
    // still open is exactly what used to duck or silence the clip on a real iPad. Every other
    // phase (tap steps included) just replays the instruction, same as any other screen.
    fun replayInstruction() {
        val k = index
        val s = session
        if (phase == VPhase.LISTEN) {
            app.voice.cancel()
            app.listening = false
            app.listenLevel = 0f
            pushNow = 0f
            app.speaker.say(app.instruction) { if (s == session && phase == VPhase.LISTEN) listen(k) }
        } else {
            app.speaker.say(app.instruction)
        }
    }

    fun blowTapped() {
        if (!blowTurn) return
        println("KITCHEN blow tap")
        app.voice.cancel()
        // test43: let Rory's demo line finish (the next line queues behind it) -- no cut-off.
        com.zeronolidge.speechapp.ui.art.CakeScene.gust.value = false
        finishGently(index, heard = false, micUsed = false)
    }
    // test41: the cake's prop taps -- the flour bag and the oven (each one big tap), and the
    // whole cake as the blow step's tap fallback (any voice try counts too, the usual way).
    val cakePropTap: (() -> Unit)? = when {
        index < 0 -> null
        phase == VPhase.KITCHEN && beats[index].kitchen == KitchenFlow.HANDFUL -> { { tapKitchen(kitchenHopped.size) } }
        !isCakeStory -> null
        phase == VPhase.KITCHEN && beats[index].kitchen == KitchenFlow.FLIP -> { { tapKitchen(0) } }
        blowTurn && blowHint -> { { blowTapped() } }
        else -> null
    }

    ScreenFrame(
        onHome = nav.home,
        onHear = ::replayInstruction,
        background = {},
        top = {
            // K-fruit7: in Rory's Fruit Salad the title gives way (shrinks/clips) so the recipe card
            // always fits whole on a narrow phone in portrait.
            // K-fruit11: recipe card pinned top-left (first in the row, right after 🏠).
            if (isCakeStory) {
                CakeRecipeCard(
                    listOf(cakeI > 0 || cakeEnded, cakeI > 1 || cakeEnded || bowlStirLive || cakeStirDone, cakeStirDone || cakeI > 1 || cakeEnded,
                        cakeI > 2 || cakeEnded, cakeI > 3 || cakeEnded, cakeEnded),
                )
                Spacer(Modifier.width(8.dp))
            } else if (isFruitSaladStory) {
                FruitRecipeCard(pickedFruits = pickedFruits, doneFlags = fruitDoneFlags, spoonDone = spoonStirDone || kitchenEnd != null, closed = hasSpoonBeat)
                Spacer(Modifier.width(8.dp))
            }
            // test49: on a phone the kitchen stories' recipe strip takes the whole row (the title
            // used to squeeze it, cutting off the cake's 4th icon); the title shows on wider screens.
            val phoneBar = LocalScreenWidth.current < 520.dp
            val kitchenNarrow = (isCakeStory || isFruitSaladStory) && phoneBar
            val showKitchenBackpack = isKitchenStory && !isFruitSaladStory && kitchenEnd != null
            if (kitchenNarrow) Unit
            else if (isFruitSaladStory || isCakeStory) PaperChip("${story.emoji} ${story.title}", modifier = Modifier.weight(1f, fill = false), fontSize = 20.sp, maxLines = 1)
            else {
                // On a phone the ending used to squeeze this chip down to just the pancake icon
                // once the backpack joined the bar. Keep the readable "Rory's" (same as the
                // other phone panels) and shrink the backpack slot instead of the title.
                val titleText = if (phoneBar) "${story.emoji} Rory's" else "${story.emoji} ${story.title}"
                PaperChip(
                    titleText,
                    fontSize = if (phoneBar && showKitchenBackpack) 18.sp else 20.sp,
                    maxLines = 1,
                    horizontalPadding = if (phoneBar) 10.dp else 14.dp,
                )
            }
            // Rory's Fruit Salad's own recipe card (banana, berries, fork), ticked off as each
            // part is done: a steady visual anchor beside Rory's spoken line, same spirit as
            // Rory's Kitchen's own caption (K2l). Clear of 🏠/🔊 and the Continue button (this row
            // sits between the two, see ScreenFrame; the button itself is pinned bottom-right).
            // K-fruit: stays up through the ending too (it used to vanish the moment the ending
            // started, replaced by the backpack icon below, so the card a child had been watching
            // fill in disappeared right as the last tick -- spoonDone -- would have landed) -- by
            // then every `Done` flag is already true, so it simply reads all filled/green.
            // Rory's Kitchen's own ending (Ruby's K2c): the backpack his sticker flies into,
            // clear of 🏠 and 🔊 (this row sits between them; see ScreenFrame). Only shown once
            // the ending starts, so it never crowds the title the rest of the story. Rory's Fruit
            // Salad shares this same ending sequence (and so needs the same backpack target for
            // its own flying sticker), so it sits beside the recipe card above rather than
            // replacing it -- only [isFruitSaladStory] ever shows both at once.
            if (showKitchenBackpack) {
                Spacer(Modifier.weight(1f))
                val pack = if (phoneBar) 28.dp else 44.dp
                Box(
                    Modifier.requiredSize(pack)
                        .graphicsLayer { scaleX = backpackBounce.value; scaleY = backpackBounce.value }
                        .onGloballyPositioned { c -> backpackCenter = c.positionInWindow() + Offset(c.size.width / 2f, c.size.height / 2f) },
                    contentAlignment = Alignment.Center,
                ) { Text("🎒", fontSize = if (phoneBar) 18.sp else 28.sp) }
                Spacer(Modifier.width(if (phoneBar) 4.dp else 10.dp))
            }
        },
    ) {
        ContinueHost {
            // Rory stands in the one listening spot, moved aside only if he'd cover the path of
            // the thing his voice moves.
            val beat = beats[index.coerceAtLeast(0)]
            ListeningStage(
                Modifier.fillMaxSize(),
                lean = leaning,
                badgeOnly = isKitchenStory,
                // K-fruit: a real screenshot showed the listening bubble's left edge reaching well
                // into Bear's own stool lane (and most of Rory's own counter lane too) at 0.26 --
                // its own width is capped at 0.75 of the stage width by `listenSpot`'s own
                // `w * 0.75f / 1.35f` term, so a centre this far right always keeps its LEFT edge
                // at or past (0.88 - 0.75/2) = 0.505 of the stage, clear of both Bear's lane
                // (bearRight tops out at 0.215, portrait) and, in every orientation but the
                // narrowest phone portrait, Rory's own lane too (roryRight tops out at 0.535) --
                // over the counter's own centre/right, never over either of them.
                spotCx = if (beat.backdrop == Backdrop.KITCHEN) 0.88f else null,
                aboveDim = { rory ->
                    // The thing to move glows; his voice streams to it as paper wind strips.
                    if (index >= 0 && phase != VPhase.END) {
                        VoiceListenExtras(
                            target = { voiceTarget(beat, act.value, strength(index)) },
                            fromX = rory.x, fromY = rory.y,
                            // The glow shows what will move while Rory names it, and hides on his
                            // turn so it never overlaps Rory's ear. K4: Rory's Kitchen never shows
                            // it at all -- the generic open-air target position (`pose()`, the
                            // scene's own centre) has no idea where the kitchen's counter actually
                            // is, and landed right on top of Rory and the counter on a real
                            // screenshot; the counter's own props are already the thing to watch
                            // there, with no separate "what moves" cue needed.
                            glowing = phase == VPhase.MODEL && !app.listening && beat.backdrop != Backdrop.KITCHEN,
                            push = { pushNow },
                        )
                    }
                    HolePunchConfetti(confettiAt, { confetti.value })
                },
            ) {
                BoxWithConstraints(
                    Modifier.fillMaxSize().let { m ->
                        // Rory's Kitchen's ending (Ruby's K2c): this box's own window position,
                        // so the flying sticker can arc from its centre into the backpack icon up
                        // in the top bar (captured separately; see the `top` row above).
                        if (isKitchenStory) m.onGloballyPositioned { c -> sceneOrigin = c.positionInWindow() } else m
                    },
                ) {
                    val w = maxWidth
                    val h = maxHeight
                    val density = LocalDensity.current
                    val screenHeight = LocalScreenHeight.current
                    // While he's choosing or tapping, the choice strip is reserved space, not an
                    // overlay: the scene sits fully above it, never behind it. Landscape (wider
                    // than tall) uses a slimmer strip (~18% of the stage); portrait keeps the
                    // taller one. The kitchen's tap tiles share the same strip as the balloon puzzle.
                    // K3d: whether THIS beat's own flow ever has a tap phase at all (bowl, berries,
                    // flip) -- stir/bubbles never do (KitchenFlow.tapGoal is 0 for both), so their
                    // brief NAME announcement never needs the strip reserved either.
                    val kitchenTapFlow = beat.kitchen?.let { it.usesStrip() && it.tapGoal(beat.kitchenGoal) > 0 } == true
                    // K3d (superseded by K7, see below): a tap flow's own fix (ACT, right after its
                    // last tap/CLOSE) used to keep the same strip-reserved, lifted layout its
                    // tapping just used, instead of collapsing it the instant the tiles go away --
                    // still true (`stripShown` below still spans ACT), but no longer the only thing
                    // holding the layout steady: K7 reserves the same band on every kitchen step.
                    val stripShown = phase == VPhase.GAME || (kitchenTapFlow && (phase == VPhase.KITCHEN || phase == VPhase.ACT))
                    // K7: Timothy's screenshots showed the counter, Rory and Bear jump between two
                    // different sizes and positions every time a beat's own flow switched between
                    // tapping (tiles up, `stripShown` true, landscape lifted and the strip reserved)
                    // and talking (tiles down, `stripShown` false, drawn full-height and un-lifted,
                    // portrait-shaped even on a landscape screen) -- the fix this file's own K3a
                    // already applied to make every beat tap-only or talk-only never touched the
                    // SCENE's own framing, only which turn plays. Rory's Kitchen (`isKitchen`, every
                    // phase of every beat, the ending included) now always reserves the strip's own
                    // band and always frames itself by the REAL screen orientation, whether or not
                    // its own tiles happen to be up this phase: one fixed geometry per orientation,
                    // for the whole story. The balloon puzzle (every other `stripShown` user) is
                    // untouched: it still only lifts/reserves while its own GAME phase is up.
                    val isKitchen = beat.backdrop == Backdrop.KITCHEN
                    val landscape = if (isKitchen) w > h else stripShown && w > h
                    KitchenLayout.bowlShiftX = 0f
                    val stripFraction = if (landscape) BalloonLandscapeStripFraction else BalloonStripFraction
                    // K-fruit picker: on a short landscape phone (844x390) the shared 128dp floor
                    // alone can be so much of a small `h` that the landscape lift clips Rory's own
                    // chef hat and antenna off the top of the scene -- kitchen-only (the balloon
                    // puzzle's own strip is untouched), the floor shrinks instead once `h` is short
                    // enough, so the strip (and so the recipe card/top bar riding above it) gives
                    // up room before Rory does, never the other way round.
                    val stripFloor = if (isKitchen) KitchenLayout.kitchenStripFloorDp(h.value, BalloonStripMinHeight.value).dp else BalloonStripMinHeight
                    // test38: Rory's Fruit Salad in landscape has no bottom strip at all (its picker
                    // cards sit on the counter instead, see KitchenTapRow), and on a short phone
                    // the camera moves in 1.5x: the scene is drawn 1.5x taller than the stage and
                    // raised so Rory's antenna tip sits just under the top, cropping only the
                    // lower counter front and the stool's legs (still standing on the floor,
                    // just out of frame).
                    val fruitWide = isFruitSaladStory && isKitchen && landscape
                    val fruitCharZoom = if (fruitWide && (h < 420.dp || w > h * 2.2f)) 1.5f else 1f
                    val fruitZoom = fruitCharZoom
                    val gameStrip = if (fruitWide) 0.dp else if (isKitchen || stripShown) (h * stripFraction).coerceAtLeast(stripFloor) else 0.dp
                    val fruitLift = if (fruitZoom > 1f) (h * fruitZoom * KitchenLayout.roryBox(true).t - 10.dp).coerceAtLeast(0.dp) else 0.dp
                    // test45: on a short phone the fruit bowl slides left, snug beside Rory's drawn
                    // right edge, so the 120dp 3x2 fruit grid fits on the counter to its right.
                    if (fruitCharZoom > 1f && !isCakeStory) {
                        val rf = KitchenLayout.roryFittedBox(w.value, (h * fruitZoom).value, true)
                        val roryRight = (rf.l + rf.r) / 2f + (rf.r - rf.l) / 2f * 0.55f * fruitCharZoom
                        val box = KitchenLayout.bowlBox(true)
                        // the bowl art is ~2.5% of the width inside its station's left edge
                        val artLeft = (box.l + 0.025f) * w.value
                        KitchenLayout.bowlShiftX = ((roryRight + 4f - artLeft) / w.value).coerceIn(-0.2f, 0f)
                    }
                    // test45: on a tablet the cake's counter station sits a little further right, so the
                    // bowl and its stir ring stay well clear of Rory's side.
                    if (isCakeStory && isKitchen && landscape && h >= 600.dp) KitchenLayout.bowlShiftX = 0.035f
                    val fruitCounterY = h * fruitZoom * KitchenLayout.counterTop(true) - fruitLift
                    // Rory's Kitchen: his mouth talks whenever Rory is the one speaking (naming
                    // the step, modelling the word, or echoing after it), and he hides while the
                    // big listening Rory takes over, same as the small bottom-left Rory he replaces.
                    val kitchenTalking = phase == VPhase.MODEL || phase == VPhase.ACT || phase == VPhase.KITCHEN
                    val kitchenRoryVisible = isKitchenStory || listenLookGone()
                    // K3a: a talk-type kitchen beat (never a tap step: those never reach MODEL or
                    // LISTEN, see KitchenFlow.talkGoal) shows a paper speech-bubble beside Rory the
                    // whole time he's talking or listening, so a child who can't read still sees
                    // it's his turn to talk; the hand near his mouth shows only for the "Say it
                    // out loud!" cue itself.
                    val kitchenCutIndex = beats.indexOfFirst { it.kitchen == KitchenFlow.CUT }
                    val kitchenButterCut = kitchenCutIndex >= 0 && beat.prop == Prop.BUTTER &&
                        (index > kitchenCutIndex || (index == kitchenCutIndex && phase == VPhase.ACT))
                    // K6: after a "how many?" answer (or Rory's fallback count) the number pops up big.
                    val kitchenNumeral = if (beat.kitchen == KitchenFlow.ASK && phase == VPhase.ACT)
                        when (beat.word) { "one" -> "1"; "two" -> "2"; "three" -> "3"; else -> null } else null
                    val kitchenTalkStep = beat.backdrop == Backdrop.KITCHEN && (phase == VPhase.MODEL || phase == VPhase.LISTEN)
                    // Bear, Rory, the bowl, the pan and the choice strip's own on-screen boxes
                    // (CSS px), once per kitchen beat, so Ruby's overlap check can run against a
                    // real screenshot (never printed with the "KITCHEN step=" prefix above).
                    fun logKitchenRects(c: androidx.compose.ui.layout.LayoutCoordinates, sceneLandscape: Boolean) {
                        if (kitchenRectsLoggedStep == index to phase) return
                        kitchenRectsLoggedStep = index to phase
                        val origin = c.positionInWindow()
                        val sw = c.size.width.toFloat()
                        val sh = c.size.height.toFloat()
                        fun fmt(r: KitchenLayout.Rect): String {
                            val l = (origin.x + r.l * sw).roundToInt()
                            val t = (origin.y + r.t * sh).roundToInt()
                            val right = (origin.x + r.r * sw).roundToInt()
                            val b = (origin.y + r.b * sh).roundToInt()
                            return "$l,$t,$right,$b"
                        }
                        val stripTop = origin.y + sh
                        val stripBottomPx = stripTop + with(density) { gameStrip.toPx() }
                        val stripRect = "${origin.x.roundToInt()},${stripTop.roundToInt()},${(origin.x + sw).roundToInt()},${stripBottomPx.roundToInt()}"
                        println(
                            "KITCHEN rects bear=${fmt(KitchenLayout.bearBox(sceneLandscape))} rory=${fmt(KitchenLayout.roryBox(sceneLandscape))} " +
                                "bowl=${fmt(KitchenLayout.bowlBox(sceneLandscape))} pan=${fmt(KitchenLayout.panBox(sceneLandscape))} strip=$stripRect",
                        )
                        // K3b: where each of Rory's Kitchen's own props actually renders (not just
                        // their tap-target slots above), so a screenshot's "floating off the
                        // counter" bug shows up here as a number, not just a look. K3e: prefers the
                        // real measured box (`kitchenPropRects`, from `Item`'s own `onRect` in
                        // VoiceScenes.kt) over the formula-recomputed one -- a prop not currently on
                        // screen this beat has nothing measured yet, so this falls back to the
                        // formula for it, same as before.
                        fun fmtReal(r: androidx.compose.ui.geometry.Rect) =
                            "${r.left.roundToInt()},${r.top.roundToInt()},${r.right.roundToInt()},${r.bottom.roundToInt()}"
                        fun propRect(p: Prop) = kitchenPropRects[p]?.let(::fmtReal)
                            ?: fmt(KitchenLayout.propBox(p, sceneLandscape, kitchenPropSizeFraction(p, sceneLandscape, sw, sh), sw, sh))
                        val counterTopPx = (origin.y + KitchenLayout.counterTop(sceneLandscape) * sh).roundToInt()
                        val counterLeftPx = (origin.x + KitchenLayout.bearBox(sceneLandscape).r * sw).roundToInt()
                        println(
                            "KITCHEN props bowl=${propRect(Prop.BOWL)} milk=${propRect(Prop.MILK)} " +
                                "berries=${propRect(Prop.BERRIES)} pan=${propRect(Prop.PAN)} pancake=${propRect(Prop.PANCAKE)} " +
                                "counterTop=$counterTopPx counterLeft=$counterLeftPx",
                        )
                    }
                    Box(Modifier.align(Alignment.TopStart).fillMaxWidth().height(h - gameStrip).clipToBounds()) {
                        if (landscape) {
                            // Keep the scene at its usual full-stage size (so Bear/the counter is
                            // never shrunk) and move it up clear of the strip instead, with room
                            // to spare above the strip's top edge; the lifted-off top is clipped.
                            // Rory's Kitchen uses no extra gap (its counter, not sky, sits at the
                            // top once lifted, and KitchenLayout already draws it tall there; see
                            // KitchenLayoutTest): the balloon puzzle's bigger gap would clip into it.
                            val lift = if (fruitWide) fruitLift else gameStrip + (if (isKitchen) KitchenLandscapeGap else BalloonLandscapeGap)
                            Box(
                                // K9: Rory's Kitchen only uses requiredHeight, not height, here --
                                // the outer Box just above is only (h - gameStrip) tall (clipped to
                                // that), and a plain .height(h) is CLAMPED DOWN to that same
                                // smaller incoming max, not forced to h: this scene was quietly
                                // shrinking to (h - gameStrip) instead of staying full size and
                                // lifting clear, which left a gameStrip-sized gap of empty cream
                                // between the counter's own (now-short) bottom and the strip below
                                // it on a real landscape screenshot. requiredHeight ignores the
                                // incoming max -- but an over-tall child is then CENTRED in the
                                // smaller parent (K7d: that was the ~gameStrip/2 cream gap left in
                                // test26), so it is pinned to the top with wrapContentHeight(Top,
                                // unbounded) first. Ignores the
                                // incoming max and forces the full h, so the lift (which still
                                // assumes a full-height scene) lands the counter's real bottom
                                // exactly at the strip's own top, as KitchenLayout.onStage already
                                // modelled. Scoped to Kitchen alone: the balloon puzzle's own
                                // landscape sizing is unchanged.
                                Modifier.fillMaxWidth().let { m -> if (isKitchen) m.wrapContentHeight(Alignment.Top, unbounded = true).requiredHeight(h * fruitZoom) else m.height(h) }.offset(y = -lift).let { m ->
                                    if (!isKitchen) return@let m
                                    m.onGloballyPositioned { c ->
                                        if (kitchenLayoutLoggedStep == index to phase) return@onGloballyPositioned
                                        kitchenLayoutLoggedStep = index to phase
                                        val top = c.positionInWindow().y
                                        val sceneHeightPx = c.size.height.toFloat()
                                        val counterTop = top + KitchenLayout.counterTop(true) * sceneHeightPx
                                        val counterBottom = top + sceneHeightPx
                                        val screenHPx = with(density) { screenHeight.toPx() }
                                        println("KITCHEN layout counterTop=${counterTop.roundToInt()} counterBottom=${counterBottom.roundToInt()} screenH=${screenHPx.roundToInt()}")
                                    }
                                },
                            ) { androidx.compose.runtime.CompositionLocalProvider(com.zeronolidge.speechapp.ui.art.LocalKitchenCharZoom provides fruitCharZoom) {
                                val end = kitchenEnd
                                if (end != null) {
                                    KitchenEndingScene(end, leanAmount = bearLean.value, landscape = true, modifier = Modifier.fillMaxSize(), onBiteRects = ::logBiteRects, fruitSaladFruits = if (isFruitSaladStory && !isCakeStory) pickedFruits.toSet() else emptySet(), cake = isCakeStory, roryLean = cakeLean)
                                } else {
                                    VoiceBeatScene(
                                        beat, { if (index < 0) 0f else act.value }, strength(index), { pushNow }, Modifier.fillMaxSize(),
                                        puzzleSafe = stripShown, landscape = true,
                                        kitchenTalking = kitchenTalking, kitchenRoryVisible = kitchenRoryVisible,
                                        kitchenPointing = kitchenPointing, kitchenSpeechBubble = kitchenTalkStep && !blowTurn,
                                        kitchenFPose = fPoseShown,
                                        butterCut = kitchenButterCut, countHopped = kitchenHopped,
                                        fruitSliced = fruitSliced, fruitInBowl = fruitInBowl, fruitBerriesIn = blueberryCount, strawberryIn = strawberryIn, grapeIn = grapeIn, fruitStirring = fruitStirring, roryCelebrate = roryCelebrate, onStirDone = if (bowlStirLive) { _ -> bowlStirLive = false; if (isCakeStory) { cakeStirDone = true; println("KITCHEN step=$index phase=DONE"); startBeat(index + 1) } else { spoonStirDone = true; finish() } } else null,
                                        onPropTap = cakePropTap, propTapHint = cakeI != 5, cakeLean = cakeLean,
                                        onBerryTap = if (phase == VPhase.KITCHEN && beat.kitchen == KitchenFlow.COUNT) { i -> tapKitchen(i) } else null,
                                        onCut = if (phase == VPhase.KITCHEN && beat.kitchen == KitchenFlow.CUT) { { tapKitchen(0) } } else null,
                                        onBubbleTap = if (phase == VPhase.LISTEN && beat.kitchen == KitchenFlow.BUBBLES) { { app.voice.cancel(); finishGently(index, heard = false, micUsed = false) } } else null,
                                        onSlice = if (phase == VPhase.KITCHEN && beat.kitchen == KitchenFlow.SWIPE) { { tapKitchen(0) } } else null,
                                        onDragToBowl = if (phase == VPhase.KITCHEN && beat.kitchen == KitchenFlow.DRAG) { { i -> tapKitchen(i) } } else null, dragSent = if (beat.kitchen == KitchenFlow.DRAG && phase == VPhase.KITCHEN) kitchenHopped else null,
                                        bigNumeral = kitchenNumeral,
                                        onKitchenTarget = { i, c -> kitchenCenters[i] = c },
                                        onSceneRect = if (beat.backdrop == Backdrop.KITCHEN) { c -> logKitchenRects(c, landscape) } else null,
                                        onKitchenPropRect = if (beat.backdrop == Backdrop.KITCHEN) { p, c -> kitchenPropRects[p] = c.boundsInWindow() } else null,
                                    )
                                }
                            } }
                        } else {
                            val end = kitchenEnd
                            if (end != null) {
                                KitchenEndingScene(end, leanAmount = bearLean.value, landscape = false, modifier = Modifier.fillMaxSize(), onBiteRects = ::logBiteRects, fruitSaladFruits = if (isFruitSaladStory && !isCakeStory) pickedFruits.toSet() else emptySet(), cake = isCakeStory, roryLean = cakeLean)
                            } else {
                                VoiceBeatScene(
                                    beat, { if (index < 0) 0f else act.value }, strength(index), { pushNow }, Modifier.fillMaxSize(),
                                    puzzleSafe = stripShown,
                                    kitchenTalking = kitchenTalking, kitchenRoryVisible = kitchenRoryVisible,
                                    kitchenPointing = kitchenPointing, kitchenSpeechBubble = kitchenTalkStep && !blowTurn,
                                        kitchenFPose = fPoseShown,
                                        butterCut = kitchenButterCut, countHopped = kitchenHopped,
                                        fruitSliced = fruitSliced, fruitInBowl = fruitInBowl, fruitBerriesIn = blueberryCount, strawberryIn = strawberryIn, grapeIn = grapeIn, fruitStirring = fruitStirring, roryCelebrate = roryCelebrate, onStirDone = if (bowlStirLive) { _ -> bowlStirLive = false; if (isCakeStory) { cakeStirDone = true; println("KITCHEN step=$index phase=DONE"); startBeat(index + 1) } else { spoonStirDone = true; finish() } } else null,
                                        onPropTap = cakePropTap, propTapHint = cakeI != 5, cakeLean = cakeLean,
                                        onBerryTap = if (phase == VPhase.KITCHEN && beat.kitchen == KitchenFlow.COUNT) { i -> tapKitchen(i) } else null,
                                        onCut = if (phase == VPhase.KITCHEN && beat.kitchen == KitchenFlow.CUT) { { tapKitchen(0) } } else null,
                                        onBubbleTap = if (phase == VPhase.LISTEN && beat.kitchen == KitchenFlow.BUBBLES) { { app.voice.cancel(); finishGently(index, heard = false, micUsed = false) } } else null,
                                        onSlice = if (phase == VPhase.KITCHEN && beat.kitchen == KitchenFlow.SWIPE) { { tapKitchen(0) } } else null,
                                        onDragToBowl = if (phase == VPhase.KITCHEN && beat.kitchen == KitchenFlow.DRAG) { { i -> tapKitchen(i) } } else null, dragSent = if (beat.kitchen == KitchenFlow.DRAG && phase == VPhase.KITCHEN) kitchenHopped else null,
                                        bigNumeral = kitchenNumeral,
                                        onKitchenTarget = { i, c -> kitchenCenters[i] = c },
                                    onSceneRect = if (beat.backdrop == Backdrop.KITCHEN) { c -> logKitchenRects(c, landscape) } else null,
                                    onKitchenPropRect = if (beat.backdrop == Backdrop.KITCHEN) { p, c -> kitchenPropRects[p] = c.boundsInWindow() } else null,
                                )
                            }
                        }
                    }
                    // K7: the reserved strip band, always kept now (see `gameStrip` above) --
                    // the same counter-front colour as the scene's own counter whenever nothing
                    // else draws over it, so a talk step's silent band reads as the counter's own
                    // floor rather than an empty gap; KitchenTapRow's own wash+tiles stack right on
                    // top of it the moment a tap step's tiles do show (declared after this, below).
                    if (isKitchen) KitchenStripFloor(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(gameStrip))
                    // The sticker he earned, peeling on in the middle at the end. Rory's Kitchen's
                    // own ending flies its sticker into the backpack instead (see below): no
                    // screen-takeover card for that story.
                    if (!isKitchenStory) sticker?.let { st ->
                        Box(Modifier.align(Alignment.Center)) { Sticker(st, minOf(h * 0.35f, 180.dp), Modifier.peelIn(st.text)) }
                    }
                    // Rory's Kitchen's own ending (Ruby's K2c): the sticker arcs from the middle
                    // of this scene up into the backpack icon in the top bar, shrinking as it
                    // nears it; it stays there (scaled right down) through IN_BACKPACK too, so it
                    // never pops back to its starting size.
                    if (isKitchenStory && (kitchenEnd == KitchenEndStage.STICKER_FLY || kitchenEnd == KitchenEndStage.IN_BACKPACK)) sticker?.let { st ->
                        val wPx = with(density) { w.toPx() }
                        val hPx = with(density) { h.toPx() }
                        val start = Offset(wPx / 2f, hPx * 0.42f)
                        val target = backpackCenter?.let { bp -> sceneOrigin?.let { origin -> bp - origin } }
                        val end = target ?: start
                        val t = kitchenSticker.value
                        val bow = hPx * 0.16f
                        val x = start.x + (end.x - start.x) * t
                        val y = start.y + (end.y - start.y) * t - bow * kotlin.math.sin(kotlin.math.PI.toFloat() * t)
                        val scale = 1f - 0.6f * t
                        val stickerSize = minOf(h * 0.3f, 150.dp)
                        val sizePx = with(density) { stickerSize.toPx() }
                        Box(
                            Modifier.offset { IntOffset((x - sizePx * scale / 2f).roundToInt(), (y - sizePx * scale / 2f).roundToInt()) }
                                .zIndex(6f),
                        ) { Sticker(st, stickerSize, Modifier.graphicsLayer { scaleX = scale; scaleY = scale }) }
                    }
                    // The buddy and Rory, bottom-left, clear of the green button's corner. Hidden
                    // under the puzzle/tap panel while he's choosing: nothing else competes for taps.
                    // Rory's Kitchen never shows this row at all (Ruby, K2d): Bear sits in that same
                    // bottom-left corner on his stool, and the buddy avatar used to appear right over
                    // him (including through the ending) with Bear nowhere to be seen.
                    val narrow = w < 520.dp
                    if (!stripShown && !isKitchenStory) Row(
                        Modifier.align(Alignment.BottomStart).padding(start = 4.dp).height(h * (if (narrow) 0.24f else 0.3f) * com.zeronolidge.speechapp.ui.layout.LocalKidLayout.current.castScale).widthIn(max = (w - ContinueReserve).coerceAtLeast(0.dp)),
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        val species = p.hero ?: Species.KID
                        HeroWithPet(species, p.heroColor(species), p.outfit, null, Modifier.fillMaxHeight().wiggleOnTap(), if (phase == VPhase.END) Mood.CHEER else Mood.HAPPY)
                        // Rory beside the buddy, his mouth going as he models each word (on a phone
                        // too while he talks; the big listening Rory takes over on his turn).
                        if (listenLookGone() && (!narrow || phase == VPhase.MODEL)) Critter(Species.ROBOT, Modifier.fillMaxHeight(0.75f), Color(0xFFFFCC80), mood = Mood.HAPPY, talking = phase == VPhase.MODEL || phase == VPhase.ACT, fPose = fPoseShown)
                    }
                    // The balloon pattern puzzle, right in the scene: Rory's named the problem, now
                    // it waits for a tap (see GameBeatState). Nothing times out, nothing else moves.
                    if (phase == VPhase.GAME) puzzle?.let { round ->
                        BalloonPatternPuzzle(
                            round, gamePhase, wrongChoice, wiggleBump, gameStrip,
                            onTap = ::tapChoice,
                            onCenter = { i, c -> choiceCenters[i] = c },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    // Rory's Kitchen's tap tiles (bowl choices, berries to count, the pancake to
                    // flip), right in the scene, same as the balloon puzzle above.
                    if (phase == VPhase.KITCHEN && !isCakeStory) KitchenTapRow(
                        beat, kitchenPhase, kitchenRound,
                        // The picker remembers which fruits are already done ACROSS its own
                        // reappearances (it's the same beat, restarted 3 times), never the
                        // per-beat `kitchenHopped` (reset fresh every `startBeat`).
                        if (beat.kitchen == KitchenFlow.PICK) pickedFruits.map { it.ordinal }.toSet() else kitchenHopped,
                        kitchenWrong, kitchenWiggleBump, gameStrip,
                        pickCounterY = if (fruitWide) fruitCounterY else null,
                        pickDone = if (beat.kitchen == KitchenFlow.PICK && pickedFruits.size >= FruitPicker.DONE_AFTER) pickedFruits.toSet() else null,
                        pickLeft = if (fruitCharZoom > 1f) KitchenLayout.roryFittedBox(w.value, (h * fruitZoom).value, true).let { f -> ((f.l + f.r) / 2f + (f.r - f.l) / 2f * 0.55f * fruitCharZoom + 10f).dp } else 0.dp,
                        onTap = ::tapKitchen,
                        onCenter = { i, c -> kitchenCenters[i] = c },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            // The word to say, big, at the top: drawn over everything (scene, dim and the glowing
            // prop), so it's never hidden. When the prop starts high (it sinks), the word sits
            // top-left, clear of it.
            val k = index
            // After the action: Rory's echo adds a word, and the new words slide in on paper
            // ("go" to "go, boat").
            // test41 (Ruby): no echo chip on the fork finale (its 🥗 drew as an empty box) or the cake.
            if (k >= 0 && phase == VPhase.ACT && !isCakeStory && beats[k] != FruitPicker.spoon) {
                val more = beats[k].line(p.speechStep + 1)
                Row(
                    Modifier.align(if (beats[k].move == Move.SINK) Alignment.TopStart else Alignment.TopCenter)
                        .padding(top = 8.dp, start = 8.dp).widthIn(max = 560.dp).zIndex(4f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(beats[k].emoji, fontSize = 34.sp)
                    Spacer(Modifier.width(8.dp))
                    ExpandChip(line(k), more)
                }
            }
            if (k >= 0 && beats[k].backdrop != Backdrop.KITCHEN && phase != VPhase.END && phase != VPhase.ACT && phase != VPhase.GAME && phase != VPhase.KITCHEN) {
                Row(
                    Modifier.align(if (beats[k].move == Move.SINK) Alignment.TopStart else Alignment.TopCenter)
                        .padding(top = 8.dp, start = 8.dp)
                        .widthIn(max = 560.dp)
                        .zIndex(4f)
                        .graphicsLayer { scaleX = chipPulse.value; scaleY = chipPulse.value }
                        .paperCard(PaperStyle.chip, 22.dp)
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(beats[k].emoji, fontSize = 40.sp, modifier = Modifier.wiggleOnTap())
                    Spacer(Modifier.width(10.dp))
                    Text(line(k), fontSize = if (line(k).length > 14) 28.sp else 40.sp, fontWeight = FontWeight.ExtraBold, color = PaperStyle.ink, maxLines = 1)
                }
            }
            // Rory's Kitchen (K2l): a short plain caption instead of the word chip above, since he
            // can't read it anyway but a grown-up watching can see every step is clear. K3a: every
            // step's instruction (and a talk step's "say it out loud" cue) is now always spoken
            // too, so this is a small helper label for the grown-up, not the thing he's meant to
            // rely on -- shrunk to about 60% of its old size, never the main cue. Shown for the
            // whole beat (tap and talk turns alike), top-centre, clear of the top bar, Bear, Rory,
            // the counter and the tap tiles below.
            if (k >= 0 && beats[k].backdrop == Backdrop.KITCHEN && phase != VPhase.END && phase != VPhase.ACT) {
                beats[k].caption?.let { cap ->
                    val shortScreen = LocalScreenHeight.current < 480.dp
                    // test45: on a phone the fruit picker's caption is smaller and top-left (the 120dp
                    // grid fills the right), and the cake's "Blow!" sits over the cake's side, just
                    // left of the candles -- never over Bruno.
                    val phonePick = shortScreen && !isCakeStory && isFruitSaladStory && beats[k].kitchen == KitchenFlow.PICK
                    val phoneBlow = shortScreen && isCakeStory && blowTurn
                    var capOrigin by remember { mutableStateOf(Offset.Zero) }
                    var capW by remember { mutableStateOf(0) }
                    val cakeAt = com.zeronolidge.speechapp.ui.art.CakeScene.cakeAt.value
                    val cakeHalf = with(LocalDensity.current) { 95.dp.toPx() }
                    if (phoneBlow) Box(Modifier.align(Alignment.TopStart).size(1.dp).onGloballyPositioned { c -> capOrigin = c.positionInWindow() })
                    Text(
                        cap, fontSize = if (phonePick) 20.sp else if (isFruitSaladStory) 30.sp else 19.sp, fontWeight = FontWeight.ExtraBold, color = PaperStyle.ink, maxLines = 1,
                        // test43 (Ruby): on a phone the cake's caption sits up and left of Rory
                        // (top-left corner), clear of his hat and the cake top.
                        modifier = (if (phoneBlow && cakeAt.x > 0f) Modifier.align(Alignment.TopStart).onSizeChanged { capW = it.width }
                            .offset { IntOffset((cakeAt.x - capOrigin.x - cakeHalf - capW).roundToInt().coerceAtLeast(0), 0) }.padding(top = 30.dp)
                            else if (phonePick || (isCakeStory && shortScreen)) Modifier.align(Alignment.TopStart).padding(start = 6.dp, top = 2.dp)
                            else Modifier.align(Alignment.TopCenter).padding(top = 8.dp)).zIndex(4f)
                            .onGloballyPositioned { c -> val b = c.boundsInWindow(); println("KITCHEN caption=${cap} at=${b.left.roundToInt()},${b.top.roundToInt()},${b.right.roundToInt()},${b.bottom.roundToInt()}") }
                            .paperCard(PaperStyle.chip, 20.dp).padding(horizontal = if (isFruitSaladStory) 22.dp else 14.dp, vertical = if (isFruitSaladStory) 8.dp else 4.dp),
                    )
                }
            }
            // Rory models a sound: his mouth shape for it, big, top-right.
            mouthCue?.let { MouthCue(it, Modifier.align(Alignment.TopEnd).padding(top = 8.dp, end = 8.dp).zIndex(4f).popIn("mouth")) }
            // "I said it!" is always there in the same spot: it does the same action as his voice.
            // The puzzle and the kitchen's tap tiles have no continue button at all (a quiz step
            // moves on by answering).
            // Rory's Kitchen's own ending (Ruby's K2c) has no continue button at all: it carries
            // on by itself, no tap needed (🏠, drawn by ScreenFrame outside this whole sequence,
            // still works throughout).
            // test38: in Rory's Fruit Salad the green button only shows when it IS the step
            // (the start, and "I said it!" on his talk turn) -- never while Rory is still
            // naming, modelling or showing the fix, which it can't do anything for anyway.
            // test42: the blow turn's own child button -- a big picture (flames + a puff), no
            // reading needed -- and the grown-up's "I said it!" shrunk to a small corner chip.
            if (blowTurn) {
                // test45: the child's big picture button sits centred under the cake (>=120dp), and
                // the grown-up's small green tick chip is gone (voice or this button both count).
                var frameOrigin by remember { mutableStateOf(Offset.Zero) }
                Box(Modifier.align(Alignment.TopStart).size(1.dp).onGloballyPositioned { c -> frameOrigin = c.positionInWindow() })
                val cakeAt = com.zeronolidge.speechapp.ui.art.CakeScene.cakeAt.value
                if (blowHint) {
                    val half = with(LocalDensity.current) { 70.dp.toPx() }
                    // test46: on a phone the cake now sits low, so the button goes beside it (bottom
                    // right, past the cake's edge) instead of covering the sponge.
                    val phoneBlowBtn = LocalScreenHeight.current < 480.dp
                    // test47: on iPad the 140dp button was clipped at the bottom (only nubs showed);
                    // raise it with a real bottom inset and a small up-offset so the full circle sits
                    // on screen under the cake. Phone still goes beside the low cake (bottom-end).
                    BlowPictureButton(
                        (if (phoneBlowBtn) Modifier.align(Alignment.BottomEnd).padding(end = 6.dp, bottom = 8.dp) else Modifier.align(Alignment.BottomStart)
                            .offset { IntOffset(((if (cakeAt.x > 0f) cakeAt.x else frameOrigin.x + half * 4f) - frameOrigin.x - half).roundToInt().coerceAtLeast(0), (-22).dp.roundToPx()) })
                            .padding(bottom = 22.dp).zIndex(5f).popIn("blowBtn")
                            .onGloballyPositioned { c -> val b = c.boundsInWindow(); val key = "${b.center.x.roundToInt()},${b.center.y.roundToInt()} size=${(b.width).roundToInt()}"; if (blowBtnKey != key) { blowBtnKey = key; println("KITCHEN blow button=$key") } },
                        onClick = ::blowTapped,
                    )
                }
            }
            if (phase != VPhase.GAME && phase != VPhase.KITCHEN && !(isKitchenStory && phase == VPhase.END) && !blowTurn &&
                !(isFruitSaladStory && (phase == VPhase.ACT || phase == VPhase.MODEL))) ContinueAction(
                hint = phase == VPhase.WAIT_TAP || phase == VPhase.END || (phase == VPhase.LISTEN && model[0].waiting),
                label = if (phase == VPhase.END || phase == VPhase.INTRO) null else "I said it!",
            ) {
                when (phase) {
                    VPhase.INTRO -> {
                        app.speaker.stop()
                        startBeat(0)
                    }
                    VPhase.MODEL, VPhase.LISTEN, VPhase.WAIT_TAP -> {
                        val k = index
                        session++
                        app.voice.cancel()
                        app.speaker.stop()
                        leaning = false
                        // The same action as his voice, at a gentle speed.
                        model[0].pressed()
                        println(
                            "VOICETURN story=${story.id} beat=$k try=${model[0].tries} peak=${model[0].strength} " +
                                "voicedMs=0 room=${app.voice.room ?: 0f} threshold=${app.voice.threshold} counted=true why=pressed",
                        )
                        finishGently(k, heard = false, micUsed = false)
                    }
                    VPhase.ACT, VPhase.GAME, VPhase.KITCHEN -> {}
                    VPhase.END -> if (app.sessionLong()) nav.go(Screen.Rest) else nav.home()
                }
            }
            // Rory's Fruit Salad's own ending (K-fruit): one big "Play again" button with a
            // single star, in the same bottom-right spot the continue button always lives --
            // never a score, points or a number token, just a clear way to hear it all again.
            if (isFruitSaladStory && fruitEndReady) {
                Box(Modifier.align(Alignment.BottomEnd).zIndex(5f)) {
                    PaperButton(PaperColorsUi.go, Modifier.height(ContinueSize).popIn("playAgain"), corner = 999.dp, onClick = ::restartFruitSalad) {
                        Row(Modifier.padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("⭐", fontSize = 30.sp)
                            Spacer(Modifier.width(10.dp))
                            Text("Play again", fontSize = 26.sp, color = Color.White, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

/** The centre of [c], in window px (CSS px on the web): what the GAMEBEAT log reports. */
private fun choiceCenter(c: androidx.compose.ui.layout.LayoutCoordinates): Offset {
    val o = c.positionInWindow()
    return Offset(o.x + c.size.width / 2f, o.y + c.size.height / 2f)
}

/** One paper-style balloon: a round body on a thin string. */
@Composable
private fun Balloon(color: Color, size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) { paperBalloon(color) }
}

/**
 * Rory's Fruit Salad's own recipe card (K-fruit picker): the 3 fruits he's picked so far, in pick
 * order (an empty dashed placeholder circle for each not picked yet), plus the fork, always last
 * -- no words at all. Kept pinned top-left for the whole story, right beside 🏠, before the title,
 * in [ScreenFrame]'s own `top` row, so it's never over Rory, Bear or the Continue button (which
 * lives bottom-right): each picture sits on its own paper circle, turning green the moment its own
 * part is done, with a big ✅ badge overlaid on top of it (the picture itself staying put
 * underneath, so he can still see what it was) -- never just a colour change on its own.
 *
 * K-fruit picker: on a short landscape phone the card shrinks (never the fixed-size 🏠/🔊 corner
 * buttons, which every screen shares) so there's more room left for Rory's own chef hat and
 * antenna below -- shrink the chrome before shrinking Rory, not the other way round.
 */
@Composable
private fun FruitRecipeCard(pickedFruits: List<FruitPicker.Fruit>, doneFlags: Map<FruitPicker.Fruit, Boolean>, spoonDone: Boolean, closed: Boolean = false) {
    val screenHeight = LocalScreenHeight.current
    val shownCount = (if (closed || spoonDone || pickedFruits.size >= FruitPicker.Fruit.entries.size) pickedFruits.size else pickedFruits.size + 1).coerceAtLeast(1) + 1
    // test49: never wider than the room between 🏠 and 🔊 (a phone in portrait has about 170dp)
    val circle = minOf(if (screenHeight < 420.dp) 32.dp else 44.dp, recipeCircleFit(shownCount, 16.dp, 6.dp))
    val emojiSize = (circle.value * 0.54f).sp
    val badge = circle * 0.6f
    Row(
        Modifier.paperCard(PaperStyle.chip, 16.dp).padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // test44: grows with each fruit he picks (one empty slot waiting while more can come)
        val shown = if (closed || spoonDone || pickedFruits.size >= FruitPicker.Fruit.entries.size) pickedFruits.size else pickedFruits.size + 1
        val slots = (0 until maxOf(shown, 1)).map { i -> pickedFruits.getOrNull(i)?.let { it.emoji to (doneFlags[it] == true) } }
        (slots + ("🥄" to spoonDone)).forEach { slot ->
            Box(
                Modifier.size(circle).paperCard(PaperStyle.chip, circle = true),
                contentAlignment = Alignment.Center,
            ) {
                if (slot == null) {
                    Canvas(Modifier.fillMaxSize().padding(6.dp)) {
                        drawCircle(
                            Color(0xFF9E9E9E), size.minDimension / 2f, Offset(size.width / 2f, size.height / 2f),
                            style = Stroke(1.8.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f))),
                        )
                    }
                } else {
                    val (emoji, done) = slot
                    Text(emoji, fontSize = emojiSize)
                    if (done) {
                        // drawn check (the ✅ emoji glyph is missing in the web font build)
                        Canvas(Modifier.align(Alignment.BottomEnd).offset(x = badge * 0.3f, y = badge * 0.3f).size(badge)) {
                            val d = size.minDimension
                            drawCircle(Color.White, d / 2f)
                            drawCircle(Color(0xFF9E9E9E), d * 0.42f)
                            val pth = androidx.compose.ui.graphics.Path().apply {
                                moveTo(d * 0.28f, d * 0.52f); lineTo(d * 0.44f, d * 0.68f); lineTo(d * 0.74f, d * 0.34f)
                            }
                            drawPath(pth, Color.White, style = Stroke(d * 0.13f, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                        }
                    }
                }
            }
        }
    }
}

/** test42: the blow turn's big picture button for the child: five little lit candles with a
 * puff of breath blowing at them, no words. */
@Composable
private fun BlowPictureButton(modifier: Modifier = Modifier, onClick: () -> Unit) {
    val still = com.zeronolidge.speechapp.ui.art.LocalReduceMotion.current
    val bob by rememberInfiniteTransition(label = "blowBtn").animateFloat(1f, 1.08f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(650), androidx.compose.animation.core.RepeatMode.Reverse), label = "bb")
    Box(
        modifier.size(140.dp).graphicsLayer { val k = if (still) 1f else bob; scaleX = k; scaleY = k }
            .paperCard(Color(0xFFFFF3E0), circle = true).clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize().padding(14.dp)) {
            val w = size.width
            val h = size.height
            val cols = listOf(Color(0xFFEF5350), Color(0xFF42A5F5), Color(0xFFFFCA28))
            for (i in 0 until 3) {
                val x = w * (0.52f + 0.17f * i)
                drawRect(cols[i], Offset(x - w * 0.045f, h * 0.5f), Size(w * 0.09f, h * 0.4f))
                // flames leaning away from the puff
                val fc = Offset(x + w * 0.04f, h * 0.38f)
                val flame = androidx.compose.ui.graphics.Path().apply {
                    moveTo(fc.x + w * 0.07f, fc.y - h * 0.1f)
                    quadraticTo(fc.x + w * 0.04f, fc.y + h * 0.08f, fc.x - w * 0.03f, fc.y + h * 0.1f)
                    quadraticTo(fc.x - w * 0.06f, fc.y, fc.x + w * 0.07f, fc.y - h * 0.1f)
                    close()
                }
                drawPath(flame, Color(0xFFFF9800))
            }
            // the puff: three soft cloud circles and wind lines coming from the left
            drawCircle(Color(0xFF90CAF9), w * 0.13f, Offset(w * 0.17f, h * 0.42f))
            drawCircle(Color(0xFFBBDEFB), w * 0.1f, Offset(w * 0.08f, h * 0.3f))
            drawCircle(Color(0xFFBBDEFB), w * 0.09f, Offset(w * 0.1f, h * 0.55f))
            for (k in 0 until 3) {
                val y = h * (0.3f + 0.12f * k)
                drawLine(Color(0xFF42A5F5), Offset(w * 0.27f, y), Offset(w * 0.42f, y - h * 0.02f), w * 0.035f, cap = StrokeCap.Round)
            }
        }
    }
}

/** test49: the biggest recipe-strip circle that fits [n] across the top row between the corner buttons. */
@Composable
private fun recipeCircleFit(n: Int, pad: androidx.compose.ui.unit.Dp, gap: androidx.compose.ui.unit.Dp): androidx.compose.ui.unit.Dp {
    val room = LocalScreenWidth.current - 28.dp - CornerButtonSize * 2 - 28.dp - 8.dp
    return ((room - pad - gap * (n - 1)) / n).coerceAtLeast(22.dp)
}

/** test41: Bruno's Birthday Cake's recipe card -- six little drawn pictures (flour, egg, bowl,
 * oven, candle, cake), no letters, each ticked green as that part is done. */
@Composable
private fun CakeRecipeCard(done: List<Boolean>) {
    val screenHeight = LocalScreenHeight.current
    val circle = minOf(if (screenHeight < 420.dp) 30.dp else 42.dp, recipeCircleFit(done.size, 12.dp, 4.dp))
    val badge = circle * 0.52f
    Row(
        Modifier.paperCard(PaperStyle.chip, 16.dp).padding(horizontal = 6.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        done.forEachIndexed { i, ok ->
            Box(Modifier.size(circle).paperCard(if (ok) Color(0xFFE0E0E0) else PaperStyle.chip, circle = true), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize().padding(5.dp)) { drawRecipeIcon(i) }
                if (ok) Canvas(Modifier.align(Alignment.BottomEnd).offset(x = badge * 0.3f, y = badge * 0.3f).size(badge)) {
                    val d = size.minDimension
                    drawCircle(Color.White, d / 2f)
                    drawCircle(Color(0xFF9E9E9E), d * 0.42f)
                    val pth = androidx.compose.ui.graphics.Path().apply { moveTo(d * 0.28f, d * 0.52f); lineTo(d * 0.44f, d * 0.68f); lineTo(d * 0.74f, d * 0.34f) }
                    drawPath(pth, Color.White, style = Stroke(d * 0.13f, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                }
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawRecipeIcon(i: Int) {
    val w = size.width
    val h = size.height
    val ink = Color(0xFF5D4037)
    val st = Stroke(1.2.dp.toPx())
    when (i) {
        0 -> { // flour sack
            val bag = androidx.compose.ui.graphics.Path().apply { moveTo(w * 0.25f, h * 0.2f); lineTo(w * 0.75f, h * 0.2f); lineTo(w * 0.82f, h * 0.95f); lineTo(w * 0.18f, h * 0.95f); close() }
            drawPath(bag, Color(0xFFF3E7CF)); drawPath(bag, ink, style = st)
            drawLine(Color(0xFFD9A441), Offset(w * 0.5f, h * 0.85f), Offset(w * 0.5f, h * 0.4f), 1.5.dp.toPx())
            for (k in 0 until 3) { drawCircle(Color(0xFFE0A93A), w * 0.06f, Offset(w * 0.42f, h * (0.45f + 0.12f * k))); drawCircle(Color(0xFFE0A93A), w * 0.06f, Offset(w * 0.58f, h * (0.45f + 0.12f * k))) }
        }
        1 -> { // egg
            drawOval(Color.White, Offset(w * 0.24f, h * 0.1f), Size(w * 0.52f, h * 0.82f)); drawOval(ink, Offset(w * 0.24f, h * 0.1f), Size(w * 0.52f, h * 0.82f), style = st)
        }
        2 -> { // bowl and spoon
            drawLine(Color(0xFF8D6E63), Offset(w * 0.55f, h * 0.5f), Offset(w * 0.85f, h * 0.05f), 2.5.dp.toPx(), cap = StrokeCap.Round)
            drawArc(Color(0xFF90CAF9), 0f, 180f, true, Offset(w * 0.05f, h * 0.15f), Size(w * 0.9f, h * 0.75f)); drawArc(ink, 0f, 180f, true, Offset(w * 0.05f, h * 0.15f), Size(w * 0.9f, h * 0.75f), style = st)
        }
        3 -> { // oven
            drawRoundRect(Color(0xFFD9534F), Offset(w * 0.1f, h * 0.1f), Size(w * 0.8f, h * 0.82f), androidx.compose.ui.geometry.CornerRadius(w * 0.1f))
            drawRoundRect(Color(0xFFFFB74D), Offset(w * 0.22f, h * 0.38f), Size(w * 0.56f, h * 0.42f), androidx.compose.ui.geometry.CornerRadius(w * 0.06f))
            drawCircle(Color.White, w * 0.06f, Offset(w * 0.3f, h * 0.24f)); drawCircle(Color.White, w * 0.06f, Offset(w * 0.5f, h * 0.24f))
        }
        4 -> { // candle
            drawRect(Color(0xFF42A5F5), Offset(w * 0.4f, h * 0.4f), Size(w * 0.2f, h * 0.55f))
            drawOval(Color(0xFFFF9800), Offset(w * 0.38f, h * 0.05f), Size(w * 0.24f, h * 0.32f)); drawOval(Color(0xFFFFF176), Offset(w * 0.45f, h * 0.17f), Size(w * 0.1f, h * 0.16f))
        }
        else -> { // cake
            drawRect(Color(0xFFF2C27E), Offset(w * 0.12f, h * 0.45f), Size(w * 0.76f, h * 0.45f))
            drawRoundRect(Color(0xFFF8A5C2), Offset(w * 0.1f, h * 0.36f), Size(w * 0.8f, h * 0.18f), androidx.compose.ui.geometry.CornerRadius(w * 0.06f))
            drawRect(Color(0xFFEF5350), Offset(w * 0.46f, h * 0.12f), Size(w * 0.08f, h * 0.24f))
            drawRect(ink, Offset(w * 0.12f, h * 0.45f), Size(w * 0.76f, h * 0.45f), style = st)
        }
    }
}

/** The pattern's empty slot: a dashed outline (gently pulsing while he decides) until the answer
 * is shown, then the same balloon. */
@Composable
private fun GapBalloon(size: Dp, color: Color?, modifier: Modifier = Modifier) {
    if (color != null) {
        Balloon(color, size, modifier.popIn("gap"))
    } else {
        val t = rememberInfiniteTransition(label = "gap")
        val scale by t.loop(1f, 1.12f, 750, label = "gapScale")
        val alpha by t.loop(0.55f, 1f, 750, label = "gapAlpha")
        Canvas(modifier.size(size).graphicsLayer { scaleX = scale; scaleY = scale; this.alpha = alpha }) {
            drawCircle(
                Color(0xFF9E9E9E), this.size.minDimension * 0.3f, Offset(this.size.width / 2f, this.size.height * 0.42f),
                style = Stroke(2.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(7f, 7f))),
            )
        }
    }
}

/** The strip's share of the stage height, and its floor so it's never cramped on a short
 * landscape screen (see [BalloonPatternPuzzle]). */
private const val BalloonStripFraction = 0.22f
/** Landscape (stage wider than tall) uses a slimmer strip, since there's less height to spare;
 * the scene above it is moved up, not shrunk (see the puzzle's scene box in VoiceStoryScreen). */
private const val BalloonLandscapeStripFraction = 0.18f
/** The least clear space kept between Bear's feet and the strip's top, in landscape. */
private val BalloonLandscapeGap = 16.dp
/** Rory's Kitchen's own landscape gap (Ruby, K2a): none, since the counter (not sky) sits at the
 * top once lifted and every extra dp of gap is a dp less of visible counter (see
 * KitchenLayout.MIN_VISIBLE_FRACTION, checked by the KITCHEN layout log above). */
private val KitchenLandscapeGap = 0.dp
private val BalloonStripMinHeight = 128.dp
private val BalloonChoiceSize = 88.dp
private val BalloonChoiceGap = 24.dp

/** The soft sky-blue wash behind the choice strip: a colour, not [PaperStyle.sceneryWash]'s
 * cream, so it reads apart from the meadow above it. Solid, not translucent, so it reads as a
 * light sky-blue band rather than a grey wash over whatever sits behind the strip. */
private val BalloonStripWash = Color(0xFFDCEFFB)

/**
 * The balloon colour-pattern puzzle, drawn right in the story scene (see [GameBeatState]): the
 * meadow stays visible above it, shrunk by the caller to sit clear of [stripHeight] (see the
 * caller in `VoiceStory`). The pattern so far sits near the top, its balloons tied to a little
 * rope, with only a small soft paper strip behind the row itself for contrast (never a card over
 * the whole scene); up to 3 big choice balloons sit centred in the bottom strip, a plain band
 * reserved just for them so they never land over the scene below. Nothing moves by itself (but
 * for the empty gap's gentle pulse) and there's no timer; every tap on a choice goes through
 * [onTap], and [onCenter] reports each choice's screen centre (for the GAMEBEAT log the
 * screenshot test reads).
 */
@Composable
private fun BalloonPatternPuzzle(
    round: PatternRound,
    game: GameBeatState,
    wrongChoice: Int,
    wiggleBump: Int,
    stripHeight: Dp,
    onTap: (Int) -> Unit,
    onCenter: (Int, Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val answerShown = game.phase == GameBeatPhase.SHOW_ANSWER
    BoxWithConstraints(modifier) {
        val stageHeight = maxHeight
        BoxWithConstraints(
            Modifier.align(Alignment.TopCenter).padding(top = 16.dp).fillMaxWidth(0.9f).height(stageHeight - stripHeight).padding(bottom = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            val slot = minOf(maxWidth / (round.shown.size + 1.6f), 68.dp)
            Box(
                Modifier.fillMaxWidth().height(slot * 1.7f).paperCard(PaperStyle.sceneryWash, 24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Canvas(Modifier.fillMaxWidth(0.8f).height(3.dp)) {
                        drawLine(Color(0xFF8D6E63), Offset(0f, size.height / 2f), Offset(size.width, size.height / 2f), 3.dp.toPx())
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        round.shown.forEach { Balloon(balloonColor(it), slot) }
                        GapBalloon(slot, if (answerShown) balloonColor(round.choice.answer) else null)
                    }
                }
            }
        }
        // The choice strip: its own reserved band at the bottom, the choices centred inside it.
        // No ContinueReserve here: the puzzle has no continue button to leave room for.
        Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(stripHeight).paperCard(BalloonStripWash, 28.dp),
            horizontalArrangement = Arrangement.spacedBy(BalloonChoiceGap, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            round.choice.options.forEachIndexed { i, opt ->
                val right = opt == round.choice.answer
                AnswerCard(
                    modifier = Modifier.size(BalloonChoiceSize).onGloballyPositioned { c -> onCenter(i, choiceCenter(c)) },
                    correct = answerShown && right,
                    glow = game.glow && right && !answerShown,
                    wiggle = if (i == wrongChoice) wiggleBump else 0,
                    onClick = { onTap(i) },
                ) { Balloon(balloonColor(opt), 64.dp) }
            }
        }
    }
}

/** The emoji for a kitchen tap choice word: the bowl beat's own word and its two distractors
 * (see [KitchenGame.distractors]); nothing else ever shows here. */
private fun kitchenWordEmoji(word: String): String = when (word) {
    "bowl" -> "🥣"
    "pan" -> "🍳"
    "spoon" -> "🥄"
    else -> "❓"
}

/** The kitchen flow's tap tiles, in order: the bowl choice's shuffled options, three berries to
 * count in (drawn as paper art, not this placeholder; see [KitchenTapRow]), or the pancake to
 * flip (its own emoji); [KitchenFlow.STIR]/[KitchenFlow.BUBBLES] have none (no tap phase at all;
 * see [KitchenFlow.tapGoal]). */
private fun kitchenTiles(beat: VoiceBeat, flow: KitchenFlow, round: Choice<String>?): List<String> = when (flow) {
    KitchenFlow.TAP_CHOICE -> round?.options?.map(::kitchenWordEmoji) ?: emptyList()
    KitchenFlow.FLIP -> listOf(beat.emoji)
    // K-fruit picker: all 4 fruits every time, no labels, same order as FruitPicker.Fruit.entries
    // (so a tile's own index always maps straight to the fruit tapped, see `tapKitchen`).
    KitchenFlow.PICK -> FruitPicker.Fruit.entries.map { it.emoji }
    KitchenFlow.COUNT, KitchenFlow.CUT, KitchenFlow.STIR, KitchenFlow.BUBBLES, KitchenFlow.ASK,
    KitchenFlow.SWIPE, KitchenFlow.DRAG, KitchenFlow.HANDFUL,
    -> emptyList()
}

private val KitchenBerryTileSize = 44.dp

private val KitchenChoiceGap = 32.dp

/** The small bouncing hand above whichever tile is right (K2l): kept well clear of the tile itself
 * (its own reserved slot above it, see [KitchenTapRow]), never covering it. */
private val KitchenHintHandSize = 24.dp
private val PickerTileSize = 120.dp
private val PickOnCounterGap = 12.dp

/**
 * Which tile Rory's pointing hand should hover over, once his line's finished (see
 * [KitchenBeatState.glow]): the real answer for [KitchenFlow.TAP_CHOICE] (never a distractor), the
 * next un-hopped berry for [KitchenFlow.COUNT] (one at a time, in order), the pancake itself for
 * [KitchenFlow.FLIP] (its only tile). -1 for the flows with no tap phase at all.
 */
private fun kitchenTargetIndex(state: KitchenBeatState, round: Choice<String>?, tiles: List<String>, hopped: Set<Int>): Int = when (state.flow) {
    KitchenFlow.TAP_CHOICE -> round?.options?.indexOf(round.answer) ?: -1
    KitchenFlow.COUNT -> tiles.indices.firstOrNull { it !in hopped } ?: -1
    KitchenFlow.FLIP -> 0
    // No single "right" fruit to hint at -- any unpicked one is a fine choice.
    KitchenFlow.CUT, KitchenFlow.STIR, KitchenFlow.BUBBLES, KitchenFlow.ASK, KitchenFlow.SWIPE, KitchenFlow.DRAG, KitchenFlow.PICK, KitchenFlow.HANDFUL -> -1
}

/**
 * Rory's Kitchen's tap tiles (see [KitchenBeatState]), drawn in the same reserved bottom strip as
 * the balloon puzzle above: "Tap the bowl!" among its distractors (wrong taps wiggle, then show
 * the answer, same as [BalloonPatternPuzzle]'s choices), three berries that hop in as he taps each
 * one, or the pancake to flip. Empty (and drawn nothing) for the stir/bubbles flows, which have no
 * tap phase. [onCenter] reports each tile's screen centre for the KITCHEN log the screenshot test
 * reads. The right tile (K2l) glows and gets a small pointing hand above it as soon as Rory's
 * finished his line, not only once he's gotten it wrong once: every tile keeps the same hand-sized
 * slot above it regardless, so nothing shifts as the hint comes and goes.
 */
@Composable
private fun KitchenTapRow(
    beat: VoiceBeat,
    state: KitchenBeatState,
    round: Choice<String>?,
    hopped: Set<Int>,
    wrongChoice: Int,
    wiggleBump: Int,
    stripHeight: Dp,
    pickCounterY: Dp? = null,
    /** test39: tiles start right of this x (Rory's drawn right edge on a zoomed phone). */
    pickLeft: Dp = 0.dp,
    /** test44: once 2 fruits are in, the fruits in the bowl (for the "Done!" bowl picture). */
    pickDone: Set<FruitPicker.Fruit>? = null,
    onTap: (Int) -> Unit,
    onCenter: (Int, Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val tiles = kitchenTiles(beat, state.flow, round)
    if (tiles.isEmpty()) return
    val answerShown = state.phase == KitchenPhase.SHOW_ANSWER
    val targetIndex = kitchenTargetIndex(state, round, tiles, hopped)
    BoxWithConstraints(modifier) {
        // K-fruit picker: the picker's own 4 fruits are the first flow ever to fill this strip
        // past 3 -- every other flow (TAP_CHOICE, FLIP) tops out at 3 and keeps the fixed
        // BalloonChoiceSize/KitchenChoiceGap it was always tuned at. 4 tiles at that fixed size
        // would overflow a 360px-wide phone, so once there are more than 3, the tile size (never
        // the gap) shrinks to fit the strip's own width instead, the same adaptive-size idea
        // BalloonPatternPuzzle's own pattern row already uses for a variable count.
        val isPick = state.flow == KitchenFlow.PICK
        // test36: the picker's 4 fruits are the big choice (Ruby: ~120pt), and on a short
        // landscape phone the strip is only ~50dp tall -- the old hand-spacer + 88dp column was
        // clipped to the cards' top edges. For PICK the tiles may rise above the strip (over the
        // counter front, never over Rory), sized by width and by the scene's own height, and the
        // hint hand floats over the tile instead of taking layout room.
        val tileSize = when {
            isPick && pickCounterY != null -> minOf(PickerTileSize, (maxWidth - pickLeft - 4.dp * (tiles.size - 1) - 6.dp) / tiles.size)
            isPick -> minOf(PickerTileSize, (maxWidth - KitchenChoiceGap * (tiles.size - 1)) / tiles.size, maxHeight * 0.26f)
            tiles.size > 3 -> minOf(BalloonChoiceSize, (maxWidth - KitchenChoiceGap * (tiles.size - 1)) / tiles.size)
            else -> BalloonChoiceSize
        }
        // test38: in landscape the fruit cards stand ON the counter (right of Rory, centred on
        // the counter front where it's tall enough, otherwise resting just above the screen's
        // bottom edge), never in a strip under it.
        val onCounter = isPick && pickCounterY != null
        val pickBottom = if (pickCounterY != null) {
            val frontH = (maxHeight - pickCounterY).coerceAtLeast(0.dp)
            minOf(maxHeight - 8.dp, pickCounterY + maxOf((frontH + tileSize) / 2f, tileSize * 0.6f))
        } else maxHeight
        if (stripHeight > 0.dp && !isPick) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(stripHeight).paperCard(BalloonStripWash, 28.dp))
        // test44: all 6 fruits as a 3x2 grid of big cards (120dp on a tablet, a little smaller on
        // a landscape phone so it stays clear of the bowl), bottom-right on the counter, never
        // scrolling; the "Done!" fork-and-check (green ring) sits just left of the grid's top row.
        if (isPick) {
            // test45: every card is a full 120dp. Tablet: a 2-wide x 3-high grid on the right with
            // the "Done!" fork-and-check to its RIGHT (bottom row, on the counter). Short phone: a 3x2 grid
            // bottom-right (the salad bowl slid left beside Rory to make room) with "Done!" just left of
            // the grid's top row, above the salad bowl, never looking like a second bowl. Used cards stay put in the grid,
            // faded, with a grey check.
            val gap = 4.dp
            val t = PickerTileSize
            val pad = 6.dp
            val phone = maxHeight < t * 3 + gap * 2 + pad * 2 + 40.dp
            val cols = if (phone) 3 else 2
            val doneW = if (!phone) t + gap else 0.dp
            Column(
                Modifier.align(Alignment.BottomEnd).padding(end = pad + doneW, bottom = pad),
                verticalArrangement = Arrangement.spacedBy(gap),
            ) {
                val rows = (tiles.size + cols - 1) / cols
                for (row in 0 until rows) Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    for (i in row * cols until minOf(row * cols + cols, tiles.size)) {
                        val used = i in hopped
                        val hint = state.glow && i == targetIndex
                        Box(contentAlignment = Alignment.TopCenter) {
                            AnswerCard(
                                modifier = Modifier.size(t).onGloballyPositioned { c -> onCenter(i, choiceCenter(c)) }
                                    .let { m -> if (used) m.graphicsLayer { alpha = 0.4f } else m },
                                correct = false, glow = hint && !used, wiggle = if (i == wrongChoice) wiggleBump else 0,
                                onClick = { if (!used) onTap(i) },
                            ) {
                                if (FruitPicker.Fruit.entries.getOrNull(i) == FruitPicker.Fruit.APPLE) com.zeronolidge.speechapp.ui.art.AppleTileArt(Modifier.fillMaxSize())
                                else Text(tiles[i], fontSize = (t.value * 0.5f).sp)
                            }
                            if (used) Canvas(Modifier.align(Alignment.BottomEnd).size(t * 0.32f)) {
                                val d = size.minDimension
                                drawCircle(Color.White, d / 2f)
                                drawCircle(Color(0xFF9E9E9E), d * 0.42f)
                                val pth = androidx.compose.ui.graphics.Path().apply { moveTo(d * 0.28f, d * 0.52f); lineTo(d * 0.44f, d * 0.68f); lineTo(d * 0.74f, d * 0.34f) }
                                drawPath(pth, Color.White, style = Stroke(d * 0.13f, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                            }
                            if (hint && !used) PointingHand(size = KitchenHintHandSize * 0.8f, pointDown = true, modifier = Modifier.offset(x = -t * 0.45f, y = t * 0.1f))
                        }
                    }
                }
            }
            if (pickDone != null) {
                val di = FruitPicker.Fruit.entries.size
                AnswerCard(
                    modifier = Modifier.align(Alignment.BottomEnd).let { m ->
                        if (!phone) m.padding(end = pad, bottom = pad)
                        else m.padding(end = pad + (t + gap) * 3, bottom = pad + t + gap)
                    }.size(t)
                        .onGloballyPositioned { c -> onCenter(di, choiceCenter(c)) },
                    correct = false, glow = false, wiggle = 0,
                    onClick = { onTap(di) },
                ) { com.zeronolidge.speechapp.ui.art.DoneBowlTileArt(pickDone, Modifier.fillMaxSize()) }
            }
            return@BoxWithConstraints
        }
        // test42 (Ruby): on a landscape phone one row of 4 shrank the fruit cards under 120dp and
        // pushed them over the bowl -- there it's a 2x2 grid of full-size cards at the right
        // end of the counter instead, clear of the bowl and both characters.
        if (onCounter && pickLeft > 0.dp && tileSize < PickerTileSize && maxHeight >= PickerTileSize * 2 + 14.dp) {
            Column(
                Modifier.align(Alignment.BottomEnd).padding(end = 10.dp, bottom = 6.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (row in 0 until 2) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (i in row * 2 until minOf(row * 2 + 2, tiles.size)) {
                        val used = i in hopped
                        val hint = state.glow && i == targetIndex
                        Box(contentAlignment = Alignment.TopCenter) {
                            AnswerCard(
                                modifier = Modifier.size(PickerTileSize).onGloballyPositioned { c -> onCenter(i, choiceCenter(c)) }
                                    .let { m -> if (used) m.graphicsLayer { alpha = 0.45f; compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
                                        .drawWithContent { drawContent(); drawRect(Color.Gray, blendMode = androidx.compose.ui.graphics.BlendMode.Saturation) } else m },
                                correct = false, glow = hint && !used, wiggle = if (i == wrongChoice) wiggleBump else 0,
                                onClick = { if (!used) onTap(i) },
                            ) { Text(tiles[i], fontSize = (PickerTileSize.value * 0.5f).sp) }
                            if (used) Canvas(Modifier.align(Alignment.BottomEnd).size(PickerTileSize * 0.3f)) {
                                val d = size.minDimension
                                drawCircle(Color.White, d / 2f)
                                drawCircle(Color(0xFF9E9E9E), d * 0.42f)
                                val pth = androidx.compose.ui.graphics.Path().apply { moveTo(d * 0.28f, d * 0.52f); lineTo(d * 0.44f, d * 0.68f); lineTo(d * 0.74f, d * 0.34f) }
                                drawPath(pth, Color.White, style = Stroke(d * 0.13f, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                            }
                            if (hint && !used) PointingHand(size = KitchenHintHandSize * 0.8f, pointDown = true, modifier = Modifier.offset(x = -PickerTileSize * 0.45f, y = PickerTileSize * 0.1f))
                        }
                    }
                }
            }
            return@BoxWithConstraints
        }
        Row(
            if (onCounter && pickLeft > 0.dp) Modifier.align(Alignment.TopStart).fillMaxWidth().offset(y = pickBottom - tileSize).padding(start = pickLeft, end = 2.dp)
            else if (onCounter) Modifier.align(Alignment.TopEnd).offset(y = pickBottom - tileSize).padding(end = 12.dp)
            else if (isPick) Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 6.dp)
            else Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(stripHeight),
            horizontalArrangement = if (onCounter && pickLeft > 0.dp) Arrangement.SpaceEvenly else Arrangement.spacedBy(if (onCounter) PickOnCounterGap else KitchenChoiceGap, Alignment.CenterHorizontally),
            verticalAlignment = if (isPick) Alignment.Bottom else Alignment.CenterVertically,
        ) {
            tiles.forEachIndexed { i, emoji ->
                val isAnswer = state.flow == KitchenFlow.TAP_CHOICE && round != null && round.options.getOrNull(i) == round.answer
                val hint = state.glow && i == targetIndex
                // test37: a fruit he's already used reads as DONE, never "go": gray, dimmed,
                // the same drawn check badge as the top recipe card, and no longer tappable.
                val used = isPick && i in hopped
                val card: @Composable () -> Unit = { Box {
                    AnswerCard(
                        modifier = Modifier.size(tileSize).onGloballyPositioned { c -> onCenter(i, choiceCenter(c)) }
                            .let { m -> if (used) m.graphicsLayer { alpha = 0.45f; compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen }
                                .drawWithContent { drawContent(); drawRect(Color.Gray, blendMode = androidx.compose.ui.graphics.BlendMode.Saturation) } else m },
                        correct = !isPick && ((answerShown && isAnswer) || i in hopped),
                        glow = hint && !used,
                        wiggle = if (i == wrongChoice) wiggleBump else 0,
                        onClick = { if (!used) onTap(i) },
                    ) {
                        if (state.flow == KitchenFlow.COUNT) BlueberryArt(KitchenBerryTileSize)
                        else Text(emoji, fontSize = if (isPick) (tileSize.value * 0.5f).sp else if (tileSize < BalloonChoiceSize) 30.sp else 40.sp)
                    }
                    if (used) {
                        val badge = tileSize * 0.3f
                        Canvas(Modifier.align(Alignment.BottomEnd).offset(x = badge * 0.15f, y = badge * 0.15f).size(badge)) {
                            val d = size.minDimension
                            drawCircle(Color.White, d / 2f)
                            drawCircle(Color(0xFF9E9E9E), d * 0.42f)
                            val pth = androidx.compose.ui.graphics.Path().apply {
                                moveTo(d * 0.28f, d * 0.52f); lineTo(d * 0.44f, d * 0.68f); lineTo(d * 0.74f, d * 0.34f)
                            }
                            drawPath(pth, Color.White, style = Stroke(d * 0.13f, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
                        }
                    }
                } }
                if (isPick) Box(contentAlignment = Alignment.TopCenter) {
                    card()
                    if (hint) PointingHand(size = KitchenHintHandSize, pointDown = true, modifier = Modifier.offset(y = -KitchenHintHandSize))
                } else Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (hint) PointingHand(size = KitchenHintHandSize, pointDown = true) else Spacer(Modifier.size(KitchenHintHandSize))
                    card()
                }
            }
        }
    }
}
