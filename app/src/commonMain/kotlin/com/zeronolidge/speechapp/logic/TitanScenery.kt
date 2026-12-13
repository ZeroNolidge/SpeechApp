package com.zeronolidge.speechapp.logic

import kotlin.math.hypot
import kotlin.random.Random

/**
 * test68: Titan's scenery. A run's picture is a base [TitanLook] (bank, trees, obstacle) mixed
 * with a time of day, the weather and the water's colour, plus a seeded foreground (plants,
 * rocks, logs, lily pads, reeds and mangrove roots) and 2-3 gentle ambient animals. Nothing here
 * touches the words, facts, voice or lanes: it is all background decoration.
 */
enum class TimeOfDay { MORNING, DAY, SUNSET, DUSK }
enum class Weather { CLEAR, CLOUDY, RAIN, MIST }
enum class WaterTint { TEAL, BLUE, GREEN, TURQUOISE }

/** Where an ambient animal lives. Nothing ever swims in or sits on a lane, so none can look like a word fish. */
enum class AnimalHome { FAR_BANK, NEAR_BANK, EDGE_PAD, AIR }

/**
 * The ambient animals: purely decorative (no tapping, no sound, no reaction, Rory never mentions
 * them). None is a Titan word (no fish, snake, seal or snail).
 */
enum class Animal {
    TURTLE, FROG, DRAGONFLY, HERON, CROC, BUTTERFLY, BUNNY;

    /** "turtle", "frog", ...: the test hook's name for it (no speech: never a voice line). */
    val id: String get() = name.lowercase()

    /** A word that shows up in a fact about it ("croc" matches "crocodile", "dragonfl" matches "dragonflies"). */
    val keyword: String get() = id.let { if (it.length > 6) it.dropLast(1) else it }

    /** Butterflies and dragonflies stay home in the rain; butterflies also at dusk; sunbathers want daylight. */
    fun allowed(time: TimeOfDay, weather: Weather): Boolean = when (this) {
        BUTTERFLY -> weather != Weather.RAIN && time != TimeOfDay.DUSK
        DRAGONFLY -> weather != Weather.RAIN
        CROC, TURTLE -> weather != Weather.RAIN && time != TimeOfDay.DUSK
        else -> true
    }

    /** Where it is this run: some can be on either bank. */
    fun home(seed: Int): AnimalHome = when (this) {
        HERON -> AnimalHome.FAR_BANK
        FROG -> AnimalHome.EDGE_PAD
        DRAGONFLY, BUTTERFLY -> AnimalHome.AIR
        TURTLE, CROC, BUNNY -> if ((seed + ordinal).mod(2) == 0) AnimalHome.FAR_BANK else AnimalHome.NEAR_BANK
    }

    companion object {
        fun byId(id: String?): Animal? = entries.firstOrNull { it.id == id }

        /** The animal a fact is about, if any ("Crocodile cousins lived nearby." is about the croc). */
        fun ofFact(line: String): Animal? {
            val l = line.lowercase()
            return entries.firstOrNull { it.keyword in l }
        }

        /** Titan.facts indexes a run may NOT use because their animal is not on screen. */
        fun hiddenFacts(shown: Collection<Animal>): Set<Int> =
            Titan.facts.indices.filter { i -> ofFact(Titan.facts[i].line)?.let { it !in shown } ?: false }.toSet()
    }
}

/** Far-off background pieces shuffled per run on top of the base look. */
enum class FarKind { HILLS, VOLCANO, PALMS }
data class FarPiece(val kind: FarKind, val at: Float, val size: Float)

/** The edge strips the foreground lives in (in lane heights, [band]); the lanes' middles stay clear. */
object TitanEdges {
    /** Far-bank props stand on the horizon and are at most this tall. */
    const val FAR_H = 0.2f
    /** Shore-edge lily pads / reeds / rocks: centred just under the horizon, at most this tall. */
    const val EDGE_Y = 0.07f
    const val EDGE_H = 0.14f
    /** Near-bank props rise from the bottom of the screen, at most this tall. */
    const val NEAR_H = 0.24f
    /** The top and bottom of a zone's strip in screen px, for the [DecoZone] props or animals. */
    fun span(zone: DecoZone, band: Float, horizon: Float, h: Float): Pair<Float, Float> = when (zone) {
        DecoZone.FAR_BANK -> (horizon - band * FAR_H) to horizon
        DecoZone.WATER_TOP -> (horizon + band * EDGE_Y - band * EDGE_H / 2f) to (horizon + band * EDGE_Y + band * EDGE_H / 2f)
        DecoZone.NEAR_BANK -> (h - band * NEAR_H) to h
    }
}

