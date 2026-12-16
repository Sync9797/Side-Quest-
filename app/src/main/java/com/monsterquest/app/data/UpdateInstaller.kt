package com.monsterquest.app.data

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.Settings
import android.widget.Toast
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Installs a newer build from inside the game: the APK streams straight from
 * GitHub into Android's installer, so no file is ever saved on the phone.
 * Android then asks to confirm (from the second update on, Android 12+ may
 * install it without asking); [UpdateReceiver] hears how it went.
 */
object UpdateInstaller {
    /** What older versions may have left in the app's Downloads folder. */
    private val OLD_FILES = listOf("SideQuest.apk", "SideQuest-update.apk")

    /** Whether Android lets this app open the installer ("Install unknown apps"). */
    fun canInstall(context: Context): Boolean = context.packageManager.canRequestPackageInstalls()

    /** The screen to allow installing updates from this app. */
    fun allowInstallIntent(context: Context): Intent =
        Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + context.packageName))

    /**
     * Downloads [apkUrl] straight into an installer session, reporting
     * progress 0-100. Null once it's handed to Android, else why it couldn't be.
     * Runs on the caller's thread: call it off the main thread.
     */
    fun install(context: Context, apkUrl: String, userAgent: String, progress: (Int) -> Unit): String? {
        val app = context.applicationContext
        cleanUp(app, sessions = true)
        clearLastError(app)
        val installer = app.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(app.packageName)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        val id = installer.createSession(params)
        return try {
            installer.openSession(id).use { session ->
                val conn = URL(apkUrl).openConnection() as HttpURLConnection
                try {
                    conn.connectTimeout = 20_000
                    // Only a stall times out, never the whole download.
                    conn.readTimeout = 30_000
                    conn.instanceFollowRedirects = true
                    conn.setRequestProperty("User-Agent", userAgent)
                    if (conn.responseCode !in 200..299) throw IOException("GitHub said ${conn.responseCode}")
                    val total = conn.contentLengthLong
                    session.openWrite("base.apk", 0, total).use { out ->
                        conn.inputStream.use { input ->
                            val buffer = ByteArray(64 * 1024)
                            var done = 0L
                            var shown = -1
                            while (true) {
                                val n = input.read(buffer)
                                if (n < 0) break
                                out.write(buffer, 0, n)
                                done += n
                                if (total > 0) (done * 100 / total).toInt().let { if (it != shown) { shown = it; progress(it) } }
                            }
                        }
                        session.fsync(out)
                    }
                } finally {
                    conn.disconnect()
                }
                val done = PendingIntent.getBroadcast(
                    app, id, Intent(app, UpdateReceiver::class.java),
                    PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
                markStarted(app)
                session.commit(done.intentSender)
            }
            null
        } catch (e: Exception) {
            runCatching { installer.abandonSession(id) }
            if (e is IOException) "The download didn't finish. Check your connection and try again."
            else "Android couldn't start the update (${e.message ?: e.javaClass.simpleName})."
        }
    }

    /**
     * Clears what earlier updates left: APKs saved in the app's Downloads
     * folder and, with [sessions] (only right before a new download), any
     * install this app started that was never handed to Android.
     *
     * An install already handed over (committed) is never dropped: Android
     * closes the game while it replaces it, and if the game opens again before
     * it's done, dropping it here would cancel the update. That's what made
     * Update go blank and the prompt come back.
     */
    fun cleanUp(context: Context, sessions: Boolean = false) {
        runCatching {
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            OLD_FILES.forEach { File(dir, it).delete() }
        }
        if (!sessions) return
        runCatching {
            val installer = context.packageManager.packageInstaller
            installer.mySessions.forEach { info ->
                val committed = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && info.isCommitted
                if (!committed) runCatching { installer.abandonSession(info.sessionId) }
            }
        }
    }

    private const val PREFS = "update_installer"

    /** Why the last in-game update didn't install, if it didn't (shown next time the update is offered). */
    fun lastError(context: Context): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("error", null)

    fun clearLastError(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove("error").apply()
    }

    /** Notes that an in-game update was just handed to Android, so the game reopens once it's in. */
    private fun markStarted(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putLong("started", System.currentTimeMillis()).apply()
    }

    /** Whether the game updated itself in the last 15 minutes (then clears the mark). */
    internal fun takeStarted(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val at = prefs.getLong("started", 0L)
        prefs.edit().remove("started").apply()
        return at > 0 && System.currentTimeMillis() - at < 15 * 60_000L
    }

    const val REOPEN_NOTIFICATION = 4711

    internal fun saveError(context: Context, why: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("error", why).apply()
    }
}

/** Hears how an update went: asks you to confirm when Android wants that, says why if it failed. */
class UpdateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val confirm = (if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                    else intent.getParcelableExtra(Intent.EXTRA_INTENT)) ?: return
                runCatching { context.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }
            PackageInstaller.STATUS_SUCCESS -> Unit // The game restarts as the new version.
            PackageInstaller.STATUS_FAILURE_ABORTED -> Unit // You said no; tap Update to try again.
            else -> {
                val why = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: "error $status"
                // Kept, so the update prompt can say why next time (the game may not be on screen now).
                UpdateInstaller.saveError(context, why)
                Toast.makeText(context, "The update didn't install: $why", Toast.LENGTH_LONG).show()
            }
        }
    }
}

/**
 * The game was just replaced by an update it installed itself. Android closes
 * the old game and leaves a blank screen, so this opens the new one. Where
 * Android doesn't let an app open itself from the background, a notification
 * says it's updated, and tapping it opens the game.
 */
class UpdatedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        // Started from the game's own Update button: also try to open it. Any update (Obtainium, a
        // downloaded file) still gets the notification, so the game is one tap away.
        val fromGame = UpdateInstaller.takeStarted(context)
        val open = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK) ?: return
        val version = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: ""
        runCatching {
            val nm = context.getSystemService(android.app.NotificationManager::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                nm.createNotificationChannel(android.app.NotificationChannel("game_updated", "Game updated", android.app.NotificationManager.IMPORTANCE_HIGH))
            }
            val tap = PendingIntent.getActivity(context, 0, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val n = androidx.core.app.NotificationCompat.Builder(context, "game_updated")
                .setSmallIcon(com.monsterquest.app.R.drawable.ic_stat_focus)
                .setContentTitle("Side Quest updated" + if (version.isNotEmpty()) " to $version" else "")
                .setContentText("Tap to open the game.")
                .setContentIntent(tap)
                .setAutoCancel(true)
                .setPriority(androidx.core.app.NotificationCompat.PRIORITY_HIGH)
                .build()
            nm.notify(UpdateInstaller.REOPEN_NOTIFICATION, n)
        }
        // Try to open it straight away (the notification is cleared once the game starts).
        if (fromGame) runCatching { context.startActivity(open) }
    }
}
