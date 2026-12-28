
package com.zeronolidge.speechapp.logic

import com.zeronolidge.speechapp.state.Prefs
import com.zeronolidge.speechapp.state.Progress
import com.zeronolidge.speechapp.ui.screens.PracticeKind
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private class MemPrefs : Prefs {
    val ints = mutableMapOf<String, Int>()
    val floats = mutableMapOf<String, Float>()
    val bools = mutableMapOf<String, Boolean>()
    val strings = mutableMapOf<String, String?>()
    val sets = mutableMapOf<String, Set<String>>()
    override fun getInt(key: String, default: Int) = ints[key] ?: default
    override fun getFloat(key: String, default: Float) = floats[key] ?: default
    override fun getBoolean(key: String, default: Boolean) = bools[key] ?: default
    override fun getString(key: String, default: String?) = strings[key] ?: default
    override fun getStringSet(key: String, default: Set<String>?) = sets[key] ?: default
    override fun edit(): Prefs.Editor = Ed()
    private inner class Ed : Prefs.Editor {
        override fun putInt(key: String, value: Int) = also { ints[key] = value }
        override fun putFloat(key: String, value: Float) = also { floats[key] = value }
        override fun putBoolean(key: String, value: Boolean) = also { bools[key] = value }
        override fun putString(key: String, value: String?) = also { strings[key] = value }
        override fun putStringSet(key: String, value: Set<String>) = also { sets[key] = value }
        override fun clear() = also { ints.clear(); floats.clear(); bools.clear(); strings.clear(); sets.clear() }
        override fun apply() {}
    }
}

class PracticeGroupsTest {
    private val menuTiles = listOf("TALK", "ABC", "NUMBERS") + PracticeKind.entries.map { it.name }

    private fun shown(g: PracticeGroups) = menuTiles.filter { g.showsTile(it) }

    @Test
    fun defaultsAreAllOnAndEverythingShows() {
        val p = Progress(MemPrefs())
        assertEquals(PracticeGroups(true, true, true), p.practiceGroups)
        assertEquals(menuTiles, shown(p.practiceGroups))
        assertTrue(Land.entries.all { p.practiceGroups.showsLand(it) })
    }

    @Test
    fun eachGroupHidesItsOwnTilesOnly() {
        val all = PracticeGroups()
        val noTalk = all.toggle(PracticeGroup.TALKING)
        assertEquals(listOf("NUMBERS", "COUNT", "MORE", "ADD", "TAKE_AWAY", "NEXT", "ODD", "ROBOT_ARROWS", "ROBOT_TURNS", "PATH_STEPS", "FLOWER_PATH", "ODD_ONE_OUT", "SIGNS", "COINS").sorted(), shown(noTalk).sorted())
        val logicOnly = PracticeGroups(talking = false, logic = true, numbers = false)
        assertEquals(listOf("NEXT", "ODD", "ROBOT_ARROWS", "ROBOT_TURNS", "PATH_STEPS", "FLOWER_PATH", "ODD_ONE_OUT", "SIGNS").sorted(), shown(logicOnly).sorted())
        val talkOnly = PracticeGroups(talking = true, logic = false, numbers = false)
        assertEquals(listOf("TALK", "ABC", "BIG_SMALL", "SMALL_BIG", "FIRST_SOUND", "SOUND_OUT", "WHICH_WORD").sorted(), shown(talkOnly).sorted())
        val noNumbers = all.toggle(PracticeGroup.NUMBERS)
        assertTrue(shown(noNumbers).none { it in listOf("NUMBERS", "COUNT", "MORE", "ADD", "TAKE_AWAY", "COINS") })
        assertEquals(menuTiles.size - 6, shown(noNumbers).size)
        // Every tile is in exactly one group, so nothing is lost when all are on.
        assertEquals(menuTiles.size, PracticeGroup.entries.sumOf { g -> menuTiles.count { PracticeGroups.tileGroup(it) == g } })
    }

