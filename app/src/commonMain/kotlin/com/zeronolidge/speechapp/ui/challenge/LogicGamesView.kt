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
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zeronolidge.speechapp.logic.Cell
import com.zeronolidge.speechapp.logic.Cmd
import com.zeronolidge.speechapp.logic.FlowerKind
import com.zeronolidge.speechapp.logic.FlowerSpec
import com.zeronolidge.speechapp.logic.LadderProgress
import com.zeronolidge.speechapp.logic.OddOneOutPath
import com.zeronolidge.speechapp.logic.OddOutcome
import com.zeronolidge.speechapp.logic.OddRung
import com.zeronolidge.speechapp.logic.OddStopWhy
import com.zeronolidge.speechapp.logic.PathScenery
import com.zeronolidge.speechapp.logic.RoryGames
import com.zeronolidge.speechapp.logic.SignRule
import com.zeronolidge.speechapp.logic.SignsOutcome
import com.zeronolidge.speechapp.logic.SignsPath
import com.zeronolidge.speechapp.logic.SignsRung
import com.zeronolidge.speechapp.logic.SignsStopWhy
import com.zeronolidge.speechapp.logic.Species
import com.zeronolidge.speechapp.ui.art.Critter
import com.zeronolidge.speechapp.ui.components.LocalApp
import com.zeronolidge.speechapp.ui.components.PaperArrowButton
import com.zeronolidge.speechapp.ui.theme.Kid
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Screenshot hooks: #test=ODD_ONE_OUT&rung=N and #test=SIGNS&rung=N (&picker=1, &rungsolved=N, &plan=RRU, &played=1). */
object OddShot {
    var rung: Int? = null
    var solved: Int? = null
    var picker: Boolean = false
    var played: Boolean = false
}

object SignsShot {
    var rung: Int? = null
    var solved: Int? = null
    var picker: Boolean = false
    var played: Boolean = false
}

private class EndState(val won: Boolean, val question: Boolean, val say: String?, val real: Boolean, val why: String? = null)

@Composable
internal fun OddOneOutView(area: String, miss: () -> Unit, done: (revealed: Boolean) -> Unit) {
    val app = LocalApp.current
    val p = app.progress
    val shot = OddShot.rung
    val maxRung = OddRung.entries.lastIndex
    var prog by remember {
        mutableStateOf(
            if (shot != null) LadderProgress((shot - 1).coerceIn(0, maxRung), passedMask = (1 shl (shot - 1).coerceIn(0, maxRung)) - 1)
            else readLadderProgress(p, "odd_rung", maxRung)
        )
    }
    val rung = OddRung.entries[prog.rung.coerceIn(0, maxRung)]
    val visits = OddShot.solved ?: p.level("odd_rung_n${prog.rung}")
    val puzzle = remember(rung, visits) { OddOneOutPath.puzzle(rung, visits) }
    LogicBoardShell(
        key = puzzle,
        rows = puzzle.rows, cols = puzzle.cols, start = puzzle.start,
        prefix = "odd_rung", prog = prog, onProg = { prog = it }, shot = shot != null,
        visits = visits, maxRung = maxRung, area = area, miss = miss, done = done,
        intro = puzzle.spoken,
        played = OddShot.played,
        card = { h -> OddPromptCard(h) },
        drawExtras = { cs ->
            for (s in puzzle.spots) {
                val ctr = Offset((s.cell.col + 0.5f) * cs, (s.cell.row + 0.5f) * cs)
                drawOddThing(s.thing, ctr - Offset(0f, cs * 0.06f), cs * 0.3f)
            }
        },
        stones = puzzle.stones,
        scenerySalt = 400 + rung.ordinal * 10 + puzzle.variant,
        run = { plan ->
            when (val o = OddOneOutPath.run(puzzle, plan)) {
                is OddOutcome.Won -> Triple(o.path, EndState(true, false, puzzle.why, true), true)
                is OddOutcome.Stopped -> Triple(
                    o.path,
                    EndState(
                        false, true,
                        if (o.why == OddStopWhy.NO_THING) OddOneOutPath.NO_THING_LINE else OddOneOutPath.WRONG_LINE,
                        OddOneOutPath.isRealAttempt(puzzle, plan, o),
                    ),
                    false,
                )
            }
        },
        praise = { OddOneOutPath.WIN_LINES[(prog.rung + visits) % OddOneOutPath.WIN_LINES.size] },
    )
}