enum class DecoKind { PLANT, ROCK, LOG, LILY, REED, ROOT }
enum class DecoZone { FAR_BANK, WATER_TOP, NEAR_BANK }

/** One foreground prop: where along its zone's repeating strip (0..1), how big, and its colour tone. */
data class Deco(val kind: DecoKind, val zone: DecoZone, val at: Float, val size: Float, val flip: Boolean, val tone: Int)

data class TitanScenery(
    val look: TitanLook,
    val time: TimeOfDay = TimeOfDay.DAY,
    val weather: Weather = Weather.CLEAR,
    val water: WaterTint = WaterTint.TEAL,
    val seed: Int = 1,
    val animals: List<Animal> = emptyList(),
) {
    /** Far-off pieces (hills, a smoking volcano, palm clusters), 1-2 per run, from the seed. */
    val far: List<FarPiece> by lazy {
        val rnd = Random(seed * 31 + 5)
        val kinds = FarKind.entries.shuffled(rnd).take(1 + rnd.nextInt(2))
        kinds.mapIndexed { i, k -> FarPiece(k, (i + 0.15f + 0.7f * rnd.nextFloat()) / kinds.size, 0.8f + 0.4f * rnd.nextFloat()) }
    }

    /** Cloud shape set (0 puffy, 1 long wisps, 2 round cluster). */
    val cloudStyle: Int get() = (seed / 3).mod(3)

    /** The foreground, the same for the same [seed] and look. */
    val deco: List<Deco> by lazy { decorate(look, seed) }

    /** How many sky clouds (0..4). */
    val clouds: Int get() = when (weather) {
        Weather.CLEAR -> seed.mod(3)
        Weather.CLOUDY, Weather.RAIN -> 4
        Weather.MIST -> 1
    }

    /** Soft fireflies at dusk, unless it rains. */
    val fireflies: Boolean get() = time == TimeOfDay.DUSK && weather != Weather.RAIN

    val rain: Boolean get() = weather == Weather.RAIN
    val mist: Boolean get() = weather == Weather.MIST

    /** "dusk/mist/blue" etc., for logs and screenshots. */
    val label: String get() = "${look.id}/${time.name.lowercase()}/${weather.name.lowercase()}/${water.name.lowercase()}"

    companion object {
        /** The test67 scene each base look used to be on its own (hooks and old screenshots). */
        fun native(look: TitanLook, seed: Int = 7): TitanScenery = when (look) {
            TitanLook.SUNNY -> TitanScenery(look, TimeOfDay.DAY, Weather.CLEAR, WaterTint.TEAL, seed)
            TitanLook.RAINY -> TitanScenery(look, TimeOfDay.DAY, Weather.RAIN, WaterTint.TEAL, seed)
            TitanLook.SUNSET -> TitanScenery(look, TimeOfDay.SUNSET, Weather.CLEAR, WaterTint.TEAL, seed)
            TitanLook.MISTY -> TitanScenery(look, TimeOfDay.DUSK, Weather.MIST, WaterTint.TEAL, seed)
            TitanLook.JUNGLE -> TitanScenery(look, TimeOfDay.DAY, Weather.CLEAR, WaterTint.GREEN, seed)
            TitanLook.MARSH -> TitanScenery(look, TimeOfDay.MORNING, Weather.CLEAR, WaterTint.TURQUOISE, seed)
            TitanLook.MEADOW -> TitanScenery(look, TimeOfDay.DAY, Weather.CLOUDY, WaterTint.BLUE, seed)
        }

        /** Strip positions closer than this (as a fraction of the strip) never happen in one zone. */
        const val MIN_GAP = 0.06f

        /** 3-4 prop kinds for the run (jungle always has roots, marsh always reeds), placed from [seed]. */
        fun decorate(look: TitanLook, seed: Int): List<Deco> {
            val rnd = Random(seed * 7919 + look.ordinal)
            val must = when (look) { TitanLook.JUNGLE -> DecoKind.ROOT; TitanLook.MARSH -> DecoKind.REED; else -> null }
            val kinds = (listOfNotNull(must) + DecoKind.entries.filter { it != must }.shuffled(rnd)).take(3 + rnd.nextInt(2))
            fun place(zone: DecoZone, allowed: List<DecoKind>, count: Int): List<Deco> {
                val pool = kinds.filter { it in allowed }
                if (pool.isEmpty()) return emptyList()
                return List(count) { i ->
                    // The first slots show every kind once, then random ones; jungle's near bank is mostly roots.
                    var k = pool[i % pool.size]
                    if (look == TitanLook.JUNGLE && zone == DecoZone.NEAR_BANK && rootOk(pool) && i >= pool.size && i % 2 == 0) k = DecoKind.ROOT
                    Deco(k, zone, 0f, 0.75f + 0.5f * rnd.nextFloat(), rnd.nextBoolean(), rnd.nextInt(3))
                }.shuffled(rnd).let { l -> l.mapIndexed { i, d -> d.copy(at = (i + 0.2f + 0.6f * rnd.nextFloat()) / count) } }
            }
            // test68c: nothing decorative in the water, so the old shore-edge pieces sit on the bottom bank.
            return place(DecoZone.FAR_BANK, listOf(DecoKind.PLANT, DecoKind.REED, DecoKind.ROCK), 6) +
                place(DecoZone.NEAR_BANK, listOf(DecoKind.PLANT, DecoKind.REED, DecoKind.ROCK, DecoKind.LOG, DecoKind.ROOT, DecoKind.LILY), 6)
        }

        private fun rootOk(pool: List<DecoKind>) = DecoKind.ROOT in pool

        /**
         * How visible (0..1) a thing in [box] should be: 0 on any keep-out box, fading in over
         * [fade] px beyond it. Animals use this so they never sit over Rory, Bear, the picture
         * cards, the corner buttons or "Got it".
         */
        fun clearance(box: Titan.Box, avoid: List<Titan.Box>, fade: Float = 40f): Float {
            var k = 1f
            for (a in avoid) {
                val dx = maxOf(0f, maxOf(box.x - a.right, a.x - box.right))
                val dy = maxOf(0f, maxOf(box.y - a.bottom, a.y - box.bottom))
                val d = hypot(dx, dy)
                k = minOf(k, (d / fade).coerceIn(0f, 1f))
            }
            return k
        }
    }
}