    @Test
    fun atLeastOneGroupStaysOn() {
        var g = PracticeGroups().toggle(PracticeGroup.TALKING).toggle(PracticeGroup.LOGIC)
        assertEquals(PracticeGroups(false, false, true), g)
        g = g.toggle(PracticeGroup.NUMBERS)
        assertEquals(PracticeGroups(false, false, true), g)
        val p = Progress(MemPrefs())
        p.setPracticeGroup(PracticeGroup.TALKING, false)
        p.setPracticeGroup(PracticeGroup.NUMBERS, false)
        p.setPracticeGroup(PracticeGroup.LOGIC, false)
        assertTrue(p.practiceGroups.logic)
        assertEquals(1, p.practiceGroups.count)
        // A saved "nothing on" reads back as all on.
        assertEquals(PracticeGroups(), PracticeGroups.decode("000"))
    }

    @Test
    fun settingsPersistAcrossRestarts() {
        val prefs = MemPrefs()
        Progress(prefs).setPracticeGroup(PracticeGroup.TALKING, false)
        assertEquals(PracticeGroups(talking = false), Progress(prefs).practiceGroups)
    }

    @Test
    fun firstLaunchQuestionIsShownOnceOnANewInstall() {
        val prefs = MemPrefs()
        val first = Progress(prefs)
        assertTrue(first.showPracticePrompt)
        // Picking a buddy doesn't count as answering.
        first.chooseHero(first.hero ?: com.zeronolidge.speechapp.logic.Species.entries.first())
        assertTrue(Progress(prefs).showPracticePrompt)
        first.markPracticeAsked() // Start, or Skip
        assertFalse(Progress(prefs).showPracticePrompt)
        assertFalse(Progress(prefs).showPracticePrompt)
    }

    @Test
    fun existingInstallsSkipTheFirstLaunchQuestion() {
        val prefs = MemPrefs()
        prefs.strings["hero"] = com.zeronolidge.speechapp.logic.Species.entries.first().name
        assertFalse(Progress(prefs).showPracticePrompt)
        val played = MemPrefs()
        played.ints["chapter"] = 3
        assertFalse(Progress(played).showPracticePrompt)
        // And it stays skipped after a reset (settings are kept).
        val p = Progress(prefs)
        p.reset()
        assertFalse(Progress(prefs).showPracticePrompt)
    }

    @Test
    fun hiddenLandsAreSkippedOnTheTrail() {
        val prefs = MemPrefs()
        val p = Progress(prefs)
        p.setPracticeGroup(PracticeGroup.TALKING, false) // Forest is first
        p.skipHiddenStops()
        assertEquals(Land.MEADOW, Trail.landOf(p.chapter))
        val logic = Progress(MemPrefs())
        logic.setPracticeGroup(PracticeGroup.TALKING, false)
        logic.setPracticeGroup(PracticeGroup.NUMBERS, false)
        logic.skipHiddenStops()
        assertEquals(Land.PEAKS, Trail.landOf(logic.chapter))
        // Walk a whole lap: no stop on a hidden land.
        repeat(Trail.size) {
            assertTrue(logic.practiceGroups.showsLand(Trail.landOf(logic.chapter)))
            logic.finishChapter()
        }
    }

    @Test
    fun storiesNeverUseAGroupThatIsOff() {
        val params = { g: PracticeGroups -> StoryParams(heroName = "Sam", chapter = 20, reachedLands = Land.entries, groups = g) }
        for (g in listOf(PracticeGroups(talking = false), PracticeGroups(logic = false), PracticeGroups(numbers = false), PracticeGroups(false, true, false), PracticeGroups(true, false, false))) {
            for (land in Land.entries) for (seed in 0 until 12) {
                val q = StoryGen.make(land, params(g), Random(seed))
                assertTrue(q.beats.all { g.shows(it.challenge.subject) }, "$g $land seed $seed: " + q.beats.map { it.challenge.subject })
            }
        }
    }
}
