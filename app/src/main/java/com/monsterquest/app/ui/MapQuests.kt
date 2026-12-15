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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Velocity
import com.monsterquest.app.GameViewModel
import com.monsterquest.core.Planner
import com.monsterquest.core.QuestTask
import java.time.Instant
import java.time.ZoneId

/*
 * The Today tab's sheet over the map: on a phone, a sheet along the bottom
 * (progress bar, top quests, or the whole Today page); unfolded and on
 * tablets, a floating panel on the right.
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

/** Where the Today sheet rests: a progress strip, the top quests over the map, or the whole Today page. */
enum class SheetLevel { COLLAPSED, MIDDLE, FULL }

/** The Today sheet's level, and how much of the map it covers (so the map can centre on the rest). */
class TodaySheetState(initial: SheetLevel) {
    var level by mutableStateOf(initial)
    var coverRightPx by mutableIntStateOf(0)
    var coverBottomPx by mutableIntStateOf(0)
    fun up() { level = if (level == SheetLevel.COLLAPSED) SheetLevel.MIDDLE else SheetLevel.FULL }
    fun down() { level = if (level == SheetLevel.FULL) SheetLevel.MIDDLE else SheetLevel.COLLAPSED }
}

/**
 * The Today tab: the map fills the screen and the Today sheet sits on top.
 * Swipe it down to a progress strip for the whole map, or up over the map
 * for the full Today page. It remembers where you left it; without location
 * access it opens full. The map only loads once you lower the sheet.
 */
@Composable
fun TodayScreen(vm: GameViewModel, openOnMap: Boolean = false) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val located = hasLocationPermission(context)
    val prefs = remember { context.getSharedPreferences("today_sheet", android.content.Context.MODE_PRIVATE) }
    val sheet = remember {
        TodaySheetState(
            when {
                !located -> SheetLevel.FULL
                openOnMap -> SheetLevel.MIDDLE
                else -> runCatching { SheetLevel.valueOf(prefs.getString("level", null) ?: "MIDDLE") }.getOrDefault(SheetLevel.MIDDLE)
            },
        )
    }
    LaunchedEffect(sheet.level) { if (located) prefs.edit().putString("level", sheet.level.name).apply() }
    // Back lowers the sheet a level before leaving the app.
    BackHandler(enabled = sheet.level != SheetLevel.COLLAPSED) { sheet.down() }
    var mapStarted by rememberSaveable { mutableStateOf(sheet.level != SheetLevel.FULL) }
    LaunchedEffect(sheet.level) { if (sheet.level != SheetLevel.FULL) mapStarted = true }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        if (mapStarted) {
            MapScreen(vm, sheet) { nearby, counts -> TodaySheet(vm, sheet, nearby, counts) }
        } else {
            TodaySheet(vm, sheet, null, null)
        }
    }
}

/** Swiping down past the top of the full Today page lowers the sheet. */
private class PullToLower(val onLower: () -> Unit) : NestedScrollConnection {
    private var pulled = 0f
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source == NestedScrollSource.UserInput && available.y > 0f) {
            pulled += available.y
            return Offset(0f, available.y)
        }
        if (consumed.y < 0f) pulled = 0f
        return Offset.Zero
    }
    override suspend fun onPreFling(available: Velocity): Velocity {
        if (pulled > 160f) onLower()
        pulled = 0f
        return Velocity.Zero
    }
}

/** Drag up or down on [this] to move the sheet a level. */
private fun Modifier.sheetDrag(sheet: TodaySheetState): Modifier = pointerInput(sheet) {
    var drag = 0f
    detectVerticalDragGestures(
        onDragStart = { drag = 0f },
        onDragEnd = {
            when {
                drag < -260f -> sheet.level = SheetLevel.FULL
                drag < -40f -> sheet.up()
                drag > 260f -> sheet.level = SheetLevel.COLLAPSED
                drag > 40f -> sheet.down()
            }
        },
    ) { _, dy -> drag += dy }
}

