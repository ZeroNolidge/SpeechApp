package com.zeronolidge.speechapp.logic

import kotlin.math.max
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * test64 "Titan Slither" (Ruby + Aida): Rory and Bear ride a giant friendly titanoboa down a
 * paper swamp river. Tap-only: the screen is three big lanes, each a full third of its height;
 * a tap anywhere in a lane sends the snake gliding there. Logs, lily pads and vines are in the
 * way (a bonk: the snake wobbles, Bear giggles, the run starts again from just before it; after
 * two bonks the thing sinks aside, so nothing ever blocks him). Fish carry the word
 * cards: one tap catches a fish (it leaps and swims away, never eaten), a big picture comes
 * up, Rory says the word twice, then "Your turn!" and a pause to try. A tap or a sound is a
 * speed burst -- a reward for trying, never pronunciation-gated. A small
 * grown-up "got it" counts the word on his talking tree. Four story beats, one fact each, each
 * followed by a two-picture question; a missed question comes back once, one question later.
 * The end: "how long was I?" -- the snake laid out beside a school bus of the same length.
 *
 * Distances are in screen widths (so phones and tablets play the same course), time in ms.
 */
object Titan {
    const val ID = MapAreas.TITAN_ID
    const val TITLE = "Titan Slither"
    const val EMOJI = "🐍"
    /** Its stop: a little swamp islet in the sea (MapAreas.TITAN_ID); counted with the Lagoon. */
    val LAND = Land.LAGOON

    const val LANES = 3
    /** Where the snake's head is across the screen (0 to 1). */
    const val HEAD_X = 0.56f
    /** Cruising speed, screen widths per second, and the burst's multiplier and length. */
    const val SPEED = 0.17f
    const val BURST = 2.6f
    const val BURST_MS = 1600L
    /** A lane change: the head glides one lane in this time, ease-in-out. */
    const val GLIDE_MS = 600f
    /** Keep obstacles at least this far ahead of the head (screen widths), about one head-width. */
    const val HEAD_CLEAR = 0.18f
    /** A bonk: how long the wobble lasts, and how far back the run starts again. */
    const val WOBBLE_MS = 900L
    const val RESTART_BACK = 0.40f
    /** Bonks before a log, lily pad or vine sinks aside. */
    const val SINK_AFTER = 2
    /** Half the length of the stretch of an obstacle the head can touch. */
    const val HIT_HALF = 0.07f
    /** A word fish waits this far ahead of the head for its tap. */
    const val FISH_WAIT = 0.3f

    /**
     * A word on a fish's card: the talking-tree node a grown-up's "got it" counts it on, the
     * level it practises (SkillTree.LEVELS index), and Rory's mouth shape while it is up.
     */
    data class Word(val text: String, val pic: String, val node: String, val level: Int, val mouth: String)

    /**
     * test67: the whole word catalogue (indexes are what the fish carry). "sss" is the sound on
     * its own: the warm-up card at the start of every visit, before the five words
     * ([TitanVariety] picks those: 3 target words, 1 review word, 1 easy win).
     */
    val words = listOf(
        Word("big", "🐘", "talk:b", 1, "b"),
        Word("tail", "🦎", "talk:t", 1, "t"),
        // "fish": its /sh/ is at the end (SH-end); Rory shows the lip-teeth f pose it starts with.
        Word("fish", "🐟", "talk:sh", 3, "f"),
        Word("sss", "", "talk:s", 0, "s"),
        Word("swim", "🏊", "talk:blends", 1, "s"),
        Word("snake", "🐍", "talk:blends", 1, "s"),
        Word("swamp", "🌿", "talk:blends", 1, "s"),
        Word("sun", "☀️", "talk:s", 1, "s"),
        Word("sand", "🏖️", "talk:s", 1, "s"),
        Word("seal", "🦭", "talk:s", 1, "s"),
        Word("sock", "🧦", "talk:s", 1, "s"),
        Word("bus", "🚌", "talk:s", 3, "b"),
        Word("grass", "🌱", "talk:s", 3, "s"),
        Word("snail", "🐌", "talk:blends", 1, "s"),
        Word("swing", "🛝", "talk:blends", 1, "s"),
        Word("sleep", "😴", "talk:blends", 1, "s"),
        Word("slide", "🛝", "talk:blends", 1, "s"),
        Word("spin", "🌀", "talk:blends", 1, "s"),
        Word("stick", "🪵", "talk:blends", 1, "s"),
        Word("star", "⭐", "talk:blends", 1, "s"),
        Word("smile", "😁", "talk:blends", 1, "s"),
        Word("spoon", "🥄", "talk:blends", 1, "s"),
        Word("soap", "🧼", "talk:s", 1, "s"),
        Word("stop", "🛑", "talk:blends", 1, "s"),
        Word("saw", "🪚", "talk:s", 1, "s"),
        Word("egg", "🥚", "talk:g", 3, "open"),
        Word("leaf", "🍃", "talk:l", 1, "l"),
    )

