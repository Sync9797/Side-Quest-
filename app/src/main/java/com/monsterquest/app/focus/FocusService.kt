package com.monsterquest.app.focus

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.monsterquest.app.MainActivity
import com.monsterquest.app.R
import java.text.DateFormat
import java.util.Date

/**
 * Runs during a phone-free session. The game keeps the screen on with the
 * timer showing, so locking or unlocking the phone doesn't matter:
 * - Leaving Side Quest for another app (and not coming back within
 *   [LEAVE_GRACE_MS]) fails the session.
 * - Phone calls (ringing, regular or app calls) never count as leaving: the
 *   grace period starts again once the call ends.
 * - Reaching the end time succeeds.
 * The outcome goes to [FocusStore]; the game applies rewards or penalties when opened.
 */
class FocusService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var sessionId: String? = null
    private var endMs = 0L
    /** The session's rounds and breaks (a plain timer has none). */
    private var session: com.monsterquest.core.FocusSession? = null
    /** Outside the game right now (another app in front). */
    private var away = false

    /** The screen was locked from inside the game (which then stepped aside so the lock screen shows the live timer). */
    private var lockedFromGame = false

    /** Unlocking after locking from the game: a nudge, and a little longer than usual to tap back in. */
    private val unlockReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action != Intent.ACTION_USER_PRESENT || !lockedFromGame || sessionId == null) return
            lockedFromGame = false
            if (onBreak()) return
            away = true
            handler.removeCallbacks(leaveCheck)
            callSeen = false
            handler.postDelayed(leaveCheck, UNLOCK_GRACE_MS)
            (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).notify(
                PHASE_ID,
                NotificationCompat.Builder(this@FocusService, PHASE_CHANNEL)
                    .setSmallIcon(R.drawable.ic_stat_focus)
                    .setContentTitle("Back to your session")
                    .setContentText("Tap to return to Side Quest within ${UNLOCK_GRACE_MS / 1000} seconds.")
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setContentIntent(openAppIntent(this@FocusService))
                    .setAutoCancel(true)
                    .setTimeoutAfter(UNLOCK_GRACE_MS)
                    .build(),
            )
        }
    }
    private var unlockRegistered = false

    private fun onBreak() = session?.phaseAt(System.currentTimeMillis())?.onBreak == true

    /** A call was going on during this time away; after it ends the player gets a fresh grace period. */
    private var callSeen = false

    private val leaveCheck = Runnable { checkLeft() }

    private fun checkLeft() {
        when {
            // A pomodoro break is free time.
            onBreak() -> {}
            inCall() -> {
                callSeen = true
                handler.postDelayed(leaveCheck, CALL_POLL_MS)
            }
            callSeen -> {
                callSeen = false
                handler.postDelayed(leaveCheck, LEAVE_GRACE_MS)
            }
            else -> finish(FocusStore.Outcome.FAILED, "You left Side Quest", "The phone-free session failed. Open Side Quest to see the damage.")
        }
    }

    /** Ringing, on a phone call, or on a call in another app (WhatsApp, Teams, ...). No permission needed. */
    private fun inCall(): Boolean {
        val mode = (getSystemService(Context.AUDIO_SERVICE) as AudioManager).mode
        val callModes = buildSet {
            add(AudioManager.MODE_RINGTONE)
            add(AudioManager.MODE_IN_CALL)
            add(AudioManager.MODE_IN_COMMUNICATION)
            if (Build.VERSION.SDK_INT >= 30) add(AudioManager.MODE_CALL_SCREENING)
            if (Build.VERSION.SDK_INT >= 33) {
                add(AudioManager.MODE_CALL_REDIRECT)
                add(AudioManager.MODE_COMMUNICATION_REDIRECT)
            }
        }
        return mode in callModes
    }

    private val endCheck = Runnable {
        finish(FocusStore.Outcome.SUCCESS, "Phone-free session complete!", "Open Side Quest to claim your rewards.")
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_LEFT -> {
                away = true
                if (sessionId != null && !onBreak()) {
                    handler.removeCallbacks(leaveCheck)
                    callSeen = false
                    handler.postDelayed(leaveCheck, LEAVE_GRACE_MS)
                }
                return START_NOT_STICKY
            }
            ACTION_LOCKED -> {
                if (sessionId != null) lockedFromGame = true
                return START_NOT_STICKY
            }
            ACTION_RETURNED -> {
                away = false
                lockedFromGame = false
                (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(PHASE_ID)
                handler.removeCallbacks(leaveCheck)
                callSeen = false
                return START_NOT_STICKY
            }
        }
        val id = intent?.getStringExtra(EXTRA_ID)
        val start = intent?.getLongExtra(EXTRA_START, 0L) ?: 0L
        val end = intent?.getLongExtra(EXTRA_END, 0L) ?: 0L
        if (id == null || end <= 0L) {
            stopSelf()
            return START_NOT_STICKY
        }
        sessionId = id
        endMs = end
        away = false
        val rounds = intent.getIntExtra(EXTRA_ROUNDS, 0)
        session = com.monsterquest.core.FocusSession(id, start, end, 0, rounds, intent.getIntExtra(EXTRA_WORK, 0), intent.getIntExtra(EXTRA_BREAK, 0))
        createChannels(this)
        if (!unlockRegistered) {
            ContextCompat.registerReceiver(this, unlockReceiver, android.content.IntentFilter(Intent.ACTION_USER_PRESENT), ContextCompat.RECEIVER_NOT_EXPORTED)
            unlockRegistered = true
        }

        val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        ServiceCompat.startForeground(this, ONGOING_ID, ongoingNotification(end), type)

        handler.removeCallbacksAndMessages(null)
        handler.postDelayed(endCheck, (end - System.currentTimeMillis()).coerceAtLeast(0))
        // Pomodoro: a nudge as each break starts and ends.
        val now = System.currentTimeMillis()
        session?.phaseChanges()?.filter { it.first > now }?.forEach { (at, breakStarts) ->
            handler.postDelayed({ phaseChanged(breakStarts) }, at - now)
        }
        return START_NOT_STICKY
    }

    private fun phaseChanged(breakStarts: Boolean) {
        val s = session ?: return
        if (sessionId == null) return
        val phase = s.phaseAt(System.currentTimeMillis() + 1_000)
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        // The live countdown moves on to the next stretch.
        runCatching { nm.notify(ONGOING_ID, ongoingNotification(endMs)) }
        val (title, text) = if (breakStarts) {
            handler.removeCallbacks(leaveCheck)
            "Break time: ${s.breakMin} min" to "Round ${phase.round} of ${s.rounds} done. Use your phone freely until ${DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(phase.endsMs))}."
        } else {
            // Back to focus: someone still in another app gets a minute to come back.
            if (away) handler.postDelayed(leaveCheck, BREAK_RETURN_GRACE_MS)
            "Break's over: round ${phase.round} of ${s.rounds}" to if (away) "Back to Side Quest within a minute to keep your session." else "Phone down for ${s.workMin} minutes."
        }
        nm.notify(
            PHASE_ID,
            NotificationCompat.Builder(this, PHASE_CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_focus)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setContentIntent(openAppIntent(this))
                .setAutoCancel(true)
                .setTimeoutAfter(5 * 60_000L)
                .build(),
        )
    }

    private fun finish(outcome: FocusStore.Outcome, title: String, text: String) {
        val id = sessionId ?: return
        sessionId = null
        (getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager).cancel(PHASE_ID)
        FocusStore.record(this, id, outcome)
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(
            RESULT_ID,
            NotificationCompat.Builder(this, RESULT_CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_focus)
                .setContentTitle(title)
                .setContentText(text)
                .setContentIntent(openAppIntent(this))
                .setAutoCancel(true)
                .build(),
        )
        handler.removeCallbacksAndMessages(null)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        if (unlockRegistered) runCatching { unregisterReceiver(unlockReceiver) }
        unlockRegistered = false
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    /**
     * The session as a Live Update (a status bar chip, and the Now Bar on Samsung): counting
     * down the session, or a pomodoro's current round or break.
     */
    private fun ongoingNotification(end: Long): android.app.Notification {
        val now = System.currentTimeMillis()
        val s = session
        val phase = s?.phaseAt(now)
        val until = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(end))
        val (title, text) = when {
            s == null || !s.pomodoro || phase == null -> "Phone-free session" to "Stay in Side Quest until $until."
            phase.onBreak -> "Break · round ${phase.round} of ${s.rounds} done" to "Use your phone freely. Round ${phase.round + 1} starts at ${DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(phase.endsMs))}."
            else -> "Focus · round ${phase.round} of ${s.rounds}" to "Phone down. The pomodoro ends at $until."
        }
        return LiveUpdate.promote(
            NotificationCompat.Builder(this, LIVE_CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_focus)
                .setContentTitle(title)
                .setContentText(text)
                .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
                // A live countdown to the end of this stretch.
                .setWhen(phase?.endsMs ?: end)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setContentIntent(openAppIntent(this)),
        ).build()
    }

    companion object {
        private const val EXTRA_ID = "id"
        private const val EXTRA_START = "start"
        private const val EXTRA_END = "end"
        private const val EXTRA_ROUNDS = "rounds"
        private const val EXTRA_WORK = "work"
        private const val EXTRA_BREAK = "break"
        private const val PHASE_CHANNEL = "focus_phase"
        private const val PHASE_ID = 43

        /** After a pomodoro break, time to get back into the game before the session fails. */
        const val BREAK_RETURN_GRACE_MS = 60_000L
        private const val LIVE_CHANNEL = "focus_live"
        private const val RESULT_CHANNEL = "focus_result"
        private const val ONGOING_ID = 41
        private const val RESULT_ID = 42
        private const val ACTION_LEFT = "com.monsterquest.app.focus.LEFT"
        private const val ACTION_RETURNED = "com.monsterquest.app.focus.RETURNED"
        private const val ACTION_LOCKED = "com.monsterquest.app.focus.LOCKED"

        /** After unlocking a phone locked from the game: time to tap back in. */
        const val UNLOCK_GRACE_MS = 30_000L

        /** Time allowed outside the game (an accidental tap on Home) before the session fails. */
        const val LEAVE_GRACE_MS = 15_000L

        /** How often to check whether a call has ended. */
        private const val CALL_POLL_MS = 5_000L

        /** The player switched to another app (not just turned the screen off). */
        fun appLeft(context: Context) = send(context, ACTION_LEFT)

        fun appReturned(context: Context) = send(context, ACTION_RETURNED)

        /** The screen was locked from inside the game. */
        fun screenLocked(context: Context) = send(context, ACTION_LOCKED)

        private fun send(context: Context, action: String) {
            // Only reaches a running session; plain startService is allowed while the service is in the foreground.
            runCatching { context.startService(Intent(context, FocusService::class.java).setAction(action)) }
        }

        fun start(context: Context, id: String, startMs: Long, endMs: Long, rounds: Int = 0, workMin: Int = 0, breakMin: Int = 0) {
            val intent = Intent(context, FocusService::class.java)
                .putExtra(EXTRA_ID, id)
                .putExtra(EXTRA_START, startMs)
                .putExtra(EXTRA_END, endMs)
                .putExtra(EXTRA_ROUNDS, rounds)
                .putExtra(EXTRA_WORK, workMin)
                .putExtra(EXTRA_BREAK, breakMin)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, FocusService::class.java))
        }

        private fun openAppIntent(context: Context): PendingIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        private fun createChannels(context: Context) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            // Live Updates can't use the quietest importance; this one stays silent by itself.
            nm.createNotificationChannel(NotificationChannel(LIVE_CHANNEL, "Phone-free session", NotificationManager.IMPORTANCE_DEFAULT).apply { setSound(null, null); enableVibration(false) })
            nm.deleteNotificationChannel("focus_ongoing")
            nm.createNotificationChannel(NotificationChannel(RESULT_CHANNEL, "Phone-free results", NotificationManager.IMPORTANCE_DEFAULT))
            nm.createNotificationChannel(NotificationChannel(PHASE_CHANNEL, "Pomodoro breaks", NotificationManager.IMPORTANCE_HIGH))
        }
    }
}
