package com.zeronolidge.speechapp.logic

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** test68: Titan's scenery mix, foreground, far pieces and ambient animals. */
class SceneryTest {
    private fun plans(seed: Int, n: Int): List<TitanPlan> {
        val rnd = Random(seed)
        var v = TitanVariety()
        return List(n) { val p = v.nextPlan(rnd); v = TitanVariety.load(v.save()); p }
    }

    @Test fun timeWeatherAndWaterChangeEveryRun() {
        for (seed in 0 until 20) {
            val sc = plans(seed, 40).map { it.scenery }
            sc.zipWithNext().forEach { (a, b) ->
                assertNotEquals(a.time, b.time); assertNotEquals(a.weather, b.weather); assertNotEquals(a.water, b.water)
            }
            // Over time every value of each part shows up, and many different mixes.
            assertEquals(TimeOfDay.entries.toSet(), sc.map { it.time }.toSet())
            assertEquals(Weather.entries.toSet(), sc.map { it.weather }.toSet())
            assertEquals(WaterTint.entries.toSet(), sc.map { it.water }.toSet())
            assertTrue(sc.map { it.label }.toSet().size >= 30)
        }
        assertEquals(7, TitanLook.entries.size)
        assertEquals(7 * 4 * 4 * 4, TitanLook.entries.size * TimeOfDay.entries.size * Weather.entries.size * WaterTint.entries.size)
    }

    @Test fun oneOrTwoAnimalsAllowedHereAndNeverAWordCardAnimal() {
        val wordTexts = Titan.words.map { it.text }.toSet()
        for (a in Animal.entries) {
            assertFalse(a.id in wordTexts, "${a.id} is a word card")
            assertFalse(a.id in listOf("fish", "snake", "seal", "snail"))
        }
        val seen = mutableSetOf<Animal>()
        for (seed in 0 until 20) for (p in plans(seed, 40)) {
            val s = p.scenery
            assertTrue(s.animals.size in 1..2, "${s.animals}")
            assertEquals(s.animals.size, s.animals.distinct().size)
            s.animals.forEach { assertTrue(it.allowed(s.time, s.weather), "${it.id} in ${s.label}") }
            seen += s.animals
        }
        assertEquals(Animal.entries.toSet(), seen)
    }

    @Test fun animalsLiveOnBanksPadsOrInTheAirNeverInALane() {
        for (a in Animal.entries) for (seed in 0 until 10) {
            val home = a.home(seed)
            assertTrue(home in AnimalHome.entries)
        }
        assertEquals(AnimalHome.AIR, Animal.DRAGONFLY.home(3))
        assertEquals(AnimalHome.AIR, Animal.BUTTERFLY.home(3))
        assertEquals(AnimalHome.EDGE_PAD, Animal.FROG.home(3))
        assertEquals(AnimalHome.FAR_BANK, Animal.HERON.home(3))
        assertTrue(Animal.entries.none { it.name == "RIPPLE" })
    }

    @Test fun animalFactsOnlyPlayWhenTheAnimalIsShown() {
        // The crocodile cousins fact is about the croc; no other fact is about an ambient animal.
        assertEquals(Animal.CROC, Animal.ofFact(Titan.facts[15].line))
        assertEquals(listOf(15), Titan.facts.indices.filter { Animal.ofFact(Titan.facts[it].line) != null })
        assertEquals(setOf(15), Animal.hiddenFacts(listOf(Animal.FROG)))
        assertEquals(emptySet(), Animal.hiddenFacts(listOf(Animal.CROC)))
        var withCroc = 0
        for (seed in 0 until 30) for (p in plans(seed, 60)) {
            val about = p.facts.mapNotNull { Animal.ofFact(Titan.facts[it].line) }
            about.forEach { assertTrue(it in p.scenery.animals, "fact about $it but only ${p.scenery.animals} shown") }
            if (15 in p.facts) { withCroc++; assertTrue(Animal.CROC in p.scenery.animals) }
        }
        assertTrue(withCroc > 20, "the croc fact still comes up: $withCroc")
    }

    @Test fun deckExcludesCardsAndStillCycles() {
        val rnd = Random(4)
        val d = TitanDeck(6)
        val got = mutableListOf<Int>()
        repeat(40) { got += d.deal(2, rnd, setOf(3)) }
        assertFalse(3 in got)
        assertEquals(setOf(0, 1, 2, 4, 5), got.toSet())
        got.chunked(5).filter { it.size == 5 }.forEach { assertEquals(5, it.toSet().size) }
    }

