package com.zeronolidge.speechapp.logic

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** test67: Rory's Path and Rory's Car. */
class RoryGamesTest {
    @Test fun carIsLockedUntilAFewPathPuzzles() {
        for (n in 0 until RoryGames.CAR_UNLOCK) assertFalse(RoryGames.carUnlocked(n))
        assertTrue(RoryGames.carUnlocked(RoryGames.CAR_UNLOCK))
        assertTrue(RoryGames.carUnlocked(20))
        assertEquals("Path first, then car!", RoryGames.LOCKED_LINE)
    }

    @Test fun noArrowsInCar() {
        for (n in 0 until 12) {
            val buttons = RoryGames.carButtons(n)
            assertTrue(buttons.map { RoryGames.icon(it) }.none { it.isArrow }, "car buttons $buttons")
            assertTrue(buttons.all { RoryGames.line(it) == "Go!" || RoryGames.line(it) == "Turn!" })
        }
        // The plan strip uses the same icons as the buttons: GO is the road square.
        assertEquals(RoryGames.Icon.ROAD_GO, RoryGames.icon(Cmd.FORWARD))
        assertFalse(RoryGames.Icon.ROAD_GO.isArrow)
        assertFalse(RoryGames.Icon.WHEEL_LEFT.isArrow)
        assertFalse(RoryGames.Icon.WHEEL_RIGHT.isArrow)
        // Path is all arrows.
        assertTrue(RoryGames.pathButtons.map { RoryGames.icon(it) }.all { it.isArrow })
        assertEquals(listOf("Up!", "Down!", "Left!", "Right!"), RoryGames.pathButtons.map { RoryGames.line(it) })
    }

    @Test fun earlyCarIsGoAndTheRightWheelOnly() {
        for (n in 0 until RoryGames.CAR_LEFT_FROM) {
            assertEquals(listOf(Cmd.FORWARD, Cmd.TURN_RIGHT), RoryGames.carButtons(n))
            val lv = RoryGames.carBoard(n).level()
            assertTrue(lv.relative)
            assertNotNull(RobotSim.solve(lv, cmds = RoryGames.carButtons(n)), "car level $n solvable with GO + right")
        }
        for (n in RoryGames.CAR_LEFT_FROM until 12) {
            assertEquals(listOf(Cmd.FORWARD, Cmd.TURN_LEFT, Cmd.TURN_RIGHT), RoryGames.carButtons(n))
            assertNotNull(RobotSim.solve(RoryGames.carBoard(n, Random(n)).level(), cmds = RoryGames.carButtons(n)))
        }
    }

    @Test fun wheelColoursAreFixed() {
        assertEquals(0xFFF28C28, RoryGames.color(Cmd.TURN_RIGHT)) // orange
        assertEquals(0xFF4F8FE8, RoryGames.color(Cmd.TURN_LEFT))  // blue
        assertEquals(4, RoryGames.pathButtons.map { RoryGames.color(it) }.distinct().size)
    }

    @Test fun earlyPathHasNoOffPathStonesLaterOnesDo() {
        for (n in 0 until RoryGames.PATH_DECOYS_FROM) assertTrue(RoryGames.pathBoard(n).decoys.isEmpty(), "level $n")
        for (n in RoryGames.PATH_DECOYS_FROM until 20) {
            val b = RoryGames.pathBoard(n, Random(n))
            assertTrue(b.decoys.isNotEmpty(), "level $n has wrong-way stones")
            assertTrue(b.decoys.none { it in b.path })
        }
    }

    @Test fun everyPathIsTheOneShortWay() {
        RoryGames.pathBoards.forEach { assertTrue(RoryGames.valid(it), "$it") }
        for (seed in 0 until 40) {
            val b = RoryGames.randomPath(Random(seed), decoys = seed % 2 == 0)
            assertTrue(RoryGames.valid(b))
            val plan = RobotSim.solve(b.level(), cmds = RoryGames.pathButtons)
            assertEquals(b.path.size - 1, plan?.size)
        }
    }

    @Test fun pathLevelsUseOnlyArrowsAndCarOnlyTurns() {
        assertFalse(RoryGames.pathBoard(0).level().relative)
        assertTrue(RoryGames.carBoard(0).level().relative)
        assertEquals(RoryGames.pathButtons, RoryGames.buttons(RoryGames.pathBoard(4).level()))
    }
}
