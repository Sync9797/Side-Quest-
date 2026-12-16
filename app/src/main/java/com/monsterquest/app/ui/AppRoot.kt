package com.monsterquest.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import com.monsterquest.app.ui.art.HeroOutfit
import com.monsterquest.app.ui.art.ArtQuality
import com.monsterquest.app.ui.art.MonsterArt
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.Alignment
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import com.monsterquest.app.ui.art.GameIcon
import com.monsterquest.app.ui.art.GIcon
import com.monsterquest.app.ui.art.icon
import com.monsterquest.app.ui.art.color
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.launch
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import kotlinx.coroutines.coroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import com.monsterquest.app.GameViewModel

enum class Tab(val label: String, val icon: GameIcon) {
    QUESTS("Today", GameIcon.QUESTS),
    HEALTH("Health", GameIcon.HEART),
    HERO("Hero", GameIcon.HERO),
    MONSTERS("Party", GameIcon.MONSTERS),
    MAP("Map", GameIcon.MAP),
    BAG("Bag", GameIcon.BAG),
    STORE("Store", GameIcon.STORE),
}

/**
 * The bottom menu, left to right. Today is the map with your quests over it,
 * Health has steps, water, sleep and the trail, Hero opens from the top of
 * Party, and the Store sits in Bag beside your items.
 */
private val navTabs = listOf(Tab.QUESTS, Tab.HEALTH, Tab.MONSTERS, Tab.BAG)

/** The menu button a screen belongs under. */
private fun Tab.navParent(): Tab = when (this) {
    Tab.HERO -> Tab.MONSTERS
    Tab.STORE -> Tab.BAG
    // The map is part of Today (opening on the map lowers the sheet).
    Tab.MAP -> Tab.QUESTS
    else -> this
}

@Composable
fun AppRoot(vm: GameViewModel, initialTab: Tab = Tab.QUESTS, initialSettings: Boolean = false) {
    // What you just won, with icons, on top of whatever screen you're on (a dungeon, a battle, the map...).
    androidx.compose.foundation.layout.Box(Modifier.fillMaxSize()) {
        AppScreens(vm, initialTab, initialSettings)
        vm.lootPopup?.let { LootPopupCard(it) { vm.lootPopup = null } }
        vm.availableUpdate?.let { UpdateDialog(vm, it) }
        // Level 50: new weapons, and three mystery chests to choose from (not mid-battle or mid-dungeon).
        val calm = vm.battle == null && vm.state.dungeonRun == null && !com.monsterquest.core.Looks.due(vm.state) && !vm.mirrorOpen
        if (calm && (com.monsterquest.core.ExoticChests.due(vm.state) || vm.exoticReveal != null)) ExoticChestDialog(vm)
        // Level 100: the Centurion reward (not mid-battle or mid-dungeon).
        if (com.monsterquest.core.Centurion.due(vm.state) && vm.battle == null && vm.state.dungeonRun == null) CenturionDialog(vm)
        // A new star (level 51, 101...): the badge turns over, and what it brings. After the level 50 and 100 rewards.
        else if (calm && com.monsterquest.core.Stars.due(vm.state) && !com.monsterquest.core.ExoticChests.due(vm.state) && vm.exoticReveal == null) StarCelebration(vm)
        // The new Farwisp, once everything else has had its moment (and after the tutorial).
        else if (calm && vm.farwispIntro && vm.state.starterChosen && !com.monsterquest.core.ExoticChests.due(vm.state) && vm.exoticReveal == null) FarwispIntro(vm)
        // After an update: what changed (not while an update offer is up).
        if (vm.availableUpdate == null && !com.monsterquest.core.Looks.due(vm.state) && !vm.farwispIntro) vm.whatsNew?.let { WhatsNewDialog(vm, it) }
        // The hidden legendary reached its evolution level: "Oh?..." (not mid-battle or mid-dungeon).
        if (calm && vm.evolutionShow == null && com.monsterquest.core.Mythic.dueToEvolve(vm.state) != null) MythicOhPopup(vm)
        // A chest opening, and what came out.
        vm.boxReveal?.let { ChestReveal(it) { vm.collectBox() } }
        // A finished adventure: one screen with what the team brought back, closed with Next.
        vm.adventureReveal?.let { r ->
            RewardReveal(
                key = r,
                title = if (r.succeeded) "${r.title}: success!" else "${r.title}: driven back",
                tint = if (r.succeeded) Gold else HpYellow,
                rewards = r.rewards,
                note = r.note,
                onDone = vm::dismissAdventureResult,
            )
        }
        // An evolution playing, over everything.
        vm.evolutionShow?.let { EvolutionScreen(it) { vm.finishEvolution() } }
    }
}

