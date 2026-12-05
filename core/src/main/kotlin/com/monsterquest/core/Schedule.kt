package com.monsterquest.core

import java.time.DayOfWeek
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

data class WeekProgress(val total: Int, val done: Int) {
    val percent: Int get() = if (total == 0) 0 else done * 100 / total
}

data class Access(val open: Boolean, val reason: String)

/**
 * Weekly rhythm for boss shrines, so the big fights stay special:
 * - Silver shrines open Tuesday and Thursday if at least [SILVER_PERCENT]% of
 *   this week's quests so far are done (and at least [SILVER_MIN_DONE]).
 * - Gold shrines open Saturday and Sunday if at least [GOLD_PERCENT]% of the
 *   Monday–Friday quests were done (and at least [GOLD_MIN_DONE]). Each day
 *   you can face one guardian, or [LEGENDARIES_PER_DAY] different ones if you
 *   completed every weekday quest ([legendaryQuota]); one you've faced rests
 *   until the next day, while the others stay open.
 */
object Schedule {
    const val SILVER_PERCENT = 50
    const val SILVER_MIN_DONE = 2
    const val GOLD_PERCENT = 70
    const val GOLD_MIN_DONE = 5
    /** Different Gold guardians you can beat or tame in a day, at most (with every weekday quest done). */
    const val LEGENDARIES_PER_DAY = 2

    /** Guardians a day this weekend: [LEGENDARIES_PER_DAY] for completing every Monday–Friday quest, otherwise 1. */
    fun legendaryQuota(state: GameState, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): Int {
        val p = workweek(state, nowMs, zone)
        return if (p.total > 0 && p.done >= p.total) LEGENDARIES_PER_DAY else 1
    }

    /** Gold guardians (species ids) beaten or tamed today. */
    fun facedToday(state: GameState, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): List<String> =
        if (state.legendaryDay == GameEngine.epochDay(nowMs, zone)) state.legendariesFaced else emptyList()

    /** Remembers that [speciesId] was beaten or tamed at a Gold shrine today. */
    fun faced(state: GameState, speciesId: String, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): GameState {
        val today = facedToday(state, nowMs, zone)
        return state.copy(legendariesFaced = if (speciesId in today) today else today + speciesId, legendaryDay = GameEngine.epochDay(nowMs, zone))
    }

    /** More Gold guardians can still be faced today. */
    fun legendariesLeft(state: GameState, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): Int =
        (legendaryQuota(state, nowMs, zone) - facedToday(state, nowMs, zone).size).coerceAtLeast(0)

    private fun whenBack(nowMs: Long, zone: ZoneId) =
        if (local(nowMs, zone).dayOfWeek == DayOfWeek.SUNDAY) "next weekend" else "tomorrow"

    /** A Gold shrine's guardian, once the weekend goal is met: open unless it (or the day's quota) is used up. */
    private fun goldGuardian(state: GameState, shrine: Shrine, nowMs: Long, zone: ZoneId): Access {
        val base = gold(state, nowMs, zone)
        if (!base.open) return base
        val faced = facedToday(state, nowMs, zone)
        val quota = legendaryQuota(state, nowMs, zone)
        val id = shrine.bossSpeciesId
        val name = id?.let { runCatching { Bestiary.get(it).name }.getOrNull() } ?: "This guardian"
        return when {
            id != null && id in faced -> Access(
                false,
                "You've faced $name today; it rests until ${whenBack(nowMs, zone)}." +
                    if (faced.size < quota) " Other guardians are still awake." else "",
            )
            faced.size >= quota -> Access(
                false,
                "You've faced ${if (quota == 1) "today's guardian" else "$quota guardians today"}. Gold shrines wake again ${whenBack(nowMs, zone)}." +
                    if (quota < LEGENDARIES_PER_DAY) " Complete every Monday–Friday quest to face $LEGENDARIES_PER_DAY a day." else "",
            )
            faced.isNotEmpty() -> Access(true, "Open: ${quota - faced.size} more guardian today, any but the one you've faced.")
            quota < LEGENDARIES_PER_DAY -> Access(true, base.reason + " Face 1 guardian today (every weekday quest done would make it $LEGENDARIES_PER_DAY).")
            else -> Access(true, base.reason + " Every quest done: face $quota different guardians today.")
        }
    }

