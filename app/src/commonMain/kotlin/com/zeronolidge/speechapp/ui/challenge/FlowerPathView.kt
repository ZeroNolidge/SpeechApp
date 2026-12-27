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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.zeronolidge.speechapp.logic.Cell
import com.zeronolidge.speechapp.logic.Cmd
import com.zeronolidge.speechapp.logic.FlowerOutcome
import com.zeronolidge.speechapp.logic.FlowerPath
import com.zeronolidge.speechapp.logic.FlowerPuzzle
import com.zeronolidge.speechapp.logic.FlowerRequest
import com.zeronolidge.speechapp.logic.FlowerRung
import com.zeronolidge.speechapp.logic.FlowerSize
import com.zeronolidge.speechapp.logic.FlowerSpec
import com.zeronolidge.speechapp.logic.FlowerStopWhy
import com.zeronolidge.speechapp.logic.LadderProgress
import com.zeronolidge.speechapp.logic.PathScenery
import com.zeronolidge.speechapp.logic.PlacedFlower
import com.zeronolidge.speechapp.logic.RoryGames
import com.zeronolidge.speechapp.logic.Species
import com.zeronolidge.speechapp.ui.components.LocalApp
import com.zeronolidge.speechapp.ui.art.Critter
import com.zeronolidge.speechapp.ui.layout.LocalKidLayout
import com.zeronolidge.speechapp.ui.theme.Kid
import com.zeronolidge.speechapp.ui.components.PaperArrowButton
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.min

/** Test/screenshot hook for Rory's Flower Path (#test=flower&rung=1..7&picker=1). */
internal val LocalFlowerVaseAdd = androidx.compose.runtime.compositionLocalOf<(FlowerSpec) -> Unit> { {} }

object FlowerPathShot {
    var rung: Int? = null
    var solved: Int? = null
    var picker: Boolean = false
}

