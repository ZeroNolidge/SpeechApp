package com.zeronolidge.speechapp.logic

import kotlin.random.Random

/**
 * test67: the five swamp looks. Lanes, buttons, the card spot and Rory's close-up never move;
 * only the colours, the sky's weather and the obstacle change.
 */
enum class TitanLook(val obstacle: Titan.Kind) {
    SUNNY(Titan.Kind.LOG),
    RAINY(Titan.Kind.ROCK),
    SUNSET(Titan.Kind.LILY),
    MISTY(Titan.Kind.LOG),
    JUNGLE(Titan.Kind.ROOT),
    // test68: two more bases (reedy marsh bank, flowery meadow bank).
    MARSH(Titan.Kind.LILY),
    MEADOW(Titan.Kind.ROCK);

    /** "sunny", "rainy", ...: the test hook's name for it. */
    val id: String get() = name.lowercase()

    companion object {
        fun byId(id: String?): TitanLook? = entries.firstOrNull { it.id == id }
    }
}

/**
 * A shuffled deck of 0 until [size]: every card is dealt once before any comes back, and the
 * first card of a fresh shuffle is never the one dealt last (so never the same twice in a row).
 */
class TitanDeck(val size: Int, order: List<Int> = emptyList(), last: Int = -1) {
    private val left = order.filter { it in 0 until size }.toMutableList()
    var last = last
        private set
    val remaining: List<Int> get() = left.toList()

    fun deal(rnd: Random): Int = deal(rnd, emptySet())

    /** The next card; a fresh shuffle keeps [avoid] (and the last card) off its front, and [exclude] is never dealt. */
    private fun deal(rnd: Random, avoid: Set<Int>, exclude: Set<Int> = emptySet()): Int {
        if (left.isEmpty()) {
            left += (0 until size).shuffled(rnd)
            val bad = avoid + last
            // The cards to keep off the front go to the back of the fresh deck.
            val (keep, back) = left.partition { it !in bad }
            if (keep.isNotEmpty()) { left.clear(); left += keep; left += back }
        }
        var at = left.indexOfFirst { it !in exclude }
        if (at < 0) {
            // Only excluded cards are left: start the next shuffle behind them (they stay for a later run).
            val fresh = (0 until size).shuffled(rnd).filter { it !in left && it !in exclude }
            val (keep, back) = fresh.partition { it != last && it !in avoid }
            left += keep; left += back
            at = left.indexOfFirst { it !in exclude }
        }
        val c = left.removeAt(at)
        last = c
        return c
    }

    /** [n] different cards (a visit's facts: never two the same in one visit). */
    fun deal(n: Int, rnd: Random, exclude: Set<Int> = emptySet()): List<Int> {
        val got = mutableListOf<Int>()
        repeat(n) { got += deal(rnd, got.toSet(), exclude) }
        return got
    }

    /** "3,0,4;2": the cards still to come, then the last one dealt. */
    fun save(): String = left.joinToString(",") + ";" + last

    companion object {
        fun load(size: Int, s: String?): TitanDeck {
            if (s.isNullOrBlank()) return TitanDeck(size)
            val parts = s.split(";")
            val order = parts[0].split(",").mapNotNull { it.trim().toIntOrNull() }
            val last = parts.getOrNull(1)?.trim()?.toIntOrNull() ?: -1
            return TitanDeck(size, order.distinct(), last)
        }
    }
}

/**
 * Aida's word rules for one visit: 5 words = 3 s / s-blend target words + 1 review word (a
 * target word from an earlier visit) + 1 easy win. No repeats within a visit; last visit's words
 * are less likely; every target word that is new in a visit comes back (as a target or the
 * review word) 2-3 visits later. New target words come from a shuffled deck of the whole pool,
 * so every word is used before any is new again. Easy wins go round least-recently-used, never
 * the same as last visit.
 */