/**
 * Level 50: congratulations, and three mystery chests. Pick one: inside is a
 * new exotic weapon (an axe, a bow or a scythe), with its strengths and its
 * trade-off.
 */
@Composable
private fun ExoticChestDialog(vm: GameViewModel) {
    val revealed = vm.exoticReveal
    androidx.compose.material3.AlertDialog(
        onDismissRequest = {},
        title = {
            Text(
                if (revealed == null) "Level ${com.monsterquest.core.ExoticChests.LEVEL}! New weapons" else revealed.name,
                color = Gold, fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (revealed == null) {
                    Text(
                        "Congratulations! Exotic weapons now join the world: axes, bows and scythes. They're hard for every class to master " +
                            "(${com.monsterquest.core.EXOTIC_MASTERY_BATTLES} battles before the unfamiliar-weapon penalty wears off), and each has a trade-off. " +
                            "Choose one of these mystery chests: each holds a different one.",
                        fontSize = 13.sp,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly) {
                        (0 until 3).forEach { i ->
                            Column(
                                Modifier
                                    .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                                    .clickable { vm.openExoticChest(i) }
                                    .padding(8.dp)
                                    .readyGlow(true),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                com.monsterquest.app.ui.art.GIcon(com.monsterquest.app.ui.art.GameIcon.CHEST, Modifier.size(56.dp), Gold)
                                Text("?", color = Gold, fontWeight = FontWeight.Black, fontSize = 18.sp)
                            }
                        }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        com.monsterquest.app.ui.art.GIcon(revealed.type.icon(), Modifier.size(40.dp), Gold)
                        Spacer(Modifier.width(10.dp))
                        Text("${revealed.rarity.label} ${revealed.type.label}", fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Strengths: ${revealed.type.description}.", fontSize = 13.sp)
                    Text("Trade-off: ${revealed.type.drawback}.", fontSize = 13.sp, color = HpRed, modifier = Modifier.padding(top = 4.dp))
                    Text(revealed.summary(vm.state.hero.heroClass), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
                    Text("It's in your Bag. Equip it on the Hero tab.", fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                }
            }
        },
        confirmButton = {
            if (revealed != null) androidx.compose.material3.TextButton(onClick = { vm.dismissExoticReveal() }) { Text("Take it") }
        },
    )
}

/** Level 100: the Centurion title, a glowing frame, and a legendary egg of your choice. */
@Composable
private fun CenturionDialog(vm: GameViewModel) {
    var pick by remember { mutableStateOf<String?>(null) }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = {},
        title = { Text("Centurion!", color = Gold, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "You've reached ${com.monsterquest.core.Stars.levelText(com.monsterquest.core.Centurion.LEVEL)}. You take the title Centurion, and a golden frame glows around you on the map. " +
                        "Choose a legendary egg (with ${com.monsterquest.core.Centurion.PERFECT_STATS} perfect stats) to hatch by walking:",
                    fontSize = 13.sp,
                )
                com.monsterquest.core.Centurion.choices().forEach { sp ->
                    val on = pick == sp.id
                    Row(
                        Modifier.fillMaxWidth().padding(top = 6.dp)
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                            .background(if (on) Gold.copy(alpha = 0.2f) else androidx.compose.ui.graphics.Color.Transparent)
                            .clickable { pick = sp.id }
                            .padding(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        com.monsterquest.app.ui.art.MonsterArt(sp, Modifier.size(44.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(sp.name, fontWeight = FontWeight.SemiBold)
                            Text(sp.typeLabel, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = { pick?.let { vm.claimCenturion(it) } }, enabled = pick != null) { Text("Take the egg") }
        },
    )
}

/** Shown once after an update: the new version's release notes, as points. */
@Composable
private fun WhatsNewDialog(vm: GameViewModel, points: List<String>) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = { vm.dismissWhatsNew() },
        title = { Text("What's new in ${vm.installedVersion}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                points.forEach { p ->
                    Row(Modifier.padding(vertical = 3.dp)) {
                        Text("•  ", color = Gold, fontSize = 13.sp)
                        Text(p, fontSize = 13.sp)
                    }
                }
            }
        },
        confirmButton = { androidx.compose.material3.TextButton(onClick = { vm.dismissWhatsNew() }) { Text("Let's go") } },
    )
}

/**
 * A newer version is out: what changed, and Update, which installs it from
 * inside the game (the download streams into Android's installer, no file is
 * left behind). If the release has no APK, Download opens its page instead.
 */
@Composable
private fun UpdateDialog(vm: GameViewModel, u: com.monsterquest.app.data.AvailableUpdate) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val pct = vm.updateDownloading
    androidx.compose.material3.AlertDialog(
        onDismissRequest = { if (pct == null) vm.dismissUpdate(skip = false) },
        title = { Text("Update available: ${u.version}") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    if (u.apkUrl != null) "You have ${vm.installedVersion}. Tap Update: it downloads and installs right here, and your save is kept."
                    else "You have ${vm.installedVersion}. Download the new version and open it to install; your save is kept.",
                    fontSize = 13.sp,
                )
                if (pct != null) {
                    androidx.compose.material3.LinearProgressIndicator(progress = { pct / 100f }, modifier = Modifier.fillMaxWidth().padding(top = 10.dp), color = Gold)
                    Text("Downloading... $pct%", fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                }
                vm.updateInstallNote?.let { Text(it, fontSize = 12.sp, color = Gold, modifier = Modifier.padding(top = 8.dp)) }
                // A way round the in-game installer: the browser downloads the APK and Android's own installer opens it.
                if (u.apkUrl != null && pct == null) {
                    androidx.compose.material3.TextButton(
                        onClick = { runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(u.apkUrl))) } },
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                    ) { Text("Download in browser instead", fontSize = 13.sp) }
                }
                val points = com.monsterquest.core.ReleaseNotes.points(u.notes)
                if (points.isNotEmpty()) {
                    Text("What's new", fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 10.dp))
                    points.take(12).forEach { p ->
                        Row(Modifier.padding(vertical = 2.dp)) {
                            Text("•  ", color = Gold, fontSize = 12.sp)
                            Text(p, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (u.apkUrl != null) {
                androidx.compose.material3.TextButton(onClick = vm::installUpdate, enabled = pct == null) { Text("Update") }
            } else {
                androidx.compose.material3.TextButton(onClick = {
                    runCatching {
                        context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(u.downloadUrl)))
                    }
                    vm.dismissUpdate(skip = false)
                }) { Text("Download") }
            }
        },
        dismissButton = {
            if (pct == null) Row {
                androidx.compose.material3.TextButton(onClick = { vm.dismissUpdate(skip = true) }) { Text("Skip this version") }
                androidx.compose.material3.TextButton(onClick = { vm.dismissUpdate(skip = false) }) { Text("Later") }
            }
        },
    )
}

@Composable
private fun AppScreens(vm: GameViewModel, initialTab: Tab, initialSettings: Boolean) {
    val state = vm.state
    ArtQuality.reduced = state.settings.reducedEffects
    if (!state.starterChosen) {
        // A new player: the basics, then the tutorial dungeon, where the starter joins in the first room.
        val run = state.dungeonRun
        when {
            run != null -> DungeonScreen(vm, run)
            // First, who sets out: the hero's look and name.
            com.monsterquest.core.Looks.due(state) -> LookScreen(vm, firstTime = true)
            else -> TutorialIntro(onStart = vm::startTutorial)
        }
        return
    }
    val focus = state.focus
    if (focus != null) {
        FocusOverlay(focus, onGiveUp = vm::giveUpFocus, onDone = vm::onFocusTimerDone, penaltyGold = com.monsterquest.core.GameEngine.focusPenalty(state))
        return
    }
    // A one-on-one fight is about to start: who goes first? (A dialog, so it shows over any screen.)
    vm.leadChoice?.let { c -> LeadPicker(vm, c, HeroOutfit.of(state, hoodDown = false)) }
    val battle = vm.battle
    if (battle != null) {
        BattleScreen(battle, onAction = vm::battleAction, onClose = vm::closeBattle, onNext = vm::nextVillainMonster, outfit = HeroOutfit.of(state, hoodDown = false), onTarget = vm::selectTarget, onReplace = vm::replaceFainted, onLearn = vm::learnMove, speed = state.settings.battleSpeed.factor, scene = vm.scene)
        return
    }
    // Inside a dungeon: its rooms take over the screen until you leave.
    state.dungeonRun?.let { run ->
        DungeonScreen(vm, run)
        return
    }
    // Players from before customization pick a look once; the Mirror reopens it any time.
    if (com.monsterquest.core.Looks.due(state) || vm.mirrorOpen) {
        LookScreen(vm, firstTime = com.monsterquest.core.Looks.due(state))
        return
    }

    var tab by rememberSaveable { mutableStateOf(initialTab) }
    var settingsOpen by rememberSaveable { mutableStateOf(initialSettings) }
    // A widget asked for a screen: eggs are in the Bag, adventures under Monsters.
    androidx.compose.runtime.LaunchedEffect(vm.openTarget) {
        when (vm.openTarget) {
            "eggs" -> tab = Tab.BAG
            "adventures" -> { tab = Tab.MONSTERS; vm.monstersTabRequest = 2 }
            "quests" -> tab = Tab.QUESTS
            else -> return@LaunchedEffect
        }
        settingsOpen = false
        vm.openTarget = null
    }
    // Back steps out of Settings and Health, then from Hero to Party, then from any tab
    // to Today; only Back on Today leaves the app.
    BackHandler(enabled = !settingsOpen && tab.navParent() != Tab.QUESTS) { tab = if (tab == Tab.HERO) Tab.MONSTERS else Tab.QUESTS }
    BackHandler(enabled = settingsOpen) { settingsOpen = false }
    // The health strip on Today opens the Health tab.
    LaunchedEffect(vm.healthPage) {
        if (vm.healthPage) {
            tab = Tab.HEALTH
            settingsOpen = false
            vm.healthPage = false
        }
    }
    val snackbar = remember { SnackbarHostState() }
    val msg = vm.message
    LaunchedEffect(msg) {
        if (msg != null) {
            vm.clearMessage()
            snackbar.showSnackbar(msg)
        }
    }

    vm.focusResult?.let { text ->
        AlertDialog(
            onDismissRequest = vm::dismissFocusResult,
            title = { Text(if (vm.focusSucceeded) "Session complete!" else "Session failed") },
            text = { Text(text) },
            confirmButton = { TextButton(onClick = vm::dismissFocusResult) { Text("OK") } },
        )
    }

    // Monsters that levelled up training during a phone-free session (after its result is closed).
    if (vm.focusResult == null) {
        vm.trainingLevelUps.firstOrNull()?.let { up ->
            LevelUpDialog(up, null, 0, 1, onLearn = vm::learnMove) { vm.dismissTrainingLevelUp() }
        }
    }

    // A brand-new player: a short welcome, then the First steps checklist on Home.
    if (com.monsterquest.core.Tutorial.showIntro(state)) WelcomeDialog(state.hero.name) { vm.finishIntro() }

    // A finished adventure with rewards is a full screen drawn over everything (in AppRoot); this is the plain-text fallback.
    if (vm.adventureReveal == null) vm.adventureResult?.let { text ->
        AlertDialog(
            onDismissRequest = vm::dismissAdventureResult,
            title = { Text(if (vm.adventureSucceeded) "Adventure complete!" else "Adventure failed") },
            text = { Text(text) },
            confirmButton = { TextButton(onClick = vm::dismissAdventureResult) { Text("OK") } },
        )
    }

    vm.boxResult?.let { text ->
        AlertDialog(
            onDismissRequest = vm::dismissBoxResult,
            title = { Text(if (vm.boxBoss != null) "A boss emerges!" else "Loot box opened!") },
            text = { Text(text) },
            confirmButton = { TextButton(onClick = vm::dismissBoxResult) { Text(if (vm.boxBoss != null) "Fight!" else "Awesome") } },
        )
    }


    if (state.villainSpoils.isNotEmpty()) SpoilsDialog(vm)
    // Yesterday's gains and last night's sleep, on the first open each morning.
    if (vm.showRecap) MorningRecap(vm)
    if (state.starterGiftPending && !vm.starterGiftLater) StarterGiftDialog(vm)
    state.pendingDenCatch?.let { DenCatchDialog(vm, it) }
    // A den cast: the crystal shakes before the result.
    vm.denSeal?.let { (roll, _) -> BindingSeal(roll, Gold, "The binding burst apart (no harm done). Try another cast!", vm::finishDenSeal) }

    // The menu stays at the bottom on every screen size, folded or open, so it's
    // always within thumb reach.
    Box(Modifier.fillMaxSize()) {
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                // Each tap gives its icon a little move of its own.
                val taps = remember { androidx.compose.runtime.mutableStateMapOf<Tab, Int>() }
                val item: @Composable RowScope.(Tab) -> Unit = { t ->
                    NavigationBarItem(
                        selected = tab.navParent() == t && !settingsOpen,
                        onClick = { tab = t; settingsOpen = false; vm.healthPage = false; taps[t] = (taps[t] ?: 0) + 1 },
                        icon = { NavIcon(t, taps[t] ?: 0) },
                        label = { Text(t.label, maxLines = 1, softWrap = false, fontSize = 11.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                            indicatorColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                        ),
                    )
                }
                navTabs.forEach { item(it) }
            }
        },
    ) { padding ->
        Row(Modifier.fillMaxSize().padding(padding)) {
            Column(Modifier.weight(1f).fillMaxHeight()) {
                ResourceHeader(
                    state.hero.level, state.gold, state.torches,
                    onSettings = { settingsOpen = !settingsOpen },
                    saverOn = vm.batterySaver,
                    onSaver = { vm.batterySaver = !vm.batterySaver },
                    xpFraction = state.hero.xp.toFloat() / com.monsterquest.core.heroXpForNext(state.hero.level).coerceAtLeast(1),
                    torchCap = com.monsterquest.core.Torches.cap(state),
                )
                // Pages fade into each other, so leaving the map doesn't flash.
                val page: Tab? = if (settingsOpen) null else tab.navParent()
                androidx.compose.animation.Crossfade(
                    targetState = page,
                    animationSpec = androidx.compose.animation.core.tween(240),
                    modifier = Modifier.weight(1f).fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background),
                    label = "page",
                ) { shown ->
                // While a page fades out, it keeps showing what it showed.
                val pt = if (shown != null && tab.navParent() == shown) tab else shown ?: tab
                if (shown == null) {
                    SettingsScreen(vm) { settingsOpen = false }
                } else when (pt) {
                    Tab.HEALTH -> HealthPage(vm)
                    Tab.QUESTS, Tab.MAP -> TodayScreen(vm, openOnMap = pt == Tab.MAP)
                    Tab.HERO -> Column(Modifier.fillMaxSize()) {
                        BackRow("Party", { tab = Tab.MONSTERS }, Modifier.padding(horizontal = 8.dp))
                        Box(Modifier.weight(1f)) { HeroScreen(vm) }
                    }
                    Tab.MONSTERS -> Column(Modifier.fillMaxSize()) {
                        PartyHeroCard(vm, { tab = Tab.HERO }, Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
                        Box(Modifier.weight(1f)) { MonstersScreen(vm) }
                    }
                    Tab.BAG, Tab.STORE -> Column(Modifier.fillMaxSize()) {
                        SegmentedTabs(
                            listOf("Items", "Store"),
                            if (pt == Tab.STORE) 1 else 0,
                            { tab = if (it == 1) Tab.STORE else Tab.BAG },
                            Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        )
                        Box(Modifier.weight(1f)) { if (pt == Tab.STORE) StoreScreen(vm) else BagScreen(vm) }
                    }
                }
                }
            }
        }
    }
    // Battery saver: black screen on top while the map keeps running underneath.
    if (vm.batterySaver) BatterySaverOverlay(vm)
    // Wild monsters that found you while walking in battery-saver mode (from any screen).
    vm.secretAmbush?.let { SecretAmbushPopup(vm, it) }
    if (vm.drivingWarning) DrivingWarning { vm.drivingWarning = false }
    }
}

