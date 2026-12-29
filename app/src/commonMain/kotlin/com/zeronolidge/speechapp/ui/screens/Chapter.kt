package com.zeronolidge.speechapp.ui.screens

import com.zeronolidge.speechapp.logic.SetPiece

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.drawWithContent
import com.zeronolidge.speechapp.logic.Challenge
import com.zeronolidge.speechapp.logic.Cosmetic
import com.zeronolidge.speechapp.logic.Feeling
import com.zeronolidge.speechapp.logic.Friend
import com.zeronolidge.speechapp.logic.Land
import com.zeronolidge.speechapp.logic.Patterns
import com.zeronolidge.speechapp.logic.Power
import com.zeronolidge.speechapp.logic.Quest
import com.zeronolidge.speechapp.logic.Scene
import com.zeronolidge.speechapp.logic.Species
import com.zeronolidge.speechapp.logic.StoryGen
import com.zeronolidge.speechapp.logic.ReplayPicker
import com.zeronolidge.speechapp.logic.Trail
import com.zeronolidge.speechapp.logic.WordStat
import com.zeronolidge.speechapp.logic.emoji
import com.zeronolidge.speechapp.data.Word
import com.zeronolidge.speechapp.ui.Nav
import com.zeronolidge.speechapp.ui.Screen
import com.zeronolidge.speechapp.ui.art.Critter
import com.zeronolidge.speechapp.ui.art.HeroWithPet
import com.zeronolidge.speechapp.ui.art.Mood
import com.zeronolidge.speechapp.ui.art.Outfit
import com.zeronolidge.speechapp.ui.art.PaperStyle
import com.zeronolidge.speechapp.ui.art.Scenery
import com.zeronolidge.speechapp.ui.art.SetPieceView
import com.zeronolidge.speechapp.ui.art.paperCard
import com.zeronolidge.speechapp.ui.challenge.ChallengeView
import com.zeronolidge.speechapp.ui.challenge.PowerTicks
import com.zeronolidge.speechapp.ui.components.AfterDelay
import com.zeronolidge.speechapp.ui.components.ArrowIcon
import com.zeronolidge.speechapp.ui.components.BackpackMeter
import com.zeronolidge.speechapp.ui.components.GoButton
import com.zeronolidge.speechapp.ui.components.LocalApp
import com.zeronolidge.speechapp.ui.components.wiggleOnTap
import com.zeronolidge.speechapp.ui.components.LocalScreenWidth
import com.zeronolidge.speechapp.ui.components.NameTag
import com.zeronolidge.speechapp.ui.components.Nudge
import com.zeronolidge.speechapp.ui.components.PaperChip
import com.zeronolidge.speechapp.ui.components.PaperIconButton
import com.zeronolidge.speechapp.ui.components.ScreenFrame
import com.zeronolidge.speechapp.ui.components.SpeechBubble
import com.zeronolidge.speechapp.ui.components.popIn
import com.zeronolidge.speechapp.ui.components.peelIn
import com.zeronolidge.speechapp.ui.art.LocalReduceMotion
import com.zeronolidge.speechapp.ui.art.MaxMotionMs
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import kotlinx.coroutines.delay
import com.zeronolidge.speechapp.ui.components.ContinueAction
import com.zeronolidge.speechapp.ui.components.ContinueHost
import com.zeronolidge.speechapp.ui.components.ContinueSize
import com.zeronolidge.speechapp.ui.components.ContinueReserve
import kotlin.random.Random

/** The picture on screen in [phase] (null between pictures). */
private fun pieceOf(quest: com.zeronolidge.speechapp.logic.Quest, phase: Phase): SetPiece? = when (phase) {
    Phase.Intro -> quest.intro.piece
    is Phase.Beat -> quest.beats.getOrNull(phase.index)?.scene?.piece
    is Phase.Twist -> quest.twist.piece
    Phase.Ending -> quest.ending.piece
    Phase.Goodbye -> null
}

