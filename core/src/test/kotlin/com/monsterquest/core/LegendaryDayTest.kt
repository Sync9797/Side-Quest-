package com.monsterquest.core

import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class LegendaryDayTest {
    private val utc = ZoneOffset.UTC
    private fun at(day: LocalDate, hour: Int = 12) = day.atTime(hour, 0).toInstant(utc).toEpochMilli()
    private val monday = LocalDate.of(2026, 10, 26)
    private val saturday = LocalDate.of(2026, 10, 31)
    private val sunday = saturday.plusDays(1)

    /** A hero who did [done] of 6 weekday quests (5 meets the goal: Gold shrines open this weekend). */
    private fun ready(done: Int = 6): GameState {
        val tasks = (0 until 6).map { QuestTask("q$it", "Quest $it", createdAtMs = at(monday, 9), completedAtMs = if (it < done) at(monday, 10) else null) }
        return GameEngine.chooseStarter(GameState(), "voltfawn", Random(1)).state.copy(tasks = tasks)
    }

    private fun gold(speciesId: String, id: String = "g:$speciesId") = Shrine(id, "Altar", 0.0, 0.0, ShrineTier.GOLD, speciesId)

    @Test
    fun twoDifferentGuardiansADayThenSundayStartsFresh() {
        val (water, electric, fire) = Bestiary.bosses.take(3).map { it.id }
        var s = ready()
        assertTrue(Schedule.access(s, gold(water), at(saturday), utc).open)
        s = Schedule.faced(s, water, at(saturday, 10), utc)
        // The one faced rests at every shrine; the others stay open.
        assertFalse(Schedule.access(s, gold(water, "other"), at(saturday, 15), utc).open)
        assertTrue(Schedule.access(s, gold(electric), at(saturday, 15), utc).open)
        assertTrue(Schedule.access(s, gold(fire), at(saturday, 15), utc).open)
        // A second, different one uses up the day.
        s = Schedule.faced(s, electric, at(saturday, 16), utc)
        assertEquals(0, Schedule.legendariesLeft(s, at(saturday, 17), utc))
        assertFalse(Schedule.access(s, gold(fire), at(saturday, 17), utc).open)
        // Sunday: any of them, Saturday's included.
        listOf(water, electric, fire).forEach { assertTrue(Schedule.access(s, gold(it), at(sunday), utc).open, it) }
        assertEquals(Schedule.LEGENDARIES_PER_DAY, Schedule.legendariesLeft(s, at(sunday), utc))
    }

    @Test
    fun justMeetingTheGoalGivesOneADay() {
        val (water, electric) = Bestiary.bosses.take(2).map { it.id }
        var s = ready(done = 5)
        assertEquals(1, Schedule.legendaryQuota(s, at(saturday), utc))
        assertEquals(2, Schedule.legendaryQuota(ready(), at(saturday), utc))
        s = Schedule.faced(s, water, at(saturday, 10), utc)
        assertFalse(Schedule.access(s, gold(electric), at(saturday, 15), utc).open)
        // One more on Sunday.
        assertTrue(Schedule.access(s, gold(electric), at(sunday), utc).open)
        assertTrue(Schedule.access(s, gold(water), at(sunday), utc).open)
    }

    @Test
    fun theRisenAltarMovesOnToADifferentGuardian() {
        var s = RoamingShrines.update(ready(), 40.0, -74.0, at(saturday, 9), utc)
        val first = s.roaming!!.shrine
        // Beat its guardian there: a new altar rises with someone else.
        s = Schedule.faced(s.copy(shrines = s.shrines + (first.id to ShrineRecord(lastVisitMs = at(saturday, 10), bossDefeated = true))), first.bossSpeciesId!!, at(saturday, 10), utc)
        s = RoamingShrines.update(s, 40.0, -74.0, at(saturday, 11), utc)
        val second = s.roaming!!.shrine
        assertNotEquals(first.id, second.id)
        assertNotEquals(first.bossSpeciesId, second.bossSpeciesId)
        assertTrue(Schedule.access(s, second, at(saturday, 11), utc).open)
        // Once the day's quota is used, the last altar stays put.
        s = Schedule.faced(s.copy(shrines = s.shrines + (second.id to ShrineRecord(lastVisitMs = at(saturday, 12)))), second.bossSpeciesId!!, at(saturday, 12), utc)
        assertEquals(s, RoamingShrines.update(s, 40.0, -74.0, at(saturday, 13), utc))
    }
}