/** Moving faster than 15 mph: monsters stop appearing, and a reminder to keep your eyes on the road. */
@Composable
private fun DrivingWarning(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Moving too fast") },
        text = {
            Text(
                "You're going faster than ${com.monsterquest.core.SpeedGuard.LIMIT_MPH.toInt()} mph, so monsters have stopped " +
                    "appearing.\n\nPlease don't play while driving. Keep your eyes on the road. If you're a passenger, enjoy " +
                    "the ride: monsters come back once you're on foot again.",
            )
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("I'm not driving") } },
    )
}

/** A den monster is beaten: a few throws to tame it before it slips away. */
@Composable
private fun DenCatchDialog(vm: GameViewModel, c: com.monsterquest.core.DenCatch) {
    val m = c.monster
    val pct = (com.monsterquest.core.Dens.throwOdds(m, c.bait) * 100).toInt()
    val perfectPct = (com.monsterquest.core.Dens.throwOdds(m, c.bait, com.monsterquest.core.TraceGrade.PERFECT) * 100).toInt()
    var casting by remember { mutableStateOf(false) }
    if (casting) {
        val glyph = remember(m.uid) { com.monsterquest.core.Binding.glyphFor(m.species) }
        BindingCast(
            title = "Binding the ${m.species.name}",
            glyph = glyph,
            gradeOdds = com.monsterquest.core.TraceGrade.entries.associateWith { (com.monsterquest.core.Dens.throwOdds(m, c.bait, it) * 100).toInt() },
            onCancel = { casting = false },
        ) { grade ->
            casting = false
            vm.denThrow(grade)
        }
    }
    val overall = (com.monsterquest.core.Dens.oddsOver(m, c.throwsLeft, c.bait) * 100).toInt()
    val berries = com.monsterquest.core.Item.entries.filter { it.kind == com.monsterquest.core.ItemKind.BAIT && vm.state.count(it) > 0 && c.bait < it.power }
    val bonus = c.throwsTotal - com.monsterquest.core.Dens.BASE_THROWS
    AlertDialog(
        onDismissRequest = {},
        title = { Text(if (c.restored) "Bind the ${m.species.name} before it flees!" else "Tame the ${m.species.name}!") },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                MonsterArt(m.species, Modifier.size(110.dp), shiny = m.shiny)
                Text("Lv ${m.level} • ${com.monsterquest.core.GameEngine.perfectStatCount(m)} perfect stats", fontWeight = FontWeight.SemiBold)
                Text(
                    "Catch rate: $pct%" + if (c.bait > 1.0) " on this cast (berry ${c.bait}x)" else " per cast",
                    fontWeight = FontWeight.SemiBold,
                    color = Gold,
                    modifier = Modifier.padding(top = 6.dp),
                )
                Text(
                    "$overall% to tame it with your ${c.throwsLeft} cast${if (c.throwsLeft == 1) "" else "s"} left, at a Good trace " +
                        "(including a 2% critical catch on every cast). A Perfect trace gives ${perfectPct}%." +
                        if (bonus > 0) " +$bonus cast${if (bonus == 1) "" else "s"} for your monsters still standing." else "",
                    fontSize = 13.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    repeat(c.throwsTotal) { i ->
                        GIcon(GameIcon.ORB, Modifier.size(18.dp), if (i < c.throwsLeft) Gold else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f))
                    }
                }
                // Feed a berry before the next throw (it doesn't use a throw).
                berries.forEach { berry ->
                    OutlinedButton(onClick = { vm.denFeed(berry) }, modifier = Modifier.padding(top = 4.dp)) {
                        GIcon(berry.icon(), Modifier.size(16.dp), berry.color())
                        Spacer(Modifier.width(6.dp))
                        Text("Feed ${berry.label} x${vm.state.count(berry)}  •  ${berry.power}x", fontSize = 13.sp)
                    }
                }
                if (vm.state.storageFull) Text("Monster storage is full: make room first.", color = HpRed, fontSize = 12.sp)
            }
        },
        confirmButton = {
            Button(
                onClick = { if (vm.state.settings.simpleCasting) vm.denThrow() else casting = true },
                enabled = !vm.state.storageFull,
            ) { Text("Cast Binding") }
        },
        dismissButton = { TextButton(onClick = vm::denGiveUp) { Text("Let it go") } },
    )
}

