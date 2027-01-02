package com.monsterquest.core

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SignaturesTest {
    private fun mon(id: String, level: Int = 30, seed: Int = 1) = Monster.create(Bestiary.get(id), level, Random(seed))

    private fun fight(party: List<Monster>, foe: Monster, weather: Weather = Weather.CLEAR, seed: Int = 3, full: Boolean = true) =
        Battle(Hero(level = 30), party, foe, EncounterType.WILD, emptyMap(), false, rng = Random(seed), fullTeam = full, startWeather = weather)

    /** Plays Defend (or the first move) until [done] or the fight ends, keeping everyone topped up if asked. */
    private fun defendUntil(b: Battle, topUp: Boolean = false, done: () -> Boolean) {
        var guard = 0
        while (b.outcome == BattleOutcome.ONGOING && guard++ < 60 && !done()) {
            if (topUp) (b.allies + b.enemies).forEach { it.hp = it.maxHp }
            b.step(BattleAction.Defend)
        }
    }

    @Test fun everyLegendaryAndMythicHasItsOwn() {
        val special = Bestiary.all.filter { it.bossOnly || it.mythic }
        for (sp in special) assertNotNull(Signature.of(sp), sp.name)
        assertEquals(Signature.entries.size, Signature.entries.map { it.speciesId }.toSet().size)
        for (s in Signature.entries) Bestiary.get(s.speciesId)
    }

    @Test fun krakenAndBehemothBringFullStrengthWeather() {
        val k = fight(listOf(mon("abyss_kraken")), mon("zapmouse", 20))
        assertEquals(Weather.RAIN, k.weather)
        assertEquals(Weather.MAX_LEVEL, k.weatherLevel)
        val m = fight(listOf(mon("magma_behemoth")), mon("zapmouse", 20))
        assertEquals(Weather.DROUGHT, m.weather)
        assertEquals(Weather.MAX_LEVEL, m.weatherLevel)
    }

    @Test fun skySerpentClearsTheFieldAndSpeedsItsTeam() {
        val b = fight(listOf(mon("sky_serpent"), mon("zapmouse")), mon("zapmouse", 20), weather = Weather.RAIN)
        assertEquals(Weather.CLEAR, b.weather)
        assertTrue(b.allies.filter { !it.isHero }.all { (it.stages[BattleStat.SPEED] ?: 0) >= 1 })
        assertTrue(b.log.any { "Clear Skies" in it })
    }

    @Test fun worldRootRootsInAndHealsItsTeam() {
        val b = fight(listOf(mon("worldroot_colossus"), mon("zapmouse")), mon("zapmouse", 20))
        val root = b.allies.first { it.signature == Signature.DEEP_ROOTS }
        assertEquals(1, root.stages[BattleStat.DEFENSE])
        b.allies.forEach { it.hp = it.maxHp / 2 }
        defendUntil(b) { b.log.any { "Deep Roots:" in it } }
        assertTrue(b.log.any { "Deep Roots:" in it })
    }

    @Test fun dreadLichDrainsItsFoes() {
        val b = fight(listOf(mon("zapmouse")), mon("dread_lich", 20))
        defendUntil(b, topUp = true) { b.log.any { "Deathly Aura" in it } }
        assertTrue(b.log.any { "Deathly Aura" in it })
    }

    @Test fun poisonFeedsTheHydra() {
        val b = fight(listOf(mon("miasma_hydra")), mon("zapmouse", 20))
        val hydra = b.allies.first { it.signature == Signature.VENOM_BLOOD }
        hydra.hp = hydra.maxHp / 2
        hydra.status = Status.POISON
        hydra.statusTurns = 9
        defendUntil(b) { b.log.any { "the poison feeds" in it } }
        assertTrue(b.log.any { "the poison feeds" in it })
        assertTrue(b.log.none { "${hydra.name} is hurt by poison" in it })
    }

    @Test fun waterAimedAtTheTeamIsDrawnToTheKraken() {
        var drawn = false
        for (seed in 1..20) {
            val b = fight(listOf(mon("abyss_kraken"), mon("emberkit")), mon("bubblefin", 30), seed = seed)
            defendUntil(b, topUp = true) { b.log.any { "Abyssal Tide draws" in it || "Abyssal Tide swallows" in it } }
            if (b.log.any { "Abyssal Tide draws" in it || "Abyssal Tide swallows" in it }) { drawn = true; break }
        }
        assertTrue(drawn)
    }

    @Test fun thunderTitanSparksAFallenTeammateBack() {
        val ally = mon("zapmouse")
        val titan = mon("thunder_titan", seed = 2)
        val b = fight(listOf(ally, titan), mon("zapmouse", 20), full = false)
        val fallen = b.allies.first { it.key == ally.uid }
        fallen.hp = 0
        // It's the hero's turn (or the fallen one's): send the Titan in for the fallen monster.
        var guard = 0
        while (b.current?.isHero != true && guard++ < 10 && b.outcome == BattleOutcome.ONGOING) b.step(BattleAction.Defend)
        b.act(BattleAction.Swap(titan.uid, ally.uid))
        assertTrue(b.log.any { "Lifespark" in it }, b.log.takeLast(5).toString())
        assertEquals(1, b.combatant(ally.uid)?.hp)
    }

    @Test fun mimicCoughsUpMoreLoot() {
        val b = fight(listOf(mon("mimic")), mon("zapmouse", 5))
        var guard = 0
        while (b.outcome == BattleOutcome.ONGOING && guard++ < 40) {
            b.enemies.forEach { it.hp = 1 }
            val cur = b.current ?: break
            b.step(if (cur.isHero) BattleAction.Attack else BattleAction.UseMove(cur.usableMoves.first { it.isDamaging }.id))
        }
        assertEquals(BattleOutcome.WON, b.outcome)
        val r = b.result()
        assertTrue(r.drops.values.all { it >= 1 } && r.drops.isNotEmpty())
        assertTrue(b.log.any { "Deep Pockets" in it })
    }
}