    /** Aida's pools: s and s-blend target words, and the easy wins. */
    val targetWords = listOf(
        "sun", "sand", "seal", "sock", "bus", "grass", "snake", "snail", "swim", "swamp", "swing",
        "sleep", "slide", "spin", "stick", "star", "smile", "spoon", "soap", "stop", "saw",
    )
    val easyWords = listOf("big", "fish", "tail", "egg", "leaf")
    const val WARMUP = "sss"

    fun wordIndex(text: String): Int = words.indexOfFirst { it.text == text }

    /** One picture choice: [pic] names its paper picture (a drawable, titan_<pic>). */
    data class Pic(val pic: String, val label: String)

    /**
     * A fact Rory says (one short sentence), its picture, and its two-picture question.
     * [known]: shown by the fossils or true of snakes today; false = "scientists think".
     */
    data class Fact(val line: String, val chip: String, val ask: String, val right: Pic, val wrong: Pic, val reveal: String, val known: Boolean = true)

    /** The 20 checked facts (titan-variety/facts.md), each 8 words or fewer. */
    val facts = listOf(
        Fact("Titanoboa was one of the biggest snakes ever.", "fact_01", "Which snake was one of the biggest ever?",
            Pic("fact_01", "giant snake"), Pic("q_tiny", "tiny snake"), "The giant snake!"),
        Fact("It was as long as a school bus.", "fact_02", "Titanoboa was as long as a what?",
            Pic("fact_02", "school bus"), Pic("q_cat", "cat"), "As long as a school bus!", known = false),
        Fact("Scientists think it was heavy like a car.", "fact_03", "How heavy was Titanoboa?",
            Pic("fact_03", "heavy like a car"), Pic("q_feather", "light like a feather"), "Heavy like a car!", known = false),
        Fact("It lived long, long ago, after the dinosaurs.", "fact_04", "When did Titanoboa live?",
            Pic("q_fossil", "long ago"), Pic("q_city", "today"), "Long, long ago!"),
        Fact("It lived in hot, wet swamps.", "fact_05", "Where did Titanoboa live?",
            Pic("fact_05", "hot, wet swamp"), Pic("q_snow", "cold snow"), "In hot, wet swamps!"),
        Fact("Its home was a rainforest in Colombia.", "fact_06", "Where was Titanoboa's home?",
            Pic("fact_06", "rainforest"), Pic("q_desert", "desert"), "A rainforest in Colombia!"),
        Fact("Scientists think the Earth was much hotter then.", "fact_07", "What was the Earth like back then?",
            Pic("fact_07", "hot"), Pic("q_snow", "cold and snowy"), "Much hotter!", known = false),
        Fact("Scientists think it ate big fish.", "fact_08", "What did Titanoboa eat?",
            Pic("fact_08", "big fish"), Pic("q_apple", "apples"), "Big fish!", known = false),
        Fact("Scientists think it squeezed its food.", "fact_09", "How did Titanoboa hold its food?",
            Pic("fact_09", "a big squeeze"), Pic("q_venom", "venom"), "With a big squeeze!", known = false),
        Fact("Scientists think it had no venom.", "fact_10", "Did Titanoboa have venom?",
            Pic("fact_10", "no venom"), Pic("q_venom", "venom"), "No venom!", known = false),
        Fact("It swallowed its food whole.", "fact_11", "How did Titanoboa eat its food?",
            Pic("fact_11", "whole"), Pic("q_pieces", "little pieces"), "It swallowed it whole!"),
        Fact("Scientists think it lived mostly in water.", "fact_12", "Where did Titanoboa spend most of its time?",
            Pic("fact_12", "in the water"), Pic("q_tree", "up a tree"), "In the water!", known = false),
        Fact("Its cousins today are boas and anacondas.", "fact_13", "Who are Titanoboa's cousins today?",
            Pic("fact_13", "boas and anacondas"), Pic("q_lizard", "lizard"), "Boas and anacondas!"),
        Fact("Scientists found its backbones in a coal mine.", "fact_14", "Where were its backbones found?",
            Pic("fact_14", "coal mine"), Pic("q_snow", "somewhere cold"), "In a coal mine!"),
        Fact("Its name means giant boa.", "fact_15", "What does the name Titanoboa mean?",
            Pic("fact_15", "giant boa"), Pic("q_tiny", "tiny snake"), "Giant boa!"),
        Fact("Crocodile cousins lived nearby.", "fact_16", "Who lived near Titanoboa?",
            Pic("fact_16", "crocodile cousin"), Pic("q_penguin", "penguin"), "Crocodile cousins!"),
        Fact("Snakes smell with their tongues.", "fact_17", "How do snakes smell?",
            Pic("fact_17", "tongue"), Pic("q_nose", "nose"), "With their tongues!"),
        Fact("Snakes shed their skin as they grow.", "fact_18", "What do snakes do as they grow?",
            Pic("fact_18", "shed their skin"), Pic("q_egg", "lay an egg"), "They shed their skin!"),
        Fact("Snakes have no legs, so they slither.", "fact_19", "Why do snakes slither?",
            Pic("fact_19", "no legs"), Pic("q_lizard", "legs"), "They have no legs!"),
        Fact("Snakes can't blink.", "fact_20", "Can snakes blink?",
            Pic("fact_20", "eyes always open"), Pic("q_closed", "eyes shut"), "No, snakes can't blink!"),
    )

