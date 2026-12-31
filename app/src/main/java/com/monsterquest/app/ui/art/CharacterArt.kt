package com.monsterquest.app.ui.art

import android.graphics.Canvas
import com.monsterquest.core.Appearance
import com.monsterquest.core.Armor
import com.monsterquest.core.BodyType
import com.monsterquest.core.CloakColor
import com.monsterquest.core.EarShape
import com.monsterquest.core.EyeStyle
import com.monsterquest.core.FaceShape
import com.monsterquest.core.GameState
import com.monsterquest.core.HairColor
import com.monsterquest.core.HairStyle
import com.monsterquest.core.SkinTone
import com.monsterquest.core.ArmorSlot
import com.monsterquest.core.ArmorType
import com.monsterquest.core.Element
import com.monsterquest.core.Gear
import com.monsterquest.core.GearRarity
import com.monsterquest.core.WeaponType
import com.monsterquest.core.HeroClass
import com.monsterquest.core.Species
import java.util.Locale

/** Base, light and shadow colors per type. */
internal data class TypePalette(val base: Int, val light: Int, val dark: Int)

internal fun palette(e: Element): TypePalette = when (e) {
    Element.FIRE -> TypePalette(Argb.hex("d9734a"), Argb.hex("f3b27c"), Argb.hex("5a2418"))
    Element.ELECTRIC -> TypePalette(Argb.hex("d9b44a"), Argb.hex("f5e7a1"), Argb.hex("5a4a14"))
    Element.FLIGHT -> TypePalette(Argb.hex("86b2d4"), Argb.hex("d8ecf8"), Argb.hex("2a4660"))
    Element.WATER -> TypePalette(Argb.hex("4f8fc9"), Argb.hex("a9d3f2"), Argb.hex("173653"))
    Element.GAS -> TypePalette(Argb.hex("8fae5a"), Argb.hex("cfe3a2"), Argb.hex("33421c"))
    Element.CORRUPT -> TypePalette(Argb.hex("8a6bb8"), Argb.hex("cdb8ec"), Argb.hex("2d2142"))
    Element.EARTH -> TypePalette(Argb.hex("7a9a4a"), Argb.hex("cfe09a"), Argb.hex("2e3d1c"))
    Element.NEUTRAL -> TypePalette(Argb.hex("9aa9a5"), Argb.hex("dfe6e3"), Argb.hex("2f3a38"))
    Element.MYTHICAL -> TypePalette(Argb.hex("b79ceb"), Argb.hex("efe6ff"), Argb.hex("22183a"))
}

private val GOLD = Argb.hex("ebc678")
private val EYE = Argb.hex("f9e9af")
private val GROUND = Argb.hex("071113")
/** Storybook ink for outlines and engraving. */
private val INK = Argb.hex("140d0a")
private val MIST = Argb.hex("cfe0dc")

// ---------------------------------------------------------------------------
// Hero: the hooded adventurer from Questbound, recolored per class.
// ---------------------------------------------------------------------------

private data class HeroLook(
    val capeTop: Int, val capeBottom: Int, val hood: Int, val arms: Int, val torso: Int, val hoodShade: Int,
)

private fun heroLook(cls: HeroClass) = when (cls) {
    HeroClass.NONE -> HeroLook(Argb.hex("52817a"), Argb.hex("163b3e"), Argb.hex("547f73"), Argb.hex("6e8c7b"), Argb.hex("35565a"), Argb.hex("152e32"))
    HeroClass.WARRIOR -> HeroLook(Argb.hex("9a4a3e"), Argb.hex("3a1513"), Argb.hex("6f7f86"), Argb.hex("8a979c"), Argb.hex("3c4a50"), Argb.hex("1c2427"))
    HeroClass.MAGE -> HeroLook(Argb.hex("6b5b95"), Argb.hex("2b2140"), Argb.hex("7c6aa6"), Argb.hex("8e7fb5"), Argb.hex("3b3157"), Argb.hex("1d1730"))
    HeroClass.ROGUE -> HeroLook(Argb.hex("3b4448"), Argb.hex("121719"), Argb.hex("2f3a3d"), Argb.hex("4b5a5c"), Argb.hex("23302f"), Argb.hex("0b1112"))
}

/** The hero's own traveller's clothes in the colour picked on the setup screen. */
private fun cloakLook(c: CloakColor) = when (c) {
    CloakColor.FOREST -> HeroLook(Argb.hex("52817a"), Argb.hex("163b3e"), Argb.hex("547f73"), Argb.hex("6e8c7b"), Argb.hex("35565a"), Argb.hex("152e32"))
    CloakColor.CRIMSON -> HeroLook(Argb.hex("9a4a3e"), Argb.hex("3a1513"), Argb.hex("8a4a40"), Argb.hex("8a6a60"), Argb.hex("4a2a28"), Argb.hex("2a1210"))
    CloakColor.MIDNIGHT -> HeroLook(Argb.hex("3f5a8a"), Argb.hex("121b33"), Argb.hex("3c5580"), Argb.hex("6a7d9a"), Argb.hex("26324d"), Argb.hex("0e1626"))
    CloakColor.ASH -> HeroLook(Argb.hex("6a7072"), Argb.hex("1e2224"), Argb.hex("5c6466"), Argb.hex("7d8587"), Argb.hex("33393b"), Argb.hex("15191a"))
    CloakColor.OCHRE -> HeroLook(Argb.hex("a07a3c"), Argb.hex("3a2a12"), Argb.hex("8e6c38"), Argb.hex("8a7a5a"), Argb.hex("4a3a22"), Argb.hex("241a0c"))
    CloakColor.PLUM -> HeroLook(Argb.hex("6b5b95"), Argb.hex("2b2140"), Argb.hex("7c6aa6"), Argb.hex("8e7fb5"), Argb.hex("3b3157"), Argb.hex("1d1730"))
}

/** Swatch colours for the setup screen. */
fun skinColor(t: SkinTone): Int = Argb.hex(
    when (t) {
        SkinTone.PORCELAIN -> "f3d7c0"; SkinTone.FAIR -> "e8c09c"; SkinTone.SAND -> "d6a57c"; SkinTone.OLIVE -> "b98260"
        SkinTone.BRONZE -> "9a6646"; SkinTone.UMBER -> "7a4e34"; SkinTone.DEEP -> "5a3826"; SkinTone.EBONY -> "3e2619"
    },
)

fun hairColor(h: HairColor): Int = Argb.hex(
    when (h) {
        HairColor.RAVEN -> "1d1714"; HairColor.CHESTNUT -> "3e2a1e"; HairColor.OAK -> "6b4a2e"; HairColor.EMBER -> "8a3c24"
        HairColor.WHEAT -> "d6b46a"; HairColor.ASH -> "9a9ea2"; HairColor.FROST -> "ece6da"; HairColor.DUSK -> "3b4566"
    },
)

fun cloakColor(c: CloakColor): Int = cloakLook(c).capeTop

/** What the hero wears and holds; a null weapon or armor means nothing equipped. */
data class HeroOutfit(
    val weapon: WeaponType? = null,
    val weaponRarity: GearRarity = GearRarity.NORMAL,
    val weaponElement: Element = Element.NEUTRAL,
    val armor: ArmorType? = null,
    val armorRarity: GearRarity = GearRarity.NORMAL,
    /** Rarity of each worn piece (null when that slot is empty). */
    val hood: GearRarity? = null,
    val cloak: GearRarity? = null,
    val pants: GearRarity? = null,
    val boots: GearRarity? = null,
    /** The head piece is a metal Helm (drawn as a helmet instead of a cloth hood). */
    val helm: Boolean = false,
    /** The cloak is a Furcloak: a thick fur collar round the shoulders. */
    val fur: Boolean = false,
    /** A second weapon, drawn put away: at the hip or across the back. */
    val offhand: WeaponType? = null,
    /** The hero's chosen look (null: the classic hooded hero, as for traders and nomads). */
    val look: Appearance? = null,
    /** Show the face with the hood lowered (menus); battles and dungeons keep it up. */
    val hoodDown: Boolean = false,
    /** The hidden legendary's scale, worn on the chest like a badge (see Mythic). */
    val scale: Boolean = false,
) {
    companion object {
        /** The player's hero as it is now; [hoodDown] for menus, false in battles and dungeons. */
        fun of(s: GameState, hoodDown: Boolean) =
            of(s.equippedGear, s.equippedArmor, s.equippedPieces).copy(offhand = s.offhandGear?.type, look = s.appearance, hoodDown = hoodDown, scale = s.mythScale)

        fun of(gear: Gear?, armor: Armor?, pieces: Map<ArmorSlot, Armor> = emptyMap()) = HeroOutfit(
            gear?.type, gear?.rarity ?: GearRarity.NORMAL, gear?.element ?: Element.NEUTRAL,
            armor?.type, armor?.rarity ?: GearRarity.NORMAL,
            hood = pieces[ArmorSlot.HEAD]?.rarity,
            cloak = pieces[ArmorSlot.BACK]?.rarity,
            pants = pieces[ArmorSlot.LEGS]?.rarity,
            boots = pieces[ArmorSlot.FEET]?.rarity,
            helm = pieces[ArmorSlot.HEAD]?.type == ArmorType.HELM,
            fur = pieces[ArmorSlot.BACK]?.type == ArmorType.FURCLOAK,
        )

        /** The typical look of a class, for previews. */
        fun classic(cls: HeroClass) = when (cls) {
            HeroClass.NONE -> HeroOutfit(WeaponType.SWORD)
            HeroClass.WARRIOR -> HeroOutfit(WeaponType.BROADSWORD, armor = ArmorType.PLATE)
            HeroClass.MAGE -> HeroOutfit(WeaponType.STAFF, armor = ArmorType.ROBE)
            HeroClass.ROGUE -> HeroOutfit(WeaponType.DAGGER, armor = ArmorType.LEATHER)
        }
    }
}

private fun trim(r: GearRarity): Int = when (r) {
    GearRarity.NORMAL -> Argb.hex("b9c2c0")
    GearRarity.RARE -> Argb.hex("9cbfe4")
    GearRarity.EPIC -> Argb.hex("c3a6f0")
    GearRarity.LEGENDARY -> Argb.hex("ebc678")
}

private const val SKIN_HAND = "b29b79"

/** Cloth colors for hoods, cloaks, pants and boots by rarity: (light, dark). */
private fun cloth(r: GearRarity): Pair<Int, Int> = when (r) {
    GearRarity.NORMAL -> Argb.hex("7a6a55") to Argb.hex("2e271e")
    GearRarity.RARE -> Argb.hex("3f6a96") to Argb.hex("14243a")
    GearRarity.EPIC -> Argb.hex("6a4f9c") to Argb.hex("221838")
    GearRarity.LEGENDARY -> Argb.hex("a83a32") to Argb.hex("3a0f0c")
}