@Composable
internal fun FlowerPathView(
    area: String,
    miss: () -> Unit,
    onVaseAdd: (FlowerSpec) -> Unit,
    done: (revealed: Boolean) -> Unit,
) {
    val app = LocalApp.current
    val p = app.progress
    val shot = FlowerPathShot.rung
    val maxRung = FlowerRung.entries.lastIndex
    var prog by remember {
        mutableStateOf(
            if (shot != null) LadderProgress((shot - 1).coerceIn(0, maxRung), passedMask = (1 shl (shot - 1).coerceIn(0, maxRung)) - 1)
            else readLadderProgress(p, "flower_rung", maxRung)
        )
    }
    val rung = FlowerRung.entries[prog.rung.coerceIn(0, maxRung)]
    val visits = FlowerPathShot.solved ?: p.level("flower_rung_n${prog.rung}")
    val puzzle = remember(rung, visits) { FlowerPath.puzzle(rung, visits) }

    val program = remember(puzzle) { mutableStateListOf<Cmd>() }
    var running by remember(puzzle) { mutableStateOf(false) }
    var won by remember(puzzle) { mutableStateOf(false) }
    var tried by remember(puzzle) { mutableStateOf(false) }
    var bumpAt by remember(puzzle) { mutableStateOf<Cell?>(null) }

    // Picked flower cells (shown gray with drawn gray checkmark)
    val pickedCells = remember(puzzle) { mutableStateListOf<Cell>() }
    // Rung 6 (Baskets) state
    var roryStart by remember(puzzle) { mutableStateOf(puzzle.start) }
    var pendingBasket by remember(puzzle) { mutableStateOf<PlacedFlower?>(null) }
    val bigBasket = remember(puzzle) { mutableStateListOf<FlowerSpec>() }
    val smallBasket = remember(puzzle) { mutableStateListOf<FlowerSpec>() }

    val rx = remember(puzzle) { Animatable(puzzle.start.col.toFloat()) }
    val ry = remember(puzzle) { Animatable(puzzle.start.row.toFloat()) }
    val hop = remember(puzzle) { Animatable(0f) }
    val scope = rememberCoroutineScope()

    fun persist(np: LadderProgress) {
        if (shot != null) return
        writeLadderProgress(p, "flower_rung", np)
        p.setLevel("flower_rung_n${prog.rung}", p.level("flower_rung_n${prog.rung}") + 1)
    }

    fun finish(easy: Boolean) {
        won = true
        persist(prog.solved(easy, maxRung = maxRung))
        val praise = FlowerPath.WIN_LINES[(prog.rung + visits) % FlowerPath.WIN_LINES.size]
        app.reward(area, praise) { done(false) }
    }

    fun calmMiss(realAttempt: Boolean) {
        tried = true
        if (realAttempt) {
            miss()
            val np = prog.missed()
            persist(np)
            prog = prog.copy(easy = np.easy, misses = np.misses)
        }
        scope.launch {
            delay(500)
            bumpAt = null
            rx.snapTo(roryStart.col.toFloat())
            ry.snapTo(roryStart.row.toFloat())
            if (rung != FlowerRung.BASKETS) pickedCells.clear()
            running = false
        }
    }

    fun go() {
        if (running || won || pendingBasket != null || program.isEmpty()) return
        running = true
        bumpAt = null
        val plan = program.toList()
        scope.launch {
            val outcome = FlowerPath.run(puzzle, plan, from = roryStart, alreadySorted = pickedCells.toSet())
            var countSpoken = 0
            for (i in 1 until outcome.trace.size) {
                val c = outcome.trace[i]
                launch { rx.animateTo(c.col.toFloat(), tween(250, easing = LinearEasing)) }
                launch { ry.animateTo(c.row.toFloat(), tween(250, easing = LinearEasing)) }
                hop.animateTo(1f, tween(125, easing = FastOutSlowInEasing))
                hop.animateTo(0f, tween(125, easing = FastOutSlowInEasing))
                val pickedHere = outcome.picked.firstOrNull { it.cell == c }
                if (pickedHere != null && c !in pickedCells) {
                    pickedCells += c
                    onVaseAdd(pickedHere.spec)
                    countSpoken++
                    app.speaker.say(FlowerPath.flowerName(pickedHere.spec.kind))
                    if (rung == FlowerRung.COUNT) {
                        delay(420)
                        app.speaker.say(FlowerPath.countWord(countSpoken))
                    }
                    delay(220)
                }
            }
            when (outcome) {
                is FlowerOutcome.Won -> {
                    delay(350)
                    finish(!tried)
                }
                is FlowerOutcome.PickedForBasket -> {
                    // Rung 6: Rory stays on this stone and waits for the child to tap the big or small basket.
                    roryStart = outcome.flower.cell
                    pendingBasket = outcome.flower
                    program.clear()
                    running = false
                }
                is FlowerOutcome.Stopped -> {
                    bumpAt = outcome.bumped
                    when (outcome.why) {
                        FlowerStopWhy.WRONG_FLOWER -> app.speaker.say(FlowerPath.WRONG_FLOWER_LINE)
                        FlowerStopWhy.WRONG_ORDER -> app.speaker.say(FlowerPath.WRONG_ORDER_LINE)
                        FlowerStopWhy.SHORT -> app.speaker.say(FlowerPath.SHORT_LINE)
                        FlowerStopWhy.OFF_PATH -> {}
                    }
                    calmMiss(FlowerPath.isRealAttempt(puzzle, plan, outcome))
                }
            }
        }
    }

    fun pickBasket(chosen: FlowerSize) {
        val held = pendingBasket ?: return
        if (held.spec.size == chosen) {
            if (chosen == FlowerSize.BIG) {
                bigBasket += held.spec
                app.speaker.say(FlowerPath.BIG_BASKET_LINE)
            } else {
                smallBasket += held.spec
                app.speaker.say(FlowerPath.SMALL_BASKET_LINE)
            }
            pendingBasket = null
            if (pickedCells.size >= puzzle.flowers.size) {
                scope.launch {
                    delay(450)
                    finish(!tried)
                }
            }
        } else {
            // Gentle calm prompt, no failure sound
            app.speaker.say(FlowerPath.TRY_OTHER_BASKET)
        }
    }

    LaunchedEffect(puzzle) {
        app.speaker.say(puzzle.spoken)
    }

    val enabled = !running && !won && pendingBasket == null
    fun addCmd(cmd: Cmd) {
        if (!enabled || program.size >= puzzle.maxSlots) return
        program += cmd
    }
    fun undo() {
        if (enabled && program.isNotEmpty()) program.removeAt(program.lastIndex)
    }

    val goEnabled = enabled && program.isNotEmpty()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val phone = maxWidth < 600.dp
        val screenH = maxHeight
        val tight = screenH < 480.dp
        val strip: @Composable () -> Unit = {
            LadderStrip(
                program = program,
                slotsIn = puzzle.maxSlots,
                repeat = false,
                ringIndex = -1,
                tappable = false,
                slotIn = if (phone) 40.dp else if (tight) 46.dp else 60.dp,
                oneRow = !phone && tight,
                onSlot = {},
            )
        }
        val boardArea: @Composable (Modifier) -> Unit = { m ->
            Column(m, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically)) {
                if (rung != FlowerRung.BASKETS) {
                    FlowerRequestCard(puzzle, compact = tight)
                }
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    val cell = minOf(maxWidth / puzzle.cols, maxHeight / puzzle.rows)
                    FlowerBoardCanvas(puzzle, cell, bumpAt, pickedCells.toSet(), rx.value, ry.value, hop.value)
                }
                if (rung == FlowerRung.BASKETS) {
                    FlowerBasketsRow(puzzle.flowers.first().spec, bigBasket, smallBasket, pendingBasket != null, compact = tight, onPick = ::pickBasket)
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
private fun FlowerBoardCanvas(
    pz: FlowerPuzzle,
    cell: Dp,
    bumpAt: Cell?,
    pickedCells: Set<Cell>,
    px: Float,
    py: Float,
    hop: Float,
) {
    val scenery = remember(pz) { PathScenery.forFlower(pz.rows, pz.cols, pz.stones, pz.rung.ordinal * 10 + pz.variant) }
    val bw = cell * pz.cols
    val bh = cell * pz.rows

    Box(Modifier.size(bw, bh)) {
        Canvas(Modifier.fillMaxSize()) {
            val cs = size.width / pz.cols
            // Green grass board matching Path
            drawRoundRect(Color(0xFF7EC850), Offset.Zero, size, CornerRadius(cs * 0.24f))
            drawRoundRect(Color.White, Offset.Zero, size, CornerRadius(cs * 0.24f), style = Stroke(cs * 0.045f))

            // Scenery (NO decorative flowers — only clover, ferns, butterfly, grass patches, sleeping snake)
            drawScenery(scenery, cs)

            // Stones (solid + B85 sunken pale stones)
            for (r in 0 until pz.rows) {
                for (c in 0 until pz.cols) {
                    val cl = Cell(r, c)
                    if (cl !in pz.stones) continue
                    val w = cs * 0.80f
                    val hh = cs * 0.62f
                    val tl = Offset(c * cs + (cs - w) / 2f, r * cs + (cs - hh) / 2f)
                    if (cl in pz.pale) {
                        drawPaleStone(tl, w, hh, cs, r * 7 + c)
                    } else {
                        drawOval(Color(0x28000000), tl + Offset(0f, cs * 0.04f), Size(w, hh))
                        drawOval(Color.White, tl - Offset(cs * 0.03f, cs * 0.03f), Size(w + cs * 0.06f, hh + cs * 0.06f))
                        drawOval(Color(0xFFA8967B), tl + Offset(0f, cs * 0.025f), Size(w, hh))
                        drawOval(Color(0xFFD2C0A2), tl, Size(w, hh))
                        drawOval(Color(0xFFE6DAC3), tl + Offset(w * 0.14f, hh * 0.12f), Size(w * 0.46f, hh * 0.34f))
                    }
                }
            }

            // Flowers sitting on their stones
            for (fl in pz.flowers) {
                val ctr = Offset((fl.cell.col + 0.5f) * cs, (fl.cell.row + 0.5f) * cs)
                drawFlower(fl.spec, ctr, cs * 0.36f, picked = fl.cell in pickedCells)
            }

            // Gentle bump ring if off-path
            if (bumpAt != null) {
                val ctr = Offset((bumpAt.col + 0.5f) * cs, (bumpAt.row + 0.5f) * cs)
                drawCircle(Color(0xFF3E342A).copy(alpha = 0.25f), cs * 0.28f, ctr, style = Stroke(cs * 0.06f))
            }
        }

        // Rory standing on his current stone
        val rorySize = cell * 0.72f
        val xOff = cell * px + (cell - rorySize) / 2f
        val yOff = cell * py + (cell - rorySize) / 2f - cell * 0.10f - cell * 0.18f * hop
        Box(Modifier.offset(x = xOff, y = yOff).size(rorySize)) {
            Critter(Species.ROBOT, Modifier.fillMaxSize(), Color(0xFFFFCC80), animate = false)
        }
    }
}
