package com.monsterquest.core

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Sandstorm, Gust, Drought's Earth boost, and what each status does while it lasts. */
class WeatherMovesTest {
    private val rng = Random(1)

    @Test fun sandstormBlursAllButEarthAndDroughtFeedsEarth() {
        assertEquals(Weather.SAND_ACCURACY, Weather.SANDSTORM.accuracy(Element.FIRE))
        assertEquals(Weather.SAND_ACCURACY, Weather.SANDSTORM.accuracy(null))
        assertEquals(1.0, Weather.SANDSTORM.accuracy(Element.EARTH))
        assertEquals(1.0, Weather.SANDSTORM.accuracy(Element.FLIGHT))
        assertEquals(1.0, Weather.RAIN.accuracy(Element.FIRE))
        assertEquals(1.25, Weather.DROUGHT.multiplier(Element.EARTH))
        assertEquals(1.25, Weather.SANDSTORM.multiplier(Element.EARTH))
        assertEquals(1.25, Weather.SANDSTORM.multiplier(Element.FLIGHT))
        assertEquals(0.85, Weather.SANDSTORM.multiplier(Element.GAS))
        // Every weather favors exactly two types and holds back one.
        for (w in Weather.entries.filter { it != Weather.CLEAR }) {
            assertEquals(2, Element.entries.count { w.multiplier(it) > 1.0 }, w.name)
            assertEquals(1, Element.entries.count { w.multiplier(it) < 1.0 }, w.name)
            assertTrue(w.stacks)
        }
        assertEquals(1.0, Weather.DROUGHT.multiplier(Element.CORRUPT))
        assertEquals(Weather.SANDSTORM, Moves.get("sand_squall").effects.filterIsInstance<MoveEffect.SetWeather>().single().weather)
        assertEquals("Gust", Moves.get("clearing_gust").name)
        assertTrue(Moves.learnsets.getValue(Element.EARTH).any { it.second == "sand_squall" })
        assertTrue(Moves.learnsets.getValue(Element.FLIGHT).any { it.second == "clearing_gust" })
    }

    private fun battleWith(moveId: String, species: String, start: Weather): Battle {
        val me = Monster.create(Bestiary.get(species), 30, rng).copy(moves = listOf(moveId))
        val foe = Monster.create(Bestiary.get("goopling"), 30, rng)
        return Battle(Hero(level = 30), listOf(me), foe, EncounterType.WILD, emptyMap(), false, rng = Random(3), fullTeam = true, startWeather = start)
    }

    private fun useUntil(b: Battle, moveId: String, done: () -> Boolean) {
        var guard = 0
        while (b.outcome == BattleOutcome.ONGOING && guard++ < 40 && !done()) {
            b.allies.forEach { it.hp = it.maxHp; it.status = null }
            b.enemies.forEach { it.hp = it.maxHp }
            val cur = b.current ?: break
            b.step(if (cur.isHero) BattleAction.Defend else BattleAction.UseMove(moveId))
        }
    }

    @Test fun gustClearsTheWeatherAndSandstormMoveBringsIt() {
        val g = battleWith("clearing_gust", "fluffchick", Weather.RAIN)
        assertEquals(Weather.RAIN, g.weather)
        useUntil(g, "clearing_gust") { g.weather == Weather.CLEAR }
        assertEquals(Weather.CLEAR, g.weather)

        val s = battleWith("sand_squall", "terraursa", Weather.DROUGHT)
        useUntil(s, "sand_squall") { s.weather == Weather.SANDSTORM }
        assertEquals(Weather.SANDSTORM, s.weather)
    }

    @Test fun sleepersSometimesActAnyway() {
        val s = GameState().let { GameEngine.chooseStarter(it, "voltfawn", Random(1)).state }.copy(party = emptyList())
        var stirred = 0
        var slept = 0
        repeat(20) { seed ->
            val b = GameEngine.newBattle(s, Monster.create(Bestiary.get("zapmouse"), 5, Random(seed)), EncounterType.WILD, rng = Random(seed))
            repeat(6) {
                b.enemy.hp = b.enemy.maxHp
                b.allies.forEach { a -> a.hp = a.maxHp }
                b.enemy.status = Status.SLEEP
                b.enemy.statusTurns = 99
                if (b.outcome == BattleOutcome.ONGOING) b.step(BattleAction.Defend)
            }
            stirred += b.log.count { "in its sleep" in it }
            slept += b.log.count { "fast asleep" in it }
        }
        assertTrue(stirred > 0, "a sleeper lashes out now and then")
        assertTrue(slept > stirred * 2, "but mostly it sleeps ($slept asleep, $stirred stirred)")
    }