class TitanWordPicker(
    /** Target word to the visit it was last on. */
    val lastSeen: MutableMap<String, Int> = mutableMapOf(),
    /** Target words that were new and still owe their comeback, to the visit they were new on. */
    val owed: MutableMap<String, Int> = mutableMapOf(),
    val easyLastSeen: MutableMap<String, Int> = mutableMapOf(),
    var deck: MutableList<String> = mutableListOf(),
    var visit: Int = 0,
    var lastVisit: List<String> = emptyList(),
) {
    data class Pick(val targets: List<String>, val review: String, val easy: String) {
        val all: List<String> get() = targets + review + easy
    }

    fun next(rnd: Random): Pick {
        visit++
        val v = visit
        val chosen = mutableListOf<String>()
        fun pickFresh(): String {
            // The deck of new words: skip anything already in this visit, prefer not last visit's.
            repeat(2) {
                if (deck.none { it !in chosen }) deck = Titan.targetWords.shuffled(rnd).toMutableList()
                val ok = deck.firstOrNull { it !in chosen && it !in lastVisit && it !in owed }
                    ?: deck.firstOrNull { it !in chosen && it !in owed }
                    ?: deck.firstOrNull { it !in chosen }
                if (ok != null) { deck.remove(ok); return ok }
                deck.clear()
            }
            return Titan.targetWords.first { it !in chosen }
        }
        // Words that owe their comeback, due once 2 visits have passed, the oldest first (a word
        // new 3 visits ago must come back now).
        val due = owed.filter { v - it.value >= 2 }.entries.sortedBy { it.value }.map { it.key }.toMutableList()
        // The review word: the oldest due comeback, else an earlier word not on last visit, else
        // any earlier word (visit 2), else (first visit) a new word.
        val review = due.removeFirstOrNull()
            ?: lastSeen.keys.filter { it !in lastVisit }.minByOrNull { lastSeen[it]!! }
            ?: lastSeen.keys.minByOrNull { rnd.nextInt(1000) }
            ?: pickFresh()
        chosen += review
        val targets = mutableListOf<String>()
        while (targets.size < 3 && due.isNotEmpty()) {
            val w = due.removeAt(0)
            if (w !in chosen) { targets += w; chosen += w }
        }
        while (targets.size < 3) {
            val w = pickFresh()
            targets += w; chosen += w
        }
        // Bookkeeping: new words owe a comeback; returning words have paid theirs.
        for (w in targets + review) {
            if (w in owed && v - owed[w]!! >= 1) owed.remove(w)
            else if (w !in lastSeen && w !in owed) owed[w] = v
            else if (lastSeen[w] != null && w !in owed && v - lastSeen[w]!! > 3) owed[w] = v
            lastSeen[w] = v
        }
        val easy = Titan.easyWords
            .filter { it !in lastVisit }
            .minByOrNull { (easyLastSeen[it] ?: -1) * 1000 + rnd.nextInt(1000) }!!
        easyLastSeen[easy] = v
        val pick = Pick(targets.toList(), review, easy)
        lastVisit = pick.all
        return pick
    }

    fun save(): String = listOf(
        visit.toString(),
        lastSeen.entries.joinToString(",") { "${it.key}:${it.value}" },
        owed.entries.joinToString(",") { "${it.key}:${it.value}" },
        easyLastSeen.entries.joinToString(",") { "${it.key}:${it.value}" },
        deck.joinToString(","),
        lastVisit.joinToString(","),
    ).joinToString("|")

    companion object {
        private fun map(s: String?, pool: List<String>): MutableMap<String, Int> =
            (s ?: "").split(",").mapNotNull { e ->
                val k = e.substringBefore(":", ""); val n = e.substringAfter(":", "").toIntOrNull()
                if (k in pool && n != null) k to n else null
            }.toMap().toMutableMap()

        fun load(s: String?): TitanWordPicker {
            if (s.isNullOrBlank()) return TitanWordPicker()
            val p = s.split("|")
            val all = Titan.targetWords + Titan.easyWords
            return TitanWordPicker(
                lastSeen = map(p.getOrNull(1), Titan.targetWords),
                owed = map(p.getOrNull(2), Titan.targetWords),
                easyLastSeen = map(p.getOrNull(3), Titan.easyWords),
                deck = (p.getOrNull(4) ?: "").split(",").filter { it in Titan.targetWords }.distinct().toMutableList(),
                visit = p.getOrNull(0)?.toIntOrNull() ?: 0,
                lastVisit = (p.getOrNull(5) ?: "").split(",").filter { it in all },
            )
        }
    }
}

/**
 * One visit's plan: its look, its 2-3 facts (Titan.facts indexes, from the fact deck) and its
 * word fish (Titan.words indexes: the "sss" warm-up, then the five), split over the beats.
 */
data class TitanPlan(
    val look: TitanLook,
    val facts: List<Int>,
    val words: List<Int>,
    /** test68: this run's mix of time, weather, water, foreground and animals. */
    val scenery: TitanScenery = TitanScenery.native(look),
) {
    /** The words each beat's fish carry (3 fish at most per beat). */
    val beatWords: List<List<Int>>
        get() {
            val n = facts.size
            val per = (words.size + n - 1) / n
            return List(n) { b -> words.drop(b * per).take(per) }
        }
}

