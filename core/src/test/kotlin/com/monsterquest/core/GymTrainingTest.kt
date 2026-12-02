package com.monsterquest.core

import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GymTrainingTest {
    private val zone = ZoneId.of("America/Chicago")
    private fun at(day: Int, h: Int = 12) = LocalDate.of(2026, 6, day).atTime(h, 0).atZone(zone).toInstant().toEpochMilli()
    private val iron = Venue("g1", "Iron Gym", "Gym", 41.0, -87.0, VenueRole.GYM)
    private val other = Venue("g2", "Pulse Fitness", "Gym", 41.01, -87.01, VenueRole.GYM)
    private val hero = Hero(level = 30, attributes = HeroAttribute.entries.associateWith { 40 })

    @Test fun aBoostForTheDayThatEndsAtMidnight() {
        val s0 = GameState(hero = hero)
        val s = GymTraining.train(s0, iron, HeroAttribute.SPEED, at(1), zone).state
        assertEquals(2, s.hero.boostOn(HeroAttribute.SPEED)) // 5% of 40
        assertEquals(42, s.hero.boosted(HeroAttribute.SPEED))
        assertEquals(40, s.hero.attr(HeroAttribute.SPEED))
        assertTrue(s.hero.speed > s0.hero.speed)
        // Same day: kept. Next day: gone.
        assertEquals(s, GymTraining.rollover(s, LocalDate.of(2026, 6, 1).toEpochDay()))
        assertNull(GymTraining.rollover(s, LocalDate.of(2026, 6, 2).toEpochDay()).hero.boost)
    }

    @Test fun noStackingAcrossGyms() {
        val s = GymTraining.train(GameState(hero = hero), iron, HeroAttribute.ATTACK, at(1), zone).state
        val again = GymTraining.train(s, other, HeroAttribute.MAGIC, at(1, 18), zone)
        assertEquals(s, again.state)
        assertEquals(0, again.state.hero.boostOn(HeroAttribute.MAGIC))
    }

    @Test fun theSameGymGetsBetter() {
        var s = GameState(hero = hero)
        for (d in 1..20) {
            s = GymTraining.rollover(s, LocalDate.of(2026, 6, d).toEpochDay())
            s = GymTraining.train(s, iron, HeroAttribute.DEFENSE, at(d), zone).state
        }
        assertEquals(20, GymTraining.visits(s, iron))
        assertEquals(8, s.hero.boostOn(HeroAttribute.DEFENSE)) // capped at 20% of 40
        // A new gym starts over.
        assertEquals(2, GymTraining.points(s, other, HeroAttribute.DEFENSE))
        // Endurance raises the Energy pool.
        val e = GymTraining.train(GymTraining.rollover(s, LocalDate.of(2026, 6, 21).toEpochDay()), iron, HeroAttribute.ENERGY, at(21), zone).state
        assertTrue(e.hero.maxMp > s.hero.maxMp)
    }

    @Test fun respecIgnoresTheBoost() {
        val s = GymTraining.train(GameState(hero = hero), iron, HeroAttribute.SPEED, at(1), zone).state
        assertEquals(GameEngine.placedPoints(hero), GameEngine.placedPoints(s.hero))
    }
}
