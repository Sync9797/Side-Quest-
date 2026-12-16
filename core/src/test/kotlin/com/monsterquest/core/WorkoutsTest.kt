package com.monsterquest.core

import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Workouts count as steps, by heart rate (zones from age and resting heart rate) or by kind. */
class WorkoutsTest {
    private val zone = ZoneId.of("UTC")
    private fun ms(h: Int, m: Int = 0) = LocalDate.parse("2026-11-28").atTime(h, m).atZone(zone).toInstant().toEpochMilli()
    private val now = ms(20)

    private fun session(id: String, kind: WorkoutKind, mins: Int, bpm: Int?, steps: Int = 0, endH: Int = 18) =
        WorkoutSession(id, ms(endH) - mins * 60_000L, ms(endH), kind, List(mins) { WorkoutMinute(bpm, steps) })

    private fun box() = LootBox("b", BoxRarity.RARE, 0, unlocking = true)

    @Test fun zonesFollowAgeAndRestingHeartRate() {
        val z30 = Workouts.zones(30, null)
        assertEquals(187, z30.max)
        assertEquals(120, z30.moderate)
        assertEquals(144, z30.vigorous)
        assertTrue(Workouts.zones(60, null).vigorous < z30.vigorous, "older: lower zones")
        // A fit heart (low resting rate) has its zones set by its reserve.
        val fit = Workouts.zones(30, 50)
        assertEquals(132, fit.vigorous)
    }

    @Test fun aWorkoutCountsByHeartRateOrKind() {
        val z = Workouts.zones(30, null)
        assertEquals(60 * 150, Workouts.extraSteps(session("a", WorkoutKind.CYCLE, 60, 150), z))
        assertEquals(60 * 100, Workouts.extraSteps(session("b", WorkoutKind.CYCLE, 60, 125), z))
        assertEquals(0, Workouts.extraSteps(session("c", WorkoutKind.CYCLE, 60, 80), z))
        // No watch: by kind.
        assertEquals(30 * 50, Workouts.extraSteps(session("d", WorkoutKind.YOGA, 30, null), z))
        assertEquals(30 * 150, Workouts.extraSteps(session("e", WorkoutKind.SWIM, 30, null), z))
    }

    @Test fun aRunIsntCountedTwice() {
        val z = Workouts.zones(30, null)
        // 170 real steps a minute already beat the vigorous 150: nothing extra.
        assertEquals(0, Workouts.extraSteps(session("r", WorkoutKind.RUN, 30, 160, steps = 170), z))
        // A slow jog at 120 steps but a vigorous heart: the 30 a minute in between.
        assertEquals(30 * 30, Workouts.extraSteps(session("j", WorkoutKind.RUN, 30, 160, steps = 120), z))
    }

    @Test fun creditedOnceToChestsAndGoalsButNotTheHealthRecord() {
        val s = GameState(lootBoxes = listOf(box()), settings = Settings(age = 30))
        val w = session("w1", WorkoutKind.CYCLE, 40, 150)
        val u = Workouts.credit(s, listOf(w), null, now, zone)
        val b = u.state.lootBoxes.single()
        assertTrue(b.walkedMeters > 0 && b.workoutMeters == b.walkedMeters)
        assertEquals(6_000, u.state.workoutStepsToday)
        assertEquals(6_000L, u.state.stats.totalSteps)
        assertEquals(0, u.state.stepsToday, "real steps stay real")
        assertTrue("40-min ride" in u.message, u.message)
        // Again: nothing new.
        val again = Workouts.credit(u.state, listOf(w), null, now, zone)
        assertEquals(u.state.stats.totalSteps, again.state.stats.totalSteps)
    }

    @Test fun cappedEachDayAndOnlyFromWhenCountingStarted() {
        val s = GameState(settings = Settings(age = 30))
        val big = (1..4).map { session("x$it", WorkoutKind.HIIT, 60, 170, endH = 10 + it) }
        val u = Workouts.credit(s, big, null, now, zone)
        assertEquals(Workouts.DAILY_CAP, u.state.workoutStepsToday)
        // Yesterday's workout, before counting began: not counted.
        val old = WorkoutSession("old", ms(8) - 86_400_000L - 3_600_000L, ms(8) - 86_400_000L, WorkoutKind.RUN, List(60) { WorkoutMinute(170) })
        assertEquals(0, Workouts.credit(GameState(), listOf(old), null, now, zone).state.stats.totalSteps)
        // Switched off: nothing.
        assertEquals(0, Workouts.credit(GameState(settings = Settings(countWorkouts = false)), big, null, now, zone).state.stats.totalSteps)
    }

    @Test fun theWeeksWorkoutsAndTheLastOne() {
        // 2026-11-28 is a Saturday: the week began on Monday the 23rd.
        val ride = session("ride", WorkoutKind.CYCLE, 45, 140, endH = 18)
        val monday = WorkoutSession("mon", ms(7) - 5 * 86_400_000L, ms(8) - 5 * 86_400_000L, WorkoutKind.RUN, List(60) { WorkoutMinute(null) })
        val lastWeek = WorkoutSession("old", ms(8) - 7 * 86_400_000L, ms(9) - 7 * 86_400_000L, WorkoutKind.SWIM, List(60) { WorkoutMinute(120) })
        val w = Workouts.week(listOf(lastWeek, monday, ride, ride), now, zone)
        assertEquals(listOf("ride", "mon"), w.sessions.map { it.id })
        assertEquals(105, w.totalMinutes)
        assertEquals("ride", w.last?.id)
        assertEquals(140, ride.averageBpm)
        assertEquals(null, monday.averageBpm)
        // Nothing yet this week: still the last one.
        val quiet = Workouts.week(listOf(lastWeek), now, zone)
        assertTrue(quiet.sessions.isEmpty())
        assertEquals("old", quiet.last?.id)
    }

    @Test fun weekTotalsAndZones() {
        val now = 1_750_000_000_000L
        fun w(id: String, bpm: List<Int?>, kcal: Int?, km: Double?) =
            WorkoutSession(id, now - 3_600_000L - bpm.size * 60_000L, now - 3_600_000L, WorkoutKind.RUN, bpm.map { WorkoutMinute(it) },
                calories = kcal, distanceMeters = km?.times(1000))
        val week = Workouts.week(listOf(w("a", listOf(100, 120, 170), 300, 5.0), w("b", listOf(null, 130), null, null)), now, java.time.ZoneOffset.UTC)
        val t = week.totals
        assertEquals(2, t.count)
        assertEquals(130, t.averageBpm) // (100+120+170+130)/4
        assertEquals(300, t.calories)
        assertEquals(5000.0, t.distanceMeters)
        val z = HeartZones(light = 95, moderate = 120, vigorous = 150, max = 190)
        val zm = Workouts.zoneMinutes(week.sessions.first { it.id == "a" }, z)
        assertEquals(mapOf(Effort.REST to 0, Effort.LIGHT to 1, Effort.MODERATE to 1, Effort.VIGOROUS to 1), zm)
        assertEquals(170, week.sessions.first { it.id == "a" }.maxBpm)
        assertEquals(null, Workouts.week(emptyList(), now).totals.calories)
    }
}