/** The randomizer and its saved state (Progress keeps [save] under "titan_variety"). */
class TitanVariety(
    val looks: TitanDeck = TitanDeck(TitanLook.entries.size),
    val facts: TitanDeck = TitanDeck(Titan.facts.size),
    val words: TitanWordPicker = TitanWordPicker(),
    /** test68: the animal deck, and the last run's "time,weather,water" (each changes every run). */
    val animals: TitanDeck = TitanDeck(Animal.entries.size),
    var lastMix: List<Int> = emptyList(),
) {
    /** test68: this run's scenery: time, weather and water each differ from last run's. */
    fun nextScenery(look: TitanLook, rnd: Random): TitanScenery {
        fun <T> pick(all: List<T>, i: Int): Int {
            val last = lastMix.getOrNull(i) ?: -1
            val opts = all.indices.filter { it != last }
            return opts[rnd.nextInt(opts.size)]
        }
        val ti = pick(TimeOfDay.entries, 0)
        val wi = pick(Weather.entries, 1)
        val ci = pick(WaterTint.entries, 2)
        lastMix = listOf(ti, wi, ci)
        val time = TimeOfDay.entries[ti]; val weather = Weather.entries[wi]
        // 2-3 different animals from a shuffled deck (all used before any repeats), skipping any that
        // would be out of place in this weather or hour.
        val want = 1 + rnd.nextInt(2)
        val got = mutableListOf<Animal>()
        var guard = 0
        while (got.size < want && guard++ < 40) {
            val a = Animal.entries[animals.deal(rnd)]
            if (a.allowed(time, weather) && a !in got) got += a
        }
        return TitanScenery(look, time, weather, WaterTint.entries[ci], rnd.nextInt(1, 1_000_000), got)
    }

    fun nextPlan(rnd: Random, factCount: Int = 2 + rnd.nextInt(2)): TitanPlan {
        val look = TitanLook.entries[looks.deal(rnd)]
        // The scenery first: a fact about an animal (the crocodile cousins) is only used in a run that shows it.
        val scenery = nextScenery(look, rnd)
        val fs = facts.deal(factCount.coerceIn(2, 3), rnd, Animal.hiddenFacts(scenery.animals))
        val pick = words.next(rnd)
        val ws = (listOf(Titan.WARMUP) + pick.targets.take(1) + pick.easy + pick.targets.drop(1) + pick.review)
            .map { Titan.wordIndex(it) }
        return TitanPlan(look, fs, ws, scenery)
    }

    fun save(): String = looks.save() + "#" + facts.save() + "#" + words.save() + "#" + animals.save() + "#" + lastMix.joinToString(",")

    companion object {
        const val KEY = "titan_variety"
        fun load(s: String?): TitanVariety {
            val p = (s ?: "").split("#")
            return TitanVariety(
                TitanDeck.load(TitanLook.entries.size, p.getOrNull(0)),
                TitanDeck.load(Titan.facts.size, p.getOrNull(1)),
                TitanWordPicker.load(p.getOrNull(2)),
                TitanDeck.load(Animal.entries.size, p.getOrNull(3)),
                p.getOrNull(4).orEmpty().split(",").mapNotNull { it.trim().toIntOrNull() }.takeIf { it.size == 3 } ?: emptyList(),
            )
        }
    }
}

/**
 * test67: the scene effects' rules, kept here so they are testable: rain and fireflies stay out
 * of the keep-out boxes (the word card, Rory's close-up and Rory himself), and every mangrove
 * root arch stays inside a single lane.
 */
object TitanScene {
    data class Drop(val x: Float, val y: Float, val len: Float, val alpha: Float = RAIN_ALPHA)
    data class Fly(val x: Float, val y: Float, val r: Float)

    /** Sparse, slow rain: [RAIN_DROPS] drops falling at [RAIN_SPEED] screen heights a second. */
    const val RAIN_DROPS = 22
    const val RAIN_SPEED = 0.16f
    const val RAIN_ALPHA = 0x99 / 255f
    /** Every drop falls with the same gentle wind: this far left per pixel down. */
    const val RAIN_SLANT = 0.15f
    const val FIREFLIES = 9

    private fun hit(x: Float, y: Float, w: Float, h: Float, keepOut: List<Titan.Box>, gap: Float) =
        keepOut.any { it.overlaps(Titan.Box(x, y, w, h), gap) }

    private fun mix(value: UInt): UInt {
        var v = value
        v = (v xor (v shr 16)) * 0x7feb352du
        v = (v xor (v shr 15)) * 0x846ca68bu
        return v xor (v shr 16)
    }

