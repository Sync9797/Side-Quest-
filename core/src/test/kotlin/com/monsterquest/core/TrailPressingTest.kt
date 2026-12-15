package com.monsterquest.core

import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TrailPressingTest {
    private val zone = ZoneId.of("UTC")
    private val today = LocalDate.of(2026, 12, 15)
    private val noon = today.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
    private val hour = 60 * 60_000L

    private fun task(id: String, due: Long? = null, priority: Priority = Priority.NORMAL, done: Long? = null, diff: Difficulty = Difficulty.NORMAL) =
        QuestTask(id = id, title = id, dueMs = due, priority = priority, completedAtMs = done, difficulty = diff)

    @Test
    fun pressingPutsOverdueThenSoonestThenHighPriority() {
        val tasks = listOf(
            task("tomorrow", due = noon + 26 * hour),
            task("undated"),
            task("high", priority = Priority.HIGH),
            task("later today", due = noon + 5 * hour),
            task("soon", due = noon + 20 * 60_000),
            task("overdue", due = noon - 24 * hour),
            task("done", done = noon - hour),
        )
        assertEquals(
            listOf("overdue", "soon", "later today", "high", "undated", "tomorrow"),
            Planner.pressing(tasks, noon, zone).map { it.id },
        )
    }

    @Test
    fun tiesGoToTheBiggerReward() {
        val tasks = listOf(task("easy", diff = Difficulty.EASY), task("hard", diff = Difficulty.HARD))
        assertEquals("hard", Planner.pressing(tasks, noon, zone).first().id)
    }

    @Test
    fun todayCountsDoneTodayAndOpenForToday() {
        val tasks = listOf(
            task("a", due = noon + hour),
            task("b"),
            task("c", due = noon + 30 * hour),
            task("d", done = noon - hour),
            task("e", done = noon - 30 * hour),
        )
        val t = Planner.today(tasks, noon, zone)
        assertEquals(1, t.done)
        assertEquals(2, t.left)
        assertEquals(3, t.total)
    }

    private fun walked(steps: Int): GameState =
        GameState().copy(stepsToday = steps, stepsDay = today.toEpochDay())

    @Test
    fun trailStopsUnlockWithStepsAndClaimOnce() {
        val s = walked(5_500)
        assertEquals(2, Trail.ready(s, noon, zone).size)
        assertEquals(8_000, Trail.next(s, noon, zone)?.steps)
        val gold = s.gold
        val potions = s.count(Item.POTION)
        val u = Trail.claim(s, noon, zone)
        assertEquals(gold + 60, u.state.gold)
        assertEquals(potions + 1, u.state.count(Item.POTION))
        assertTrue(u.rewards.isNotEmpty())
        assertEquals(0, Trail.ready(u.state, noon, zone).size)
        assertEquals(u.state, Trail.claim(u.state, noon, zone).state)
    }

    @Test
    fun workoutStepsCountAndTheTrailResetsTheNextDay() {
        val s = walked(1_000).copy(workoutDay = today.toEpochDay(), workoutStepsToday = 1_500)
        assertEquals(2_500, Trail.steps(s, noon, zone))
        val claimed = Trail.claim(s, noon, zone).state
        assertEquals(1, Trail.claimed(claimed, noon, zone))
        val tomorrow = noon + 24 * hour
        assertEquals(0, Trail.claimed(claimed, tomorrow, zone))
        assertEquals(0, Trail.steps(claimed, tomorrow, zone))
    }
}
