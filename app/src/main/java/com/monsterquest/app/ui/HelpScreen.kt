package com.monsterquest.app.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monsterquest.app.ui.art.GIcon
import com.monsterquest.app.ui.art.GameIcon
import com.monsterquest.app.ui.art.IconText

/** A short section of help: a title and a few points. */
private class HelpSection(val title: String, val points: List<String>)

/** A help category: its icon, title and sections. */
private class HelpTopic(val icon: GameIcon, val title: String, val sections: List<HelpSection>)

private fun section(title: String, vararg points: String) = HelpSection(title, points.toList())

/** One section per class path: what the class does, its weapons, and its three subclasses. Built from the game's own data. */
private fun classPaths(): List<HelpSection> = listOf(
    com.monsterquest.core.HeroClass.WARRIOR,
    com.monsterquest.core.HeroClass.MAGE,
    com.monsterquest.core.HeroClass.ROGUE,
    com.monsterquest.core.HeroClass.NONE,
).map { cls ->
    val weapons = com.monsterquest.core.WeaponType.entries.filter { cls in it.classes }.joinToString(" and ") { it.label.lowercase() + "s" }
    val what = if (cls == com.monsterquest.core.HeroClass.NONE) "No class: no strengths or weaknesses, and any weapon works" else cls.summary
    HelpSection(
        "${cls.label} path",
        listOf("$what." + if (weapons.isNotEmpty()) " Best with $weapons." else "") +
            com.monsterquest.core.Subclass.entries.filter { it.parent == cls }.map { "${it.label}: ${it.summary}." },
    )
}

/** Loot box rewards and odds, one section per box level. Built from the game's own loot tables. */
private fun boxRewards(): List<HelpSection> {
    val lb = com.monsterquest.core.LootBoxes
    fun pct(x: Double): String {
        val v = x * 100
        return if (v >= 10 || v == Math.floor(v)) "${Math.round(v)}%" else "%.1f%%".format(v)
    }
    fun range(r: IntRange) = if (r.first == r.last) "${r.first}" else "${r.first} to ${r.last}"
    val potionOdds = lb.potionOdds().entries.sortedByDescending { it.value }.joinToString(", ") { "${it.key.label} ${pct(it.value)}" }
    val sessions = listOf(15 to "Under 30 minutes", 30 to "30 to 44 minutes", 45 to "45 to 59 minutes", 60 to "60 to 89 minutes", 90 to "90 to 119 minutes", 120 to "2 hours")
    val which = HelpSection(
        "Which box a session gives",
        sessions.map { (m, label) -> "$label: " + lb.odds(m).entries.joinToString(", ") { "Level ${it.key.level} ${it.key.label} ${it.value}%" } + "." } +
            "Sessions of 90 minutes or more also halve the walk to open the box.",
    )
    return listOf(which) + com.monsterquest.core.BoxRarity.entries.map { r ->
        val lvl = r.level
        val draws = lb.potionCount(lvl)
        val restoreAny = 1 - Math.pow(1 - lb.RESTORE_CHANCE, draws.toDouble())
        val pts = mutableListOf(
            "Opens after walking ${r.miles} mile${if (r.miles == 1) "" else "s"}.",
            "Gold: ${range(lb.goldRange(lvl))} (100%).",
            "Potions: $draws (100%). Each one is: $potionOdds. Chance of at least one Restore Potion: ${pct(restoreAny)}.",
        )
        val parts = lb.partRange(lvl)
        if (!parts.isEmpty()) {
            val armor = pct(lb.ARMOR_PARTS_CHANCE)
            val weapon = pct(1 - lb.ARMOR_PARTS_CHANCE)
            pts += "Parts (100%): ${range(parts)} weapon parts of one random weapon type you can use ($weapon), or ${range(parts)} armor scrap of one random armor type ($armor). Never both."
        }
        val pages = lb.pageRange(lvl)
        if (!pages.isEmpty()) pts += "Spell sheets: ${range(pages)} pages for spells you can still improve (100%; unknown spells are twice as likely)."
        pts += "Farwisp: ${pct(com.monsterquest.core.Farwisp.boxChance(lvl))}."
        if (lvl == 4) pts += "Boss encounter (100%): a top-stage monster ${lb.BOSS_LEVELS_ABOVE} levels above you, or a legendary ${pct(lb.LEGENDARY_BOSS_CHANCE)} of the time."
        HelpSection("Level $lvl ${r.label} box", pts)
    }
}

/**
 * Every monster skill, strongest first (a judgment call from what each does),
 * with what it does at rank 1 and at rank 5. Built from the game's own numbers.
 */
