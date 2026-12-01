package com.monsterquest.core

import kotlin.test.Test
import kotlin.test.assertEquals

/** The Scroll of Renewal hands back placed attribute points; +5 places five at once. */
class RenewalTest {
    private val start = GameState(hero = Hero(level = 10, unspentPoints = 12), gold = 5_000)

    @Test fun plusFivePlacesFiveAndNeverMoreThanYouHave() {
        var s = GameEngine.allocatePoints(start, HeroAttribute.SPEED, 5).state
        assertEquals(STARTING_ATTRIBUTE + 5, s.hero.attr(HeroAttribute.SPEED))
        assertEquals(7, s.hero.unspentPoints)
        s = GameEngine.allocatePoints(s, HeroAttribute.SPEED, 5).state
        s = GameEngine.allocatePoints(s, HeroAttribute.SPEED, 5).state
        assertEquals(STARTING_ATTRIBUTE + 12, s.hero.attr(HeroAttribute.SPEED))
        assertEquals(0, s.hero.unspentPoints)
    }

    @Test fun scrollReturnsEveryPlacedPointAndIsUsedUp() {
        var s = GameEngine.allocatePoints(start, HeroAttribute.SPEED, 5).state
        s = GameEngine.allocatePoint(s, HeroAttribute.MAGIC).state
        // No scroll: nothing changes.
        assertEquals(s, GameEngine.resetAttributes(s).state)
        s = GameEngine.buy(s, Item.RENEWAL_SCROLL, 2).state
        assertEquals(2, s.count(Item.RENEWAL_SCROLL))
        s = GameEngine.resetAttributes(s).state
        HeroAttribute.entries.forEach { assertEquals(STARTING_ATTRIBUTE, s.hero.attr(it)) }
        assertEquals(12, s.hero.unspentPoints)
        assertEquals(1, s.count(Item.RENEWAL_SCROLL))
        // Nothing placed: the scroll is kept.
        assertEquals(1, GameEngine.resetAttributes(s).state.count(Item.RENEWAL_SCROLL))
    }
}

/** The odds the Help shows match what boxes actually give. */
class BoxOddsTest {
    @Test fun potionOddsAddUpAndMatchRolls() {
        val odds = LootBoxes.potionOdds()
        assertEquals(1.0, odds.values.sum(), 1e-9)
        assertEquals(0.08, odds[Item.RESTORE_POTION]!!, 1e-9)
        assertEquals(0.46, odds[Item.POTION]!!, 1e-9)
        val rng = kotlin.random.Random(7)
        var potions = 0
        val n = 4_000
        repeat(n) {
            val s = GameState(lootBoxes = listOf(LootBox("b", BoxRarity.RARE, 0, unlocking = true, walkedMeters = 1e9)))
            val after = LootBoxes.open(s, "b", rng).update.state
            potions += after.count(Item.POTION) - s.count(Item.POTION)
            assert(after.gold - s.gold in LootBoxes.goldRange(2))
        }
        // 3 draws a box, 46% each.
        assertEquals(3 * 0.46, potions.toDouble() / n, 0.06)
    }
}
