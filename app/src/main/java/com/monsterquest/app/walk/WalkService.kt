package com.monsterquest.app.walk

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.monsterquest.app.MainActivity
import com.monsterquest.app.R
import com.monsterquest.app.focus.LiveUpdate
import java.util.Locale

/**
 * Runs while the battery saver walk is on, so you can lock the phone:
 * - keeps counting steps (the phone's step counter) and hands them to the
 *   game, so monsters can still find you with the screen off;
 * - shows the walk as a Live Update (a status bar chip, and the Now Bar on
 *   Samsung): steps this walk, or "Ambushed!" when a monster leaps out, with
 *   a buzz. Opening the game starts the fight.
 */
class WalkService : Service() {
    private var listener: SensorEventListener? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createChannels(this)
        val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        ServiceCompat.startForeground(this, ONGOING_ID, notification(this, status), type)
        startCounting()
        return START_NOT_STICKY
    }

    private fun startCounting() {
        if (listener != null) return
        val permitted = Build.VERSION.SDK_INT < 29 ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED
        if (!permitted) return
        val sm = getSystemService(SENSOR_SERVICE) as SensorManager
        // The wake-up step counter reports with the screen off; without one, the plain counter (batched by the phone).
        val wake = sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER, true)
        val sensor = wake ?: sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) ?: return
        val l = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                stepSink?.invoke(event.values[0].toLong())
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        sm.registerListener(l, sensor, SensorManager.SENSOR_DELAY_NORMAL, REPORT_LATENCY_US)
        listener = l
    }

    override fun onDestroy() {
        listener?.let { (getSystemService(SENSOR_SERVICE) as SensorManager).unregisterListener(it) }
        listener = null
        super.onDestroy()
    }

    /** What the pill shows. */
    data class Status(val steps: Int = 0, val ambush: String? = null, val startMs: Long = System.currentTimeMillis())

    companion object {
        private const val CHANNEL = "walk_live"
        private const val ALERT_CHANNEL = "walk_ambush"
        private const val ONGOING_ID = 51
        private const val ALERT_ID = 52

        /** Let the counter batch for up to 20 s, so the phone can sleep between reports. */
        private const val REPORT_LATENCY_US = 20_000_000

        /** Where step counter readings go while the walk runs (the game sets it). */
        @Volatile var stepSink: ((Long) -> Unit)? = null

        @Volatile private var status = Status()
        @Volatile private var running = false

        fun start(context: Context, sink: (Long) -> Unit) {
            stepSink = sink
            status = Status()
            running = true
            runCatching { ContextCompat.startForegroundService(context, Intent(context, WalkService::class.java)) }
        }

        fun stop(context: Context) {
            running = false
            stepSink = null
            context.stopService(Intent(context, WalkService::class.java))
            (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(ALERT_ID)
        }

        /** Steps walked since the walk began. */
        fun steps(context: Context, steps: Int) {
            if (!running || status.ambush != null || steps == status.steps) return
            status = status.copy(steps = steps)
            post(context)
        }

        /** A monster (or a thug) leapt out: the pill says so, and the phone buzzes. */
        fun ambushed(context: Context, what: String) {
            if (!running) return
            status = status.copy(ambush = what)
            post(context)
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            createChannels(context)
            nm.notify(
                ALERT_ID,
                NotificationCompat.Builder(context, ALERT_CHANNEL)
                    .setSmallIcon(R.drawable.ic_stat_focus)
                    .setContentTitle("Ambushed!")
                    .setContentText("$what. Open Side Quest to fight.")
                    .setCategory(NotificationCompat.CATEGORY_EVENT)
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setVibrate(longArrayOf(0, 600, 150, 600))
                    .setContentIntent(openApp(context))
                    .setAutoCancel(true)
                    .setTimeoutAfter(10 * 60_000L)
                    .build(),
            )
        }

        /** The fight started (or the walk carries on after it). */
        fun clearAmbush(context: Context) {
            if (!running || status.ambush == null) return
            status = status.copy(ambush = null)
            post(context)
            (context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(ALERT_ID)
        }

        private fun post(context: Context) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            runCatching { nm.notify(ONGOING_ID, notification(context, status)) }
        }

        private fun notification(context: Context, s: Status) = LiveUpdate.promote(
            NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_focus)
                .setContentTitle(if (s.ambush != null) "Ambushed!" else "Battery saver walk")
                .setContentText(
                    s.ambush?.let { "$it. Open Side Quest to fight." }
                        ?: (String.format(Locale.US, "%,d steps this walk", s.steps) + " · no monsters yet"),
                )
                // Built like the phone-free timer (which the Now Bar does take): a live clock, here
                // counting up how long you've been walking.
                .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
                .setWhen(s.startMs)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setContentIntent(openApp(context)),
            chip = if (s.ambush != null) "Ambush!" else shortSteps(s.steps),
        ).build()

        private fun shortSteps(n: Int): String =
            if (n >= 10_000) String.format(Locale.US, "%.1fk", n / 1000.0) else String.format(Locale.US, "%,d", n)

        private fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
            context,
            51,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        private fun createChannels(context: Context) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            // Live Updates can't use the quietest importance; this one stays silent by itself.
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "Battery saver walk", NotificationManager.IMPORTANCE_DEFAULT).apply { setSound(null, null); enableVibration(false) })
            nm.createNotificationChannel(NotificationChannel(ALERT_CHANNEL, "Ambushes on a walk", NotificationManager.IMPORTANCE_HIGH).apply { enableVibration(true) })
        }
    }
}
