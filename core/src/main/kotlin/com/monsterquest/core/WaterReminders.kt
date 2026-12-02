package com.monsterquest.core

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Water reminders, two ways (either or both, in Settings on the Water card):
 * - In the panel: a silent notification that stays in the notification panel
 *   during the window, showing today's glasses, with a + 1 cup button.
 * - Reminders: a gentle notification every [Settings.waterEveryMin] minutes
 *   during the window, also with + 1 cup. None once today's goal is met.
 *
 * The window is the same for both: 8:00 AM to 5:00 PM unless the player
 * changes it.
 */
object WaterReminders {
    const val DEFAULT_EVERY = 90
    const val DEFAULT_FROM = 8 * 60
    const val DEFAULT_UNTIL = 17 * 60
    /** How often reminders can come, in minutes. */
    val EVERY_OPTIONS = listOf(30, 45, 60, 90, 120, 180)
    /** The window's ends move in steps of this many minutes. */
    const val STEP_MIN = 30
    /** The window is at least this long. */
    const val MIN_WINDOW = 60

    private fun dayStart(day: LocalDate, zone: ZoneId): Long = day.atStartOfDay(zone).toInstant().toEpochMilli()

    private fun at(day: LocalDate, minute: Int, zone: ZoneId): Long = dayStart(day, zone) + minute * 60_000L

    /** The window, kept sensible: inside the day and at least [MIN_WINDOW] long. */
    fun window(s: Settings): Pair<Int, Int> {
        val from = s.waterFromMin.coerceIn(0, 24 * 60 - MIN_WINDOW)
        val until = s.waterUntilMin.coerceIn(from + MIN_WINDOW, 24 * 60 - 1)
        return from to until
    }

    fun inWindow(s: Settings, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): Boolean {
        val t = Instant.ofEpochMilli(nowMs).atZone(zone)
        val m = t.hour * 60 + t.minute
        val (from, until) = window(s)
        return m in from until until
    }

    /** Whether the panel notification should be up now. */
    fun panelShown(s: Settings, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): Boolean = s.waterPanel && inWindow(s, nowMs, zone)

    /** When the panel next goes up or comes down (the window's next edge), or null with it off. */
    fun nextPanelChange(s: Settings, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): Long? {
        if (!s.waterPanel) return null
        val (from, until) = window(s)
        val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
        return listOf(today, today.plusDays(1)).flatMap { d -> listOf(at(d, from, zone), at(d, until, zone)) }.first { it > nowMs }
    }

    /** Reminder times on [day]: the window's start, then every [Settings.waterEveryMin] minutes, up to its end. */
    fun alertTimes(s: Settings, day: LocalDate, zone: ZoneId = ZoneId.systemDefault()): List<Long> {
        val (from, until) = window(s)
        val every = s.waterEveryMin.coerceAtLeast(EVERY_OPTIONS.first())
        return generateSequence(from) { it + every }.takeWhile { it < until }.map { at(day, it, zone) }.toList()
    }

    /** The next reminder after [nowMs], or null with reminders off. */
    fun nextAlert(s: Settings, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): Long? {
        if (!s.waterAlerts) return null
        val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
        return (alertTimes(s, today, zone) + alertTimes(s, today.plusDays(1), zone)).firstOrNull { it > nowMs }
    }

    /** A reminder that rings now still shows: reminders on, inside the window, and today's goal not met yet. */
    fun alertDue(state: GameState, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): Boolean {
        val s = state.settings
        if (!s.waterAlerts || !inWindow(s, nowMs, zone)) return false
        val day = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate().toEpochDay()
        return Health.glasses(state, day) < state.waterGoal
    }

    /** "8:00 AM", "5:30 PM". */
    fun clock(minute: Int): String {
        val h = (minute / 60) % 24
        val m = minute % 60
        val h12 = if (h % 12 == 0) 12 else h % 12
        return "%d:%02d %s".format(h12, m, if (h < 12) "AM" else "PM")
    }

    /** "Every 90 minutes", "Every 2 hours". */
    fun everyLabel(min: Int): String = when {
        min % 60 == 0 -> if (min == 60) "Every hour" else "Every ${min / 60} hours"
        else -> "Every $min minutes"
    }

    /** What the panel notification says: "3 of 8 glasses today". */
    fun panelText(state: GameState, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): String {
        val day = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate().toEpochDay()
        val g = Health.glasses(state, day)
        return "$g of ${state.waterGoal} glasses today" + if (g >= state.waterGoal) ". Goal reached!" else ""
    }
}
