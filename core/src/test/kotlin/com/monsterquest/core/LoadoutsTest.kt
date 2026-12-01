package com.monsterquest.core

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Two saved gear sets, switched in one tap. */
class LoadoutsTest {
    private val fast = Armory.roll(30, Random(1), WeaponType.DAGGER)
    private val strong = Armory.roll(30, Random(2), WeaponType.BROADSWORD)
    private val light = Armory.rollArmor(30, Random(3), ArmorType.LEATHER)
    private val heavy = Armory.rollArmor(30, Random(4), ArmorType.PLATE)
    private val hood = Armory.rollArmor(30, Random(5), ArmorType.HOOD)

    private fun start() = GameState(hero = Hero(level = 30), gear = listOf(fast, strong), armor = listOf(light, heavy, hood))

    private fun total(s: GameState) = s.gear.size + s.armor.size + listOfNotNull(s.equippedGear, s.offhandGear).size + s.wornArmor.size

    @Test fun saveTwoSetsAndSwitchBetweenThem() {
        var s = start()
        s = GameEngine.equip(s, fast.id).state
        s = GameEngine.equipArmor(s, light.id).state
        s = GameEngine.equipArmor(s, hood.id).state
        s = Loadouts.save(s, 0).state
        s = GameEngine.equip(s, strong.id).state
        s = GameEngine.equipArmor(s, heavy.id).state
        s = GameEngine.unequipArmor(s, hood.type.slot).state
        s = Loadouts.save(s, 1).state
        assertTrue(Loadouts.isWorn(s, 1))
        val count = total(s)

        s = Loadouts.wear(s, 0).state
        assertEquals(fast.id, s.equippedGear?.id)
        assertEquals(light.id, s.equippedArmor?.id)
        assertEquals(hood.id, s.worn(hood.type.slot)?.id)
        assertTrue(s.gear.any { it.id == strong.id } && s.armor.any { it.id == heavy.id })
        assertTrue(Loadouts.isWorn(s, 0) && !Loadouts.isWorn(s, 1))
        assertEquals(count, total(s), "nothing lost or doubled")

        s = Loadouts.wear(s, 1).state
        assertEquals(strong.id, s.equippedGear?.id)
        assertEquals(heavy.id, s.equippedArmor?.id)
        assertEquals(null, s.worn(hood.type.slot), "set 2 has no hood")
        assertEquals(count, total(s))
    }

    @Test fun aSoldPieceIsSkipped() {
        var s = GameEngine.equip(start(), fast.id).state
        s = GameEngine.equipArmor(s, light.id).state
        s = Loadouts.save(s, 0).state
        s = GameEngine.equip(s, strong.id).state
        s = GameEngine.sellWeapon(s, fast.id).state
        val u = Loadouts.wear(s, 0)
        assertEquals(strong.id, u.state.equippedGear?.id, "the slot kept what it had")
        assertEquals(light.id, u.state.equippedArmor?.id)
        assertTrue("gone" in u.message)
    }

    @Test fun anEmptySetSaysSo() {
        val u = Loadouts.wear(start(), 1)
        assertTrue("empty" in u.message)
        assertFalse(Loadouts.isWorn(start(), 0))
    }
}
