package com.monsterquest.app

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import java.util.Locale

/**
 * Hands off to the phone's map app for walking directions. Google Maps gets a
 * walking route straight away; any other map app opens on the spot.
 */
object Navigation {
    private const val GOOGLE_MAPS = "com.google.android.apps.maps"

    fun walkTo(context: Context, lat: Double, lon: Double, label: String) {
        val point = String.format(Locale.US, "%.6f,%.6f", lat, lon)
        val google = Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=$point&mode=w"))
            .setPackage(GOOGLE_MAPS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val geo = Intent(Intent.ACTION_VIEW, Uri.parse("geo:$point?q=$point(${Uri.encode(label)})"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$point&travelmode=walking"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        for (intent in listOf(google, geo, web)) {
            try {
                context.startActivity(intent)
                return
            } catch (e: ActivityNotFoundException) {
                // Try the next option.
            }
        }
        Toast.makeText(context, "No map app found for directions.", Toast.LENGTH_SHORT).show()
    }

    /**
     * Lets you pick the map app: every app on the phone that opens a map spot
     * (Waze, Organic Maps, ...), with Google Maps offered straight into walking
     * directions. Falls back to [walkTo] when nothing can open a spot.
     */
    fun chooseApp(context: Context, lat: Double, lon: Double, label: String) {
        val point = String.format(Locale.US, "%.6f,%.6f", lat, lon)
        val geo = Intent(Intent.ACTION_VIEW, Uri.parse("geo:$point?q=$point(${Uri.encode(label)})"))
        val pm = context.packageManager
        val handlers = runCatching { pm.queryIntentActivities(geo, 0) }.getOrDefault(emptyList())
        if (handlers.isEmpty()) return walkTo(context, lat, lon, label)
        val chooser = Intent.createChooser(geo, "Get directions with")
        val google = handlers.filter { it.activityInfo.packageName == GOOGLE_MAPS }
        if (google.isNotEmpty()) {
            // Google Maps opens straight into walking directions instead of just showing the spot.
            val walking = Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=$point&mode=w")).setPackage(GOOGLE_MAPS)
            chooser.putExtra(Intent.EXTRA_INITIAL_INTENTS, arrayOf(walking))
            chooser.putExtra(
                Intent.EXTRA_EXCLUDE_COMPONENTS,
                google.map { android.content.ComponentName(it.activityInfo.packageName, it.activityInfo.name) }.toTypedArray(),
            )
        }
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(chooser)
        } catch (e: ActivityNotFoundException) {
            walkTo(context, lat, lon, label)
        }
    }
}
