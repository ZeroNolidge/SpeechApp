package com.zeronolidge.speechapp.ui.challenge

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zeronolidge.speechapp.logic.PathScenery
import com.zeronolidge.speechapp.logic.Cell
import com.zeronolidge.speechapp.logic.Challenge
import com.zeronolidge.speechapp.logic.Cmd
import com.zeronolidge.speechapp.logic.Dir
import com.zeronolidge.speechapp.logic.RobotSim
import com.zeronolidge.speechapp.logic.RobotState
import com.zeronolidge.speechapp.logic.RoryGames
import com.zeronolidge.speechapp.logic.StepResult
import com.zeronolidge.speechapp.ui.art.Critter
import com.zeronolidge.speechapp.logic.Species
import com.zeronolidge.speechapp.ui.art.paperCircle
import com.zeronolidge.speechapp.ui.art.paperOval
import com.zeronolidge.speechapp.ui.art.paperPath
import com.zeronolidge.speechapp.ui.art.paperRoundRect
import com.zeronolidge.speechapp.ui.components.LocalApp
import com.zeronolidge.speechapp.ui.components.PaperArrowButton
import com.zeronolidge.speechapp.ui.components.PaperButton
import com.zeronolidge.speechapp.ui.components.TryAgainSlot
import com.zeronolidge.speechapp.ui.theme.Kid
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Test hook (#test=...&robot=...): a plan already laid out, footprints and all, for screenshots. */
object RoryGameShot { var plan: List<Cmd> = emptyList(); var steps = 0 }

private const val PLAN_MAX = 10
private val Cream = Color(0xFFFFF6E3)
private val RoryTan = Color(0xFFFFCC80)

/**
 * test67: Rory's Path (screen arrows: garden stepping stones, Rory hops) and Rory's Car (turns:
 * a red toy car in a sandy town). The same gentle try-again / clue / show-the-way pattern as
 * before. Path says "Up!" "Down!" "Left!" "Right!"; Car says only "Go!" and "Turn!".
 */
@Composable
internal fun RoryGameView(c: Challenge.Robot, area: String, mapTick: Int, miss: () -> Unit, done: (revealed: Boolean) -> Unit) {
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    val level = c.level
    val car = level.relative
    val buttons = c.buttons
    val start = RobotState(level.start, level.startFacing)
    val program = remember(c) { mutableStateListOf<Cmd>() }
    var robot by remember(c) { mutableStateOf(start) }
    var runningStep by remember(c) { mutableIntStateOf(-1) }
    var bumpAt by remember(c) { mutableStateOf<Cell?>(null) }
    var won by remember(c) { mutableStateOf(false) }
    var hint by remember(c) { mutableStateOf<Cmd?>(null) }
    var failures by remember(c) { mutableIntStateOf(0) }
    var autoGo by remember(c) { mutableStateOf(false) }
    var shownWay by remember(c) { mutableStateOf(false) }
    // Path: a footprint (in its button's colour) on every stone Rory hopped off.
    val prints = remember(c) { mutableStateListOf<Pair<Cell, Cmd>>() }
    var job by remember { mutableStateOf<Job?>(null) }
    val running = runningStep >= 0
    val wobble = remember { Animatable(0f) }
    // Where Rory is drawn (cells), the hop's lift (0..1), and the car's heading (degrees, never wrapped).
    val px = remember(c) { Animatable(level.start.col.toFloat()) }
    val py = remember(c) { Animatable(level.start.row.toFloat()) }
    val hop = remember(c) { Animatable(0f) }
    val heading = remember(c) { Animatable(level.startFacing.degrees) }

    LaunchedEffect(c) {
        // Screenshot hook: lay out a plan and walk it instantly.
        if (RoryGameShot.plan.isNotEmpty()) {
            program.addAll(RoryGameShot.plan)
            var s = start
            var deg = level.startFacing.degrees
            for (cmd in RoryGameShot.plan.take(RoryGameShot.steps)) {
                when (val r = RobotSim.step(level, s, cmd)) {
                    is StepResult.Moved -> { if (!car) prints += s.pos to cmd; s = r.state }
                    is StepResult.Turned -> { deg += if (cmd == Cmd.TURN_RIGHT) 90f else -90f; s = r.state }
                    is StepResult.Bumped -> break
                }
            }
            robot = s
            px.snapTo(s.pos.col.toFloat()); py.snapTo(s.pos.row.toFloat()); heading.snapTo(deg)
        }
    }
    DisposableEffect(c) { onDispose { job?.cancel() } }

    LaunchedEffect(c, mapTick) {
        if (mapTick == 0) return@LaunchedEffect
        val end = RobotSim.stateAfter(level, program) ?: return@LaunchedEffect
        val next = RobotSim.solve(level, end, buttons)?.firstOrNull() ?: return@LaunchedEffect
        hint = next
        app.speaker.say(RoryGames.line(next))
    }

    suspend fun snapHome() {
        robot = start
        prints.clear()
        px.snapTo(level.start.col.toFloat()); py.snapTo(level.start.row.toFloat()); hop.snapTo(0f)
        heading.snapTo(level.startFacing.degrees)
        runningStep = -1
        bumpAt = null
    }

    fun afterFailure() {
        scope.launch {
            snapHome()
            when (failures) {
                1 -> app.speaker.say("Try again!")
                2 -> {
                    program.clear()
                    hint = RobotSim.solve(level, start, buttons)?.firstOrNull()
                    hint?.let { app.speaker.say(RoryGames.line(it)) }
                }
                else -> {
                    program.clear()
                    RobotSim.solve(level, start, buttons)?.let { program.addAll(it.take(PLAN_MAX)) }
                    shownWay = true
                    autoGo = true
                }
            }
        }
    }

    fun go() {
        if (program.isEmpty()) {
            hint = buttons.firstOrNull { RobotSim.solve(level, start, buttons)?.firstOrNull() == it }
            return
        }
        hint = null
        job?.cancel()
        job = scope.launch {
            snapHome()
            var state = start
            for ((i, cmd) in program.toList().withIndex()) {
                runningStep = i
                app.speaker.say(RoryGames.line(cmd))
                delay(350)
                when (val r = RobotSim.step(level, state, cmd)) {
                    is StepResult.Moved -> {
                        if (!car) prints += state.pos to cmd
                        val to = r.state.pos
                        launch { px.animateTo(to.col.toFloat(), tween(if (car) 520 else 420, easing = FastOutSlowInEasing)) }
                        launch { py.animateTo(to.row.toFloat(), tween(if (car) 520 else 420, easing = FastOutSlowInEasing)) }
                        if (!car) {
                            hop.animateTo(1f, tween(210)); hop.animateTo(0f, tween(210))
                        } else delay(520)
                        state = r.state
                    }
                    is StepResult.Turned -> {
                        app.sfx.squeak()
                        heading.animateTo(heading.value + if (cmd == Cmd.TURN_RIGHT) 90f else -90f, tween(500, easing = LinearEasing))
                        state = r.state
                    }
                    is StepResult.Bumped -> {
                        bumpAt = r.into
                        miss()
                        failures++
                        if (!car) { hop.animateTo(0.5f, tween(150)); hop.animateTo(0f, tween(150)) }
                        repeat(3) {
                            wobble.animateTo(8f, tween(60))
                            wobble.animateTo(-8f, tween(60))
                        }
                        wobble.animateTo(0f, tween(60))
                        delay(1200)
                        afterFailure()
                        return@launch
                    }
                }
                robot = state
                delay(250)
            }
            runningStep = -1
            if (state.pos == level.goal) {
                won = true
                if (shownWay) {
                    delay(900)
                    done(true)
                } else {
                    app.reward(area, "You made a plan!", onDone = { done(false) })
                }
            } else {
                miss()
                failures++
                delay(1500)
                afterFailure()
            }
        }
    }

    LaunchedEffect(autoGo) {
        if (autoGo) {
            delay(1800)
            autoGo = false
            go()
        }
    }

    // The screenshot hook "&rung=N" still opens that ladder rung directly.
    if (c.odd && !car) {
        OddOneOutView(area, miss, done)
        return
    }
    if (c.signs && !car) {
        SignsView(area, miss, done)
        return
    }
    if ((c.flower || FlowerPathShot.rung != null) && !car) {
        val addVase = LocalFlowerVaseAdd.current
        FlowerPathView(area, miss, addVase, done)
        return
    }
    if ((c.ladder || PathLadderShot.rung != null) && !car) {
        PathLadderView(area, miss, done)
        return
    }

    val enabled = !running && !won
    fun tap(cmd: Cmd) {
        hint = null
        if (program.size < PLAN_MAX) {
            program.add(cmd)
            app.speaker.say(RoryGames.line(cmd))
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val phone = maxWidth < 600.dp
        val screenH = maxHeight
        val board: @Composable (Modifier) -> Unit = { m ->
            BoxWithConstraints(m, contentAlignment = Alignment.Center) {
                val cell: Dp = minOf(maxWidth / level.cols, maxHeight / level.rows)
                Box(Modifier.offset(x = wobble.value.dp)) {
                    if (car) CarBoardView(c, cell, bumpAt, won, px.value, py.value, heading.value)
                    else PathBoardView(c, cell, bumpAt, won, prints, px.value, py.value, hop.value)
                }
            }
        }
        if (phone) {
            // Car buttons share the row with undo/GO (88dp), so they shrink to fit two or three.
            val btn = if (car) minOf((maxWidth - 96.dp - 8.dp * (buttons.size - 1)) / buttons.size, 104.dp) else minOf(maxWidth / 5f, 76.dp)
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                board(Modifier.fillMaxWidth().weight(1f))
                PlanStrip(program, runningStep, car, Modifier.fillMaxWidth(), slot = 34.dp)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    if (car) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            buttons.forEach { cmd -> GameButton(cmd, btn, hint == cmd, enabled) { tap(cmd) } }
                        }
                    } else {
                        ArrowCross(btn, hint, enabled) { tap(it) }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        UndoButton(52.dp, enabled && program.isNotEmpty()) { program.removeAt(program.lastIndex) }
                        PaperArrowButton(Kid.good, size = 80.dp, arrowColor = Color.White, enabled = enabled) { go() }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        } else {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                board(Modifier.weight(1f).fillMaxHeight())
                // t70e: on a phone on its side the two-row plan strip left too little height for
                // Path's arrow cross, so only the up arrow showed. There the plan is one row of ten
                // and an empty "try again" slot takes no room, so the whole cross fits.
                val compact = !car && screenH < 480.dp
                val tryStage = if (running || won || shownWay) 0 else failures.coerceAtMost(1)
                Box(Modifier.weight(1.1f).fillMaxHeight()) {
                Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)) {
                    if (!compact) TryAgainSlot(tryStage, Modifier.fillMaxWidth())
                    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        // One row of ten: slots shrink so the strip fits the panel's width.
                        val slot = if (compact) minOf(40.dp, maxWidth / 13.4f) else if (screenH < 480.dp) 46.dp else 64.dp
                        PlanStrip(program, runningStep, car, Modifier.fillMaxWidth(), slot = slot, rows = if (compact) 1 else 2)
                    }
                    Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        if (car) {
                            val b = if (screenH < 480.dp) 88.dp else if (buttons.size == 3) 120.dp else 136.dp
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                buttons.forEach { cmd -> GameButton(cmd, b, hint == cmd, enabled) { tap(cmd) } }
                            }
                        } else if (compact) {
                            // Shrink the cross (never under 64 dp a button) so all four arrows fit the height left.
                            BoxWithConstraints {
                                val fit = (maxHeight - 8.dp) / 3f
                                ArrowCross(minOf(88.dp, fit).coerceAtLeast(64.dp), hint, enabled) { tap(it) }
                            }
                        } else {
                            ArrowCross(88.dp, hint, enabled) { tap(it) }
                        }
                        // t70: on a short screen (a phone on its side) undo sits beside Go, so the
                        // bigger undo button stays fully on screen.
                        val undoGo: @Composable () -> Unit = {
                            UndoButton(60.dp, enabled && program.isNotEmpty()) { program.removeAt(program.lastIndex) }
                            PaperArrowButton(Kid.good, size = 96.dp, arrowColor = Color.White, enabled = enabled) { go() }
                        }
                        if (screenH < 480.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { undoGo() }
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) { undoGo() }
                        }
                    }
                }
                // The "try again" chip floats over the top of the one-row plan, so it never pushes the pad down.
                if (compact && tryStage > 0) TryAgainSlot(tryStage, Modifier.align(Alignment.TopCenter).fillMaxWidth())
                }
            }
        }
    }
}

