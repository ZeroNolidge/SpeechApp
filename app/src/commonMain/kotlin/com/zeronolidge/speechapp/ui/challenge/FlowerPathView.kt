package com.zeronolidge.speechapp.ui.challenge

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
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
import com.zeronolidge.speechapp.logic.FlowerOutcome
import com.zeronolidge.speechapp.logic.FlowerPath
import com.zeronolidge.speechapp.logic.FlowerPuzzle
import com.zeronolidge.speechapp.logic.FlowerRung
import com.zeronolidge.speechapp.logic.FlowerSize
import com.zeronolidge.speechapp.logic.FlowerSpec
import com.zeronolidge.speechapp.logic.FlowerStopWhy
import com.zeronolidge.speechapp.logic.LadderProgress
import com.zeronolidge.speechapp.logic.PathScenery
import com.zeronolidge.speechapp.logic.PlacedFlower
import com.zeronolidge.speechapp.logic.Species
import com.zeronolidge.speechapp.ui.art.Critter
import com.zeronolidge.speechapp.ui.components.LocalApp
import com.zeronolidge.speechapp.ui.components.PaperArrowButton
import com.zeronolidge.speechapp.ui.theme.Kid
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal val LocalFlowerVaseAdd = androidx.compose.runtime.compositionLocalOf<(FlowerSpec) -> Unit> { {} }

/** Test/screenshot hook for Rory's Flower Path (#test=FLOWER_PATH&rung=1..7&picker=1&stage=start|mid|wrong|win). */
object FlowerPathShot {
    var rung: Int? = null
    var solved: Int? = null
    var picker: Boolean = false
    var stage: String? = null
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
    val stage = FlowerPathShot.stage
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
    var question by remember(puzzle) { mutableStateOf(false) }
    var finished by remember(puzzle) { mutableStateOf(false) }
    var idleTick by remember(puzzle) { mutableStateOf(0) }
    var idleHintsShown by remember(puzzle) { mutableStateOf(0) }
    val hintPulse = remember(puzzle) { Animatable(0f) }
    fun bumpIdle() { idleTick++ }

    // Picked / sorted flower cells (shown gray with drawn gray checkmark)
    val pickedCells = remember(puzzle) { mutableStateListOf<Cell>() }
    // Rung 6 (Baskets) state: no basket tap — one basket glows steadily as the active target.
    var roryStart by remember(puzzle) { mutableStateOf(puzzle.start) }
    var targetSize by remember(puzzle) {
        mutableStateOf(if (rung == FlowerRung.BASKETS) FlowerPath.nextBasketTarget(puzzle, emptySet()) else null)
    }
    val bigBasket = remember(puzzle) { mutableStateListOf<FlowerSpec>() }
    val smallBasket = remember(puzzle) { mutableStateListOf<FlowerSpec>() }

    // Short arc/fall animation when a flower drops into the glowing basket on Rung 6
    var flyingFlower by remember(puzzle) { mutableStateOf<PlacedFlower?>(null) }
    val flyT = remember(puzzle) { Animatable(0f) }

    val rx = remember(puzzle) { Animatable(puzzle.start.col.toFloat()) }
    val ry = remember(puzzle) { Animatable(puzzle.start.row.toFloat()) }
    val hop = remember(puzzle) { Animatable(0f) }
    val scope = rememberCoroutineScope()

    // Deterministic screenshot stages for Rung 6 verification
    LaunchedEffect(puzzle, stage) {
        if (rung == FlowerRung.BASKETS && stage != null) {
            val firstBig = puzzle.flowers.firstOrNull { it.spec.size == FlowerSize.BIG }
            val firstSmall = puzzle.flowers.firstOrNull { it.spec.size == FlowerSize.SMALL }
            when (stage) {
                "mid" -> if (firstBig != null) {
                    pickedCells.clear(); pickedCells += firstBig.cell
                    bigBasket.clear(); bigBasket += firstBig.spec
                    smallBasket.clear()
                    roryStart = firstBig.cell
                    rx.snapTo(firstBig.cell.col.toFloat())
                    ry.snapTo(firstBig.cell.row.toFloat())
                    targetSize = FlowerPath.nextBasketTarget(puzzle, pickedCells.toSet(), firstBig.spec.size)
                }
                "wrong" -> if (firstSmall != null) {
                    pickedCells.clear(); bigBasket.clear(); smallBasket.clear()
                    targetSize = FlowerSize.BIG
                    rx.snapTo(firstSmall.cell.col.toFloat())
                    ry.snapTo(firstSmall.cell.row.toFloat())
                    question = true
                }
                "win" -> {
                    pickedCells.clear(); bigBasket.clear(); smallBasket.clear()
                    puzzle.flowers.forEach { fl ->
                        pickedCells += fl.cell
                        if (fl.spec.size == FlowerSize.BIG) bigBasket += fl.spec else smallBasket += fl.spec
                    }
                    val last = puzzle.flowers.last()
                    rx.snapTo(last.cell.col.toFloat())
                    ry.snapTo(last.cell.row.toFloat())
                    targetSize = null
                    won = true
                }
            }
        }
    }

