package com.zeronolidge.speechapp.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zeronolidge.speechapp.logic.ClipText
import com.zeronolidge.speechapp.logic.Species
import com.zeronolidge.speechapp.logic.Titan
import com.zeronolidge.speechapp.logic.TitanFlow
import com.zeronolidge.speechapp.logic.TitanRun
import com.zeronolidge.speechapp.ui.Nav
import com.zeronolidge.speechapp.ui.art.Critter
import com.zeronolidge.speechapp.ui.art.LocalReduceMotion
import com.zeronolidge.speechapp.ui.art.Mood
import com.zeronolidge.speechapp.ui.art.TitanGeom
import com.zeronolidge.speechapp.ui.art.paperCard
import com.zeronolidge.speechapp.ui.art.titanBurst
import com.zeronolidge.speechapp.ui.art.titanBus
import com.zeronolidge.speechapp.ui.art.titanFish
import com.zeronolidge.speechapp.ui.art.titanLaidOut
import com.zeronolidge.speechapp.ui.art.titanLily
import com.zeronolidge.speechapp.ui.art.titanLog
import com.zeronolidge.speechapp.ui.art.titanSnake
import com.zeronolidge.speechapp.ui.art.titanSwamp
import com.zeronolidge.speechapp.logic.Animal
import com.zeronolidge.speechapp.logic.TimeOfDay
import com.zeronolidge.speechapp.logic.TitanScenery
import com.zeronolidge.speechapp.logic.WaterTint
import com.zeronolidge.speechapp.logic.Weather
import com.zeronolidge.speechapp.ui.art.titanVine
import com.zeronolidge.speechapp.ui.art.titanWordPic
import com.zeronolidge.speechapp.ui.art.titanRocks
import com.zeronolidge.speechapp.ui.art.titanRoot
import com.zeronolidge.speechapp.ui.art.TitanPics
import com.zeronolidge.speechapp.ui.art.drawPicFit
import com.zeronolidge.speechapp.logic.TitanLook
import com.zeronolidge.speechapp.logic.TitanPlan
import com.zeronolidge.speechapp.res.Res
import com.zeronolidge.speechapp.res.allDrawableResources
import org.jetbrains.compose.resources.imageResource
import com.zeronolidge.speechapp.ui.components.AnswerCard
import com.zeronolidge.speechapp.ui.components.ContinueAction
import com.zeronolidge.speechapp.ui.components.ContinueHost
import com.zeronolidge.speechapp.ui.components.CornerButtonSize
import com.zeronolidge.speechapp.ui.components.LocalApp
import com.zeronolidge.speechapp.ui.components.PaperButton
import com.zeronolidge.speechapp.ui.components.PaperChip
import com.zeronolidge.speechapp.ui.components.ScreenFrame
import com.zeronolidge.speechapp.ui.components.popIn
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Test hook only ("#test=titan&shot=card"): opens Titan Slither straight at one moment for the
 * screenshot sheet -- run, card (a word picture up, Rory modelling), turn ("Your turn!"),
 * lane (mid lane-change), burst, question or howlong.
 */
object TitanShot {
    enum class Moment { RUN, FISH, CARD, TURN, LANE, BURST, QUESTION, HOWLONG, WIGGLE, MOVING, MODEL, FACT }
    var shot: Moment? = null
    /** With CARD or BURST: that word's card (Titan.words index) instead of the first. */
    var word: Int? = null
    /** With CARD: which mouth cue to freeze (0 = first shape, 1 = the next). */
    var cue: Int? = null
    /** With LANE: "down" starts in lane 1 and glides to lane 2; otherwise up to lane 0. */
    var dir: String? = null
    /** Force the starting lane (0 top .. 2 bottom), for the bottom-lane Got it frame. */
    var lane: Int? = null
    /** test67: the scene look ("rainy", ...), and with QUESTION or FACT which fact (Titan.facts index). */
    var look: String? = null
    var fact: Int? = null
    /** test68: scene mix for screenshots ("time=dusk&weather=mist&water=blue&seed=5&animals=frog,heron"). */
    var time: String? = null
    var weather: String? = null
    var water: String? = null
    var seed: Int? = null
    var animals: String? = null
}

/** Latest word-loop stage, so the corner speaker can refuse to replay mid-line. */
object TitanWordGate {
    var stage: TitanRun.WordStage = TitanRun.WordStage.NONE
}

private typealias Moment = TitanShot.Moment

private val RoryColor = Color(0xFFFFCC80)