/** Draws the hero into [w]x[h] wearing [outfit]. [portrait] adds the halo, rings and sparkles. */
internal fun drawHero(c: Canvas, w: Float, h: Float, cls: HeroClass, portrait: Boolean, outfit: HeroOutfit = HeroOutfit.classic(cls)) {
    c.save()
    ArtPainter.fit(c, w, h, 300f, 280f)
    val app = outfit.look
    val look = app?.let { cloakLook(it.cloak) } ?: heroLook(cls)
    val female = app?.body == BodyType.FEMALE
    val skin = app?.let { skinColor(it.skin) } ?: Argb.hex(SKIN_HAND)
    if (portrait) {
        ArtPainter.glow(c, 150f, 140f, 125f, Argb.hex("d2b266"), 0.25f)
        ArtPainter.ringStroke(c, 150f, 135f, 100f, Argb.hex("bfa164"), 1.5f, 0.25f)
        ArtPainter.stroke(c, "M150 18V30M150 240V252M32 135H44M256 135H268", Argb.hex("bfa164"), 1.5f)
    }
    ArtPainter.fill(c, "M80 250A70 10 0 1 1 220 250A70 10 0 1 1 80 250Z", GROUND)
    if (outfit.armorRarity == GearRarity.LEGENDARY && outfit.armor != null) {
        ArtPainter.glow(c, 150f, 160f, 80f, trim(outfit.armorRarity), 0.3f)
    }
    if (portrait) ArtPainter.runeCircle(c, 150f, 250f, 92f, 12f, Argb.hex("bfa164"), 0.5f, glyphs = 16)
    val cape = "M120 118L91 233Q150 257 213 233L181 118Z"
    val (capeTop, capeBottom) = outfit.cloak?.let { cloth(it) } ?: (look.capeTop to look.capeBottom)
    if (outfit.cloak != null && outfit.cloak >= GearRarity.EPIC) ArtPainter.glow(c, 150f, 200f, 70f, trim(outfit.cloak), 0.25f)
    ArtPainter.fill(c, cape, ArtPainter.linear(91f, 118f, 213f, 245f, capeTop, capeBottom))
    ArtPainter.hatch(c, cape, capeBottom, 0.35f, 7f)
    // Cloak folds.
    ArtPainter.stroke(c, "M128 150L112 230M172 150L190 230M150 190V246", INK, 1.4f, 0.35f)
    ArtPainter.stroke(c, cape, INK, 2f, 0.75f)
    // A trimmed hem shows the cloak's rarity.
    outfit.cloak?.let { ArtPainter.stroke(c, "M93 228Q150 252 211 228", trim(it), 3f, 0.9f) }
    // Weapons put away on the back (and a bow's quiver) sit behind the body.
    if (outfit.weapon == WeaponType.BOW) drawQuiver(c)
    outfit.offhand?.takeIf { it in BACK_CARRY }?.let { drawOnBack(c, it) }
    val legs = if (female) "M126 154L120 238L142 238L151 186L158 238L180 238L174 154Z" else "M124 154L118 238L141 238L151 186L159 238L182 238L176 154Z"
    val pants = outfit.pants
    if (pants == null) {
        ArtPainter.fill(c, legs, Argb.hex("14272d"))
    } else {
        val (hi, lo) = cloth(pants)
        ArtPainter.fill(c, legs, ArtPainter.linear(120f, 154f, 180f, 238f, hi, lo))
        ArtPainter.stroke(c, legs, INK, 1.4f, 0.6f)
        // Knee guards.
        ArtPainter.fill(c, "M124 200H140V210H123Z", trim(pants))
        ArtPainter.fill(c, "M161 200H177L178 210H162Z", trim(pants))
    }
    val feet = "M118 234H143V248H108Q106 239 118 234M159 234H184L194 248H159Z"
    val boots = outfit.boots
    if (boots == null) {
        ArtPainter.fill(c, feet, Argb.hex("9a8061"))
    } else {
        val (hi, lo) = cloth(boots)
        ArtPainter.fill(c, "M119 222H142V248H108Q106 238 119 234ZM159 222H183V234L194 248H159Z", ArtPainter.linear(110f, 222f, 190f, 248f, hi, lo))
        ArtPainter.stroke(c, "M119 224H142M159 224H183", trim(boots), 2.5f)
        ArtPainter.stroke(c, "M119 222H142V248H108Q106 238 119 234ZM159 222H183V234L194 248H159Z", INK, 1.4f, 0.6f)
    }
    drawArmor(c, outfit, look, if (female) ARMS_F else ARMS, if (female) TORSO_F else TORSO)
    val helmRarity = outfit.hood?.takeIf { outfit.helm }
    val showFace = app != null && outfit.hoodDown && !app.hoodAlwaysUp && helmRarity == null
    if (helmRarity != null) {
        drawHelm(c, helmRarity)
    } else if (showFace) {
        drawHead(c, app!!, outfit.hood?.let { cloth(it).first } ?: look.hood, outfit.hood?.let { trim(it) })
    } else {
        val hood = "M120 106Q111 66 151 47Q192 67 181 106L168 122H132Z"
        val hoodColor = outfit.hood?.let { cloth(it).first } ?: look.hood
        ArtPainter.fill(c, hood, hoodColor)
        ArtPainter.hatch(c, hood, look.hoodShade, 0.3f, 7f)
        ArtPainter.stroke(c, hood, INK, 2f, 0.75f)
        // A worn hood gets a trimmed edge in its rarity color.
        outfit.hood?.let { ArtPainter.stroke(c, "M124 104Q116 70 151 51Q186 70 177 104", trim(it), 2.5f, 0.9f) }
        ArtPainter.fill(c, "M130 91Q150 64 172 91L164 112H137Z", look.hoodShade)
    }
    if (outfit.fur) drawFurCollar(c, outfit.cloak?.let { trim(it) })
    // A leaf-shaped brooch pins the cloak, in the style of old elven craft.
    ArtPainter.fill(c, "M150 112Q160 117 150 127Q140 117 150 112Z", Argb.hex("8fb58a"))
    ArtPainter.stroke(c, "M150 113V126", Argb.hex("e6c277"), 1.2f)
    ArtPainter.stroke(c, "M150 112Q160 117 150 127Q140 117 150 112Z", Argb.hex("e6c277"), 1.2f)
    if (outfit.scale) drawScaleBadge(c)
    // Hood up: the face is lost in shadow, only the eyes catch the light.
    if (!showFace) ArtPainter.stroke(c, "M139 96H147M157 96H165", Argb.hex("edce83"), 3f)
    if (helmRarity == null && !showFace) ArtPainter.fill(c, "M145 58L151 47L158 60L151 70Z", Argb.hex("e6c277"))
    outfit.offhand?.takeIf { it !in BACK_CARRY }?.let { drawAtHip(c, it) }
    drawWeapon(c, outfit)
    // Closed fists: the weapon hand grips the handle, the other hangs free.
    drawFist(c, 118f, 176f, skin, holding = false)
    drawFist(c, 190f, 173f, skin, holding = outfit.weapon != null)
    if (portrait) {
        val spark = Argb.hex("e9cb83")
        ArtPainter.fill(c, "M62 94l3 6 6 3-6 3-3 6-3-6-6-3 6-3z", spark)
        ArtPainter.fill(c, "M230 194l2 4 4 2-4 2-2 4-2-4-4-2 4-2z", spark)
        ArtPainter.circle(c, 218f, 65f, 2f, spark)
        ArtPainter.circle(c, 70f, 207f, 2f, spark)
    }
    c.restore()
}

/** A metal helm: a polished dome with a brow band, cheek guards, a nose guard and a crest in its rarity's color. */
private fun drawHelm(c: Canvas, rarity: GearRarity) {
    val (hi, lo) = when (rarity) {
        GearRarity.NORMAL -> Argb.hex("b9c2c6") to Argb.hex("46545a")
        GearRarity.RARE -> Argb.hex("b6cde0") to Argb.hex("2f4560")
        GearRarity.EPIC -> Argb.hex("b3a5da") to Argb.hex("31284d")
        GearRarity.LEGENDARY -> Argb.hex("f3dc9c") to Argb.hex("7a5a26")
    }
    val t = trim(rarity)
    // Crest (behind the dome).
    ArtPainter.fill(c, "M146 54Q150 30 172 26Q164 40 160 56Z", t)
    ArtPainter.stroke(c, "M146 54Q150 30 172 26Q164 40 160 56Z", INK, 1.2f, 0.6f)
    // Dome with cheek guards.
    val dome = "M121 108Q114 66 151 50Q188 66 181 108L172 118L166 96H136L130 118Z"
    ArtPainter.fill(c, dome, ArtPainter.linear(120f, 50f, 182f, 118f, hi, lo))
    ArtPainter.stroke(c, dome, INK, 2f, 0.8f)
    // Shine along the dome.
    ArtPainter.stroke(c, "M129 82Q134 64 150 57", Argb.hex("ffffff"), 2.5f, 0.45f)
    // The face opening.
    ArtPainter.fill(c, "M135 90Q151 82 167 90L165 112H137Z", Argb.hex("2a2a33"))
    // Brow band and rivets in the rarity's color.
    ArtPainter.stroke(c, "M124 88Q151 74 178 88", t, 3f, 0.95f)
    listOf(130f, 151f, 172f).forEach { x -> ArtPainter.circle(c, x, if (x == 151f) 80f else 85f, 1.8f, t) }
    // Nose guard.
    ArtPainter.fill(c, "M149 84H153V106H149Z", lo)
    ArtPainter.stroke(c, "M149 84H153V106H149Z", INK, 1f, 0.6f)
}

private const val ARMS = "M116 121L106 165L126 177L139 144M179 121L194 164L177 176L164 142"
private const val TORSO = "M127 112L171 112L182 173L119 173Z"
/** A slightly narrower build: shoulders and waist in by a few points. */
private const val ARMS_F = "M118 121L108 165L127 177L139 144M178 121L192 164L176 176L164 142"
private const val TORSO_F = "M129 112L169 112L174 146L180 173L120 173L126 146Z"

private fun drawArmor(c: Canvas, o: HeroOutfit, look: HeroLook, arms: String, torso: String) {
    val t = trim(o.armorRarity)
    // Hoods, cloaks, pants and boots never go in the body slot; draw plain clothes if one does.
    when (o.armor) {
        null, ArmorType.HOOD, ArmorType.CLOAK, ArmorType.PANTS, ArmorType.BOOTS,
        ArmorType.HELM, ArmorType.MANTLE, ArmorType.LEGGINGS, ArmorType.SANDALS, ArmorType.FURCLOAK -> {
            // Plain traveler's clothes.
            ArtPainter.fill(c, arms, look.arms)
            ArtPainter.fill(c, torso, look.torso)
            ArtPainter.stroke(c, torso, INK, 1.6f, 0.6f)
            ArtPainter.stroke(c, arms, INK, 1.4f, 0.5f)
            ArtPainter.fill(c, "M124 148H176V158H124Z", Argb.hex("b49b6d"))
            ArtPainter.fill(c, "M142 146H157V160H142Z", Argb.hex("eac774"))
        }
        ArmorType.PLATE -> {
            val (hi, lo) = when (o.armorRarity) {
                GearRarity.NORMAL -> Argb.hex("a3aeb2") to Argb.hex("3c4a50")
                GearRarity.RARE -> Argb.hex("a9c3d8") to Argb.hex("2e4258")
                GearRarity.EPIC -> Argb.hex("a594cf") to Argb.hex("2d2547")
                GearRarity.LEGENDARY -> Argb.hex("f0d58f") to Argb.hex("6b5126")
            }
            ArtPainter.fill(c, arms, ArtPainter.linear(106f, 121f, 194f, 177f, hi, lo))
            ArtPainter.fill(c, torso, ArtPainter.linear(127f, 112f, 182f, 173f, hi, lo))
            ArtPainter.stroke(c, torso, INK, 1.6f, 0.6f)
            ArtPainter.stroke(c, arms, INK, 1.4f, 0.5f)
            ArtPainter.stroke(c, "M150 116V170M132 128Q150 136 168 128", lo, 2f)
            // Pauldrons.
            ArtPainter.fill(c, "M104 128Q106 110 128 112L132 126Q118 122 104 128Z", hi)
            ArtPainter.fill(c, "M196 128Q194 110 172 112L168 126Q182 122 196 128Z", hi)
            ArtPainter.stroke(c, "M104 128Q106 110 128 112M196 128Q194 110 172 112", t, 2f)
            ArtPainter.fill(c, "M124 150H176V159H124Z", lo)
            ArtPainter.fill(c, "M143 148H157V161H143Z", t)
        }
        ArmorType.LEATHER -> {
            val hide = Argb.hex("7a5438")
            val dark = Argb.hex("3d2a1d")
            ArtPainter.fill(c, arms, look.arms)
            ArtPainter.fill(c, torso, ArtPainter.linear(127f, 112f, 182f, 173f, hide, dark))
            ArtPainter.stroke(c, torso, INK, 1.6f, 0.6f)
            ArtPainter.stroke(c, arms, INK, 1.4f, 0.5f)
            ArtPainter.stroke(c, "M129 116L176 168", dark, 5f)
            ArtPainter.stroke(c, "M129 116L176 168", t, 1.5f, 0.8f)
            // Bracers.
            ArtPainter.fill(c, "M107 156L125 160L124 170L106 166Z", hide)
            ArtPainter.fill(c, "M193 155L177 160L178 170L195 165Z", hide)
            ArtPainter.circle(c, 140f, 128f, 2.5f, t)
            ArtPainter.circle(c, 160f, 150f, 2.5f, t)
            ArtPainter.fill(c, "M124 152H176V159H124Z", dark)
        }
        ArmorType.ROBE -> {
            val (hi, lo) = when (o.armorRarity) {
                GearRarity.NORMAL -> Argb.hex("6f7f86") to Argb.hex("2e3a3e")
                GearRarity.RARE -> Argb.hex("4f7fb5") to Argb.hex("1c3150")
                GearRarity.EPIC -> Argb.hex("7c5fb3") to Argb.hex("2b1d47")
                GearRarity.LEGENDARY -> Argb.hex("efe3c2") to Argb.hex("9a7b45")
            }
            ArtPainter.fill(c, "M124 150L112 240Q150 250 188 240L176 150Z", ArtPainter.linear(150f, 150f, 150f, 245f, hi, lo))
            ArtPainter.stroke(c, "M150 160V244", t, 2f, 0.7f)
            ArtPainter.fill(c, arms, hi)
            ArtPainter.fill(c, torso, ArtPainter.linear(127f, 112f, 182f, 173f, hi, lo))
            ArtPainter.stroke(c, torso, INK, 1.6f, 0.6f)
            ArtPainter.stroke(c, arms, INK, 1.4f, 0.5f)
            ArtPainter.stroke(c, "M134 113L150 136L166 113", t, 2.5f)
            ArtPainter.fill(c, "M122 150H178V158H122Z", t)
        }
    }
}

