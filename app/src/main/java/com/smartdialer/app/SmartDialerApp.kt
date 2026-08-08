package com.smartdialer.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.media.AudioAttributes
import android.os.Build
import com.smartdialer.app.data.AppDatabase
import com.smartdialer.app.util.CallerAnnouncerManager

class SmartDialerApp : Application() {

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        CallerAnnouncerManager.init(this)
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)

            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_MISSED_CALLS,
                    "Missed call reminders",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply { description = "Reminds you about calls you haven't returned yet" }
            )

            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_CRITICAL_MISSED_CALLS,
                    "Critical missed call alerts",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Repeating, hard-to-miss alerts for contacts you've marked as always-alert"
                    enableVibration(true)
                    setSound(
                        android.provider.Settings.System.DEFAULT_RINGTONE_URI,
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                }
            )

            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_RECORDING,
                    "Call recording status",
                    NotificationManager.IMPORTANCE_LOW
                ).apply { description = "Shows when a call is being recorded" }
            )
        }
    }

    companion object {
        const val CHANNEL_MISSED_CALLS = "missed_calls"
        const val CHANNEL_CRITICAL_MISSED_CALLS = "critical_missed_calls"
        const val CHANNEL_RECORDING = "call_recording"
    }
}