private sealed interface Phase {
    data object Intro : Phase
    data class Beat(val index: Int) : Phase
    /** A story moment without a challenge, shown just before beat [before]. */
    data class Twist(val before: Int) : Phase
    data object Ending : Phase
    data object Goodbye : Phase
}

/**
 * One chapter of the trail, about 3 to 5 minutes: meet a friend, get past a few obstacles
 * (each one a little challenge), a twist, a happy ending, and "see you next time" with a new
 * paper piece for the buddy and the stickers earned on the way.
 */
@Composable
fun ChapterScreen(nav: Nav, visit: Land? = null, replay: Boolean = false, replayStop: Int? = null) {
    val app = LocalApp.current
    val p = app.progress
    // "What to practice": a trail stop in a land whose group is off is skipped before it opens.
    val chapter = remember { if (visit == null && !replay) p.skipHiddenStops(); p.chapter }
    val land = remember { visit ?: Trail.landOf(chapter) }
    // Visiting an area already reached is a bonus story: it doesn't move the trail on.
    // A replayed ⭐ stop never moves it on either, even in the land he's in now.
    val bonus = remember { replay || land != Trail.landOf(chapter) }
    // Island story: at a place not fixed yet, Rory's one "before" line opens the story (the first
    // time in this session; see logic/IslandStory.kt).
    val beforeLine = remember {
        if (land !in p.fixedLands && app.islandBeforeSaid.add(land)) com.zeronolidge.speechapp.logic.IslandStory.place(land).before else null
    }
    val quest = remember {
        // A ⭐ replay of a trail stop plays the story that stop played (its tile on the replay
        // card shows that story); a new trail stop never repeats the other stop at its place.
        val trailStop = if (!bonus) Trail.stopOf(chapter) else null
        val plot = replayStop?.let { ReplayPicker.plotFor(it, p.stopPlot(it)) }
        val avoid = trailStop?.let { setOf(ReplayPicker.plotFor(ReplayPicker.sibling(it), p.stopPlot(ReplayPicker.sibling(it))).id) } ?: emptySet()
        StoryGen.make(land, p.storyParams(), Random(Random.nextLong()), mixed = false, plot = plot, avoid = avoid).let { q ->
            if (beforeLine == null) q else q.copy(intro = q.intro.copy(text = beforeLine + " " + q.intro.text))
        }
    }
    var phase by remember { mutableStateOf<Phase>(Phase.Intro) }
    var cheer by remember { mutableStateOf(false) }
    var patternWins by remember { mutableStateOf(0) }
    val piecesBefore = remember { p.pieces.map { it.id }.toSet() }
    var woken by remember { mutableStateOf(false) }
    var fixedNow by remember { mutableStateOf(false) }
    val stickersBefore = remember { p.words.words.keys }
    val species = p.hero ?: Species.KID

    /**
     * Moves the story on from [from]. A step can only move on from itself, so a late or repeated
     * "next" (a second tap, a timer from a step already gone) never skips the step after it.
     */
    fun next(from: Phase) {
        if (from != phase) return
        cheer = false
        phase = when (val ph = phase) {
            Phase.Intro -> Phase.Beat(0)
            is Phase.Beat -> when {
                ph.index + 1 >= quest.beats.size -> Phase.Ending
                // After about 12 minutes of play, the story wraps up after this step: straight to
                // the happy ending (the chapter still counts), then rest.
                app.sessionLong() -> Phase.Ending
                ph.index + 1 == quest.twistBefore -> Phase.Twist(ph.index + 1)
                else -> Phase.Beat(ph.index + 1)
            }
            is Phase.Twist -> Phase.Beat(ph.before)
            Phase.Ending -> Phase.Goodbye
            Phase.Goodbye -> Phase.Goodbye
        }
    }

    fun solved(c: Challenge, firstTry: Boolean, revealed: Boolean) {
        when (c) {
            is Challenge.Robot -> p.setLevel("story_robot", p.level("story_robot") + 1)
            else -> {}
        }
        // Numbers and patterns quietly step up or back (right first time counts as right).
        p.quizResult(c, firstTry && !revealed)
        // Only a right answer is cheered; when the answer was shown, the story just carries on.
        cheer = !revealed
    }

    ScreenFrame(
        onHome = nav.home,
        // A night-time picture (the star going home) makes the whole scene night, not just its box.
        background = { Scenery(quest.land, Modifier.fillMaxSize(), seed = (phase as? Phase.Beat)?.index ?: 9, night = pieceOf(quest, phase) == SetPiece.NIGHT_SKY, nightMoon = false) },
        top = { Footprints(quest, phase) },
    ) {
        // Every step's continue button is drawn by the host: same size, same bottom-right spot.
        ContinueHost {
        when (val ph = phase) {
            Phase.Intro -> StoryScene(quest, quest.intro, species, Mood.HAPPY, onNext = { next(ph) })
            is Phase.Twist -> if (!woken) {
                WakeScene(quest, species) { woken = true }
            } else {
                StoryScene(quest, quest.twist, species, Mood.HAPPY, visitor = quest.visitor, onNext = { next(ph) })
            }
            is Phase.Beat -> key(ph.index) {
                BeatScene(quest, ph.index, species, cheer, onSolved = { c, ft, rv -> solved(c, ft, rv) }, onNext = { next(ph) })
            }
            Phase.Ending -> {
                LaunchedEffect(Unit) {
                    if (!bonus && p.chapter == chapter) {
                        p.setStopPlot(Trail.stopOf(chapter), quest.plot.id)
                        p.finishChapter()
                    }
                    // Island story: the first finished story at a place fixes it; the after line
                    // and the fix moment play back on the map.
                    if (p.fixLand(land)) {
                        p.savePendingFix(land)
                        fixedNow = true
                        println("ISLAND fixed=${land.name} count=${p.fixedLands.size}")
                    }
                }
                StoryScene(quest, quest.ending, species, Mood.CHEER, solved = true, onNext = {
                    // A place just fixed (Aida): straight back to the map, where its fix moment
                    // plays at once. Anything new from the backpack waits in the closet (🎁).
                    if (fixedNow && phase == ph) {
                        p.pieces.lastOrNull { it.id !in piecesBefore }?.let { app.newPiece = it }
                        println("ISLAND ending -> map")
                        nav.home()
                    } else next(ph)
                })
            }
            Phase.Goodbye -> {
                val earned = p.words.stickers.filter { it.text !in stickersBefore }
                // After about 12 minutes of play: Rory's "let's rest".
                Goodbye(p.pieces.lastOrNull { it.id !in piecesBefore }, earned, onMap = {
                    if (app.sessionLong()) nav.go(Screen.Rest) else nav.home()
                })
            }
        }
        }
    }
}