@Composable
private fun SheetHandle(modifier: Modifier = Modifier) {
    Box(
        modifier
            .width(44.dp)
            .height(5.dp)
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.outline),
    )
}

/** Collapsed: today's progress bar, which pulls up into the quest list. */
@Composable
private fun ProgressStrip(vm: GameViewModel, now: Long, sheet: TodaySheetState, modifier: Modifier = Modifier) {
    val t = Planner.today(vm.state.tasks, now)
    Column(
        modifier
            .fillMaxWidth()
            .sheetDrag(sheet)
            .clickable(onClickLabel = "Show quests") { sheet.up() }
            .padding(horizontal = 18.dp)
            .padding(top = 8.dp, bottom = 12.dp)
            .testTag("sheet_collapsed"),
    ) {
        SheetHandle(Modifier.align(Alignment.CenterHorizontally))
        Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                when {
                    t.total == 0 -> "Nothing planned today"
                    t.left == 0 -> "All done for today"
                    else -> leftText(t.left)
                },
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f),
            )
            if (t.total > 0) Text("${t.done} of ${t.total} done", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (t.total > 0) ProgressSegments(t.done, t.total)
    }
}

/** The quests line and Show all, at the top of the middle sheet. */
@Composable
private fun MiddleHeader(left: Int, sheet: TodaySheetState) {
    Column(
        Modifier
            .fillMaxWidth()
            .sheetDrag(sheet)
            .clickable(onClickLabel = "Show the whole Today page") { sheet.up() }
            .padding(horizontal = 18.dp)
            .padding(top = 8.dp, bottom = 6.dp),
    ) {
        SheetHandle(Modifier.align(Alignment.CenterHorizontally))
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(leftText(left), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            Text("Show all ▴", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
        }
    }
}

/** The top three quests, with today's trail, and how many more there are. */
@Composable
private fun TopQuests(vm: GameViewModel, now: Long, lists: MapQuestLists, e: QuestEditing, onMore: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier) {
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
                    .clickable(onClick = onMore)
                    .padding(8.dp),
            )
        } else if (lists.forToday.isEmpty()) {
            Text(
                "Nothing pressing. Pull up to add a quest.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp),
            )
        }
    }
}

/** What's near (places on the map, with their counts at the top). */
@Composable
private fun NearbyTab(nearby: @Composable () -> Unit, counts: (@Composable (Modifier) -> Unit)?) {
    Column(Modifier.fillMaxSize()) {
        counts?.invoke(Modifier.fillMaxWidth().padding(vertical = 6.dp))
        Box(Modifier.weight(1f)) { nearby() }
    }
}

/** The full sheet: the Today page (or Nearby), with Map to lower it. */
@Composable
private fun FullToday(vm: GameViewModel, sheet: TodaySheetState, nearby: (@Composable () -> Unit)?, counts: (@Composable (Modifier) -> Unit)?) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val pull = remember(sheet) { PullToLower { sheet.down() } }
    Column(Modifier.fillMaxSize().testTag("sheet_full")) {
        Column(Modifier.fillMaxWidth().sheetDrag(sheet).padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 4.dp)) {
            SheetHandle(Modifier.align(Alignment.CenterHorizontally))
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (nearby != null) {
                    SegmentedTabs(listOf("Today", "Nearby"), tab, { tab = it }, Modifier.weight(1f))
                } else {
                    Spacer(Modifier.weight(1f))
                }
                Text(
                    "Map ▾",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClickLabel = "Show the map") { sheet.down() }
                        .padding(8.dp)
                        .testTag("sheet_to_map"),
                )
            }
        }
        Box(Modifier.weight(1f).nestedScroll(pull)) {
            if (tab == 1 && nearby != null) {
                Box(Modifier.padding(horizontal = 16.dp)) { NearbyTab(nearby, counts) }
            } else {
                QuestsScreen(vm)
            }
        }
    }
}

/**
 * The Today sheet over the map. On a phone it spans the bottom: collapsed to
 * today's progress bar, in the middle with the trail and the three most
 * pressing quests, or full as the whole Today page. Unfolded and on tablets
 * it floats on the right as a rounded panel that doesn't touch the edges.
 */