    fun persist(np: LadderProgress) {
        if (shot != null) return
        writeLadderProgress(p, "flower_rung", np)
    }

    fun finish(easy: Boolean) {
        if (finished) return
        finished = true
        won = true
        targetSize = null
        persist(prog.solved(easy, maxRung = maxRung))
        if (shot == null) p.setLevel("flower_rung_n${prog.rung}", visits + 1)
        val praise = FlowerPath.WIN_LINES[(prog.rung + visits) % FlowerPath.WIN_LINES.size]
        app.reward(area, praise) { done(false) }
    }

    fun calmMiss(realAttempt: Boolean, pauseMs: Long = 500L) {
        tried = true
        if (realAttempt) {
            miss()
            val np = prog.missed()
            persist(np)
            prog = prog.copy(easy = np.easy, misses = np.misses)
        }
        scope.launch {
            delay(pauseMs)
            bumpAt = null
            question = false
            rx.snapTo(roryStart.col.toFloat())
            ry.snapTo(roryStart.row.toFloat())
            if (rung != FlowerRung.BASKETS) pickedCells.clear()
            running = false
        }
    }

    suspend fun animateDropIntoBasket(fl: PlacedFlower) {
        flyingFlower = fl
        flyT.snapTo(0f)
        flyT.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        flyingFlower = null
        if (fl.spec.size == FlowerSize.BIG) bigBasket += fl.spec else smallBasket += fl.spec
    }

