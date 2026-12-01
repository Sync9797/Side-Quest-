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
