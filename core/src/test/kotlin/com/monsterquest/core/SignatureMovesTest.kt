package com.monsterquest.core

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SignatureMovesTest {
    @Test fun everySpeciesLearnsItsOwn() {
        for (sp in Bestiary.all) {
            val (lvl, move) = Moves.signature(sp)!!
            assertEquals(sp.special.name, move.name)
            assertTrue(Moves.learnable(sp).any { it.second.id == move.id && it.first == lvl }, sp.name)
            assertEquals(move, Moves.get(move.id))
            assertTrue(move.power in 50..110, "${sp.name}: ${move.power}")
        }
    }

    @Test fun legendariesAndMythicsKnowTheirsFromTheStart() {
        for (sp in Bestiary.all.filter { it.rarity == Rarity.LEGENDARY || it.mythic }) assertEquals(1, Moves.signature(sp)!!.first, sp.name)
    }

    @Test fun laterFormsKeepEarlierFormsMoves() {
        val stag = Bestiary.get("stormstag")
        val ids = Moves.learnable(stag).map { it.second.id }
        assertTrue(Moves.signatureId(Bestiary.get("voltfawn")) in ids)
        assertTrue(Moves.signatureId(stag) in ids)
        // Stormstag's own arrives as it evolves.
        assertEquals(Bestiary.get("voltfawn").evolveLevel, Moves.signature(stag)!!.first)
    }

    @Test fun theHiddenLineKeepsItsOwn() {
        for (sp in Bestiary.hidden) assertEquals(null, Moves.signature(sp))
    }

    @Test fun itWorksInBattle() {
        val me = Monster.create(Bestiary.get("thunder_titan"), 30, Random(1))
        val sig = Moves.signatureId(me.species)
        assertTrue(me.activeMoves.any { it.id == sig } || me.learnedMoves.any { it.id == sig })
        val mine = me.copy(moves = listOf(sig))
        val b = Battle(Hero(level = 30), listOf(mine), Monster.create(Bestiary.get("bubblefin"), 20, Random(2)), EncounterType.WILD, emptyMap(), false, rng = Random(3), fullTeam = true)
        var guard = 0
        while (b.outcome == BattleOutcome.ONGOING && guard++ < 30 && b.log.none { Moves.get(sig).name in it }) {
            b.allies.forEach { it.hp = it.maxHp }
            val cur = b.current ?: break
            b.step(if (cur.isHero) BattleAction.Defend else BattleAction.UseMove(sig))
        }
        assertTrue(b.log.any { Moves.get(sig).name in it })
    }
}