    @Test fun statusesWeakenWhileTheyLast() {
        assertTrue(POISON_DEFENSE < 1.0)
        assertTrue(BURN_ATTACK < 1.0)
        assertTrue(SHOCK_SPEED < 1.0)
        assertTrue(SLEEP_ACT_CHANCE in 0.05..0.34)
    }

    @Test fun rainDroughtAndMiasmaBuildUp() {
        val b = battleWith("rain", "bubblefin", Weather.CLEAR)
        useUntil(b, "rain") { b.weatherLevel == 3 }
        assertEquals(Weather.RAIN, b.weather)
        assertEquals(3, b.weatherLevel)
        assertTrue(b.log.any { "heavier" in it })
        assertTrue(b.log.any { "downpour" in it })
        // It stops at 3.
        assertEquals(Weather.MAX_LEVEL, 3)

        val m = battleWith("miasma_call", "toxbug", Weather.MIASMA)
        assertEquals(1, m.weatherLevel)
        useUntil(m, "miasma_call") { m.weatherLevel == 2 }
        assertEquals(2, m.weatherLevel)

        // A different weather starts over at level 1.
        val g = battleWith("clearing_gust", "fluffchick", Weather.RAIN)
        useUntil(g, "clearing_gust") { g.weather == Weather.CLEAR }
        assertEquals(1, g.weatherLevel)

        assertTrue(!Weather.CLEAR.stacks)
        assertTrue(Weather.SANDSTORM.levelEffect(2)!!.contains("scoured"))
        assertEquals(listOf(Element.FIRE, Element.EARTH), Weather.DROUGHT.natives)
        assertEquals(listOf(Element.WATER, Element.ELECTRIC), Weather.RAIN.natives)
        assertTrue(Weather.RAIN.levelEffect(2)!!.contains("Water or Electric"))
        assertTrue(Weather.RAIN.levelEffect(3)!!.contains("Water and Electric"))
        assertEquals("Rain III", Weather.RAIN.label(3))
        assertEquals(1.25, Weather.MIASMA.multiplier(Element.CORRUPT))
        assertEquals(0.45, Weather.MIASMA.statusChance(Element.GAS, Status.POISON, 0.3), 1e-9)
        assertTrue(Weather.DROUGHT.levelEffect(2)!!.contains("burned"))
        assertTrue(Weather.RAIN.levelEffect(3)!!.contains("Water"))
    }

    @Test fun fierceDroughtBurnsOutsiders() {
        // A level-2 drought: someone who isn't Fire or Earth soon catches a burn from the heat.
        var burned = false
        var built = false
        for (seed in 1..30) {
            if (burned) break
            val me = Monster.create(Bestiary.get("cindrake"), 30, Random(seed)).copy(moves = listOf("drought"))
            val foe = Monster.create(Bestiary.get("goopling"), 30, Random(seed))
            val b = Battle(Hero(level = 30), listOf(me), foe, EncounterType.WILD, emptyMap(), false, rng = Random(seed), fullTeam = true, startWeather = Weather.DROUGHT)
            var guard = 0
            while (b.outcome == BattleOutcome.ONGOING && guard++ < 40 && b.log.none { "scorching heat" in it }) {
                b.allies.forEach { it.hp = it.maxHp; it.status = null }
                b.enemies.forEach { it.hp = it.maxHp; it.status = null }
                val cur = b.current ?: break
                b.step(if (cur.isHero) BattleAction.Defend else BattleAction.UseMove("drought"))
            }
            if (b.weatherLevel >= 2) built = true
            burned = b.log.any { "scorching heat" in it }
        }
        assertTrue(built)
        assertTrue(burned)
    }

    @Test fun howlingSandstormScoursOutsiders() {
        val me = Monster.create(Bestiary.get("terraursa"), 30, rng).copy(moves = listOf("sand_squall"))
        val foe = Monster.create(Bestiary.get("goopling"), 30, rng)
        val b = Battle(Hero(level = 30), listOf(me), foe, EncounterType.WILD, emptyMap(), false, rng = Random(4), fullTeam = true, startWeather = Weather.SANDSTORM)
        var guard = 0
        while (b.outcome == BattleOutcome.ONGOING && guard++ < 40 && b.log.none { "scoured by the sandstorm" in it }) {
            b.allies.forEach { it.hp = it.maxHp }
            b.enemies.forEach { it.hp = it.maxHp }
            val cur = b.current ?: break
            b.step(if (cur.isHero) BattleAction.Defend else BattleAction.UseMove("sand_squall"))
        }
        assertTrue(b.weatherLevel >= 2)
        assertTrue(b.log.any { "scoured by the sandstorm" in it })
        // The Earth monster itself is never scoured.
        assertTrue(b.log.none { "${me.species.name} is scoured" in it })
    }
}
