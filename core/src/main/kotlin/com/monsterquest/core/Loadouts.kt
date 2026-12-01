package com.monsterquest.core

import kotlinx.serialization.Serializable

/** A saved setup: the weapon, off-hand weapon and armor in each slot, by id. */
@Serializable
data class Loadout(
    val weapon: String? = null,
    val offhand: String? = null,
    val armor: Map<ArmorSlot, String> = emptyMap(),
)

/**
 * Two gear sets the hero can save and switch between in one tap: say a light,
 * fast set for one fight and a heavy, strong one for the next. Switching puts
 * the set's pieces on and the rest in the bag. A piece that's since been sold,
 * dropped or smelted is skipped (that slot keeps what's on it).
 */
object Loadouts {
    const val SLOTS = 2

    fun of(state: GameState, slot: Int): Loadout? = state.loadouts.getOrNull(slot)

    /** What's worn right now, as a set. */
    fun current(state: GameState): Loadout = Loadout(
        weapon = state.equippedGear?.id,
        offhand = state.offhandGear?.id,
        armor = ArmorSlot.entries.mapNotNull { sl -> state.worn(sl)?.let { sl to it.id } }.toMap(),
    )

    /** The set in [slot] is exactly what's worn now. */
    fun isWorn(state: GameState, slot: Int): Boolean = of(state, slot)?.let { it == current(state) } == true

    fun save(state: GameState, slot: Int): Update {
        if (slot !in 0 until SLOTS) return Update(state, "No such set.")
        val sets = (state.loadouts + List(SLOTS) { null }).take(SLOTS).toMutableList()
        sets[slot] = current(state)
        return Update(state.copy(loadouts = sets), "Saved your gear as Set ${slot + 1}.")
    }

    /** The names of a set's pieces, for its card (pieces no longer owned are left out). */
    fun names(state: GameState, set: Loadout): List<String> {
        val gear = state.gear + listOfNotNull(state.equippedGear, state.offhandGear)
        val armor = state.armor + state.wornArmor
        return listOfNotNull(set.weapon?.let { id -> gear.find { it.id == id }?.name }, set.offhand?.let { id -> gear.find { it.id == id }?.name }) +
            ArmorSlot.entries.mapNotNull { sl -> set.armor[sl]?.let { id -> armor.find { it.id == id }?.name } }
    }

    /** Puts on the set in [slot]: its pieces are worn, everything else goes to the bag. */
    fun wear(state: GameState, slot: Int): Update {
        val set = of(state, slot) ?: return Update(state, "Set ${slot + 1} is empty: save your gear to it first.")
        var gearBag = state.gear + listOfNotNull(state.equippedGear, state.offhandGear)
        var armorBag = state.armor + state.wornArmor
        val missing = mutableListOf<String>()
        // The saved piece if it's still owned; if not, whatever that slot has now stays on.
        fun takeGear(id: String?, current: Gear?): Gear? {
            if (id == null) return null
            gearBag.find { it.id == id }?.let { g -> gearBag = gearBag.filterNot { it.id == g.id }; return g }
            missing += "a weapon"
            val kept = current?.let { c -> gearBag.find { it.id == c.id } } ?: return null
            gearBag = gearBag.filterNot { it.id == kept.id }
            return kept
        }
        val weapon = takeGear(set.weapon, state.equippedGear)
        val offhand = if (state.hero.rankOf(Trait.KLEPTOMANIAC) > 0) takeGear(set.offhand, state.offhandGear) else null
        val pieces = mutableMapOf<ArmorSlot, Armor>()
        for (sl in ArmorSlot.entries) {
            val id = set.armor[sl] ?: continue
            val a = armorBag.find { it.id == id }
            if (a == null) {
                missing += "a ${sl.name.lowercase()} piece"
                state.worn(sl)?.let { kept -> armorBag.find { it.id == kept.id }?.let { k -> pieces[sl] = k; armorBag = armorBag.filterNot { it.id == k.id } } }
            } else {
                pieces[sl] = a
                armorBag = armorBag.filterNot { it.id == a.id }
            }
        }
        val s = state.copy(
            equippedGear = weapon,
            offhandGear = offhand,
            equippedArmor = pieces[ArmorSlot.BODY],
            equippedPieces = pieces - ArmorSlot.BODY,
            gear = gearBag,
            armor = armorBag,
        )
        val note = if (missing.isEmpty()) "" else " (${missing.distinct().joinToString(" and ")} from it is gone, so that slot kept what it had)"
        return Update(s, "Switched to Set ${slot + 1}.$note")
    }
}