/** For the automatic layout check only ("#test=say"): a story say-a-word step, to see the tablet split. */
@Composable
fun SayStepCheck(nav: Nav) {
    val p = LocalApp.current.progress
    val quest = remember { StoryGen.make(Land.FOREST, p.storyParams(), Random(1)) }
    ScreenFrame(onHome = nav.home, background = { Scenery(quest.land, Modifier.fillMaxSize(), seed = 9) }) {
        ContinueHost { WakeScene(quest, p.hero ?: Species.KID) {} }
    }
}

/** Test hook only: the first chapter step (Forest, Meadow, ...) where he says [word]. */
@Composable
fun SayBeatCheck(nav: Nav, word: String) {
    val p = LocalApp.current.progress
    val found = remember(word) {
        var hit: Pair<Quest, Int>? = null
        for (seed in 1..400) {
            val land = Trail.lands[seed % 3]
            val q = StoryGen.make(land, p.storyParams(), Random(seed))
            val i = q.beats.indexOfFirst { (it.challenge as? Challenge.Say)?.word?.text?.lowercase() == word.lowercase() }
            if (i >= 0) { hit = q to i; break }
        }
        hit
    }
    println("SAYBEAT $word ${if (found == null) "not found" else "found"}")
    val (quest, index) = found ?: return
    ScreenFrame(onHome = nav.home, background = { Scenery(quest.land, Modifier.fillMaxSize(), seed = 9) }) {
        ContinueHost { BeatScene(quest, index, p.hero ?: Species.KID, false, { _, _, _ -> }, {}) }
    }
}

