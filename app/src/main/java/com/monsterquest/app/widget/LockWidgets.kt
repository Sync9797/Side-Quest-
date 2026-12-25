package com.monsterquest.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.monsterquest.app.MainActivity
import com.monsterquest.app.R
import com.monsterquest.app.data.SaveRepository
import com.monsterquest.core.GameState
import com.monsterquest.core.HomeWidget
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/*
 * Small widgets sized for the lock screen (Samsung One UI's lock screen
 * widgets, or any lock screen that takes them), and fine on the home screen
 * too: smoked glass with white text, like the lock screen's own.
 */

private val White = ColorProvider(Color.White)
private val Soft = ColorProvider(Color(0xCCFFFFFF))

/** What the lock screen widgets show, worked out from the save. */
internal object LockWidgetText {
    /** Title and second line for Next up: a phone-free session running, else the next quest or reminder. */
    fun next(state: GameState, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): Pair<String, String> {
        state.focus?.takeIf { it.endMs > nowMs }?.let { f ->
            val until = clock(f.endMs, zone)
            return if (f.pomodoro) "Pomodoro: ${f.rounds} rounds" to "Phone down · ends $until"
            else "Phone-free session" to "Phone down until $until"
        }
        val next = HomeWidget.summary(state, nowMs, zone).next ?: return "All clear" to "Nothing planned"
        return next.title to (next.time ?: "Next up")
    }

    fun steps(state: GameState, today: LocalDate = LocalDate.now()): Long {
        val day = today.toEpochDay()
        return state.stepHistory[day]?.toLong() ?: state.healthSteps?.takeIf { state.healthDay == day } ?: 0L
    }

    /** 3,674 / 12.4k: short enough for the square. */
    fun shortSteps(n: Long): String = when {
        n >= 100_000 -> "${n / 1000}k"
        n >= 10_000 -> String.format(Locale.US, "%.1fk", n / 1000.0)
        else -> String.format(Locale.US, "%,d", n)
    }

    private fun clock(ms: Long, zone: ZoneId): String =
        DateTimeFormatter.ofPattern("h:mm a", Locale.US).format(Instant.ofEpochMilli(ms).atZone(zone))
}

private fun GlanceModifier.lockGlass() =
    fillMaxSize()
        .background(ImageProvider(R.drawable.lock_glass))
        .cornerRadius(22.dp)
        .clickable(actionStartActivity<MainActivity>())

/** 2x1: the next quest or reminder (or the session running), like a quote card. */
class NextUpLockWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val state = withContext(Dispatchers.IO) { SaveRepository(context).load() }
        provideContent { NextUp(state) }
    }
}

@Composable
private fun NextUp(state: GameState) {
    val (title, sub) = LockWidgetText.next(state, System.currentTimeMillis())
    val tall = LocalSize.current.height >= 72.dp
    Column(
        GlanceModifier.lockGlass().padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = TextStyle(color = White, fontSize = 14.sp, fontWeight = FontWeight.Bold), maxLines = if (tall) 2 else 1)
        Text(sub, style = TextStyle(color = Soft, fontSize = 12.sp), maxLines = 1)
    }
}

/** 1x1: a walker and today's steps, like the weather square. */
class StepsLockWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val state = withContext(Dispatchers.IO) { SaveRepository(context).load() }
        provideContent { Steps(state) }
    }
}

@Composable
private fun Steps(state: GameState) {
    val n = LockWidgetText.steps(state)
    Column(
        GlanceModifier.lockGlass().padding(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Image(ImageProvider(R.drawable.lock_walk), contentDescription = "Steps today", modifier = GlanceModifier.size(22.dp), colorFilter = ColorFilter.tint(White))
        Spacer(GlanceModifier.height(4.dp))
        Text(LockWidgetText.shortSteps(n), style = TextStyle(color = White, fontSize = 15.sp, fontWeight = FontWeight.Bold), maxLines = 1)
    }
}

class NextUpLockReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NextUpLockWidget()
}

class StepsLockReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = StepsLockWidget()
}

object LockWidgets {
    suspend fun refresh(context: Context) {
        NextUpLockWidget().updateAll(context)
        StepsLockWidget().updateAll(context)
    }
}
