package com.monsterquest.core

import kotlin.test.Test
import kotlin.test.assertEquals

class WeatherStatusTest {
    @Test
    fun rainChargesShocksAndDroughtFansBurns() {
        // Rain: Electric moves shock 1.5x as often.
        assertEquals(0.45, Weather.RAIN.statusChance(Element.ELECTRIC, Status.SHOCK, 0.3), 1e-9)
        // Drought: Fire moves burn 1.5x as often.
        assertEquals(0.15, Weather.DROUGHT.statusChance(Element.FIRE, Status.BURN, 0.1), 1e-9)
        // Only those pairings, and never past certain.
        assertEquals(0.1, Weather.RAIN.statusChance(Element.FIRE, Status.BURN, 0.1), 1e-9)
        assertEquals(0.3, Weather.DROUGHT.statusChance(Element.ELECTRIC, Status.SHOCK, 0.3), 1e-9)
        assertEquals(0.3, Weather.CLEAR.statusChance(Element.ELECTRIC, Status.SHOCK, 0.3), 1e-9)
        assertEquals(0.3, Weather.RAIN.statusChance(Element.NEUTRAL, Status.SHOCK, 0.3), 1e-9)
        assertEquals(1.0, Weather.RAIN.statusChance(Element.ELECTRIC, Status.SHOCK, 0.8), 1e-9)
    }
}
