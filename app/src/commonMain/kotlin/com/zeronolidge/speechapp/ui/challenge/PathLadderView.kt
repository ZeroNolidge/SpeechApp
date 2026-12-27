package com.zeronolidge.speechapp.ui.challenge

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zeronolidge.speechapp.logic.Cell
import com.zeronolidge.speechapp.logic.Cmd
import com.zeronolidge.speechapp.logic.LadderOutcome
import com.zeronolidge.speechapp.logic.LadderProgress
import com.zeronolidge.speechapp.logic.LadderPuzzle
import com.zeronolidge.speechapp.logic.PathLadder
import com.zeronolidge.speechapp.logic.PathScenery
import com.zeronolidge.speechapp.logic.PathRung
import com.zeronolidge.speechapp.logic.RoryGames
import com.zeronolidge.speechapp.logic.StopWhy
import com.zeronolidge.speechapp.ui.art.Critter
import com.zeronolidge.speechapp.ui.components.LocalApp
import com.zeronolidge.speechapp.ui.components.PaperArrowButton
import com.zeronolidge.speechapp.ui.components.PaperButton
import com.zeronolidge.speechapp.ui.components.kidTap
import com.zeronolidge.speechapp.ui.theme.Kid
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Test hook (#test=ROBOT_ARROWS&rung=N...): open one rung of the ladder for screenshots. */
object PathLadderShot { var rung: Int? = null; var solved: Int? = null; var guess: Cell? = null; var played = false; var picker = false }

private val Cream = Color(0xFFFFF6E3)
private val RoryTan = Color(0xFFFFCC80)
private val Orange = Color(0xFFF28C28)
private val GuessYellow = Color(0xFFF6C21A)
private val BadgePink = Color(0xFFD6337F)

/**
 * t70: Rory's Path logic ladder. Same garden, arrow cross, colours, footprints, plan strip and
 * green Go as Rory's Path; each rung adds one idea. Plan first, then Go, on every rung.
 */
@Composable
internal fun PathLadderView(area: String, miss: () -> Unit, done: (revealed: Boolean) -> Unit) {
    val app = LocalApp.current
    val p = app.progress
    val scope = rememberCoroutineScope()
    val shot = PathLadderShot.rung
    var prog by remember {
        mutableStateOf(
            if (shot != null) LadderProgress((shot - 1).coerceIn(0, 7), passedMask = (1 shl (shot - 1).coerceIn(0, 7)) - 1)
            else readLadderProgress(p, "path_rung", PathRung.entries.lastIndex),
        )
    }
    val rung = PathRung.entries[prog.rung]
    val visits = PathLadderShot.solved ?: p.level("path_rung_n${prog.rung}")
    val puzzle = remember(rung, visits) { PathLadder.puzzle(rung, visits) }

    val program = remember(puzzle) { mutableStateListOf<Cmd>().also { it.addAll(puzzle.prefill) } }
    var running by remember(puzzle) { mutableStateOf(false) }
    var won by remember(puzzle) { mutableStateOf(false) }
    var pos by remember(puzzle) { mutableStateOf(puzzle.start) }
    val prints = remember(puzzle) { mutableStateListOf<Pair<Cell, Cmd>>() }
    var sparkle by remember(puzzle) { mutableStateOf<List<Cell>>(emptyList()) }
    var question by remember(puzzle) { mutableStateOf(false) }
    var ringIndex by remember(puzzle) { mutableIntStateOf(-1) }
    var guess by remember(puzzle) { mutableStateOf(PathLadderShot.guess) }
    var berryTaken by remember(puzzle) { mutableStateOf(false) }
    var keyTaken by remember(puzzle) { mutableStateOf(false) }
    var tried by remember(puzzle) { mutableStateOf(false) }
    var finished by remember(puzzle) { mutableStateOf(false) }

    fun persist(np: LadderProgress) {
        if (shot == null) writeLadderProgress(p, "path_rung", np)
    }

    fun finish(easy: Boolean, line: String?) {
        if (finished) return
        finished = true
        won = true
        // Save next progress without swapping the current board mid-celebration; done() opens the next round.
        persist(prog.solved(easy))
        if (shot == null) p.setLevel("path_rung_n${rung.ordinal}", visits + 1)
        scope.launch {
            if (line != null) { app.speaker.say(line); delay(1600) }
            app.reward(area, PathLadder.PLANNED) { done(false) }
        }
    }

    fun calmMiss(realAttempt: Boolean) {
        if (!realAttempt) return
        tried = true
        val np = prog.missed()
        persist(np)
        // Update streak/miss counters without yanking the current board away mid-play.
        prog = prog.copy(easy = np.easy, misses = np.misses)
    }

    fun go() {
        if (running || won || program.isEmpty()) return
        if (rung == PathRung.LAND && guess == null) {
            app.speaker.say(PathLadder.LAND_LINE)
            return
        }
        running = true
        question = false
        ringIndex = -1
        scope.launch {
            // Back to the start, then hop the plan.
            pos = puzzle.start
            prints.clear(); sparkle = emptyList(); berryTaken = false; keyTaken = false
            delay(250)
            val plan = program.toList()
            val outcome = PathLadder.run(puzzle, plan, guess)
            val path = when (outcome) { is LadderOutcome.Won -> outcome.path; is LadderOutcome.Stopped -> outcome.path }
            for (i in 1 until path.size) {
                app.speaker.say(RoryGames.line(plan[i - 1]))
                delay(300)
                prints += path[i - 1] to plan[i - 1]
                pos = path[i]
                if (pos == puzzle.berry) berryTaken = true
                if (pos == puzzle.key) keyTaken = true
                delay(450)
            }
            val steps = path.size - 1
            if (rung == PathRung.LAND) sparkle = listOf(path.last())
            when (outcome) {
                is LadderOutcome.Won -> {
                    if (rung == PathRung.TWO_WAYS || rung == PathRung.BOXES) {
                        app.speaker.say(PathLadder.countLine(steps))
                        delay(1500)
                    }
                    when {
                        rung == PathRung.TWO_WAYS && outcome.shortest -> {
                            sparkle = path
                            finish(true, PathLadder.SHORTEST)
                        }
                        rung == PathRung.TWO_WAYS -> finish(false, PathLadder.SHORTER)
                        rung == PathRung.LAND -> finish(!tried, PathLadder.LANDED)
                        else -> finish(!tried, null)
                    }
                }
                is LadderOutcome.Stopped -> {
                    question = true
                    when (outcome.why) {
                        StopWhy.NO_BERRY -> app.speaker.say(PathLadder.NEED_BERRY)
                        StopWhy.LOCKED_GATE -> app.speaker.say(PathLadder.LOCKED)
                        else -> {}
                    }
                    if (rung == PathRung.FIX) {
                        // The wrong arrow: the first one that differs from a plan that works.
                        val good = PathLadder.solve(puzzle.copy(prefill = emptyList()))
                        ringIndex = plan.indices.firstOrNull { i -> good == null || i >= good.size || good[i] != plan[i] } ?: puzzle.wrongIndex
                    }
                    calmMiss(PathLadder.isRealAttempt(puzzle, plan, outcome))

                }
            }
            running = false
        }
    }

    LaunchedEffect(puzzle) {
        app.speaker.say(PathLadder.intro(rung))
        if (program.isEmpty() && RoryGameShot.plan.isNotEmpty()) program.addAll(RoryGameShot.plan)
        if (PathLadderShot.played) {
            delay(1200)
            go()
        }
    }

    val enabled = !running && !won
    fun tap(cmd: Cmd) {
        if (!enabled) return
        if (rung == PathRung.BOXES && program.size >= puzzle.boxes) {
            app.speaker.say(PathLadder.NO_ROOM)
            return
        }
        val limit = if (rung == PathRung.BOXES) puzzle.boxes else 10
        if (program.size < limit) {
            val merged = rung == PathRung.REPEAT && program.isNotEmpty() && program.last() == cmd
            program.add(cmd)
            question = false
            val count = if (merged) program.reversed().takeWhile { it == cmd }.size else 1
            val times = if (merged) PathLadder.timesLine(count) else null
            app.speaker.say(times ?: RoryGames.line(cmd))
        }
    }
    fun undo() {
        if (!enabled || program.isEmpty()) return
        program.removeAt(program.lastIndex)
        question = false
        ringIndex = -1
    }
    fun tapSlot(i: Int) {
        // Fix it: tap a plan arrow to swap it for the next direction.
        if (!enabled || rung != PathRung.FIX || i >= program.size) return
        program[i] = PathLadder.cycle(program[i])
        ringIndex = -1
        question = false
        app.speaker.say(RoryGames.line(program[i]))
    }
    fun tapStone(c: Cell) {
        if (!enabled || rung != PathRung.LAND || c !in puzzle.choices) return
        guess = c
    }

    val slots = if (rung == PathRung.BOXES) puzzle.boxes else 10
    // Plan, then Go: Go lights up as soon as the plan has at least one arrow.
    val goEnabled = enabled && PathLadder.goReady(program.size)

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val phone = maxWidth < 600.dp
        val screenH = maxHeight
        val board: @Composable (Modifier) -> Unit = { m ->
            BoxWithConstraints(m, contentAlignment = Alignment.Center) {
                val cell = minOf(maxWidth / puzzle.cols, maxHeight / puzzle.rows)
                LadderBoard(puzzle, cell, pos, prints, sparkle, question, berryTaken, keyTaken, guess, won) { tapStone(it) }
            }
        }
        val controls: @Composable () -> Unit = {
            LadderStrip(program, slots, rung == PathRung.REPEAT, ringIndex, rung == PathRung.FIX, if (rung == PathRung.FIX) 64.dp else if (phone) 40.dp else if (screenH < 480.dp) 46.dp else 64.dp, tight = rung == PathRung.FIX, oneRow = !phone && screenH < 480.dp && rung != PathRung.FIX, fixShort = !phone && screenH < 480.dp && rung == PathRung.FIX) { tapSlot(it) }
        }
        if (phone) {
            val btn = minOf(maxWidth / 5f, 76.dp)
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                board(Modifier.fillMaxWidth().weight(1f))
                controls()
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    LadderCross(btn, enabled) { tap(it) }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        UndoButton(52.dp, enabled && program.isNotEmpty()) { undo() }
                        PaperArrowButton(Kid.good, size = 80.dp, arrowColor = Color.White, enabled = goEnabled) { go() }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        } else {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                board(Modifier.weight(1f).fillMaxHeight())
                Column(Modifier.weight(1.1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    controls()
                    Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        LadderCross(if (screenH < 480.dp) 64.dp else 88.dp, enabled) { tap(it) }
                        val undoGo: @Composable () -> Unit = {
                            UndoButton(60.dp, enabled && program.isNotEmpty()) { undo() }
                            PaperArrowButton(Kid.good, size = 96.dp, arrowColor = Color.White, enabled = goEnabled) { go() }
                        }
                        if (screenH < 480.dp) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) { undoGo() }
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) { undoGo() }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun LadderCross(btn: Dp, enabled: Boolean, onTap: (Cmd) -> Unit) {
    @Composable
    fun b(cmd: Cmd) {
        PaperButton(Cream, Modifier.size(btn), corner = 18.dp, enabled = enabled, onClick = { onTap(cmd) }) {
            Canvas(Modifier.fillMaxSize().padding(btn * 0.1f)) { drawIcon(RoryGames.icon(cmd), big = true) }
        }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        b(Cmd.UP)
        Row(horizontalArrangement = Arrangement.spacedBy(btn * 0.75f)) { b(Cmd.LEFT); b(Cmd.RIGHT) }
        b(Cmd.DOWN)
    }
}

/** The plan strip: [slots] boxes; on the repeat rung, runs of one arrow share a box with an x2/x3 badge. */
@Composable
internal fun LadderStrip(program: List<Cmd>, slotsIn: Int, repeat: Boolean, ringIndex: Int, tappable: Boolean, slotIn: Dp, tight: Boolean = false, oneRow: Boolean = false, fixShort: Boolean = false, onSlot: (Int) -> Unit) {
    // boxes: list of (first program index, cmd, count)
    // Fix it on a short landscape screen: show only as many boxes as the plan needs (at least 5),
    // in one row, so the 64 dp boxes stay tappable and the down arrow stays on screen.
    val slots = if (fixShort) maxOf(5, program.size) else slotsIn
    val oneRow = oneRow || (fixShort && slots <= 5)
    val boxes = mutableListOf<Triple<Int, Cmd, Int>>()
    program.forEachIndexed { i, c ->
        val last = boxes.lastOrNull()
        if (repeat && last != null && last.second == c) boxes[boxes.size - 1] = Triple(last.first, c, last.third + 1)
        else boxes += Triple(i, c, 1)
    }
    val shown = if (repeat) maxOf(slots, boxes.size) else slots
    val perRow = if (oneRow) maxOf(shown, 1) else if (shown <= 5) maxOf(shown, 1) else (shown + 1) / 2
    val rows = if (oneRow || shown <= 5) 1 else 2
    // Short landscape screens: one row of boxes, sized so the down arrow below stays fully on screen.
    val slot = if (oneRow && shown > 5) minOf(slotIn, 32.dp) else slotIn
    Box(Modifier.androidxShadowCard().padding(slot * (if (tight) 0.15f else 0.25f))) {
        Column(verticalArrangement = Arrangement.spacedBy(slot * (if (tight) 0.16f else 0.22f))) {
            for (r in 0 until rows) {
                Row(horizontalArrangement = Arrangement.spacedBy(slot * (if (tight) 0.12f else 0.3f))) {
                    for (k in 0 until perRow) {
                        val bi = r * perRow + k
                        if (bi >= shown) { Spacer(Modifier.size(slot)); continue }
                        val box = boxes.getOrNull(bi)
                        val ringed = box != null && ringIndex >= box.first && ringIndex < box.first + box.third
                        val badged = box != null && box.third > 1
                        Box(Modifier.size(slot).zIndex(if (badged) 1f else 0f).then(if (tappable && box != null) Modifier.clickable(remember { MutableInteractionSource() }, indication = null) { onSlot(box.first) } else Modifier)) {
                            Canvas(Modifier.fillMaxSize()) {
                                val s = size.width
                                if (box == null) {
                                    drawRoundRect(Color(0xFFF1EEE8), cornerRadius = CornerRadius(s * 0.18f))
                                } else {
                                    drawIcon(RoryGames.icon(box.second), big = false)
                                }
                                if (ringed) drawRoundRect(
                                    Orange, Offset(-s * 0.06f, -s * 0.06f), Size(s * 1.12f, s * 1.12f), CornerRadius(s * 0.24f),
                                    style = Stroke(s * 0.07f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(s * 0.16f, s * 0.1f))),
                                )
                            }
                            if (badged) {
                                // Normal boxes: the 26 dp badge is centred on the top-right corner, half of it
                                // hanging outside onto the white strip. Small (~32 dp) landscape boxes: just above the box.
                                val small = slot <= 34.dp
                                val place = if (small) Modifier.align(Alignment.TopCenter).offset(y = -28.dp)
                                else Modifier.align(Alignment.TopEnd).offset(x = 13.dp, y = -13.dp)
                                Box(place.size(26.dp)) {
                                    Canvas(Modifier.fillMaxSize()) { drawCircle(Color.White); drawCircle(BadgePink, radius = size.minDimension / 2f - size.width * 0.06f, style = Stroke(size.width * 0.12f)) }
                                    Text("x${box.third}", Modifier.align(Alignment.Center), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF5E564E))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LadderBoard(
    pz: LadderPuzzle, cell: Dp, pos: Cell, prints: List<Pair<Cell, Cmd>>, sparkle: List<Cell>, question: Boolean,
    berryTaken: Boolean, keyTaken: Boolean, guess: Cell?, won: Boolean, onStone: (Cell) -> Unit,
) {
    val scenery = remember(pz) { PathScenery.forLadder(pz) }
    Box(Modifier.size(cell * pz.cols, cell * pz.rows)) {
        Canvas(Modifier.fillMaxSize()) {
            val cs = size.width / pz.cols
            drawRoundRect(Color.White, Offset(-6f, -6f), Size(size.width + 12f, size.height + 12f), CornerRadius(cs * 0.22f))
            drawRoundRect(Color(0xFF8CCB5E), Offset.Zero, size, CornerRadius(cs * 0.18f))
            drawScenery(scenery, cs)
            for (r in 0 until pz.rows) for (col in 0 until pz.cols) {
                val here = Cell(r, col)
                val ctr = Offset((col + 0.5f) * cs, (r + 0.5f) * cs)
                if (here in pz.stones) {
                    val pale = here in pz.pale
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
                if (here in pz.choices) drawOval(Color(0xFF4F8FE8), ctr - Offset(cs * 0.44f, cs * 0.35f), Size(cs * 0.88f, cs * 0.7f), style = Stroke(cs * 0.045f))
                if (here == guess) drawOval(GuessYellow, ctr - Offset(cs * 0.47f, cs * 0.38f), Size(cs * 0.94f, cs * 0.76f), style = Stroke(cs * 0.09f))
            }
            // Sparkle trail on the shortest way.
            for (c in sparkle) {
                val ctr = Offset((c.col + 0.5f) * cs, (c.row + 0.5f) * cs)
                for ((dx, dy, k) in listOf(Triple(-0.36f, -0.3f, 0.07f), Triple(0.36f, -0.28f, 0.05f), Triple(0.3f, 0.3f, 0.06f))) {
                    val o = ctr + Offset(dx * cs, dy * cs)
                    val st = Path().apply {
                        moveTo(o.x, o.y - cs * k); lineTo(o.x + cs * k * 0.3f, o.y - cs * k * 0.3f); lineTo(o.x + cs * k, o.y)
                        lineTo(o.x + cs * k * 0.3f, o.y + cs * k * 0.3f); lineTo(o.x, o.y + cs * k); lineTo(o.x - cs * k * 0.3f, o.y + cs * k * 0.3f)
                        lineTo(o.x - cs * k, o.y); lineTo(o.x - cs * k * 0.3f, o.y - cs * k * 0.3f); close()
                    }
                    drawPath(st, Color(0xFFFFD54F))
                }
            }
            // Footprints: the button's colour, on each stone hopped off.
            for ((c, cmd) in prints) {
                val ctr = Offset((c.col + 0.5f) * cs, (c.row + 0.52f) * cs)
                val deg = when (cmd) { Cmd.UP -> 0f; Cmd.RIGHT -> 90f; Cmd.DOWN -> 180f; else -> 270f }
                rotate(deg, ctr) {
                    val len = cs * 0.34f
                    val h = len
                    val path = Path().apply {
                        moveTo(ctr.x, ctr.y - h / 2f)
                        lineTo(ctr.x + h * 0.42f, ctr.y - h * 0.02f)
                        lineTo(ctr.x + h * 0.17f, ctr.y - h * 0.02f)
                        lineTo(ctr.x + h * 0.17f, ctr.y + h / 2f)
                        lineTo(ctr.x - h * 0.17f, ctr.y + h / 2f)
                        lineTo(ctr.x - h * 0.17f, ctr.y - h * 0.02f)
                        lineTo(ctr.x - h * 0.42f, ctr.y - h * 0.02f)
                        close()
                    }
                    drawPath(path, Color(RoryGames.color(cmd)))
                }
            }
            // The gate: wooden, closed until Rory carries the key.
            pz.gate?.let { g ->
                val ctr = Offset((g.col + 0.5f) * cs, (g.row + 0.5f) * cs)
                val open = keyTaken
                val wood = Color(0xFF8B5A2B)
                if (!open) {
                    for (dx in listOf(-0.3f, 0.3f)) drawRoundRect(wood, ctr + Offset(dx * cs - cs * 0.04f, -cs * 0.36f), Size(cs * 0.08f, cs * 0.72f), CornerRadius(cs * 0.02f))
                    for (dx in listOf(-0.1f, 0.1f)) drawRect(Color(0xFFB07A45), ctr + Offset(dx * cs - cs * 0.035f, -cs * 0.32f), Size(cs * 0.07f, cs * 0.64f))
                    drawRect(wood, ctr + Offset(-cs * 0.36f, -cs * 0.22f), Size(cs * 0.72f, cs * 0.08f))
                    drawRect(wood, ctr + Offset(-cs * 0.36f, cs * 0.12f), Size(cs * 0.72f, cs * 0.08f))
                    drawCircle(Color(0xFFFFC107), cs * 0.06f, ctr)
                } else {
                    drawRoundRect(wood, ctr + Offset(-cs * 0.42f, -cs * 0.36f), Size(cs * 0.08f, cs * 0.72f), CornerRadius(cs * 0.02f))
                    drawRoundRect(wood, ctr + Offset(cs * 0.34f, -cs * 0.36f), Size(cs * 0.08f, cs * 0.72f), CornerRadius(cs * 0.02f))
                }
            }
        }
        // Numbered footprints for two ways.
        if (pz.rung == PathRung.TWO_WAYS) {
            prints.forEachIndexed { i, (c, _) ->
                Box(Modifier.offset(cell * c.col + cell * 0.66f, cell * c.row + cell * 0.02f).size(cell * 0.3f)) {
                    Canvas(Modifier.fillMaxSize()) { drawCircle(Color.White); drawCircle(Color(0xFFB9A88E), style = Stroke(size.width * 0.06f)) }
                    Text("${i + 1}", Modifier.align(Alignment.Center), fontSize = (cell.value * 0.18f).sp, fontWeight = FontWeight.Bold, color = Color(0xFF5E564E))
                }
            }
        }
        pz.berry?.let { b ->
            Box(Modifier.offset(cell * b.col, cell * b.row).size(cell), contentAlignment = Alignment.Center) {
                if (!berryTaken) Text("🍓", fontSize = (cell.value * 0.4f).sp) else UsedMark(cell)
            }
        }
        pz.key?.let { k ->
            Box(Modifier.offset(cell * k.col, cell * k.row).size(cell), contentAlignment = Alignment.Center) {
                if (!keyTaken) Text("🔑", fontSize = (cell.value * 0.38f).sp) else UsedMark(cell)
            }
        }
        // Where will Rory land: no cookie, so the answer isn't given away.
        if (pz.rung != PathRung.LAND) Box(Modifier.offset(cell * pz.goal.col, cell * pz.goal.row).size(cell), contentAlignment = Alignment.Center) {
            Text("🍪", fontSize = (cell.value * 0.42f).sp)
        }
        // Tap targets on the ringed stones (where will Rory land): the whole stone cell.
        if (pz.rung == PathRung.LAND) for (c in pz.choices) {
            Box(Modifier.offset(cell * c.col, cell * c.row).size(cell).clickable(remember { MutableInteractionSource() }, indication = null) { onStone(c) })
        }
        // Rory.
        Box(Modifier.offset(cell * pos.col + cell * 0.12f, cell * pos.row - cell * 0.18f).size(cell * 0.76f)) {
            Critter(com.zeronolidge.speechapp.logic.Species.ROBOT, Modifier.fillMaxSize(), RoryTan, mood = if (won) com.zeronolidge.speechapp.ui.art.Mood.CHEER else com.zeronolidge.speechapp.ui.art.Mood.HAPPY)
        }
        if (question) {
            // Level with Rory's head, 6 dp to its right; on the right edge, on his left at the same height.
            // Rory's box: left col*cell + 0.12 cell, top row*cell - 0.18 cell, size 0.76 cell.
            // His head inside it: x 22..78 of 100, y (34..88) + 15 of 100.
            val qSize = cell * 0.36f
            val robot = cell * 0.76f
            val headRight = cell * pos.col + cell * 0.12f + robot * 0.78f
            val headLeft = cell * pos.col + cell * 0.12f + robot * 0.22f
            val headMid = cell * pos.row - cell * 0.18f + robot * 0.76f
            val boardW = cell * pz.cols
            val right = headRight + 6.dp
            val qx = if (right + qSize <= boardW) right else (headLeft - 6.dp - qSize).coerceAtLeast(0.dp)
            val qy = headMid - qSize / 2f
            Box(Modifier.offset(qx, qy).size(qSize)) {
                Canvas(Modifier.fillMaxSize()) { drawCircle(Color.White); drawCircle(Orange, style = Stroke(size.width * 0.07f)) }
                Text("?", Modifier.align(Alignment.Center), fontSize = (cell.value * 0.24f).sp, fontWeight = FontWeight.Bold, color = Orange)
            }
        }
    }
}

/** A picked-up berry or key: a gray disc with a gray check, never green. */
@Composable
private fun UsedMark(cell: Dp) {
    Canvas(Modifier.size(cell * 0.42f)) {
        val r = size.minDimension / 2f
        drawCircle(Color(0xFFD6D2CB), r)
        drawCircle(Color(0xFF9E9890), r, style = Stroke(r * 0.1f))
        val g = Color(0xFF6E6860)
        val w = r * 0.2f
        drawLine(g, Offset(r * 0.5f, r * 1.02f), Offset(r * 0.86f, r * 1.38f), w, StrokeCap.Round)
        drawLine(g, Offset(r * 0.86f, r * 1.38f), Offset(r * 1.5f, r * 0.66f), w, StrokeCap.Round)
    }
}


// ---------------------------------------------------------------- shared ladder helpers & step picker

internal fun readLadderProgress(p: com.zeronolidge.speechapp.state.Progress, prefix: String, maxRung: Int): LadderProgress =
    LadderProgress(
        rung = p.level(prefix).coerceIn(0, maxRung),
        easy = p.level("${prefix}_easy"),
        misses = p.level("${prefix}_miss"),
        floor = p.level("${prefix}_floor").coerceIn(0, maxRung),
        passedMask = p.level("${prefix}_passed"),
    )

internal fun writeLadderProgress(p: com.zeronolidge.speechapp.state.Progress, prefix: String, np: LadderProgress) {
    p.setLevel(prefix, np.rung)
    p.setLevel("${prefix}_easy", np.easy)
    p.setLevel("${prefix}_miss", np.misses)
    p.setLevel("${prefix}_floor", np.floor)
    p.setLevel("${prefix}_passed", np.passedMask)
}

/**
 * Top-bar stone button showing the current step number (1-based), at least 64 dp.
 * Tapping opens [StepPickerSheet].
 */
@Composable
internal fun StepPickerButton(stepNumber: Int, onClick: () -> Unit) {
    Box(
        Modifier
            .size(64.dp)
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width * 0.90f
            val h = size.height * 0.72f
            val tl = Offset((size.width - w) / 2f, (size.height - h) / 2f)
            // Soft drop shadow
            drawOval(Color(0x33000000), tl + Offset(0f, size.height * 0.09f), Size(w, h))
            // White edge
            drawOval(Color.White, tl - Offset(3f, 3f), Size(w + 6f, h + 6f))
            // Raised tan lower rim
            drawOval(Color(0xFF9C8A72), tl + Offset(0f, 4f), Size(w, h))
            // Stone top
            drawOval(Color(0xFFD9C7AA), tl, Size(w, h))
            // Highlight
            drawOval(Color(0xFFE8DAC2), tl + Offset(w * 0.16f, h * 0.12f), Size(w * 0.48f, h * 0.32f))
        }
        Text(
            "$stepNumber",
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFF3E352D),
        )
    }
}

/**
 * Modal sheet with [count] numbered stones in a 4x2 grid (each >= 64 dp).
 * Passed rungs are faded with a gray check (never green); the current rung is raised with a shadow.
 * Every stone is tappable.
 */
@Composable
internal fun StepPickerSheet(
    count: Int,
    currentRung: Int,
    passedMask: Int,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .zIndex(20f)
            .background(Color(0x772A2218))
            .clickable(remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
        contentAlignment = Alignment.Center,
    ) {
        val short = maxHeight < 440.dp
        val narrow = maxWidth < 420.dp
        val stoneW = when {
            short -> 72.dp
            narrow -> 72.dp
            else -> 92.dp
        }
        val stoneH = when {
            short -> 64.dp
            narrow -> 66.dp
            else -> 76.dp
        }
        val gap = if (narrow || short) 10.dp else 16.dp
        val pad = if (narrow || short) 16.dp else 24.dp
        Box(
            Modifier
                .androidxShadowCard()
                .clickable(remember { MutableInteractionSource() }, indication = null) {}
                .padding(pad),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(gap),
            ) {
                for (row in 0 until 2) {
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        for (col in 0 until 4) {
                            val idx = row * 4 + col
                            if (idx >= count) {
                                Spacer(Modifier.size(stoneW, stoneH))
                                continue
                            }
                            val isCurrent = idx == currentRung
                            val isPassed = (passedMask and (1 shl idx)) != 0
                            Box(
                                Modifier
                                    .size(stoneW, stoneH)
                                    .clickable(remember { MutableInteractionSource() }, indication = null) { onPick(idx) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Canvas(Modifier.fillMaxSize()) {
                                    val w = size.width * 0.92f
                                    val h = size.height * 0.80f
                                    val tl = Offset((size.width - w) / 2f, (size.height - h) / 2f)
                                    when {
                                        isCurrent -> {
                                            // Raised with drop shadow + bright white edge
                                            drawOval(Color(0x40000000), tl + Offset(0f, size.height * 0.12f), Size(w, h))
                                            drawOval(Color.White, tl - Offset(4f, 4f), Size(w + 8f, h + 8f))
                                            drawOval(Color(0xFF9C8A72), tl + Offset(0f, 4.5f), Size(w, h))
                                            drawOval(Color(0xFFD9C7AA), tl, Size(w, h))
                                            drawOval(Color(0xFFE8DAC2), tl + Offset(w * 0.15f, h * 0.12f), Size(w * 0.50f, h * 0.34f))
                                        }
                                        isPassed -> {
                                            // Faded stone, no shadow, soft border (gray check drawn below, never green)
                                            drawOval(Color(0xFFD8D3C8), tl, Size(w, h))
                                            drawOval(Color(0xFFEAE6DC), tl + Offset(2f, 2f), Size(w - 4f, h - 4f))
                                        }
                                        else -> {
                                            // Unpassed stone: gentle stone without raised shadow
                                            drawOval(Color(0xFFB5A48A), tl + Offset(0f, 2f), Size(w, h))
                                            drawOval(Color(0xFFE3D5BE), tl, Size(w, h))
                                            drawOval(Color(0xFFEDE2CE), tl + Offset(w * 0.16f, h * 0.14f), Size(w * 0.44f, h * 0.28f))
                                        }
                                    }
                                }
                                Text(
                                    "${idx + 1}",
                                    fontSize = if (short || narrow) 22.sp else 26.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (isPassed && !isCurrent) Color(0xFF8B867E) else Color(0xFF3E352D),
                                )
                                if (isPassed && !isCurrent) {
                                    // Small gray check badge at top-right (never green)
                                    Box(
                                        Modifier
                                            .align(Alignment.TopEnd)
                                            .offset(x = (-2).dp, y = 2.dp)
                                            .size(22.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Canvas(Modifier.fillMaxSize()) {
                                            drawCircle(Color(0xFFE0DDD6))
                                            drawCircle(Color(0xFF9E9A92), style = Stroke(size.width * 0.08f))
                                            val w = size.width; val h = size.height
                                            val ck = Path().apply {
                                                moveTo(w * 0.27f, h * 0.52f)
                                                lineTo(w * 0.44f, h * 0.70f)
                                                lineTo(w * 0.74f, h * 0.32f)
                                            }
                                            drawPath(ck, Color(0xFF6E6A63), style = Stroke(w * 0.13f, cap = StrokeCap.Round))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
