package com.monsterquest.app.ui

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.monsterquest.app.R
import com.monsterquest.app.focus.LiveUpdate

/**
 * Checks for the lock screen pieces: whether this phone can show live
 * notifications (status bar chips / the Now Bar), whether Side Quest is
 * allowed to, and a test one to see what Android makes of it.
 */
object LockScreenCheck {
    /** "Android 16 · One UI 8.0", as far as the phone says. */
    fun phone(): String {
        val oneUi = runCatching {
            val v = Build.VERSION::class.java.getField("SEM_PLATFORM_INT").getInt(null) - 90_000
            if (v > 0) "One UI ${v / 10_000}.${(v / 100) % 100}" else null
        }.getOrNull() ?: runCatching {
            val p = Class.forName("android.os.SystemProperties").getMethod("get", String::class.java).invoke(null, "ro.build.version.oneui") as String
            p.toIntOrNull()?.let { "One UI ${it / 10_000}.${(it / 100) % 100}" }
        }.getOrNull()
        return listOfNotNull("Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})", oneUi).joinToString(" · ")
    }

    /** True / false when Android has live notifications (16+), null when it doesn't. */
    fun liveAllowed(context: Context): Boolean? = runCatching {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.javaClass.getMethod("canPostPromotedNotifications").invoke(nm) as Boolean
    }.getOrNull()

    /** Opens Side Quest's live notification setting (Android 16), or its notification settings. */
    fun openSettings(context: Context) {
        val promo = Intent("android.settings.APP_NOTIFICATION_PROMOTION_SETTINGS").putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        val plain = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        runCatching { context.startActivity(promo.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            .recoverCatching { context.startActivity(plain.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
    }

    /** Posts a one-minute test live notification and says whether Android will promote it. */
    fun test(context: Context): String {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return "Notifications are off for Side Quest, so nothing can show. Turn them on first."
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(TEST_CHANNEL, "Live notification test", NotificationManager.IMPORTANCE_DEFAULT).apply { setSound(null, null); enableVibration(false) })
        val n = LiveUpdate.promote(
            NotificationCompat.Builder(context, TEST_CHANNEL)
                .setSmallIcon(R.drawable.ic_stat_focus)
                .setContentTitle("Side Quest test")
                .setContentText("If this shows as a chip or in the Now Bar, live notifications work.")
                .setWhen(System.currentTimeMillis() + 60_000)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setTimeoutAfter(60_000)
                .setSilent(true),
            chip = "Test",
        ).build()
        nm.notify(TEST_ID, n)
        val promotable = runCatching { n.javaClass.getMethod("hasPromotableCharacteristics").invoke(n) as Boolean }.getOrNull()
        return when {
            promotable == null -> "Sent a normal notification. This Android version has no live notifications (they need Android 16), so the Now Bar won't take it."
            !promotable -> "Sent, but Android says it doesn't qualify as a live notification."
            liveAllowed(context) == false -> "Sent, but live notifications are turned off for Side Quest. Tap the button below to allow them."
            else -> "Sent, and Android accepted it as a live notification. If it isn't in the Now Bar or the status bar, the phone is choosing not to show other apps there."
        }
    }

    private const val TEST_CHANNEL = "live_test"
    private const val TEST_ID = 61
}

@Composable
fun LockScreenStatus() {
    val context = LocalContext.current
    var result by remember { mutableStateOf<String?>(null) }
    GameCard {
        Text("Lock screen and Now Bar", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        val small = Modifier.padding(top = 4.dp)
        Text(LockScreenCheck.phone(), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = small)
        val allowed = LockScreenCheck.liveAllowed(context)
        Text(
            when (allowed) {
                true -> "Live notifications: allowed for Side Quest."
                false -> "Live notifications: turned off for Side Quest."
                null -> "Live notifications: this Android version doesn't have them (they need Android 16)."
            },
            fontSize = 13.sp,
            color = if (allowed == true) HpGreen else MaterialTheme.colorScheme.onSurface,
            modifier = small.testTag("live_status"),
        )
        Column(Modifier.fillMaxWidth().padding(top = 6.dp)) {
            SmallButton("Send a test live notification", { result = LockScreenCheck.test(context) }, Modifier.fillMaxWidth().testTag("live_test"))
            SmallButton("Live notification settings", { LockScreenCheck.openSettings(context) }, Modifier.fillMaxWidth().padding(top = 4.dp), outlined = true)
        }
        result?.let { Text(it, fontSize = 12.sp, modifier = small.testTag("live_result")) }
    }
}