/** test64: Titan Slither (logic/TitanSlither.kt). Its stop is on the map by the Lagoon. */
@Composable
fun TitanScreen(nav: Nav) {
    val app = LocalApp.current
    val shot = TitanShot.shot
    // test67: this visit's look, facts and words from the saved decks (screenshots: fixed ones).
    val setup = remember {
        if (shot == null) {
            val pl = app.progress.nextTitanPlan()
            println("TITAN plan scene=${pl.scenery.label} animals=${pl.scenery.animals.map { it.id }} look=${pl.look.id} facts=${pl.facts} words=${pl.words.map { w -> Titan.words[w].text }}")
            pl to pl.beatWords
        } else {
            val f = TitanShot.fact ?: 0
            val beats = Titan.beatWords.toMutableList()
            TitanShot.word?.let { w -> if (beats.none { w in it }) beats[0] = listOf(w) }
            val look = TitanLook.byId(TitanShot.look) ?: TitanLook.SUNNY
            val nat = TitanScenery.native(look, TitanShot.seed ?: 7)
            val sc = nat.copy(
                time = TimeOfDay.entries.firstOrNull { it.name.lowercase() == TitanShot.time } ?: nat.time,
                weather = Weather.entries.firstOrNull { it.name.lowercase() == TitanShot.weather } ?: nat.weather,
                water = WaterTint.entries.firstOrNull { it.name.lowercase() == TitanShot.water } ?: nat.water,
                animals = TitanShot.animals?.split(",")?.mapNotNull { Animal.byId(it) } ?: emptyList(),
            )
            TitanPlan(look, List(4) { (f + it) % Titan.facts.size }, beats.flatten(), sc) to beats.toList()
        }
    }
    val plan = setup.first
    val beats = setup.second
    val flow = remember {
        TitanFlow(plan.facts).also {
            when (shot) {
                Moment.QUESTION -> it.jump(TitanFlow.Step.Question(plan.facts[0], false))
                Moment.FACT -> it.jump(TitanFlow.Step.Fact(0))
                Moment.HOWLONG -> it.jump(TitanFlow.Step.HowLong, plan.facts.size)
                else -> TitanShot.word?.let { w -> beats.indexOfFirst { w in it }.takeIf { b -> b >= 0 }?.let { b -> it.jump(TitanFlow.Step.Run(b), b) } }
            }
        }
    }
    // The paper pictures (titan_*.png), for the word cards, facts and questions.
    val pics = Res.allDrawableResources.filterKeys { it.startsWith("titan_") }.mapValues { (_, r) -> imageResource(r) }
    androidx.compose.runtime.SideEffect { TitanPics.map = pics.mapKeys { it.key.removePrefix("titan_") } }
    var step by remember { mutableStateOf(flow.step) }
    val sync = { step = flow.step; println("TITAN step=$step") }
    var lane by remember {
        mutableIntStateOf(
            TitanShot.lane ?: if (shot == Moment.CARD || shot == Moment.BURST || shot == Moment.TURN || shot == Moment.FISH || shot == Moment.WIGGLE || shot == Moment.MOVING || shot == Moment.MODEL) 0 else 1
        )
    }
    var fishHintsUsed by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        if (shot != null) return@LaunchedEffect
        val line = Titan.introForRun(app.progress.noteTitanRun())
        if (line != null) app.instruct(line)
    }
    ScreenFrame(
        onHome = nav.home,
        onHear = {
            val stage = TitanWordGate.stage
            if (stage == TitanRun.WordStage.NONE || stage == TitanRun.WordStage.TURN) app.repeatInstruction()
        },
        background = {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val density = LocalDensity.current
                val g = with(density) { TitanGeom(maxWidth.toPx(), maxHeight.toPx()) }
                when (val s = step) {
                    is TitanFlow.Step.Run -> key(s.beat) {
                        RiverRun(g, s.beat, beats.getOrElse(s.beat) { emptyList() }, plan.scenery, lane, shot, onLane = { lane = it }, hintFish = {
                            if (fishHintsUsed >= Titan.FISH_HINTS) false else { fishHintsUsed++; true }
                        }) { flow.runDone(); sync() }
                    }
                    is TitanFlow.Step.Fact -> RiverPaused(g, lane, plan.scenery) {
                        FactChip(g, Titan.facts[flow.factOf(s.beat)], lane)
                        LaunchedEffect(s) {
                            if (shot == Moment.FACT) return@LaunchedEffect
                            val f = Titan.facts[flow.factOf(s.beat)]
                            app.rememberInstruction(f.line)
                            val parts = ClipText.phrases(f.line)
                            for ((i, part) in parts.withIndex()) {
                                if (i > 0) delay(Titan.FACT_GAP_MS)
                                kotlinx.coroutines.suspendCancellableCoroutine { cont ->
                                    val done: () -> Unit = { if (cont.isActive) cont.resume(Unit) }
                                    if (i == 0) app.speaker.say(part, onDone = done) else app.speaker.then(part, onDone = done)
                                }
                            }
                            flow.factDone(); sync()
                        }
                    }
                    is TitanFlow.Step.Question -> RiverPaused(g, lane, plan.scenery) {
                        TitanQuestion(flow, s, shot) { missed -> flow.answered(missed); sync() }
                    }
                    TitanFlow.Step.HowLong, TitanFlow.Step.End -> HowLongScene(g, auto = shot == Moment.HOWLONG, done = step == TitanFlow.Step.End) {
                        flow.howLongDone(); sync()
                        app.progress.finishVoiceStory(Titan.ID)
                        app.rememberInstruction(Titan.END_LINE)
                        app.celebrate(Titan.END_LINE)
                    }
                }
            }
        },
    ) {
        if (step == TitanFlow.Step.End) {
            ContinueHost(Modifier.fillMaxSize()) {
                ContinueAction(delayMs = 1800) { nav.home() }
            }
        }
    }
}

@Composable
private fun key(k: Any, content: @Composable () -> Unit) = androidx.compose.runtime.key(k) { content() }

/** The head's lane over the last second, so the body follows the head round each glide. */
private class LaneTrail {
    private val ts = LongArray(400)
    private val ys = FloatArray(400)
    private var n = 0
    private var head = 0
    fun add(t: Long, y: Float) {
        head = (head + 1) % ts.size
        ts[head] = t; ys[head] = y
        if (n < ts.size) n++
    }
    /** The head's lane at time [t], linearly interpolated between samples so the body is a curve. */
    fun at(t: Long, fallback: Float): Float {
        if (n == 0) return fallback
        var i = head
        var later = -1
        repeat(n) {
            if (ts[i] <= t) {
                if (later < 0) return ys[i]
                val t0 = ts[i]
                val t1 = ts[later]
                if (t1 == t0) return ys[i]
                val k = (t - t0).toFloat() / (t1 - t0).toFloat()
                return ys[i] + (ys[later] - ys[i]) * k
            }
            later = i
            i = (i - 1 + ts.size) % ts.size
        }
        return ys[(head - n + 1 + ts.size) % ts.size]
    }
}

/**
 * One beat's run: the river scrolling, the tap-a-lane steering, obstacles and word
 * fish; Rory and Bear riding just behind the snake's head; the word card and the grown-ups'
 * small "got it".
 */
