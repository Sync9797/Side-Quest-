package com.monsterquest.core

import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals

class CalendarTimesTest {
    @Test fun allDayEventsStayOnTheirOwnDate() {
        // An all-day event on Dec 21 is stored as midnight UTC on the 21st.
        val stored = LocalDate.of(2026, 12, 21).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        for (zone in listOf("America/New_York", "America/Los_Angeles", "Europe/London", "Asia/Tokyo")) {
            val z = ZoneId.of(zone)
            val local = java.time.Instant.ofEpochMilli(CalendarTimes.allDayLocal(stored, z)).atZone(z)
            assertEquals(LocalDate.of(2026, 12, 21), local.toLocalDate(), zone)
            assertEquals(0, local.hour, zone)
        }
    }
}