/** Footprints across the top: one per obstacle, ending at the goal. */
@Composable
private fun RowScope.Footprints(quest: Quest, phase: Phase) {
    val current = when (phase) {
        Phase.Intro -> -1
        is Phase.Beat -> phase.index
        is Phase.Twist -> phase.before
        else -> quest.beats.size
    }
    // The header says "Adventure"; the footprints show how far along the chapter is. Both shrink
    // to fit, and on a narrow phone the footprints step aside so no word is ever cut off.
    BoxWithConstraints(Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.CenterStart) {
        val room = maxWidth
        val n = quest.beats.size
        val chipW = if (room >= 360.dp) 170.dp else 120.dp
        // Footprint size that fits beside the chip: each dot plus its gap, the arrow and the goal.
        val dot = ((room - chipW - 16.dp - 64.dp) / (n + 1) - 6.dp).coerceAtMost(32.dp)
        val showSteps = dot >= 18.dp
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            PaperChip(
                if (room >= 360.dp) "🗺️ Adventure" else "Adventure",
                fontSize = if (room >= 360.dp) 20.sp else 16.sp,
                maxLines = 1,
            )
            if (showSteps) {
                Spacer(Modifier.weight(1f))
                Row(
                    Modifier.paperCard(PaperStyle.chip, 999.dp).padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    quest.beats.indices.forEach { i ->
                        Box(
                            Modifier
                                .padding(horizontal = 3.dp)
                                .size(dot)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        i < current -> Color(0xFF5BBF4A)
                                        i == current -> Color(0xFFFFD93D)
                                        else -> Color(0xFFECE3D0)
                                    },
                                ),
                            contentAlignment = Alignment.Center,
                        ) { Text(if (i < current) "✔️" else "👣", fontSize = (dot.value * 0.53f).sp, color = Color.White) }
                    }
                    ArrowIcon(16.dp, Modifier.padding(horizontal = 4.dp), color = PaperStyle.ink)
                    Text(quest.goal, fontSize = (dot.value * 0.85f).sp, modifier = Modifier.alpha(if (current >= quest.beats.size) 1f else 0.5f))
                }
            }
        }
    }
}

/** How a friend's feelings show on their face. */
private fun Feeling.mood() = when (this) {
    Feeling.HAPPY -> Mood.HAPPY
    Feeling.SAD -> Mood.SAD
    Feeling.WORRIED -> Mood.THINK
    Feeling.CHEER -> Mood.CHEER
}

/** The buddy strolls in from the left whenever the scene changes. */
@Composable
private fun walkIn(key: Any): Float {
    val still = LocalReduceMotion.current
    val walk = remember(key) { Animatable(if (still) 0f else -1f) }
    LaunchedEffect(key) { walk.animateTo(0f, tween(MaxMotionMs)) }
    return walk.value
}

/**
 * A full-width story moment: the picture for the scene, the buddy and the friend acting it out,
 * and a big green arrow to carry on. The words are spoken; the bubble is for grown-ups.
 */