@Composable
private fun RiverRun(g: TitanGeom, beat: Int, beatWords: List<Int>, scenery: TitanScenery, startLane: Int, shot: Moment?, onLane: (Int) -> Unit, hintFish: () -> Boolean = { false }, onDone: () -> Unit) {
    val app = LocalApp.current
    val p = app.progress
    val still = LocalReduceMotion.current
    val look = scenery.look
    val run = remember { TitanRun(Titan.course(beat, beatWords, look), Titan.courseEnd(beat, beatWords, look), startLane) }
    val trail = remember { LaneTrail() }
    var frame by remember { mutableLongStateOf(0L) }
    var giggleAt by remember { mutableLongStateOf(-10_000L) }
    var lastWord by remember { mutableStateOf<Int?>(null) }
    val gotIt = remember { mutableStateListOf<Int>() }
    var bursts by remember { mutableIntStateOf(0) }
    var frozen by remember { mutableStateOf(false) }
    var cardAt by remember { mutableLongStateOf(-1L) }
    var listening by remember { mutableStateOf(false) }
    var happyWiggleAt by remember { mutableLongStateOf(-10_000L) }
    val scope = rememberCoroutineScope()

    fun handle(ev: List<TitanRun.Event>, now: Long) {
        ev.forEach { e ->
            println("TITAN event=$e dist=${(run.dist * 100).roundToInt() / 100f} lane=${run.lane}")
            when (e) {
                is TitanRun.Event.Bonk -> {
                    giggleAt = now
                    app.sfx.pop()
                    app.speaker.say(Titan.BONK_LINE)
                }
                is TitanRun.Event.Sunk -> {}
                is TitanRun.Event.Passed -> {}
                is TitanRun.Event.FishWaiting -> if (shot == null && hintFish()) app.instruct(Titan.FISH_LINE)
                else -> {}
            }
        }
    }

    fun replayWord() {
        if (run.phase == TitanRun.Phase.CARD && !run.canReplayWord()) return
        val wi = run.cardWord ?: lastWord ?: return
        val text = Titan.modelLine(Titan.words[wi])
        cardAt = 0L
        app.rememberInstruction(text)
        app.stopAll()
        app.speaker.say(text)
    }

    fun tryWord() {
        val e = run.tapCard() as? TitanRun.Event.Burst ?: return
        val w = Titan.words[e.word]
        listening = false
        p.skillTry(w.node)
        app.voice.cancel()
        app.stopAll()
        if (shot == null) app.speaker.say(Titan.BURST_LINES[bursts % Titan.BURST_LINES.size])
        bursts++
        app.confetti()
        println("TITAN burst word=${w.text}")
        if (shot == Moment.BURST) frozen = true
    }

    fun catchFish() {
        if (run.phase == TitanRun.Phase.CARD) {
            // Already in the word loop: ignore the tap, never cancel or restart Rory.
            happyWiggleAt = frame
            return
        }
        val e = run.tapFish() as? TitanRun.Event.Caught ?: return
        val w = Titan.words[e.item.word]
        lastWord = e.item.word
        cardAt = 0L
        listening = false
        TitanWordGate.stage = run.wordStage
        app.sfx.pop()
        app.stopAll()
        // Remember just the word for the speaker button (it replays the model, not a cue).
        app.rememberInstruction(Titan.modelLine(w))
        println("TITAN card word=${w.text} mouth=${w.mouth}")
        if (shot == Moment.BURST) {
            run.setWordStage(TitanRun.WordStage.TURN)
            tryWord(); return
        }
        if (shot == Moment.TURN) {
            run.setWordStage(TitanRun.WordStage.TURN)
            TitanWordGate.stage = run.wordStage
            run.caught[e.item.id] = Titan.FISH_ARRIVE_MS + 400L
            listening = true
            frozen = true
            return
        }
        if (shot == Moment.WIGGLE) {
            run.caught[e.item.id] = 44L
            frozen = true
            return
        }
        if (shot == Moment.MOVING) {
            run.caught[e.item.id] = Titan.FISH_WIGGLE_MS + Titan.FISH_SWIM_MS / 2
            frozen = true
            return
        }
        if (shot == Moment.MODEL) {
            run.caught[e.item.id] = Titan.FISH_ARRIVE_MS + 50L
            run.setWordStage(TitanRun.WordStage.MODEL)
            TitanWordGate.stage = run.wordStage
            frozen = true
            return
        }
        if (shot != null) {
            frozen = true
            return
        }
        // Model, model, "Your turn!", then a 4s pause. Must use then() after the first say:
        // a second say() would drop the still-queued word (that was why Rory never said it).
        // Rory starts about 0.3s after the fish arrives at the card, with no silent gap after that.
        scope.launch {
            delay(Titan.FISH_ARRIVE_MS + Titan.WORD_AFTER_ARRIVAL_MS)
            if (run.phase != TitanRun.Phase.CARD) return@launch
            run.setWordStage(TitanRun.WordStage.MODEL)
            TitanWordGate.stage = run.wordStage
            val text = Titan.modelLine(w)
            suspend fun sayWord() {
                cardAt = 0L
                listening = false
                kotlinx.coroutines.suspendCancellableCoroutine { cont ->
                    app.speaker.then(text) { if (cont.isActive) cont.resume(Unit) }
                }
            }
            kotlinx.coroutines.suspendCancellableCoroutine { cont ->
                app.speaker.say(text) { if (cont.isActive) cont.resume(Unit) }
            }
            sayWord()
            listening = true
            kotlinx.coroutines.suspendCancellableCoroutine { cont ->
                app.speaker.then(Titan.YOUR_TURN) { if (cont.isActive) cont.resume(Unit) }
            }
            run.setWordStage(TitanRun.WordStage.TURN)
            TitanWordGate.stage = run.wordStage
            // Any sound in the 4s window is an ungraded try, same as a tap.
            if (p.useMic && app.voice.available) {
                try {
                    kotlinx.coroutines.suspendCancellableCoroutine { cont ->
                        app.voice.listenTry(
                            windowMs = Titan.TURN_WAIT_MS.toInt(),
                            onLevel = { app.listenLevel = it },
                            onVoice = {
                                if (run.phase == TitanRun.Phase.CARD) tryWord()
                                if (cont.isActive) cont.resume(Unit)
                            },
                            onResult = { if (cont.isActive) cont.resume(Unit) },
                        )
                        cont.invokeOnCancellation { app.voice.cancel() }
                    }
                } finally {
                    app.voice.cancel()
                }
            } else {
                delay(Titan.TURN_WAIT_MS)
            }
            if (run.phase != TitanRun.Phase.CARD) return@launch
            listening = false
            run.setWordStage(TitanRun.WordStage.MODEL)
            TitanWordGate.stage = run.wordStage
            sayWord()
            if (run.phase == TitanRun.Phase.CARD) {
                val ev = run.passOn()
                if (ev != null) handle(listOf(ev), frame)
            }
        }
    }

    LaunchedEffect(run) {
        // Screenshot moments: fast-forward to the first fish, then the card (and its tap).
        if (shot == Moment.FISH || shot == Moment.CARD || shot == Moment.BURST || shot == Moment.TURN ||
            shot == Moment.WIGGLE || shot == Moment.MOVING || shot == Moment.MODEL
        ) {
            var guard = 0
            val want = TitanShot.word
            while (guard++ < 30000) {
                handle(run.step(16), 0)
                if (run.phase == TitanRun.Phase.DONE) break
                if (run.phase == TitanRun.Phase.FISH) {
                    if (want == null || run.fish?.word == want) break
                    if (shot == Moment.FISH) break
                    run.tapFish()
                    run.setWordStage(TitanRun.WordStage.TURN)
                    run.tapCard()
                }
            }
            if (shot == Moment.FISH) frozen = true
            else catchFish()
        }
        var last = 0L
        var laneTapped = false
        var laneSteps = 0
        while (run.phase != TitanRun.Phase.DONE) {
            withFrameMillis { now ->
                val dt = if (last == 0L) 16L else (now - last).coerceIn(1L, 100L)
                last = now
                if (!frozen) handle(run.step(dt), now)
                trail.add(now, run.laneY)
                if (shot == Moment.LANE && !frozen) {
                    if (!laneTapped) {
                        laneSteps++
                        if (laneSteps >= 30) {
                            run.tapLane(if (TitanShot.dir == "down") 2 else 0)
                            laneTapped = true
                            laneSteps = 0
                        }
                    } else {
                        laneSteps++
                        if (laneSteps >= (TitanShot.cue ?: 11)) frozen = true
                    }
                }
                if (cardAt == 0L) cardAt = now
                frame = now
            }
        }
        onDone()
    }

    val now = frame
    val t = now / 1000f
    val wobble = if (run.wobbleLeft > 0 && !still) sin(now / 40f) * (run.wobbleLeft / Titan.WOBBLE_MS.toFloat()) else 0f
    val burstK = if (frozen && shot == Moment.BURST) 1f else (run.burstLeft / 400f).coerceIn(0f, 1f)
    // Cruise speed, not the old 2.2 screens/sec: that made many body samples share one Y and look like stairs.
    val lagPxPerMs = Titan.SPEED * g.w / 1000f
    val rawY: (Float) -> Float = { x ->
        val d = g.headX - x
        val ly = trail.at(now - (d / lagPxPerMs).toLong(), run.laneY)
        val swing = if (still) 0f else sin(x / g.w * 2f * PI.toFloat() * 1.3f + t * 3.2f) * g.r * 0.22f * ((d / (g.w * 0.25f)).coerceIn(0f, 1f))
        g.laneY(ly) + swing + (if (x > g.headX - g.r * 3f) wobble * g.r * 0.25f else 0f)
    }
    // A 0.6s lane change still covers a short stretch of body. Average nearby spine samples
    // so the tube stays a rounded S, and riders can sit on it.
    val bendR = g.r * 2.6f
    val centerY: (Float) -> Float = { x ->
        if (x >= g.headX - 1f) rawY(x) else {
            var wsum = 0f
            var ysum = 0f
            var s = x - bendR
            while (s <= x + bendR) {
                val w = (1f - abs(s - x) / bendR).coerceAtLeast(0f)
                if (w > 0f) {
                    ysum += rawY(s.coerceAtMost(g.headX)) * w
                    wsum += w
                }
                s += 5f
            }
            if (wsum <= 0f) rawY(x) else ysum / wsum
        }
    }
    fun tiltAt(x: Float): Float {
        val dx = 10f
        val ang = atan2(centerY(x + dx) - centerY(x - dx), dx * 2f) * (180f / PI.toFloat())
        return ang.coerceIn(-15f, 15f)
    }
    val headLane = run.laneY
    val density = LocalDensity.current
    fun Float.dp() = with(density) { this@dp.toDp() }
    val barPx = with(density) { (CornerButtonSize + 26.dp).toPx() }
    val cornerPx = with(density) { CornerButtonSize.toPx() }
    val cardWpx = min(g.w * 0.42f, with(density) { 240.dp.toPx() })
    val cardHpx = cardWpx * 0.88f
    val bubblePx = (g.roryHead * 3f * 1.28f).coerceAtMost(min(g.w, g.h) * 0.42f)
    // t69b: 64 tall (a thumb-size target), the same as every other button.
    val gotHpx = with(density) { 64.dp.toPx() }
    val gotWpx = with(density) { 160.dp.toPx() }
    val fishBox = run.fish?.let { f ->
        val cx = g.fishWaitX
        val cy = g.laneY(f.lane.toFloat()) - g.fishW * 0.2f
        val box = maxOf(g.fishW * 1.8f, with(density) { 96.dp.toPx() })
        Titan.Box(cx - box / 2, cy - box / 2, box, box)
    }
    val hy = g.laneY(run.laneY)
    val keepClear = listOf(
        Titan.Box(g.headX - g.headR * 0.3f, hy - g.headR * 1.3f, g.headR * 2.8f, g.headR * 2.4f),
        Titan.Box(g.roryCx - g.roryW / 2f, centerY(g.roryCx) - g.bodyR(g.headX - g.roryCx) * 0.45f - g.roryH, g.roryW, g.roryH),
        Titan.Box(g.bearCx - g.bearW / 2f, centerY(g.bearCx) - g.bodyR(g.headX - g.bearCx) * 0.45f - g.bearH, g.bearW, g.bearH),
    )
    var snakeTop = Float.POSITIVE_INFINITY
    var snakeBot = Float.NEGATIVE_INFINITY
    var sx = -g.w * 0.05f
    while (sx <= g.headX + g.headR * 1.8f) {
        val yy = centerY(sx.coerceAtMost(g.headX))
        val rr = if (sx < g.headX) g.bodyR(g.headX - sx) else g.headR
        snakeTop = min(snakeTop, yy - rr * 1.15f)
        snakeBot = max(snakeBot, yy + rr * 1.35f)
        sx += 14f
    }
    val snakeBox = Titan.Box(0f, snakeTop, g.headX + g.headR * 2.4f, (snakeBot - snakeTop).coerceAtLeast(1f))
    val hud = Titan.hud(
        g.w, g.h, barPx, cornerPx, cardWpx, cardHpx, bubblePx, gotWpx, gotHpx,
        g.roryCx + g.roryW * 0.55f, hy, g.headR, fishBox, keepClear, snakeBox,
        edgeMargin = with(density) { com.zeronolidge.speechapp.ui.layout.LocalKidLayout.current.edge.dp.toPx() },
    )

    Box(
        Modifier.fillMaxSize().pointerInput(Unit) {
            detectTapGestures { o ->
                if (run.phase == TitanRun.Phase.CARD) {
                    if (run.canTryWord()) tryWord()
                    else happyWiggleAt = frame
                } else {
                    val l = g.laneAt(o.y)
                    if (run.tapLane(l)) { onLane(l); println("TITAN lane=$l") }
                }
            }
        },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            if (frame < 0) return@Canvas
            // Rain and fireflies keep off the word card, the close-up and Rory.
            val keepOut = buildList {
                add(keepClear[1])
                if (run.cardWord != null) { add(hud.card); add(hud.closeup) }
            }
            // The ambient animals fade out near Rory, Bear, the snake, the cards, the corner buttons and "Got it".
            val avoid = buildList {
                addAll(keepClear); add(snakeBox)
                add(Titan.Box(0f, 0f, barPx, barPx)); add(Titan.Box(g.w - barPx, 0f, barPx, barPx))
                // "Got it" only shows with a word card up.
                if (run.cardWord != null) { add(hud.card); add(hud.closeup); add(hud.gotIt) }
            }
            titanSwamp(g, run.dist, t, scenery, keepOut, avoid, calm = still)
            fun drawItem(it: Titan.Item) {
                val ahead = it.at - run.dist
                val x = if (it.kind == Titan.Kind.FISH && (run.fish?.id == it.id || it.id in run.caught)) g.fishWaitX else g.xAt(ahead)
                if (x < -g.band || x > g.w + g.band) return
                val y = g.laneY(it.lane.toFloat())
                when (it.kind) {
                    Titan.Kind.LOG, Titan.Kind.LILY, Titan.Kind.VINE, Titan.Kind.ROCK, Titan.Kind.ROOT -> {
                        val sank = run.sunk[it.id]
                        val k = sank?.let { s -> (s / 900f).coerceIn(0f, 1f) } ?: 0f
                        if (k >= 1f) return
                        val c = Offset(x + k * g.band * 0.3f, y + k * g.band * 0.22f)
                        val hit = (run.bonks[it.id] ?: 0) > 0
                        drawContext.canvas.save()
                        when (it.kind) {
                            Titan.Kind.LOG -> titanLog(c, g, t, if (hit) 7f else 0f)
                            Titan.Kind.LILY -> titanLily(c, g, t)
                            Titan.Kind.ROCK -> titanRocks(c, g, t, if (hit) 6f else 0f)
                            Titan.Kind.ROOT -> titanRoot(c, it.lane, g, if (hit) 6f else 0f)
                            else -> titanVine(c, g, t, if (hit) 1f else 0f)
                        }
                        drawContext.canvas.restore()
                        if (k > 0f) drawRect(com.zeronolidge.speechapp.ui.art.TitanWater.color.copy(alpha = k), Offset(c.x - g.band * 0.5f, c.y - g.band * 0.9f), androidx.compose.ui.geometry.Size(g.band, g.band))
                    }
                    Titan.Kind.FISH -> {
                        val c = run.caught[it.id]
                        val word = Titan.words.getOrNull(it.word)?.text
                        if (c == null) titanFish(Offset(x, y), g, t, 0f, word)
                        else if (c < Titan.FISH_ARRIVE_MS + 250L) {
                            val dest = Offset(hud.card.x + hud.card.w * 0.5f, hud.card.y + hud.card.h * 0.5f)
                            val swim = if (c <= Titan.FISH_WIGGLE_MS) 0f
                            else ((c - Titan.FISH_WIGGLE_MS).toFloat() / Titan.FISH_SWIM_MS).coerceIn(0f, 1f)
                            val pos = Offset(
                                g.fishWaitX + swim * (dest.x - g.fishWaitX),
                                y + swim * (dest.y - y),
                            )
                            val tapWiggle = if (c < Titan.FISH_WIGGLE_MS + 80L) sin(c / 28f) * 22f else 0f
                            val happy = if (now - happyWiggleAt in 0L..280L) sin((now - happyWiggleAt) / 35f) * 10f else 0f
                            rotate(tapWiggle + happy, pos) {
                                titanFish(pos, g, t, sin(min(1f, swim * 2f) * PI.toFloat()) * 0.6f, word)
                            }
                            if (c < 320L) {
                                val k = 1f - c / 320f
                                for (i in 0..6) {
                                    val a = i * 0.9f - 0.4f
                                    drawCircle(
                                        Color.White.copy(alpha = 0.9f * k),
                                        7f + i * 1.6f,
                                        Offset(pos.x + cos(a) * (22f + c * 0.12f), pos.y - 18f - sin(a) * 16f - c * 0.05f),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            val (far, near) = run.items.partition { it.lane <= headLane.roundToInt() }
            far.forEach { drawItem(it) }
            titanBurst(g, centerY, burstK, t)
            titanSnake(g, centerY, wobble, t)
            near.forEach { drawItem(it) }
        }
        // Rory and Bear, seated on the snake's back just behind its head (their seats follow it).
        val roryBottom = { centerY(g.roryCx) - g.bodyR(g.headX - g.roryCx) * 0.45f }
        val bearBottom = { centerY(g.bearCx) - g.bodyR(g.headX - g.bearCx) * 0.45f }
        val giggling = now - giggleAt < 1400
        Critter(
            Species.BEAR,
            Modifier.size(g.bearW.dp(), g.bearH.dp()).offset { IntOffset((g.bearCx - g.bearW / 2).roundToInt(), (bearBottom() - g.bearH).roundToInt()) }
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0.5f, 1f)
                    rotationZ = (tiltAt(g.bearCx) + (if (giggling && !still) sin(now / 70f) * 4f else 0f)).coerceIn(-15f, 15f)
                },
            mood = if (giggling) Mood.CHEER else Mood.HAPPY,
            animate = !still,
        )
        val card = run.cardWord
        val mouth = card?.let { wi ->
            val text = Titan.words[wi].text
            val elapsed = TitanShot.cue?.let { Titan.mouthCueElapsed(text, it) }
                ?: if (cardAt > 0L) now - cardAt else 0L
            Titan.mouthAt(text, elapsed)
        }
        Critter(
            Species.ROBOT,
            Modifier.size(g.roryW.dp(), g.roryH.dp()).offset { IntOffset((g.roryCx - g.roryW / 2).roundToInt(), (roryBottom() - g.roryH).roundToInt()) }
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0.5f, 1f)
                    rotationZ = tiltAt(g.roryCx).coerceIn(-15f, 15f)
                },
            RoryColor,
            mood = if (burstK > 0f) Mood.CHEER else Mood.HAPPY,
            talking = mouth == null,
            mouthShape = mouth,
        )
        // Riders are drawn after the whole snake, so Bear and Rory stay on top (their faces never covered).
        if (giggling) {
            PaperChip(
                "hee hee!",
                Modifier.offset { IntOffset((g.bearCx - g.bearW).roundToInt().coerceAtLeast(8), (bearBottom() - g.bearH * 1.35f).roundToInt()) },
                fontSize = 16.sp, maxLines = 1,
            )
        }
        // The waiting fish: one tap anywhere on or near it catches it (a big target).
        run.fish?.takeIf { run.phase == TitanRun.Phase.FISH }?.let { f ->
            val cx = g.fishWaitX
            val cy = g.laneY(f.lane.toFloat()) - g.fishW * 0.2f
            val box = maxOf(g.fishW * 1.8f, with(density) { 96.dp.toPx() })
            Box(
                Modifier.offset { IntOffset((cx - box / 2).roundToInt(), (cy - box / 2).roundToInt()) }.size(box.dp())
                    .pointerInput(f.id) { detectTapGestures { catchFish() } },
            )
        }
        // The word card, a close-up of Rory's face (about 3x the riding Rory), and the grown-up
        // "got it": placed so none of them cover the home or sound buttons, the card stays
        // tappable, and "got it" stays clear of a fish's tap.
        if (card != null || lastWord != null) {
            card?.let { wi ->
                val w = Titan.words[wi]
                val c = hud.card
                Box(
                    Modifier.offset { IntOffset(c.x.roundToInt(), c.y.roundToInt()) }.size(c.w.dp(), c.h.dp())
                        .popIn(200 + wi)
                        .paperCard(Color(0xFFFFF8E1), 20.dp)
                        .pointerInput(wi) { detectTapGestures { replayWord() } },
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(Modifier.fillMaxSize().padding(8.dp)) {
                        titanWordPic(w.text, Offset.Zero, size.width, size.height * 0.88f, t)
                    }
                    // Tiny optional letters, never the cue.
                    Text(
                        w.text,
                        Modifier.align(Alignment.BottomCenter).padding(bottom = 6.dp),
                        fontSize = 11.sp, fontWeight = FontWeight.Medium, color = Color(0x993E2723),
                    )
                }
                RoryCloseup(g, mouth, hud.closeup, listening, now, onTap = { replayWord() })
            }
            lastWord?.let { wi ->
                val done = wi in gotIt
                val b = hud.gotIt
                PaperButton(
                    if (done) Color(0xFFDCDCDC) else Color(0xFFFFF3E0),
                    Modifier.offset { IntOffset(b.x.roundToInt(), b.y.roundToInt()) }.size(b.w.dp(), b.h.dp()).heightIn(min = 64.dp),
                    corner = 14.dp,
                    enabled = !done,
                    onClick = {
                        gotIt += wi
                        val w = Titan.words[wi]
                        p.skillTry(w.node, right = true)
                        println("TITAN gotit word=${w.text} node=${w.node} level=${w.level}")
                    },
                ) {
                    Text(
                        if (done) "Got it ✓" else "Got it",
                        Modifier.padding(horizontal = 10.dp),
                        fontSize = 18.sp, fontWeight = FontWeight.Bold,
                        color = if (done) Color(0xFF757575) else Color(0xFF5D4037),
                        maxLines = 1, softWrap = false, overflow = TextOverflow.Clip,
                    )
                }
            }
        }
    }
}

/** The river held still (Rory and Bear on the snake in [lane]) under a fact or a question. */
@Composable
private fun RiverPaused(g: TitanGeom, lane: Int, scenery: TitanScenery, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    fun Float.dp() = with(density) { this@dp.toDp() }
    val centerY: (Float) -> Float = { x -> g.laneY(lane.toFloat()) + sin(x / g.w * 2f * PI.toFloat() * 1.3f) * g.r * 0.22f * (((g.headX - x) / (g.w * 0.25f)).coerceIn(0f, 1f)) }
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            val roryBox = Titan.Box(g.roryCx - g.roryW / 2f, centerY(g.roryCx) - g.bodyR(g.headX - g.roryCx) * 0.45f - g.roryH, g.roryW, g.roryH)
            // Paused: the fact or question card covers the middle, so keep rain/fireflies off it.
            val card = Titan.Box(g.w * 0.12f, g.h * 0.08f, g.w * 0.76f, g.h * 0.84f)
            val bearBox = Titan.Box(g.bearCx - g.bearW / 2f, centerY(g.bearCx) - g.bodyR(g.headX - g.bearCx) * 0.45f - g.bearH, g.bearW, g.bearH)
            val bar = g.band * 0.3f
            titanSwamp(g, 0f, 0f, scenery, listOf(roryBox, card), listOf(roryBox, bearBox, card, Titan.Box(0f, 0f, bar, bar), Titan.Box(g.w - bar, 0f, bar, bar)), calm = true)
            titanSnake(g, centerY, 0f, 0f)
        }
        Critter(Species.BEAR, Modifier.size(g.bearW.dp(), g.bearH.dp()).offset { IntOffset((g.bearCx - g.bearW / 2).roundToInt(), (centerY(g.bearCx) - g.bodyR(g.headX - g.bearCx) * 0.45f - g.bearH).roundToInt()) })
        Critter(Species.ROBOT, Modifier.size(g.roryW.dp(), g.roryH.dp()).offset { IntOffset((g.roryCx - g.roryW / 2).roundToInt(), (centerY(g.roryCx) - g.bodyR(g.headX - g.roryCx) * 0.45f - g.roryH).roundToInt()) }, RoryColor, talking = true)
        content()
    }
}