    fun go() {
        if (running || won || program.isEmpty()) return
        bumpIdle()
        running = true
        bumpAt = null
        question = false
        val plan = program.toList()
        scope.launch {
            val outcome = FlowerPath.run(
                puzzle,
                plan,
                from = roryStart,
                alreadySorted = pickedCells.toSet(),
                targetSize = targetSize,
            )
            var countSpoken = 0
            for (i in 1 until outcome.trace.size) {
                val c = outcome.trace[i]
                launch { rx.animateTo(c.col.toFloat(), tween(250, easing = LinearEasing)) }
                launch { ry.animateTo(c.row.toFloat(), tween(250, easing = LinearEasing)) }
                hop.animateTo(1f, tween(125, easing = FastOutSlowInEasing))
                hop.animateTo(0f, tween(125, easing = FastOutSlowInEasing))
                if (rung != FlowerRung.BASKETS) {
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
            }
            when (outcome) {
                is FlowerOutcome.SortedIntoBasket -> {
                    val fl = outcome.flower
                    pickedCells += fl.cell
                    animateDropIntoBasket(fl)
                    app.speaker.say(FlowerPath.sortedLine(fl.spec.kind, fl.spec.size))
                    roryStart = fl.cell
                    program.clear()
                    val next = FlowerPath.nextBasketTarget(puzzle, pickedCells.toSet(), fl.spec.size)
                    targetSize = next
                    if (next != null) {
                        // Aida: after the sorted line, announce the next target ("Now fill the ... basket!"),
                        // whether or not the target switched.
                        app.speaker.then(FlowerPath.nowFillBasketLine(next))
                    }
                    running = false
                }
                is FlowerOutcome.Won -> {
                    if (rung == FlowerRung.BASKETS) {
                        val fl = outcome.picked.lastOrNull()
                        if (fl != null && fl.cell !in pickedCells) {
                            pickedCells += fl.cell
                            animateDropIntoBasket(fl)
                            app.speaker.say(FlowerPath.sortedLine(fl.spec.kind, fl.spec.size))
                            delay(550)
                        }
                    } else {
                        delay(350)
                    }
                    finish(!tried)
                }
                is FlowerOutcome.Stopped -> {
                    bumpAt = outcome.bumped
                    when (outcome.why) {
                        FlowerStopWhy.WRONG_SIZE -> {
                            question = true
                            val wf = outcome.wrongFlower
                            if (wf != null) app.speaker.say(FlowerPath.wrongSizeLine(wf.spec.kind, wf.spec.size))
                            calmMiss(FlowerPath.isRealAttempt(puzzle, plan, outcome), pauseMs = 1150L)
                        }
                        FlowerStopWhy.WRONG_FLOWER -> {
                            app.speaker.say(FlowerPath.WRONG_FLOWER_LINE)
                            calmMiss(FlowerPath.isRealAttempt(puzzle, plan, outcome))
                        }
                        FlowerStopWhy.WRONG_ORDER -> {
                            app.speaker.say(FlowerPath.WRONG_ORDER_LINE)
                            calmMiss(FlowerPath.isRealAttempt(puzzle, plan, outcome))
                        }
                        FlowerStopWhy.SHORT -> {
                            app.speaker.say(FlowerPath.SHORT_LINE)
                            calmMiss(FlowerPath.isRealAttempt(puzzle, plan, outcome))
                        }
                        FlowerStopWhy.OFF_PATH -> {
                            calmMiss(FlowerPath.isRealAttempt(puzzle, plan, outcome))
                        }
                    }
                }
            }
        }
    }

    fun currentGoalLine(): String = if (rung == FlowerRung.BASKETS) {
        val t = targetSize ?: FlowerSize.BIG
        if (pickedCells.isEmpty()) "${puzzle.spoken} ${FlowerPath.fillBasketLine(t)}"
        else FlowerPath.fillBasketLine(t)
    } else puzzle.spoken

    LaunchedEffect(puzzle) {
        if (stage != null) return@LaunchedEffect
        app.speaker.say(currentGoalLine())
    }

    LaunchedEffect(puzzle, idleTick, running, won) {
        if (running || won || shot != null || stage != null || idleHintsShown >= 2) return@LaunchedEffect
        val firstWait = if (idleHintsShown == 0) 8_000L else 12_000L
        delay(firstWait)
        if (running || won) return@LaunchedEffect
        idleHintsShown++
        app.speaker.say(currentGoalLine())
        repeat(3) {
            hintPulse.animateTo(1f, tween(550, easing = FastOutSlowInEasing))
            hintPulse.animateTo(0f, tween(550, easing = FastOutSlowInEasing))
        }
        if (idleHintsShown < 2 && !running && !won) {
            delay(8_700L)
            if (!running && !won) {
                idleHintsShown++
                app.speaker.say(currentGoalLine())
                repeat(3) {
                    hintPulse.animateTo(1f, tween(550, easing = FastOutSlowInEasing))
                    hintPulse.animateTo(0f, tween(550, easing = FastOutSlowInEasing))
                }
            }
        }
    }

    val enabled = !running && !won
    fun addCmd(cmd: Cmd) {
        if (!enabled || program.size >= puzzle.maxSlots) return
        bumpIdle()
        program += cmd
    }
    fun undo() {
        if (enabled && program.isNotEmpty()) {
            bumpIdle()
            program.removeAt(program.lastIndex)
        }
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
                slotIn = if (phone) 40.dp else if (tight && rung == FlowerRung.BASKETS) 38.dp else if (tight) 46.dp else 56.dp,
                oneRow = !phone && tight,
                onSlot = {},
            )
        }
        val basketsView: @Composable () -> Unit = {
            Box(Modifier.clickable(enabled = enabled) { bumpIdle(); app.speaker.say(currentGoalLine()) }) {
                FlowerBasketsRow(
                    emblemFlower = puzzle.flowers.first().spec,
                    bigFlowers = bigBasket,
                    smallFlowers = smallBasket,
                    activeTarget = targetSize,
                    compact = tight,
                    hintPulse = hintPulse.value,
                )
            }
        }
        val boardCanvasBox: @Composable (Modifier) -> Unit = { m ->
            BoxWithConstraints(m, contentAlignment = Alignment.Center) {
                val cell = minOf(maxWidth / puzzle.cols, maxHeight / puzzle.rows)
                FlowerBoardCanvas(
                    pz = puzzle,
                    cell = cell,
                    bumpAt = bumpAt,
                    question = question,
                    pickedCells = pickedCells.toSet(),
                    px = rx.value,
                    py = ry.value,
                    hop = hop.value,
                    flyingFlower = flyingFlower,
                    flyT = flyT.value,
                    flyRight = !phone,
                )
            }
        }
        if (phone) {
            val btn = minOf(maxWidth / 5f, 76.dp)
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                // Portrait: baskets sit ABOVE the board in the request-card slot (never on bottom edge)
                if (rung == FlowerRung.BASKETS) basketsView() else Box(Modifier.clickable(enabled = enabled) { bumpIdle(); app.speaker.say(currentGoalLine()) }) { FlowerRequestCard(puzzle, compact = false) }
                boardCanvasBox(Modifier.fillMaxWidth().weight(1f))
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
                Column(
                    Modifier.weight(1f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                ) {
                    if (rung != FlowerRung.BASKETS) Box(Modifier.clickable(enabled = enabled) { bumpIdle(); app.speaker.say(currentGoalLine()) }) { FlowerRequestCard(puzzle, compact = tight) }
                    boardCanvasBox(Modifier.weight(1f).fillMaxWidth())
                }
                Column(
                    Modifier.weight(1.05f).fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(if (tight) 6.dp else 10.dp),
                ) {
                    // Landscape: baskets sit BESIDE the board in the right-hand column above the plan strip
                    if (rung == FlowerRung.BASKETS) basketsView()
                    strip()
                    Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        LadderCross(if (tight && rung == FlowerRung.BASKETS) 48.dp else if (tight) 58.dp else 84.dp, enabled) { addCmd(it) }
                        val undoGo: @Composable () -> Unit = {
                            UndoButton(if (tight) 52.dp else 60.dp, enabled && program.isNotEmpty()) { undo() }
                            PaperArrowButton(Kid.good, size = if (tight) 80.dp else 94.dp, arrowColor = Color.White, enabled = goEnabled) { go() }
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
    question: Boolean,
    pickedCells: Set<Cell>,
    px: Float,
    py: Float,
    hop: Float,
    flyingFlower: PlacedFlower?,
    flyT: Float,
    flyRight: Boolean,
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

            // Scenery (no decorative flowers, no snake, at most 1 butterfly)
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

            // Short parabolic arc animation for a flower dropping into the active basket
            if (flyingFlower != null) {
                val start = Offset((flyingFlower.cell.col + 0.5f) * cs, (flyingFlower.cell.row + 0.5f) * cs)
                val target = if (flyRight) Offset(size.width + cs * 0.45f, cs * 0.25f) else Offset(size.width * 0.5f, -cs * 0.45f)
                val t = flyT.coerceIn(0f, 1f)
                val arcLift = -4f * t * (1f - t) * cs * 0.85f
                val cur = Offset(
                    start.x + (target.x - start.x) * t,
                    start.y + (target.y - start.y) * t + arcLift,
                )
                drawFlower(flyingFlower.spec, cur, cs * 0.36f * (1f - 0.22f * t))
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

        // Confused "?" bubble: straight above Rory's head, centered on him, kept inside the board,
        // and kept clear of a flower on the stone directly above him (Ruby, rung 6 review).
        if (question) {
            val orange = Color(0xFFE67E22)
            var qSize = cell * 0.36f
            val cx = cell * px + cell / 2f
            // Top of Rory's antenna ball (art y ~12.5 of 100, +OY 15; box top yOff, u = rorySize/100).
            val antennaTop = yOff + rorySize * 0.275f
            val gap = cell * 0.03f
            // Lowest point of a flower on the stone directly above Rory, if any.
            val above = pz.flowers.firstOrNull {
                it.cell.row == kotlin.math.round(py).toInt() - 1 && it.cell.col == kotlin.math.round(px).toInt()
            }
            var limitTop = 2.dp
            if (above != null) {
                val scale = when (above.spec.size) {
                    FlowerSize.BIG -> 1.18f
                    FlowerSize.SMALL -> 0.66f
                    else -> 1.0f
                }
                val r = cell * 0.36f * scale
                val cyA = cell * (above.cell.row + 0.5f)
                val bottom = if (above.spec.kind == FlowerKind.SNOWDROP) cyA + r * 0.95f else cyA + r * 0.82f
                limitTop = bottom + gap
            }
            var qy = antennaTop - gap - qSize
            if (qy < limitTop) {
                // Not enough room above (top row, or a flower above): shrink to fit rather than
                // slide down onto a side neighbour, down to a readable minimum.
                val room = antennaTop - gap - limitTop
                if (room < qSize) qSize = maxOf(room, cell * 0.24f)
                qy = antennaTop - gap - qSize
                if (qy < limitTop) qy = limitTop
            }
            val qx = (cx - qSize / 2f).coerceIn(2.dp, bw - qSize - 2.dp)
            Box(Modifier.offset(qx, qy).size(qSize)) {
                Canvas(Modifier.fillMaxSize()) {
                    drawCircle(Color.White)
                    drawCircle(orange, style = Stroke(size.width * 0.07f))
                }
                Text(
                    "?",
                    Modifier.align(Alignment.Center),
                    fontSize = (qSize.value * 0.66f).sp,
                    fontWeight = FontWeight.Bold,
                    color = orange,
                )
            }
        }
    }
}
