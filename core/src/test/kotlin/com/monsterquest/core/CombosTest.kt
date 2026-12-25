package com.monsterquest.core

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Spell combos: discovered by casting two rank-3 spells back to back, 1.5x the cost, and a shared 3-move cooldown. */
class CombosTest {
    private val spells = listOf("ember_bolt", "gust_bolt", "shadow_bolt", "mend", Spells.AEGIS, "stone_bolt")

    private fun state(rank: Int, known: Set<String> = emptySet()): GameState {
        var s = GameEngine.chooseStarter(GameState(), "voltfawn", Random(1)).state
        s = s.copy(
            hero = s.hero.copy(level = 30, knownSpells = s.hero.knownSpells + spells, spellRanks = spells.associateWith { rank }),
            combosKnown = known,
        )
        return s
    }

    private fun battle(s: GameState): Battle {
        val foe = Monster.create(Bestiary.get("zapmouse"), 2, Random(2))
        val b = GameEngine.newBattle(s, foe, EncounterType.WILD, rng = Random(3), fullTeam = true)
        // A foe that lasts, so the fight goes on long enough to test.
        b.enemies.forEach { it.hp = 1_000_000 }
        heroTurn(b)
        return b
    }

    private fun heroTurn(b: Battle) {
        var g = 0
        while (b.outcome == BattleOutcome.ONGOING && b.current?.isHero != true && g++ < 30) b.step(BattleAction.Defend)
    }

    private fun fill(b: Battle) { b.allies.first { it.isHero }.mp = 999 }

    @Test fun everyComboIsTwoDifferentRealSpells() {
        assertEquals(24, Combos.all.size)
        // Wind combos with every other attack spell.
        for (bolt in listOf("ember_bolt", "spark_bolt", "tide_bolt", "venom_bolt", "shadow_bolt", "stone_bolt")) {
            assertNotNull(Combos.of("gust_bolt", bolt), bolt)
        }
        for (c in Combos.all) {
            assertNotNull(Spells.byId(c.a), c.id)
            assertNotNull(Spells.byId(c.b), c.id)
            assertTrue(c.a != c.b)
        }
        assertEquals(Combos.all.size, Combos.all.map { it.spells }.toSet().size, "no pair twice")
        assertEquals("eruption", Combos.of("stone_bolt", "ember_bolt")?.id)
        assertEquals("life_steal", Combos.of("mend", "shadow_bolt")?.id)
        assertEquals("shadow_siphon", Combos.of("shadow_bolt", Spells.AEGIS)?.id)
    }

    @Test fun backToBackCastsDiscoverACombo() {
        val b = battle(state(3))
        fill(b)
        b.step(BattleAction.CastSpell("ember_bolt"))
        heroTurn(b); fill(b)
        b.step(BattleAction.CastSpell("gust_bolt"))
        assertEquals(listOf("firewhirl"), b.combosDiscovered)
        assertTrue(b.log.any { "Firewhirl" in it })
        assertTrue(b.combos().any { it.first.id == "firewhirl" })
    }

    @Test fun spellsBelowRankThreeDontResonate() {
        val b = battle(state(2))
        fill(b)
        b.step(BattleAction.CastSpell("ember_bolt"))
        heroTurn(b); fill(b)
        b.step(BattleAction.CastSpell("gust_bolt"))
        assertTrue(b.combosDiscovered.isEmpty())
    }

    @Test fun aComboCostsMoreThanBothSpellsAndStartsTheCooldown() {
        val b = battle(state(3, setOf("firewhirl", "eruption")))
        val hero = b.allies.first { it.isHero }
        val (c, cost) = b.combos().first { it.first.id == "firewhirl" }
        val pair = b.spellsFor(hero).filter { it.id in c.spells }.sumOf { it.mpCost }
        assertEquals(Math.round(pair * 1.5).toInt(), cost)
        assertTrue(cost > pair)
        fill(b)
        val before = hero.mp
        b.step(BattleAction.CastCombo("firewhirl"))
        assertEquals(before - cost, hero.mp)
        assertEquals(Combos.COOLDOWN, b.comboCooldown)
        // No other combo during the cooldown.
        heroTurn(b); fill(b)
        val mp = hero.mp
        b.act(BattleAction.CastCombo("eruption"))
        assertEquals(mp, hero.mp, "refused while cooling down")
        repeat(Combos.COOLDOWN) {
            heroTurn(b)
            if (b.outcome == BattleOutcome.ONGOING) b.step(BattleAction.Defend)
        }
        assertEquals(0, b.comboCooldown)
    }

    @Test fun lifeStealHealsTheTeamAndSiphonStealsDefense() {
        var b = battle(state(3, setOf("life_steal", "shadow_siphon")))
        fill(b)
        b.allies.forEach { it.hp = it.maxHp / 2 }
        val before = b.allies.sumOf { it.hp }
        b.step(BattleAction.CastCombo("life_steal"))
        assertTrue(b.allies.sumOf { it.hp } > before, "stolen life healed the team")
        b = battle(state(3, setOf("life_steal", "shadow_siphon")))
        fill(b)
        b.allies.forEach { it.hp = it.maxHp / 2 }
        val foe = b.enemy
        b.step(BattleAction.CastCombo("shadow_siphon"))
        assertTrue((foe.stages[BattleStat.DEFENSE] ?: 0) <= -2 || !foe.alive)
        assertTrue(b.allies.all { it.hp > it.maxHp / 2 || !it.alive })
    }

    @Test fun discoveriesAreKeptAfterTheFight() {
        val s = state(3)
        val b = battle(s)
        fill(b)
        b.step(BattleAction.CastSpell("ember_bolt"))
        heroTurn(b); fill(b)
        b.step(BattleAction.CastSpell("gust_bolt"))
        heroTurn(b)
        b.act(BattleAction.Flee)
        var g = 0
        while (b.outcome == BattleOutcome.ONGOING && g++ < 30) { heroTurn(b); b.step(BattleAction.Flee) }
        if (b.outcome == BattleOutcome.ONGOING) return
        val after = GameEngine.applyBattleResult(s, b.result(), System.currentTimeMillis()).state
        assertTrue("firewhirl" in after.combosKnown)
        assertFalse("eruption" in after.combosKnown)
    }

    @Test fun venomBoltCombos() {
        assertEquals("acid_rain", Combos.of("venom_bolt", "tide_bolt")?.id)
        assertEquals("neurotoxin", Combos.of("spark_bolt", "venom_bolt")?.id)
        assertEquals("toxic_mire", Combos.of("venom_bolt", "stone_bolt")?.id)
        val venom = listOf("venom_bolt", "tide_bolt", "spark_bolt", "stone_bolt")
        fun cast(id: String, poisoned: Boolean = false): Battle {
            val base = state(3, setOf("acid_rain", "neurotoxin", "toxic_mire"))
            val s = base.copy(hero = base.hero.copy(knownSpells = base.hero.knownSpells + venom, spellRanks = base.hero.spellRanks + venom.associateWith { 3 }))
            val b = battle(s)
            fill(b)
            if (poisoned) b.enemy.status = Status.POISON
            assertTrue(b.combos().any { it.first.id == id }, id)
            b.step(BattleAction.CastCombo(id))
            assertTrue(b.log.any { "weaves" in it }, id)
            return b
        }
        cast("acid_rain"); cast("toxic_mire")
        val plain = cast("neurotoxin")
        assertFalse(plain.log.any { "already in" in it })
        val boosted = cast("neurotoxin", poisoned = true)
        assertTrue(boosted.log.any { "already in" in it })
    }
}
