package com.monsterquest.core

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MonsterPowerTest {
    @Test
    fun powerIsItsCurrentStatsAddedUp() {
        val m = Monster.create(Bestiary.get("emberkit"), 20, Random(4))
        assertEquals(m.stats.hp + m.stats.attack + m.stats.defense + m.stats.speed, m.power)
        // It grows as it levels.
        assertTrue(m.copy(level = 40).power > m.power)
    }
}
