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
            return place(DecoZone.FAR_BANK, listOf(DecoKind.PLANT, DecoKind.REED, DecoKind.ROCK), 6) +
                place(DecoZone.WATER_TOP, listOf(DecoKind.LILY, DecoKind.ROCK, DecoKind.REED), 3) +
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