/**
 * test68b: where each ambient animal is drawn, as pure geometry so the lane-clear rule is testable.
 * Every animal stays on a shore, the far bank, or in the sky over the far bank: never in the open
 * water between the far bank's foot ([horizon]) and the bottom shore's top.
 */
object TitanAnimals {
    /** The bottom shore strip (lane heights): its top is where the open water ends. */
    const val SHORE_H = 0.28f

    /** A box in band units around the animal's anchor, plus its anchor (x, y) in band units. */
    data class Shape(val dx: Float, val dy: Float, val w: Float, val h: Float)

    private fun fract(x: Float) = x - kotlin.math.floor(x)
    private fun hashf(n: Float) = fract(kotlin.math.abs(kotlin.math.sin(n * 12.9898f) * 43758.547f))
    private fun posMod(x: Float, m: Float): Float { val r = x % m; return if (r < 0f) r + m else r }

    fun phase(a: Animal, idx: Int, seed: Int) = hashf(seed * 0.37f + a.ordinal * 7.1f + idx)

    /** The animal's home this run; the croc is pinned to the bottom shore. */
    fun home(a: Animal, seed: Int): AnimalHome = if (a == Animal.CROC) AnimalHome.NEAR_BANK else a.home(seed)

    /** Size unit in px: a lane's height, capped on narrow screens for the bottom-shore animals. */
    fun unit(a: Animal, seed: Int, w: Float, band: Float): Float =
        if (a in listOf(Animal.CROC, Animal.TURTLE, Animal.BUNNY) && home(a, seed) == AnimalHome.NEAR_BANK) minOf(band, w * 0.5f) else band