    /** The old fixed story order, kept for the screenshot hooks and tests: 4 beats of words. */
    val beatWords: List<List<Int>> = listOf(listOf(0, 1), listOf(2, 3), listOf(4, 5), listOf(6))

    // ---------------------------------------------------------------- what Rory says

    const val INTRO = "Tap a lane to steer the snake. Tap a fish to catch a word!"
    const val FISH_LINE = "Tap the fish."
    /** Intro plays on this many visits; after that the start is silent. */
    const val INTRO_RUNS = 2
    /** "Tap the fish." only for this many fish in each visit. */
    const val FISH_HINTS = 2
    const val YOUR_TURN = "Your turn!"
    /** How long he waits after "Your turn!" for a try, then he models the word once more. */
    const val TURN_WAIT_MS = 4000L
    /** Quick wiggle + splash right after the fish is tapped (visible within ~0.1s). */
    const val FISH_WIGGLE_MS = 140L
    /** Then the fish swims to the card. */
    const val FISH_SWIM_MS = 900L
    /** Rory starts the word this long after the fish arrives. */
    const val WORD_AFTER_ARRIVAL_MS = 300L
    val FISH_ARRIVE_MS = FISH_WIGGLE_MS + FISH_SWIM_MS
    /** A breath between the short sentences of a fact. */
    const val FACT_GAP_MS = 500L
    val BURST_LINES = listOf("You tried it! Zoom!", "Nice trying! Zoom!")
    const val BONK_LINE = "Bonk!"
    const val RIGHT_LINE = "You remembered!"
    const val TRY_AGAIN = "Try again!"
    const val HOW_LONG_ASK = "How long was Titanoboa? Tap the bus!"
    const val HOW_LONG_LINE = "About 40 feet long. As long as a school bus!"
    const val END_LINE = "We rode the whole swamp river! You steered and tried every word."
    const val GOT_IT = "got it"

