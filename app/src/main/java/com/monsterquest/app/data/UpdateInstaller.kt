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
