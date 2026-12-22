package com.monsterquest.app.ui

import androidx.activity.compose.BackHandler
import android.app.Activity
import android.view.WindowManager
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.runtime.DisposableEffect
import com.monsterquest.app.ui.art.GameIcon
import com.monsterquest.app.ui.art.GIcon
import androidx.compose.foundation.layout.size
import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.clickable
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.TextButton
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monsterquest.app.GameViewModel
import com.monsterquest.core.FOCUS_DURATIONS
import com.monsterquest.core.POMODORO_ROUNDS
import com.monsterquest.core.POMODORO_STYLES
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import com.monsterquest.core.FocusSession
import com.monsterquest.core.GameEngine
import com.monsterquest.core.LootBoxes
import com.monsterquest.core.MAX_LOOT_BOXES
import kotlinx.coroutines.delay

/** Card on the Quests tab for starting a phone-free session. */
@Composable
fun FocusCard(vm: GameViewModel) {
    var timerMinutes by remember { mutableIntStateOf(30) }
    val settings = vm.state.settings
    val pomodoro = settings.focusPomodoro
    val (workMin, breakMin) = POMODORO_STYLES.getOrElse(settings.pomodoroStyle) { POMODORO_STYLES[0] }
    val rounds = settings.pomodoroRounds.takeIf { it in POMODORO_ROUNDS } ?: 4
    // Rewards go by the minutes spent focusing (a pomodoro's breaks don't count).
    val minutes = if (pomodoro) workMin * rounds else timerMinutes
    val begin = { if (pomodoro) vm.startPomodoro(workMin, breakMin, rounds) else vm.startFocus(timerMinutes) }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        // Start either way; without notifications the session still works, it's just silent.
        begin()
    }
    val open = settings.focusOpen
    GameCard(border = MpBlue) {
        // Tap the title to fold the card to one line (remembered).
        Row(
            Modifier
                .fillMaxWidth()
                .clickable { vm.updateSettings { it.copy(focusOpen = !open) } }
                .testTag("focus-header"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GIcon(GameIcon.PHONE_OFF, Modifier.size(20.dp), MpBlue)
            Spacer(Modifier.width(8.dp))
            Text("Phone-free challenge", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Text(if (open) "▴" else "▾", fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        DropdownReveal(open) {
        Column {
        SegmentedTabs(
            listOf("Timer", "Pomodoro"),
            if (pomodoro) 1 else 0,
            { i -> vm.updateSettings { it.copy(focusPomodoro = i == 1) } },
            Modifier.padding(bottom = 8.dp),
        )
        Text(
            if (pomodoro) "Focus in rounds with short breaks between. Phone down during each round; on a break, use your phone freely and come back when it ends."
            else "Start a timer and put your phone down. The screen stays on with the timer; stay in the game until time's up to earn rewards.",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        if (pomodoro) {
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                POMODORO_STYLES.forEachIndexed { i, (w, b) ->
                    SmallButton("$w min · $b break", { vm.updateSettings { it.copy(pomodoroStyle = i) } }, Modifier.weight(1f).testTag("pomodoro_style_$w"), outlined = w != workMin)
                }
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                POMODORO_ROUNDS.forEach { r ->
                    SmallButton("$r rounds", { vm.updateSettings { it.copy(pomodoroRounds = r) } }, Modifier.weight(1f).testTag("pomodoro_rounds_$r"), outlined = r != rounds)
                }
            }
            val total = minutes + breakMin * (rounds - 1)
            Text(
                "$minutes min focused · ${formatDuration(total * 60_000L)} in all",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        } else {
            // Two rows of three so the chips fit on the narrowest screens.
            FOCUS_DURATIONS.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { m ->
                        SmallButton("$m min", { timerMinutes = m }, Modifier.weight(1f), outlined = m != timerMinutes)
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "Win a loot box: " + LootBoxes.odds(minutes).entries.joinToString(" • ") { (r, pct) -> "Lv ${r.level} $pct%" },
            fontSize = 12.sp,
            color = HpGreen,
        )
        // Long sessions pay extra on top of the box.
        val bonus = GameEngine.focusBonus(minutes)
        val extras = buildList {
            if (minutes >= GameEngine.HALF_WALK_MINUTES) add("half the walk to open")
            if (bonus.tomePages > 0) add("a Scholar's Tome (${bonus.tomePages} pages for a spell you choose)")
            if (bonus.levelShare > 0) add("party training (+${(bonus.levelShare * 100).toInt()}% of a level)")
            if (bonus.energyRefill > 0) add(if (bonus.energyRefill >= 100) "full Energy" else "+${bonus.energyRefill}% Energy")
        }
        if (extras.isNotEmpty()) {
            Text("Plus: " + extras.joinToString(", ") + ".", fontSize = 12.sp, color = Gold, fontWeight = FontWeight.SemiBold)
        }
        Text(
            "Boxes unlock by walking: Lv 1 = 1 mi, Lv 2 = 3 mi, Lv 3 = 5 mi, Lv 4 = 10 mi. Level 4 boxes (boss inside!) need 60+ minutes.",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            (if (pomodoro) "Leave the game during a round: " else "Leave the game early: ") + "−${GameEngine.focusPenalty(vm.state)} gold, −1 hunt token",
            fontSize = 12.sp,
            color = HpRed,
        )
        Spacer(Modifier.height(8.dp))
        val full = vm.state.lootBoxes.size >= MAX_LOOT_BOXES
        Button(
            onClick = {
                if (Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                else begin()
            },
            enabled = !full,
            modifier = Modifier.fillMaxWidth().testTag("focus_start"),
        ) {
            Text(
                when {
                    full -> "Box storage full ($MAX_LOOT_BOXES). Open one in the Bag"
                    pomodoro -> "Start $rounds-round pomodoro"
                    else -> "Start $minutes-minute session"
                },
            )
        }
        }
        }
    }
}

/**
 * Shown while a session runs: the countdown, with the screen kept on so the
 * phone never locks. After a few seconds it dims to a dark, low-brightness
 * timer (tap to brighten). Leaving the game fails the session.
 */
@Composable
fun FocusOverlay(session: FocusSession, onGiveUp: () -> Unit, onDone: () -> Unit = {}, penaltyGold: Int? = null) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var lastTouch by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(session.id) {
        while (true) {
            now = System.currentTimeMillis()
            if (now >= session.endMs) onDone()
            delay(1_000)
        }
    }
    var confirmGiveUp by remember { mutableStateOf(false) }
    val phase = session.phaseAt(now)
    val onBreak = phase.onBreak
    // A break keeps the screen bright: it's free time.
    val dimmed = !confirmGiveUp && !onBreak && now - lastTouch > DIM_AFTER_MS
    // Back would leave the game and fail the session; just brighten the screen instead.
    BackHandler { lastTouch = System.currentTimeMillis() }
    val activity = LocalContext.current as? Activity
    DisposableEffect(activity) {
        activity?.window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            activity?.window?.let {
                it.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                it.attributes = it.attributes.apply { screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE }
            }
        }
    }
    LaunchedEffect(dimmed) {
        activity?.window?.let {
            it.attributes = it.attributes.apply {
                screenBrightness = if (dimmed) 0.02f else WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            }
        }
    }
    val left = (session.endMs - now).coerceAtLeast(0)
    // A pomodoro counts down the round (or break) it's in.
    val shown = (phase.endsMs - now).coerceAtLeast(0)

    if (confirmGiveUp) {
        GiveUpDialog(
            left,
            penaltyGold,
            onKeepGoing = { confirmGiveUp = false; lastTouch = System.currentTimeMillis() },
            onGiveUp = { confirmGiveUp = false; onGiveUp() },
        )
    }
    Surface(
        Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { lastTouch = System.currentTimeMillis() } },
        color = if (dimmed) Color.Black else MaterialTheme.colorScheme.background,
    ) {
        Box(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp), contentAlignment = Alignment.Center) {
            Column(Modifier.widthIn(max = 480.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                val dim = Color(0xFF4A5557)
                GIcon(GameIcon.PHONE_OFF, Modifier.size(72.dp), if (dimmed) dim else if (onBreak) HpGreen else MpBlue)
                Text(
                    when {
                        !session.pomodoro -> "Phone-free session"
                        onBreak -> "Break time"
                        else -> "Focus · round ${phase.round} of ${session.rounds}"
                    },
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (dimmed) dim else if (onBreak) HpGreen else Gold,
                    modifier = Modifier.testTag("focus_phase"),
                )
                if (session.pomodoro) {
                    Spacer(Modifier.height(10.dp))
                    PomodoroDots(session, phase, dimmed)
                }
                Spacer(Modifier.height(12.dp))
                val h = shown / 3_600_000
                val m = (shown / 60_000) % 60
                val sec = (shown / 1000) % 60
                Text(
                    if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%02d:%02d".format(m, sec),
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Black,
                    color = if (dimmed) Color(0xFF6B7779) else MaterialTheme.colorScheme.onSurface,
                )
                Spacer(Modifier.height(12.dp))
                if (session.pomodoro) {
                    Text(
                        "${formatDuration(left)} left in all",
                        fontSize = 14.sp,
                        color = if (dimmed) dim else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                }
                Text(
                    when {
                        dimmed -> "Tap to brighten"
                        onBreak -> "Use your phone freely. Round ${phase.round + 1} starts when the timer ends: come back to Side Quest then (you'll get a nudge, and a minute to get back)."
                        session.pomodoro -> "Phone down for this round. The screen stays on and dims; leaving Side Quest during a round fails the session (phone calls are fine)."
                        else -> "Put your phone down. The screen stays on and dims; leaving Side Quest fails the session (phone calls are fine)."
                    },
                    textAlign = TextAlign.Center,
                    color = if (dimmed) dim else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!dimmed) {
                    Spacer(Modifier.height(24.dp))
                    OutlinedButton(onClick = { confirmGiveUp = true }) { Text("Give up (−gold, −1 hunt token)") }
                }
            }
        }
    }
}

private const val DIM_AFTER_MS = 15_000L

/** One dot per round: done rounds filled, the current one ringed. */
@Composable
private fun PomodoroDots(session: FocusSession, phase: FocusSession.Phase, dimmed: Boolean) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        val on = if (dimmed) Color(0xFF4A5557) else Gold
        val off = if (dimmed) Color(0xFF2A3133) else MaterialTheme.colorScheme.surfaceVariant
        for (r in 1..session.rounds) {
            val done = r < phase.round || (r == phase.round && phase.onBreak)
            val current = r == phase.round && !phase.onBreak
            Box(
                Modifier
                    .size(if (current) 16.dp else 12.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(if (done) on else off)
                    .then(if (current) Modifier.border(2.dp, on, androidx.compose.foundation.shape.CircleShape) else Modifier),
            )
        }
    }
}

/** No accidental quitting: giving up a session has to be confirmed. */
@Composable
private fun GiveUpDialog(left: Long, penaltyGold: Int?, onKeepGoing: () -> Unit, onGiveUp: () -> Unit) {
    AlertDialog(
        onDismissRequest = onKeepGoing,
        title = { Text("Give up this session?") },
        text = {
            Text(
                "Only ${formatDuration(left)} to go. Giving up costs " +
                    (penaltyGold?.let { "$it gold" } ?: "some gold") +
                    " and a hunt token, and you won't win the loot box.",
            )
        },
        confirmButton = { Button(onClick = onKeepGoing) { Text("Keep going") } },
        dismissButton = { TextButton(onClick = onGiveUp) { Text("Give up", color = HpRed) } },
    )
}