    /** Rory says the word itself (the picture is the cue; the letters are decoration). */
    fun modelLine(w: Word): String = w.text

    /** Null after the first [INTRO_RUNS] visits: the intro stays quiet. */
    fun introForRun(runNumber: Int): String? = if (runNumber in 1..INTRO_RUNS) INTRO else null

    /** Smoothstep: slow at the start and end of a lane change (t in 0..1). */
    fun easeInOut(t: Float): Float {
        val x = t.coerceIn(0f, 1f)
        return x * x * (3f - 2f * x)
    }

    /**
     * How long each mouth shape is held on a word card (ms): long enough to read, then the
     * next shape if the word has one (big pops open; swim/swamp go from the slight sss
     * smile to rounded "w" lips). "snake" keeps the sss smile for the whole word.
     */
    const val MOUTH_HOLD = 1400L

    data class MouthCue(val shape: String, val holdMs: Long = MOUTH_HOLD)

    /** The shapes, in order, for [text] while its card is up. */
    fun mouthCues(text: String): List<MouthCue> = when (text) {
        "big" -> listOf(MouthCue("b"), MouthCue("open"))
        "tail" -> listOf(MouthCue("t", MOUTH_HOLD * 2))
        "fish" -> listOf(MouthCue("f", MOUTH_HOLD * 2))
        "sss", "snake" -> listOf(MouthCue("s", MOUTH_HOLD * 2))
        "swim", "swamp" -> listOf(MouthCue("s"), MouthCue("w"))
        else -> listOf(MouthCue(words.first { it.text == text }.mouth, MOUTH_HOLD * 2))
    }

    /** The shape showing [elapsedMs] after the card appears; the last one is held. */
    fun mouthAt(text: String, elapsedMs: Long): String {
        val cues = mouthCues(text)
        var t = elapsedMs.coerceAtLeast(0L)
        for (c in cues) {
            if (t < c.holdMs) return c.shape
            t -= c.holdMs
        }
        return cues.last().shape
    }

    /** Elapsed time at the middle of cue [index], for a still screenshot of that shape. */
    fun mouthCueElapsed(text: String, index: Int): Long {
        val cues = mouthCues(text)
        val i = index.coerceIn(0, cues.lastIndex)
        return cues.take(i).sumOf { it.holdMs } + cues[i].holdMs / 2
    }

    /**
     * Where the word card, the close-up bubble and the grown-up "got it" go, in screen pixels.
     * Nothing covers the top-corner buttons, and the three boxes stay off each other and off a
     * waiting fish's tap (the bubble never sits on the card, so it can't block a tap there).
     */
    data class Box(val x: Float, val y: Float, val w: Float, val h: Float) {
        val right get() = x + w
        val bottom get() = y + h
        fun overlaps(o: Box, gap: Float = 0f) =
            x < o.right + gap && right + gap > o.x && y < o.bottom + gap && bottom + gap > o.y
        fun shift(dx: Float, dy: Float) = Box(x + dx, y + dy, w, h)
    }

    data class Hud(val card: Box, val closeup: Box, val gotIt: Box)