private fun skillRanking(): List<HelpSection> {
    val tiers = listOf(
        "Top tier: strong in almost every fight" to listOf(
            com.monsterquest.core.Trait.MENACE, com.monsterquest.core.Trait.PACK_LEADER, com.monsterquest.core.Trait.REGENERATION, com.monsterquest.core.Trait.THICK_HIDE, com.monsterquest.core.Trait.QUICK_STEP, com.monsterquest.core.Trait.STALWART, com.monsterquest.core.Trait.MOMENTUM, com.monsterquest.core.Trait.SECOND_WIND,
        ),
        "Strong: good most of the time" to listOf(
            com.monsterquest.core.Trait.BARBED_HIDE, com.monsterquest.core.Trait.SPORE_COAT, com.monsterquest.core.Trait.AIRBORNE, com.monsterquest.core.Trait.OVERBEARING, com.monsterquest.core.Trait.SUNBRINGER, com.monsterquest.core.Trait.STORMCALLER,
            com.monsterquest.core.Trait.CRACKLE_SKIN, com.monsterquest.core.Trait.EMBER_HIDE, com.monsterquest.core.Trait.VENOM_BARBS, com.monsterquest.core.Trait.LAST_STAND,
        ),
        "Situational: strong against the right foe or in the right weather" to listOf(
            com.monsterquest.core.Trait.KINDLING, com.monsterquest.core.Trait.LIGHTNING_EATER, com.monsterquest.core.Trait.SPRING_SOAK, com.monsterquest.core.Trait.INSULATED, com.monsterquest.core.Trait.GRIT, com.monsterquest.core.Trait.HARD_SCALES, com.monsterquest.core.Trait.SUN_CHASER, com.monsterquest.core.Trait.RAIN_RUNNER,
            com.monsterquest.core.Trait.PLATED, com.monsterquest.core.Trait.FORTUNE, com.monsterquest.core.Trait.KEEN_SIGHT, com.monsterquest.core.Trait.UNFLAPPABLE, com.monsterquest.core.Trait.RAIN_DRINKER, com.monsterquest.core.Trait.WAKEFUL, com.monsterquest.core.Trait.IRON_SKULL, com.monsterquest.core.Trait.UNSHAKEN,
        ),
        "Utility: no help in a fight" to listOf(com.monsterquest.core.Trait.SNARE_AURA, com.monsterquest.core.Trait.SCAVENGER),
    )
    val listed = tiers.flatMap { it.second }
    // Anything new that isn't placed yet still shows, at the end.
    val rest = com.monsterquest.core.Trait.entries.filter { it.forMonster && it !in listed }
    val all = if (rest.isEmpty()) tiers else tiers + ("Other skills" to rest)
    var n = 0
    val legendary = setOf(com.monsterquest.core.Trait.SUNBRINGER, com.monsterquest.core.Trait.STORMCALLER)
    val intro = HelpSection(
        "How skills work",
        listOf(
            "A monster gains its skill at level ${com.monsterquest.core.MONSTER_SKILL_LEVEL} (rank 1), and it ranks up every ${com.monsterquest.core.SKILL_RANK_LEVELS} levels to rank ${com.monsterquest.core.MAX_SKILL_RANK}.",
            "Ranked strongest first. An Instinct Stone swaps a monster's skill for another its line can have; its page lists them, with their odds.",
        ),
    )
    val signatures = HelpSection(
        "Signature abilities",
        listOf("Every legendary and mythic has an ability of its own, always on from level 1, on top of the skill it gains at level ${com.monsterquest.core.MONSTER_SKILL_LEVEL}. They work on either side of a fight.") +
            com.monsterquest.core.Signature.entries.map { sig ->
                "${com.monsterquest.core.Bestiary.get(sig.speciesId).name}, ${sig.label}: ${sig.text}"
            },
    )
    return listOf(intro, signatures) + all.map { (title, traits) ->
        HelpSection(
            title,
            traits.map { t ->
                n++
                val r1 = t.describe(1, hero = false)
                val r5 = t.describe(com.monsterquest.core.MAX_SKILL_RANK, hero = false)
                val none = com.monsterquest.core.Bestiary.all.none { sp -> com.monsterquest.core.MonsterTraits.pool(sp).any { it.first == t } }
                "$n. ${t.label}: $r1." + (if (r5 != r1) " At rank ${com.monsterquest.core.MAX_SKILL_RANK}: $r5." else "") +
                    (if (t in legendary) " Legendaries only." else "") + (if (none) " No monster line has it yet." else "")
            },
        )
    }
}