    /** The animal's box relative to its anchor, in units of [unit]. */
    fun shape(a: Animal, seed: Int): Shape = when (a) {
        Animal.HERON -> { val H = 0.34f; Shape(-H * 0.3f, -H, H * 0.6f, H * 1.05f) }
        Animal.FROG -> { val s = 0.24f; Shape(-s * 0.8f, -s * 0.9f, s * 1.6f, s * 1.14f) }
        Animal.BUTTERFLY -> { val s = 0.11f; Shape(-s, -s * 0.7f, s * 2f, s * 1.4f) }
        Animal.DRAGONFLY -> { val s = 0.15f; Shape(-s, -s * 0.7f, s * 2f, s * 1.4f) }
        else -> {
            val far = home(a, seed) == AnimalHome.FAR_BANK
            val s = if (far) 0.16f else 0.19f
            when (a) {
                Animal.CROC -> { val L2 = s * 2.6f; Shape(-L2 * 0.5f, -s * 0.9f, L2 * 1.05f, s) }
                Animal.TURTLE -> Shape(-s * 1.1f, -s * 1.0f, s * 2.2f, s * 1.0f)
                else -> Shape(-s * 0.7f, -s * 1.2f, s * 1.4f, s * 1.25f)
            }
        }
    }

    /** Where along its strip the animal is (px), sliding slowly with the bank. */
    fun x(a: Animal, idx: Int, seed: Int, w: Float, scroll: Float, t: Float): Float {
        val ph = phase(a, idx, seed)
        val P = w * 1.3f
        if (a == Animal.DRAGONFLY || a == Animal.BUTTERFLY) {
            val sp = if (a == Animal.BUTTERFLY) 0.045f else 0.06f
            return w * (0.5f + 0.38f * kotlin.math.sin(t * sp + ph * 6.28f))
        }
        val par = when {
            a == Animal.HERON || a == Animal.FROG -> 0.35f
            home(a, seed) == AnimalHome.FAR_BANK -> 0.35f
            else -> 0.5f
        }
        return posMod(w * (0.2f + 0.6f * ph) - scroll * par * w + w * 0.15f, P) - w * 0.15f
    }

    /** The animal's anchor y (px): feet for bank animals, the pad for the frog, the middle for fliers. */
    fun y(a: Animal, idx: Int, seed: Int, w: Float, h: Float, band: Float, horizon: Float, t: Float): Float {
        val ph = phase(a, idx, seed)
        return when (a) {
            Animal.HERON -> horizon - band * 0.34f * 0.05f - 0.5f
            // The frog's pad rests on the far bank, its bottom at the bank's foot.
            Animal.FROG -> horizon - band * 0.062f + kotlin.math.sin(t * 1.1f + ph * 5f) * band * 0.24f * 0.015f
            Animal.DRAGONFLY, Animal.BUTTERFLY -> {
                val sp = if (a == Animal.BUTTERFLY) 0.045f else 0.06f
                val sz = if (a == Animal.BUTTERFLY) 0.11f else 0.15f
                val yTop = band * 0.05f + sz * band * 0.7f
                // The lowest the flier goes keeps its whole box above the far bank's foot.
                val yLow = horizon - sz * band * 0.7f - band * 0.012f
                val span = (yLow - yTop).coerceAtLeast(0f)
                yTop + span * (0.5f + 0.4f * kotlin.math.sin(t * sp * 1.7f + ph * 9f)) + kotlin.math.sin(t * 1.3f) * band * 0.008f
            }
            else -> if (home(a, seed) == AnimalHome.FAR_BANK) horizon - band * 0.012f else h - band * 0.03f
        }
    }

