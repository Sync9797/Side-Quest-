package com.monsterquest.app.ui

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.layout.wrapContentWidth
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
import kotlinx.coroutines.launch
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
        item(key = "due_reminders") { DueReminders(vm, now) }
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

/**
 * The Today sheet's level, and how much of the map it covers (so the map can
 * centre on the rest). While you drag it follows your finger ([heightPx]);
 * when you let go it springs to the nearest level, or the one you flung toward.
 * On the floating panel (unfolded and tablets) the middle level already fills
 * the height, so the last stretch above it ([topPx]) grows the panel into the
 * whole page instead.
 */
class TodaySheetState(initial: SheetLevel) {
    var level by mutableStateOf(initial)
    var coverRightPx by mutableIntStateOf(0)
    var coverBottomPx by mutableIntStateOf(0)
    /** The sheet's height while it's dragged or settling; null at rest. */
    var heightPx by mutableStateOf<Float?>(null)
    /** The level the current drag or move started from. */
    var origin by mutableStateOf(initial)
    /** Set to open the full page on its Nearby tab (from Nearby in the middle sheet). */
    var openNearby by mutableStateOf(false)
    var dragging = false
        private set
    /** Heights of each level, measured as the sheet rests there (pixels). */
    internal var collapsedPx = 0f
    internal var middlePx = 0f
    internal var maxPx = 0f
    internal var restingPx = 0f
    /** The floating panel (unfolded and tablets). */
    internal var wide = false
    internal var scope: kotlinx.coroutines.CoroutineScope? = null
    private var anim: kotlinx.coroutines.Job? = null

    /** The top of the travel: the screen's height, plus (on the panel) the stretch that grows it to the full page. */
    internal val topPx: Float get() = if (wide) maxPx * 1.35f else maxPx

    internal fun heightFor(l: SheetLevel): Float = when (l) {
        SheetLevel.COLLAPSED -> collapsedPx.takeIf { it > 0f } ?: (maxPx * 0.12f)
        SheetLevel.MIDDLE -> if (wide) maxPx else middlePx.takeIf { it > 0f } ?: (maxPx * 0.5f)
        SheetLevel.FULL -> topPx
    }

    /** The height to start a move from. */
    private fun restingHeight(): Float =
        if (level == SheetLevel.FULL) topPx else restingPx.takeIf { it > 0f } ?: heightFor(level)

    /**
     * How much of each level shows (collapsed, middle, full), from 0 to 1: at
     * rest just the one, and while it moves the two either side cross-fade.
     */
    internal fun fades(): FloatArray {
        val h = heightPx ?: return FloatArray(3) { if (it == level.ordinal) 1f else 0f }
        val c = heightFor(SheetLevel.COLLAPSED)
        val m = heightFor(SheetLevel.MIDDLE)
        // Each fade happens over the middle of its stretch, so the ends stay crisp.
        fun ramp(x: Float, a: Float, b: Float) = if (b <= a) (if (x >= b) 1f else 0f) else (((x - a) / (b - a) - 0.15f) / 0.7f).coerceIn(0f, 1f)
        val lower = ramp(h, c, m)
        if (wide && topPx > m) {
            // Between the panel and the whole page the panel itself stretches, and its list
            // hands over to the page as it goes: the two fades overlap, so there's always
            // something showing and never a blank (dark) moment in the middle.
            val t = ((h - m) / (topPx - m)).coerceIn(0f, 1f)
            val out = 1f - smooth(((t - 0.05f) / 0.55f).coerceIn(0f, 1f))
            val into = smooth(((t - 0.25f) / 0.55f).coerceIn(0f, 1f))
            return floatArrayOf(1f - lower, lower * out, into)
        }
        val upper = ramp(h, m, topPx)
        return floatArrayOf(1f - lower, lower * (1f - upper), upper)
    }

    private fun smooth(x: Float) = x * x * (3f - 2f * x)