private val topics = listOf(
    HelpTopic(
        GameIcon.STAR, "Getting started",
        listOf(
            section(
                "What is Side Quest?",
                "An adventure RPG powered by your real life. Your tasks and calendar are your quests; walking, sleeping well and time off your phone make you stronger.",
                "Get things done for XP and gold, walk for torches, and use torches to explore dungeons where monsters live. Tame them, raise them and take on champions.",
            ),
            section(
                "Getting around",
                "The menu at the bottom: Today, Health, Party and Bag. Today is the map with your quests on top of it. Health has your steps, water, sleep and the walking trail (the health strip on Today opens it too). Party has your hero on top (tap it for the Hero screen) and your monsters below. The Store is in Bag, next to Items. Settings and Help are behind the gear at the top.",
                "Today puts your most pressing quests first: overdue, then due soonest, then High priority. The bar under the heading fills in as you finish them, and the health strip (steps, sleep, water) opens the Health page.",
                "The Today sheet over the map has three spots: drag or swipe between them. Pulled down, it's just today's progress bar and you see the whole map. In the middle it shows today's trail and your top three quests (tap Show all); on a phone, swipe it left (or tap the swipe hint under the title) for what's nearby, and right for the quests again. Pulled all the way up, it covers the map with the whole Today page, in tabs: Today (your progress, health, trail and quests), Week (the calendar, the weekend shrine and goals), Journey (the mystery of the week, phone-free, first steps and mysteries) and Nearby. Unfolded and on tablets the quests stay on the left with Week and Journey beside them; swipe down from the top of the page, tap Map, or press Back to lower it again. Tap the little bar along its top to jump straight to the whole page (or back to the map). It stays where you leave it. Without location access it opens all the way up, and the map only loads once you lower it. Unfolded and on tablets, it floats on the right of the map as a panel, and the map centres on the rest; pull it up and it grows into the whole page.",
                "The trail: walk ${com.monsterquest.core.Trail.STOPS[0].label}, ${com.monsterquest.core.Trail.STOPS[1].label}, ${com.monsterquest.core.Trail.STOPS[2].label} and ${com.monsterquest.core.Trail.STOPS[3].label} steps in a day for gold, a Potion, Binding Crystals and a Monster Treat. Steps from Health Connect (your phone, watch or tracker) count, and so do workouts. Claim on the map or the Health page; it starts again at midnight.",
                "The top bar shows your level, gold and torches. The walking button (the walker at the top) turns on walking mode (see Walking).",
                "New things explain themselves: a tip card appears the first time you meet a dungeon, an egg, a bond and more (tap Got it). After each update, a What's new card lists what changed. Search this Help for any word with the box at the top.",
                "Game updates (Settings): a notification when your adventure team is back, a rare visitor is about to leave, or an egg is ready. At most 3 a day, never from 10 PM to 8 AM. If the game ever crashes, Settings keeps the report on your phone so you can share it.",
            ),
            section(
                "First steps, goals and achievements",
                "New here? The First steps checklist on Home walks you through the basics, with a reward for each step. Hide it any time.",
                "Goals on Home: three for today and three for the week. Claim each for gold and an item; finish a whole set for a bonus. Achievements on the Hero tab track lifetime milestones.",
                "Weekly bounty (under Goals): the same three every week, from Sunday to Saturday: walk 40,000 steps, finish two phone-free sessions of 60+ minutes and complete 10 quests. Clear all three for 600 gold, a Resonant Crystal and a guaranteed Rare or Epic weapon or armor piece.",
                "Mystery of the week: a silhouette on Today's Journey tab with clues. Tame one for 500 gold, 10 candy and a Golden Berry. Solved ones move to Mysteries, further down Journey.",
            ),
        ),
    ),
    HelpTopic(
        GameIcon.QUESTS, "Quests and focus",
        listOf(
            section(
                "Quests",
                "Your phone's calendar events become quests automatically; use + Task for things without a date. Tap a quest to change its priority.",
                "Won't get to one? Tap its X to close it: no reward, no penalty. A closed calendar event stays in your phone's calendar but won't come back as a quest. Missed a few? Clear missed, on the Overdue heading, hides every calendar event that already ended, at once (your own to-dos stay).",
                "Completing a quest gives XP, gold and a hunt token. Rewards are capped to keep things fair: a new task pays after 15 minutes (its card shows Reward in X min, and marking it done sooner asks first), the first 8 quests a day pay in full and the next 4 half, and only 3 Hard quests a day pay the Hard rate.",
                "Keeping up with your weekday quests opens the Silver (Tue/Thu) and Gold (weekend) shrines.",
            ),
            section(
                "Phone-free sessions",
                "Pick 15 to 120 minutes and put your phone down. Finish to win a loot box (rarer for longer sessions). Leaving for another app fails it; calls never count.",
                "Long sessions pay extra: party training, Scholar's Tomes (spell pages you assign), Energy, Mood Crystals (60+ minutes) and, at two hours, 5 torches and a rare visitor: an Epic monster that finds you on your next walk in walking mode within 2 hours, and is easier to tame.",
                "Loot boxes open by walking: 1, 3, 5 or 10 miles depending on the box.",
                "Pomodoro: switch the card to Pomodoro for rounds of focus with breaks between: 25 minutes with 5-minute breaks, or 50 with 10, for 2, 3 or 4 rounds. Phone down during each round; on a break you can use your phone freely. When a break ends you get a nudge and a minute to come back to Side Quest. Rewards go by the minutes you focused (4 rounds of 25 = 100 minutes), so the breaks don't count toward them.",
                "Workouts on the Health tab: this week's workouts (how many, how long, and each one with its heart rate, effort and the app that recorded it), or your last one if there are none yet this week. A row above them adds up the week: time, workouts, average heart rate and calories. Tap a workout for its top heart rate, distance, calories, minutes in each effort zone and the steps it's worth, plus a button that opens your workout app: the one you pick in Settings under Workouts, or else the app that recorded it. They come from Health Connect, so WHOOP, a watch or any fitness app that saves workouts there shows up; tap Allow workouts the first time.",
                "Workouts count too: turn on Workouts count as steps in Settings and allow workouts and heart rate in Health Connect. Each minute of a ride, swim, gym session or game counts as steps by how hard your heart worked: 50 a minute light, 100 moderate, 150 vigorous (zones from your age, or your resting heart rate when Health Connect has it). Without a watch, the kind of workout decides. A run or walk counts its real steps or its effort, whichever is more, never both. Up to 15,000 a day. They open boxes, warm eggs, feed your buddy, light torches and count for step goals; the Health card keeps your real steps.",
            ),
        ),
    ),
    HelpTopic(GameIcon.CHEST, "Loot box rewards", boxRewards()),
    HelpTopic(GameIcon.SPARK, "Monster skills, ranked", skillRanking()),
    HelpTopic(
        GameIcon.WALK, "Walking, sleep and health",
        listOf(
            section(
                "Walking and torches",
                "Every 1,000 steps lights a torch. You can hold 10 to start, 5 more every 10 levels, up to 30 at level 40; once full, walking and the morning gift stop adding them until you spend some. You never hold more than your limit: torches earned from chests, champions or long phone-free sessions that don't fit become 25 gold each. You also get 3 every morning. Torches let you into dungeons.",
                "Walking heals: every 100 steps restores 10 HP for your hero and battle party and 2 Energy. It also opens loot boxes, warms eggs and earns buddy candy.",
                "Choose where steps come from in Settings: the phone's step counter, Samsung Health, Health Connect or GPS.",
            ),
            section(
                "Walking mode and wild encounters",
                "Wild monsters don't roam the map any more. Turn on walking mode (the walker button at the top, or hold the phone upside down on the map) and walk: now and then a monster, or a thug and their crew, finds you. The phone buzzes three times and the fight starts. Walking mode comes back on afterwards.",
                "Walking mode is made for putting the game away: swipe home, switch apps or lock the phone, and the game keeps counting steps in the background, so monsters can still find you (with the phone's own step counter as the step source; swiping Side Quest out of recent apps ends the walk). The walk shows as a live notification (a chip in the status bar on Android 16, and in the Now Bar on Samsung phones with One UI 8) with your steps this walk; when something leaps out it changes to Ambushed! and the phone buzzes. Open Side Quest to fight. Phone-free sessions and pomodoros show the same way, counting down the round or break. Locking the phone during a session is fine and puts the timer on the lock screen; when you unlock, tap the timer (or the Back to your session nudge) within 30 seconds to carry on.",
                "Lock screen widgets: Side Quest: Next up (your next quest or reminder, or the session running) and Side Quest: Steps (today's steps) are sized for the lock screen. On a Samsung phone, touch and hold the lock screen, tap Widgets, and look for Side Quest. They work on the home screen too.",
                "Food: buy it in the Store and set it out from the Bag. For 30 minutes the monsters that eat it are far likelier to be the ones that find you on walks in walking mode; Fine and Gourmet food make their rarer eaters likelier too. While it's out, its icon and time left show under the compass on the map (beside the map on a foldable).",
                "While food is out, a banner on the map shows what it is, the time left and who it draws, and its scent ripples round your hero in the food's colour (Gourmet food sparkles too).",
                "Turn these encounters off with Ambushes in Settings.",
            ),
            section(
                "Sleep and rest",
                "Sleep syncs from Health Connect (or log it by hand on the Health card). A full night (7+ hours) refills your Energy and HP, heals every monster and wakes the fainted ones, once a day.",
                "8 hours or more: you're Well rested, so your hero and monsters fight 10% better all day. Under 7 hours: Tired, 10% weaker for the day.",
            ),
            section(
                "Buddy, eggs and water",
                "Your first party slot is your buddy: it finds its line's candy as you walk (every mile for Common monsters, up to 10 for Legendary).",
                "Eggs: a male and a female of the same line (level 20+) can make one; adventures and nomads bring some too. Carry 5, but walking warms only 3 at a time (tap Warm to swap one in). An Incubator (800 gold) halves an egg's distance once.",
                "The Health card shows steps by hour (or by day for the last week or month, with your average and goal days), water (just for you, no rewards) and sleep. Each morning a recap shows yesterday.",
                "Water syncs with Health Connect once you allow it (Sync water on the Health card): water logged in Samsung Health, Fitbit or other apps counts here (the last 30 days), each glass you add goes there too, and − takes back the last glass the game added (other apps' entries can only be changed in those apps).",
                "Water reminders (on the Health card, under water): keep a silent notification in your panel with today's glasses and a + 1 cup button, and/or get a reminder to drink every 30 minutes to 3 hours. Both only run inside the hours you choose (8:00 AM to 5:00 PM to start, changed in half-hour steps), and reminders stop once you reach the day's goal. Cups added from a notification count straight away.",
                "Water history: the History tab under the water tracker lists each day's glasses against that day's goal, with your current and best streak of goal days. The calendar on Today's Week tab marks goal days with a blue dot, and the water streak above it opens the history. Changing your goal never rewrites past days.",
                "Everyone rests on their own: 5% HP an hour; fainted monsters wake after about 2 hours.",
            ),
        ),
    ),
    HelpTopic(
        GameIcon.MAP, "The map",
        listOf(
            section(
                "Getting around the map",
                "The map follows you. Pinch or double-tap to zoom (out to a couple of blocks around you), and it tilts toward the horizon as you zoom in. Zoomed out, places turn into pins so a busy map stays easy to read: a tower is a shrine (teal item, slate silver, gold gold, purple boss; grey while cooling down or locked), a paw is a den in its element's colour (orange fire, yellow electric, sky blue flight, deep blue water, green gas, magenta corrupt, brown earth, slate neutral, teal mythical), crossed swords are foes (bigger for villains), a bag is a trader, an arch is a dungeon, a tent is a nomad and a grey plus is a facility. Zoom back in to see their pictures. For the 2-mile view: zoom all the way out, let go, then pinch out again. The map pulls back and lies flat with everything as pins; pinch in or double-tap to come back. Zooming all the way out in one pinch never opens it. Your position updates every second and your hero walks smoothly between fixes. Drag around yourself or twist two fingers to turn the map. Tap the compass to have the map turn with your phone, so what's in front of you is up the screen (a gold ring shows it's on); tap it again, or turn the map yourself, for north up. It never moves more than a mile away. Coffee shops, restaurants, stores, pharmacies and clinics, gyms, parks and bars come from the map itself, so they show up even where place lookups are slow. Tap Route here on anything and choose how to get there. Walk in Side Quest draws the walking route on this map: it stays on real streets (no footpaths, driveways or shortcuts), starting and ending on the street nearest you and the place, and prefers quieter side streets over busy main roads unless they save a lot of distance. The map has no sidewalk, lighting or crime data, so always watch for traffic. If the streets in between aren't loaded yet, no route is drawn. The route card shows the distance and time, and Map app opens it in another app. Open in a map app lets you pick Google Maps (straight into walking directions), Waze or any other map app on your phone. Waze is made for driving, so it may route you like a car. Arriving ends it.",
                "The weather badge shows the real weather. It changes which types find you on walks in walking mode (tap the badge to see how), and rain and heat carry into battles (Rain or Drought). Monsters can also change the weather mid-fight. Each weather favors two types (their moves +25%) and holds one back (−15%): Rain favors Water and Electric over Fire, and Electric moves shock 1.5x as often; Drought favors Fire and Earth over Water, and Fire moves burn 1.5x as often; Sandstorm favors Earth and Flight over Gas, and every other move is 10% less accurate; Miasma favors Gas and Corrupt over Earth, and Gas moves poison 1.5x as often. Calling the same weather again builds it up to level 3 (shown as II and III). Level 2 hits everyone of neither favored type: heavy Rain makes them 15% less accurate, a fierce Drought may burn them, a howling Sandstorm scours them for 5% of their HP each turn, a thick Miasma may poison them. Level 3: the two favored types move 1.5x as fast. Weather moves: Rain (Water), Drought (Fire), Sandstorm and Dust Devil (Earth), Miasma (Gas) and Dread Fog (Corrupt); the Flight move Gust blows any weather away. Storms, heatwaves, fog and snow are events: their type surges, and once a day each sends a rare visitor of that type to find you on your next walk in walking mode.",
                "The weather also picks favorites: in battle their monsters (yours and theirs) get +10% Attack and Speed, and the types it holds back get −10% Attack. Clear skies favor Fire and Flight, heat Fire and Earth, cloud and fog Gas and Corrupt, rain and storms Water and Electric, snow Water and Earth, and wind Flight. Rain holds back Fire, wind Gas, and so on: the battle log says who's helped.",
            ),
            section(
                "Item shrines",
                "Blue crystal beacons at real places. Walk within 60 m and tap one for gold, potions, crystals, berries, spell pages and gear. It recharges for 30 minutes.",
                "Shrines you keep visiting bond with you: Familiar (5 visits), Trusted (15) and Bonded (40), each giving more loot and gold and recharging faster.",
            ),
            section(
                "Dens",
                "Rocky caves with glowing eyes. Each day a den takes over some of the map's dungeon and trader spots (at that exact place). Each holds one big monster a few levels above you with great stats. Beat it, then get 5 Binding casts (plus 1 for each of your monsters still standing) to tame it. Dens move every day.",
            ),
            section(
                "Dungeons",
                "Stone archways with torches. Each block (about 300 m) has one, in a coffee shop, dentist or restaurant picked fresh each day, so busy downtowns aren't packed and a different café opens tomorrow. Where there are no such places, scattered ones fill in. Rated 1 to 5 stars (stars above the arch). Every neighbourhood has a mix, and it gets tougher as you level: new heroes see mostly 1 to 3 stars, veterans mostly 4 and 5. Tap one to see its level, rooms, the monsters inside, the champion and the reward pool with odds. Entering costs a torch more than its stars: 2 for 1 star, up to 6 for 5 stars.",
                "Each room offers two doors: monster lairs (tameable, 1 to 4 monsters; easy dungeons send at most 3), Alpha dens, cursed guardians (can't be tamed), traps, treasuries, fairy fountains (full heal) and quiet rooms. Harder dungeons have more rooms, fights and traps.",
                "Traps: each is different (darts, spike pits, gas, blades, boulders, flame vents), with its own odds of getting through unhurt (15% to 85%, worse in harder dungeons, better for Rogues and fast heroes). Fail and everyone loses a share of their health; a monster with little left is knocked out. Light a torch to see every plate and wire and pass safely.",
                "Hidden doors (\"?\") are more common in harder dungeons. Light a torch to see what's behind one, or walk in blind: a hidden trap springs before you can react. Torches found in a dungeon are lit first, then the ones you brought.",
                "Darkness: the deep half of a 4- or 5-star dungeon is pitch dark, and every door shows \"?\". One torch lights the way for 3 rooms.",
                "Dead ends: some doors lead nowhere (they always look unknown until lit). Light a torch to find a hidden way on, or turn back: you lose a room and face new doors.",
                "Vaults: some treasuries are too dark to see into. Light a torch for the rich chest (twice the gold, more potions and crystals, better gear), or feel your way to the plain one.",
                "Loot: everything you find in a dungeon comes home, even past your bag's size, and the same for adventures, loot boxes, shrines and every other reward: nothing you earn is ever lost to a full bag. An over-full bag only stops buying, forging and taking gear off until you make room.",
                "At the end waits a champion: a Warrior, Mage or Rogue with their monsters. Beat them for +1 Attack, Magic or Speed for good (once a day, up to 10 per stat for each star rank) and a roll on the reward pool.",
                "Leave whenever you like and keep what you found. If your team falls, you lose half of it.",
            ),
            section(
                "Silver and Gold shrines",
                "Silver shrines open Tue and Thu when you've done 50% of this week's quests (at least 2); Gold shrines on weekends at 70% of your weekday quests (at least 5). Gold ones hold legendaries: each weekend day you can face 1 guardian, or 2 different ones if you completed every Monday–Friday quest. One you've faced rests until the next day, while the others stay open, and a new Risen Altar rises near you with a different guardian. Sunday starts fresh, so Saturday's guardians can be faced again.",
                "On those days a glowing shrine of that tier also rises within about 0.2 mile of you, and follows you until you use one.",
                "Bosses act twice per round. Defeat a Gold guardian once, then come back to tame it.",
            ),
            section(
                "Services",
                "Pharmacies, clinics, doctor's offices and health centres (green cross): an infirmary that heals your hero and every standing monster to full, free once a day.",
                "Hospitals (red cross): a healing hall that wakes every fainted monster, once a day.",
                "Schools, colleges and universities (purple book): an academy. Universities have 3 study spots around campus and colleges 2; for primary and high schools the spot is on a nearby street, off the school grounds, so you never need to go onto a school campus. Spots by a school are locked from 7 AM to 4 PM on weekdays (a lock shows on the map). Study once a day for a Scholar's Tome of 2 pages for any spell you choose, to learn a new one or rank one up.",
                "Gyms (dumbbell): a training ground. Spend a torch and every party monster gains part of a level: 30%, then 20%, then 10%, for up to 3 sessions a day.",
                "Hero training at gyms: once a day, free, pick Attack, Magic, Defense, Speed or Endurance (Energy) and it's raised until midnight (the Hero tab shows +N today). It starts at +5% of the attribute and grows by 1% each day you come back to the same gym, up to +20%. One a day: training at a second gym doesn't add to it.",
                "Gyms draw fighters each day: sparring partners (friendly, they fight and pay like nomads) and troublemakers outside (thug crews). Small gyms have one partner, mid-size gyms two partners and a crew, large gyms (big buildings, recreation centres, YMCAs and the big chains) three partners and two crews. The gym's card says which it is.",
                "Level 50: exotic weapons join the world (axes, bows and scythes), and you choose one of three mystery chests, each holding a different one. Axe: the heaviest blows, splitting raised Defense and guards, but slow and missing more (85% accuracy). Bow: fast (+10% Speed) with +10% critical hits, but no shield (−15% Defense). Scythe: each swing reaps every foe at 60% power and adds some Magic, but it's slower and lowers Defense. No class gets the class bonus with them, and they take ${com.monsterquest.core.EXOTIC_MASTERY_BATTLES} battles to master (normal weapons take 10).",
                "Relics: from level 50, the champions of 5-star and Mythic dungeons (and now and then a star box) may hold a relic: a named Legendary weapon of old legend, with its own powers and lore, like Kingsflame, the Blade Reforged, or the Silverleaf Longbow.",
                "Level 100 and beyond: reaching level 100 makes you a Centurion (a title, a golden frame on the map, and a legendary egg of your choice with 3 perfect stats). Monsters at level 100 keep growing by ascension: each rank adds 1% to every stat, up to 5 ranks past the enemies, and level-100 foes ascend one rank for each hero level past 100. Past level 100, each neighbourhood also hides a Mythic (6-star) dungeon: 14 rooms, 7 torches, the nastiest traps; clear one to become a Mythbreaker.",
                "Star ranks: every 50 levels earns a star. The level shown starts over: after Lv 50 comes ★1 · Lv 1, after ★1 · Lv 50 comes ★2 · Lv 1, and every hero level requirement past the first star reads that way too (★1 · Lv 10, say). Your star shows by your name and on your map marker. Nothing drops: your hero keeps all their strength and the world keeps up. Each new star opens a star reward box: an Epic weapon, Epic armor, 3 Prismatic Crystals, 2 Restore Potions and 2 Phoenix Feathers. Each star also lets dungeon champions raise every stat 10 more, and a celebration shows what the new star brings.",
                "Levels stay fair: monsters can't get more than 5 levels above your hero (extra XP is saved and pays out as your hero levels up), and beating foes far below your level gives much less XP.",
                "Libraries and bookstores: their shrines hold extra spell pages.",
                "Parks and gardens host dens of Earth, Flight and Gas monsters; fountains host Water dens.",
                "Bars and nightclubs draw thugs and villains at night (8 PM to 4 AM); by day the streets around them are clear.",
            ),
            section(
                "People you meet",
                "Thugs and villains (dark banners) stand on the streets, changing daily: cursed monsters you can't tame. Beat the whole team for loot, then choose one to restore with a Restore Potion and bind it with 5 casts, as at a den; tamed, it joins you still cursed until you battle together.",
                "Traders (green glow) wait by a store in each neighbourhood (about 250 m): groceries, malls and department stores, sports, outdoor, hobby, game, comic, hardware, clothing, shoe and electronics stores, beside its Supply Cache, and sell gear and supplies 20-35% off. Nomads (blue glow) fight alongside two monsters with two swaps each; beat one for gold, Greater Potions and an egg with 3 perfect stats.",
            ),
        ),
    ),
    HelpTopic(
        GameIcon.FIGHT, "Battles",
        listOf(
            section(
                "The basics",
                "Turn-based, in Speed order (the strip at the top shows who's next). Your side matches theirs: one monster means your hero alone, a pack of 3 means your hero and 2 monsters. Dens bring your whole team.",
                "Swap sends a monster in from the bench; your hero can step back and let a monster fight. Every fight is at least your hero and one monster; against a lone foe you pick which monster fights beside you (the rest wait on the bench). If everyone fighting is knocked out (the hero too), it isn't over while someone on the bench can still fight: you pick who steps in. You only lose when nobody is left. Defend blocks all damage until your next turn (not twice in a row).",
                "Battles happen in a painted scene: the dungeon you're in, or the outdoors at this time of day.",
            ),
            section(
                "Moves and types",
                "Each monster has 4 moves with limited uses (each rests back a use every turn it isn't used). Hold a move to see its details.",
                "Seven types, each strong against two and weak to two (the Type chart on the Party tab). Super-effective hits do 1.5x. A move of the monster's own type (STAB) also hits 1.5x.",
                "Statuses show on the fighter's picture: sleep (Zz), shock (bolt), poison, burn and frostbite.",
                "While a status lasts it weakens the fighter: a burn cuts physical Attack to 75%, a shock halves Speed (and 1 turn in 4 it can't move), poison cuts Defense to 80% and stings each turn. A sleeper mostly loses its turns, but 1 time in 5 it lashes out in its sleep anyway.",
            ),
            section(
                "Losing and healing",
                "Healing potions: Potion 35% HP, Greater 60%, Expert 80% and Master, a full heal. Use them in battle, or from the Bag or a monster's page outside it; Use potion picks the smallest one that heals it fully.",
                "Store unlocks, so each tier comes in turn: " + com.monsterquest.core.Item.entries.filter { it.price > 0 && it.minLevel > 0 && (it.kind == com.monsterquest.core.ItemKind.HEAL_HP || it.kind == com.monsterquest.core.ItemKind.HEAL_MP || it.kind == com.monsterquest.core.ItemKind.REVIVE || it.kind == com.monsterquest.core.ItemKind.CAPTURE) }.sortedBy { it.minLevel }.joinToString(", ") { "${it.label} at ${com.monsterquest.core.Stars.levelText(it.minLevel)}" } + ". Potions, Binding Crystals and Restore Potions are there from the start.",
                "Knocked-out monsters wake after about 2 hours, or right away with a Restore Potion. Losing a battle costs 10% of your gold.",
                "Store prices rise if you keep buying the same item (after 3, each costs 15% more, up to 2.5x) and settle back over hours. Walking heals for free. Big-ticket items (500 gold or more, like the Incubator and the Scroll of Renewal) cost 2% more per level, up to 3x. Selling weapons and armor pays less with each piece sold in a day (10% less each, down to 40%), back to full price tomorrow.",
            ),
        ),
    ),
    HelpTopic(
        GameIcon.ORB, "Monsters",
        listOf(
            section(
                "Taming",
                "Get a monster below 50% HP, press Tame, pick a Binding Crystal and trace its glyph in one stroke. Your trace is graded: Fizzle (0.35x odds), Faint (0.7x), Good, Strong (1.3x) or Perfect (1.6x). It counts how much of the glyph you cover, how close you stay to the line and how quickly you finish: a fair attempt is Good, a small wobble Strong, and Perfect takes a steady hand and a quick stroke. Scribbling fizzles. Each type has three patterns, and each species always uses the same one. Rarer monsters get more intricate patterns, with extra time to trace them; better crystals make the pattern simpler (Resonant and Radiant by one step, Prismatic and up by two) and give more time.",
                "Snap Bind: on the very first turn of a wild fight you can gamble a crystal on a strong catch, even at full health. Land it and the rest scatter; miss and they double down.",
                "Berries (Sweet 1.5x, Golden 2.5x) before a cast make it likelier. Every cast has a 2% critical catch.",
            ),
            section(
                "Candy, evolving and levels",
                "Taming gives candy for the line (5 for first forms, 3 otherwise). Spend it on a monster's page to level up, or to evolve once it reaches its evolution level.",
                "The Move Tutor (in the Store, or Move Tutor on a monster's page) teaches a move of the monster's own type early, for its line's candy plus gold. Stronger moves cost more, and each opens 10 levels before the monster would learn it.",
                "A Farwisp, a rare ball of drifting mist, lets you take on one dungeon, den, shrine, villain or nomad on the map from wherever you are: tap it, and when it's out of reach choose Use a Farwisp. It can't be bought: find them in loot boxes, more often in better ones.",
                "Items in the Bag and the Store move: crystals float, potions bubble, food hops, sways or steams, and Fine and Gourmet food glow. Turn on Reduced visual effects in Settings to keep them still.",
                "Levelling is slow: it takes a while to raise a monster, so every battle counts.",
                "Alphas: big first forms with 3 perfect stats and a strong move. They wait in dungeons' Alpha dens.",
            ),
            section(
                "Bonds",
                "Every monster builds a bond with you: +1 for each battle it fights in and wins, and +1 for every 1,000 steps it spends in your team (party or swaps). Your buddy (the first party slot) bonds fastest: +3 per battle and +1 for every 400 steps. Bond hearts show on its page.",
                "Each bond level (at 15, 40, 80, 140 and 220 points) adds 2% to its HP, Attack, Defense and Speed. At bond 5 it's Steadfast: once a battle, a blow that would knock it out leaves it at 1 HP instead.",
            ),
            section(
                "Team synergy",
                "Some types fight better together. With both types somewhere in your party or swap slots, every monster of yours gets a boost: Storm Front (Water + Electric, +5% Speed), Magma Core (Fire + Earth, +5% Defense), Miasma (Gas + Corrupt, +5% Attack), Wildfire (Fire + Flight, +5% Attack) and Tailwind (Flight + Gas, +5% Speed). Your synergies show above the party on the Party tab.",
            ),
            section(
                "Skills, genders and the Journal",
                "Monsters gain a skill at level 30, rolled from a few that suit their kind. An Instinct Stone swaps it for another its line can have, your choice (Change skill on its page); stones are never in the Store, but now and then a trader on the map carries one, for ${com.monsterquest.core.Wanderers.STONE_PRICE} gold. Every monster is male or female except legendaries and mythics.",
                "The Journal records every monster you've seen and caught, with lore, max stats and a star rating for its line. Pin a line to your Wanted list there.",
            ),
        ),
    ),
    HelpTopic(
        GameIcon.HERO, "Your hero",
        listOf(
            section(
                "Your look and the Mirror",
                "Pick your look and name when you begin: male or female, skin, face, eyes, hair and hair colour, ears and your cloak colour.",
                "Change it any time for free: tap your hero or the Mirror button on the Hero tab.",
                "Your hood is down in menus and up in battles and dungeons, where only your eyes show. Turn on Always hood up to keep your face hidden everywhere.",
                "Your weapon is held in your hand. A second weapon is put away: swords, daggers and wands at the hip, bigger weapons across your back.",
            ),
            section(
                "Classes and stats",
                "Each level gives 3 attribute points. At level 5 choose Warrior, Mage or Rogue; at 15 a subclass. Dungeon champions raise a stat for good. With 5 or more points waiting, +5 places five at once. A Scroll of Renewal (Store) sets every attribute back to its start and returns the points you placed to spend again.",
                "Skills open at levels 30, 45 and ★1 · Lv 10, and rank up every 10 levels.",
            ),
            section(
                "Choosing your path",
                "At level ${com.monsterquest.core.CLASS_UNLOCK_LEVEL} pick a class on the Hero tab: Warrior, Mage, Rogue, or stay an Adventurer. The first pick is free and comes with a Rare weapon for that path.",
                "At level ${com.monsterquest.core.SUBCLASS_UNLOCK_LEVEL} pick one of your class's three subclasses (free the first time).",
                "You can change later: a new class costs ${com.monsterquest.core.CLASS_CHANGE_COST} gold and clears your subclass; a new subclass costs ${com.monsterquest.core.SUBCLASS_CHANGE_COST} gold.",
                "Weapons and armor made for your class get +20%. Below are the four paths.",
            ),
            *classPaths().toTypedArray(),
            section(
                "Spells",
                "Learn a spell with 3 spell pages (from shrines, chests, champions and Scholar's Tomes), then rank it up on the Hero tab with more pages and gold. Rank 2 opens at hero level 10, rank 3 at 20, rank 4 at 30 and rank 5 at 40.",
                "In battle, Magic sorts your spells into Attack, Heal and Support, plus Combo. Combos are two spells cast as one, found by experiment: cast two spells that resonate on back-to-back turns, both at rank 3 or higher, and you discover their combo for good (Ember and Gust Bolt make Firewhirl, Mend and Shadow Bolt make Life Steal). There are 24 to find. Gust Bolt pairs with every other attack spell: Firewhirl, Thunderhead, Typhoon, Toxic Gale, Nightwind and Sandstorm. A combo costs one and a half times both spells' Energy, and after any combo you wait 3 moves before the next.",
                "Spell paths: at rank 5 every spell can follow one of two paths, for example a bolt that splits to hit every foe or one that hits harder and burns, shocks or poisons; Mend can cure status or turn extra healing into a shield; Aegis can be bigger or cover the whole team. Each path has 5 mastery ranks that open from level 45 to 65. Each rank takes pages (15, 20, 25, 30, then 35), gold and practice: cast the spell in battle 20, 40, 60, 80, then 100 times since its last rank (combos count for both spells). Scholar's Tomes work on these spells too. Switching paths costs 1,000 gold and keeps your mastery.",
                "Attack spells grow with you: a Mage who puts most points into Magic hits a little harder than a first-form monster of their level with a rank-3 bolt, and about as hard as a fully evolved one at rank 5. That power costs Energy: bolts take 10 and Mud Sling 7, and Mages pay ${com.monsterquest.core.Spells.MAGE_ATTACK_DISCOUNT_PCT}% less for attack spells (8 and 5).",
                "In battle, healing spells show how much they'll heal (with your path and mastery), and the target list shows each ally's HP bar filling.",
                "Bolts of every type, Mud Sling, and support magic: Mend (heal), Aegis (a shield worth half your max HP, more as it ranks up), Fortify (Defense), Haste (Speed), Empower (Attack), Cleanse (cures status and lowered stats) and Healing Circle (heals the whole team).",
                "Energy comes back slowly, faster by walking, at once with a Mana Draught, or with a full night's sleep.",
            ),
            section(
                "Gear",
                "Armor comes in five slots, with at least two kinds each: body (Plate for Warriors, Leather for Rogues, Robe for Mages), head (Hood or Helm), back (Cloak or Mantle, or a rare Furcloak with a fur collar that only dungeon champions carry), legs (Greaves or Leggings) and feet (Boots or Sandals). Each kind suits certain classes, which get +20% from it.",
                "Weapons and armor of your class get +20% and extra stats by rarity. Better materials turn up as you level; diamond is always rare. Smelt gear for parts (Normal 2, Rare 3, Epic 5, Legendary 7) and forge new gear from parts: 5 parts plus gold that grows with your level (60 + 6 per level), a little more than forged gear sells for.",
                "Adventures (Party tab) send a team to real places for gold, items and sometimes eggs while you're away.",
            ),
        ),
    ),
)