// ---------------------------------------------------------------- buttons and icons

/** Path's four arrows in a cross: up blue (top), left orange, right pink, down purple (bottom). */
@Composable
private fun ArrowCross(btn: Dp, hint: Cmd?, enabled: Boolean, onTap: (Cmd) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        GameButton(Cmd.UP, btn, hint == Cmd.UP, enabled) { onTap(Cmd.UP) }
        Row(horizontalArrangement = Arrangement.spacedBy(btn * 0.75f)) {
            GameButton(Cmd.LEFT, btn, hint == Cmd.LEFT, enabled) { onTap(Cmd.LEFT) }
            GameButton(Cmd.RIGHT, btn, hint == Cmd.RIGHT, enabled) { onTap(Cmd.RIGHT) }
        }
        GameButton(Cmd.DOWN, btn, hint == Cmd.DOWN, enabled) { onTap(Cmd.DOWN) }
    }
}

@Composable
private fun GameButton(cmd: Cmd, size: Dp, glow: Boolean, enabled: Boolean, onClick: () -> Unit) {
    PaperButton(if (glow) Kid.highlight else Cream, Modifier.size(size), corner = 18.dp, enabled = enabled, onClick = onClick) {
        Canvas(Modifier.fillMaxSize().padding(size * 0.1f)) { drawIcon(RoryGames.icon(cmd), big = true) }
    }
}

