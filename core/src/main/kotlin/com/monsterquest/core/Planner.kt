package com.monsterquest.core

import java.time.Instant
import java.time.ZoneId

/**
 * Organizes active quests like a planner: grouped by when they're due, the
 * most important first within each group, with anything due within the hour
 * pulled to the top.
 */
object Planner {
    const val SOON_MS = 60 * 60_000L

    enum class Group(val label: String) {
        OVERDUE("Overdue"),
        HAPPENING("Happening now"),
        SOON("Due within the hour"),
        TODAY("Later today"),
        TOMORROW("Tomorrow"),
        WEEK("This week"),
        LATER("Later"),
        /** Things without a due date. */
        NO_DATE("Tasks"),
    }

    data class Section(val group: Group, val tasks: List<QuestTask>)

    /** Due (or starting) within the next hour. */
    fun isDueSoon(t: QuestTask, nowMs: Long): Boolean {
        val due = t.dueAt ?: return false
        return !t.completed && due in nowMs..(nowMs + SOON_MS)
    }

    /** Past due. A calendar event only counts once it has ended. */
    fun isOverdue(t: QuestTask, nowMs: Long): Boolean {
        if (t.completed) return false
        val end = if (t.source == TaskSource.CALENDAR) t.endMs ?: t.startMs else t.dueAt
        return end != null && end < nowMs
    }

    fun groupOf(t: QuestTask, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): Group {
        val due = t.dueAt ?: return Group.NO_DATE
        if (isOverdue(t, nowMs)) return Group.OVERDUE
        if (t.source == TaskSource.CALENDAR && due <= nowMs) return Group.HAPPENING
        if (due <= nowMs + SOON_MS) return Group.SOON
        val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
        val day = Instant.ofEpochMilli(due).atZone(zone).toLocalDate()
        return when {
            day == today -> Group.TODAY
            day == today.plusDays(1) -> Group.TOMORROW
            day.isBefore(today.plusDays(7)) -> Group.WEEK
            else -> Group.LATER
        }
    }

    /** Highest priority first, then soonest due, then by name. */
    private val order = compareByDescending<QuestTask> { it.priority.ordinal }
        .thenBy { it.dueAt ?: Long.MAX_VALUE }
        .thenBy { it.title.lowercase() }

    fun sections(tasks: List<QuestTask>, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): List<Section> =
        tasks.filter { !it.completed }
            .groupBy { groupOf(it, nowMs, zone) }
            .toSortedMap()
            .map { (g, ts) -> Section(g, if (g == Group.OVERDUE || g == Group.SOON || g == Group.HAPPENING) ts.sortedBy { it.dueAt } else ts.sortedWith(order)) }

    /**
     * How pressing a quest is (lower is more pressing): overdue, then due
     * within the hour, then later today, then High priority with no date,
     * then other undated tasks, then anything due after today.
     */
    fun urgency(t: QuestTask, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): Int = when (groupOf(t, nowMs, zone)) {
        Group.OVERDUE -> 0
        Group.HAPPENING, Group.SOON -> 1
        Group.TODAY -> 2
        Group.NO_DATE -> if (t.priority == Priority.HIGH) 3 else 4
        else -> 5
    }

    /**
     * Every open quest, most pressing first (see [urgency]); within a level,
     * soonest due, then higher priority, then the bigger reward.
     */
    fun pressing(tasks: List<QuestTask>, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): List<QuestTask> =
        tasks.filter { !it.completed }.sortedWith(
            compareBy<QuestTask> { urgency(it, nowMs, zone) }
                .thenBy { it.dueAt ?: Long.MAX_VALUE }
                .thenByDescending { it.priority.ordinal }
                .thenByDescending { it.difficulty.xp }
                .thenBy { it.title.lowercase() },
        )

    /** Today at a glance: quests done today, and those still open for today (overdue, due today, or undated). */
    data class Today(val done: Int, val left: Int) {
        val total: Int get() = done + left
    }

    fun today(tasks: List<QuestTask>, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): Today {
        val day = dayOf(nowMs, zone)
        return Today(
            done = tasks.count { t -> t.completedAtMs?.let { dayOf(it, zone) } == day },
            left = tasks.count { !it.completed && urgency(it, nowMs, zone) < 5 },
        )
    }

    private fun dayOf(ms: Long, zone: ZoneId) = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate().toEpochDay()

    /** One calendar day's quests: what's due (or starts) that day, then what was completed that day. */
    data class Day(val due: List<QuestTask>, val completed: List<QuestTask>)

    fun onDay(tasks: List<QuestTask>, epochDay: Long, zone: ZoneId = ZoneId.systemDefault()): Day = Day(
        due = tasks.filter { !it.completed && it.dueAt?.let { d -> dayOf(d, zone) } == epochDay }
            .sortedWith(compareBy<QuestTask> { it.dueAt }.thenByDescending { it.priority.ordinal }),
        completed = tasks.filter { t -> t.completedAtMs?.let { dayOf(it, zone) } == epochDay }
            .sortedBy { it.completedAtMs },
    )

    /** Days (epoch days) that have something due, for marking the calendar. */
    fun dueDays(tasks: List<QuestTask>, zone: ZoneId = ZoneId.systemDefault()): Set<Long> =
        tasks.filter { !it.completed }.mapNotNull { it.dueAt?.let { d -> dayOf(d, zone) } }.toSet()

    /** "in 25 min", "in 3 h", "2 h ago". */
    fun relative(dueMs: Long, nowMs: Long): String {
        val diff = dueMs - nowMs
        val mins = kotlin.math.abs(diff) / 60_000
        val text = when {
            mins < 1 -> "now"
            mins < 60 -> "$mins min"
            mins < 48 * 60 -> "${mins / 60} h" + if (mins % 60 >= 10 && mins < 6 * 60) " ${mins % 60} min" else ""
            else -> "${mins / (24 * 60)} days"
        }
        return when {
            text == "now" -> "now"
            diff >= 0 -> "in $text"
            else -> "$text ago"
        }
    }
}
