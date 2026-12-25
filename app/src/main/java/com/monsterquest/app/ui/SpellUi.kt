package com.monsterquest.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.monsterquest.app.ui.art.GIcon
import com.monsterquest.app.ui.art.GameIcon
import com.monsterquest.app.ui.art.color
import com.monsterquest.app.ui.art.icon
import com.monsterquest.core.Skill
import com.monsterquest.core.SkillKind

/** Icon for a hero spell: its type for bolts, a heart-ish potion, shield or star for support magic. */
fun Skill.spellIcon(): GameIcon = when (kind) {
    SkillKind.HEAL -> GameIcon.POTION
    SkillKind.SHIELD -> GameIcon.SHIELD
    SkillKind.AEGIS -> GameIcon.SHIELD
    SkillKind.FORTIFY -> GameIcon.STAR
    SkillKind.HASTE -> GameIcon.WING
    SkillKind.EMPOWER -> GameIcon.FIST
    SkillKind.CLEANSE -> GameIcon.DROP
    SkillKind.MEND_ALL -> GameIcon.HEART
    else -> element.icon()
}

fun Skill.spellColor(): Color = when (kind) {
    SkillKind.HEAL -> HpGreen
    SkillKind.SHIELD -> MpBlue
    SkillKind.AEGIS -> Gold
    SkillKind.FORTIFY -> Gold
    SkillKind.HASTE -> Color(0xFF9CBFE4)
    SkillKind.EMPOWER -> Color(0xFFE07A6E)
    SkillKind.CLEANSE -> Color(0xFF7FD6C2)
    SkillKind.MEND_ALL -> HpGreen
    else -> element.color()
}

/** What the spell does at its current strength, e.g. "power 26" or "Def +2". */
fun Skill.spellEffect(): String = when (kind) {
    SkillKind.HEAL -> "heals $power+"
    SkillKind.SHIELD -> "ward $power+"
    SkillKind.AEGIS -> "shield $power% of your HP"
    SkillKind.FORTIFY -> "Def +$power"
    SkillKind.HASTE -> "Spd +$power"
    SkillKind.EMPOWER -> "Atk +$power"
    SkillKind.CLEANSE -> "cure, heals $power+"
    SkillKind.MEND_ALL -> "heals all $power+"
    else -> if (id == com.monsterquest.core.Spells.MUD_SLING) "power $power, foe accuracy −${com.monsterquest.core.Spells.MUD_SLING_ACCURACY}%" else "power $power"
}

/** A combo's look: [shape] in [tint] (one spell's sign in the other's colour), with a small [badge] of the second. */
private data class ComboLook(val shape: GameIcon, val tint: Color, val badge: GameIcon, val badgeTint: Color)

private val FIRE_C = Color(0xFFE0704A)
private val MAGMA_C = Color(0xFFB5502E)
private val SPARK_C = Color(0xFFE3C14B)
private val WATER_C = Color(0xFF4F8FC9)
private val WIND_C = Color(0xFF9CBFE4)
private val GAS_C = Color(0xFF8FAE5A)
private val SHADOW_C = Color(0xFFB79CEB)
private val EARTH_C = Color(0xFF9A7346)
private val MEND_C = Color(0xFF7FD68A)
private val GOLD_C = Color(0xFFEBC678)

private fun comboLook(id: String): ComboLook = when (id) {
    "firewhirl" -> ComboLook(GameIcon.WIND, FIRE_C, GameIcon.FLAME, FIRE_C)
    "plasma_lance" -> ComboLook(GameIcon.BOLT, FIRE_C, GameIcon.FLAME, FIRE_C)
    "scald_mist" -> ComboLook(GameIcon.CLOUD, FIRE_C, GameIcon.DROP, WATER_C)
    "eruption" -> ComboLook(GameIcon.FLAME, MAGMA_C, GameIcon.LEAF, EARTH_C)
    "flashpoint" -> ComboLook(GameIcon.GAS, FIRE_C, GameIcon.FLAME, FIRE_C)
    "stormsurge" -> ComboLook(GameIcon.BOLT, WATER_C, GameIcon.DROP, WATER_C)
    "quagmire_tide" -> ComboLook(GameIcon.DROP, EARTH_C, GameIcon.LEAF, EARTH_C)
    "thunderhead" -> ComboLook(GameIcon.STORM, SPARK_C, GameIcon.WIND, WIND_C)
    "sandstorm" -> ComboLook(GameIcon.WIND, EARTH_C, GameIcon.LEAF, EARTH_C)
    "toxic_gale" -> ComboLook(GameIcon.WIND, GAS_C, GameIcon.GAS, GAS_C)
    "typhoon" -> ComboLook(GameIcon.WIND, WATER_C, GameIcon.DROP, WATER_C)
    "nightwind" -> ComboLook(GameIcon.WIND, SHADOW_C, GameIcon.MOON, SHADOW_C)
    "black_lightning" -> ComboLook(GameIcon.BOLT, SHADOW_C, GameIcon.MOON, SHADOW_C)
    "plague_shade" -> ComboLook(GameIcon.GAS, SHADOW_C, GameIcon.MOON, SHADOW_C)
    "acid_rain" -> ComboLook(GameIcon.CLOUD, GAS_C, GameIcon.DROP, WATER_C)
    "neurotoxin" -> ComboLook(GameIcon.BOLT, GAS_C, GameIcon.GAS, GAS_C)
    "toxic_mire" -> ComboLook(GameIcon.GAS, EARTH_C, GameIcon.LEAF, EARTH_C)
    "life_steal" -> ComboLook(GameIcon.HEART, SHADOW_C, GameIcon.MOON, SHADOW_C)
    "shadow_siphon" -> ComboLook(GameIcon.SHIELD, SHADOW_C, GameIcon.MOON, SHADOW_C)
    "cauterize" -> ComboLook(GameIcon.HEART, FIRE_C, GameIcon.FLAME, FIRE_C)
    "sanctuary_ward" -> ComboLook(GameIcon.SHIELD, MEND_C, GameIcon.HEART, MEND_C)
    "grace" -> ComboLook(GameIcon.STAR, MEND_C, GameIcon.HEART, MEND_C)
    "battle_fury" -> ComboLook(GameIcon.SWORD, Color(0xFFE07A6E), GameIcon.WING, WIND_C)
    "bastion" -> ComboLook(GameIcon.SHIELD, GOLD_C, GameIcon.STAR, GOLD_C)
    else -> ComboLook(GameIcon.SPARK, GOLD_C, GameIcon.SPARK, GOLD_C)
}

/** A combo's icon: e.g. Plasma Lance is a lightning bolt in fire, with a little flame. */
@Composable
fun ComboIcon(c: com.monsterquest.core.Combos.Combo, size: Dp = 26.dp) {
    val look = comboLook(c.id)
    Box(Modifier.size(size)) {
        GIcon(look.shape, Modifier.size(size * 0.82f), look.tint)
        GIcon(look.badge, Modifier.size(size * 0.46f).align(Alignment.BottomEnd), look.badgeTint)
    }
}
