package com.monsterquest.core

import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WaterRemindersTest {
    private val zone = ZoneId.of("America/New_York")
    private val day = LocalDate.of(2026, 6, 3)
    private fun t(h: Int, m: Int = 0) = day.atTime(h, m).atZone(zone).toInstant().toEpochMilli()

    @Test fun remindersFollowTheWindowAndInterval() {
        val s = Settings(waterAlerts = true, waterEveryMin = 120)
        // 8, 10, 12, 2, 4 (5 PM is the end).
        assertEquals(listOf(t(8), t(10), t(12), t(14), t(16)), WaterReminders.alertTimes(s, day, zone))
        assertEquals(t(10), WaterReminders.nextAlert(s, t(8, 1), zone))
        // After the window: tomorrow at 8.
        assertEquals(t(8) + 86_400_000L, WaterReminders.nextAlert(s, t(17, 30), zone))
        assertNull(WaterReminders.nextAlert(s.copy(waterAlerts = false), t(9), zone))
    }

    @Test fun aCustomWindow() {
        val s = Settings(waterAlerts = true, waterEveryMin = 60, waterFromMin = 6 * 60 + 30, waterUntilMin = 9 * 60)
        assertEquals(listOf(t(6, 30), t(7, 30), t(8, 30)), WaterReminders.alertTimes(s, day, zone))
        assertFalse(WaterReminders.inWindow(s, t(9), zone))
        assertTrue(WaterReminders.inWindow(s, t(8, 59), zone))
    }

    @Test fun thePanelComesAndGoesWithTheWindow() {
        val s = Settings(waterPanel = true)
        assertFalse(WaterReminders.panelShown(s, t(7), zone))
        assertEquals(t(8), WaterReminders.nextPanelChange(s, t(7), zone))
        assertTrue(WaterReminders.panelShown(s, t(12), zone))
        assertEquals(t(17), WaterReminders.nextPanelChange(s, t(12), zone))
        assertEquals(t(8) + 86_400_000L, WaterReminders.nextPanelChange(s, t(18), zone))
    }

    @Test fun noReminderOnceTheGoalIsMet() {
        val st = GameState(settings = Settings(waterAlerts = true), waterGoal = 2)
        assertTrue(WaterReminders.alertDue(st, t(9), zone))
        val drank = Health.addWater(Health.addWater(st, 1, t(9), zone), 1, t(9), zone)
        assertFalse(WaterReminders.alertDue(drank, t(10), zone))
        assertFalse(WaterReminders.alertDue(st, t(20), zone))
    }

    @Test fun labels() {
        assertEquals("8:00 AM", WaterReminders.clock(480))
        assertEquals("5:30 PM", WaterReminders.clock(17 * 60 + 30))
        assertEquals("12:00 PM", WaterReminders.clock(720))
        assertEquals("Every 90 minutes", WaterReminders.everyLabel(90))
        assertEquals("Every 2 hours", WaterReminders.everyLabel(120))
    }
}
