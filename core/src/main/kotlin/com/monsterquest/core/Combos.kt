package com.monsterquest.core

/**
 * Spell combos: two of the hero's spells cast as one.
 *
 * - Discovered in battle: cast two spells that resonate on back-to-back turns,
 *   both at rank [MIN_RANK] or higher, and the combo is learned for good.
 * - A combo costs [COST_FACTOR] times both spells' Energy together, so it's
 *   never the cheap choice.
 * - After any combo, no combo again for the hero's next [COOLDOWN] moves.
 * - Its strength comes from its two spells as they are now (rank, level, class).
 */
object Combos {
    const val MIN_RANK = 3
    const val COST_FACTOR = 1.5
    const val COOLDOWN = 3

    /** Grouped like the Magic tabs. Combos that hurt a foe and heal your side count as Heal. */
    enum class Kind(val label: String) { ATTACK("Attack"), HEAL("Heal"), SUPPORT("Support") }

    /**
     * [a] and [b] are the two spells (in either order). [allyTarget]: the
     * player picks an ally for it (a heal or boost on one); otherwise it's
     * aimed at the foe, or the whole team.
     */
    data class Combo(
        val id: String,
        val name: String,
        val a: String,
        val b: String,
        val kind: Kind,
        val description: String,
        val allyTarget: Boolean = false,
    ) {
        val spells: Set<String> get() = setOf(a, b)
    }

    const val FIRE = "ember_bolt"
    const val SPARK = "spark_bolt"
    const val TIDE = "tide_bolt"
    const val GUST = "gust_bolt"
    const val VENOM = "venom_bolt"
    const val SHADOW = "shadow_bolt"
    const val STONE = "stone_bolt"
    const val MEND = "mend"
    const val AEGIS = Spells.AEGIS
    const val FORTIFY = "fortify"
    const val HASTE = "haste"
    const val EMPOWER = "empower"
    const val CLEANSE = "cleanse"
    const val CIRCLE = "healing_circle"

    val all: List<Combo> = listOf(
        Combo("firewhirl", "Firewhirl", FIRE, GUST, Kind.ATTACK, "A burning cyclone: hits every foe, may burn, and keeps burning next turn"),
        Combo("plasma_lance", "Plasma Lance", FIRE, SPARK, Kind.ATTACK, "One huge strike that ignores raised Defense; may burn or shock"),
        Combo("scald_mist", "Scald Mist", FIRE, TIDE, Kind.ATTACK, "Scalding steam hits every foe and throws off their aim"),
        Combo("eruption", "Eruption", FIRE, STONE, Kind.ATTACK, "The ground bursts in a volcanic plume: hits every foe and cracks their Defense"),
        Combo("flashpoint", "Flashpoint", FIRE, VENOM, Kind.ATTACK, "The fumes ignite: the biggest blast on every foe, but it singes you too"),
        Combo("stormsurge", "Stormsurge", TIDE, SPARK, Kind.ATTACK, "Charged water hits every foe, likely to shock; brings rain"),
        Combo("quagmire_tide", "Quagmire Tide", TIDE, STONE, Kind.ATTACK, "A flood of mud hits every foe and slows them"),
        Combo("thunderhead", "Thunderhead", GUST, SPARK, Kind.ATTACK, "A storm cloud strikes every foe; your side moves first next round"),
        Combo("sandstorm", "Sandstorm", GUST, STONE, Kind.ATTACK, "Blinding sand hits every foe, keeps scouring them for 3 turns, and whips up a sandstorm"),
        Combo("toxic_gale", "Toxic Gale", GUST, VENOM, Kind.ATTACK, "A poisoned wind hits every foe, likely to poison"),
        Combo("typhoon", "Typhoon", GUST, TIDE, Kind.ATTACK, "A whirling waterspout hits every foe, washes away their raised stats, and brings rain"),
        Combo("nightwind", "Nightwind", GUST, SHADOW, Kind.ATTACK, "A howling dark wind hits every foe, saps their Attack, and may lull them to sleep"),
        Combo("black_lightning", "Black Lightning", SHADOW, SPARK, Kind.ATTACK, "Dark lightning: likely to land a critical hit, and may put the foe to sleep"),
        Combo("acid_rain", "Acid Rain", TIDE, VENOM, Kind.ATTACK, "A caustic downpour hits every foe, may poison, and eats away their Defense"),
        Combo("neurotoxin", "Neurotoxin", SPARK, VENOM, Kind.ATTACK, "A charged sting on one foe, likely to shock; hits far harder if it is already poisoned"),
        Combo("toxic_mire", "Toxic Mire", STONE, VENOM, Kind.ATTACK, "A poisoned bog hits every foe, may poison, and slows them"),
        Combo("plague_shade", "Plague Shade", SHADOW, VENOM, Kind.ATTACK, "A creeping shadow that poisons the foe and saps its Attack"),
        Combo("life_steal", "Life Steal", MEND, SHADOW, Kind.HEAL, "Tears life from the foe and shares the stolen HP across your hurt team"),
        Combo("shadow_siphon", "Shadow Siphon", AEGIS, SHADOW, Kind.HEAL, "Steals the foe's Defense and pours it into your team as healing"),
        Combo("cauterize", "Cauterize", FIRE, MEND, Kind.HEAL, "Burns the foe and heals an ally for half the damage", allyTarget = true),
        Combo("sanctuary_ward", "Sanctuary Ward", MEND, AEGIS, Kind.HEAL, "Heals an ally and puts them behind a shield", allyTarget = true),
        Combo("battle_fury", "Battle Fury", HASTE, EMPOWER, Kind.SUPPORT, "Speed and Attack both rise on an ally, one stage more than each spell", allyTarget = true),
        Combo("grace", "Grace", CIRCLE, CLEANSE, Kind.HEAL, "Heals the whole team and cures every status and lowered stat"),
        Combo("bastion", "Bastion", FORTIFY, AEGIS, Kind.SUPPORT, "A bigger shield on an ally, and their Defense rises", allyTarget = true),
    )

    fun byId(id: String): Combo? = all.find { it.id == id }

    /** The combo two spells make together, in either order, or null. */
    fun of(a: String, b: String): Combo? = if (a == b) null else all.find { it.spells == setOf(a, b) }

    /** Both spells are known at rank [MIN_RANK] or higher. */
    fun ready(hero: Hero, c: Combo): Boolean = hero.spellRank(c.a) >= MIN_RANK && hero.spellRank(c.b) >= MIN_RANK

    /** Energy for [c], from its two spells' costs for this hero right now. */
    fun cost(spells: List<Skill>, c: Combo): Int? {
        val a = spells.find { it.id == c.a } ?: return null
        val b = spells.find { it.id == c.b } ?: return null
        return Math.round((a.mpCost + b.mpCost) * COST_FACTOR).toInt()
    }
}