@Composable
internal fun UndoButton(size: Dp, enabled: Boolean, onClick: () -> Unit) {
    // t70: at least 64 dp, so the tap target (the whole visible button) is big enough.
    val side = maxOf(size, 64.dp)
    PaperButton(Cream, Modifier.size(side), circle = true, enabled = enabled, onClick = onClick) {
        Canvas(Modifier.fillMaxSize().padding(side * 0.24f)) {
            val w = this.size.width
            val cx = w / 2f
            val cy = w / 2f
            // t70: about 3/4 of a circle, gap at the top, from the upper right (315 deg) clockwise
            // round to the upper left (225 deg). The arrowhead sits on that left end.
            val stroke = w * 0.17f
            val head = stroke * 1.35f
            val r = w / 2f - head - stroke * 0.1f
            val col = Color(0xFF5E564E)
            val startA = 315f
            val sweep = 270f
            drawArc(col, startA, sweep, false, Offset(cx - r, cy - r), Size(r * 2, r * 2), style = Stroke(stroke, cap = StrokeCap.Round))
            // The end of the arc, and the tangent there, pointing the way an undo arrow goes.
            val endA = ((startA + sweep) * PI / 180).toFloat()
            val e = Offset(cx + r * cos(endA), cy + r * sin(endA))
            // Undo runs the other way: the head points back along the arc's start, down and left.
            val t = Offset(sin(endA), -cos(endA))
            val n = Offset(cos(endA), sin(endA))
            val tip = Path().apply {
                moveTo(e.x + t.x * head * 1.25f, e.y + t.y * head * 1.25f)
                lineTo(e.x + n.x * head - t.x * stroke * 0.15f, e.y + n.y * head - t.y * stroke * 0.15f)
                lineTo(e.x - n.x * head - t.x * stroke * 0.15f, e.y - n.y * head - t.y * stroke * 0.15f)
                close()
            }
            drawPath(tip, col)
        }
    }
}