@Composable
internal fun SignsView(area: String, miss: () -> Unit, done: (revealed: Boolean) -> Unit) {
    val app = LocalApp.current
    val p = app.progress
    val shot = SignsShot.rung
    val maxRung = SignsRung.entries.lastIndex
    var prog by remember {
        mutableStateOf(
            if (shot != null) LadderProgress((shot - 1).coerceIn(0, maxRung), passedMask = (1 shl (shot - 1).coerceIn(0, maxRung)) - 1)
            else readLadderProgress(p, "signs_rung", maxRung)
        )
    }
    val rung = SignsRung.entries[prog.rung.coerceIn(0, maxRung)]
    val visits = SignsShot.solved ?: p.level("signs_rung_n${prog.rung}")
    val puzzle = remember(rung, visits) { SignsPath.puzzle(rung, visits) }
    LogicBoardShell(
        key = puzzle,
        rows = puzzle.rows, cols = puzzle.cols, start = puzzle.start,
        prefix = "signs_rung", prog = prog, onProg = { prog = it }, shot = shot != null,
        visits = visits, maxRung = maxRung, area = area, miss = miss, done = done,
        intro = puzzle.spoken,
        played = SignsShot.played,
        card = { h ->
            if (rung == SignsRung.YES_NO) RuleCards(listOf(SignRule(com.zeronolidge.speechapp.logic.SignColor.BLUE, Cmd.UP)), question = true, height = h)
            else RuleCards(puzzle.rules, question = false, height = h)
        },
        drawExtras = { cs ->
            for (rs in puzzle.ruleStones) {
                val ctr = Offset((rs.cell.col + 0.5f) * cs, (rs.cell.row + 0.5f) * cs)
                drawRuleStone(ctr, cs, signColor(rs.color), rs.free)
            }
            puzzle.asked?.let { a ->
                val ctr = Offset((a.col + 0.5f) * cs, (a.row + 0.5f) * cs)
                drawRuleStone(ctr, cs, signColor(puzzle.askedColor), false)
                // The stone Rory asks about: a soft ring.
                drawOval(Color(0xFFFFF6E3), ctr - Offset(cs * 0.47f, cs * 0.38f), Size(cs * 0.94f, cs * 0.76f), style = Stroke(cs * 0.045f))
            }
            puzzle.yes?.let { drawCheckOrX(Offset((it.col + 0.5f) * cs, (it.row + 0.5f) * cs - cs * 0.04f), cs, true) }
            puzzle.no?.let { drawCheckOrX(Offset((it.col + 0.5f) * cs, (it.row + 0.5f) * cs - cs * 0.04f), cs, false) }
            puzzle.goal?.let { g ->
                drawFlower(FlowerSpec(FlowerKind.DAISY), Offset((g.col + 0.5f) * cs, (g.row + 0.5f) * cs - cs * 0.06f), cs * 0.26f)
            }
        },
        stones = puzzle.stones,
        scenerySalt = 500 + rung.ordinal * 10 + puzzle.variant,
        run = { plan ->
            when (val o = SignsPath.run(puzzle, plan)) {
                is SignsOutcome.Won -> Triple(
                    o.path,
                    EndState(
                        true, false,
                        if (rung == SignsRung.YES_NO) (if (puzzle.answerYes) SignsPath.YES_LINE else SignsPath.NO_LINE) else null,
                        true,
                    ),
                    true,
                )
                is SignsOutcome.Stopped -> {
                    val line = when (o.why) {
                        SignsStopWhy.RULE -> o.rule?.let { SignsPath.ruleLine(it) }
                        SignsStopWhy.WRONG_ANSWER -> SignsPath.WRONG_ANSWER_LINE
                        SignsStopWhy.SHORT -> SignsPath.SHORT_LINE
                        SignsStopWhy.BUMP -> null
                        SignsStopWhy.MISSED_SIGNS -> SignsPath.MISSED_SIGNS_LINE
                    }
                    Triple(o.path, EndState(false, true, line, SignsPath.isRealAttempt(puzzle, plan, o)), false)
                }
            }
        },
        landedLine = { c ->
            val rs = puzzle.ruleStoneAt(c)
            if (rs != null && rs.free) SignsPath.freeLine(rs.color) else null
        },
        praise = {
            if (rung == SignsRung.YES_NO) SignsPath.WIN_LINES[1] else SignsPath.WIN_LINES[(prog.rung + visits) % SignsPath.WIN_LINES.size]
        },
    )
}

