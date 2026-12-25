package com.monsterquest.app.focus

import android.os.Bundle
import androidx.core.app.NotificationCompat

/**
 * Asks Android 16+ to show an ongoing notification as a Live Update: a chip
 * in the status bar and a card on the lock screen (on Samsung One UI 8, the
 * Now Bar). Set through the notification's extras so it works without the
 * newest SDK; older Android simply ignores them and shows the notification.
 */
object LiveUpdate {
    private const val EXTRA_REQUEST_PROMOTED_ONGOING = "android.requestPromotedOngoing"
    private const val EXTRA_SHORT_CRITICAL_TEXT = "android.shortCriticalText"

    /** Promote [builder]; [chip] is the few characters shown in the status bar chip (or the timer if null). */
    fun promote(builder: NotificationCompat.Builder, chip: String? = null): NotificationCompat.Builder {
        val extras = Bundle().apply {
            putBoolean(EXTRA_REQUEST_PROMOTED_ONGOING, true)
            chip?.let { putCharSequence(EXTRA_SHORT_CRITICAL_TEXT, it) }
        }
        return builder.setOngoing(true).addExtras(extras)
    }
}