/** How to play, in short topics you can open one at a time. */
@Composable
fun HelpScreen(onBack: () -> Unit) {
    var open by rememberSaveable { mutableStateOf<Int?>(0) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
        Column(Modifier.widthIn(max = 640.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconText(GameIcon.BOOK, "How to play", tint = Gold, textColor = Gold, size = 22.dp, style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onBack) { Text("Back") }
            }
            Text(
                "An adventure RPG powered by your real life: get things done, get outside and rest well to grow stronger.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            // Search every topic for a word ("torch", "egg", "trap"...).
            var query by rememberSaveable { mutableStateOf("") }
            androidx.compose.material3.OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search help (torch, egg, trap...)") },
                singleLine = true,
                leadingIcon = { GIcon(GameIcon.BOOK, Modifier.size(18.dp), MaterialTheme.colorScheme.onSurfaceVariant) },
                trailingIcon = { if (query.isNotEmpty()) TextButton(onClick = { query = "" }) { Text("Clear") } },
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            )
            val q = query.trim()
            if (q.length >= 2) {
                val hits = topics.flatMap { t -> t.sections.flatMap { sec -> sec.points.filter { it.contains(q, ignoreCase = true) || sec.title.contains(q, ignoreCase = true) }.map { Triple(t, sec, it) } } }
                Text(
                    if (hits.isEmpty()) "Nothing found for \"$q\"." else "${hits.size} result${if (hits.size == 1) "" else "s"} for \"$q\"",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                hits.forEach { (t, sec, p) ->
                    GameCard(Modifier.padding(vertical = 4.dp)) {
                        Text("${t.title} › ${sec.title}", fontSize = 11.sp, color = Gold, fontWeight = FontWeight.SemiBold)
                        Text(p, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
                    }
                }
                Spacer(Modifier.height(24.dp))
                return@Column
            }
            topics.forEachIndexed { i, t ->
                val expanded = open == i
                GameCard(
                    Modifier.padding(vertical = 4.dp).animateContentSize(),
                    border = if (expanded) Gold else null,
                ) {
                    Row(Modifier.clickable { open = if (expanded) null else i }, verticalAlignment = Alignment.CenterVertically) {
                        GIcon(t.icon, Modifier.size(22.dp), Gold)
                        Spacer(Modifier.width(10.dp))
                        Text(t.title, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text(if (expanded) "-" else "+", color = Gold, fontSize = 18.sp)
                    }
                    if (expanded) {
                        // Subsections, each folding on its own.
                        t.sections.forEach { sec -> HelpSectionRow(sec) }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun HelpSectionRow(sec: HelpSection) {
    var open by rememberSaveable(sec.title) { mutableStateOf(false) }
    Column(Modifier.padding(top = 8.dp).animateContentSize()) {
        Row(Modifier.clickable { open = !open }.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(sec.title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = MaterialTheme.colorScheme.secondary, modifier = Modifier.weight(1f))
            Text(if (open) "\u25B2" else "\u25BC", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (open) {
            sec.points.forEach { p ->
                Row(Modifier.padding(vertical = 3.dp)) {
                    Text("•  ", color = Gold, fontSize = 13.sp)
                    Text(p, fontSize = 13.sp)
                }
            }
        }
    }
}
