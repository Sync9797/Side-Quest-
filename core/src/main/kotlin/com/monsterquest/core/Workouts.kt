package com.monsterquest.core

import java.time.Instant
import java.time.ZoneId
import kotlin.math.roundToInt

/** How hard a minute of exercise was. */
enum class Effort(val label: String) { REST("Resting"), LIGHT("Light"), MODERATE("Moderate"), VIGOROUS("Vigorous") }

/** A workout's kind (from Health Connect), and how hard it counts when there's no heart rate. */
enum class WorkoutKind(val label: String, val usual: Effort) {
    WALK("walk", Effort.MODERATE),
    RUN("run", Effort.VIGOROUS),
    CYCLE("ride", Effort.VIGOROUS),
    SWIM("swim", Effort.VIGOROUS),
    STRENGTH("strength workout", Effort.MODERATE),
    HIIT("HIIT session", Effort.VIGOROUS),
    YOGA("yoga session", Effort.LIGHT),
    ROWING("row", Effort.VIGOROUS),
    SPORTS("game", Effort.VIGOROUS),
    OTHER("workout", Effort.MODERATE),
}

/** One minute of a workout: its average heart rate (null without a watch) and the steps taken in it. */
data class WorkoutMinute(val bpm: Int?, val steps: Int = 0)

/** A finished workout from Health Connect, minute by minute. */
data class WorkoutSession(
    val id: String,
    val startMs: Long,
    val endMs: Long,
    val kind: WorkoutKind,
    val minutes: List<WorkoutMinute>,
    /** The app that recorded it (WHOOP, a watch's app, a fitness app), when known. */
    val source: String? = null,
    /** Its own name, if the app gave it one. */
    val title: String? = null,
    /** The recording app's package, to open it from the Health page. */
    val sourcePackage: String? = null,
    /** Energy burned, when the app saved it (and the game may read it). */
    val calories: Int? = null,
    /** Distance covered in metres, for rides, runs, walks and swims. */
    val distanceMeters: Double? = null,
) {
    val durationMinutes: Int get() = ((endMs - startMs) / 60_000L).toInt().coerceAtLeast(0)
    /** Average heart rate over the minutes a watch recorded one. */
    val averageBpm: Int? get() = minutes.mapNotNull { it.bpm }.takeIf { it.isNotEmpty() }?.average()?.roundToInt()
    /** Highest minute's heart rate. */
    val maxBpm: Int? get() = minutes.mapNotNull { it.bpm }.maxOrNull()
}

/** A week of workouts added up: time, how many, the average heart rate over all of them, and calories and distance where known. */
data class WorkoutTotals(val minutes: Int, val count: Int, val averageBpm: Int?, val calories: Int?, val distanceMeters: Double?)

/** This week's workouts (Monday on, newest first), their total time, and the latest one of all. */
data class WorkoutWeek(val sessions: List<WorkoutSession>, val totalMinutes: Int, val last: WorkoutSession?) {
    val totals: WorkoutTotals get() {
        val beats = sessions.flatMap { s -> s.minutes.mapNotNull { it.bpm } }
        return WorkoutTotals(
            totalMinutes, sessions.size,
            beats.takeIf { it.isNotEmpty() }?.average()?.roundToInt(),
            sessions.mapNotNull { it.calories }.takeIf { it.isNotEmpty() }?.sum(),
            sessions.mapNotNull { it.distanceMeters }.takeIf { it.isNotEmpty() }?.sum(),
        )
    }
}

/** Heart rates where each effort starts. */
data class HeartZones(val light: Int, val moderate: Int, val vigorous: Int, val max: Int)

/**
 * Exercise counts like walking: each minute of a workout turns into steps,
 * by how hard your heart was working (or, without a heart rate, by the kind
 * of workout). The steps open chests, warm eggs, feed your buddy, light
 * torches and build bonds, and count for step goals; the Health card keeps
 * your real steps and shows the workout steps on their own line.
 *
 * - Zones come from your age (max ≈ 208 − 0.7 × age): light from 50% of max,
 *   moderate from 64%, vigorous from 77%. With a resting heart rate they use
 *   the heart-rate reserve instead (30%, 40%, 60%), which fits your fitness.
 * - A minute that already has steps (a run, a walk) counts whichever is more,
 *   its real steps or its effort, never both.
 * - At most [DAILY_CAP] workout steps a day.
 */
object Workouts {
    /** The Health page's summary: this week's workouts, or failing that the last one. */
    fun week(sessions: List<WorkoutSession>, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): WorkoutWeek {
        val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
        val monday = today.minusDays((today.dayOfWeek.value - 1).toLong()).atStartOfDay(zone).toInstant().toEpochMilli()
        val done = sessions.filter { it.endMs <= nowMs }.distinctBy { it.id }.sortedByDescending { it.endMs }
        val week = done.filter { it.endMs >= monday }
        return WorkoutWeek(week, week.sumOf { it.durationMinutes }, done.firstOrNull())
    }

