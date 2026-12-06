package org.onmyway.project.push

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build

object NotificationChannels {
    /** Must match ANDROID_CHANNEL_ID in supabase/functions/send-push/index.ts. */
    const val DEFAULT = "omw_default"

    fun create(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val channel = NotificationChannel(DEFAULT, "Rides and messages", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Seat requests, approvals, cancellations and chat messages"
        }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }
}
