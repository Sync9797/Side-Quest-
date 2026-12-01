package com.monsterquest.core

import kotlin.test.Test
import kotlin.test.assertEquals

/** Four HP potions: 35%, 60%, 80% and a full heal. */
class PotionsTest {
    @Test fun strengths() {
        assertEquals(listOf(Item.POTION, Item.GREATER_POTION, Item.EXPERT_POTION, Item.MASTER_POTION), GameEngine.hpPotions)
        assertEquals(600, GameEngine.potionHeal(Item.GREATER_POTION, 1000))
        assertEquals(800, GameEngine.potionHeal(Item.EXPERT_POTION, 1000))
        assertEquals(1000, GameEngine.potionHeal(Item.MASTER_POTION, 1000))
    }

    @Test fun masterHealsFully() {
        val base = GameState(hero = Hero(level = 50))
        val m = Monster.create(Bestiary.all.first(), 40, kotlin.random.Random(1))
        val hurt = m.copy(damage = m.stat(Stat.HP) - 1)
        val s = base.copy(monsters = listOf(hurt), inventory = mapOf(Item.MASTER_POTION to 1))
        val after = GameEngine.usePotion(s, Item.MASTER_POTION, hurt.uid).state
        assertEquals(0, after.monsters.first().damage)
        assertEquals(0, after.count(Item.MASTER_POTION))
    }

    @Test fun bestPotionPicksTheSmallestThatCovers() {
        val s = GameState(inventory = mapOf(Item.POTION to 1, Item.EXPERT_POTION to 1, Item.MASTER_POTION to 1))
        assertEquals(Item.POTION, GameEngine.bestPotion(s, 300, 1000))
        assertEquals(Item.EXPERT_POTION, GameEngine.bestPotion(s, 700, 1000))
        assertEquals(Item.MASTER_POTION, GameEngine.bestPotion(s, 950, 1000))
        assertEquals(Item.POTION, GameEngine.bestPotion(GameState(inventory = mapOf(Item.POTION to 1)), 950, 1000))
    }
}

/** Healing and catching tiers each unlock at their own level. */
class UnlockLadderTest {
    @Test fun everyTierHasItsOwnLevel() {
        val ladder = Item.entries.filter { it.price > 0 && it.minLevel > 0 && it.kind in setOf(ItemKind.HEAL_HP, ItemKind.HEAL_MP, ItemKind.REVIVE, ItemKind.CAPTURE) }
        assertEquals(ladder.size, ladder.map { it.minLevel }.toSet().size, ladder.joinToString { "${it.label} ${it.minLevel}" })
        // Stronger tiers of the same kind unlock later.
        for (kind in listOf(ItemKind.HEAL_HP, ItemKind.CAPTURE)) {
            val tiers = Item.entries.filter { it.kind == kind && it.price > 0 }.sortedBy { it.power }
            assertEquals(tiers.sortedBy { it.minLevel }, tiers)
        }
    }

    @Test fun levelUpGiftsAreUnlockedTiers() {
        for (level in 2..120) {
            GameEngine.levelBox(level).keys.filter { it.kind == ItemKind.HEAL_HP || it.kind == ItemKind.CAPTURE }.forEach {
                kotlin.test.assertTrue(it.minLevel <= level || it.price == 0, "$it at $level")
            }
        }
    }
}