    /** Minutes spent at each effort (only minutes with a heart rate), from easiest to hardest. */
    fun zoneMinutes(w: WorkoutSession, z: HeartZones): Map<Effort, Int> {
        val counts = w.minutes.mapNotNull { it.bpm }.groupingBy { effort(it, z) }.eachCount()
        return Effort.entries.associateWith { counts[it] ?: 0 }
    }

    const val DAILY_CAP = 15_000
    /** Age used until one is set. */
    const val DEFAULT_AGE = 35
    val STEPS_PER_MINUTE = mapOf(Effort.REST to 0, Effort.LIGHT to 50, Effort.MODERATE to 100, Effort.VIGOROUS to 150)
    /** Workouts that ended longer ago than this aren't counted. */
    const val LOOKBACK_MS = 7 * 24 * 3_600_000L

    fun maxHeartRate(age: Int): Int = (208 - 0.7 * age.coerceIn(10, 100)).roundToInt()

    fun zones(age: Int?, restingHr: Int?): HeartZones {
        val max = maxHeartRate(age ?: DEFAULT_AGE)
        val rest = restingHr?.takeIf { it in 30 until max - 20 }
        return if (rest != null) {
            val reserve = max - rest
            HeartZones((rest + 0.3 * reserve).roundToInt(), (rest + 0.4 * reserve).roundToInt(), (rest + 0.6 * reserve).roundToInt(), max)
        } else {
            HeartZones((0.5 * max).roundToInt(), (0.64 * max).roundToInt(), (0.77 * max).roundToInt(), max)
        }
    }

    fun effort(bpm: Int, z: HeartZones): Effort = when {
        bpm >= z.vigorous -> Effort.VIGOROUS
        bpm >= z.moderate -> Effort.MODERATE
        bpm >= z.light -> Effort.LIGHT
        else -> Effort.REST
    }

    /** Steps a minute adds on top of the steps already taken in it. */
    fun extraSteps(m: WorkoutMinute, kind: WorkoutKind, z: HeartZones): Int {
        val worth = STEPS_PER_MINUTE.getValue(m.bpm?.let { effort(it, z) } ?: kind.usual)
        return (maxOf(worth, m.steps) - m.steps).coerceAtLeast(0)
    }

    fun extraSteps(w: WorkoutSession, z: HeartZones): Int = w.minutes.sumOf { extraSteps(it, w.kind, z) }

    private fun day(ms: Long, zone: ZoneId) = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate().toEpochDay()

    /** Workout steps counted today. */
    fun today(state: GameState, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): Int =
        if (state.workoutDay == day(nowMs, zone)) state.workoutStepsToday else 0

    /**
     * Counts any finished workouts not counted yet (each once): their steps go
     * to everything walking feeds, up to today's cap. The first sync only
     * counts workouts from that day on.
     */
    fun credit(state: GameState, sessions: List<WorkoutSession>, restingHr: Int?, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): Update {
        if (!state.settings.countWorkouts) return Update(state, "")
        val since = state.workoutsSince ?: java.time.LocalDate.ofEpochDay(day(nowMs, zone)).atStartOfDay(zone).toInstant().toEpochMilli()
        var s = state.copy(workoutsSince = since)
        val z = zones(s.settings.age, restingHr)
        val fresh = sessions.filter { it.id !in s.workoutsCounted && it.endMs in maxOf(since, nowMs - LOOKBACK_MS)..nowMs }.sortedBy { it.endMs }
        if (fresh.isEmpty()) return Update(s, "")
        val notes = mutableListOf<String>()
        var counted = s.workoutsCounted
        for (w in fresh) {
            counted = (counted + w.id).takeLast(200)
            val used = today(s, nowMs, zone)
            val steps = minOf(extraSteps(w, z), DAILY_CAP - used)
            if (steps <= 0) continue
            val walked = GameEngine.walk(s, steps, nowMs, zone, fromWorkout = true)
            s = walked.state.copy(workoutDay = day(nowMs, zone), workoutStepsToday = used + steps)
            val mins = ((w.endMs - w.startMs) / 60_000).coerceAtLeast(1)
            notes += "Your $mins-min ${w.kind.label} counted as ${"%,d".format(steps)} steps."
            if (walked.message.isNotEmpty()) notes += walked.message
        }
        s = s.copy(workoutsCounted = counted)
        return Update(s, notes.joinToString(" "))
    }
}