    /** Deterministic, independent values in [0, 1) for each drop, property and fall. */
    private fun rainRandom(i: Int, salt: Int, cycle: Int = 0): Float {
        var v = mix((i + 1).toUInt() * 0x9e3779b9u xor (salt + 1).toUInt() * 0x85ebca6bu)
        v = mix(v xor mix(cycle.toUInt() + 0x165667b1u))
        return (v shr 8).toInt() / 16777216f
    }

    private fun positiveMod(v: Float, m: Float): Float = ((v % m) + m) % m

    // Spread the initial fall phases through the height, in a separately shuffled order,
    // so that random clumps do not leave large patches without rain.
    private val rainPhases = FloatArray(RAIN_DROPS).also { phases ->
        val order = (0 until RAIN_DROPS).sortedBy { rainRandom(it, 5) }
        for (rank in 0 until RAIN_DROPS) {
            val i = order[rank]
            phases[i] = (rank + 0.15f + 0.70f * rainRandom(i, 1)) / RAIN_DROPS
        }
    }

    fun rain(w: Float, h: Float, t: Float, keepOut: List<Titan.Box>): List<Drop> {
        val out = ArrayList<Drop>(RAIN_DROPS)
        if (w <= 0f || h <= 0f) return out
        for (i in 0 until RAIN_DROPS) {
            val speed = 0.75f + 0.50f * rainRandom(i, 0)
            val phase = rainPhases[i]
            val len = h * 0.035f * (0.70f + 0.60f * rainRandom(i, 2))
            val alpha = RAIN_ALPHA * (0.85f + 0.30f * rainRandom(i, 3))
            val progress = t * RAIN_SPEED * speed + phase
            val cycle = kotlin.math.floor(progress)
            val f = progress - cycle
            // The whole streak is offscreen when it wraps from the bottom to the top.
            val margin = 4f
            val y = f * (h + len * 2f) - len
            // Fall straight with the wind, along the same slant for every drop.
            val left = -margin
            val right = w + len * RAIN_SLANT + margin
            val span = right - left
            val rawX = rainRandom(i, 4, cycle.toInt()) * span - y * RAIN_SLANT - left
            val x = left + positiveMod(rawX, span)
            if (!hit(x - 2f, y, 4f, len, keepOut, 10f)) out += Drop(x, y, len, alpha)
        }
        return out
    }

    /** How far a firefly's soft glow reaches, in multiples of its core radius. */
    const val FLY_GLOW = 2.6f

    /** A firefly's full drawn extent (core plus glow) as a box. */
    fun flyBox(f: Fly) = Titan.Box(f.x - f.r * FLY_GLOW, f.y - f.r * FLY_GLOW, f.r * FLY_GLOW * 2f, f.r * FLY_GLOW * 2f)

    /**
     * test68d: fireflies drift only in the sky band above the far bank's foot ([horizon]), like the
     * dragonflies and butterflies, with their whole glow above the water and below the top edge.
     * They are left out where their glow would touch a keep-out box (the word card, Rory's close-up,
     * Rory, and the corner buttons).
     */
    fun fireflies(w: Float, h: Float, horizon: Float, t: Float, keepOut: List<Titan.Box>): List<Fly> {
        val out = ArrayList<Fly>(FIREFLIES)
        val band = h / Titan.LANES
        // Keep the glow inside a sky band that is short on every screen.
        val r = minOf(h * 0.009f + 2f, horizon * 0.17f / FLY_GLOW)
        val g = r * FLY_GLOW
        val top = g + 1f
        val bottom = horizon - g - band * 0.012f
        if (bottom <= top) return out
        for (i in 0 until FIREFLIES) {
            val bx = ((i * 0.6180339f + 0.07f) % 1f) * w
            val by = top + ((i * 0.381966f + 0.2f) % 1f) * (bottom - top)
            val x = bx + w * 0.04f * kotlin.math.sin(t * 0.35f + i * 1.7f)
            val wob = (bottom - top) * 0.5f * kotlin.math.cos(t * 0.27f + i * 2.3f)
            val y = (by + wob).coerceIn(top, bottom)
            val f = Fly(x, y, r)
            if (!flyBox(f).let { fb -> keepOut.any { it.overlaps(fb, 6f) } }) out += f
        }
        return out
    }

    /** A mangrove root arch in [lane]: its top and its feet (screen px), both inside that lane. */
    fun rootSpan(lane: Int, band: Float): Pair<Float, Float> {
        val laneTop = band * lane
        return (laneTop + band * 0.2f) to (laneTop + band * 0.97f)
    }

    /** The lane a y position is in (0 top .. 2 bottom). */
    fun laneOf(y: Float, band: Float): Int = (y / band).toInt().coerceIn(0, Titan.LANES - 1)
}