/** The fact's picture card (test67: its paper picture and the line), away from the snake. */
@Composable
private fun FactChip(g: TitanGeom, f: Titan.Fact, lane: Int) {
    val density = LocalDensity.current
    val bar = with(density) { (CornerButtonSize + 16.dp).toPx() }
    val picH = with(density) { (minOf(g.h * 0.34f, g.w * 0.3f)).toDp() }
    val cardH = with(density) { picH.toPx() } + with(density) { 70.dp.toPx() }
    // In the top two lanes when the snake is low, else in the bottom two.
    val y = if (lane == 0) (g.h - cardH - g.h * 0.04f).coerceAtLeast(bar) else bar
    Box(Modifier.fillMaxWidth().offset { IntOffset(0, y.roundToInt()) }, contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier.popIn(f).paperCard(Color(0xFFFFF8E1), 22.dp).padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Canvas(Modifier.size(picH * 1.44f, picH)) {
                TitanPics.get(f.chip)?.let { drawPicFit(it, Offset.Zero, size.width, size.height) }
            }
            Text(f.line, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF3E2723), textAlign = TextAlign.Center, maxLines = 2)
        }
    }
}

/** A two-picture question. A first miss: that card wiggles and folds, "Try again!". */
@Composable
private fun TitanQuestion(flow: TitanFlow, q: TitanFlow.Step.Question, shot: Moment?, onAnswered: (Boolean) -> Unit) {
    val app = LocalApp.current
    val f = Titan.facts[q.fact]
    var missed by remember(q) { mutableStateOf(false) }
    var wrongWiggle by remember(q) { mutableIntStateOf(0) }
    var done by remember(q) { mutableStateOf(false) }
    LaunchedEffect(q) {
        app.rememberInstruction(f.ask)
        if (shot == null) {
            app.instruct(f.ask)
            if (q.retry) app.speaker.say(f.ask)
        }
    }
    val leftRight = flow.rightOnLeft(q.fact, q.retry)
    val choices = if (leftRight) listOf(f.right to true, f.wrong to false) else listOf(f.wrong to false, f.right to true)
    BoxWithConstraints(Modifier.fillMaxSize().drawBehind { drawRect(Color(0x33000000)) }, contentAlignment = Alignment.Center) {
        val cardSide = min(maxWidth.value * 0.4f, min(maxHeight.value * 0.32f, 260f)).dp
        Column(
            Modifier.padding(top = CornerButtonSize).paperCard(Color(0xFFFFF8E1), 28.dp).padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(f.ask, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center, color = Color(0xFF3E2723), modifier = Modifier.width(cardSide * 2 + 20.dp))
            Spacer(Modifier.height(10.dp))
            Box(Modifier.height(40.dp), contentAlignment = Alignment.Center) {
                if (missed && !done) PaperChip("🙂 Try again!", Modifier.popIn(100 + q.fact), fontSize = 20.sp, maxLines = 1)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                choices.forEach { (pic, right) ->
                    AnswerCard(
                        Modifier.size(cardSide),
                        faded = !right && missed,
                        glow = right && done,
                        wiggle = if (!right) wrongWiggle else 0,
                        onClick = {
                            if (done) return@AnswerCard
                            if (right) {
                                done = true
                                app.stopAll()
                                app.confetti()
                                val line = if (missed) f.reveal else Titan.RIGHT_LINE
                                println("TITAN answer fact=${q.fact} retry=${q.retry} missed=$missed")
                                app.speaker.say(line) { onAnswered(missed) }
                            } else if (!missed) {
                                missed = true
                                wrongWiggle++
                                app.stopAll()
                                app.speaker.say(Titan.TRY_AGAIN)
                            }
                        },
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Canvas(Modifier.size(cardSide * 0.86f, cardSide * 0.62f)) {
                                TitanPics.get(pic.pic)?.let { drawPicFit(it, Offset.Zero, size.width, size.height) }
                            }
                            Text(pic.label, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF3E2723), textAlign = TextAlign.Center, maxLines = 2)
                        }
                    }
                }
            }
        }
    }
}