private fun drawWeapon(c: Canvas, o: HeroOutfit) {
    val type = o.weapon ?: return // Bare-handed.
    val e = o.weaponElement
    val bladeHi = if (e == Element.NEUTRAL) Argb.hex("dcf5e3") else palette(e).light
    val bladeLo = if (e == Element.NEUTRAL) Argb.hex("96c8ba") else palette(e).base
    val guard = trim(o.weaponRarity).let { if (o.weaponRarity == GearRarity.NORMAL) Argb.hex("c9a86a") else it }
    val wood = Argb.hex("8c6951")
    if (o.weaponRarity >= GearRarity.EPIC) ArtPainter.glow(c, 190f, 120f, 46f, trim(o.weaponRarity), 0.4f)
    // Every weapon runs through the weapon fist at (190, 173): grip inside the hand, guard above it, pommel below.
    when (type) {
        WeaponType.SWORD -> {
            ArtPainter.fill(c, "M185 72L190 60L195 72L194 160H186Z", bladeHi)
            ArtPainter.fill(c, "M185 72L190 60V160H186Z", bladeLo)
            ArtPainter.fill(c, "M176 158H204L202 165H178Z", guard)
            ArtPainter.fill(c, "M187 164H193V186H187Z", wood)
            ArtPainter.circle(c, 190f, 188f, 4f, guard)
        }
        WeaponType.BROADSWORD -> {
            // Planted point-down, the fist resting on the hilt.
            ArtPainter.fill(c, "M181 192H199L197 240L190 252L183 240Z", bladeHi)
            ArtPainter.fill(c, "M181 192H190V252L183 240Z", bladeLo)
            ArtPainter.stroke(c, "M190 196V238", bladeLo, 1.5f, 0.6f)
            ArtPainter.fill(c, "M170 184H210L206 192H174Z", guard)
            ArtPainter.fill(c, "M186 160H194V184H186Z", wood)
            ArtPainter.circle(c, 190f, 157f, 5f, guard)
        }
        WeaponType.DAGGER -> {
            ArtPainter.fill(c, "M186 136L190 124L194 136L193 160H187Z", bladeHi)
            ArtPainter.fill(c, "M186 136L190 124V160H187Z", bladeLo)
            ArtPainter.fill(c, "M180 158H200V164H180Z", guard)
            ArtPainter.fill(c, "M187 164H193V184H187Z", wood)
            ArtPainter.circle(c, 190f, 186f, 3.2f, guard)
        }
        WeaponType.STAFF -> {
            ArtPainter.stroke(c, "M190 64V248", wood, 7f)
            val orb = if (e == Element.NEUTRAL) Argb.hex("9cd2bd") else palette(e).base
            val core = if (e == Element.NEUTRAL) Argb.hex("bfeedd") else palette(e).light
            ArtPainter.glow(c, 190f, 52f, 30f, orb, 0.55f)
            ArtPainter.circle(c, 190f, 52f, 11f, core)
            ArtPainter.circle(c, 187f, 49f, 4f, Argb.hex("ffffff"), 0.8f)
            ArtPainter.stroke(c, "M181 64Q190 72 199 64", guard, 3f)
        }
        WeaponType.WAND -> {
            ArtPainter.stroke(c, "M186 194L204 128", wood, 5f)
            ArtPainter.stroke(c, "M201 138L205 124", guard, 5f)
            val tip = if (e == Element.NEUTRAL) Argb.hex("f5e7a1") else palette(e).light
            ArtPainter.glow(c, 206f, 118f, 20f, tip, 0.6f)
            ArtPainter.fill(c, "M206 107l3 8 8 3-8 3-3 8-3-8-8-3 8-3z", tip)
        }
        WeaponType.AXE -> {
            // A double-bladed battle axe: a long two-tone haft, a gold-banded head and two crescent blades.
            // Tilted out from the fist so the head clears the hero's face.
            c.save()
            c.rotate(16f, 190f, 173f)
            val gold = Argb.hex("e3b54a")
            ArtPainter.stroke(c, "M190 64V230", Argb.hex("5a3326"), 7f)
            ArtPainter.stroke(c, "M190 158V230", Argb.hex("1e1a1c"), 7f)
            ArtPainter.fill(c, "M185 154H195V158H185ZM185 226H195V231H185Z", gold)
            val left = "M184 68Q166 64 154 52Q144 80 154 110Q166 98 184 94Z"
            val right = "M196 68Q214 64 226 52Q236 80 226 110Q214 98 196 94Z"
            ArtPainter.fill(c, left, bladeHi)
            ArtPainter.fill(c, right, bladeHi)
            ArtPainter.stroke(c, "M154 52Q144 80 154 110M226 52Q236 80 226 110", bladeLo, 2.5f)
            // Cut-outs in each blade.
            ArtPainter.fill(c, "M164 74H172L168 66ZM164 88H172L168 96ZM208 74H216L212 66ZM208 88H216L212 96Z", bladeLo, 0.8f)
            ArtPainter.stroke(c, left, INK, 1.2f, 0.5f)
            ArtPainter.stroke(c, right, INK, 1.2f, 0.5f)
            ArtPainter.fill(c, "M183 60H197V104H183Z", gold)
            ArtPainter.stroke(c, "M183 72H197M183 84H197M183 96H197", Argb.hex("a87a22"), 1.2f)
            ArtPainter.fill(c, "M185 52H195V60H185ZM183 104H197L193 112H187Z", gold)
            c.restore()
        }
        WeaponType.BOW -> {
            // Held at the grip: limbs curve away from the hero, the string on the near side.
            ArtPainter.stroke(c, "M178 104Q208 173 178 242", wood, 5f)
            ArtPainter.stroke(c, "M178 104Q204 173 178 242", guard, 1.5f, 0.6f)
            ArtPainter.stroke(c, "M178 104V242", Argb.hex("e8e2d0"), 1.2f, 0.9f)
        }
        WeaponType.SCYTHE -> {
            // A long snath, the blade sweeping outward above the hero.
            ArtPainter.stroke(c, "M198 40L186 246", wood, 6f)
            ArtPainter.fill(c, "M198 42Q240 34 266 74Q238 54 200 58Z", bladeHi)
            ArtPainter.stroke(c, "M198 42Q240 34 266 74Q238 54 200 58Z", INK, 1f, 0.4f)
            ArtPainter.stroke(c, "M202 46Q236 42 258 68", bladeLo, 2f, 0.8f)
            ArtPainter.fill(c, "M191 128H203V134H191Z", guard)
        }
    }
}

/** A Furcloak's thick ruff: tufts of pale fur round the shoulders, with a darker underside. */
private fun drawFurCollar(c: Canvas, trimColor: Int?) {
    val ruff = "M108 128L112 118L106 112L118 110L120 102L130 106L136 100L142 108L151 114L160 108L166 100L172 106L182 102L184 110L196 112L190 118L194 128L184 126L178 134L170 128L160 134L151 128L142 134L132 128L124 134L118 126Z"
    ArtPainter.fill(c, ruff, Argb.hex("cfc0a2"))
    ArtPainter.fill(c, "M108 128L112 118L124 122L132 128L142 134L132 128L124 134L118 126ZM194 128L190 118L178 122L170 128L160 134L170 128L178 134L184 126Z", Argb.hex("8e7c62"))
    ArtPainter.stroke(c, "M118 114L126 120M130 110L136 118M172 110L166 118M184 114L176 120M146 116L151 122L156 116", Argb.hex("8e7c62"), 1.2f, 0.8f)
    ArtPainter.stroke(c, ruff, INK, 1.6f, 0.75f)
    trimColor?.let { ArtPainter.stroke(c, "M114 124L124 130L132 126L142 132L151 126L160 132L170 126L178 130L188 124", it, 1.6f, 0.7f) }
}

/** The Murk Scale on the left of the chest: a sea-blue scale shading to ember, in a gold rim. */
private fun drawScaleBadge(c: Canvas) {
    val scale = "M139 135Q147 139 146 148Q143 156 139 158Q135 156 132 148Q131 139 139 135Z"
    ArtPainter.glow(c, 139f, 147f, 13f, Argb.hex("7ac6f0"), 0.35f)
    ArtPainter.fill(c, scale, ArtPainter.linear(133f, 136f, 145f, 158f, Argb.hex("4f8fc9"), Argb.hex("e0704a")))
    ArtPainter.stroke(c, "M135 146Q139 141 143 146M135.5 151Q139 147 142.5 151", Argb.hex("173653"), 1f, 0.6f)
    ArtPainter.stroke(c, "M135 140Q137 137 140 137", Argb.hex("e8f6ff"), 1.4f, 0.8f)
    ArtPainter.stroke(c, scale, Argb.hex("ebc678"), 1.4f)
}

/** Off-hand weapons too big for the hip ride across the back. */
private val BACK_CARRY = setOf(WeaponType.BROADSWORD, WeaponType.AXE, WeaponType.STAFF, WeaponType.BOW, WeaponType.SCYTHE)
private val SHEATH = Argb.hex("3a2a20")
private val BRASS = Argb.hex("c9a86a")
private val HAFT_WOOD = Argb.hex("8c6951")

/** A closed fist centred at ([cx], [cy]): finger creases, and a thumb over the front when [holding] a handle. */
private fun drawFist(c: Canvas, cx: Float, cy: Float, skin: Int, holding: Boolean) {
    val x = cx - 8; val y = cy - 9
    val d = "M$x ${y + 3}Q$x $y ${x + 3} ${y}H${x + 13}Q${x + 16} $y ${x + 16} ${y + 3}V${y + 15}Q${x + 16} ${y + 18} ${x + 13} ${y + 18}H${x + 3}Q$x ${y + 18} $x ${y + 15}Z"
    ArtPainter.fill(c, d, skin)
    ArtPainter.stroke(c, d, INK, 1.3f, 0.7f)
    if (holding) {
        ArtPainter.stroke(c, "M${x + 1} ${y + 5}H${x + 7}M${x + 1} ${y + 9.5f}H${x + 7}M${x + 1} ${y + 14}H${x + 7}", INK, 1f, 0.45f)
        ArtPainter.stroke(c, "M${x + 9} ${y + 2}Q${x + 17} ${y + 4} ${x + 15} ${y + 10}", INK, 1f, 0.45f)
    } else {
        ArtPainter.stroke(c, "M${x + 3} ${y + 6}H${x + 9}M${x + 3} ${y + 10}H${x + 9}M${x + 3} ${y + 14}H${x + 9}", INK, 0.9f, 0.35f)
    }
}

/** Arrows in a quiver behind the shoulder. */
private fun drawQuiver(c: Canvas) {
    ArtPainter.fill(c, "M104 90L124 70L138 84L118 104Z", Argb.hex("5a3a26"))
    ArtPainter.stroke(c, "M104 90L124 70L138 84L118 104Z", INK, 1.2f, 0.6f)
    ArtPainter.stroke(c, "M108 78L100 66M114 72L108 58M120 66L116 54", Argb.hex("e8e2d0"), 1.2f)
    ArtPainter.fill(c, "M100 66l-5-4 1 6zM108 58l-4-5v6zM116 54l-3-5-1 6z", BRASS)
}

/** A big second weapon slung across the back, its hilt or head over the shoulder. */
private fun drawOnBack(c: Canvas, t: WeaponType) {
    c.save()
    c.rotate(-38f, 150f, 140f)
    when (t) {
        WeaponType.BROADSWORD -> {
            ArtPainter.fill(c, "M142 70H158V200L150 212L142 200Z", SHEATH)
            ArtPainter.stroke(c, "M142 70H158V200L150 212L142 200Z", INK, 1.2f, 0.6f)
            ArtPainter.fill(c, "M144 40H156V64H144Z", HAFT_WOOD)
            ArtPainter.circle(c, 150f, 38f, 4f, BRASS)
            ArtPainter.fill(c, "M136 62H164V70H136Z", BRASS)
        }
        WeaponType.AXE -> {
            ArtPainter.stroke(c, "M150 40V210", Argb.hex("5a3326"), 6f)
            ArtPainter.fill(c, "M146 30Q132 26 124 18Q118 34 124 50Q132 42 146 42Z", Argb.hex("dcf5e3"))
            ArtPainter.stroke(c, "M146 30Q132 26 124 18Q118 34 124 50Q132 42 146 42Z", INK, 1f, 0.5f)
            ArtPainter.fill(c, "M146 26H154V48H146Z", Argb.hex("e3b54a"))
        }
        WeaponType.STAFF -> {
            ArtPainter.stroke(c, "M150 30V220", HAFT_WOOD, 6f)
            ArtPainter.circle(c, 150f, 26f, 8f, Argb.hex("bfeedd"))
        }
        WeaponType.BOW -> {
            ArtPainter.stroke(c, "M140 30Q170 120 140 210", HAFT_WOOD, 4f)
            ArtPainter.stroke(c, "M140 30V210", Argb.hex("e8e2d0"), 1f)
        }
        WeaponType.SCYTHE -> {
            ArtPainter.stroke(c, "M150 30V220", HAFT_WOOD, 5f)
            ArtPainter.fill(c, "M150 32Q122 22 104 48Q124 36 150 42Z", Argb.hex("dcf5e3"))
        }
        else -> {}
    }
    c.restore()
}

/** A short second weapon sheathed at the hip, the hilt by the belt. */
private fun drawAtHip(c: Canvas, t: WeaponType) {
    if (t == WeaponType.WAND) {
        ArtPainter.stroke(c, "M128 150L120 186", HAFT_WOOD, 4f)
        ArtPainter.stroke(c, "M128 150L130 144", BRASS, 4f)
        return
    }
    val long = t == WeaponType.SWORD
    val tip = if (long) 236 else 196
    c.save()
    c.rotate(if (long) 24f else 18f, 130f, 152f)
    val sheath = "M126 160H134V${tip}L130 ${tip + 6}L126 ${tip}Z"
    ArtPainter.fill(c, sheath, SHEATH)
    ArtPainter.stroke(c, sheath, INK, 1.2f, 0.6f)
    ArtPainter.stroke(c, "M126 ${tip - 8}H134", BRASS, 2f)
    ArtPainter.fill(c, "M122 156H138V160H122Z", BRASS)
    ArtPainter.fill(c, "M128 140H132V156H128Z", HAFT_WOOD)
    ArtPainter.circle(c, 130f, 138f, 3f, BRASS)
    c.restore()
}

// ---------------------------------------------------------------------------
// The hero's face, with the hood lowered into a cowl.
// ---------------------------------------------------------------------------

private fun facePath(f: FaceShape) = when (f) {
    FaceShape.OVAL -> "M134 84Q134 64 151 64Q168 64 168 84Q168 100 151 108Q134 100 134 84Z"
    FaceShape.ROUND -> "M133 85Q133 64 151 64Q169 64 169 85Q169 106 151 107Q133 106 133 85Z"
    FaceShape.ANGULAR -> "M134 82Q134 64 151 64Q168 64 168 82L166 98L156 108H146L136 98Z"
    FaceShape.LONG -> "M135 82Q135 61 151 61Q167 61 167 82L165 100Q160 111 151 112Q142 111 137 100Z"
    FaceShape.HEART -> "M133 82Q133 64 151 64Q169 64 169 82Q167 96 151 109Q135 96 133 82Z"
}

private fun ellipse(cx: Float, cy: Float, rx: Float, ry: Float) =
    "M${cx - rx} ${cy}A$rx $ry 0 1 1 ${cx + rx} ${cy}A$rx $ry 0 1 1 ${cx - rx} ${cy}Z"

private const val CROWN = "M131 84Q128 57 151 54Q174 57 171 84Q166 68 151 67Q136 68 131 84Z"

private fun hairShape(c: Canvas, d: String, color: Int) {
    ArtPainter.fill(c, d, color)
    ArtPainter.stroke(c, d, INK, 1.5f, 0.65f)
}