    private val silverDays = setOf(DayOfWeek.TUESDAY, DayOfWeek.THURSDAY)
    private val goldDays = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)

    private fun local(nowMs: Long, zone: ZoneId): ZonedDateTime = Instant.ofEpochMilli(nowMs).atZone(zone)

    /** Monday 00:00 of the current week. */
    fun weekStart(nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): Long =
        local(nowMs, zone).truncatedTo(ChronoUnit.DAYS)
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .toInstant().toEpochMilli()

    /** Saturday 00:00 of the current week (end of the Monday–Friday window). */
    fun workweekEnd(nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): Long =
        Instant.ofEpochMilli(weekStart(nowMs, zone)).atZone(zone).plusDays(5).toInstant().toEpochMilli()

    /**
     * Quests in a window: those scheduled or added in it, plus any completed in
     * it. "Done" means completed within the window.
     */
    fun progress(state: GameState, fromMs: Long, toMs: Long): WeekProgress {
        fun inWindow(t: Long?) = t != null && t >= fromMs && t < toMs
        val relevant = state.tasks.filter { inWindow(it.startMs ?: it.createdAtMs) || inWindow(it.completedAtMs) }
        return WeekProgress(relevant.size, relevant.count { inWindow(it.completedAtMs) })
    }

    fun weekSoFar(state: GameState, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()) =
        progress(state, weekStart(nowMs, zone), nowMs + 1)

    fun workweek(state: GameState, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()) =
        progress(state, weekStart(nowMs, zone), workweekEnd(nowMs, zone))

    private fun met(p: WeekProgress, percent: Int, minDone: Int) = p.done >= minDone && p.percent >= percent

    fun silver(state: GameState, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): Access {
        val p = weekSoFar(state, nowMs, zone)
        val goalMet = met(p, SILVER_PERCENT, SILVER_MIN_DONE)
        return when {
            local(nowMs, zone).dayOfWeek !in silverDays ->
                Access(false, "Silver shrines open on Tuesdays and Thursdays.")
            !goalMet -> Access(
                false,
                "Sealed: complete $SILVER_PERCENT% of this week's quests (at least $SILVER_MIN_DONE). " +
                    "So far ${p.done}/${p.total} (${p.percent}%).",
            )
            else -> Access(true, "Open today: you've completed ${p.percent}% of this week's quests.")
        }
    }

    fun gold(state: GameState, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): Access {
        val p = workweek(state, nowMs, zone)
        val goalMet = met(p, GOLD_PERCENT, GOLD_MIN_DONE)
        return when {
            local(nowMs, zone).dayOfWeek !in goldDays ->
                Access(false, "Gold shrines open on Saturday and Sunday for heroes who complete $GOLD_PERCENT% of their Monday–Friday quests.")
            !goalMet -> Access(
                false,
                "Sealed this weekend: needed $GOLD_PERCENT% of Monday–Friday quests (at least $GOLD_MIN_DONE). " +
                    "You completed ${p.done}/${p.total} (${p.percent}%).",
            )
            else -> Access(true, "Open this weekend: you completed ${p.percent}% of your Monday–Friday quests!")
        }
    }

    fun access(state: GameState, shrine: Shrine, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): Access = when (shrine.tier) {
        ShrineTier.ITEM -> Access(true, "")
        ShrineTier.SILVER -> silver(state, nowMs, zone)
        ShrineTier.GOLD -> goldGuardian(state, shrine, nowMs, zone)
    }
}