/** A paper close-up of Rory's face, about 3× the riding Rory, so the mouth shape is easy to read.
 * A tap replays the word. On "Your turn!" he leans in with a listening glow. His eyes stay the
 * usual round cyan, with no blush. */
@Composable
private fun RoryCloseup(g: TitanGeom, mouth: String?, box: Titan.Box, listening: Boolean = false, now: Long = 0L, onTap: () -> Unit = {}) {
    val density = LocalDensity.current
    fun Float.dp() = with(density) { this@dp.toDp() }
    val size = box.w
    // The baked puppet is 100×155 (art plus ground), the head about 56 of those 100 wide, its
    // centre near (50, 76) in that space: scale so the head is ~3× the riding face, and shift
    // it into the middle of the bubble, clipping the body off.
    val critterW = size * 0.78f / 0.56f
    val critterH = critterW * 1.4f
    val headCx = critterW / 2f
    val headCy = 76f * critterW / 100f
    val shiftX = with(density) { (size / 2f - headCx).toDp() }
    val shiftY = with(density) { (size / 2f - headCy).toDp() }
    Box(
        Modifier.offset { IntOffset(box.x.roundToInt(), box.y.roundToInt()) }.size(size.dp())
            .popIn(31)
            .paperCard(Color(0xFFFFF8E1), circle = true)
            .clip(CircleShape)
            .pointerInput(Unit) { detectTapGestures { onTap() } },
    ) {
        if (listening) {
            Canvas(Modifier.fillMaxSize()) {
                val pulse = 0.45f + 0.25f * (0.5f + 0.5f * sin((now % 1000L) / 1000f * 2f * PI.toFloat()))
                drawCircle(Color(0xFFFFE082).copy(alpha = pulse), size * 0.52f, center)
            }
        }
        // unbounded: the parent bubble is smaller than the 3× puppet, and must not shrink it.
        Box(Modifier.matchParentSize().wrapContentSize(unbounded = true, align = Alignment.TopStart)) {
            Critter(
                Species.ROBOT,
                Modifier.size(critterW.dp(), critterH.dp()).offset(x = shiftX, y = shiftY),
                RoryColor,
                talking = false,
                animate = listening,
                mood = if (listening) Mood.LISTEN else Mood.HAPPY,
                mouthShape = if (listening) null else mouth,
            )
        }
    }
}

