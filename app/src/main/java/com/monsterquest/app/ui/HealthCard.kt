package com.monsterquest.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monsterquest.app.GameViewModel
import com.monsterquest.app.ui.art.GIcon
import com.monsterquest.app.ui.art.GameIcon
import com.monsterquest.core.Health
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal val WaterBlue = Color(0xFF4FA8E8)
private val SleepIndigo = Color(0xFF7B7FE0)

/**
 * Health on the Home screen: a card that folds to one line (steps and water
 * today) and opens into steps by hour, a water tracker and a preview of the
 * sleep tracker to come. Nothing here pays rewards; it's just for you.
 */
@Composable
fun HealthCard(vm: GameViewModel, nowMs: Long) {
    val s = vm.state
    val zone = ZoneId.systemDefault()
    val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
    val steps = if (s.stepsDay == today.toEpochDay()) s.stepsToday else 0
    val glasses = Health.glasses(s, today.toEpochDay())
    val open = s.settings.healthOpen
    LaunchedEffect(open) { if (open) vm.refreshHourlySteps() }

    GameCard {
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .clickable { vm.updateSettings { it.copy(healthOpen = !open) } }
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GIcon(GameIcon.HEART, Modifier.size(22.dp), HpRed)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("Health", style = MaterialTheme.typography.titleMedium)
                val slept = com.monsterquest.core.SleepLog.lastNight(s, today)?.let { " • ${com.monsterquest.core.SleepLog.label(it.asleepMin)} sleep" } ?: ""
                val fromWorkouts = com.monsterquest.core.Workouts.today(s, nowMs)
                Text(
                    "${"%,d".format(steps)} steps" + (if (fromWorkouts > 0) " (+${"%,d".format(fromWorkouts)} from workouts)" else "") + " • $glasses of ${s.waterGoal} glasses$slept",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(if (open) "▴" else "▾", fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        DropdownReveal(open) {
            Column {
                Spacer(Modifier.height(10.dp))
                StepsSection(vm, today, steps, nowMs)
                HorizontalDivider(Modifier.padding(vertical = 12.dp))
                WaterSection(vm, glasses)
                HorizontalDivider(Modifier.padding(vertical = 12.dp))
                SleepSection(vm, today)
            }
        }
    }
}

@Composable
private fun SectionHeader(icon: GameIcon, title: String, tint: Color, trailing: String? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        GIcon(icon, Modifier.size(18.dp), tint)
        Spacer(Modifier.width(6.dp))
        Text(title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.weight(1f))
        trailing?.let { Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

/** Today's steps, with a bar for every hour. Tap a bar to see its count. */
@Composable
private fun StepsSection(vm: GameViewModel, today: LocalDate, steps: Int, nowMs: Long) {
    val fromHealth = vm.healthHourly
    val hours = fromHealth ?: Health.hourly(vm.state, today)
    val nowHour = Instant.ofEpochMilli(nowMs).atZone(ZoneId.systemDefault()).hour
    var selected by remember { mutableIntStateOf(nowHour) }
    SectionHeader(GameIcon.WALK, "Steps", Mint, "Goal ${"%,d".format(Health.STEP_GOAL)}")
    Spacer(Modifier.height(6.dp))
    Row(verticalAlignment = Alignment.Bottom) {
        Text("%,d".format(steps), fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Text(" today", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 4.dp))
    }
    // Today by the hour, or the last week or month by the day.
    var range by remember { mutableIntStateOf(1) }
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(1 to "Today", 7 to "Week", 30 to "Month").forEach { (n, label) ->
            val on = range == n
            Box(
                Modifier.clip(RoundedCornerShape(10.dp))
                    .background(if (on) Mint.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant)
                    .clickable { range = n }
                    .padding(horizontal = 12.dp, vertical = 5.dp),
            ) { Text(label, fontSize = 12.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal) }
        }
    }
    if (range > 1) {
        StepDaysChart(vm, today, steps, range)
        return
    }
    // Progress toward the day's goal.
    val pct = (steps.toFloat() / Health.STEP_GOAL).coerceIn(0f, 1f)
    Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)) {
        Box(Modifier.fillMaxWidth(pct).height(6.dp).clip(CircleShape).background(Mint))
    }
    Spacer(Modifier.height(10.dp))
    val max = (hours.maxOrNull() ?: 0).coerceAtLeast(100)
    val track = MaterialTheme.colorScheme.surfaceVariant
    val gold = Gold
    val mint = Mint
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(84.dp)
            .semantics { contentDescription = "Steps by hour" }
            .pointerInput(Unit) {
                detectTapGestures { o -> selected = (o.x / size.width * 24).toInt().coerceIn(0, 23) }
            },
    ) {
        val slot = size.width / 24
        val barW = slot * 0.62f
        for (h in 0 until 24) {
            val x = h * slot + (slot - barW) / 2
            // Faint track for every hour, then the hour's steps on top.
            drawRoundRect(track, Offset(x, 0f), Size(barW, size.height), CornerRadius(barW / 2))
            val v = hours[h]
            if (v > 0) {
                val bh = (v.toFloat() / max * size.height).coerceAtLeast(barW)
                val c = when (h) {
                    selected -> gold
                    else -> if (h > nowHour) mint.copy(alpha = 0.35f) else mint
                }
                drawRoundRect(c, Offset(x, size.height - bh), Size(barW, bh), CornerRadius(barW / 2))
            } else if (h == selected) {
                drawRoundRect(gold.copy(alpha = 0.5f), Offset(x, size.height - barW), Size(barW, barW), CornerRadius(barW / 2))
            }
        }
    }
    Row(Modifier.fillMaxWidth().padding(top = 2.dp)) {
        listOf(0, 6, 12, 18).forEach { h ->
            Text(Health.hourLabel(h), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        }
    }
    val busiest = hours.indices.maxByOrNull { hours[it] }?.takeIf { hours[it] > 0 }
    Text(
        "${Health.hourLabel(selected)}–${Health.hourLabel((selected + 1) % 24)}: ${"%,d".format(hours[selected])} steps" +
            (busiest?.let { "  •  Busiest: ${Health.hourLabel(it)}" } ?: ""),
        fontSize = 12.sp,
        modifier = Modifier.padding(top = 4.dp),
    )
    Text(
        if (fromHealth != null) "From Health Connect" else "Counted by the game while it gets step updates",
        fontSize = 11.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Steps for each of the last [days] days, with the goal line, the average and a tapped day's count. */
@Composable
private fun StepDaysChart(vm: GameViewModel, today: LocalDate, steps: Int, days: Int) {
    val list = Health.stepDays(vm.state, today, days, steps)
    var selected by remember(days) { mutableIntStateOf(list.lastIndex) }
    val max = maxOf(list.maxOf { it.second }, Health.STEP_GOAL + Health.STEP_GOAL / 5)
    val track = MaterialTheme.colorScheme.surfaceVariant
    val gold = Gold
    val mint = Mint
    val line = MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(96.dp)
            .semantics { contentDescription = "Steps by day" }
            .pointerInput(days) {
                detectTapGestures { o -> selected = (o.x / size.width * days).toInt().coerceIn(0, days - 1) }
            },
    ) {
        val slot = size.width / days
        val barW = slot * if (days > 10) 0.7f else 0.55f
        list.forEachIndexed { i, (_, v) ->
            val x = i * slot + (slot - barW) / 2
            drawRoundRect(track, Offset(x, 0f), Size(barW, size.height), CornerRadius(barW / 2))
            if (v > 0) {
                val bh = (v.toFloat() / max * size.height).coerceAtLeast(barW)
                val c = when {
                    i == selected -> gold
                    v >= Health.STEP_GOAL -> mint
                    else -> mint.copy(alpha = 0.45f)
                }
                drawRoundRect(c, Offset(x, size.height - bh), Size(barW, bh), CornerRadius(barW / 2))
            }
        }
        // The daily goal.
        val gy = size.height - Health.STEP_GOAL.toFloat() / max * size.height
        drawLine(line.copy(alpha = 0.6f), Offset(0f, gy), Offset(size.width, gy), strokeWidth = 2f, pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(8f, 6f)))
    }
    val fmt = java.time.format.DateTimeFormatter.ofPattern(if (days > 10) "MMM d" else "EEE")
    Row(Modifier.fillMaxWidth().padding(top = 2.dp)) {
        if (days <= 10) list.forEach { (d, _) ->
            Text(d.format(fmt).take(2), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        } else {
            Text(list.first().first.format(fmt), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            Text("Today", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    val (day, v) = list[selected]
    Text(
        "${if (day == today) "Today" else day.format(java.time.format.DateTimeFormatter.ofPattern("EEE, MMM d"))}: ${"%,d".format(v)} steps",
        fontSize = 12.sp,
        modifier = Modifier.padding(top = 4.dp),
    )
    val goalDays = list.count { it.second >= Health.STEP_GOAL }
    Text(
        "Average ${"%,d".format(Health.stepAverage(list))} a day  •  Goal reached on $goalDays of $days days",
        fontSize = 11.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Glasses of water today, against a daily goal. Just for keeping track. */
@Composable
private fun WaterSection(vm: GameViewModel, glasses: Int) {
    val goal = vm.state.waterGoal
    val imperial = vm.state.settings.imperialUnits
    SectionHeader(GameIcon.DROP, "Water", WaterBlue, "1 glass = ${if (imperial) "${Health.GLASS_OZ} oz" else "${Health.GLASS_ML} ml"}")
    // Today's glasses, or the history of past days.
    var tab by remember { mutableIntStateOf(0) }
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf("Today", "History").forEachIndexed { i, label ->
            val on = tab == i
            Box(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (on) WaterBlue.copy(alpha = 0.18f) else Color.Transparent)
                    .border(1.dp, if (on) WaterBlue else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                    .clickable { tab = i }
                    .padding(vertical = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, fontSize = 13.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal, color = if (on) WaterBlue else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    if (tab == 1) {
        Spacer(Modifier.height(8.dp))
        WaterHistory(vm)
        return
    }
    Spacer(Modifier.height(8.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = { vm.addWater(-1) }, enabled = glasses > 0, modifier = Modifier.size(44.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
            Text("−", fontSize = 20.sp)
        }
        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("$glasses of $goal glasses", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(
                Health.waterAmount(glasses, imperial) + if (glasses >= goal) "  •  Goal reached!" else "",
                fontSize = 12.sp,
                color = if (glasses >= goal) WaterBlue else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        OutlinedButton(onClick = { vm.addWater(1) }, modifier = Modifier.size(44.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
            Text("+", fontSize = 20.sp)
        }
    }
    Spacer(Modifier.height(8.dp))
    // A drop for every glass of the goal (and any extra), filled as you drink.
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)) {
        repeat(maxOf(goal, glasses).coerceAtMost(16)) { i ->
            GIcon(
                GameIcon.DROP,
                Modifier.size(16.dp),
                if (i < glasses) WaterBlue else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
            )
        }
    }
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("Daily goal", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        TextButton(onClick = { vm.setWaterGoal(goal - 1) }, enabled = goal > Health.WATER_GOALS.first) { Text("−") }
        Text("$goal glasses", fontSize = 13.sp)
        TextButton(onClick = { vm.setWaterGoal(goal + 1) }, enabled = goal < Health.WATER_GOALS.last) { Text("+") }
    }
    // Two-way sync with Health Connect (Samsung Health, Fitbit, Google Fit...).
    val permission = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.health.connect.client.PermissionController.createRequestPermissionResultContract(),
    ) { vm.refreshWater() }
    LaunchedEffect(Unit) { vm.refreshWater() }
    when (vm.waterAllowed) {
        true -> Text(
            "Synced with Health Connect: water from other apps counts here, and glasses you add here go there.",
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        false -> SmallButton(
            "Sync water with Health Connect",
            { permission.launch(com.monsterquest.app.data.HealthSteps.waterPermissions) },
            Modifier.fillMaxWidth().padding(top = 4.dp),
            outlined = true,
        )
        null -> {}
    }
    WaterReminderSettings(vm)
}

/**
 * Water in your notifications: a silent one that stays in the panel with
 * + 1 cup, and/or a reminder every so often, both inside a window of hours
 * you choose (8:00 AM to 5:00 PM to start).
 */
@Composable
private fun WaterReminderSettings(vm: GameViewModel) {
    val st = vm.state.settings
    var open by remember { mutableStateOf(false) }
    val notifLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
    ) { vm.refreshWaterNotifications() }
    fun askNotifications() {
        if (android.os.Build.VERSION.SDK_INT >= 33) notifLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
    }
    val (from, until) = com.monsterquest.core.WaterReminders.window(st)
    val hours = "${com.monsterquest.core.WaterReminders.clock(from)} to ${com.monsterquest.core.WaterReminders.clock(until)}"
    val summary = when {
        st.waterAlerts && st.waterPanel -> "In your panel, and ${com.monsterquest.core.WaterReminders.everyLabel(st.waterEveryMin).lowercase()}"
        st.waterAlerts -> com.monsterquest.core.WaterReminders.everyLabel(st.waterEveryMin)
        st.waterPanel -> "In your notification panel"
        else -> "Off"
    } + if (st.waterAlerts || st.waterPanel) ", $hours" else ""
    HorizontalDivider(Modifier.padding(top = 8.dp))
    Row(
        Modifier.fillMaxWidth().clickable { open = !open }.padding(vertical = 8.dp).testTag("water-reminders"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GIcon(GameIcon.DROP, Modifier.size(16.dp), WaterBlue)
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text("Water reminders", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(summary, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(if (open) "\u25B2" else "\u25BC", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (!open) return
    WaterSwitch(
        "Keep it in my notifications",
        "A silent notification that stays in your panel during these hours, with today's glasses and a + 1 cup button.",
        st.waterPanel,
    ) { on ->
        if (on) askNotifications()
        vm.updateWater { it.copy(waterPanel = on) }
    }
    WaterSwitch(
        "Remind me to drink",
        "A gentle notification with a + 1 cup button. None once today's goal is reached.",
        st.waterAlerts,
    ) { on ->
        if (on) askNotifications()
        vm.updateWater { it.copy(waterAlerts = on) }
    }
    if (st.waterAlerts) {
        Text("How often", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            com.monsterquest.core.WaterReminders.EVERY_OPTIONS.forEach { m ->
                val on = m == st.waterEveryMin
                Text(
                    if (m % 60 == 0) "${m / 60} h" else if (m > 60) "${m / 60} h ${m % 60}" else "$m min",
                    fontSize = 13.sp,
                    color = if (on) WaterBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (on) WaterBlue.copy(alpha = 0.18f) else Color.Transparent)
                        .border(1.dp, if (on) WaterBlue else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                        .clickable { vm.updateWater { it.copy(waterEveryMin = m) } }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }
    }
    val step = com.monsterquest.core.WaterReminders.STEP_MIN
    val gap = com.monsterquest.core.WaterReminders.MIN_WINDOW
    TimeStepper("From", from, from - step >= 0, from + step <= until - gap) { m -> vm.updateWater { it.copy(waterFromMin = m, waterUntilMin = until) } }
    TimeStepper("Until", until, until - step >= from + gap, until + step <= 24 * 60 - 1) { m -> vm.updateWater { it.copy(waterFromMin = from, waterUntilMin = m.coerceAtMost(24 * 60 - 1)) } }
}

@Composable
private fun WaterSwitch(title: String, text: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 13.sp)
            Text(text, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        androidx.compose.material3.Switch(checked = checked, onCheckedChange = onChange)
    }
}

/** A time of day, moved in half-hour steps with − and +. */
@Composable
private fun TimeStepper(label: String, minute: Int, canDown: Boolean, canUp: Boolean, onChange: (Int) -> Unit) {
    val step = com.monsterquest.core.WaterReminders.STEP_MIN
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        TextButton(onClick = { onChange(minute - step) }, enabled = canDown) { Text("−") }
        Text(com.monsterquest.core.WaterReminders.clock(minute), fontSize = 13.sp, modifier = Modifier.width(76.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        TextButton(onClick = { onChange(minute + step) }, enabled = canUp) { Text("+") }
    }
}

/**
 * Water history: the streak of days that reached their goal, the best
 * streak, and every day with its glasses against the goal it had then.
 */
@Composable
fun WaterHistory(vm: GameViewModel) {
    val s = vm.state
    val imperial = s.settings.imperialUnits
    val today = LocalDate.now(ZoneId.systemDefault())
    val todayDay = today.toEpochDay()
    var shown by remember { mutableIntStateOf(14) }
    val month = Health.waterHistory(s, todayDay, 30)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
        WaterStat("${Health.waterStreak(s, todayDay)}", "day streak")
        WaterStat("${Health.bestWaterStreak(s)}", "best streak")
        WaterStat("${month.count { it.met }}/30", "last 30 days")
    }
    Spacer(Modifier.height(8.dp))
    Health.waterHistory(s, todayDay, shown).forEach { d ->
        val date = LocalDate.ofEpochDay(d.day)
        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                when (d.day) {
                    todayDay -> "Today"
                    todayDay - 1 -> "Yesterday"
                    else -> date.format(java.time.format.DateTimeFormatter.ofPattern("EEE, MMM d"))
                },
                fontSize = 13.sp,
                modifier = Modifier.width(96.dp),
            )
            // How close to the goal, as a bar.
            Box(Modifier.weight(1f).height(8.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)) {
                Box(
                    Modifier.fillMaxWidth((d.glasses.toFloat() / d.goal).coerceIn(0f, 1f)).height(8.dp).clip(CircleShape)
                        .background(if (d.met) WaterBlue else WaterBlue.copy(alpha = 0.45f)),
                )
            }
            Text(
                "${d.glasses}/${d.goal}",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(44.dp).padding(start = 6.dp),
            )
            if (d.met) GIcon(GameIcon.CHECK, Modifier.size(16.dp), WaterBlue) else Spacer(Modifier.width(16.dp))
        }
    }
    val total = month.sumOf { it.glasses }
    Text(
        "Last 30 days: ${Health.waterAmount(total, imperial)} in all. Each day counts against the goal it had then.",
        fontSize = 11.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp),
    )
    if (shown < 90) {
        TextButton(onClick = { shown = if (shown < 30) 30 else 90 }) { Text("Show more days") }
    }
}

@Composable
private fun WaterStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = WaterBlue)
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Last night's sleep and the week, from Health Connect or logged by hand.
 * Stages (deep, light, REM, awake) show when a watch or ring recorded them.
 */
@Composable
private fun SleepSection(vm: GameViewModel, today: LocalDate) {
    val s = vm.state
    val night = com.monsterquest.core.SleepLog.lastNight(s, today)
    var logging by remember { mutableStateOf(false) }
    val permission = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.health.connect.client.PermissionController.createRequestPermissionResultContract(),
    ) { vm.refreshSleep() }
    LaunchedEffect(Unit) { vm.refreshSleep() }

    SectionHeader(GameIcon.SLEEP, "Sleep", SleepIndigo, "Goal ${com.monsterquest.core.SleepLog.GOAL_MIN / 60}h")
    Spacer(Modifier.height(6.dp))
    if (night == null) {
        Text("No sleep tracked for last night yet.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(com.monsterquest.core.SleepLog.label(night.asleepMin), fontSize = 26.sp, fontWeight = FontWeight.Bold)
            Text(" last night", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 4.dp))
        }
        Text("${clock(night.startMs)} → ${clock(night.endMs)}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        if (night.hasStages) {
            // The night by stage: deep, REM, light and awake.
            val parts = listOf(
                Triple("Deep", night.deepMin, SleepIndigo),
                Triple("REM", night.remMin, SleepIndigo.copy(alpha = 0.75f)),
                Triple("Light", night.lightMin, SleepIndigo.copy(alpha = 0.5f)),
                Triple("Awake", night.awakeMin, HpYellow.copy(alpha = 0.7f)),
            ).filter { it.second > 0 }
            Row(Modifier.fillMaxWidth().height(12.dp).clip(CircleShape)) {
                parts.forEach { (_, m, c) -> Box(Modifier.weight(m.toFloat()).height(12.dp).background(c)) }
            }
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                parts.forEach { (label, m, c) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(c))
                        Text(" $label ${com.monsterquest.core.SleepLog.label(m).replace("0h ", "")}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } else {
            val pct = (night.asleepMin.toFloat() / com.monsterquest.core.SleepLog.GOAL_MIN).coerceIn(0f, 1f)
            Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.surfaceVariant)) {
                Box(Modifier.fillMaxWidth(pct).height(6.dp).clip(CircleShape).background(SleepIndigo))
            }
        }
    }
    // The week at a glance.
    val week = com.monsterquest.core.SleepLog.week(s, today)
    Spacer(Modifier.height(10.dp))
    Row(Modifier.fillMaxWidth().height(44.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
        week.forEach { (_, n) ->
            val f = n?.let { (it.asleepMin.toFloat() / (10 * 60)).coerceIn(0.08f, 1f) } ?: 0.08f
            Box(
                Modifier.weight(1f).fillMaxHeight(f).clip(RoundedCornerShape(4.dp))
                    .background(if (n != null) SleepIndigo else MaterialTheme.colorScheme.surfaceVariant),
            )
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        week.forEach { (d, _) ->
            Text(
                d.dayOfWeek.getDisplayName(java.time.format.TextStyle.NARROW, java.util.Locale.getDefault()),
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
    com.monsterquest.core.SleepLog.weekAverage(s, today)?.let {
        Text("This week: ${com.monsterquest.core.SleepLog.label(it)} a night on average", fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
    }
    Text(
        when {
            night != null && !night.manual -> "From Health Connect"
            night != null -> "Logged by hand"
            vm.sleepAllowed == null -> "Log your sleep by hand, or install Health Connect to sync it."
            else -> "Sync it from Health Connect (Samsung Health, Fitbit, Google Fit...) or log it by hand."
        },
        fontSize = 11.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (vm.sleepAllowed == false) {
            SmallButton("Sync sleep", { permission.launch(com.monsterquest.app.data.HealthSteps.sleepPermissions) }, Modifier.weight(1f))
        }
        SmallButton("Log sleep", { logging = true }, Modifier.weight(1f), outlined = true)
    }
    if (logging) LogSleepDialog(onDismiss = { logging = false }) { start, end -> vm.logSleep(start, end); logging = false }
}

private fun clock(ms: Long): String {
    val t = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalTime()
    return "${if (t.hour % 12 == 0) 12 else t.hour % 12}:${"%02d".format(t.minute)} ${if (t.hour < 12) "AM" else "PM"}"
}

private fun clockOfMinutes(m: Int) = "${if ((m / 60) % 12 == 0) 12 else (m / 60) % 12}:${"%02d".format(m % 60)} ${if (m / 60 < 12) "AM" else "PM"}"

/** A time of day with − and + buttons in 15-minute steps. */
@Composable
private fun TimeStepper(label: String, value: Int, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        TextButton(onClick = { onChange((value - 15 + 1440) % 1440) }) { Text("−") }
        Text(clockOfMinutes(value), fontWeight = FontWeight.SemiBold, modifier = Modifier.width(76.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        TextButton(onClick = { onChange((value + 15) % 1440) }) { Text("+") }
    }
}

/** Log last night by hand: bedtime and wake-up time in 15-minute steps. */
@Composable
private fun LogSleepDialog(onDismiss: () -> Unit, onSave: (Long, Long) -> Unit) {
    var bed by remember { mutableIntStateOf(23 * 60) }
    var wake by remember { mutableIntStateOf(7 * 60) }
    val asleep = ((wake - bed + 1440) % 1440).let { if (it == 0) 1440 else it }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log last night") },
        text = {
            Column {
                TimeStepper("Went to bed", bed) { bed = it }
                TimeStepper("Woke up", wake) { wake = it }
                Text("${com.monsterquest.core.SleepLog.label(asleep)} of sleep", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val zone = ZoneId.systemDefault()
                val today = LocalDate.now(zone)
                val end = today.atStartOfDay(zone).plusMinutes(wake.toLong())
                val start = end.minusMinutes(asleep.toLong())
                onSave(start.toInstant().toEpochMilli(), end.toInstant().toEpochMilli())
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/**
 * Health as its own page (opened from the strip on Today): steps by hour,
 * the trail's rewards for walking and workouts, water and sleep, all open.
 * Steps, workouts and sleep come from Health Connect when it's linked in
 * Settings, so a watch or another tracker counts too.
 */
@Composable
fun HealthPage(vm: GameViewModel, onBack: (() -> Unit)? = null) {
    val s = vm.state
    var now by remember { androidx.compose.runtime.mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        vm.refreshHourlySteps()
        vm.refreshWorkouts()
        while (true) {
            kotlinx.coroutines.delay(30_000)
            now = System.currentTimeMillis()
        }
    }
    val zone = ZoneId.systemDefault()
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val steps = if (s.stepsDay == today.toEpochDay()) s.stepsToday else 0
    val glasses = Health.glasses(s, today.toEpochDay())
    androidx.compose.foundation.layout.Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .testTag("health_page"),
    ) {
        // Its own tab now: a back row only when opened from somewhere else.
        if (onBack != null) BackRow("Today", onBack) else Spacer(Modifier.height(12.dp))
        Text("Health", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.padding(bottom = 10.dp))
        TrailBar(vm, now)
        Spacer(Modifier.height(10.dp))
        GameCard { StepsSection(vm, today, steps, now) }
        Spacer(Modifier.height(10.dp))
        GameCard(Modifier.testTag("workouts_card")) { WorkoutsSection(vm, now) }
        Spacer(Modifier.height(10.dp))
        GameCard { WaterSection(vm, glasses) }
        Spacer(Modifier.height(10.dp))
        GameCard { SleepSection(vm, today) }
        Spacer(Modifier.height(24.dp))
    }
}


/**
 * This week's workouts from Health Connect: how many and for how long, then
 * each one (newest first). With none yet this week, the last one. WHOOP, a
 * watch or a fitness app writes them to Health Connect; the game reads them.
 */
@Composable
private fun WorkoutsSection(vm: GameViewModel, nowMs: Long) {
    val permission = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.health.connect.client.PermissionController.createRequestPermissionResultContract(),
    ) { vm.refreshWorkouts() }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(verticalAlignment = Alignment.CenterVertically) {
        GIcon(GameIcon.HEART, Modifier.size(20.dp), Color(0xFFEF6F6C))
        Spacer(Modifier.width(8.dp))
        Text("Workouts", fontWeight = FontWeight.SemiBold, fontSize = 16.sp, modifier = Modifier.weight(1f))
        if (vm.workoutsAllowed == true) Text("This week", fontSize = 12.sp, color = muted)
    }
    when (vm.workoutsAllowed) {
        null -> Text(
            "Workouts come from Health Connect, which isn't available on this phone.",
            fontSize = 13.sp, color = muted, modifier = Modifier.padding(top = 6.dp),
        )
        false -> {
            Text(
                "See your rides, runs and gym sessions here. WHOOP, your watch or a fitness app saves them to Health Connect, and the game reads them from there.",
                fontSize = 13.sp, color = muted, modifier = Modifier.padding(top = 6.dp),
            )
            SmallButton(
                "Allow workouts",
                { permission.launch(com.monsterquest.app.data.HealthSteps.workoutPermissions) },
                Modifier.fillMaxWidth().padding(top = 8.dp).testTag("workouts_allow"),
            )
        }
        true -> {
            val week = remember(vm.workouts, nowMs / 60_000) { com.monsterquest.core.Workouts.week(vm.workouts, nowMs) }
            val zones = com.monsterquest.core.Workouts.zones(vm.state.settings.age, vm.restingHeartRate)
            if (week.sessions.isNotEmpty()) {
                val n = week.sessions.size
                Text(
                    "$n workout${if (n == 1) "" else "s"} · ${minutesText(week.totalMinutes)}",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(top = 6.dp).testTag("workouts_week"),
                )
                WorkoutStats(week.totals)
                week.sessions.take(7).forEach { WorkoutLine(it, zones, vm.state.settings.workoutApp) }
                if (n > 7) Text("+ ${n - 7} more", fontSize = 12.sp, color = muted, modifier = Modifier.padding(top = 4.dp))
            } else {
                Text(
                    if (week.last != null) "None yet this week. Your last one:" else "No workouts in the last month yet.",
                    fontSize = 13.sp, color = muted, modifier = Modifier.padding(top = 6.dp),
                )
                week.last?.let { WorkoutLine(it, zones, vm.state.settings.workoutApp) }
                if (week.last == null) {
                    Text(
                        "Ones from WHOOP, a watch or a fitness app show up here once they reach Health Connect.",
                        fontSize = 12.sp, color = muted, modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
            if (!vm.workoutExtrasAllowed) {
                TextButton(
                    { permission.launch(com.monsterquest.app.data.HealthSteps.workoutPermissions) },
                    Modifier.padding(top = 2.dp).testTag("workouts_extras"),
                ) { Text("Add calories and distance") }
            }
            if (!vm.state.settings.countWorkouts) {
                Text(
                    "Turn on Workouts count as steps in Settings and they open chests, warm eggs and walk the trail too.",
                    fontSize = 12.sp, color = muted, modifier = Modifier.padding(top = 8.dp),
                )
            }
        }
    }
}

/** The week added up: time, workouts, average heart rate and calories (when known). */
@Composable
private fun WorkoutStats(t: com.monsterquest.core.WorkoutTotals) {
    val stats = listOfNotNull(
        minutesText(t.minutes) to "Time",
        "${t.count}" to if (t.count == 1) "Workout" else "Workouts",
        t.averageBpm?.let { "$it" to "Avg bpm" },
        t.calories?.let { "%,d".format(it) to "kcal" } ?: t.distanceMeters?.let { distanceText(it) to "Distance" },
    )
    Row(
        Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)).padding(vertical = 10.dp)
            .testTag("workout_stats"),
    ) {
        stats.forEach { (value, label) ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(value, fontWeight = FontWeight.Bold, fontSize = 16.sp, maxLines = 1)
                Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
    }
}

private fun effortColor(e: com.monsterquest.core.Effort?, muted: Color): Color = when (e) {
    com.monsterquest.core.Effort.VIGOROUS -> Color(0xFFEF6F6C)
    com.monsterquest.core.Effort.MODERATE -> Color(0xFFE9B44C)
    com.monsterquest.core.Effort.LIGHT -> Color(0xFF6FD3A0)
    else -> muted
}

/** Miles where people use them, kilometres elsewhere. */
private fun distanceText(m: Double): String {
    val miles = java.util.Locale.getDefault().country in setOf("US", "GB", "LR", "MM")
    return if (miles) "%.1f mi".format(m / 1609.344) else "%.1f km".format(m / 1000)
}

/**
 * One workout: what and how long, then when, its heart rate and effort, and
 * which app recorded it. Tap it for the details: top heart rate, distance and
 * calories, time in each effort zone, what it's worth in the game, and a
 * button to open the app that recorded it.
 */
@Composable
private fun WorkoutLine(w: com.monsterquest.core.WorkoutSession, zones: com.monsterquest.core.HeartZones, chosen: String? = null) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val name = w.title ?: w.kind.label.replaceFirstChar { it.uppercase() }
    val effort = w.averageBpm?.let { com.monsterquest.core.Workouts.effort(it, zones) }
    val whenText = java.time.format.DateTimeFormatter.ofPattern("EEE h:mm a", java.util.Locale.getDefault())
        .format(Instant.ofEpochMilli(w.startMs).atZone(ZoneId.systemDefault()))
    var open by androidx.compose.runtime.saveable.rememberSaveable(w.id) { mutableStateOf(false) }
    val context = androidx.compose.ui.platform.LocalContext.current
    Column(
        Modifier.fillMaxWidth().padding(top = 6.dp).clip(RoundedCornerShape(12.dp))
            .then(if (open) Modifier.background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)) else Modifier)
            .clickable { open = !open }
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .animateContentSize()
            .testTag("workout_${w.id}"),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(effortColor(effort, muted)))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("$name · ${minutesText(w.durationMinutes)}", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text(
                    listOfNotNull(
                        whenText,
                        w.averageBpm?.let { "avg $it bpm" },
                        effort?.takeIf { it != com.monsterquest.core.Effort.REST }?.label,
                        w.source,
                    ).joinToString(" · "),
                    fontSize = 12.sp, color = muted,
                )
            }
            Text(if (open) "▴" else "▾", color = muted, fontSize = 14.sp)
        }
        if (open) {
            Column(Modifier.padding(start = 22.dp, top = 8.dp, bottom = 4.dp).testTag("workout_detail_${w.id}")) {
                val facts = listOfNotNull(
                    w.maxBpm?.let { "Max $it bpm" },
                    w.distanceMeters?.let { distanceText(it) },
                    w.calories?.let { "${"%,d".format(it)} kcal" },
                )
                if (facts.isNotEmpty()) Text(facts.joinToString(" · "), fontSize = 13.sp)
                val zm = com.monsterquest.core.Workouts.zoneMinutes(w, zones)
                val timed = zm.values.sum()
                if (timed > 0) {
                    Row(Modifier.fillMaxWidth().padding(top = 8.dp).height(8.dp).clip(RoundedCornerShape(4.dp)).testTag("workout_zones")) {
                        zm.forEach { (e, m) -> if (m > 0) Box(Modifier.weight(m.toFloat()).fillMaxHeight().background(effortColor(e, muted.copy(alpha = 0.5f)))) }
                    }
                    Text(
                        zm.entries.reversed().filter { it.value > 0 }.joinToString(" · ") { "${it.key.label} ${minutesText(it.value)}" },
                        fontSize = 12.sp, color = muted, modifier = Modifier.padding(top = 4.dp),
                    )
                } else {
                    Text("No heart rate for this one, so it counts by its kind.", fontSize = 12.sp, color = muted)
                }
                val steps = com.monsterquest.core.Workouts.extraSteps(w, zones)
                if (steps > 0) {
                    Text(
                        "Worth ${"%,d".format(steps)} steps in the game",
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 4.dp),
                    )
                }
                // Your chosen workout app (Settings), else the one that recorded it.
                val chosenName = remember(chosen) { chosen?.let { com.monsterquest.app.data.HealthSteps.appLabel(context, it) } }
                var couldNot by remember { mutableStateOf(false) }
                SmallButton(
                    (chosenName ?: w.source)?.let { "Open in $it" } ?: "Open workout app",
                    { couldNot = !com.monsterquest.app.data.HealthSteps.openWorkoutApp(context, listOf(chosen, w.sourcePackage)) },
                    Modifier.fillMaxWidth().padding(top = 8.dp).testTag("workout_open_${w.id}"),
                )
                if (couldNot) {
                    Text(
                        "That app isn't installed here. Pick your workout app in Settings, under Workouts.",
                        fontSize = 12.sp, color = muted, modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
    }
}

private fun minutesText(m: Int): String = when {
    m < 60 -> "$m min"
    m % 60 == 0 -> "${m / 60}h"
    else -> "${m / 60}h ${m % 60}m"
}
