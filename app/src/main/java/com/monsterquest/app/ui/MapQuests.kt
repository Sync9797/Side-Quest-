package com.monsterquest.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monsterquest.app.GameViewModel
import com.monsterquest.core.Planner
import com.monsterquest.core.QuestTask
import java.time.Instant
import java.time.ZoneId

/*
 * The map's quests: on a phone, a sheet over the bottom of the map that
 * shows the three most pressing quests and pulls up into the whole list (or
 * what's nearby); unfolded, the same list docked beside the map.
 */

/** Quests the map lists, most pressing first, plus what was finished today. */
private class MapQuestLists(val forToday: List<QuestTask>, val later: List<QuestTask>, val doneToday: List<QuestTask>)

private fun mapQuestLists(tasks: List<QuestTask>, now: Long): MapQuestLists {
    val ordered = Planner.pressing(tasks, now)
    val zone = ZoneId.systemDefault()
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    return MapQuestLists(
        forToday = ordered.filter { Planner.urgency(it, now) < 5 },
        later = ordered.filter { Planner.urgency(it, now) >= 5 },
        doneToday = tasks.filter { t -> t.completedAtMs?.let { Instant.ofEpochMilli(it).atZone(zone).toLocalDate() } == today },
    )
}

/** Editing and adding quests from the map (the same editor as Today). */
private class QuestEditing {
    var adding by mutableStateOf(false)
    var editing by mutableStateOf<QuestTask?>(null)
}

@Composable
private fun QuestEditors(vm: GameViewModel, e: QuestEditing) {
    if (e.adding) {
        QuestEditor(null, asTask = true, onDismiss = { e.adding = false }) { t, d, _, p -> vm.addTask(t, d, null, p); e.adding = false }
    }
    e.editing?.let { task ->
        QuestEditor(task, onDismiss = { e.editing = null }) { t, d, due, p -> vm.editTask(task.id, t, d, due, p); e.editing = null }
    }
}

/** The whole list: most pressing, the rest of today, coming up, done, and Add. */
@Composable
private fun FullQuestList(vm: GameViewModel, now: Long, lists: MapQuestLists, e: QuestEditing, modifier: Modifier = Modifier, showTrail: Boolean = true) {
    val row: @Composable (QuestTask) -> Unit = { task ->
        QuestRow(task, now, onClick = { e.editing = task }, onComplete = { vm.completeTask(task.id) }, onDelete = { vm.deleteTask(task.id) })
    }
    LazyColumn(modifier.fillMaxSize().testTag("map_quest_list")) {
        if (showTrail) item(key = "trail") { TrailBar(vm, now, Modifier.padding(bottom = 8.dp)) }
        if (lists.forToday.isEmpty() && lists.later.isEmpty()) {
            item(key = "none") {
                Text("No quests open. Add one, or enjoy the walk.", color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 8.dp))
            }
        }
        if (lists.forToday.isNotEmpty()) {
            item(key = "h_pressing") { ListLabel("MOST PRESSING", Modifier.padding(top = 4.dp)) }
            items(lists.forToday.take(3), key = { it.id }) { row(it) }
            if (lists.forToday.size > 3) {
                item(key = "h_today") { ListLabel("LATER TODAY", Modifier.padding(top = 10.dp)) }
                items(lists.forToday.drop(3), key = { it.id }) { row(it) }
            }
        }
        if (lists.later.isNotEmpty()) {
            item(key = "h_later") { ListLabel("COMING UP", Modifier.padding(top = 10.dp)) }
            items(lists.later, key = { it.id }) { row(it) }
        }
        if (lists.doneToday.isNotEmpty()) {
            item(key = "h_done") { ListLabel("DONE TODAY", Modifier.padding(top = 10.dp)) }
            items(lists.doneToday, key = { "d_" + it.id }) { DoneLine(it) }
        }
        item(key = "add") { AddQuestButton(Modifier.padding(vertical = 12.dp)) { e.adding = true } }
    }
}

@Composable
private fun AddQuestButton(modifier: Modifier = Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().height(48.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.onSurface, contentColor = MaterialTheme.colorScheme.surface),
    ) { Text("+ Add a quest", fontSize = 15.sp, fontWeight = FontWeight.SemiBold) }
}