    fun hud(
        sw: Float, sh: Float, bar: Float, corner: Float,
        cardW: Float, cardH: Float, bubble: Float, gotW: Float, gotH: Float,
        roryX: Float, headY: Float, headR: Float,
        fish: Box?,
        /** Bear, Rory and the snake's head: the card and close-up must stay off these. */
        keepClear: List<Box> = emptyList(),
        /** The snake's body, so "got it" never sits on it (any lane, including the bottom). */
        snake: Box? = null,
        /** t69: the shared safe margin from the screen's edges (px); 8 before. */
        edgeMargin: Float = 8f,
    ): Hud {
        val margin = edgeMargin
        val pad = max(12f, edgeMargin)
        fun onScreen(b: Box) = b.x >= margin && b.right <= sw - margin && b.y >= bar && b.bottom <= sh - margin
        fun inCorner(b: Box, left: Boolean) =
            b.overlaps(Box(if (left) 0f else sw - corner - pad, 0f, corner + pad, corner + pad), 4f)
        fun clearOf(b: Box, gap: Float, vararg extra: Box) =
            extra.none { b.overlaps(it, gap) } && keepClear.none { b.overlaps(it, gap) }
        fun allowed(b: Box, vararg extra: Box) =
            onScreen(b) && !inCorner(b, true) && !inCorner(b, false) && clearOf(b, 8f, *extra)

        // Prefer the card under the snake, the same place it sits while Rory says the word,
        // so the close-up never jumps up over Bear, Rory or the head.
        val underY = headY + headR * 1.2f + 10f
        var cardX = (roryX + 8f).coerceAtMost(sw - cardW - margin)
        var cardY = underY
        if (cardY + cardH + gotH + pad * 2 > sh - margin) {
            cardY = headY - headR * 1.25f - 10f - cardH
        }
        cardX = cardX.coerceIn(margin, sw - cardW - margin)
        cardY = cardY.coerceIn(bar, (sh - cardH - gotH - pad * 2).coerceAtLeast(bar))
        val card = Box(cardX, cardY, cardW, cardH)

        // "got it": fixed width, one line, fully inside the margins, 64dp tall (t69b), clear of the
        // fish, the card and the corners.
        val edge = max(margin, pad)
        fun hitsSnake(b: Box) = snake != null && b.overlaps(snake, 8f)
        val underSpeaker = Box(sw - gotW - edge, bar + 8f, gotW, gotH)
        var got = Box(sw - gotW - edge, sh - gotH - edge, gotW, gotH)
        if ((fish != null && got.overlaps(fish, 10f)) || got.overlaps(card, 10f) || !onScreen(got) ||
            keepClear.any { got.overlaps(it, 8f) } || hitsSnake(got)
        ) {
            val spots = listOf(
                underSpeaker,
                Box(sw - gotW - edge, sh - gotH - edge, gotW, gotH),
                Box(edge, sh - gotH - edge, gotW, gotH),
                Box(sw - gotW - edge, (fish?.y ?: card.y) - gotH - pad, gotW, gotH),
                Box((fish?.x ?: card.x) - gotW - pad, sh - gotH - edge, gotW, gotH),
                Box(card.x, (sh - gotH - edge).coerceAtLeast(card.bottom + pad), gotW, gotH),
                Box(edge, bar + 8f, gotW, gotH),
            )
            got = spots.firstOrNull {
                onScreen(it) && !it.overlaps(card, 10f) && (fish == null || !it.overlaps(fish, 10f)) &&
                    !inCorner(it, true) && !inCorner(it, false) && keepClear.none { k -> it.overlaps(k, 8f) } &&
                    !hitsSnake(it)
            } ?: underSpeaker
        }

        // The close-up: beside the card (below the snake when the card is), never on the riders
        // or the head, never on the card, the buttons or "got it".
        val below = headY + headR * 1.15f
        val cands = listOf(
            Box(card.x, (card.y - bubble - 12f).coerceAtLeast(bar), bubble, bubble),
            Box(card.right - bubble, (card.y - bubble - 12f).coerceAtLeast(bar), bubble, bubble),
            Box(card.x - bubble - 12f, card.y + (cardH - bubble) / 2f, bubble, bubble),
            Box(card.right + 12f, card.y + (cardH - bubble) / 2f, bubble, bubble),
            Box(card.x - bubble - 12f, card.y, bubble, bubble),
            Box(card.right + 12f, card.y, bubble, bubble),
            Box(card.x, max(card.bottom + 10f, below), bubble, bubble),
            Box(card.right - bubble, max(card.bottom + 10f, below), bubble, bubble),
            Box(margin + 8f, max(card.y, below), bubble, bubble),
            Box(sw - margin - bubble, max(card.y, below), bubble, bubble),
            Box(card.x, card.bottom + 10f, bubble, bubble),
            Box(card.right - bubble, card.bottom + 10f, bubble, bubble),
            Box(card.x - bubble - 12f, below, bubble, bubble),
            Box(card.right + 12f, below, bubble, bubble),
        )
        val closeup = cands.firstOrNull { allowed(it, card, got) }
            ?: cands.firstOrNull { onScreen(it) && !it.overlaps(card, 4f) && clearOf(it, 8f) }
            ?: cands.first { onScreen(it) && !it.overlaps(card, 4f) }
        return Hud(card, closeup, got)
    }