@Composable
private fun StoryScene(
    quest: Quest,
    scene: Scene,
    hero: Species,
    heroMood: Mood,
    visitor: Friend? = null,
    solved: Boolean = false,
    onNext: () -> Unit,
) {
    val app = LocalApp.current
    val p = app.progress
    val text = scene.text
    val goLine = "Tap the big green arrow!"
    LaunchedEffect(text) {
        app.instruct(text)
        app.speaker.then(goLine)
    }
    Nudge(text, goLine)
    val walk = walkIn(scene)
    // Safety net: about 3 seconds after the narration starts, the big continue button appears
    // (bottom-right, as on every step) and a tap anywhere on the scene also moves on, whether or
    // not the voice has finished.
    // 2.5 s, so it is always there well before 3 s, even with a slow first frame.
    ContinueAction(delayMs = 2500, tapAnywhere = true, onClick = onNext)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val narrow = maxWidth < 560.dp
        val bubbleMax = maxHeight * 0.34f
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            // The words are spoken; the bubble is for grown-ups, so it never takes over the screen.
            SpeechBubble(
                text,
                Modifier
                    .zIndex(2f)
                    .fillMaxWidth(if (narrow) 1f else 0.8f)
                    .heightIn(max = bubbleMax)
                    .verticalScroll(rememberScrollState()),
                fontSize = if (narrow) 16 else 20,
            ) { app.speaker.say(text) }
            // The characters share the room left of the continue button's spot.
            Row(Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    SetPieceView(scene.piece, scene.prop, solved, Modifier.fillMaxSize())
                    Row(
                        Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.SpaceEvenly,
                    ) {
                        HeroWithPet(
                            hero, p.heroColor(hero), p.outfit, p.pet,
                            Modifier
                                .weight(1f)
                                .fillMaxHeight(0.62f)
                                .graphicsLayer { translationX = walk * size.width * 2f }
                                .wiggleOnTap(),
                            heroMood,
                            talking = true,
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f).fillMaxHeight(0.58f)) {
                            Critter(quest.friend.species, Modifier.weight(1f).wiggleOnTap(), Color(quest.friend.color), Outfit(), scene.feeling.mood(), mirrored = true)
                            NameTag(quest.friend.name)
                        }
                        if (visitor != null) {
                            Critter(visitor.species, Modifier.weight(0.8f).fillMaxHeight(0.5f).popIn(visitor).wiggleOnTap(), Color(visitor.color), Outfit(), Mood.HAPPY, mirrored = true)
                        }
                    }
                }
                Spacer(Modifier.width(ContinueReserve))
            }
        }
    }
}

/** One step of the story: characters on the left, the challenge on the right. */
@Composable
private fun BeatScene(
    quest: Quest,
    index: Int,
    hero: Species,
    cheer: Boolean,
    onSolved: (Challenge, Boolean, Boolean) -> Unit,
    onNext: () -> Unit,
) {
    val app = LocalApp.current
    val p = app.progress
    val beat = quest.beats[index]
    val powers = remember(index) { PowerTicks() }
    var used by remember(index) { mutableStateOf(setOf<Power>()) }
    var solvedHere by remember(index) { mutableStateOf(false) }
    // His word makes it happen: the scene changes (the door opens, the stones appear) the moment
    // the microphone hears him, not after Rory's praise.
    var acted by remember(index) { mutableStateOf(false) }
    val text = beat.narration
    // Pause on the solved picture (stones appear, the door opens) before moving on.
    if (solvedHere) AfterDelay(index, 1800) { onNext() }
    val walk = walkIn(index)

    StorySplit(speaking = beat.challenge is Challenge.Say, storyIn = { m ->
        Column(m) {
            SpeechBubble(text, Modifier.zIndex(2f).fillMaxWidth(), fontSize = 15) { app.speaker.say(text) }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                SetPieceView(beat.scene.piece, beat.scene.prop, solvedHere || acted, Modifier.fillMaxSize())
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.Bottom) {
                    HeroWithPet(
                        hero, p.heroColor(hero), p.outfit, p.pet,
                        Modifier
                            .weight(1f)
                            .fillMaxHeight(0.55f)
                            .graphicsLayer { translationX = walk * size.width * 2f }
                                .wiggleOnTap(),
                        if (cheer) Mood.CHEER else Mood.HAPPY,
                    )
                    Critter(
                        quest.friend.species, Modifier.weight(0.8f).fillMaxHeight(0.45f).wiggleOnTap(),
                        Color(quest.friend.color), Outfit(),
                        if (cheer) Mood.CHEER else beat.scene.feeling.mood(), mirrored = true,
                    )
                }
            }
            HelperPower(beat.challenge, used) { power ->
                used = used + power
                when (power) {
                    Power.WAND -> {
                        app.speaker.say("Abracadabra!")
                        powers.wand++
                    }
                    Power.MAP -> powers.map++
                    else -> {}
                }
            }
        }
    }, challengeIn = { m ->
        // Challenge side, on a big paper card. A say-a-word step brings its own panels (the word
        // card, and its buttons in a panel of their own), so it isn't wrapped again.
        val speakingStep = beat.challenge is Challenge.Say
        Box(if (speakingStep) m else m.paperCard(Color(0xF2FFFAF0), 28.dp).padding(14.dp)) {
            ChallengeView(beat.challenge, Modifier.fillMaxSize(), intro = text, powers = powers, onAction = { acted = true }) { firstTry, revealed ->
                if (!solvedHere) {
                    solvedHere = true
                    onSolved(beat.challenge, firstTry, revealed)
                }
            }
        }
    })
}