/** The quests line at the top of the sheet and panel. */
private fun leftText(left: Int): String = when (left) {
    0 -> "All done for today"
    1 -> "1 quest left"
    else -> "$left quests left"
}

/**
 * The phone's quest sheet over the map. Shrunk: today's trail and the three
 * most pressing quests. Pulled up (drag, or tap the header): every quest, or
 * what's nearby. [onHeight] reports how tall it is, so cards on the map can
 * sit above it.
 */
@Composable
fun MapQuestSheet(vm: GameViewModel, now: Long, nearby: @Composable () -> Unit, onHeight: (Int) -> Unit = {}) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    BackHandler(enabled = expanded) { expanded = false }
    val tasks = vm.state.tasks
    val lists = remember(tasks, now / 30_000) { mapQuestLists(tasks, now) }
    val e = remember { QuestEditing() }
    QuestEditors(vm, e)
    val shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val tall = maxHeight * 0.9f
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .then(if (expanded) Modifier.height(tall) else Modifier)
                .animateContentSize()
                .shadow(12.dp, shape)
                .clip(shape)
                .background(MaterialTheme.colorScheme.background)
                .onSizeChanged { onHeight(it.height) }
                .testTag("quest_sheet"),
        ) {
            // The handle and header: drag up or down, or tap, to pull the sheet up or let it down.
            var drag by remember { mutableStateOf(0f) }
            Column(
                Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = { drag = 0f },
                            onDragEnd = {
                                if (drag < -40f) expanded = true
                                if (drag > 40f) expanded = false
                            },
                        ) { _, dy -> drag += dy }
                    }
                    .clickable(onClickLabel = if (expanded) "Show less" else "Show all quests") { expanded = !expanded }
                    .padding(horizontal = 18.dp)
                    .padding(top = 8.dp, bottom = 6.dp),
            ) {
                Box(
                    Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(44.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.outline),
                )
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(leftText(lists.forToday.size), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    Text(
                        if (expanded) "Show less ▾" else "Show all ▴",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            if (expanded) {
                SegmentedTabs(
                    listOf("Quests · ${lists.forToday.size + lists.later.size}", "Nearby"),
                    tab,
                    { tab = it },
                    Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                )
                Box(Modifier.weight(1f).padding(horizontal = 16.dp)) {
                    if (tab == 1) nearby() else FullQuestList(vm, now, lists, e)
                }
            } else {
                Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp)) {
                    TrailBar(vm, now, compact = true)
                    lists.forToday.take(3).forEach { task ->
                        QuestRow(task, now, onClick = { e.editing = task }, onComplete = { vm.completeTask(task.id) }, onDelete = { vm.deleteTask(task.id) })
                    }
                    val more = lists.forToday.size - 3 + lists.later.size
                    if (more > 0) {
                        Text(
                            "+ $more more",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { expanded = true }
                                .padding(8.dp),
                        )
                    } else if (lists.forToday.isEmpty()) {
                        Text(
                            "Nothing pressing. Tap + to add a quest.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Unfolded and tablets: the quest sheet docked beside the map, always open,
 * with Quests and Nearby. [top] holds the compass, food and weather.
 */
@Composable
fun MapQuestPanel(vm: GameViewModel, now: Long, top: @Composable () -> Unit, nearby: @Composable () -> Unit, bottom: @Composable () -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val tasks = vm.state.tasks
    val lists = remember(tasks, now / 30_000) { mapQuestLists(tasks, now) }
    val e = remember { QuestEditing() }
    QuestEditors(vm, e)
    Column(Modifier.fillMaxSize().padding(start = 12.dp, end = 4.dp).testTag("quest_panel")) {
        top()
        Text(leftText(lists.forToday.size), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 4.dp, bottom = 6.dp))
        TrailBar(vm, now, compact = true)
        SegmentedTabs(listOf("Quests · ${lists.forToday.size + lists.later.size}", "Nearby"), tab, { tab = it }, Modifier.padding(vertical = 8.dp))
        Box(Modifier.weight(1f)) {
            if (tab == 1) nearby() else FullQuestList(vm, now, lists, e, showTrail = false)
        }
        if (tab == 1) bottom()
    }
}
