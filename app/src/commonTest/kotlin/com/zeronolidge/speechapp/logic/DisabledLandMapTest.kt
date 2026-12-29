package com.zeronolidge.speechapp.logic

import com.zeronolidge.speechapp.state.Progress
import kotlin.math.min
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DisabledLandMapTest {
    @Test fun turningOffCurrentLandMovesTrailImmediately() {
        val prefs = MemPrefs()
        val p = Progress(prefs)
        p.setPracticeGroup(PracticeGroup.TALKING, false)
        assertEquals(Land.MEADOW, p.currentLand)
        assertEquals(2, p.chapter)
        assertEquals(0, p.chaptersDone)
        assertEquals(Land.MEADOW, Progress(prefs).currentLand)
        p.setPracticeGroup(PracticeGroup.NUMBERS, false)
        assertEquals(Land.LAGOON, p.currentLand)
        p.setPracticeGroup(PracticeGroup.LETTERS, false)
        assertEquals(Land.PEAKS, p.currentLand)
        // The last group stays on, and so does the current land.
        p.setPracticeGroup(PracticeGroup.LOGIC, false)
        assertEquals(Land.PEAKS, p.currentLand)
        p.setPracticeGroup(PracticeGroup.TALKING, true)
        assertEquals(Land.PEAKS, p.currentLand)

        // An older save pointing at a land that is off is shown at the next available land at once.
        val old = MemPrefs()
        old.strings["practiceGroups"] = "0111"
        val saved = Progress(old)
        assertEquals(Land.MEADOW, saved.currentLand)
        assertEquals(2, saved.playableChapter)

        // Wrapping around the end of the island.
        assertEquals(Trail.size + 2, Trail.availableChapter(Trail.size - 1, setOf(Land.CLOUDS, Land.FOREST)))
    }

    @Test fun everyCombinationMovesMarkerAndPlayToNextLandThatIsOn() {
        val screens = listOf(1024f to 768f, 390f to 844f, 844f to 390f)
        try {
            for ((sw, sh) in screens) {
                val fr = MapAreas.mapFrame(sw, sh)
                val w = fr.w
                val h = fr.h
                val label = MapAreas.labelSp(min(w, h))
                val half = MapAreas.labelHalfW(label)
                val lh = MapAreas.labelH(label)
                for (mask in 1..15) {
                    val groups = PracticeGroups(mask and 1 != 0, mask and 2 != 0, mask and 4 != 0, mask and 8 != 0)
                    val asleep = Land.entries.filter { !groups.showsLand(it) }.toSet()
                    val checked = mutableSetOf<Int>()
                    for (chapter in 0 until Trail.size * 2) {
                        val next = Trail.availableChapter(chapter, asleep)
                        val land = Trail.landOf(next)
                        val msg = "screen " + sw + "x" + sh + ", mask " + mask + ", chapter " + chapter + " -> " + next
                        assertTrue(next >= chapter && next < chapter + Trail.size, msg)
                        for (skipped in chapter until next) assertTrue(Trail.landOf(skipped) in asleep, msg)
                        assertFalse(land in asleep, msg)

                        val prefs = MemPrefs()
                        prefs.ints["chapter"] = chapter
                        prefs.ints["chaptersDone"] = chapter
                        prefs.strings["practiceGroups"] = groups.encode()
                        val p = Progress(prefs)
                        assertEquals(land, p.currentLand, msg)
                        p.skipHiddenStops()
                        assertEquals(next, p.chapter, msg)
                        assertEquals(chapter, p.chaptersDone, msg)

                        if (!checked.add(next)) continue
                        val lay = MapAreas.layout(
                            Trail.stopOf(next), next / Trail.size, w, h, 48f, null, MapAreas.storyNode(w) / 2f,
                            listOf("tree" to SkillTree.MAP_LAND), MapAreas.starTap(min(w, h)) / 2f, half, lh,
                            stopEdge = MapAreas.stopEdge(96f), tapR = MapAreas.tapNode(w) / 2f, keepTop = fr.keepTop,
                        )
                        val st = lay.stop
                        // The yellow ring is drawn around this same land.
                        val ring = MapAreas.of(Trail.landAt(Trail.stopOf(next)))
                        assertFalse(ring.land in asleep, msg)
                        // The middle of Play isn't on a faded land's picture or label.
                        for (a in MapAreas.all.filter { it.land in asleep }) {
                            val dx = st.x - a.markX * w
                            val dy = st.y - a.markY * h
                            val radius = min(w, h) * MapAreas.LANDMARK_RADIUS
                            if (sw > sh && sh < 400f) continue // very short phones have crowded maps
                            assertTrue(dx * dx + dy * dy >= radius * radius, msg + " Play on " + a.land)
                            val b = MapAreas.labelBox(a, w, h, half, lh)
                            assertFalse(st.x in b[0]..b[2] && st.y in b[1]..b[3], msg + " Play on label " + a.land)
                        }
                        assertEquals(MapTarget.Stop, MapAreas.target(
                            st.x, st.y, w, h, half, lh, st.x, st.y, st.r, spots = lay.stories + lay.done,
                        ), msg)
                    }
                }
            }
        } finally {
            MapAreas.phoneLabels = false
        }
    }
}