/**
 * The story picture and the challenge: side by side on a wide screen or in landscape (story left,
 * word card or challenge right), stacked on a narrow portrait phone screen.
 */
@Composable
private fun StorySplit(
    /** A say-a-word step: on a screen 768 wide or more the story gets the bigger share. */
    speaking: Boolean = false,
    storyIn: @Composable (Modifier) -> Unit,
    challengeIn: @Composable (Modifier) -> Unit,
) {
    // t69: a rotation moves the scene and the challenge between the column and the row; they keep
    // their state (the step, the misses, a word half said) instead of starting again.
    val story = com.zeronolidge.speechapp.ui.layout.rememberMovable(storyIn)
    val challenge = com.zeronolidge.speechapp.ui.layout.rememberMovable(challengeIn)
    // While it's his turn to talk, the story scene gets the listening look (dimmed, Rory big with
    // his cupped ear in the middle); the word card beside it stays bright.
    androidx.compose.runtime.CompositionLocalProvider(LocalHasStage provides true) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Wide screens (over 700, e.g. an iPad either way up) and any landscape screen: scene on the
        // left, choices on the right. Narrow portrait phones: stacked.
        val sideBySide = maxWidth > 700.dp || maxWidth > maxHeight
        if (!sideBySide) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ListeningStage(Modifier.fillMaxWidth().weight(0.34f)) { story(Modifier.fillMaxSize()) }
                challenge(Modifier.fillMaxWidth().weight(0.66f))
            }
        } else {
            // Saying a word on a tablet (768 or wider): the story scene on the left (60%), the word
            // card and its buttons on the right. The buttons stay the same physical size as on a
            // phone (they are sized in dp, never scaled to the screen).
            // t69: a short landscape phone gives the word card and its buttons a little more.
            val short = com.zeronolidge.speechapp.ui.layout.LocalKidLayout.current.compactHeight
            val storyShare = if (speaking && LocalScreenWidth.current >= 768.dp && !short) 0.6f else if (short) 0.3f else 0.36f
            Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ListeningStage(Modifier.weight(storyShare).fillMaxHeight()) { story(Modifier.fillMaxSize()) }
                challenge(Modifier.weight(1f - storyShare).fillMaxHeight())
            }
        }
    }
    }
}

/**
 * Before the twist, someone is fast asleep. The child wakes them by calling their name out loud
 * (any try works, and ▶ skips). Then the twist carries on with them awake.
 */
