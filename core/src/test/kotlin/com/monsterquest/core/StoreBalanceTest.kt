package com.monsterquest.core

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class StoreBalanceTest {
    private val day = 86_400_000L
    private val now = 20_000L * day + 12 * 3_600_000L
    private fun hero(level: Int): GameState {
        val s = GameEngine.chooseStarter(GameState(), "voltfawn", Random(1)).state
        return s.copy(hero = s.hero.copy(level = level))
    }

    @Test
    fun gearSalesPayLessThroughTheDay() {
        val r = Random(3)
        val gear = (0 until 8).map { Armory.roll(20, r) }
        var s = hero(20).copy(gear = gear, gold = 0)
        val paid = gear.map { w ->
            val before = s.gold
            s = GameEngine.sellWeapon(s, w.id, now).state
            (s.gold - before).toDouble() / w.sellPrice
        }
        assertEquals(1.0, paid[0], 0.02)
        assertEquals(0.9, paid[1], 0.02)
        assertEquals(0.4, paid.last(), 0.02)
        assertTrue(paid.zipWithNext().all { (a, b) -> b <= a })
        // Armor counts too, and the next day it's full price again.
        val a = Armory.rollArmor(20, r)
        s = s.copy(armor = listOf(a, a.copy(id = "x")))
        val before = s.gold
        s = GameEngine.sellArmor(s, a.id, now).state
        assertEquals(Math.round(a.sellPrice * 0.4).toInt(), s.gold - before)
        val next = s.gold
        s = GameEngine.sellArmor(s, "x", now + day).state
        assertEquals(a.sellPrice, s.gold - next)
    }

    @Test
    fun bigTicketItemsCostMoreAsYouLevel() {
        assertEquals(Item.INCUBATOR.price, Prices.basePrice(hero(1), Item.INCUBATOR))
        assertEquals(Item.INCUBATOR.price * 2, Prices.basePrice(hero(51), Item.INCUBATOR))
        assertEquals(Prices.MAX_LEVEL_SCALE, Prices.levelScale(Item.PERFECT_ORB, 200))
        // Everyday supplies stay put.
        assertEquals(Item.POTION.price, Prices.basePrice(hero(100), Item.POTION))
        val s = hero(51).copy(gold = 10_000)
        assertEquals(10_000 - 1600, GameEngine.buy(s, Item.INCUBATOR, 1, now).state.gold)
    }

    @Test
    fun smeltingGivesMoreParts() {
        assertEquals(listOf(2, 3, 5, 7), GearRarity.entries.map { it.smeltParts })
    }
}