/** Hair behind the head (long hair, tails, locs). */
private fun drawHairBack(c: Canvas, style: HairStyle, color: Int) {
    when (style) {
        HairStyle.LONG -> hairShape(c, "M130 80Q128 57 151 54Q174 57 172 80L177 134L162 129L156 112H146L140 129L125 134Z", color)
        HairStyle.PONYTAIL -> hairShape(c, "M164 64Q192 66 190 98Q188 120 178 130Q182 102 168 84Z", color)
        HairStyle.TOPKNOT -> { ArtPainter.circle(c, 151f, 49f, 9f, color); ArtPainter.ringStroke(c, 151f, 49f, 9f, INK, 1.4f, 0.65f) }
        HairStyle.LOCS -> listOf(132f, 138f, 144f, 158f, 164f, 170f).forEachIndexed { i, x ->
            val out = if (x < 151) -1 else 1
            val end = if (i == 2 || i == 3) 106 else 124
            ArtPainter.stroke(c, "M$x 72Q${x + 5 * out} 100 ${x + 6 * out} $end", color, 5f)
        }
        else -> {}
    }
}

/** Hair over the forehead and crown. */
private fun drawHairFront(c: Canvas, style: HairStyle, color: Int) {
    when (style) {
        HairStyle.WINDSWEPT -> hairShape(c, "M130 86Q125 60 144 53L149 44L156 52Q167 47 180 42L173 56Q182 58 186 66L172 68Q173 77 171 86Q166 73 158 70L161 78Q150 70 141 73L144 65Q135 72 130 86Z", color)
        HairStyle.WAYFARER -> hairShape(c, "M131 84Q127 59 151 54Q175 59 171 84L167 74L163 79L159 70L153 77L148 69L142 78L137 71Z", color)
        HairStyle.SHAGGY -> hairShape(c, "M129 96Q124 58 151 53Q178 58 173 96L169 88L168 76L163 82L160 72L154 80L149 70L144 80L139 72L136 82L133 78Z", color)
        HairStyle.SWEEP -> hairShape(c, "M131 88Q126 57 151 54Q177 57 171 84Q164 69 150 72Q141 79 135 92Z", color)
        HairStyle.LONG -> hairShape(c, "M131 86Q129 57 151 55Q173 57 171 86Q167 66 151 63Q135 66 131 86Z", color)
        HairStyle.PONYTAIL -> {
            hairShape(c, CROWN, color)
            ArtPainter.fill(c, "M164.5 61.5L170.6 65L167 71.1L160.9 67.6Z", BRASS)
        }
        HairStyle.BRAID -> {
            hairShape(c, CROWN, color)
            for (i in 0 until 6) {
                val e = ellipse(168f + if (i % 2 == 1) 1.5f else -1.5f, 94f + i * 8, 5f, 5.5f)
                ArtPainter.fill(c, e, color)
                ArtPainter.stroke(c, e, INK, 1.2f, 0.6f)
            }
            ArtPainter.fill(c, "M164 140H172V144H164Z", BRASS)
        }
        HairStyle.TOPKNOT -> {
            hairShape(c, "M132 82Q130 58 151 56Q172 58 170 82Q166 66 151 64Q136 66 132 82Z", color)
            ArtPainter.fill(c, "M145 55H157V59H145Z", BRASS)
        }
        HairStyle.LOCS -> hairShape(c, CROWN, color)
        HairStyle.SHORN -> ArtPainter.fill(c, "M134 78Q134 60 151 60Q168 60 168 78Q161 68 151 68Q141 68 134 78Z", color, 0.85f)
    }
}

private val SCLERA = Argb.hex("f4ede0")

private fun drawEyes(c: Canvas, style: EyeStyle, female: Boolean) {
    // Female eyes add a lash flick at the outer corners.
    fun lash(y: Float) {
        if (female) ArtPainter.stroke(c, "M140.3 ${y}L138 ${y - 2.3f}M161.7 ${y}L164 ${y - 2.3f}", INK, 1.3f)
    }
    when (style) {
        EyeStyle.GENTLE -> {
            lash(87.5f)
            ArtPainter.stroke(c, "M140.5 87.5Q144 85 147.5 87.5M154.5 87.5Q158 85 161.5 87.5", INK, 1.8f)
            ArtPainter.circle(c, 144.3f, 89f, 1.9f, INK); ArtPainter.circle(c, 157.7f, 89f, 1.9f, INK)
            ArtPainter.circle(c, 144.9f, 88.4f, 0.6f, EYE); ArtPainter.circle(c, 158.3f, 88.4f, 0.6f, EYE)
        }
        EyeStyle.STERN -> {
            lash(88.4f)
            ArtPainter.fill(c, "M140.5 88.6Q144.5 90.6 147.8 88.4Q144.5 87.6 140.5 88.6ZM154.2 88.4Q157.5 90.6 161.5 88.6Q157.5 87.6 154.2 88.4Z", SCLERA)
            ArtPainter.circle(c, 144.6f, 89f, 1.25f, INK); ArtPainter.circle(c, 157.4f, 89f, 1.25f, INK)
            ArtPainter.stroke(c, "M140 88.4L148 87.6M154 87.6L162 88.4", INK, 2.2f)
        }
        EyeStyle.KEEN -> {
            lash(88.6f)
            ArtPainter.fill(c, "M140.5 89Q144 86.4 148 88Q144.5 91 140.5 89ZM154 88Q158 86.4 161.5 89Q157.5 91 154 88Z", SCLERA)
            ArtPainter.circle(c, 144.6f, 88.7f, 1.6f, Argb.hex("3d6b5f")); ArtPainter.circle(c, 157.4f, 88.7f, 1.6f, Argb.hex("3d6b5f"))
            ArtPainter.circle(c, 144.6f, 88.7f, 0.8f, INK); ArtPainter.circle(c, 157.4f, 88.7f, 0.8f, INK)
            ArtPainter.stroke(c, "M140 89.2Q144 85.8 148.4 87.8M153.6 87.8Q158 85.8 162 89.2", INK, 1.8f)
        }
        EyeStyle.DOT -> {
            lash(87.4f)
            ArtPainter.fill(c, ellipse(144.4f, 88.6f, 1.7f, 2.4f), INK)
            ArtPainter.fill(c, ellipse(157.6f, 88.6f, 1.7f, 2.4f), INK)
        }
        EyeStyle.DASH -> {
            lash(88.4f)
            ArtPainter.stroke(c, "M140.5 88.6L147.6 87.8M154.4 87.8L161.5 88.6", INK, 2.4f)
            ArtPainter.stroke(c, "M144 88.4V90M158 88.4V90", INK, 2f)
        }
        EyeStyle.BRIGHT -> {
            // Tall bright eyes: white, a slate-blue iris, a dark pupil and a highlight, under a bold lash line.
            ArtPainter.fill(c, ellipse(144.2f, 88.6f, 2.9f, 3.8f), Argb.hex("f8f4ec"))
            ArtPainter.fill(c, ellipse(157.8f, 88.6f, 2.9f, 3.8f), Argb.hex("f8f4ec"))
            ArtPainter.fill(c, ellipse(144.6f, 89.3f, 2.2f, 3f), Argb.hex("56688f"))
            ArtPainter.fill(c, ellipse(157.4f, 89.3f, 2.2f, 3f), Argb.hex("56688f"))
            ArtPainter.fill(c, ellipse(144.6f, 89.8f, 1.1f, 1.8f), Argb.hex("1f2638"))
            ArtPainter.fill(c, ellipse(157.4f, 89.8f, 1.1f, 1.8f), Argb.hex("1f2638"))
            ArtPainter.circle(c, 145.3f, 88f, 0.9f, Argb.hex("ffffff")); ArtPainter.circle(c, 158.1f, 88f, 0.9f, Argb.hex("ffffff"))
            ArtPainter.stroke(c, "M140.6 86.4Q144 83.6 147.8 85.8M154.2 85.8Q158 83.6 161.4 86.4", INK, 2f)
            lash(86.4f)
        }
    }
}

/** The face with the hood lowered: hair, ears, face, features and a cowl gathered round the shoulders. */
private fun drawHead(c: Canvas, a: Appearance, hoodColor: Int, hoodTrim: Int?) {
    val skin = skinColor(a.skin)
    val hair = hairColor(a.hairColor)
    val female = a.body == BodyType.FEMALE
    drawHairBack(c, a.hair, hair)
    val cowl = "M118 124Q116 106 136 104Q151 112 166 104Q186 106 184 124Q170 116 151 122Q132 116 118 124Z"
    ArtPainter.fill(c, cowl, hoodColor)
    ArtPainter.stroke(c, cowl, INK, 1.8f, 0.75f)
    // Neck, with a little shadow under the jaw.
    ArtPainter.fill(c, "M144 100H158V116H144Z", skin)
    ArtPainter.fill(c, "M144 108Q151 112 158 108V116H144Z", INK, 0.18f)
    if (a.ears == EarShape.POINTED) {
        listOf("M136 82L121 70L134 96Z", "M166 82L181 70L168 96Z").forEach { ArtPainter.fill(c, it, skin); ArtPainter.stroke(c, it, INK, 1.4f, 0.7f) }
    } else {
        listOf(ellipse(133.5f, 88f, 3.5f, 6f), ellipse(168.5f, 88f, 3.5f, 6f)).forEach { ArtPainter.fill(c, it, skin); ArtPainter.stroke(c, it, INK, 1.4f, 0.7f) }
    }
    c.save()
    if (female) c.scale(0.94f, 1f, 151f, 0f)
    val face = facePath(a.face)
    ArtPainter.fill(c, face, skin)
    ArtPainter.stroke(c, face, INK, 1.6f, 0.7f)
    c.restore()
    // Brows in the hair colour, shaped to the eyes.
    val brow = when (a.eyes) {
        EyeStyle.STERN -> "M139.5 82L147.5 83.5M154.5 83.5L162.5 82"
        EyeStyle.KEEN -> "M140 82.5L147.5 82M154.5 82L162 82.5"
        else -> "M140 81.5L147 80.5M155 80.5L162 81.5"
    }
    ArtPainter.stroke(c, brow, hair, if (female) 1.4f else 2.2f)
    drawEyes(c, a.eyes, female)
    ArtPainter.stroke(c, "M151 90L149 96H152", INK, 1.1f, 0.4f)
    if (a.eyes == EyeStyle.BRIGHT) ArtPainter.stroke(c, "M146.5 100.8Q151 104.6 155.5 100.8", INK, 1.4f, 0.7f)
    else ArtPainter.stroke(c, if (female) "M147.5 101.5Q151 103.5 154.5 101.5" else "M147.5 101.5Q151 102.5 154.5 101.5", INK, 1.3f, if (female) 0.65f else 0.5f)
    if (female) { ArtPainter.circle(c, 141f, 95f, 2.5f, Argb.hex("d9734a"), 0.18f); ArtPainter.circle(c, 161f, 95f, 2.5f, Argb.hex("d9734a"), 0.18f) }
    drawHairFront(c, a.hair, hair)
    ArtPainter.stroke(c, "M120 122Q151 130 182 122", hoodTrim ?: Argb.hex("e6c277"), if (hoodTrim != null) 2.5f else 1.6f, if (hoodTrim != null) 0.9f else 0.6f)
}

// ---------------------------------------------------------------------------
// Monsters: one silhouette per evolution line, colored by type, with
// features added at each stage (gem, horns, halo) so evolutions look stronger.
// ---------------------------------------------------------------------------

private enum class Role { BODY, LIGHT, DARK, ACCENT, EYE, WOOD, TONGUE, SKIN, WING }

private class Part(val d: String, val role: Role, val stroke: Float = 0f)

private class Shape(val parts: List<Part>, val headX: Float, val headY: Float, val headR: Float)

private fun f(d: String, r: Role) = Part(d, r)
private fun s(d: String, r: Role, w: Float) = Part(d, r, w)

private val CAT = Shape(
    listOf(
        s("M138 172Q178 156 166 112", Role.BODY, 11f),
        f("M160 120Q170 104 176 116Q172 126 162 124Z", Role.LIGHT),
        f("M60 182Q54 124 100 114Q146 124 140 182Z", Role.BODY),
        f("M84 182Q86 142 100 136Q114 142 116 182Z", Role.LIGHT),
        f("M70 74L74 38L98 62Z", Role.BODY), f("M130 74L126 38L102 62Z", Role.BODY),
        f("M76 66L78 48L90 60Z", Role.DARK), f("M124 66L122 48L110 60Z", Role.DARK),
        f("M64 90A36 34 0 1 1 136 90A36 34 0 1 1 64 90Z", Role.BODY),
        f("M88 100Q100 94 112 100Q110 114 100 116Q90 114 88 100Z", Role.LIGHT),
        f("M96 100H104L100 105Z", Role.DARK),
        f("M78 86Q86 77 94 86Q86 92 78 86Z", Role.EYE), f("M106 86Q114 77 122 86Q114 92 106 86Z", Role.EYE),
        s("M86 82V89M114 82V89", Role.DARK, 3f),
        s("M70 102L84 104M70 110L84 108M130 102L116 104M130 110L116 108", Role.DARK, 2f),
        f("M72 180Q80 170 90 180Z", Role.LIGHT), f("M110 180Q120 170 128 180Z", Role.LIGHT),
    ),
    100f, 90f, 35f,
)

private val MOUSE = Shape(
    listOf(
        s("M140 170Q184 168 178 134Q174 116 188 104", Role.BODY, 5f),
        f("M58 182Q50 130 100 122Q150 130 142 182Z", Role.BODY),
        f("M82 182Q86 146 100 142Q114 146 118 182Z", Role.LIGHT),
        f("M50 64A20 20 0 1 1 90 64A20 20 0 1 1 50 64Z", Role.BODY),
        f("M110 64A20 20 0 1 1 150 64A20 20 0 1 1 110 64Z", Role.BODY),
        f("M58 64A12 12 0 1 1 82 64A12 12 0 1 1 58 64Z", Role.LIGHT),
        f("M118 64A12 12 0 1 1 142 64A12 12 0 1 1 118 64Z", Role.LIGHT),
        f("M68 98A32 30 0 1 1 132 98A32 30 0 1 1 68 98Z", Role.BODY),
        f("M82 94A6 6 0 1 1 94 94A6 6 0 1 1 82 94Z", Role.EYE),
        f("M106 94A6 6 0 1 1 118 94A6 6 0 1 1 106 94Z", Role.EYE),
        f("M96 108A4 4 0 1 1 104 108A4 4 0 1 1 96 108Z", Role.ACCENT),
        s("M74 108L88 110M74 116L88 114M126 108L112 110M126 116L112 114", Role.DARK, 2f),
    ),
    100f, 98f, 31f,
)