    // ---------------------------------------------------------------- the courses

    /** test67: ROCK (mossy rocks, rainy look) and ROOT (a mangrove root arch, jungle look) join the old three. */
    enum class Kind { LOG, LILY, VINE, ROCK, ROOT, FISH }

    data class Item(val id: Int, val kind: Kind, val lane: Int, val at: Float, val word: Int = -1) {
        val obstacle get() = kind != Kind.FISH
    }

    /**
     * Beat [beat]'s stretch of river: obstacles in every lane in turn (never two at once, a
     * clear lane always beside them) and the beat's word fish. Spaced so a restart
     * (RESTART_BACK) never lands on another obstacle, and the first obstacle starts
     * well ahead of the head.
     */
    fun course(beat: Int, ws: List<Int> = beatWords[beat], look: TitanLook? = null): List<Item> {
        val obs = look?.let { listOf(it.obstacle, it.obstacle, it.obstacle) } ?: listOf(Kind.LOG, Kind.LILY, Kind.VINE)
        val out = mutableListOf<Item>()
        var id = beat * 100
        var x = max(0.9f, HEAD_CLEAR + HIT_HALF + 0.55f)
        val pattern = listOf(listOf(1, 0, 2), listOf(0, 2, 1), listOf(2, 1, 0), listOf(1, 2, 0))[beat % 4]
        pattern.forEachIndexed { i, lane ->
            out += Item(id++, obs[(i + beat) % 3], lane, x)
            // A word fish swims in the lane that is neither this obstacle's nor the next one's, so
            // nothing ever hides it.
            val next = pattern.getOrNull(i + 1) ?: lane
            val fishLane = (0 until LANES).first { it != lane && it != next }
            x += 0.9f
            ws.getOrNull(i)?.let { w -> out += Item(id++, Kind.FISH, fishLane, x - 0.2f, w) }
        }
        return out
    }

    fun courseEnd(beat: Int, ws: List<Int> = beatWords[beat], look: TitanLook? = null): Float = (course(beat, ws, look).maxOf { it.at } + 0.7f)
}

/**
 * One beat's run, as plain state stepped by the screen's frame clock (so the lane, bonk and
 * burst rules are unit-tested without drawing anything).
 */
class TitanRun(val items: List<Titan.Item>, val end: Float, startLane: Int = 1) {
    enum class Phase { RUN, FISH, CARD, DONE }

    /**
     * Where the word loop is, once a fish is caught.
     * APPROACH: wiggle, swim to the card, and the short pause before Rory speaks.
     * MODEL: Rory is saying the word (the two models, and the model after the wait).
     * TURN: the 4s "Your turn!" wait — the only time a tap or sound is a try, and the only
     * time the card, Rory or the speaker replays the word.
     */
    enum class WordStage { NONE, APPROACH, MODEL, TURN }

    sealed interface Event {
        data class Bonk(val item: Titan.Item, val bonks: Int) : Event
        data class Sunk(val item: Titan.Item) : Event
        data class FishWaiting(val item: Titan.Item) : Event
        data class Caught(val item: Titan.Item) : Event
        data class Burst(val word: Int) : Event
        data class Passed(val word: Int) : Event
        data object Done : Event
    }

