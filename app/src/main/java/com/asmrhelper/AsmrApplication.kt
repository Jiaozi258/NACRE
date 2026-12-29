package com.asmrhelper

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.media.AudioAttributes
import android.net.Uri
import com.asmrhelper.util.Constants
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class AsmrApplication : Application(), coil.ImageLoaderFactory {
    override fun newImageLoader(): coil.ImageLoader {
        val budget = minOf(Runtime.getRuntime().maxMemory() / 8, 16L * 1024 * 1024)
        return coil.ImageLoader.Builder(this)
            .memoryCache { coil.memory.MemoryCache.Builder(this).maxSizeBytes(budget.toInt()).build() }
            .build()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            com.asmrhelper.ui.theme.clearReliefCache()
        }
    }

    override fun onCreate() {
        super.onCreate()
        com.asmrhelper.ui.theme.Appearance.initialize(this)
        CrashHandler.setup(this)
        ensureNotificationChannel()
    }

    /**
     * Create the playback notification channel at app startup.
     * Doing this here (not in the Service) avoids a race condition on
     * Chinese ROMs (MIUI, ColorOS, etc.) where the channel isn't fully
     * registered by the time startForeground() is called.
     *
     * IMPORTANCE_HIGH is needed on some Chinese ROMs — DEFAULT-level
     * foreground-service notifications are silently collapsed/hidden
     * in the notification drawer.
     */
    private fun ensureNotificationChannel() {
        val nm = getSystemService(NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val targetImportance = NotificationManager.IMPORTANCE_HIGH

        // Build the desired channel config
        val desired = NotificationChannel(
            Constants.NOTIFICATION_CHANNEL_ID,
            getString(R.string.notif_channel_name),
            targetImportance
        ).apply {
            description = getString(R.string.notif_channel_description)
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
        }

        // Never remove and recreate the user's channel on startup. Its visibility,
        // importance and vibration may have been explicitly changed in Settings.
        nm.createNotificationChannel(desired)
    }
}