private val BIRD = Shape(
    listOf(
        f("M64 132Q26 138 36 172Q58 166 68 150Z", Role.LIGHT),
        f("M136 132Q174 138 164 172Q142 166 132 150Z", Role.LIGHT),
        f("M60 168Q50 104 100 92Q150 104 140 168Q100 190 60 168Z", Role.BODY),
        f("M78 170Q80 136 100 130Q120 136 122 170Q100 182 78 170Z", Role.LIGHT),
        f("M94 96Q88 74 100 64Q106 80 106 96Z", Role.ACCENT),
        f("M78 116A7 7 0 1 1 92 116A7 7 0 1 1 78 116Z", Role.EYE),
        f("M108 116A7 7 0 1 1 122 116A7 7 0 1 1 108 116Z", Role.EYE),
        f("M83 117A3 3 0 1 1 89 117A3 3 0 1 1 83 117Z", Role.DARK),
        f("M111 117A3 3 0 1 1 117 117A3 3 0 1 1 111 117Z", Role.DARK),
        f("M90 126L100 142L110 126Z", Role.ACCENT),
        s("M84 176V186M116 176V186", Role.ACCENT, 4f),
    ),
    100f, 116f, 34f,
)

private val FISH = Shape(
    listOf(
        f("M136 120L178 92L170 124L178 158Z", Role.LIGHT),
        f("M78 92Q98 60 124 98Z", Role.LIGHT),
        f("M86 150Q96 172 112 148Z", Role.LIGHT),
        f("M30 124Q72 70 138 104Q160 120 138 140Q72 176 30 124Z", Role.BODY),
        f("M44 134Q80 156 132 136Q90 168 44 134Z", Role.LIGHT),
        s("M70 104Q60 124 70 144", Role.DARK, 4f),
        s("M88 110Q96 118 88 126M104 110Q112 118 104 126M96 126Q104 134 96 142", Role.DARK, 2f),
        f("M44 116A8 8 0 1 1 60 116A8 8 0 1 1 44 116Z", Role.EYE),
        f("M49 117A3 3 0 1 1 55 117A3 3 0 1 1 49 117Z", Role.DARK),
    ),
    62f, 112f, 26f,
)

private val BUG = Shape(
    listOf(
        s("M60 140L40 132M58 156L36 158M62 170L44 180M140 140L160 132M142 156L164 158M138 170L156 180", Role.DARK, 5f),
        f("M56 178Q48 118 100 112Q152 118 144 178Z", Role.BODY),
        s("M58 140Q100 128 142 140M56 158Q100 148 144 158", Role.DARK, 5f),
        s("M88 70Q80 46 68 38M112 70Q120 46 132 38", Role.DARK, 4f),
        f("M63 38A5 5 0 1 1 73 38A5 5 0 1 1 63 38Z", Role.ACCENT),
        f("M127 38A5 5 0 1 1 137 38A5 5 0 1 1 127 38Z", Role.ACCENT),
        f("M70 92A30 28 0 1 1 130 92A30 28 0 1 1 70 92Z", Role.BODY),
        f("M79 90A9 9 0 1 1 97 90A9 9 0 1 1 79 90Z", Role.EYE),
        f("M103 90A9 9 0 1 1 121 90A9 9 0 1 1 103 90Z", Role.EYE),
        f("M84 91A4 4 0 1 1 92 91A4 4 0 1 1 84 91Z", Role.DARK),
        f("M108 91A4 4 0 1 1 116 91A4 4 0 1 1 108 91Z", Role.DARK),
        f("M92 110L96 120L100 112L104 120L108 110Z", Role.DARK),
    ),
    100f, 92f, 30f,
)

private val WISP = Shape(
    listOf(
        f("M40 120Q36 100 48 92Q46 108 54 116Z", Role.LIGHT),
        f("M160 120Q164 100 152 92Q154 108 146 116Z", Role.LIGHT),
        f("M58 174Q64 160 70 174Q78 160 86 176Q94 160 100 176Q106 160 114 176Q122 160 130 174Q136 160 142 174L142 102Q142 54 100 54Q58 54 58 102Z", Role.BODY),
        f("M70 96Q100 76 130 96Q128 128 100 132Q72 128 70 96Z", Role.DARK),
        f("M78 96L96 102L92 110L80 106Z", Role.EYE),
        f("M122 96L104 102L108 110L120 106Z", Role.EYE),
        s("M90 120Q100 126 110 120", Role.ACCENT, 3f),
    ),
    100f, 96f, 36f,
)

/** A wolf cub: pricked ears, fluffy cheeks and chest, a bushy tail. */
private val HOUND = Shape(
    listOf(
        f("M128 178Q172 174 174 140Q174 118 160 108Q166 134 152 150Q142 160 128 162Z", Role.BODY),
        f("M160 108Q180 114 175 138Q168 124 158 120Z", Role.LIGHT),
        f("M64 184Q60 132 100 122Q140 132 136 184Z", Role.BODY),
        f("M84 132L100 128L116 132L112 144L117 152L107 160L100 168L93 160L83 152L88 144Z", Role.LIGHT),
        f("M70 78L64 38L94 62Z", Role.BODY),
        f("M130 78L136 38L106 62Z", Role.BODY),
        f("M72 70L69 50L86 63Z", Role.LIGHT),
        f("M128 70L131 50L114 63Z", Role.LIGHT),
        f("M64 88Q66 58 100 54Q134 58 136 88L146 98L134 102L130 112Q118 124 100 126Q82 124 70 112L66 102L54 98Z", Role.BODY),
        f("M58 98L68 96L68 106Z", Role.LIGHT),
        f("M142 98L132 96L132 106Z", Role.LIGHT),
        f("M84 98Q100 88 116 98L112 115Q100 123 88 115Z", Role.LIGHT),
        f("M93 99Q100 94 107 99L104 105H96Z", Role.DARK),
        s("M100 105V110M93 112Q100 117 107 112", Role.DARK, 2f),
        f("M75 84Q84 74 93 84Q84 92 75 84Z", Role.EYE),
        f("M107 84Q116 74 125 84Q116 92 107 84Z", Role.EYE),
        f("M81 84A3.5 3.5 0 1 1 88 84A3.5 3.5 0 1 1 81 84Z", Role.DARK),
        f("M112 84A3.5 3.5 0 1 1 119 84A3.5 3.5 0 1 1 112 84Z", Role.DARK),
        f("M70 182Q80 172 90 182Z", Role.LIGHT),
        f("M110 182Q120 172 130 182Z", Role.LIGHT),
    ),
    100f, 88f, 36f,
)

private val MIMIC = Shape(
    listOf(
        f("M48 120H152V182H48Z", Role.WOOD),
        f("M50 122H150V136H50Z", Role.DARK),
        f("M90 128Q100 152 112 128Z", Role.TONGUE),
        f("M52 122L58 132L64 122L70 132L76 122L82 132L88 122L94 132L100 122L106 132L112 122L118 132L124 122L130 132L136 122L142 132L148 122Z", Role.EYE),
        f("M46 116Q100 66 154 116V122H46Z", Role.WOOD),
        s("M70 86V182M130 86V182", Role.ACCENT, 6f),
        s("M48 152H152", Role.ACCENT, 5f),
        f("M94 142H106V158H94Z", Role.ACCENT),
        f("M76 100L92 104L88 110Z", Role.LIGHT),
        f("M124 100L108 104L112 110Z", Role.LIGHT),
    ),
    100f, 100f, 30f,
)

private val FAIRY = Shape(
    listOf(
        f("M96 110Q50 60 40 100Q50 128 96 118Z", Role.WING),
        f("M104 110Q150 60 160 100Q150 128 104 118Z", Role.WING),
        f("M96 122Q60 150 64 168Q84 166 98 128Z", Role.WING),
        f("M104 122Q140 150 136 168Q116 166 102 128Z", Role.WING),
        f("M84 120L68 178H132L116 120Z", Role.BODY),
        f("M88 104H112L116 124H84Z", Role.BODY),
        f("M84 86A16 16 0 1 1 116 86A16 16 0 1 1 84 86Z", Role.SKIN),
        f("M82 84Q84 64 100 64Q118 64 118 84Q110 74 100 76Q90 74 82 84Z", Role.ACCENT),
        f("M92 88A2 2 0 1 1 96 88A2 2 0 1 1 92 88Z", Role.DARK),
        f("M104 88A2 2 0 1 1 108 88A2 2 0 1 1 104 88Z", Role.DARK),
        s("M118 130L140 104", Role.ACCENT, 3f),
        f("M140 96L143 103L150 104L144 108L146 115L140 111L134 115L136 108L130 104L137 103Z", Role.EYE),
    ),
    100f, 86f, 16f,
)

private val SLIME = Shape(
    listOf(
        f("M60 176Q56 192 66 192Q74 188 72 176Z", Role.BODY),
        f("M128 178Q126 190 134 190Q140 186 138 176Z", Role.BODY),
        f("M44 180Q38 122 100 94Q162 122 156 180Q100 194 44 180Z", Role.BODY),
        f("M90 100Q100 70 110 100Z", Role.BODY),
        f("M62 140Q68 114 90 104Q76 122 72 146Z", Role.LIGHT),
        f("M126 152A5 5 0 1 1 136 152A5 5 0 1 1 126 152Z", Role.LIGHT),
        f("M116 170A3 3 0 1 1 122 170A3 3 0 1 1 116 170Z", Role.LIGHT),
        f("M72 134A10 12 0 1 1 92 134A10 12 0 1 1 72 134Z", Role.EYE),
        f("M108 134A10 12 0 1 1 128 134A10 12 0 1 1 108 134Z", Role.EYE),
        f("M78 136A4 5 0 1 1 86 136A4 5 0 1 1 78 136Z", Role.DARK),
        f("M114 136A4 5 0 1 1 122 136A4 5 0 1 1 114 136Z", Role.DARK),
        s("M90 156Q100 166 110 156", Role.DARK, 3f),
    ),
    100f, 126f, 34f,
)

private val GOLEM = Shape(
    listOf(
        f("M66 186L70 152H92L94 186Z", Role.DARK),
        f("M106 186L108 152H130L134 186Z", Role.DARK),
        f("M28 156L34 114L56 104L64 138L54 164L34 168Z", Role.BODY),
        f("M172 156L166 114L144 104L136 138L146 164L166 168Z", Role.BODY),
        f("M26 160L36 148L56 150L56 168L34 172Z", Role.DARK),
        f("M174 160L164 148L144 150L144 168L166 172Z", Role.DARK),
        f("M52 158L60 106L100 94L140 106L148 158L118 172H82Z", Role.BODY),
        s("M74 116L86 132L78 150M126 114L116 130L124 148", Role.DARK, 2.5f),
        f("M90 128L100 114L110 128L100 144Z", Role.LIGHT),
        f("M64 110L74 106L76 116Z", Role.LIGHT),
        f("M132 140L140 136L142 146Z", Role.LIGHT),
        f("M78 100L82 70L100 60L118 70L122 100L100 108Z", Role.BODY),
        f("M86 80H97V88H86Z", Role.EYE),
        f("M103 80H114V88H103Z", Role.EYE),
        s("M92 96H108", Role.DARK, 2.5f),
    ),
    100f, 84f, 22f,
)

private val THUNDERBIRD = Shape(
    listOf(
        f("M96 122Q60 84 22 80Q36 100 30 108Q46 108 50 118Q36 126 40 134Q66 128 90 142Z", Role.BODY),
        f("M104 122Q140 84 178 80Q164 100 170 108Q154 108 150 118Q164 126 160 134Q134 128 110 142Z", Role.BODY),
        s("M30 108L50 118M40 134L62 130M170 108L150 118M160 134L138 130", Role.DARK, 2.5f),
        f("M88 166L78 190L100 178L122 190L112 166Z", Role.DARK),
        f("M78 166Q72 122 100 106Q128 122 122 166Q100 178 78 166Z", Role.BODY),
        f("M88 164Q88 136 100 128Q112 136 112 164Q100 172 88 164Z", Role.LIGHT),
        f("M80 96A20 20 0 1 1 120 96A20 20 0 1 1 80 96Z", Role.BODY),
        f("M95 78L103 52L101 68L114 60L105 80Z", Role.ACCENT),
        f("M93 102L107 102L100 117Z", Role.ACCENT),
        f("M83 90L97 95L86 100Z", Role.EYE),
        f("M117 90L103 95L114 100Z", Role.EYE),
        s("M92 176V186M108 176V186", Role.ACCENT, 4f),
    ),
    100f, 94f, 20f,
)

private val TURTLE = Shape(
    listOf(
        f("M48 178Q42 160 58 156L72 170Q66 186 48 178Z", Role.LIGHT),
        f("M152 178Q158 160 142 156L128 170Q134 186 152 178Z", Role.LIGHT),
        f("M42 166Q46 102 100 94Q154 102 158 166Z", Role.BODY),
        s("M100 98V132M66 118L100 132L134 118M56 148L78 140M144 148L122 140", Role.DARK, 2.5f),
        f("M38 164H162Q162 176 150 178H50Q38 176 38 164Z", Role.DARK),
        f("M76 150A24 21 0 1 1 124 150A24 21 0 1 1 76 150Z", Role.LIGHT),
        f("M85 146A6 6 0 1 1 97 146A6 6 0 1 1 85 146Z", Role.EYE),
        f("M103 146A6 6 0 1 1 115 146A6 6 0 1 1 103 146Z", Role.EYE),
        f("M88 147A3 3 0 1 1 94 147A3 3 0 1 1 88 147Z", Role.DARK),
        f("M106 147A3 3 0 1 1 112 147A3 3 0 1 1 106 147Z", Role.DARK),
        s("M93 160Q100 165 107 160", Role.DARK, 2.5f),
    ),
    100f, 120f, 24f,
)