@Composable
private fun LogicBoardShell(
    key: Any,
    rows: Int, cols: Int, start: Cell,
    stones: Set<Cell>,
    scenerySalt: Int,
    prefix: String,
    prog: LadderProgress,
    onProg: (LadderProgress) -> Unit,
    shot: Boolean,
    visits: Int,
    maxRung: Int,
    area: String,
    miss: () -> Unit,
    done: (Boolean) -> Unit,
    intro: String,
    played: Boolean,
    card: @Composable (Dp) -> Unit,
    drawExtras: androidx.compose.ui.graphics.drawscope.DrawScope.(Float) -> Unit,
    run: (List<Cmd>) -> Triple<List<Cell>, EndState, Boolean>,
    praise: () -> String,
    landedLine: (Cell) -> String? = { null },
) {
    val app = LocalApp.current
    val p = app.progress
    val scope = rememberCoroutineScope()
    val program = remember(key) { mutableStateListOf<Cmd>() }
    var running by remember(key) { mutableStateOf(false) }
    var won by remember(key) { mutableStateOf(false) }
    var tried by remember(key) { mutableStateOf(false) }
    var question by remember(key) { mutableStateOf(false) }
    var finished by remember(key) { mutableStateOf(false) }
    val prints = remember(key) { mutableStateListOf<Pair<Cell, Cmd>>() }
    val rx = remember(key) { Animatable(start.col.toFloat()) }
    val ry = remember(key) { Animatable(start.row.toFloat()) }
    val hop = remember(key) { Animatable(0f) }
    var pos by remember(key) { mutableStateOf(start) }

    fun persist(np: LadderProgress) {
        if (shot) return
        writeLadderProgress(p, prefix, np)
    }

    fun go() {
        if (running || won || program.isEmpty()) return
        running = true
        question = false
        val plan = program.toList()
        scope.launch {
            // Back to the start, then hop the plan.
            rx.snapTo(start.col.toFloat()); ry.snapTo(start.row.toFloat()); pos = start
            prints.clear()
            delay(200)
            val (path, end, _) = run(plan)
            for (i in 1 until path.size) {
                val c = path[i]
                launch { rx.animateTo(c.col.toFloat(), tween(250, easing = LinearEasing)) }
                launch { ry.animateTo(c.row.toFloat(), tween(250, easing = LinearEasing)) }
                hop.animateTo(1f, tween(125, easing = FastOutSlowInEasing))
                hop.animateTo(0f, tween(125, easing = FastOutSlowInEasing))
                prints += path[i - 1] to plan[i - 1]
                pos = c
                landedLine(c)?.let { app.speaker.say(it); delay(1900) }
            }
            if (end.won) {
                won = true
                if (!finished) {
                    finished = true
                    persist(prog.solved(!tried, maxRung = maxRung))
                    if (!shot) p.setLevel("${prefix}_n${prog.rung}", visits + 1)
                    if (end.say != null) { app.speaker.say(end.say); delay(1700) }
                    delay(250)
                    app.reward(area, praise()) { done(false) }
                }
            } else {
                question = true
                if (end.say != null) app.speaker.say(end.say)
                if (end.real) {
                    tried = true
                    miss()
                    val np = prog.missed()
                    persist(np)
                    onProg(prog.copy(easy = np.easy, misses = np.misses))
                }
                running = false
            }
        }
    }

    LaunchedEffect(key) {
        app.speaker.say(intro)
        if (program.isEmpty() && RoryGameShot.plan.isNotEmpty()) program.addAll(RoryGameShot.plan)
        if (played) {
            delay(1200)
            go()
        }
    }

    val enabled = !running && !won
    fun addCmd(cmd: Cmd) {
        if (!enabled || program.size >= 10) return
        program += cmd
        question = false
        app.speaker.say(RoryGames.line(cmd))
    }
    fun undo() {
        if (enabled && program.isNotEmpty()) {
            program.removeAt(program.lastIndex)
            question = false
        }
    }
    val goEnabled = enabled && program.isNotEmpty()

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val phone = maxWidth < 600.dp
        val screenH = maxHeight
        val tight = screenH < 480.dp
        val strip: @Composable () -> Unit = {
            LadderStrip(program, 10, false, -1, false, if (phone) 40.dp else if (tight) 46.dp else 60.dp, oneRow = !phone && tight, onSlot = {})
        }
        val boardArea: @Composable (Modifier) -> Unit = { m ->
            Column(m, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)) {
                card(if (phone || tight) 52.dp else 76.dp)
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    val cell = minOf(maxWidth / cols, maxHeight / rows)
                    LogicBoard(rows, cols, stones, scenerySalt, cell, pos, rx.value, ry.value, hop.value, prints, question, won, drawExtras)
                }
            }
        }
        if (phone) {
            val btn = minOf(maxWidth / 5f, 76.dp)
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                boardArea(Modifier.fillMaxWidth().weight(1f))
                strip()
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    LadderCross(btn, enabled) { addCmd(it) }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        UndoButton(52.dp, enabled && program.isNotEmpty()) { undo() }
                        PaperArrowButton(Kid.good, size = 80.dp, arrowColor = Color.White, enabled = goEnabled) { go() }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        } else {
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                boardArea(Modifier.weight(1f).fillMaxHeight())
                Column(Modifier.weight(1.05f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    strip()
                    Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        LadderCross(if (tight) 64.dp else 88.dp, enabled) { addCmd(it) }
                        val undoGo: @Composable () -> Unit = {
                            UndoButton(60.dp, enabled && program.isNotEmpty()) { undo() }
                            PaperArrowButton(Kid.good, size = 96.dp, arrowColor = Color.White, enabled = goEnabled) { go() }
                        }
                        if (tight) {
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
private fun LogicBoard(
    rows: Int, cols: Int, stones: Set<Cell>, salt: Int, cell: Dp,
    pos: Cell, px: Float, py: Float, hop: Float,
    prints: List<Pair<Cell, Cmd>>, question: Boolean, won: Boolean,
    extras: androidx.compose.ui.graphics.drawscope.DrawScope.(Float) -> Unit,
) {
    val scenery = remember(stones, salt) { if (salt < 500) PathScenery.forOdd(rows, cols, stones, salt) else PathScenery.forFlower(rows, cols, stones, salt) }
    Box(Modifier.size(cell * cols, cell * rows)) {
        Canvas(Modifier.fillMaxSize()) {
            val cs = size.width / cols
            drawRoundRect(Color.White, Offset(-6f, -6f), Size(size.width + 12f, size.height + 12f), CornerRadius(cs * 0.22f))
            drawRoundRect(Color(0xFF8CCB5E), Offset.Zero, size, CornerRadius(cs * 0.18f))
            drawScenery(scenery, cs)
            for (r in 0 until rows) for (c in 0 until cols) {
                val cl = Cell(r, c)
                if (cl !in stones) continue
                val w = cs * 0.80f
                val hh = cs * 0.62f
                val tl = Offset(c * cs + (cs - w) / 2f, r * cs + (cs - hh) / 2f)
                drawOval(Color(0x28000000), tl + Offset(0f, cs * 0.04f), Size(w, hh))
                drawOval(Color.White, tl - Offset(cs * 0.03f, cs * 0.03f), Size(w + cs * 0.06f, hh + cs * 0.06f))
                drawOval(Color(0xFFA8967B), tl + Offset(0f, cs * 0.025f), Size(w, hh))
                drawOval(Color(0xFFD2C0A2), tl, Size(w, hh))
                drawOval(Color(0xFFE6DAC3), tl + Offset(w * 0.14f, hh * 0.12f), Size(w * 0.46f, hh * 0.34f))
            }
            extras(cs)
        }
        val rorySize = cell * 0.72f
        Box(Modifier.offset(x = cell * px + (cell - rorySize) / 2f, y = cell * py + (cell - rorySize) / 2f - cell * 0.10f - cell * 0.18f * hop).size(rorySize)) {
            Critter(Species.ROBOT, Modifier.fillMaxSize(), Color(0xFFFFCC80), animate = false)
        }
        if (question) {
            val qSize = cell * 0.36f
            val qx = (cell * pos.col + cell * 0.62f).coerceAtMost(cell * cols - qSize)
            val qy = (cell * pos.row - cell * 0.22f).coerceAtLeast(0.dp)
            Box(Modifier.offset(qx, qy).size(qSize), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) { drawCircle(Color.White); drawCircle(Color(0xFFF28C28), style = Stroke(size.width * 0.07f)) }
                Text("?", fontSize = (cell.value * 0.24f).sp, fontWeight = FontWeight.Bold, color = Color(0xFFF28C28))
            }
        }
    }
}
