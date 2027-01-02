package com.monsterquest.core

/**
 * Signature abilities: each legendary and mythic has one of its own, always
 * on from level 1, on top of the skill it rolls at level 30 (see [Trait]).
 * They work the same whichever side the monster fights on.
 */
enum class Signature(val speciesId: String, val label: String, val text: String) {
    DEATHLY_AURA("dread_lich", "Deathly Aura", "Every foe loses 4% of its max HP at the start of each of its turns while the Lich stands."),
    VENOM_BLOOD("miasma_hydra", "Venom Blood", "When struck in close, it may poison itself (30%). Poison heals it instead of hurting it, and doesn't weaken its guard."),
    ABYSSAL_TIDE("abyss_kraken", "Abyssal Tide", "On entering, brings a downpour (rain at full strength). Water attacks aimed at its team are drawn to it and heal it instead."),
    CLEAR_SKIES("sky_serpent", "Clear Skies", "On entering, clears every status and the weather from the field, and its team's Speed rises by 1."),
    LIFESPARK("thunder_titan", "Lifespark", "Once a battle, restores a fainted teammate to 1 HP: as it enters, or else after it lands an Electric attack."),
    MAGMA_HEART("magma_behemoth", "Magma Heart", "On entering, brings a blistering drought (at full strength). Fire attacks aimed at its team are drawn to it and heal it instead."),
    DEEP_ROOTS("worldroot_colossus", "Deep Roots", "On entering, its Defense rises by 1. At the start of each of its turns, every teammate standing heals 4% of its max HP."),
    PRISMATIC_CURE("prism_fairy", "Prismatic Cure", "At the start of each of its turns, a 25% chance to cure its whole team's statuses. When it cures one, its Attack, Defense and Speed rise by 1."),
    DEEP_POCKETS("mimic", "Deep Pockets", "It gulps down the gold and loot after every battle it fights in, and coughs up more: +50% gold and one extra of every item found.");

    companion object {
        private val bySpecies = entries.associateBy { it.speciesId }
        fun of(speciesId: String?): Signature? = speciesId?.let { bySpecies[it] }
        fun of(species: Species): Signature? = bySpecies[species.id]

        const val AURA_PCT = 4
        const val VENOM_SELF_PCT = 30
        const val ROOTS_HEAL_PCT = 4
        const val CURE_PCT = 25
        /** Abyssal Tide and Magma Heart: what a drawn-in attack heals, in percent of max HP. */
        const val DRAW_HEAL_PCT = 10
        const val POCKETS_GOLD_PCT = 50
    }
}