    @Test fun foregroundIsSeededEdgeOnlyAndSpaced() {
        val allowed = mapOf(
            DecoZone.FAR_BANK to setOf(DecoKind.PLANT, DecoKind.REED, DecoKind.ROCK),
            DecoZone.WATER_TOP to setOf(DecoKind.LILY, DecoKind.ROCK, DecoKind.REED),
            DecoZone.NEAR_BANK to DecoKind.entries.toSet(),
        )
        for (look in TitanLook.entries) for (seed in 1 until 60) {
            val d = TitanScenery.decorate(look, seed)
            assertEquals(d, TitanScenery.decorate(look, seed), "same seed, same foreground")
            assertTrue(d.map { it.kind }.toSet().size >= 3)
            if (look == TitanLook.JUNGLE) assertTrue(DecoKind.ROOT in d.map { it.kind })
            if (look == TitanLook.MARSH) assertTrue(DecoKind.REED in d.map { it.kind })
            for ((zone, ds) in d.groupBy { it.zone }) {
                assertTrue(ds.all { it.kind in allowed.getValue(zone) })
                assertTrue(ds.all { it.at in 0f..1f && it.size in 0.7f..1.3f })
                ds.map { it.at }.sorted().zipWithNext().forEach { (a, b) -> assertTrue(b - a >= TitanScenery.MIN_GAP, "$a $b") }
            }
        }
        assertNotEquals(TitanScenery.decorate(TitanLook.SUNNY, 1), TitanScenery.decorate(TitanLook.SUNNY, 2))
    }

    @Test fun edgeStripsStayOffTheLanes() {
        for (h in listOf(712f, 1024f)) {
            val band = h / Titan.LANES
            val horizon = band * 0.7f - band * 0.42f
            val (ft, fb) = TitanEdges.span(DecoZone.FAR_BANK, band, horizon, h)
            val (wt, wb) = TitanEdges.span(DecoZone.WATER_TOP, band, horizon, h)
            val (nt, nb) = TitanEdges.span(DecoZone.NEAR_BANK, band, horizon, h)
            assertTrue(fb <= horizon + 0.001f && ft >= -band * 0.1f)
            // Below the far bank only a thin shore edge (above lane 0's middle), above the bottom lane's middle only the bank strip.
            assertTrue(wb < band * 0.45f && wt >= horizon)
            assertTrue(nt >= h - band * 0.25f && nb <= h)
            assertTrue(nt > band * 2.7f)
        }
    }

    @Test fun farPiecesShuffleAndStayDistinct() {
        val kinds = mutableSetOf<FarKind>()
        for (seed in 1 until 80) {
            val f = TitanScenery(TitanLook.SUNNY, seed = seed).far
            assertTrue(f.size in 1..2)
            assertEquals(f.size, f.map { it.kind }.toSet().size)
            assertEquals(f, TitanScenery(TitanLook.SUNNY, seed = seed).far)
            kinds += f.map { it.kind }
        }
        assertEquals(FarKind.entries.toSet(), kinds)
        assertEquals(setOf(0, 1, 2), (1 until 200).map { TitanScenery(TitanLook.SUNNY, seed = it).cloudStyle }.toSet())
    }

    @Test fun animalsFadeNearRoryBearCardsAndButtons() {
        val rory = Titan.Box(100f, 100f, 60f, 80f)
        assertEquals(0f, TitanScenery.clearance(Titan.Box(120f, 120f, 20f, 20f), listOf(rory)))
        assertEquals(0f, TitanScenery.clearance(Titan.Box(150f, 100f, 40f, 40f), listOf(rory)))
        assertEquals(1f, TitanScenery.clearance(Titan.Box(400f, 400f, 20f, 20f), listOf(rory)))
        val mid = TitanScenery.clearance(Titan.Box(180f, 120f, 10f, 10f), listOf(rory), 40f)
        assertTrue(mid > 0f && mid < 1f)
        assertEquals(1f, TitanScenery.clearance(Titan.Box(0f, 0f, 5f, 5f), emptyList()))
    }

    @Test fun varietyStateRoundTripsWithAnimalsAndLastMix() {
        val rnd = Random(9)
        val v = TitanVariety()
        repeat(5) { v.nextPlan(rnd) }
        val back = TitanVariety.load(v.save())
        assertEquals(v.save(), back.save())
        assertEquals(v.lastMix, back.lastMix)
        assertEquals(3, v.lastMix.size)
        // An older save (test67: three parts) still loads.
        val old = TitanVariety.load("2,0,1;3#4,5;1#0|||||")
        assertEquals(emptyList(), old.lastMix)
        assertEquals(0, old.animals.remaining.size)
    }

    @Test fun nativeScenesMatchTheOldLooks() {
        assertTrue(TitanScenery.native(TitanLook.RAINY).rain)
        assertEquals(TimeOfDay.SUNSET, TitanScenery.native(TitanLook.SUNSET).time)
        assertTrue(TitanScenery.native(TitanLook.MISTY).fireflies && TitanScenery.native(TitanLook.MISTY).mist)
    }
}