@Composable
fun TodaySheet(vm: GameViewModel, sheet: TodaySheetState, nearby: (@Composable () -> Unit)?, counts: (@Composable (Modifier) -> Unit)?) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(30_000)
            now = System.currentTimeMillis()
        }
    }
    val tasks = vm.state.tasks
    val lists = remember(tasks, now / 30_000) { mapQuestLists(tasks, now) }
    val e = remember { QuestEditing() }
    QuestEditors(vm, e)
    val density = androidx.compose.ui.platform.LocalDensity.current
    // Unfolded (a fold down the middle) or a tablet: the floating panel.
    val wide = LocalFold.current?.isSeparating == true || widthClass() != WidthClass.COMPACT
    val landscape = androidx.compose.ui.platform.LocalConfiguration.current.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val level = sheet.level
        if (level == SheetLevel.FULL) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .onSizeChanged { sheet.coverBottomPx = it.height; sheet.coverRightPx = 0 },
            ) { FullToday(vm, sheet, nearby, counts) }
        } else if (!wide) {
            val shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
            Column(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .animateContentSize()
                    .shadow(12.dp, shape)
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.background)
                    .onSizeChanged { sheet.coverBottomPx = it.height; sheet.coverRightPx = 0 }
                    .testTag("quest_sheet"),
            ) {
                if (level == SheetLevel.COLLAPSED) {
                    ProgressStrip(vm, now, sheet)
                } else {
                    MiddleHeader(lists.forToday.size, sheet)
                    TopQuests(vm, now, lists, e, onMore = { sheet.up() }, modifier = Modifier.sheetDrag(sheet).padding(horizontal = 16.dp).padding(bottom = 8.dp))
                }
            }
        } else {
            // Floating on the right, clear of the edges; the map keeps the rest and centres on it.
            val margin = 12.dp
            val panelW = maxWidth * (if (landscape) 0.42f else 0.45f)
            val shape = RoundedCornerShape(22.dp)
            val panel = Modifier
                .padding(margin)
                .width(panelW)
                .shadow(14.dp, shape)
                .clip(shape)
                .background(MaterialTheme.colorScheme.background)
            if (level == SheetLevel.COLLAPSED) {
                Box(
                    panel
                        .align(Alignment.BottomEnd)
                        .onSizeChanged { sheet.coverRightPx = 0; sheet.coverBottomPx = it.height + with(density) { (margin * 2).roundToPx() } },
                ) { ProgressStrip(vm, now, sheet) }
            } else {
                var tab by rememberSaveable { mutableIntStateOf(0) }
                Column(
                    panel
                        .align(Alignment.TopEnd)
                        .fillMaxHeight()
                        .onSizeChanged { sheet.coverBottomPx = 0; sheet.coverRightPx = it.width + with(density) { (margin * 2).roundToPx() } }
                        .testTag("quest_panel"),
                ) {
                    Column(Modifier.fillMaxWidth().sheetDrag(sheet).padding(horizontal = 16.dp).padding(top = 10.dp, bottom = 4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(leftText(lists.forToday.size), style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                            SheetButton("▾", "Shrink to the progress bar") { sheet.down() }
                            SheetButton("▴", "Show the whole Today page") { sheet.up() }
                        }
                    }
                    TrailBar(vm, now, Modifier.padding(horizontal = 16.dp), compact = true)
                    if (nearby != null) {
                        SegmentedTabs(listOf("Quests · ${lists.forToday.size + lists.later.size}", "Nearby"), tab, { tab = it }, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                    }
                    Box(Modifier.weight(1f).padding(horizontal = 16.dp)) {
                        if (tab == 1 && nearby != null) NearbyTab(nearby, counts) else FullQuestList(vm, now, lists, e, showTrail = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun SheetButton(symbol: String, label: String, onClick: () -> Unit) {
    Box(
        Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClickLabel = label, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Text(symbol, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary) }
}
