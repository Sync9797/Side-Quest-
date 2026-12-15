package com.monsterquest.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monsterquest.app.GameViewModel
import com.monsterquest.app.ui.art.GIcon
import com.monsterquest.app.ui.art.GameIcon
import com.monsterquest.app.ui.art.HeroArt
import com.monsterquest.app.ui.art.HeroOutfit
import com.monsterquest.core.Trail
import java.time.Instant
import java.time.ZoneId

/*
 * Pieces of the Quest Log look shared by Today, the map's quest sheet,
 * Party and Bag.
 */

/** A two- or three-way switch, like Items | Store. */
@Composable
fun SegmentedTabs(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(3.dp),
    ) {
        options.forEachIndexed { i, label ->
            val on = i == selected
            Box(
                Modifier
                    .weight(1f)
                    .height(38.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (on) MaterialTheme.colorScheme.surface else Color.Transparent)
                    .clickable(role = Role.Tab) { onSelect(i) }
                    .semantics { this.selected = on }
                    .testTag("seg_$label"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    fontSize = 14.sp,
                    fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (on) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Today's progress: one segment per quest (or a plain bar when there are lots). */
@Composable
fun ProgressSegments(done: Int, total: Int, modifier: Modifier = Modifier, height: Int = 8) {
    val fill = MaterialTheme.colorScheme.primary
    val empty = MaterialTheme.colorScheme.outline
    val shape = RoundedCornerShape(50)
    if (total in 1..12) {
        Row(modifier.fillMaxWidth().semantics { contentDescription = "$done of $total done" }, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(total) { i -> Box(Modifier.weight(1f).height(height.dp).background(if (i < done) fill else empty, shape)) }
        }
    } else {
        val f = if (total <= 0) 0f else done.toFloat() / total
        Box(modifier.fillMaxWidth().height(height.dp).background(empty, shape).semantics { contentDescription = "$done of $total done" }) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(f.coerceIn(0f, 1f)).background(fill, shape))
        }
    }
}

/** "5 quests left today", the progress bar under it, and a line of how it's going. */
@Composable
fun TodayHeader(vm: GameViewModel, nowMs: Long, modifier: Modifier = Modifier, compact: Boolean = false) {
    val t = com.monsterquest.core.Planner.today(vm.state.tasks, nowMs)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            when {
                t.total == 0 -> "Nothing planned today"
                t.left == 0 -> "All done for today"
                t.left == 1 -> "1 quest left today"
                else -> "${t.left} quests left today"
            },
            style = if (compact) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineMedium,
            modifier = Modifier.testTag("today_heading"),
        )
        if (t.total > 0) {
            ProgressSegments(t.done, t.total)
            Text(
                "${t.done} of ${t.total} done" + if (t.left == 0) ". Nice work." else "",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Steps, sleep and workouts today in one strip; tapping it opens Health. */
@Composable
fun HealthStrip(vm: GameViewModel, nowMs: Long, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val s = vm.state
    val zone = ZoneId.systemDefault()
    val today = Instant.ofEpochMilli(nowMs).atZone(zone).toLocalDate()
    val steps = if (s.stepsDay == today.toEpochDay()) s.stepsToday else 0
    val sleep = com.monsterquest.core.SleepLog.lastNight(s, today)?.let { com.monsterquest.core.SleepLog.label(it.asleepMin) } ?: "No data"
    val water = com.monsterquest.core.Health.glasses(s, today.toEpochDay())
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
            .clickable(onClickLabel = "Open Health", onClick = onOpen)
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("health_strip"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StripStat("STEPS", "%,d".format(steps), Modifier.weight(1f))
        StripStat("SLEEP", sleep, Modifier.weight(1f))
        StripStat("WATER", "$water of ${s.waterGoal}", Modifier.weight(1f))
        Text("›", fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun StripStat(label: String, value: String, modifier: Modifier) {
    Column(modifier) {
        Text(label, fontSize = 10.sp, letterSpacing = 0.8.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** The hero at the top of Party: tap to open the Hero screen. */
@Composable
fun PartyHeroCard(vm: GameViewModel, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val s = vm.state
    val h = s.hero
    val need = com.monsterquest.core.heroXpForNext(h.level).coerceAtLeast(1)
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
            .clickable(onClickLabel = "Open Hero", onClick = onOpen)
            .padding(12.dp)
            .testTag("party_hero"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            HeroArt(h.heroClass, Modifier.size(52.dp), outfit = HeroOutfit.of(s, hoodDown = true))
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(h.name, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Text(com.monsterquest.core.Stars.label(h.level), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            ProgressBarThin(h.xp.toFloat() / need, MaterialTheme.colorScheme.primary)
            Text(
                "${"%,d".format(h.xp)} / ${"%,d".format(need)} XP · gear, skills, attributes",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Text("›", fontSize = 22.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun ProgressBarThin(fraction: Float, color: Color, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(6.dp).background(MaterialTheme.colorScheme.outline, RoundedCornerShape(50))) {
        Box(Modifier.fillMaxHeight().fillMaxWidth(fraction.coerceIn(0f, 1f)).background(color, RoundedCornerShape(50)))
    }
}

/** A row with a back arrow, for screens opened from inside a tab (Hero from Party). */
@Composable
fun BackRow(label: String, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClickLabel = "Back", onClick = onBack)
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .testTag("back"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("‹", fontSize = 22.sp, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(6.dp))
        Text(label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
    }
}

/**
 * The trail: today's steps (and workouts) as one bar with reward stops on it.
 * Reaching a stop lights its marker; Claim collects everything reached.
 */
@Composable
fun TrailBar(vm: GameViewModel, nowMs: Long, modifier: Modifier = Modifier, compact: Boolean = false) {
    val s = vm.state
    val steps = Trail.steps(s, nowMs)
    val ready = Trail.ready(s, nowMs)
    val next = Trail.next(s, nowMs)
    val claimed = Trail.claimed(s, nowMs)
    val last = Trail.STOPS.last().steps
    val primary = MaterialTheme.colorScheme.primary
    if (compact) {
        // One line for the map's sheet: steps toward the next stop, and Claim when one is reached.
        val prevStop = Trail.STOPS.lastOrNull { it.steps <= steps }?.steps ?: 0
        val goal = next?.steps ?: last
        Row(
            modifier.fillMaxWidth().padding(vertical = 6.dp).testTag("trail_bar"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GIcon(GameIcon.WALK, Modifier.size(18.dp), Mint)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    when {
                        ready.isNotEmpty() -> "${"%,d".format(steps)} steps · trail reward ready"
                        next != null -> "${"%,d".format(steps)} of ${"%,d".format(next.steps)} steps · ${stopText(next)}"
                        else -> "${"%,d".format(steps)} steps · trail done for today"
                    },
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                ProgressBarThin(if (next == null) 1f else (steps - prevStop).toFloat() / (goal - prevStop).coerceAtLeast(1), Mint)
            }
            if (ready.isNotEmpty()) {
                Spacer(Modifier.width(10.dp))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(primary)
                        .clickable(onClickLabel = "Claim trail rewards") { vm.claimTrail() }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("trail_claim"),
                ) { Text("Claim", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp) }
            }
        }
        return
    }
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("trail_bar"),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GIcon(GameIcon.WALK, Modifier.size(18.dp), Mint)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text("Today's trail · ${"%,d".format(steps)} steps", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    when {
                        ready.isNotEmpty() -> "${ready.size} reward${if (ready.size == 1) "" else "s"} ready"
                        next != null -> "${"%,d".format(next.steps - steps)} to the next reward: ${stopText(next)}"
                        else -> "Trail done. It starts again at midnight."
                    },
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (ready.isNotEmpty()) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(primary)
                        .clickable(onClickLabel = "Claim trail rewards") { vm.claimTrail() }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("trail_claim"),
                ) { Text("Claim", color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp) }
            }
        }
        // The bar, with a dot for each stop: filled once claimed, ringed when ready.
        Box(Modifier.fillMaxWidth().height(14.dp), contentAlignment = Alignment.CenterStart) {
            ProgressBarThin(steps.toFloat() / last, Mint)
            Row(Modifier.fillMaxWidth()) {
                var prev = 0f
                Trail.STOPS.forEachIndexed { i, stop ->
                    val at = stop.steps.toFloat() / last
                    Spacer(Modifier.weight((at - prev).coerceAtLeast(0.001f)))
                    prev = at
                    val reached = steps >= stop.steps
                    Box(
                        Modifier
                            .size(14.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (i < claimed) Mint else MaterialTheme.colorScheme.surface)
                            .border(2.dp, if (reached) Mint else MaterialTheme.colorScheme.outline, RoundedCornerShape(50)),
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth()) {
            var prev = 0f
            Trail.STOPS.forEach { stop ->
                val at = stop.steps.toFloat() / last
                Spacer(Modifier.weight((at - prev).coerceAtLeast(0.001f)))
                prev = at
                Text(if (stop.steps >= 1000) "${stop.steps / 1000}k" else "${stop.steps}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun stopText(stop: Trail.Stop): String =
    "${stop.gold} gold" + (stop.item?.let { ", " + if (stop.count == 1) it.label else "${stop.count} ${it.label}s" } ?: "")