    /** How far toward the full page (0 at the middle level or below, 1 at the top). */
    internal fun expansion(): Float {
        val h = heightPx ?: return if (level == SheetLevel.FULL) 1f else 0f
        val m = heightFor(SheetLevel.MIDDLE)
        return if (topPx <= m) 0f else ((h - m) / (topPx - m)).coerceIn(0f, 1f)
    }

    fun startDrag() {
        anim?.cancel()
        if (heightPx == null) {
            origin = level
            heightPx = restingHeight()
        }
        dragging = true
    }

    /** The finger moved [dy] pixels (down is positive). */
    fun dragBy(dy: Float) {
        val h = heightPx ?: return
        heightPx = (h - dy).coerceIn(minOf(heightFor(SheetLevel.COLLAPSED), maxPx), topPx)
    }

    /** Let go with [velocityY] (pixels a second, down is positive): spring to where it was heading. */
    fun release(velocityY: Float) {
        dragging = false
        val h = heightPx ?: return
        val projected = h - velocityY * 0.18f
        settleTo(SheetLevel.values().minBy { kotlin.math.abs(heightFor(it) - projected) })
    }

    /** Moves smoothly to [target]. */
    fun settleTo(target: SheetLevel) {
        anim?.cancel()
        dragging = false
        val sc = scope
        // Without a measured sheet there's nothing to animate.
        if (sc == null || maxPx <= 0f) {
            level = target; heightPx = null; return
        }
        val from = heightPx ?: restingHeight()
        if (heightPx == null) origin = level
        heightPx = from
        anim = sc.launch {
            val a = androidx.compose.animation.core.Animatable(from)
            val m = heightFor(SheetLevel.MIDDLE)
            // The panel opening to (or closing from) the whole page glides on a set curve, without a bounce.
            val spec: androidx.compose.animation.core.AnimationSpec<Float> =
                if (wide && maxOf(from, heightFor(target)) > m + 1f) androidx.compose.animation.core.tween(420, easing = androidx.compose.animation.core.FastOutSlowInEasing)
                else androidx.compose.animation.core.spring(dampingRatio = 0.86f, stiffness = 520f)
            a.animateTo(heightFor(target), spec) { heightPx = value }
            level = target
            heightPx = null
        }
    }

    fun up() = settleTo(if (level == SheetLevel.COLLAPSED) SheetLevel.MIDDLE else SheetLevel.FULL)
    fun down() = settleTo(if (level == SheetLevel.FULL) SheetLevel.MIDDLE else SheetLevel.COLLAPSED)
    /** The handle: a tap opens the whole Today page (or, from there, goes back to the map). */
    fun toggleFull() = settleTo(if (level == SheetLevel.FULL) SheetLevel.MIDDLE else SheetLevel.FULL)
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
    LaunchedEffect(sheet.level, sheet.heightPx != null) { if (sheet.level != SheetLevel.FULL || sheet.heightPx != null) mapStarted = true }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        if (mapStarted) {
            MapScreen(vm, sheet) { nearby, counts -> TodaySheet(vm, sheet, nearby, counts) }
        } else {
            TodaySheet(vm, sheet, null, null)
        }
    }
}

/**
 * Swiping down from the top of the full Today page pulls the sheet down with
 * your finger; scrolling back up raises it again before the page scrolls.
 */
private class PullToLower(val sheet: TodaySheetState) : NestedScrollConnection {
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (sheet.dragging && source == NestedScrollSource.UserInput && available.y < 0f && (sheet.heightPx ?: 0f) < sheet.topPx) {
            sheet.dragBy(available.y)
            return Offset(0f, available.y)
        }
        return Offset.Zero
    }
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source == NestedScrollSource.UserInput && available.y > 0f) {
            if (!sheet.dragging) sheet.startDrag()
            sheet.dragBy(available.y)
            return Offset(0f, available.y)
        }
        return Offset.Zero
    }
    override suspend fun onPreFling(available: Velocity): Velocity {
        if (sheet.dragging) {
            sheet.release(available.y)
            return available
        }
        return Velocity.Zero
    }
}

