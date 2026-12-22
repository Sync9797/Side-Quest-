package com.monsterquest.core

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PomodoroTest {
    private fun started() = GameEngine.chooseStarter(GameState(), "emberkit", Random(1)).state
    private val min = 60_000L

    @Test
    fun roundsAndBreaks() {
        val f = GameEngine.startPomodoro(started(), 25, 5, 4, 0L, Random(2)).state.focus!!
        // 4 × 25 focus + 3 × 5 breaks; rewards count the 100 focus minutes.
        assertEquals(100, f.minutes)
        assertEquals(115 * min, f.endMs)
        assertEquals(FocusSession.Phase(1, false, 25 * min), f.phaseAt(10 * min))
        assertEquals(FocusSession.Phase(1, true, 30 * min), f.phaseAt(26 * min))
        assertEquals(FocusSession.Phase(2, false, 55 * min), f.phaseAt(30 * min))
        assertEquals(FocusSession.Phase(4, false, 115 * min), f.phaseAt(100 * min))
        assertFalse(f.phaseAt(114 * min).onBreak)
        assertEquals(6, f.phaseChanges().size)
        assertTrue(f.phaseChanges().first() == (25 * min to true))
    }

    @Test
    fun plainTimerHasNoBreaks() {
        val f = GameEngine.startFocus(started(), 30, 0L, Random(2)).state.focus!!
        assertFalse(f.phaseAt(10 * min).onBreak)
        assertTrue(f.phaseChanges().isEmpty())
    }

    @Test
    fun finishedPomodoroPaysForFocusMinutes() {
        val s = GameEngine.startPomodoro(started(), 25, 5, 4, 0L, Random(3)).state
        val u = GameEngine.resolveFocus(s, success = true, rng = Random(3))
        assertTrue(u.message.startsWith("Pomodoro done: 4 rounds, 100 min focused!"))
        assertTrue(u.state.lootBoxes.last().halfWalk)
    }
}
