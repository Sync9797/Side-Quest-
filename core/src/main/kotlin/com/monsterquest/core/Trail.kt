package com.monsterquest.core

import java.time.Instant
import java.time.ZoneId

/**
 * The trail: the day's walking, shown on the map as one bar with reward
 * stops along it. Steps from a phone or watch (Health Connect) count, and so
 * do workouts the game turns into steps (see [Workouts]). Each stop is
 * claimed once a day; the trail starts again at midnight.
 */
object Trail {
    data class Stop(val steps: Int, val gold: Int, val item: Item?, val count: Int = 1) {
        val label: String get() = "%,d".format(steps)
    }

    val STOPS = listOf(
        Stop(2_000, 20, null),
        Stop(5_000, 40, Item.POTION),
        Stop(8_000, 60, Item.BINDING_CRYSTAL, 2),
        Stop(12_000, 100, Item.TREAT),
    )

    private fun day(ms: Long, zone: ZoneId) = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate().toEpochDay()

    /** Steps on today's trail: walked steps plus workout steps. */
    fun steps(state: GameState, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): Int {
        val today = day(nowMs, zone)
        val walked = if (state.stepsDay == today) state.stepsToday else 0
        return walked + Workouts.today(state, nowMs, zone)
    }

    /** How many stops have been claimed today. */
    fun claimed(state: GameState, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): Int =
        if (state.trailDay == day(nowMs, zone)) state.trailClaimed.coerceIn(0, STOPS.size) else 0

    /** Stops reached but not claimed yet. */
    fun ready(state: GameState, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): List<Stop> {
        val s = steps(state, nowMs, zone)
        return STOPS.drop(claimed(state, nowMs, zone)).takeWhile { s >= it.steps }
    }

    /** The next stop not reached yet, or null when the whole trail is walked. */
    fun next(state: GameState, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): Stop? {
        val s = steps(state, nowMs, zone)
        return STOPS.firstOrNull { s < it.steps }
    }

    /** Claims every stop reached so far. */
    fun claim(state: GameState, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): Update {
        val stops = ready(state, nowMs, zone)
        if (stops.isEmpty()) {
            val n = next(state, nowMs, zone)
            return Update(state, if (n == null) "Today's trail is done. It starts again at midnight." else "Walk to ${n.label} steps for the next reward.")
        }
        var s = state.copy(trailDay = day(nowMs, zone), trailClaimed = claimed(state, nowMs, zone) + stops.size)
        val loot = mutableListOf<Reward>()
        val gold = stops.sumOf { it.gold }
        s = s.copy(gold = s.gold + gold)
        loot += Reward.Gold(gold)
        val items = stops.mapNotNull { st -> st.item?.let { it to st.count } }.groupBy({ it.first }, { it.second }).mapValues { it.value.sum() }
        if (items.isNotEmpty()) {
            s = GameEngine.addItems(s, items).first
            items.forEach { (item, n) -> loot += Reward.Items(item, n) }
        }
        val names = (listOf("$gold gold") + items.map { (item, n) -> if (n == 1) item.label else "$n ${item.label}s" }).joinToString(", ")
        return Update(s, "Trail reward: $names.", rewards = loot, rewardTitle = "Trail reward")
    }
}