private val IMP = Shape(
    listOf(
        f("M78 124Q44 86 28 100Q40 108 34 118Q48 116 50 128Q60 122 72 136Z", Role.DARK),
        f("M122 124Q156 86 172 100Q160 108 166 118Q152 116 150 128Q140 122 128 136Z", Role.DARK),
        s("M120 172Q158 176 150 138", Role.DARK, 4f),
        f("M142 142L150 126L158 142L150 137Z", Role.DARK),
        f("M74 184Q70 138 100 128Q130 138 126 184Z", Role.BODY),
        f("M88 182Q88 152 100 146Q112 152 112 182Z", Role.LIGHT),
        f("M68 100L46 90L66 114Z", Role.BODY),
        f("M132 100L154 90L134 114Z", Role.BODY),
        f("M74 84L68 58L88 74Z", Role.DARK),
        f("M126 84L132 58L112 74Z", Role.DARK),
        f("M68 100A32 30 0 1 1 132 100A32 30 0 1 1 68 100Z", Role.BODY),
        f("M80 98Q88 89 97 100Q88 105 80 98Z", Role.EYE),
        f("M120 98Q112 89 103 100Q112 105 120 98Z", Role.EYE),
        f("M86 112Q100 126 114 112Q100 119 86 112Z", Role.DARK),
        f("M91 114L94 120L97 115Z", Role.EYE),
        f("M103 115L106 120L109 114Z", Role.EYE),
    ),
    100f, 100f, 30f,
)

// Starter lines: a lightning stag, a fire drake and a sea serpent.
private val STAG = Shape(
    listOf(
        s("M80 150L76 186M94 152L92 186M110 152L112 186M124 150L128 186", Role.DARK, 5f),
        f("M64 134L52 124L60 144Z", Role.LIGHT),
        f("M64 150Q60 118 96 114Q132 112 138 140Q138 160 116 162H84Q64 162 64 150Z", Role.BODY),
        f("M80 156Q98 146 122 154Q112 162 96 162Q84 162 80 156Z", Role.LIGHT),
        f("M86 128A4 4 0 1 1 94 128A4 4 0 1 1 86 128Z", Role.LIGHT),
        f("M100 134A3.5 3.5 0 1 1 107 134A3.5 3.5 0 1 1 100 134Z", Role.LIGHT),
        f("M112 124L120 96L136 98L132 128Z", Role.BODY),
        f("M118 98Q122 76 140 78Q154 82 152 96L146 104Q134 108 124 106Z", Role.BODY),
        f("M145 95Q156 97 152 106L143 104Z", Role.LIGHT),
        f("M126 84L114 72L130 79Z", Role.BODY),
        f("M133 88A4 4 0 1 1 141 88A4 4 0 1 1 133 88Z", Role.EYE),
        s("M132 78L128 58L136 50M128 58L118 48M138 80L146 60L156 54M146 60L144 46", Role.ACCENT, 3.5f),
    ),
    140f, 90f, 15f,
)

private val DRAKE = Shape(
    listOf(
        f("M80 122Q40 82 28 100Q42 104 36 116Q50 114 52 126Q64 120 76 136Z", Role.DARK),
        f("M120 122Q160 82 172 100Q158 104 164 116Q150 114 148 126Q136 120 124 136Z", Role.DARK),
        s("M120 172Q160 180 158 148", Role.BODY, 9f),
        f("M152 150Q150 132 160 126Q160 140 166 146Q164 154 156 156Z", Role.ACCENT),
        f("M70 184Q64 136 100 124Q136 136 130 184Z", Role.BODY),
        f("M86 182Q86 146 100 140Q114 146 114 182Z", Role.LIGHT),
        s("M90 154H110M88 168H112", Role.DARK, 2f),
        f("M68 186Q70 174 84 176L86 186Z", Role.DARK),
        f("M132 186Q130 174 116 176L114 186Z", Role.DARK),
        f("M78 74L70 52L88 68Z", Role.ACCENT),
        f("M122 74L130 52L112 68Z", Role.ACCENT),
        f("M72 96Q72 66 100 64Q128 66 128 96Q126 116 100 120Q74 116 72 96Z", Role.BODY),
        f("M86 104Q100 98 114 104Q112 116 100 118Q88 116 86 104Z", Role.LIGHT),
        f("M95 108A1.8 1.8 0 1 1 98.6 108A1.8 1.8 0 1 1 95 108Z", Role.DARK),
        f("M101.4 108A1.8 1.8 0 1 1 105 108A1.8 1.8 0 1 1 101.4 108Z", Role.DARK),
        f("M80 90Q88 82 96 90Q88 95 80 90Z", Role.EYE),
        f("M120 90Q112 82 104 90Q112 95 120 90Z", Role.EYE),
        s("M88 86V93M112 86V93", Role.DARK, 2.5f),
    ),
    100f, 90f, 28f,
)

private val SERPENT = Shape(
    listOf(
        f("M100 186Q100 160 128 158Q156 158 158 176Q158 188 140 188Z", Role.DARK),
        f("M150 168L170 158L158 176Z", Role.WING),
        f("M44 184Q40 156 76 152Q112 150 116 170Q118 186 90 188H56Q44 188 44 184Z", Role.BODY),
        f("M58 162L40 148L64 154Z", Role.WING),
        s("M58 174Q68 168 78 174M82 178Q92 172 102 178", Role.DARK, 2f),
        f("M96 162Q84 122 104 92L124 98Q112 126 120 162Z", Role.BODY),
        f("M104 158Q98 126 110 100L116 102Q108 128 112 158Z", Role.LIGHT),
        f("M98 84Q86 62 104 50Q104 64 112 66Q110 52 124 48Q120 62 130 64Z", Role.WING),
        f("M96 96Q92 70 116 64Q140 62 146 80Q148 92 132 98Q114 104 96 96Z", Role.BODY),
        f("M120 92Q136 90 146 82Q146 94 132 98Q124 100 120 92Z", Role.LIGHT),
        f("M117 77Q124 70 131 77Q124 82 117 77Z", Role.EYE),
        s("M124 74V80", Role.DARK, 2f),
    ),
    118f, 80f, 22f,
)

// Earth: a mossy bear (the fourth starter) and a walking tree.
private val BEAR = Shape(
    listOf(
        f("M62 66A13 13 0 1 1 88 66A13 13 0 1 1 62 66Z", Role.BODY),
        f("M112 66A13 13 0 1 1 138 66A13 13 0 1 1 112 66Z", Role.BODY),
        f("M69 66A6 6 0 1 1 81 66A6 6 0 1 1 69 66Z", Role.LIGHT),
        f("M119 66A6 6 0 1 1 131 66A6 6 0 1 1 119 66Z", Role.LIGHT),
        f("M54 184Q46 128 100 116Q154 128 146 184Z", Role.BODY),
        f("M74 184Q74 146 100 140Q126 146 126 184Z", Role.LIGHT),
        f("M58 142Q66 126 82 128Q72 138 62 148Z", Role.LIGHT),
        f("M142 142Q134 126 118 128Q128 138 138 148Z", Role.LIGHT),
        f("M52 160Q44 176 58 184L72 178Q64 168 66 156Z", Role.DARK),
        f("M148 160Q156 176 142 184L128 178Q136 168 134 156Z", Role.DARK),
        f("M70 186A12 7 0 1 1 94 186A12 7 0 1 1 70 186Z", Role.DARK),
        f("M106 186A12 7 0 1 1 130 186A12 7 0 1 1 106 186Z", Role.DARK),
        f("M62 92A38 34 0 1 1 138 92A38 34 0 1 1 62 92Z", Role.BODY),
        f("M84 102A16 13 0 1 1 116 102A16 13 0 1 1 84 102Z", Role.LIGHT),
        f("M94 96Q100 92 106 96Q104 102 100 103Q96 102 94 96Z", Role.DARK),
        s("M100 103V108M94 110Q100 113 106 110", Role.DARK, 2f),
        f("M78 84A4.5 4.5 0 1 1 87 84A4.5 4.5 0 1 1 78 84Z", Role.EYE),
        f("M113 84A4.5 4.5 0 1 1 122 84A4.5 4.5 0 1 1 113 84Z", Role.EYE),
        s("M100 60V54", Role.WOOD, 2f),
        f("M100 56Q94 42 104 36Q110 48 100 56Z", Role.LIGHT),
    ),
    100f, 92f, 36f,
)

private val TREE = Shape(
    listOf(
        f("M66 186Q70 172 84 170L88 186Z", Role.WOOD),
        f("M134 186Q130 172 116 170L112 186Z", Role.WOOD),
        s("M92 186Q94 176 100 172Q106 176 108 186", Role.WOOD, 4f),
        f("M76 176Q74 128 82 110H118Q126 128 124 176Z", Role.WOOD),
        s("M88 120Q86 140 90 168M112 122Q114 146 108 170", Role.DARK, 2f),
        s("M80 130Q60 122 48 104M120 130Q140 122 152 104", Role.WOOD, 7f),
        f("M34 100A15 11 0 1 1 64 100A15 11 0 1 1 34 100Z", Role.BODY),
        f("M136 100A15 11 0 1 1 166 100A15 11 0 1 1 136 100Z", Role.BODY),
        f("M52 82Q48 50 76 44Q86 26 104 30Q124 26 132 46Q156 52 150 80Q146 96 124 96H76Q54 96 52 82Z", Role.BODY),
        f("M70 60Q80 50 92 56Q84 66 72 66Z", Role.LIGHT),
        f("M112 50Q124 44 132 54Q122 60 112 58Z", Role.LIGHT),
        f("M88 132A4 5 0 1 1 96 132A4 5 0 1 1 88 132Z", Role.EYE),
        f("M104 132A4 5 0 1 1 112 132A4 5 0 1 1 104 132Z", Role.EYE),
        s("M93 148Q100 152 107 148", Role.DARK, 2.5f),
    ),
    100f, 64f, 34f,
)

private fun shapeFor(sp: Species): Shape = when {
    sp.id == "mimic" -> MIMIC
    sp.id == "prism_fairy" -> FAIRY
    sp.family.contains("Hound") -> HOUND
    sp.family.startsWith("Emberkit") -> CAT
    sp.family.startsWith("Zapmouse") -> MOUSE
    sp.family.startsWith("Fluffchick") -> BIRD
    sp.family.startsWith("Bubblefin") -> FISH
    sp.family.startsWith("Toxbug") -> BUG
    sp.family.startsWith("Gloomwisp") -> WISP
    sp.family.startsWith("Mosscub") -> BEAR
    sp.family.startsWith("Twiglet") -> TREE
    sp.family.startsWith("Voltfawn") -> STAG
    sp.family.startsWith("Cindrake") -> DRAKE
    sp.family.startsWith("Drizzlet") -> SERPENT
    sp.family.startsWith("Goopling") -> SLIME
    sp.family.startsWith("Pebblit") -> GOLEM
    sp.family.startsWith("Zipwing") -> THUNDERBIRD
    sp.family.startsWith("Shellsnap") -> TURTLE
    sp.family.startsWith("Impling") -> IMP
    else -> HOUND
}

private fun roleColor(r: Role, p: TypePalette): Int = when (r) {
    Role.BODY -> p.base
    Role.LIGHT -> p.light
    Role.DARK -> p.dark
    Role.ACCENT -> GOLD
    Role.EYE -> EYE
    Role.WOOD -> Argb.hex("7a5236")
    Role.TONGUE -> Argb.hex("c9536b")
    Role.SKIN -> Argb.hex("f2dcc2")
    Role.WING -> p.light
}

private fun fmt(v: Float) = String.format(Locale.US, "%.1f", v)

/** A shiny's colors: the type palette turned around the color wheel and brightened. */
private fun shinyColor(color: Int): Int {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(color, hsv)
    hsv[0] = (hsv[0] + 150f) % 360f
    hsv[1] = (hsv[1] * 1.15f).coerceAtMost(1f)
    hsv[2] = (hsv[2] * 1.08f).coerceAtMost(1f)
    return android.graphics.Color.HSVToColor(android.graphics.Color.alpha(color), hsv)
}

private fun shinyPalette(p: TypePalette) = TypePalette(shinyColor(p.base), shinyColor(p.light), shinyColor(p.dark))

/** Twinkling stars around a shiny, drawn in a 200x200 box. */
private fun drawShinySparkles(c: Canvas) {
    val star = { x: Float, y: Float, r: Float, color: Int ->
        ArtPainter.fill(
            c,
            "M${fmt(x)} ${fmt(y - r)}L${fmt(x + r * 0.28f)} ${fmt(y - r * 0.28f)}L${fmt(x + r)} ${fmt(y)}L${fmt(x + r * 0.28f)} ${fmt(y + r * 0.28f)}" +
                "L${fmt(x)} ${fmt(y + r)}L${fmt(x - r * 0.28f)} ${fmt(y + r * 0.28f)}L${fmt(x - r)} ${fmt(y)}L${fmt(x - r * 0.28f)} ${fmt(y - r * 0.28f)}Z",
            color,
        )
    }
    ArtPainter.glow(c, 52f, 62f, 16f, 0xFFFFFFFF.toInt(), 0.6f)
    star(52f, 62f, 11f, 0xFFFFFFFF.toInt())
    star(152f, 96f, 8f, Argb.hex("fff0c2"))
    star(40f, 140f, 6f, Argb.hex("fff0c2"))
    star(160f, 52f, 5f, 0xFFFFFFFF.toInt())
}

