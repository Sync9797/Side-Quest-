package com.monsterquest.core

import java.time.ZoneOffset
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class InstinctStoneTest {
    private fun start(): GameState = GameEngine.chooseStarter(GameState(), "voltfawn", Random(1)).state

    @Test
    fun neverInTheStore() {
        assertEquals(0, Item.INSTINCT_STONE.price)
        val s = start().copy(gold = 99_999)
        assertEquals(0, GameEngine.buy(s, Item.INSTINCT_STONE, 1, 0L).state.count(Item.INSTINCT_STONE))
    }

    @Test
    fun someTradersCarryOneForAPrice() {
        val s = start()
        val traders = (0 until 400).map { Wanderers.makeTrader(s, "t:$it", 0.0, 0.0, Random(it)) }
        val stones = traders.flatMap { it.offers }.filter { it.item == Item.INSTINCT_STONE }
        assertTrue(stones.size in 30..100, "${stones.size} of 400")
        assertTrue(stones.all { it.qty == 1 && it.price == Wanderers.STONE_PRICE })
        // Bought like any offer.
        val t = traders.first { tr -> tr.offers.any { it.item == Item.INSTINCT_STONE } }
        val o = t.offers.first { it.item == Item.INSTINCT_STONE }
        val bought = Wanderers.buy(s.copy(gold = 3000), t, o.index, 0L, ZoneOffset.UTC).state
        assertEquals(1, bought.count(Item.INSTINCT_STONE))
        assertEquals(500, bought.gold)
    }

    @Test
    fun swapsTheSkillForOneOfItsLine() {
        var s = start()
        val m = s.monsters.first()
        val was = m.skill ?: MonsterTraits.of(m.species)
        val choices = GameEngine.skillChoices(m)
        assertTrue(choices.isNotEmpty())
        assertFalse(was in choices)
        assertTrue(choices.all { c -> MonsterTraits.pool(m.species).any { it.first == c } })
        // No stone, no change.
        assertEquals(s, GameEngine.changeSkill(s, m.uid, choices[0]).state)
        s = s.copy(inventory = s.inventory + (Item.INSTINCT_STONE to 2))
        // Not one its line can have.
        val foreign = Trait.entries.first { t -> t.forMonster && MonsterTraits.pool(m.species).none { it.first == t } }
        assertEquals(s, GameEngine.changeSkill(s, m.uid, foreign).state)
        val after = GameEngine.changeSkill(s, m.uid, choices.last()).state
        assertEquals(choices.last(), after.monsters.first { it.uid == m.uid }.skill)
        assertEquals(1, after.count(Item.INSTINCT_STONE))
    }
}