    var phase = Phase.RUN
        private set
    /** How far down the river the head is (screen widths). */
    var dist = 0f
        private set
    /** The lane tapped last (0 top, 2 bottom). */
    var lane = startLane
        private set
    /** Where the head is between the lanes right now (0 to 2). */
    var laneY = startLane.toFloat()
        private set
    var burstLeft = 0L
        private set
    var wobbleLeft = 0L
        private set
    val bonks = mutableMapOf<Int, Int>()
    /** Obstacles that sank aside, with the time since (ms) for the sinking. */
    val sunk = mutableMapOf<Int, Long>()
    /** Fish caught, with the time since (the leap and swim away). */
    val caught = mutableMapOf<Int, Long>()
    /** The fish waiting for its tap, or whose card is up. */
    var fish: Titan.Item? = null
        private set
    /** The word whose card is up. */
    val cardWord: Int? get() = if (phase == Phase.CARD) fish?.word else null

    var wordStage = WordStage.NONE
        private set

    fun setWordStage(stage: WordStage) {
        wordStage = if (phase == Phase.CARD) stage else WordStage.NONE
    }

    /** A replay (card, Rory close-up, speaker) is allowed only during the Your-turn wait. */
    fun canReplayWord(): Boolean = phase == Phase.CARD && wordStage == WordStage.TURN

    /** A tap or sound counts as a try only during the Your-turn wait. */
    fun canTryWord(): Boolean = phase == Phase.CARD && wordStage == WordStage.TURN

    val speed: Float get() = when {
        phase != Phase.RUN || wobbleLeft > 0 -> 0f
        burstLeft > 0 -> Titan.SPEED * Titan.BURST
        else -> Titan.SPEED
    }

    private var glideFrom = startLane.toFloat()
    private var glideFor = 0f
    private var glideAge = 0f

    /** A tap in lane [l] (any lane, any time the run is going: also while a fish waits). */
    fun tapLane(l: Int): Boolean {
        if (phase == Phase.DONE || l !in 0 until Titan.LANES) return false
        if (l == lane && glideFor <= 0f) return true
        glideFrom = laneY
        lane = l
        val span = abs(lane - glideFrom).coerceAtLeast(1f)
        glideFor = Titan.GLIDE_MS * span
        glideAge = 0f
        return true
    }

    /** A tap on the waiting fish. */
    fun tapFish(): Event? {
        val f = fish ?: return null
        if (phase == Phase.CARD) return null // word loop already started: ignore, never restart Rory
        if (phase != Phase.FISH) return null
        phase = Phase.CARD
        wordStage = WordStage.APPROACH
        caught[f.id] = 0L
        return Event.Caught(f)
    }

    /** A try (a tap or a sound) on the word card: the ungraded speed burst, a reward for trying. */
    fun tapCard(): Event? {
        if (!canTryWord()) return null
        val w = fish?.word ?: return null
        fish = null
        phase = Phase.RUN
        wordStage = WordStage.NONE
        burstLeft = Titan.BURST_MS
        return Event.Burst(w)
    }

    /** No try after the wait: he has modelled the word again, and the run goes on with no penalty. */
    fun passOn(): Event? {
        if (phase != Phase.CARD) return null
        val w = fish?.word ?: return null
        fish = null
        phase = Phase.RUN
        wordStage = WordStage.NONE
        return Event.Passed(w)
    }

    /** The lane the head counts as being in (for bonks): the nearest, once it is mostly there. */
    fun laneNow(): Int? {
        val n = laneY.roundToInt()
        return if (abs(laneY - n) < 0.35f) n else null
    }