/** For players from before 0.5: pick one of the new starters, free. */
@Composable
private fun StarterGiftDialog(vm: GameViewModel) {
    val level = com.monsterquest.core.GameEngine.giftStarterLevel(vm.state.hero.level)
    AlertDialog(
        onDismissRequest = { vm.starterGiftLater = true },
        title = { Text("New starters have arrived!") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "Thanks for playing from the start. Three rare starters joined Side Quest: pick one to join you " +
                        "at level $level. Each evolves twice into a pseudo-legendary.",
                    fontSize = 13.sp,
                )
                com.monsterquest.core.GameEngine.starters.map { com.monsterquest.core.Bestiary.get(it) }.forEach { sp ->
                    Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        MonsterArt(sp, Modifier.size(56.dp))
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(sp.name, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${sp.typeLabel} • " + com.monsterquest.core.Bestiary.lineOf(sp).drop(1).joinToString(" > ") { it.name },
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        SmallButton("Choose", { vm.claimStarterGift(sp.id) })
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { vm.starterGiftLater = true }) { Text("Decide later") } },
    )
}

/** After beating a villain's team: choose one of their monsters to restore, then bind it like a den's. */
@Composable
private fun SpoilsDialog(vm: GameViewModel) {
    val s = vm.state
    val potions = s.count(com.monsterquest.core.Item.RESTORE_POTION)
    AlertDialog(
        onDismissRequest = vm::dismissSpoils,
        title = { Text("Restore a cursed monster?") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(
                    "Choose one of their monsters and use a Restore Potion on it. The curse loosens, and then you have " +
                        "${com.monsterquest.core.Villains.RESTORE_THROWS} Binding casts to tame it, as at a den. Tamed, it joins you still " +
                        "carrying the shadow curse until you battle together. You have $potions.",
                    fontSize = 13.sp,
                )
                if (s.storageFull) Text("Your monster storage is full.", color = HpRed, fontSize = 13.sp)
                s.villainSpoils.forEachIndexed { i, m ->
                    Row(Modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        MonsterArt(m.species, Modifier.size(48.dp))
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(m.displayName, fontWeight = FontWeight.SemiBold)
                            Text("Lv ${m.level} ${m.species.typeLabel}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        SmallButton("Restore", { vm.redeemVillainMonster(i) }, enabled = potions > 0 && !s.storageFull)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = vm::dismissSpoils) { Text("Leave them") } },
    )
}

/** Before a fight against a lone foe: pick the monster who fights beside your hero; the rest wait on the bench. */
@Composable
private fun LeadPicker(vm: GameViewModel, choice: GameViewModel.LeadChoice, @Suppress("UNUSED_PARAMETER") outfit: HeroOutfit) {
    androidx.compose.material3.AlertDialog(
        // Backing out still starts the fight, with the first monster in your party.
        onDismissRequest = { vm.chooseLead(null) },
        title = { Text("Who fights beside you?") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "${choice.enemy.displayName} (Lv ${choice.enemy.level}) stands alone. ${vm.state.hero.name} fights with one monster; the others wait on the bench and can swap in.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                choice.options.forEach { m ->
                    LeadRow(
                        title = m.displayName,
                        subtitle = "Lv ${m.level} ${m.species.typeLabel}" + if (m.damage > 0) " • hurt" else "",
                        onClick = { vm.chooseLead(m.uid) },
                    ) { MonsterArt(m.species, Modifier.size(44.dp), shiny = m.shiny) }
                }
            }
        },
        confirmButton = {},
    )
}

@Composable
private fun LeadRow(title: String, subtitle: String, onClick: () -> Unit, art: @Composable () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        art()
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/**
 * A menu icon that answers a tap: the Today scroll unrolls from its top rod, the Health heart
 * beats twice, the Party paw presses its print down, and the Bag shakes.
 * Quick, then still.
 */
@Composable
private fun NavIcon(t: Tab, taps: Int) {
    val scaleX = remember { androidx.compose.animation.core.Animatable(1f) }
    val scaleY = remember { androidx.compose.animation.core.Animatable(1f) }
    val tilt = remember { androidx.compose.animation.core.Animatable(0f) }
    val lift = remember { androidx.compose.animation.core.Animatable(0f) }
    val shift = remember { androidx.compose.animation.core.Animatable(0f) }
    val fade = remember { androidx.compose.animation.core.Animatable(1f) }
    /** How much of the icon shows, from the top (the scroll unrolling). */
    val reveal = remember { androidx.compose.animation.core.Animatable(1f) }
    LaunchedEffect(taps) {
        if (taps == 0) return@LaunchedEffect
        val tw = { ms: Int -> androidx.compose.animation.core.tween<Float>(ms, easing = androidx.compose.animation.core.FastOutSlowInEasing) }
        when (t) {
            Tab.QUESTS -> {
                // The scroll unrolls: drawn in from the top rod down, never stretched,
                // dropping a touch as it opens, then settling.
                reveal.snapTo(0.18f); lift.snapTo(-2f)
                launch { lift.animateTo(0f, androidx.compose.animation.core.spring(dampingRatio = 0.5f, stiffness = 500f)) }
                reveal.animateTo(1f, tw(360))
            }
            Tab.HEALTH -> {
                // A heartbeat: lub-dub, a pause's breath, lub-dub.
                suspend fun pulse(to: Float, ms: Int) = coroutineScope {
                    launch { scaleX.animateTo(to, tw(ms)) }
                    scaleY.animateTo(to, tw(ms))
                }
                pulse(1.28f, 100); pulse(1f, 110)
                pulse(1.18f, 90); pulse(1f, 180)
            }
            Tab.MONSTERS -> {
                // The paw comes down from above and presses its print in, then lifts off the squash.
                lift.snapTo(-9f); fade.snapTo(0.25f); scaleX.snapTo(1.45f); scaleY.snapTo(1.45f)
                coroutineScope {
                    launch { lift.animateTo(0f, tw(150)) }
                    launch { fade.animateTo(1f, tw(150)) }
                    launch { scaleX.animateTo(1.08f, tw(150)) }
                    scaleY.animateTo(0.82f, tw(150))
                }
                val settle = androidx.compose.animation.core.spring<Float>(dampingRatio = 0.4f, stiffness = 600f)
                launch { scaleX.animateTo(1f, settle) }
                scaleY.animateTo(1f, settle)
            }
            Tab.BAG -> {
                // A shake side to side, rocking as it goes.
                val shake = androidx.compose.animation.core.keyframes<Float> {
                    durationMillis = 420
                    -5f at 50; 5f at 110; -4f at 170; 4f at 230; -2f at 290; 1f at 350; 0f at 420
                }
                launch { tilt.animateTo(0f, androidx.compose.animation.core.keyframes { durationMillis = 420; -9f at 50; 9f at 110; -7f at 170; 6f at 230; -3f at 290; 0f at 420 }) }
                shift.animateTo(0f, shake)
            }
            else -> {}
        }
    }
    val density = androidx.compose.ui.platform.LocalDensity.current
    GIcon(
        t.icon,
        Modifier.size(24.dp).drawWithContent {
            if (reveal.value >= 1f) drawContent()
            else clipRect(bottom = size.height * reveal.value) { this@drawWithContent.drawContent() }
        }.graphicsLayer {
            this.scaleX = scaleX.value; this.scaleY = scaleY.value
            rotationZ = tilt.value
            translationY = with(density) { lift.value.dp.toPx() }
            translationX = with(density) { shift.value.dp.toPx() }
            alpha = fade.value
            // The scroll unrolls from its top; everything else moves about its middle.
            transformOrigin = if (t == Tab.QUESTS) androidx.compose.ui.graphics.TransformOrigin(0.5f, 0f) else androidx.compose.ui.graphics.TransformOrigin.Center
        },
    )
}