@Composable
private fun WakeScene(quest: Quest, hero: Species, onAwake: () -> Unit) {
    val app = LocalApp.current
    val p = app.progress
    val v = quest.visitor
    var awake by remember { mutableStateOf(false) }
    val text = "Shh! Someone is fast asleep. It's ${v.callName}! Let's wake them up by calling their name."
    if (awake) AfterDelay("awake", 1200) { onAwake() }
    StorySplit(speaking = true, storyIn = { m ->
        Column(m) {
            SpeechBubble(text, Modifier.zIndex(2f).fillMaxWidth(), fontSize = 15) { app.speaker.say(text) }
            Box(Modifier.weight(1f).fillMaxWidth()) {
                SetPieceView(quest.twist.piece, null, false, Modifier.fillMaxSize())
                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.Bottom) {
                    HeroWithPet(hero, p.heroColor(hero), p.outfit, p.pet, Modifier.weight(1f).fillMaxHeight(0.55f).wiggleOnTap(), Mood.HAPPY)
                    Critter(quest.friend.species, Modifier.weight(0.8f).fillMaxHeight(0.45f).wiggleOnTap(), Color(quest.friend.color), Outfit(), Mood.HAPPY, mirrored = true)
                }
            }
        }
    }, challengeIn = { m ->
        Box(m) {
            SpeakMoment(
                Word(v.callName, v.species.emoji), null, Modifier.fillMaxSize(),
                intro = text,
                afterLine = "${v.callName} is awake!",
                picture = { pm -> Critter(v.species, pm, Color(v.color), Outfit(), if (awake) Mood.CHEER else Mood.SLEEP, mirrored = true) },
            ) { awake = true }
        }
    })
}

/** One helper power per challenge: the magic wand for picking, the treasure map for the robot. */
@Composable
private fun HelperPower(challenge: Challenge, used: Set<Power>, onUse: (Power) -> Unit) {
    val power = when (challenge) {
        is Challenge.Robot -> Power.MAP
        is Challenge.Say, is Challenge.Coins, is Challenge.SoundOut -> null
        else -> Power.WAND
    } ?: return
    Row(Modifier.padding(top = 8.dp)) {
        PaperIconButton(power.emoji, Color(0xFFFFF3C4), size = 64.dp, enabled = power !in used) { onUse(power) }
    }
}

/**
 * The end of the chapter: the buddy shows off a new paper piece, the stickers earned pop up,
 * and everyone says "see you next time". The big green arrow goes back to the map, where the
 * next stop unfolds.
 */
@Composable
private fun Goodbye(piece: Cosmetic?, stickers: List<WordStat>, onMap: () -> Unit) {
    val app = LocalApp.current
    val p = app.progress
    val species = p.hero ?: Species.KID
    LaunchedEffect(Unit) {
        val parts = buildList {
            add("What an adventure!")
            if (piece != null) add("Your buddy got a new ${piece.name} from the backpack!")
            if (stickers.isNotEmpty()) add(com.zeronolidge.speechapp.logic.StickerVoice.earned(stickers.size))
            val sv = com.zeronolidge.speechapp.logic.StickerVoice
            add(sv.pick(app.speaker, sv.goodbye(p.heroName), sv.GOODBYE, sv.knownName(p.heroName)))
        }
        app.celebrate(parts.joinToString(" "))
        app.rememberInstruction(parts.last())
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Row(
            Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight()
                .paperCard(Color(0xF5FFFAF0), 32.dp)
                .padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(0.9f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally) {
                HeroWithPet(species, p.heroColor(species), p.outfit, p.pet, Modifier.weight(1f).fillMaxWidth().popIn(piece), Mood.CHEER)
                if (piece != null) PaperChip("🎁 ${piece.name}", Modifier.popIn(piece, 400))
                BackpackMeter(gemSize = 26)
            }
            Column(
                Modifier.weight(1.3f).fillMaxHeight(),
                verticalArrangement = Arrangement.SpaceEvenly,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                PaperChip("👋 See you next time!", fontSize = 30.sp)
                if (stickers.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        stickers.take(4).forEachIndexed { i, w -> Sticker(w, 96.dp, Modifier.peelIn(w.text, 600 + i * 200)) }
                    }
                }
                // Leaves room for the continue button, pinned bottom-right as on every step.
                Spacer(Modifier.height(ContinueSize))
            }
        }
    }
    ContinueAction(onClick = onMap)
}
