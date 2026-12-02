package com.monsterquest.app.reminders

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.monsterquest.app.MainActivity
import com.monsterquest.app.R
import com.monsterquest.app.data.SaveRepository
import com.monsterquest.app.widget.WidgetActions
import com.monsterquest.core.GameState
import com.monsterquest.core.WaterReminders

/**
 * Water in the notification panel (see [WaterReminders]):
 * - a silent notification that stays up during the window, with + 1 cup;
 * - and/or a gentle reminder to drink every so often in the window.
 *
 * A + 1 cup tap is queued like a widget tap ([WidgetActions]) and applied by
 * the game, so a running game never overwrites it; the panel shows the new
 * count straight away.
 */
object WaterNotifications {
    const val PANEL_CHANNEL = "water_panel"
    const val ALERT_CHANNEL = "water_alerts"
    private const val PANEL_ID = 7_100
    private const val ALERT_ID = 7_101
    const val ACTION_TICK = "com.monsterquest.app.water.TICK"
    const val ACTION_ALERT = "com.monsterquest.app.water.ALERT"
    const val ACTION_ADD = "com.monsterquest.app.water.ADD"

    private fun broadcast(context: Context, action: String, code: Int): PendingIntent = PendingIntent.getBroadcast(
        context,
        code,
        Intent(context, WaterReceiver::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun channels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(PANEL_CHANNEL, "Water tracker", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Today's glasses in your notification panel, with a button to add a cup. Silent."
                setShowBadge(false)
            },
        )
        nm.createNotificationChannel(
            NotificationChannel(ALERT_CHANNEL, "Water reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "A reminder to drink water, as often as you choose, during the hours you choose."
            },
        )
    }

    /** The save with any queued taps applied, so the count is current. */
    private fun current(context: Context, state: GameState): GameState = WidgetActions.applyTo(context, state)

    private fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
        context, 2,
        Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun addCup(context: Context, code: Int) =
        Notification.Action.Builder(null, "+ 1 cup", broadcast(context, ACTION_ADD, code)).build()

    /**
     * Brings everything up to date with [state]: the panel notification up
     * or down, and the alarms for the window's next edge and next reminder.
     */
    fun refresh(context: Context, state: GameState, nowMs: Long = System.currentTimeMillis()) {
        runCatching {
            val s = current(context, state)
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (WaterReminders.panelShown(s.settings, nowMs)) showPanel(context, s, nowMs) else nm.cancel(PANEL_ID)
            if (!s.settings.waterAlerts) nm.cancel(ALERT_ID)
            schedule(context, s, nowMs)
        }
    }

    private fun schedule(context: Context, s: GameState, nowMs: Long) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val tick = broadcast(context, ACTION_TICK, PANEL_ID)
        val alert = broadcast(context, ACTION_ALERT, ALERT_ID)
        // A few minutes late is fine for these, so no exact alarms.
        WaterReminders.nextPanelChange(s.settings, nowMs)?.let { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, it, tick) } ?: am.cancel(tick)
        WaterReminders.nextAlert(s.settings, nowMs)?.let { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, it, alert) } ?: am.cancel(alert)
    }

    private fun showPanel(context: Context, s: GameState, nowMs: Long) {
        channels(context)
        val (_, until) = WaterReminders.window(s.settings)
        val n = Notification.Builder(context, PANEL_CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_focus)
            .setContentTitle("Water")
            .setContentText(WaterReminders.panelText(s, nowMs))
            .setSubText("Until ${WaterReminders.clock(until)}")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setCategory(Notification.CATEGORY_STATUS)
            .setContentIntent(openApp(context))
            .addAction(addCup(context, PANEL_ID + 10))
            .build()
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        runCatching { nm.notify(PANEL_ID, n) }
    }

    private fun showAlert(context: Context, s: GameState, nowMs: Long) {
        channels(context)
        val text = WaterReminders.panelText(s, nowMs)
        val n = Notification.Builder(context, ALERT_CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_focus)
            .setContentTitle("Time for some water")
            .setContentText(text)
            .setCategory(Notification.CATEGORY_REMINDER)
            .setContentIntent(openApp(context))
            .setAutoCancel(true)
            .setTimeoutAfter(s.settings.waterEveryMin * 60_000L)
            .addAction(addCup(context, ALERT_ID + 10))
            .build()
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        runCatching { nm.notify(ALERT_ID, n) }
    }

    fun handle(context: Context, intent: Intent) {
        val nowMs = System.currentTimeMillis()
        val saved = SaveRepository(context).load()
        when (intent.action) {
            ACTION_ADD -> {
                WidgetActions.enqueue(context, WidgetActions.Kind.WATER, "cup", nowMs)
                (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(ALERT_ID)
            }
            ACTION_ALERT -> {
                val s = current(context, saved)
                if (WaterReminders.alertDue(s, nowMs)) showAlert(context, s, nowMs)
            }
        }
        refresh(context, saved, nowMs)
    }
}

/** Water alarms and the + 1 cup button. */
class WaterReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        Thread {
            try {
                WaterNotifications.handle(context, intent)
            } finally {
                pending.finish()
            }
        }.start()
    }
}