@Composable
private fun PlanStrip(program: List<Cmd>, runningStep: Int, car: Boolean, modifier: Modifier, slot: Dp, rows: Int = 2) {
    val perRow = 10 / rows
    Box(modifier.wrapContentSize()) {
        Column(
            Modifier
                .androidxShadowCard()
                .padding(slot * 0.25f),
            verticalArrangement = Arrangement.spacedBy(slot * 0.22f),
        ) {
            for (r in 0 until rows) {
                Row(horizontalArrangement = Arrangement.spacedBy(slot * 0.3f)) {
                    for (k in 0 until perRow) {
                        val i = r * perRow + k
                        val cmd = program.getOrNull(i)
                        Canvas(Modifier.size(slot)) {
                            val s = this.size.width
                            if (cmd == null) {
                                drawRoundRect(Color(0xFFF1EEE8), cornerRadius = CornerRadius(s * 0.18f))
                            } else {
                                if (i == runningStep) drawRoundRect(Kid.highlight, Offset(-s * 0.08f, -s * 0.08f), Size(s * 1.16f, s * 1.16f), CornerRadius(s * 0.24f))
                                drawIcon(RoryGames.icon(cmd), big = false)
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun Modifier.androidxShadowCard(): Modifier = this.drawBehind {
    drawRoundRect(Color(0x22000000), Offset(0f, 6f), size, CornerRadius(28f))
    drawRoundRect(Color.White, Offset.Zero, size, CornerRadius(28f))
}

/**
 * One button / plan icon. Path's are coloured squares with a white arrow. Car's are a road square
 * (dashed centre line, a little red car front -- no arrow) and steering wheels with a thick curved
 * arrow round the rim (right orange, left blue).
 */
internal fun DrawScope.drawIcon(icon: RoryGames.Icon, big: Boolean) {
    val s = minOf(size.width, size.height)
    val o = Offset((size.width - s) / 2f, (size.height - s) / 2f)
    fun p(x: Float, y: Float) = Offset(o.x + x * s, o.y + y * s)
    when (icon) {
        RoryGames.Icon.ARROW_UP, RoryGames.Icon.ARROW_DOWN, RoryGames.Icon.ARROW_LEFT, RoryGames.Icon.ARROW_RIGHT -> {
            val cmd = when (icon) {
                RoryGames.Icon.ARROW_UP -> Cmd.UP
                RoryGames.Icon.ARROW_DOWN -> Cmd.DOWN
                RoryGames.Icon.ARROW_LEFT -> Cmd.LEFT
                else -> Cmd.RIGHT
            }
            drawRoundRect(Color(RoryGames.color(cmd)), o, Size(s, s), CornerRadius(s * 0.18f))
            val deg = when (cmd) { Cmd.UP -> 0f; Cmd.RIGHT -> 90f; Cmd.DOWN -> 180f; else -> 270f }
            rotate(deg, p(0.5f, 0.5f)) { drawArrow(p(0.5f, 0.5f), s * 0.62f, Color.White) }
        }
        RoryGames.Icon.ROAD_GO -> {
            val w = if (big) 0.62f else 0.8f
            val tl = p((1 - w) / 2f, 0.04f)
            val sz = Size(s * w, s * 0.92f)
            drawRoundRect(Color(0xFF4A4F57), tl + Offset(0f, s * 0.03f), sz, CornerRadius(s * 0.12f))
            drawRoundRect(Color(0xFF6B717A), tl, sz, CornerRadius(s * 0.12f))
            drawLine(
                Color(0xFFFFF3C4), p(0.5f, 0.1f), p(0.5f, 0.56f), s * 0.05f,
                cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(s * 0.09f, s * 0.08f)),
            )
            // The little red car front, nosing up the road.
            val cw = s * w * 0.72f
            val cx = o.x + s / 2f
            val top = o.y + s * 0.6f
            drawRoundRect(Color(0xFF8E1F1A), Offset(cx - cw / 2f, top + s * 0.02f), Size(cw, s * 0.3f), CornerRadius(s * 0.08f))
            drawRoundRect(Color(0xFFE53935), Offset(cx - cw / 2f, top), Size(cw, s * 0.28f), CornerRadius(s * 0.08f))
            drawRoundRect(Color(0xFFBFE6F5), Offset(cx - cw * 0.32f, top + s * 0.04f), Size(cw * 0.64f, s * 0.09f), CornerRadius(s * 0.03f))
            drawCircle(Color(0xFFFFE27A), s * 0.045f, Offset(cx - cw * 0.3f, top + s * 0.2f))
            drawCircle(Color(0xFFFFE27A), s * 0.045f, Offset(cx + cw * 0.3f, top + s * 0.2f))
        }
        RoryGames.Icon.WHEEL_RIGHT, RoryGames.Icon.WHEEL_LEFT -> {
            val right = icon == RoryGames.Icon.WHEEL_RIGHT
            val col = Color(RoryGames.color(if (right) Cmd.TURN_RIGHT else Cmd.TURN_LEFT))
            val dark = Color(((col.red * 0.7f) * 255).toInt(), ((col.green * 0.7f) * 255).toInt(), ((col.blue * 0.7f) * 255).toInt())
            val c = p(0.5f, 0.5f)
            val r = s * 0.36f
            val rim = s * (if (big) 0.12f else 0.14f)
            // Spokes and hub.
            drawLine(col, Offset(c.x - r, c.y), Offset(c.x + r, c.y), rim * 0.8f)
            drawLine(col, c, Offset(c.x, c.y + r), rim * 0.8f)
            drawCircle(dark, s * 0.1f, c)
            drawCircle(col, s * 0.075f, c)
            // The rim is the curved arrow: most of a circle, ending in a fat arrowhead.
            // The arrowhead sits at the top, pointing the way the wheel turns.
            val sweep = 280f
            val startA = if (right) -320f else 140f
            val arcTl = Offset(c.x - r, c.y - r)
            drawArc(col, startA, if (right) sweep else -sweep, false, arcTl, Size(r * 2, r * 2), style = Stroke(rim, cap = StrokeCap.Butt))
            val endA = ((startA + if (right) sweep else -sweep) * PI / 180).toFloat()
            val e = Offset(c.x + r * cos(endA), c.y + r * sin(endA))
            // Tangent direction at the end of the arc.
            val t = if (right) Offset(-sin(endA), cos(endA)) else Offset(sin(endA), -cos(endA))
            val n = Offset(cos(endA), sin(endA))
            val head = rim * 1.7f
            val tri = Path().apply {
                moveTo(e.x + t.x * head * 1.1f, e.y + t.y * head * 1.1f)
                lineTo(e.x + n.x * head, e.y + n.y * head)
                lineTo(e.x - n.x * head, e.y - n.y * head)
                close()
            }
            drawPath(tri, col)
        }
    }
}

/** A fat white arrow pointing up, centred on [c], [len] tall. */
private fun DrawScope.drawArrow(c: Offset, len: Float, color: Color) {
    val h = len
    val path = Path().apply {
        moveTo(c.x, c.y - h / 2f)
        lineTo(c.x + h * 0.42f, c.y - h * 0.02f)
        lineTo(c.x + h * 0.17f, c.y - h * 0.02f)
        lineTo(c.x + h * 0.17f, c.y + h / 2f)
        lineTo(c.x - h * 0.17f, c.y + h / 2f)
        lineTo(c.x - h * 0.17f, c.y - h * 0.02f)
        lineTo(c.x - h * 0.42f, c.y - h * 0.02f)
        close()
    }
    drawPath(path, color)
}

// ---------------------------------------------------------------- boards

private fun hash(r: Int, c: Int, k: Int = 0) = ((r * 73856093) xor (c * 19349663) xor (k * 83492791)).let { if (it < 0) -it else it }

@Composable
private fun PathBoardView(c: Challenge.Robot, cell: Dp, bumpAt: Cell?, won: Boolean, prints: List<Pair<Cell, Cmd>>, px: Float, py: Float, hop: Float) {
    val level = c.level
    val scenery = remember(c) { PathScenery.forPath(level, c.pale) }
    Box(Modifier.size(cell * level.cols, cell * level.rows)) {
        Canvas(Modifier.fillMaxSize()) {
            val cs = size.width / level.cols
            drawRoundRect(Color.White, Offset(-6f, -6f), Size(size.width + 12f, size.height + 12f), CornerRadius(cs * 0.22f))
            drawRoundRect(Color(0xFF8CCB5E), Offset.Zero, size, CornerRadius(cs * 0.18f))
            // Soft lighter patches, grass ticks and a few flowers (kept inside the garden).
            clipRect(cs * 0.06f, cs * 0.06f, size.width - cs * 0.06f, size.height - cs * 0.06f) {
            for (r in 0 until level.rows) for (col in 0 until level.cols) {
                val h = hash(r, col)
                val ctr = Offset((col + 0.2f + (h % 60) / 100f) * cs, (r + 0.15f + (h / 7 % 70) / 100f) * cs)
                drawOval(Color(0xFF9AD46A), ctr - Offset(cs * 0.35f, cs * 0.2f), Size(cs * 0.7f, cs * 0.4f))
                for (k in 0 until 3) {
                    val g = hash(r, col, k + 1)
                    val gx = (col + (g % 90) / 100f + 0.05f) * cs
                    val gy = (r + (g / 11 % 90) / 100f + 0.05f) * cs
                    drawLine(Color(0xFF5E9B3C), Offset(gx, gy), Offset(gx - cs * 0.03f, gy - cs * 0.06f), cs * 0.015f, cap = StrokeCap.Round)
                    drawLine(Color(0xFF5E9B3C), Offset(gx, gy), Offset(gx + cs * 0.03f, gy - cs * 0.06f), cs * 0.015f, cap = StrokeCap.Round)
                }
            }
            }
            drawScenery(scenery, cs)
            for (r in 0 until level.rows) for (col in 0 until level.cols) {
                val here = Cell(r, col)
                val ctr = Offset((col + 0.5f) * cs, (r + 0.5f) * cs)
                if (level.open(here)) {
                    val pale = here in c.pale
                    val w = cs * 0.8f; val hh = cs * 0.62f
                    val tl = ctr - Offset(w / 2f, hh / 2f)
                    if (pale) {
                        drawPaleStone(tl, w, hh, cs, r * 7 + col)
                    } else {
                        drawOval(Color.White, tl - Offset(cs * 0.035f, cs * 0.035f), Size(w + cs * 0.07f, hh + cs * 0.07f))
                        drawOval(Color(0xFF9C8A72), tl + Offset(0f, cs * 0.03f), Size(w, hh))
                        drawOval(Color(0xFFD9C7AA), tl, Size(w, hh))
                        drawOval(Color(0xFFE8DAC2), tl + Offset(w * 0.15f, hh * 0.12f), Size(w * 0.5f, hh * 0.35f))
                    }
                }
                if (here == bumpAt) drawCircle(Color(0xFFE84A7F), cs * 0.36f, ctr, style = Stroke(cs * 0.04f))
            }
            // Footprints: the button's colour and arrow, on each stone hopped off.
            for ((p, cmd) in prints) {
                val ctr = Offset((p.col + 0.5f) * cs, (p.row + 0.52f) * cs)
                val deg = when (cmd) { Cmd.UP -> 0f; Cmd.RIGHT -> 90f; Cmd.DOWN -> 180f; else -> 270f }
                rotate(deg, ctr) { drawArrow(ctr, cs * 0.34f, Color(RoryGames.color(cmd))) }
            }
        }
        // The cookie.
        Box(
            Modifier.offset(cell * level.goal.col, cell * level.goal.row).size(cell),
            contentAlignment = Alignment.Center,
        ) { Text(c.goalEmoji, fontSize = (cell.value * 0.42f).sp) }
        // Rory, always facing us, hopping stone to stone.
        val lift = cell * 0.35f * sin(hop * PI.toFloat() / 2f * 2f).coerceAtLeast(0f)
        Box(
            Modifier.offset(cell * px + cell * 0.12f, cell * py - cell * 0.18f - lift).size(cell * 0.76f),
        ) {
            Critter(Species.ROBOT, Modifier.fillMaxSize(), RoryTan, mood = if (won) com.zeronolidge.speechapp.ui.art.Mood.CHEER else com.zeronolidge.speechapp.ui.art.Mood.HAPPY)
        }
    }
}

@Composable
private fun CarBoardView(c: Challenge.Robot, cell: Dp, bumpAt: Cell?, won: Boolean, px: Float, py: Float, heading: Float) {
    val level = c.level
    Box(Modifier.size(cell * level.cols, cell * level.rows)) {
        Canvas(Modifier.fillMaxSize()) {
            val cs = size.width / level.cols
            drawRoundRect(Color.White, Offset(-6f, -6f), Size(size.width + 12f, size.height + 12f), CornerRadius(cs * 0.2f))
            drawRoundRect(Color(0xFFEBCF98), Offset.Zero, size, CornerRadius(cs * 0.16f))
            for (r in 0 until level.rows) for (col in 0 until level.cols) {
                val h = hash(r, col, 3)
                val ctr = Offset((col + 0.3f + (h % 50) / 100f) * cs, (r + 0.3f + (h / 7 % 50) / 100f) * cs)
                drawOval(Color(0xFFE2C185), ctr - Offset(cs * 0.22f, cs * 0.12f), Size(cs * 0.44f, cs * 0.24f))
            }
            var houseNo = 0
            for (r in 0 until level.rows) for (col in 0 until level.cols) {
                val here = Cell(r, col)
                val tl = Offset(col * cs, r * cs)
                val ctr = tl + Offset(cs / 2f, cs / 2f)
                if (level.open(here)) {
                    val pad = cs * 0.05f
                    drawRoundRect(Color.White, tl + Offset(pad - 3f, pad - 3f), Size(cs - 2 * pad + 6f, cs - 2 * pad + 6f), CornerRadius(cs * 0.1f))
                    drawRoundRect(Color(0xFF9AA0A7), tl + Offset(pad, pad), Size(cs - 2 * pad, cs - 2 * pad), CornerRadius(cs * 0.08f))
                    drawRoundRect(Color(0xFFA7ADB3), tl + Offset(cs * 0.14f, cs * 0.14f), Size(cs * 0.72f, cs * 0.72f), CornerRadius(cs * 0.06f))
                } else {
                    val kind = (hash(r, col, 1) + houseNo) % 2
                    houseNo++
                    if (kind == 0) {
                        val roof = if (hash(r, col, 2) % 2 == 0) Color(0xFFC9553F) else Color(0xFF4F7DB5)
                        val wall = if (roof == Color(0xFFC9553F)) Color(0xFFF2B35B) else Color(0xFF9CC8EA)
                        drawRect(Color.White, tl + Offset(cs * 0.2f, cs * 0.42f), Size(cs * 0.6f, cs * 0.44f))
                        drawRect(wall, tl + Offset(cs * 0.23f, cs * 0.45f), Size(cs * 0.54f, cs * 0.38f))
                        val roofP = Path().apply {
                            moveTo(tl.x + cs * 0.12f, tl.y + cs * 0.47f); lineTo(tl.x + cs * 0.5f, tl.y + cs * 0.14f); lineTo(tl.x + cs * 0.88f, tl.y + cs * 0.47f); close()
                        }
                        drawPath(roofP, Color.White, style = Stroke(cs * 0.04f, join = StrokeJoin.Round))
                        drawPath(roofP, roof)
                        drawRect(Color(0xFF7A4A2A), tl + Offset(cs * 0.44f, cs * 0.62f), Size(cs * 0.12f, cs * 0.21f))
                        drawRect(Color(0xFFDDF1FB), tl + Offset(cs * 0.28f, cs * 0.52f), Size(cs * 0.1f, cs * 0.08f))
                        drawRect(Color(0xFFDDF1FB), tl + Offset(cs * 0.62f, cs * 0.52f), Size(cs * 0.1f, cs * 0.08f))
                    } else {
                        drawCircle(Color.White, cs * 0.3f, ctr + Offset(0f, cs * 0.02f))
                        drawCircle(Color(0xFF5DAA45), cs * 0.27f, ctr)
                        drawCircle(Color(0xFF79C25E), cs * 0.07f, ctr + Offset(-cs * 0.1f, -cs * 0.1f))
                    }
                }
                if (here == bumpAt) drawRoundRect(Color(0xFFE84A7F), tl + Offset(cs * 0.06f, cs * 0.06f), Size(cs * 0.88f, cs * 0.88f), CornerRadius(cs * 0.1f), style = Stroke(cs * 0.04f))
            }
            // The dashed centre line down every road, joining neighbouring road squares.
            val dash = PathEffect.dashPathEffect(floatArrayOf(cs * 0.12f, cs * 0.08f))
            for (r in 0 until level.rows) for (col in 0 until level.cols) {
                val here = Cell(r, col)
                if (!level.open(here)) continue
                val a = Offset((col + 0.5f) * cs, (r + 0.5f) * cs)
                for (d in listOf(Dir.RIGHT, Dir.DOWN)) {
                    val n = here.step(d)
                    if (level.open(n)) drawLine(Color(0xFFF4EBD6), a, Offset((n.col + 0.5f) * cs, (n.row + 0.5f) * cs), cs * 0.035f, pathEffect = dash)
                }
            }
        }
        Box(
            Modifier.offset(cell * level.goal.col, cell * level.goal.row).size(cell),
            contentAlignment = Alignment.Center,
        ) { Text(c.goalEmoji, fontSize = (cell.value * 0.42f).sp) }
        // The car: the body (with its headlight beam) turns; Rory's head stays upright on top.
        Box(Modifier.offset(cell * px, cell * py).size(cell)) {
            Canvas(Modifier.fillMaxSize()) {
                val s = size.width
                rotate(heading, Offset(s / 2f, s / 2f)) { drawCar(s) }
            }
            Box(Modifier.align(Alignment.Center).offset(y = -cell * 0.02f).size(cell * 0.44f)) {
                Critter(Species.ROBOT, Modifier.fillMaxSize(), RoryTan, mood = if (won) com.zeronolidge.speechapp.ui.art.Mood.CHEER else com.zeronolidge.speechapp.ui.art.Mood.HAPPY, animate = false)
            }
        }
    }
}

/** A red toy car seen from above, nose pointing up (the heading turns it), with a beam ahead. */
private fun DrawScope.drawCar(s: Float) {
    val cx = s / 2f
    // The headlight beam, a soft yellow fan ahead of the nose.
    val beam = Path().apply {
        moveTo(cx - s * 0.16f, s * 0.2f)
        lineTo(cx - s * 0.36f, -s * 0.55f)
        lineTo(cx + s * 0.36f, -s * 0.55f)
        lineTo(cx + s * 0.16f, s * 0.2f)
        close()
    }
    drawPath(beam, Brush.verticalGradient(listOf(Color(0x00FFF59D), Color(0xAAFFF59D)), startY = -s * 0.55f, endY = s * 0.2f))
    // Tires.
    for (x in listOf(cx - s * 0.33f, cx + s * 0.23f)) for (y in listOf(s * 0.22f, s * 0.6f)) {
        drawRoundRect(Color(0xFF2E2E33), Offset(x, y), Size(s * 0.1f, s * 0.2f), CornerRadius(s * 0.03f))
    }
    drawRoundRect(Color.White, Offset(cx - s * 0.3f, s * 0.1f), Size(s * 0.6f, s * 0.8f), CornerRadius(s * 0.16f))
    drawRoundRect(Color(0xFF9E1E18), Offset(cx - s * 0.27f, s * 0.14f), Size(s * 0.54f, s * 0.74f), CornerRadius(s * 0.14f))
    drawRoundRect(Color(0xFFE53935), Offset(cx - s * 0.27f, s * 0.13f), Size(s * 0.54f, s * 0.71f), CornerRadius(s * 0.14f))
    drawCircle(Color(0xFFFFE27A), s * 0.05f, Offset(cx - s * 0.17f, s * 0.17f))
    drawCircle(Color(0xFFFFE27A), s * 0.05f, Offset(cx + s * 0.17f, s * 0.17f))
    drawRoundRect(Color(0xFFB71C1C), Offset(cx - s * 0.2f, s * 0.74f), Size(s * 0.4f, s * 0.07f), CornerRadius(s * 0.03f))
}