/** Draws a monster into [w]x[h]. [dim] grays it out (fainted / locked); [shiny] uses its rare colors. */
internal fun drawMonster(c: Canvas, w: Float, h: Float, sp: Species, dim: Boolean = false, shiny: Boolean = false) {
    if (com.monsterquest.core.Mythic.inLine(sp.id)) {
        MythicArt.draw(c, w, h, sp, dim, shiny)
        return
    }
    if (sp.bossOnly) {
        drawLegendary(c, w, h, sp, dim, shiny)
        return
    }
    // Evolved forms (and every form of the newer lines) are whole creatures with their own artwork.
    val beast = Beasts.forSpecies(sp.id)
    c.save()
    // Crop to where the creature actually is, so it fills its frame (beasts spread wider).
    if (beast != null) ArtPainter.fitRegion(c, w, h, 2f, 0f, 196f, 196f) else ArtPainter.fitRegion(c, w, h, 22f, 28f, 156f, 166f)
    val p0 = palette(sp.element).let { if (shiny) shinyPalette(it) else it }
    val p = if (dim) TypePalette(Argb.hex("5d6866"), Argb.hex("8a9592"), Argb.hex("2a3331")) else p0
    val shape = shapeFor(sp)
    val final = sp.stages > 1 && sp.stage == sp.stages

    // How far along its line this form is: 0 = first form, 1 = final form.
    val power = if (sp.stages <= 1) 0f else (sp.stage - 1f) / (sp.stages - 1)
    if (!dim && sp.stage >= 2) {
        ArtPainter.glow(c, 100f, 115f, 60f + 25f * power, p.light, 0.2f + 0.2f * power)
        if (!ArtQuality.reduced) drawAura(c, sp.element, p, power)
    }
    if (!dim && sp.stage >= 3 && beast == null) drawSpiritWings(c, p, power, final)
    if (final && !dim) ArtPainter.ringStroke(c, 100f, 110f, 76f, GOLD, 2f, 0.4f)
    ArtPainter.fill(c, "M50 188A50 7 0 1 1 150 188A50 7 0 1 1 50 188Z", GROUND, 0.8f)
    if (!dim) ArtPainter.runeCircle(c, 100f, 188f, 66f, 10f, GOLD, 0.2f + 0.35f * power)

    // Bigger at each stage, anchored at the feet.
    val scale = when {
        beast != null -> 0.9f + 0.1f * power
        sp.stages <= 1 -> 1f
        else -> 0.84f + 0.16f * (sp.stage - 1) / (sp.stages - 1)
    }
    c.save()
    c.translate(100f, 186f)
    c.scale(scale, scale)
    c.translate(-100f, -186f)
    if (beast != null) {
        drawBeast(c, beast, p, dim, power)
        c.restore()
        finishMonster(c, dim, power, final, shiny)
        c.restore()
        return
    }

    val bodyShader = ArtPainter.linear(0f, 40f, 0f, 190f, p.base, Argb.darken(p.base, 0.35f))
    for (part in shape.parts) {
        val color = roleColor(part.role, p)
        if (part.stroke > 0f) {
            ArtPainter.stroke(c, part.d, color, part.stroke)
        } else if (part.role == Role.BODY) {
            ArtPainter.fill(c, part.d, bodyShader)
            // Engraved shading, like an illustration in an old book of legends.
            ArtPainter.hatch(c, part.d, p.dark, 0.22f)
        } else {
            ArtPainter.fill(c, part.d, color, if (part.role == Role.WING) 0.7f else 1f)
        }
        if (part.stroke == 0f && part.role != Role.EYE) ArtPainter.stroke(c, part.d, INK, 1.6f, 0.75f)
    }
    // Evolved monsters' eyes burn with an inner light.
    if (!dim && sp.stage >= 2) {
        for (part in shape.parts) {
            if (part.role != Role.EYE || part.stroke > 0f) continue
            val b = ArtPainter.bounds(part.d)
            ArtPainter.glow(c, b.centerX(), b.centerY(), maxOf(b.width(), b.height()) * (1.1f + power), p.light, 0.45f)
        }
    }

    val hx = shape.headX
    val hy = shape.headY
    val r = shape.headR
    // Stage 3+: horns (birds and fish rely on their crest, gem and halo instead).
    if (sp.stage >= 3 && shape !== FAIRY && shape !== MIMIC && shape !== BIRD && shape !== FISH && shape !== THUNDERBIRD && shape !== SLIME && shape !== TREE) {
        val horn = { side: Float ->
            val bx = hx + side * r * 0.45f
            val by = hy - r * 0.75f
            "M${fmt(bx - 6)} ${fmt(by)}Q${fmt(bx + side * r * 0.5f)} ${fmt(by - r * 0.9f)} ${fmt(bx + side * r * 0.15f)} ${fmt(by - r * 1.35f)}" +
                "Q${fmt(bx + side * 2)} ${fmt(by - r * 0.6f)} ${fmt(bx + 6)} ${fmt(by)}Z"
        }
        ArtPainter.fill(c, horn(-1f), GOLD)
        ArtPainter.fill(c, horn(1f), GOLD)
    }
    // Stage 2+: a gem on the forehead.
    if (sp.stage >= 2 && shape !== FAIRY && shape !== MIMIC) {
        val gx = hx
        val gy = hy - r * 0.55f
        val g = 6f + sp.stage
        ArtPainter.fill(c, "M${fmt(gx)} ${fmt(gy - g)}L${fmt(gx + g * 0.7f)} ${fmt(gy)}L${fmt(gx)} ${fmt(gy + g)}L${fmt(gx - g * 0.7f)} ${fmt(gy)}Z", GOLD)
        ArtPainter.fill(c, "M${fmt(gx)} ${fmt(gy - g * 0.5f)}L${fmt(gx + g * 0.35f)} ${fmt(gy)}L${fmt(gx)} ${fmt(gy + g * 0.5f)}L${fmt(gx - g * 0.35f)} ${fmt(gy)}Z", p.light)
    }
    // Final forms: a crown of light (or a halo for winged, finned and spirit shapes).
    if (final && !dim && shape !== MIMIC) {
        val top = hy - r * 1.05f
        if (sp.stage >= 3 && shape !== FAIRY && shape !== BIRD && shape !== FISH && shape !== WISP && shape !== THUNDERBIRD && shape !== SLIME && shape !== TREE) {
            ArtPainter.glow(c, hx, top - 18f, 22f, GOLD, 0.35f)
            ArtPainter.ringStroke(c, hx, top - 22f, 7f, GOLD, 2f, 0.9f)
        } else {
            val cw = r * 0.75f
            val crown = "M${fmt(hx - cw)} ${fmt(top)}L${fmt(hx - cw)} ${fmt(top - 10)}L${fmt(hx - cw * 0.5f)} ${fmt(top - 4)}" +
                "L${fmt(hx)} ${fmt(top - 14)}L${fmt(hx + cw * 0.5f)} ${fmt(top - 4)}L${fmt(hx + cw)} ${fmt(top - 10)}L${fmt(hx + cw)} ${fmt(top)}Z"
            ArtPainter.glow(c, hx, top - 6f, 20f, GOLD, 0.35f)
            ArtPainter.fill(c, crown, GOLD)
            ArtPainter.circle(c, hx, top - 6f, 2.2f, p.light)
        }
    }
    c.restore()
    finishMonster(c, dim, power, final, shiny)
    c.restore()
}

/** Mist at the feet, a final form's sparkles, and a shiny's stars. */
private fun finishMonster(c: Canvas, dim: Boolean, power: Float, final: Boolean, shiny: Boolean) {
    if (!dim && !ArtQuality.reduced) {
        // Low mist curling around the feet.
        ArtPainter.fill(c, "M34 192Q50 180 72 188Q90 178 108 188Q128 178 146 188Q160 182 168 192Z", MIST, 0.08f + 0.06f * power)
    }

    if (final && !dim) {
        ArtPainter.fill(c, "M36 60l2 5 5 2-5 2-2 5-2-5-5-2 5-2z", GOLD)
        ArtPainter.fill(c, "M162 44l2 4 4 2-4 2-2 4-2-4-4-2 4-2z", GOLD)
        ArtPainter.circle(c, 164f, 150f, 2.5f, GOLD)
    }
    if (shiny && !dim) drawShinySparkles(c)
}

private val beastUnions = HashMap<BPart, android.graphics.Path>()

/** A part's shape: mirrored fills are merged with their reflection so no seam shows down the middle. */
private fun beastPath(part: BPart): android.graphics.Path {
    val m = part.mirrored ?: return ArtPainter.path(part.d)
    return beastUnions.getOrPut(part) {
        android.graphics.Path().apply { op(ArtPainter.path(part.d), ArtPainter.path(m), android.graphics.Path.Op.UNION) }
    }
}

private fun beastColor(r: BRole, p: TypePalette, dim: Boolean): Int = when (r) {
    BRole.BODY -> p.base
    BRole.LIGHT, BRole.WING -> p.light
    BRole.DARK -> p.dark
    BRole.BONE -> if (dim) Argb.hex("9aa3a1") else Argb.hex("efe4c8")
    BRole.MAW -> Argb.hex("2a0a0c")
    BRole.EYE -> if (dim) Argb.hex("b8c1be") else Argb.hex("ffd54a")
    BRole.ACCENT -> if (dim) Argb.hex("9aa3a1") else GOLD
    BRole.TONGUE -> Argb.hex("c9536b")
    BRole.WOOD -> if (dim) Argb.hex("4b4f4d") else Argb.hex("6b4a30")
}

/** Draws an evolved monster's own design (see [Beasts]) in its type's colors. */
private fun drawBeast(c: Canvas, parts: List<BPart>, p: TypePalette, dim: Boolean, power: Float) {
    val bodyShader = ArtPainter.linear(0f, 20f, 0f, 190f, p.base, Argb.darken(p.base, 0.4f))
    val woodShader = ArtPainter.linear(0f, 40f, 0f, 190f, beastColor(BRole.WOOD, p, dim), Argb.darken(beastColor(BRole.WOOD, p, dim), 0.35f))
    for (part in parts) {
        val color = beastColor(part.role, p, dim)
        if (part.stroke > 0f) {
            ArtPainter.stroke(c, part.d, color, part.stroke)
            part.mirrored?.let { ArtPainter.stroke(c, it, color, part.stroke) }
            continue
        }
        val shape = beastPath(part)
        when (part.role) {
            BRole.BODY -> {
                ArtPainter.fill(c, shape, bodyShader)
                ArtPainter.hatch(c, shape, p.dark, 0.22f)
            }
            BRole.WOOD -> {
                ArtPainter.fill(c, shape, woodShader)
                ArtPainter.hatch(c, shape, Argb.hex("2a1a10"), 0.3f, 4f)
            }
            BRole.WING -> {
                ArtPainter.fill(c, shape, color, 0.72f)
                ArtPainter.hatch(c, shape, p.dark, 0.18f, 5f)
            }
            BRole.EYE -> {
                // Eyes burn: a glow behind, the brighter the later the form.
                if (!dim) {
                    val b = android.graphics.RectF().also { shape.computeBounds(it, true) }
                    if (part.mirrored != null) {
                        val w = b.width()
                        // Two eyes: glow each half separately.
                        ArtPainter.glow(c, b.left + w * 0.2f, b.centerY(), 9f + 5f * power, p.light, 0.55f)
                        ArtPainter.glow(c, b.right - w * 0.2f, b.centerY(), 9f + 5f * power, p.light, 0.55f)
                    } else {
                        ArtPainter.glow(c, b.centerX(), b.centerY(), 10f + 6f * power, p.light, 0.55f)
                    }
                }
                ArtPainter.fill(c, shape, color)
            }
            else -> ArtPainter.fill(c, shape, color)
        }
        if (part.role != BRole.EYE) ArtPainter.stroke(c, shape, INK, 1.6f, 0.75f)
    }
}

/** Type-themed energy behind evolved monsters; grows with [power] (0..1). */
private fun drawAura(c: Canvas, e: Element, p: TypePalette, power: Float) {
    val a = 0.35f + 0.35f * power
    val spread = 1f + 0.25f * power
    c.save()
    c.translate(100f, 130f)
    c.scale(spread, spread)
    c.translate(-100f, -130f)
    when (e) {
        Element.FIRE -> {
            val flames = listOf(
                "M46 160Q34 120 56 92Q56 118 68 128Q62 108 74 86Q80 116 82 150Z",
                "M154 160Q166 120 144 92Q144 118 132 128Q138 108 126 86Q120 116 118 150Z",
                "M86 70Q92 48 100 34Q108 48 114 70Q106 62 100 72Q94 62 86 70Z",
            )
            flames.forEach { ArtPainter.fill(c, it, p.base, a) }
            flames.forEach { ArtPainter.fill(c, it, p.light, a * 0.4f) }
        }
        Element.ELECTRIC -> {
            ArtPainter.stroke(c, "M40 70L56 92L46 98L66 126M160 70L144 92L154 98L134 126M70 46L80 62L74 66L86 82M130 46L120 62L126 66L114 82", p.light, 3f, a + 0.2f)
            ArtPainter.stroke(c, "M40 70L56 92L46 98L66 126M160 70L144 92L154 98L134 126", p.base, 1.2f, a)
        }
        Element.WATER -> {
            ArtPainter.ringStroke(c, 100f, 120f, 62f, p.light, 2.5f, a)
            ArtPainter.ringStroke(c, 100f, 120f, 72f, p.base, 1.5f, a * 0.7f)
            listOf(40f to 90f, 160f to 96f, 58f to 56f, 146f to 52f).forEach { (x, y) ->
                ArtPainter.fill(c, "M$x ${y - 7}Q${x + 5} $y $x ${y + 5}Q${x - 5} $y $x ${y - 7}Z", p.light, a + 0.2f)
            }
        }
        Element.FLIGHT -> {
            ArtPainter.stroke(c, "M34 120Q40 80 80 66M166 120Q160 80 120 66M30 150Q46 140 54 150M170 150Q154 140 146 150", p.light, 3f, a + 0.1f)
            listOf(38f to 96f, 162f to 96f).forEach { (x, y) ->
                ArtPainter.fill(c, "M$x ${y - 10}Q${x + 6} $y $x ${y + 10}Q${x - 6} $y $x ${y - 10}Z", p.light, a)
            }
        }
        Element.GAS -> {
            listOf(Triple(44f, 140f, 14f), Triple(156f, 136f, 15f), Triple(58f, 96f, 10f), Triple(146f, 90f, 11f), Triple(100f, 52f, 9f)).forEach { (x, y, rr) ->
                ArtPainter.circle(c, x, y, rr, p.base, a * 0.6f)
                ArtPainter.circle(c, x + rr * 0.6f, y - rr * 0.3f, rr * 0.7f, p.light, a * 0.45f)
            }
        }
        Element.CORRUPT -> {
            ArtPainter.stroke(c, "M42 160Q30 120 52 100Q40 80 60 60M158 160Q170 120 148 100Q160 80 140 60", p.dark, 6f, a + 0.2f)
            ArtPainter.stroke(c, "M42 160Q30 120 52 100Q40 80 60 60M158 160Q170 120 148 100Q160 80 140 60", p.light, 1.5f, a)
            listOf(36f to 84f, 164f to 84f, 100f to 40f).forEach { (x, y) ->
                ArtPainter.fill(c, "M$x ${y - 6}L${x + 4} ${y}L$x ${y + 6}L${x - 4} ${y}Z", p.light, a + 0.2f)
            }
        }
        Element.EARTH -> {
            // Leaves drifting up and stones circling.
            listOf(Triple(40f, 110f, 20f), Triple(160f, 104f, -25f), Triple(56f, 64f, 40f), Triple(146f, 58f, -40f), Triple(100f, 36f, 10f)).forEach { (x, y, rot) ->
                c.save()
                c.rotate(rot, x, y)
                ArtPainter.fill(c, "M${x - 9} ${y}Q$x ${y - 9} ${x + 9} ${y}Q$x ${y + 9} ${x - 9} ${y}Z", p.light, a + 0.15f)
                ArtPainter.stroke(c, "M${x - 8} ${y}H${x + 8}", p.dark, 1f, a)
                c.restore()
            }
            ArtPainter.fill(c, "M30 160L38 150L46 158L40 166Z", p.dark, a + 0.2f)
            ArtPainter.fill(c, "M160 156L170 150L174 162L164 166Z", p.dark, a + 0.2f)
        }
        Element.NEUTRAL, Element.MYTHICAL -> {
            ArtPainter.stroke(c, "M100 30V46M100 194V180M30 120H44M170 120H156M50 70L60 80M150 70L140 80", p.light, 2.5f, a)
        }
    }
    c.restore()
}