/** Drag on [this] to move the sheet: it follows your finger, then springs to a level. */
private fun Modifier.sheetDrag(sheet: TodaySheetState): Modifier = pointerInput(sheet) {
    val tracker = androidx.compose.ui.input.pointer.util.VelocityTracker()
    var total = 0f
    detectVerticalDragGestures(
        onDragStart = { tracker.resetTracking(); total = 0f; sheet.startDrag() },
        onDragEnd = { sheet.release(tracker.calculateVelocity().y) },
        onDragCancel = { sheet.release(0f) },
    ) { change, dy ->
        change.consume()
        // Track the finger's own travel: the sheet moves under it.
        total += dy
        tracker.addPosition(change.uptimeMillis, Offset(0f, total))
        sheet.dragBy(dy)
    }
}

/** The pill along the top: drag it, or tap it for the whole Today page. */
@Composable
private fun SheetHandle(sheet: TodaySheetState, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(width = 72.dp, height = 22.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClickLabel = if (sheet.level == SheetLevel.FULL) "Show the map" else "Open the whole Today page") { sheet.toggleFull() }
            .testTag("sheet_handle"),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .width(44.dp)
                .height(5.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.outline),
        )
    }
}

/** Collapsed: today's progress bar, which pulls up into the quest list. */
@Composable
private fun ProgressStrip(vm: GameViewModel, now: Long, sheet: TodaySheetState, modifier: Modifier = Modifier) {
    val t = Planner.today(vm.state.tasks, now)
    Column(
        modifier
            .fillMaxWidth()
            .clickable(onClickLabel = "Show quests") { sheet.up() }
            .padding(horizontal = 18.dp)
            .padding(top = 2.dp, bottom = 12.dp)
            .testTag("sheet_collapsed"),
    ) {
        SheetHandle(sheet, Modifier.align(Alignment.CenterHorizontally))
        Row(Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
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
private fun MiddleHeader(left: Int, sheet: TodaySheetState, due: Int = 0, nearbyPage: Boolean = false) {
    Column(
        Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = if (nearbyPage) "Show everything nearby" else "Show the whole Today page") {
                if (nearbyPage) sheet.openNearby = true
                sheet.up()
            }
            .padding(horizontal = 18.dp)
            .padding(top = 2.dp, bottom = 6.dp),
    ) {
        SheetHandle(sheet, Modifier.align(Alignment.CenterHorizontally))
        Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                // The title cross-fades as you swipe between the quests and Nearby.
                androidx.compose.animation.Crossfade(nearbyPage, animationSpec = androidx.compose.animation.core.tween(220), label = "title") { near ->
                    Column {
                        Text(if (near) "Nearby" else leftText(left), style = MaterialTheme.typography.titleLarge)
                        if (due > 0 && !near) DueNote(due)
                    }
                }
            }
            Text("Show all ▴", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
        }
    }
}

/** The top three quests, with today's trail, and how many more there are. */
@Composable
private fun TopQuests(vm: GameViewModel, now: Long, lists: MapQuestLists, e: QuestEditing, onMore: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier) {
        TrailBar(vm, now, compact = true)
        DueReminders(vm, now)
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
    val pull = remember(sheet) { PullToLower(sheet) }
    // On a phone: Today, Week and Journey (then Nearby over the map). Unfolded and on tablets
    // Week and Journey have their own switch beside the quests.
    val pages = if (useTwoPane()) listOf(TodayPage.TODAY) else TodayPage.values().toList()
    val labels = pages.map { it.label } + if (nearby != null) listOf("Nearby") else emptyList()
    val nearbyTab = if (nearby != null) pages.size else -1
    LaunchedEffect(sheet.openNearby) {
        if (sheet.openNearby) { if (nearbyTab >= 0) tab = nearbyTab; sheet.openNearby = false }
    }
    Column(Modifier.fillMaxSize().testTag("sheet_full")) {
        Column(Modifier.fillMaxWidth().sheetDrag(sheet).padding(horizontal = 16.dp).padding(top = 2.dp, bottom = 4.dp)) {
            SheetHandle(sheet, Modifier.align(Alignment.CenterHorizontally))
            Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                if (labels.size > 1) {
                    SegmentedTabs(labels, tab.coerceIn(0, labels.size - 1), { tab = it }, Modifier.weight(1f))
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
            if (tab == nearbyTab && nearby != null) {
                Box(Modifier.padding(horizontal = 16.dp)) { NearbyTab(nearby, counts) }
            } else {
                QuestsScreen(vm, pages.getOrElse(tab) { TodayPage.TODAY }) { p -> tab = pages.indexOf(p).coerceAtLeast(0) }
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
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    androidx.compose.runtime.SideEffect { sheet.scope = scope; sheet.wide = wide }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val margin = 12.dp
        val marginPx = with(density) { margin.toPx() }
        sheet.maxPx = with(density) { maxHeight.toPx() } - if (wide) marginPx * 2 else 0f
        val h = sheet.heightPx
        val fades = sheet.fades()
        val grow = sheet.expansion()
        // A level draws while it shows at all, and the one a move started from stays (so a drag on it carries on).
        fun drawn(l: SheetLevel) = fades[l.ordinal] > 0.02f || (h != null && sheet.origin == l)
        fun Modifier.fade(l: SheetLevel) = graphicsLayer { alpha = fades[l.ordinal] }
        // Measures each level as it rests, and tells the map what's covered (only at rest: not every frame).
        fun Modifier.measured(right: Boolean): Modifier = onSizeChanged {
            if (sheet.heightPx != null) return@onSizeChanged
            val px = it.height.toFloat()
            sheet.restingPx = px
            when (sheet.level) {
                SheetLevel.COLLAPSED -> sheet.collapsedPx = px
                SheetLevel.MIDDLE -> if (!wide) sheet.middlePx = px
                SheetLevel.FULL -> {}
            }
            if (sheet.level == SheetLevel.FULL) {
                sheet.coverRightPx = 0; sheet.coverBottomPx = it.height
            } else if (right && sheet.level == SheetLevel.MIDDLE) {
                sheet.coverRightPx = it.width + (marginPx * 2).toInt(); sheet.coverBottomPx = 0
            } else {
                sheet.coverRightPx = 0; sheet.coverBottomPx = it.height + if (right) (marginPx * 2).toInt() else 0
            }
        }
        // The small levels keep their natural height as the sheet shrinks past them (clipped, not squashed).
        val natural = Modifier.fillMaxWidth().wrapContentHeight(Alignment.Top, unbounded = true)
        if (!wide) {
            val sized = when {
                h != null -> Modifier.height(with(density) { h.toDp() })
                sheet.level == SheetLevel.FULL -> Modifier.fillMaxHeight()
                else -> Modifier
            }
            val round = 24.dp * (1f - grow)
            val shape = RoundedCornerShape(topStart = round, topEnd = round)
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .then(sized)
                    .shadow(12.dp, shape)
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.background)
                    .measured(right = false)
                    // Always on (so a drag survives the content changing under it); on the full page
                    // the list scrolls first, and a pull from its top moves the sheet instead.
                    .sheetDrag(sheet)
                    .testTag("quest_sheet"),
            ) {
                if (drawn(SheetLevel.COLLAPSED)) {
                    ProgressStrip(vm, now, sheet, natural.fade(SheetLevel.COLLAPSED))
                }
                if (drawn(SheetLevel.MIDDLE)) {
                    Column(natural.fade(SheetLevel.MIDDLE)) {
                        val quests: @Composable (Modifier) -> Unit = { m ->
                            TopQuests(vm, now, lists, e, onMore = { sheet.up() }, modifier = m.padding(horizontal = 16.dp).padding(bottom = 8.dp))
                        }
                        if (nearby == null) {
                            MiddleHeader(lists.forToday.size, sheet, dueCount(vm, now))
                            quests(Modifier)
                        } else {
                            // Swipe left for what's nearby, right for the quests again.
                            val pager = androidx.compose.foundation.pager.rememberPagerState(pageCount = { 2 })
                            val pagerScope = androidx.compose.runtime.rememberCoroutineScope()
                            var questsH by remember { mutableIntStateOf(0) }
                            MiddleHeader(lists.forToday.size, sheet, dueCount(vm, now), nearbyPage = pager.currentPage == 1)
                            PageSwitch(pager.currentPage) { pagerScope.launch { pager.animateScrollToPage(1 - pager.currentPage) } }
                            androidx.compose.foundation.pager.HorizontalPager(
                                pager,
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier.fillMaxWidth().testTag("middle_pager"),
                            ) { page ->
                                // Each page fades as it slides away and in as it arrives.
                                val away = kotlin.math.abs((pager.currentPage - page) + pager.currentPageOffsetFraction).coerceIn(0f, 1f)
                                val faded = Modifier.graphicsLayer { alpha = 1f - away }
                                if (page == 0) {
                                    // At least as tall as Nearby gets, so swiping between them doesn't resize the sheet.
                                    quests(faded.heightIn(min = 300.dp).onSizeChanged { questsH = it.height })
                                } else {
                                    // As tall as the quests (so the sheet stays put), and never cramped.
                                    val h = with(density) { maxOf(questsH.toFloat(), 300.dp.toPx()).toDp() }
                                    val pull = remember(sheet) { PullToLower(sheet) }
                                    Box(faded.fillMaxWidth().height(h).padding(horizontal = 16.dp).nestedScroll(pull).testTag("middle_nearby")) {
                                        NearbyTab(nearby, counts)
                                    }
                                }
                            }
                        }
                    }
                }
                if (drawn(SheetLevel.FULL)) {
                    Box(Modifier.fillMaxSize().fade(SheetLevel.FULL)) { FullToday(vm, sheet, nearby, counts) }
                }
            }
        } else {
            // Floating on the right, clear of the edges; the map keeps the rest and centres on it.
            // Toward the full page the panel grows to the whole screen: wider, out to the edges, square corners.
            val panelW = maxWidth * (if (landscape) 0.42f else 0.45f)
            val edge = margin * (1f - grow)
            val shape = RoundedCornerShape(22.dp * (1f - grow))
            val sized = when {
                h != null -> Modifier.height(with(density) { (minOf(h, sheet.maxPx) + marginPx * 2 * grow).toDp() })
                sheet.level == SheetLevel.COLLAPSED -> Modifier
                else -> Modifier.fillMaxHeight()
            }
            val fullW = maxWidth
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(edge)
                    .width(panelW + (fullW - panelW) * grow)
                    .then(sized)
                    .shadow(14.dp * (1f - grow), shape)
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.background)
                    .measured(right = true),
            ) {
                if (drawn(SheetLevel.COLLAPSED)) {
                    ProgressStrip(vm, now, sheet, natural.fade(SheetLevel.COLLAPSED).sheetDrag(sheet))
                }
                if (drawn(SheetLevel.MIDDLE)) {
                    var tab by rememberSaveable { mutableIntStateOf(0) }
                    Column(Modifier.fillMaxSize().graphicsLayer { val a = fades[SheetLevel.MIDDLE.ordinal]; alpha = a; if (grow > 0f) { val sc = 1f + 0.03f * grow; scaleX = sc; scaleY = sc; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0.3f) } }.testTag("quest_panel")) {
                        Column(Modifier.fillMaxWidth().sheetDrag(sheet).padding(horizontal = 16.dp).padding(top = 2.dp, bottom = 4.dp)) {
                            SheetHandle(sheet, Modifier.align(Alignment.CenterHorizontally))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(leftText(lists.forToday.size), style = MaterialTheme.typography.titleLarge)
                                    dueCount(vm, now).takeIf { it > 0 }?.let { DueNote(it) }
                                }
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
                if (drawn(SheetLevel.FULL)) {
                    // Laid out at the full page's width from the panel's left edge, so it doesn't reflow as the panel grows.
                    Box(
                        Modifier
                            .fillMaxHeight()
                            .wrapContentWidth(Alignment.Start, unbounded = true)
                            .width(fullW)
                            .graphicsLayer {
                                // Stretches into place with the panel as it fades in.
                                val a = fades[SheetLevel.FULL.ordinal]
                                alpha = a
                                val sc = 0.97f + 0.03f * grow
                                scaleX = sc; scaleY = sc
                                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0.3f)
                            },
                    ) { FullToday(vm, sheet, nearby, counts) }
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

/** Reminders that have rung and are waiting: Done or Skip right on them. */
private fun dueReminders(vm: GameViewModel, now: Long) =
    vm.state.reminders.filter { com.monsterquest.core.Reminders.isOpen(it, now) }.sortedBy { it.hour * 60 + it.minute }

private fun dueCount(vm: GameViewModel, now: Long) = dueReminders(vm, now).size

/** "1 reminder due", under the quests line: kept apart from the quest count. */
@Composable
private fun DueNote(n: Int) {
    Text(
        if (n == 1) "1 reminder due" else "$n reminders due",
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = Gold,
        modifier = Modifier.testTag("due_note"),
    )
}

/**
 * Over the map, a reminder shows only once it has rung and is waiting to be
 * done (finishing on time keeps its streak); the rest stay on the Today page.
 */
@Composable
private fun DueReminders(vm: GameViewModel, now: Long) {
    val due = dueReminders(vm, now)
    if (due.isEmpty()) return
    Column(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 4.dp).testTag("due_reminders")) {
        ListLabel("DUE NOW", Modifier.padding(top = 4.dp))
        due.forEach { r ->
            val streak = com.monsterquest.core.Reminders.streak(r, now)
            Row(
                Modifier.fillMaxWidth().padding(vertical = 6.dp).testTag("due_reminder_${r.id}"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                com.monsterquest.app.ui.art.GIcon(com.monsterquest.app.ui.art.GameIcon.HOURGLASS, Modifier.size(20.dp), Gold)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(r.title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    Text(
                        "Reminder · ${r.timeLabel}" + if (streak > 0) " · streak $streak" else "",
                        fontSize = 12.sp,
                        color = Gold,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                }
                androidx.compose.material3.TextButton(onClick = { vm.skipReminder(r.id) }) { Text("Skip", fontSize = 13.sp) }
                SmallButton("Done", { vm.completeReminder(r.id) })
            }
        }
    }
}

/** Under the middle sheet's title: two dots for the two pages, and the swipe hint (a tap flips the page too). */
@Composable
private fun PageSwitch(page: Int, onFlip: () -> Unit) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(2) { i ->
            val on = page == i
            val w by androidx.compose.animation.core.animateDpAsState(if (on) 18.dp else 6.dp, label = "dot")
            Box(
                Modifier
                    .padding(end = 5.dp)
                    .width(w)
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
            )
        }
        Spacer(Modifier.weight(1f))
        Text(
            if (page == 0) "Swipe for Nearby ⇆" else "Swipe for quests ⇆",
            fontSize = 12.sp,
            color = muted,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClickLabel = if (page == 0) "Show what's nearby" else "Show the quests", onClick = onFlip)
                .padding(horizontal = 6.dp, vertical = 4.dp)
                .testTag("page_switch"),
        )
    }
}
