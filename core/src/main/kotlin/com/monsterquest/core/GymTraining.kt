package com.monsterquest.core

import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.ZoneId
import kotlin.math.roundToInt

/** Today's gym training: [attr] is [points] higher until midnight. Trained at [gym]. */
@Serializable
data class GymBoost(val day: Long, val attr: HeroAttribute, val points: Int, val gym: String)

/**
 * Hero training at a gym on the map: pick Attack, Magic, Defense, Speed or
 * Endurance (Energy) and it's raised for the rest of the day; it ends at
 * midnight. One a day: training at another gym doesn't add to it.
 *
 * Loyalty pays: each day you've trained at the same gym before makes its
 * boost bigger, from [START_PCT]% of the attribute on the first visit by
 * [PCT_PER_VISIT]% a visit, up to [MAX_PCT]% (and never less than
 * [MIN_POINTS] points).
 */
object GymTraining {
    const val START_PCT = 5
    const val PCT_PER_VISIT = 1
    const val MAX_PCT = 20
    const val MIN_POINTS = 2

    /** What can be trained, in the order shown. */
    val choices = listOf(HeroAttribute.ATTACK, HeroAttribute.MAGIC, HeroAttribute.DEFENSE, HeroAttribute.SPEED, HeroAttribute.ENERGY)

    /** "Endurance (Energy)" for Energy; the attribute's name otherwise. */
    fun label(a: HeroAttribute): String = if (a == HeroAttribute.ENERGY) "Endurance (Energy)" else a.label

    private fun day(nowMs: Long, zone: ZoneId) = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate().toEpochDay()

    /**
     * The same gym from day to day: its name (or kind) and position to about
     * 100 m, so the map's two sources of places agree on it.
     */
    fun key(v: Venue): String = "${v.name ?: v.kind ?: "gym"}@${(v.lat * 1000).roundToInt()},${(v.lon * 1000).roundToInt()}"

    /** Days trained at [v] before. */
    fun visits(state: GameState, v: Venue): Int = state.gymVisits[key(v)] ?: 0

    /** The boost at [v] in percent, from how often you've trained there. */
    fun pct(visits: Int): Int = (START_PCT + visits * PCT_PER_VISIT).coerceAtMost(MAX_PCT)

    /** Points [attr] would gain at [v] today. */
    fun points(state: GameState, v: Venue, attr: HeroAttribute): Int =
        maxOf(MIN_POINTS, (state.hero.attr(attr) * pct(visits(state, v)) / 100.0).roundToInt())

    /** Today's boost, if the hero trained today. */
    fun today(state: GameState, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): GymBoost? =
        state.hero.boost?.takeIf { it.day == day(nowMs, zone) }

    /** A new day: yesterday's boost wears off. */
    fun rollover(state: GameState, epochDay: Long): GameState {
        val b = state.hero.boost ?: return state
        if (b.day == epochDay) return state
        val hero = state.hero.copy(boost = null)
        // Energy above the new maximum isn't kept.
        return state.copy(hero = hero, heroEnergyUsed = state.heroEnergyUsed.coerceAtMost(hero.maxMp), heroDamage = state.heroDamage.coerceAtMost(hero.maxHp - 1))
    }

    /** Trains [attr] at [v]: raised until midnight. Refused if the hero already trained today, at any gym. */
    fun train(state: GameState, v: Venue, attr: HeroAttribute, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): Update {
        if (attr !in choices) return Update(state, "That can't be trained here.")
        today(state, nowMs, zone)?.let { b ->
            return Update(state, "You already trained today: +${b.points} ${label(b.attr)} at ${b.gym}. Boosts don't stack. Train again after midnight.")
        }
        val n = visits(state, v)
        val pts = points(state, v, attr)
        val gym = v.name ?: v.kind ?: "the gym"
        val boost = GymBoost(day(nowMs, zone), attr, pts, gym)
        val s = state.copy(hero = state.hero.copy(boost = boost), gymVisits = state.gymVisits + (key(v) to n + 1))
        val next = pct(n + 1)
        val more = if (next > pct(n)) " Train here again on another day for +$next%." else " This gym's boost is at its best."
        return Update(s, "A hard session at $gym: ${label(attr)} +$pts (${pct(n)}%) until midnight.$more")
    }
}