/** Translucent spirit wings behind stage 3+ monsters; larger with [power]. */
private fun drawSpiritWings(c: Canvas, p: TypePalette, power: Float, final: Boolean) {
    val wing = "M100 128Q66 70 26 56Q40 84 34 96Q50 96 54 106Q38 112 36 124Q58 120 64 128Q52 138 54 148Q76 136 100 140Z"
    val scale = 0.8f + 0.25f * power
    for (side in listOf(1f, -1f)) {
        c.save()
        c.translate(100f, 130f)
        c.scale(side * scale, scale)
        c.translate(-100f, -130f)
        ArtPainter.fill(c, wing, p.light, if (final) 0.55f else 0.4f)
        ArtPainter.stroke(c, wing, if (final) GOLD else p.base, 1.5f, 0.8f)
        ArtPainter.stroke(c, "M100 130Q70 96 40 74M100 134Q74 116 48 108M100 138Q80 132 60 136", p.base, 1f, 0.5f)
        c.restore()
    }
}

// ---------------------------------------------------------------------------
// Legendaries: the six Questbound bosses.
// ---------------------------------------------------------------------------

private class LPart(val d: String, val fill: Int? = null, val stroke: Int? = null, val w: Float = 0f, val alpha: Float = 1f)

/** C = the monster's type color. */
private const val C = 1

private fun bossBody(index: Int, color: Int): List<LPart> {
    fun k(v: Int?) = if (v == C) color else v
    val raw: List<LPart> = when (index) {
        0 -> listOf(
            LPart("M170 97L145 65L133 24L155 53L180 73M230 97L255 65L267 24L245 53L220 73", stroke = C, w = 9f),
            LPart("M163 104L130 129L111 191L135 204L160 161L159 224L180 237L200 215L221 237L242 223L239 162L265 204L289 190L269 129L238 104L221 80H180Z", fill = C),
            LPart("M164 113L178 92H219L234 114L218 144H180Z", fill = Argb.hex("163538")),
            LPart("M176 113L191 118M209 118L224 113", stroke = Argb.hex("f9e9af"), w = 5f),
            LPart("M180 160L200 146L221 160L213 186L200 199L187 186Z", fill = Argb.hex("244749")),
            LPart("M200 154L213 167L200 185L187 167Z", fill = Argb.hex("efd49a")),
            LPart("M128 143L144 152M121 171L136 180M256 145L273 154M266 172L280 182", stroke = Argb.hex("244749"), w = 6f),
        )
        1 -> listOf(
            LPart("M159 126L120 87L64 59L81 129L120 116L103 171L160 149M241 126L280 87L336 59L319 129L280 116L297 171L240 149", fill = Argb.hex("a34f3e"), stroke = C, w = 4f),
            LPart("M168 105L145 159L163 209L144 233H183L200 209L218 233H256L237 209L255 159L231 105L220 72H180Z", fill = C),
            LPart("M177 84L161 46L188 65M223 84L239 46L212 65", fill = C),
            LPart("M174 99L187 85H215L229 101L215 130H185Z", fill = Argb.hex("4b2c2a")),
            LPart("M179 102L193 107M208 107L222 102", stroke = Argb.hex("ffe8a1"), w = 5f),
            LPart("M179 151L200 137L222 151L213 189L200 206L186 188Z", fill = Argb.hex("f6cf7f")),
            LPart("M191 147L188 170L201 162L211 185L213 153Z", fill = Argb.hex("b6503b")),
        )
        2 -> listOf(
            LPart("M200 33L231 74L200 110L169 74Z", stroke = C, w = 3f),
            LPart("M185 80L200 60L216 80L209 105H191Z", fill = Argb.hex("d8e7ff")),
            LPart("M181 117L156 179L141 231L200 210L259 231L243 177L220 117Z", fill = C),
            LPart("M200 120L174 190L200 211L226 190Z", fill = Argb.hex("284563")),
            LPart("M155 123L134 145L145 169L160 150M245 123L266 145L255 169L240 150", fill = Argb.hex("d8e7ff")),
            LPart("M200 139L215 163L200 185L185 163Z", fill = Argb.hex("d8e7ff")),
            LPart("M101 97L116 119L101 142L86 119ZM299 97L314 119L299 142L284 119Z", fill = C, alpha = 0.7f),
            LPart("M114 193L124 207L114 221L104 207ZM286 193L296 207L286 221L276 207Z", fill = C, alpha = 0.6f),
        )
        3 -> listOf(
            LPart("M163 102L135 165L132 233H268L264 166L237 102Z", fill = Argb.hex("493d61")),
            LPart("M174 93L168 65L179 49L200 58L220 49L232 65L225 93L216 111H184Z", fill = C),
            LPart("M180 72H219V91H180Z", fill = Argb.hex("1e2032")),
            LPart("M186 81H194M207 81H215", stroke = Argb.hex("e6d1ff"), w = 3f),
            LPart("M177 117H224L233 172L215 187L200 172L183 187L166 171Z", fill = C),
            LPart("M180 184L168 232H191L201 207L209 232H234L220 184Z", fill = Argb.hex("8977b1")),
            LPart("M131 113L153 130V189L132 208L113 189V130Z", fill = Argb.hex("7a679e"), stroke = Argb.hex("d9c7f2"), w = 3f),
            LPart("M265 83L273 68L281 83L277 183H269Z", fill = Argb.hex("e5def0")),
            LPart("M254 179H292V186H254Z", fill = Argb.hex("b99c6b")),
            LPart("M270 186H277V211H270Z", fill = Argb.hex("846c54")),
        )
        4 -> listOf(
            LPart("M167 75L147 99L126 99L109 130L101 191L127 205L148 175L154 227H184L200 205L217 227H247L251 175L274 205L299 190L291 130L274 99H252L232 75Z", fill = C),
            LPart("M175 85L185 66H215L225 85L218 111H182Z", fill = Argb.hex("315d69")),
            LPart("M181 89H193M207 89H219", stroke = Argb.hex("eefbff"), w = 4f),
            LPart("M165 130L200 117L235 130L225 185L200 202L176 185Z", fill = Argb.hex("315d69")),
            LPart("M202 125L184 160H199L192 188L217 150H201L211 125Z", fill = Argb.hex("e5fbdf")),
            LPart("M99 57L80 93H96L78 125L113 84H95L111 57M301 57L320 93H304L322 125L287 84H305L289 57", fill = Argb.hex("c0f1e9")),
        )
        6 -> listOf(
            // WorldRoot (drawn in code only if its picture can't load): a stone giant with a forest growing from its shoulders.
            LPart("M160 100L140 62L120 50M140 62L146 34M240 100L260 62L280 50M260 62L254 34", stroke = Argb.hex("7a5236"), w = 8f),
            LPart("M104 50A18 14 0 1 1 140 50A18 14 0 1 1 104 50Z", fill = C),
            LPart("M134 30A13 10 0 1 1 160 30A13 10 0 1 1 134 30Z", fill = C),
            LPart("M260 50A18 14 0 1 1 296 50A18 14 0 1 1 260 50Z", fill = C),
            LPart("M240 30A13 10 0 1 1 266 30A13 10 0 1 1 240 30Z", fill = C),
            LPart("M150 104L118 140L104 200L130 214L152 180L156 232H190L200 212L210 232H244L248 180L270 214L296 200L282 140L250 104L228 84H172Z", fill = Argb.hex("6e6556")),
            LPart("M170 150L178 170L172 190M230 150L222 170L228 190M140 176L148 196M260 176L252 196", stroke = Argb.hex("3a342b"), w = 3f),
            LPart("M150 110Q170 100 186 112Q170 124 152 126Z", fill = C),
            LPart("M250 110Q230 100 214 112Q230 124 248 126Z", fill = C),
            LPart("M116 150Q130 140 142 154Q130 164 118 162Z", fill = C),
            LPart("M122 150Q116 176 128 200M278 150Q284 176 272 200", stroke = C, w = 4f),
            LPart("M176 92L172 66L200 52L228 66L224 92L212 108H188Z", fill = Argb.hex("5d5547")),
            LPart("M184 80H194M206 80H216", stroke = Argb.hex("c9f29a"), w = 4f),
            LPart("M200 140L216 162L200 188L184 162Z", fill = Argb.hex("e6c277")),
            LPart("M200 150L208 162L200 176L192 162Z", fill = Argb.hex("fff0c2")),
        )
        else -> listOf(
            LPart("M152 80A48 48 0 1 1 248 80A48 48 0 1 1 152 80Z", fill = Argb.hex("201b30"), stroke = C, w = 5f),
            LPart("M159 79Q199 14 241 79", stroke = Argb.hex("f4d9a0"), w = 4f),
            LPart("M173 130L141 184L122 232L164 220L185 238L200 221L218 238L239 220L278 232L258 184L227 130Z", fill = Argb.hex("62506f")),
            LPart("M186 129H215L226 188L200 213L174 188Z", fill = C),
            LPart("M187 77L196 81M205 81L215 77", stroke = Argb.hex("f6e5c1"), w = 4f),
            LPart("M145 136L112 154L131 176L154 160M255 136L288 154L269 176L246 160", fill = C),
            LPart("M187 163A13 13 0 1 1 213 163A13 13 0 1 1 187 163Z", fill = Argb.hex("f4d9a0")),
            LPart("M194 158A12 12 0 1 1 218 158A12 12 0 1 1 194 158Z", fill = Argb.hex("62506f")),
        )
    }
    return raw.map { LPart(it.d, k(it.fill), k(it.stroke), it.w, it.alpha) }
}

private fun legendaryIndex(id: String) = when (id) {
    "miasma_hydra" -> 0
    "magma_behemoth" -> 1
    "sky_serpent" -> 2
    "dread_lich" -> 3
    "thunder_titan" -> 4
    "worldroot_colossus" -> 6
    else -> 5 // abyss_kraken
}

private fun drawLegendary(c: Canvas, w: Float, h: Float, sp: Species, dim: Boolean, shiny: Boolean = false) {
    c.save()
    ArtPainter.fitRegion(c, w, h, 62f, 10f, 276f, 240f)
    val color = if (dim) Argb.hex("5d6866") else palette(sp.element).base.let { if (shiny) shinyColor(it) else it }
    if (!dim) {
        ArtPainter.glow(c, 200f, 120f, 116f, color, 0.3f)
        ArtPainter.ringStroke(c, 200f, 110f, 77f, color, 2f, 0.3f)
    }
    ArtPainter.fill(c, "M120 237A80 10 0 1 1 280 237A80 10 0 1 1 120 237Z", Argb.hex("081315"))
    if (!dim) ArtPainter.runeCircle(c, 200f, 237f, 104f, 13f, GOLD, 0.55f, glyphs = 18)
    // Hand-drawn art where there is some (WorldRoot); otherwise the shapes below.
    val picture = ArtImages.forSpecies(sp.id)
    if (picture != null) {
        ArtImages.draw(c, picture, android.graphics.RectF(78f, 4f, 322f, 242f), dim, shiny, color)
    } else for (part in bossBody(legendaryIndex(sp.id), color)) {
        part.fill?.let { ArtPainter.fill(c, part.d, it, part.alpha) }
        part.stroke?.let { ArtPainter.stroke(c, part.d, it, part.w, part.alpha) }
    }
    if (!dim) {
        ArtPainter.circle(c, 73f, 108f, 2f, color, 0.55f)
        ArtPainter.circle(c, 310f, 69f, 3f, color, 0.55f)
        ArtPainter.circle(c, 90f, 181f, 2f, color, 0.55f)
        ArtPainter.circle(c, 301f, 181f, 2f, color, 0.55f)
    }
    if (shiny && !dim) {
        c.save()
        c.translate(100f, 20f)
        drawShinySparkles(c)
        c.restore()
    }
    c.restore()
}