    /** The animal's drawn bounds (px) at this moment. */
    fun bounds(a: Animal, idx: Int, seed: Int, w: Float, h: Float, band: Float, horizon: Float, scroll: Float, t: Float): Titan.Box {
        val u = unit(a, seed, w, band)
        val sh = shape(a, seed)
        val ax = x(a, idx, seed, w, scroll, t)
        val ay = y(a, idx, seed, w, h, band, horizon, t)
        return Titan.Box(ax + sh.dx * u, ay + sh.dy * u, sh.w * u, sh.h * u)
    }

    /** The open water: from the far bank's foot down to the bottom shore's top. */
    fun openWater(h: Float, band: Float, horizon: Float) = Titan.Box(-1e6f, horizon, 2e6f, h - band * SHORE_H - horizon)
}

/** test68c: foreground pieces' sizes and bounds (px), shared by the drawing and the lane-clear test. */
object TitanDeco {
    const val SCALE = 1.5f

    /** Size unit in px for a piece in [zone]. */
    fun size(d: Deco, w: Float, band: Float): Float = when (d.zone) {
        DecoZone.FAR_BANK -> band * TitanEdges.FAR_H * 0.75f * d.size * 0.8f * SCALE
        DecoZone.WATER_TOP -> band * TitanEdges.EDGE_H * 0.8f * d.size * 0.8f * SCALE
        // The bottom bank is only SHORE_H tall and holds the shore animals, so its pieces grow
        // wider (the bottom bank is drawn with a taller strip) but must stay inside it.
        DecoZone.NEAR_BANK -> minOf(minOf(band, w * 0.5f) * 0.19f * d.size * NEAR_SCALE, fitNear(d.kind, band))
    }

    /** Bottom-bank pieces are drawn at most this much bigger than in test68b. */
    const val NEAR_SCALE = 1.25f

    /** Largest size whose top stays on the bottom bank (a small margin under the water line). */
    private fun fitNear(kind: DecoKind, band: Float): Float {
        val room = band * (TitanAnimals.SHORE_H - 0.05f * 0.6f - 0.01f)
        return room / extent(kind, 1f).first
    }

    /** Ground point y (px) a piece is drawn standing on (far-bank pieces are lifted by their downward reach). */
    fun drawGroundY(d: Deco, w: Float, h: Float, band: Float, horizon: Float): Float =
        groundY(d.zone, h, band, horizon) - if (d.zone == DecoZone.FAR_BANK) extent(d.kind, size(d, w, band)).second else 0f

    /** Ground point y (px) a piece stands on. */
    fun groundY(zone: DecoZone, h: Float, band: Float, horizon: Float): Float = when (zone) {
        // test68c: rooted so the lowest leaf tip sits on the bank's foot, not in the water.
        DecoZone.FAR_BANK -> horizon
        DecoZone.WATER_TOP -> horizon
        DecoZone.NEAR_BANK -> h - band * 0.05f * 0.6f
    }

    /** How far above (and below, for lily pads) its ground point a piece of size [s] reaches. */
    fun extent(kind: DecoKind, s: Float): Pair<Float, Float> = when (kind) {
        DecoKind.PLANT -> (s * 1.1f + s * 0.06f) to (s * 0.06f)
        DecoKind.REED -> (s * 1.6f + s * 0.31f) to 0f
        DecoKind.ROCK -> (s * 0.64f) to (s * 0.1f)
        DecoKind.LOG -> (s * 0.5f) to 0f
        DecoKind.LILY -> (s * 0.42f) to (s * 0.07f)
        DecoKind.ROOT -> (s * 0.95f + s * 0.03f + s * 0.4f) to 0f
    }

    /** Half-width of a piece. */
    fun halfWidth(kind: DecoKind, s: Float): Float = when (kind) {
        DecoKind.LOG -> s * 1.0f
        DecoKind.ROOT -> s * 0.7f
        else -> s * 0.8f
    }

    /** A piece's bounds when drawn at horizontal position [x]. */
    fun bounds(d: Deco, x: Float, w: Float, h: Float, band: Float, horizon: Float): Titan.Box {
        val s = size(d, w, band)
        val gy = drawGroundY(d, w, h, band, horizon)
        val (up, down) = extent(d.kind, s)
        val hw = halfWidth(d.kind, s)
        return Titan.Box(x - hw, gy - up, hw * 2f, up + down)
    }
}