    fun step(dtMs: Long): List<Event> {
        val out = mutableListOf<Event>()
        if (phase == Phase.DONE) return out
        val dt = dtMs.coerceIn(0L, 100L)
        // The glide between lanes (also while paused, so a tap always visibly does something).
        if (glideFor > 0f) {
            glideAge += dt
            val t = (glideAge / glideFor).coerceIn(0f, 1f)
            laneY = glideFrom + (lane - glideFrom) * Titan.easeInOut(t)
            if (t >= 1f) { laneY = lane.toFloat(); glideFor = 0f }
        }
        sunk.keys.toList().forEach { sunk[it] = sunk[it]!! + dt }
        caught.keys.toList().forEach { caught[it] = caught[it]!! + dt }
        if (wobbleLeft > 0) {
            wobbleLeft = (wobbleLeft - dt).coerceAtLeast(0)
            return out
        }
        val v = speed
        if (burstLeft > 0) burstLeft = (burstLeft - dt).coerceAtLeast(0)
        if (v == 0f) return out
        val before = dist
        dist += v * dt / 1000f
        for (it in items) {
            val ahead = it.at - dist
            when {
                it.obstacle && it.id !in sunk -> {
                    // The head reached it (it.at is its middle) in its lane.
                    if (dist >= it.at - Titan.HIT_HALF - Titan.HEAD_CLEAR && before <= it.at + Titan.HIT_HALF) {
                        if (laneNow() == it.lane) {
                            val n = (bonks[it.id] ?: 0) + 1
                            bonks[it.id] = n
                            out += Event.Bonk(it, n)
                            wobbleLeft = Titan.WOBBLE_MS
                            burstLeft = 0
                            dist = it.at - Titan.RESTART_BACK
                            if (n >= Titan.SINK_AFTER) {
                                sunk[it.id] = 0L
                                out += Event.Sunk(it)
                            }
                            return out
                        }
                    }
                }
                it.kind == Titan.Kind.FISH && it.id !in caught && ahead <= Titan.FISH_WAIT -> {
                    dist = it.at - Titan.FISH_WAIT
                    fish = it
                    phase = Phase.FISH
                    burstLeft = 0
                    out += Event.FishWaiting(it)
                    return out
                }
            }
        }
        if (dist >= end) {
            phase = Phase.DONE
            out += Event.Done
        }
        return out
    }
}

/**
 * The whole visit: beat runs, facts, questions (each missed one back once, one question later,
 * the right answer on the other side), then "how long was I?" and the end.
 */
class TitanFlow(
    /** test67: this visit's facts (Titan.facts indexes), one per beat: 2 or 3 from the deck. */
    val runFacts: List<Int> = listOf(0, 1, 2, 3),
) {
    sealed interface Step {
        data class Run(val beat: Int) : Step
        data class Fact(val beat: Int) : Step
        /** [fact]'s question; [retry]: the missed one coming back. */
        data class Question(val fact: Int, val retry: Boolean) : Step
        data object HowLong : Step
        data object End : Step
    }

    var step: Step = Step.Run(0)
        private set
    /** New questions finished so far (the "round"). */
    var round = 0
        private set
    private val waiting = mutableListOf<Pair<Int, Int>>() // fact to the round it's due after
    val missed: List<Int> get() = waiting.map { it.first }

    fun runDone() {
        val s = step as? Step.Run ?: return
        step = Step.Fact(s.beat)
    }

    /** The fact (Titan.facts index) beat [beat] tells. */
    fun factOf(beat: Int): Int = runFacts[beat.coerceIn(0, runFacts.lastIndex)]

    fun factDone() {
        val s = step as? Step.Fact ?: return
        step = Step.Question(factOf(s.beat), retry = false)
    }

    /** The question was answered; [missedIt]: any wrong tap first. */
    fun answered(missedIt: Boolean) {
        val q = step as? Step.Question ?: return
        if (!q.retry) {
            if (missedIt) waiting += q.fact to round + 2
            round++
        }
        // (Missed again on its retry: Rory has shown the answer; it isn't asked a third time.)
        val ending = round >= runFacts.size
        val due = waiting.firstOrNull { it.second <= round || ending }
        step = when {
            due != null -> { waiting.remove(due); Step.Question(due.first, retry = true) }
            !ending -> Step.Run(round)
            else -> Step.HowLong
        }
    }

    fun howLongDone() { if (step == Step.HowLong) step = Step.End }

    /** The right picture's side: alternating left/right by question, the other side on a retry. */
    fun rightOnLeft(fact: Int, retry: Boolean): Boolean = (fact % 2 == 0) != retry

    /** Test hook: start straight at a step. */
    fun jump(to: Step, round: Int = 0) { step = to; this.round = round }
}