/**
 * "How long was I?": the titanoboa laid out straight on the bank, Rory and Bear standing
 * beside it, and a tap on the school bus drives it in beside the snake -- the same length.
 */
@Composable
private fun HowLongScene(g: TitanGeom, auto: Boolean, done: Boolean, onDone: () -> Unit) {
    val app = LocalApp.current
    val density = LocalDensity.current
    fun Float.dp() = with(density) { this@dp.toDp() }
    val slide = remember { Animatable(if (done) 1f else 0f) }
    var tapped by remember { mutableStateOf(done) }
    LaunchedEffect(Unit) {
        app.rememberInstruction(Titan.HOW_LONG_ASK)
        if (!auto && !done) app.instruct(Titan.HOW_LONG_ASK)
        if (auto && !tapped) { tapped = true; slide.snapTo(1f) }
    }
    LaunchedEffect(tapped) {
        if (!tapped || done) return@LaunchedEffect
        if (!auto) slide.animateTo(1f, tween(1100))
        app.rememberInstruction(Titan.HOW_LONG_LINE)
        if (auto) onDone() else app.instruct(Titan.HOW_LONG_LINE) { onDone() }
    }
    val len = min(g.w * 0.74f, g.h * 0.9f)
    // A little left of the middle: the bottom right corner is the ▶'s.
    val left = (g.w - len) * 0.35f
    val snakeY = g.h * 0.42f
    val busGround = snakeY + len * 0.08f + len * 0.25f + len * 0.06f
    val busLeft = left + (1f - slide.value) * (g.w - left - len * 0.3f)
    val roryH = min(g.u * 0.5f, len * 0.3f)
    val bearH = roryH * 0.74f
    val standY = snakeY - len * 0.05f
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Color(0xFFCDEBF3))
            drawRect(Color(0xFF9CCC65), Offset(0f, g.h * 0.24f), androidx.compose.ui.geometry.Size(g.w, g.h))
            drawRect(Color(0xFF5EB3C9), Offset(0f, g.h * 0.24f), androidx.compose.ui.geometry.Size(g.w, g.h * 0.05f))
            titanLaidOut(left, snakeY, len)
            titanBus(busLeft, busGround, len)
            if (slide.value >= 0.99f) {
                // The measuring line: tail tip to snout, the same as the bus.
                val y = snakeY + len * 0.06f
                drawLine(Color(0xFF5D4037), Offset(left, y), Offset(left + len, y), 4f)
                drawLine(Color(0xFF5D4037), Offset(left, y - 10f), Offset(left, y + 10f), 4f)
                drawLine(Color(0xFF5D4037), Offset(left + len, y - 10f), Offset(left + len, y + 10f), 4f)
                drawLine(Color(0x885D4037), Offset(left, y), Offset(left, busGround), 2f)
                drawLine(Color(0x885D4037), Offset(left + len, y), Offset(left + len, busGround), 2f)
            }
        }
        Row(
            Modifier.offset { IntOffset((left + len * 0.02f).roundToInt(), (standY - roryH).roundToInt()) }.height(roryH.dp()),
            verticalAlignment = Alignment.Bottom,
        ) {
            Critter(Species.ROBOT, Modifier.size((roryH / 1.4f).dp(), roryH.dp()), RoryColor, mood = if (done) Mood.CHEER else Mood.HAPPY, talking = true)
            Critter(Species.BEAR, Modifier.size((bearH / 1.4f).dp(), bearH.dp()), mood = if (done) Mood.CHEER else Mood.HAPPY)
        }
        if (slide.value >= 0.99f) {
            Box(Modifier.width((len).dp()).offset { IntOffset(left.roundToInt(), (busGround + 12f).roundToInt()) }, contentAlignment = Alignment.TopCenter) {
                PaperChip("🐍 = 🚌  about 40 feet", Modifier.popIn(Titan.HOW_LONG_LINE.length), fontSize = 20.sp, maxLines = 1)
            }
        }
        if (!tapped) {
            val busH = len * 0.3f
            Box(
                Modifier.offset { IntOffset(busLeft.roundToInt(), (busGround - busH).roundToInt()) }
                    .size((g.w - busLeft).dp(), busH.dp())
                    .pointerInput(Unit) { detectTapGestures { tapped = true; app.sfx.pop() } },
            )
        }
    }
}
