package com.monsterquest.core

import java.time.LocalDate
import java.time.ZoneId
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GymFightsTest {
    private val zone = ZoneId.of("America/Chicago")
    private val now = LocalDate.of(2026, 6, 1).atTime(12, 0).atZone(zone).toInstant().toEpochMilli()
    private fun gym(id: String, name: String?, size: Int = 0) = Venue(id, name, "Gym", 41.0 + id.hashCode() % 10 * 0.01, -87.0, VenueRole.GYM, size)

    @Test fun sizesFromFootprintOrName() {
        assertEquals(0, Venues.gymSize("Corner Gym", 300.0))
        assertEquals(1, Venues.gymSize("Corner Gym", 1_000.0))
        assertEquals(2, Venues.gymSize("Corner Gym", 4_000.0))
        assertEquals(2, Venues.gymSize("Downtown YMCA", null))
        assertEquals(1, Venues.gymSize("Planet Fitness", 200.0))
        assertEquals(2, Venues.gymSize("Planet Fitness", 3_000.0))
        assertEquals(0, Venues.gymSize(null, null))
    }

    @Test fun biggerGymsHaveMoreFights() {
        val st = GameState(hero = Hero(level = 20))
        val (smallCrews, smallPartners) = Venues.gymFights(st, listOf(gym("a", "Corner Gym")), now, zone)
        assertEquals(0, smallCrews.size)
        assertEquals(1, smallPartners.size)
        val (midCrews, midPartners) = Venues.gymFights(st, listOf(gym("b", "Corner Gym", 1)), now, zone)
        assertEquals(1, midCrews.size)
        assertEquals(2, midPartners.size)
        val (bigCrews, bigPartners) = Venues.gymFights(st, listOf(gym("c", "Lakeside YMCA")), now, zone)
        assertEquals(2, bigCrews.size)
        assertEquals(3, bigPartners.size)
        // Around the gym, and the same all day.
        bigPartners.forEach { assertTrue(World.distanceMeters(it.lat, it.lon, gym("c", "x").lat, -87.0) < 40) }
        assertEquals(bigPartners.map { it.id }, Venues.gymFights(st, listOf(gym("c", "Lakeside YMCA")), now + 3_600_000, zone).second.map { it.id })
    }

    @Test fun beatenOnesStayGoneToday() {
        val g = gym("d", "Lakeside YMCA")
        val st = GameState(hero = Hero(level = 20))
        val (crews, partners) = Venues.gymFights(st, listOf(g), now, zone)
        val day = LocalDate.of(2026, 6, 1).toEpochDay()
        val after = st.copy(nomadsBeaten = mapOf(partners.first().id to day), villainsDefeated = mapOf(crews.first().id to day))
        val (c2, p2) = Venues.gymFights(after, listOf(g), now, zone)
        assertEquals(crews.size - 1, c2.size)
        assertEquals(partners.size - 1, p2.size)
    }
}
