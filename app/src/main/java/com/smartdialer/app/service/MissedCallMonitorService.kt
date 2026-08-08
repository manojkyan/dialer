package com.smartdialer.app.service

import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.smartdialer.app.SmartDialerApp
import com.smartdialer.app.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Posts missed-call reminders. Two tiers:
 *  - Normal: a single notification for the latest unacknowledged missed call.
 *  - Critical (contact has alertOnMissedCall = true): a full-screen-style, high-priority
 *    notification that re-posts itself every REPEAT_INTERVAL_MS until the user opens the
 *    app and acknowledges it, so a call from an "always alert me" contact is hard to miss.
 */
class MissedCallMonitorService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private var repeatRunnable: Runnable? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as SmartDialerApp
        val isCritical = intent?.getBooleanExtra(EXTRA_CRITICAL, false) ?: false
        val recordId = intent?.getLongExtra(EXTRA_RECORD_ID, -1L) ?: -1L

        CoroutineScope(Dispatchers.IO).launch {
            val unacknowledged = app.database.callRecordDao().getUnacknowledgedMissedCalls()
            val latest = unacknowledged.firstOrNull()
            if (latest != null) {
                postReminder(
                    title = if (isCritical) "Missed call — needs your attention" else "Missed call",
                    body = (latest.contactName ?: latest.phoneNumber) +
                        if (unacknowledged.size > 1) " and ${unacknowledged.size - 1} other missed call(s)" else "",
                    recordId = latest.id,
                    critical = isCritical
                )
                if (isCritical) scheduleRepeat(latest.id, isCritical = true)
            }
            stopSelf(startId)
        }
        return START_NOT_STICKY
    }

    private fun scheduleRepeat(recordId: Long, isCritical: Boolean) {
        repeatRunnable?.let { handler.removeCallbacks(it) }
        val runnable = Runnable {
            CoroutineScope(Dispatchers.IO).launch {
                val app = application as SmartDialerApp
                val stillUnacknowledged = app.database.callRecordDao()
                    .getUnacknowledgedMissedCalls()
                    .any { it.id == recordId }
                if (stillUnacknowledged) {
                    postReminder(
                        title = "Missed call — still unanswered",
                        body = "You still haven't called back",
                        recordId = recordId,
                        critical = true
                    )
                    scheduleRepeat(recordId, isCritical)
                }
            }
        }
        repeatRunnable = runnable
        handler.postDelayed(runnable, REPEAT_INTERVAL_MS)
    }

    private fun postReminder(title: String, body: String, recordId: Long, critical: Boolean) {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_OPEN_MISSED_CALL_ID, recordId)
        }
        val pendingIntent = PendingIntent.getActivity(
            this, recordId.toInt(), openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val channel = if (critical) SmartDialerApp.CHANNEL_CRITICAL_MISSED_CALLS else SmartDialerApp.CHANNEL_MISSED_CALLS

        val builder = NotificationCompat.Builder(this, channel)
            .setSmallIcon(android.R.drawable.stat_notify_missed_call)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(if (critical) NotificationCompat.PRIORITY_MAX else NotificationCompat.PRIORITY_HIGH)

        if (critical) {
            // Full-screen intent asks the system to show this over the lock screen /
            // interrupt the user the way an incoming call would, for "don't let me miss this" contacts.
            builder.setFullScreenIntent(pendingIntent, true)
            builder.setCategory(NotificationCompat.CATEGORY_ALARM)
        }

        NotificationManagerCompat.from(this).notify(recordId.toInt(), builder.build())
    }

    override fun onDestroy() {
        super.onDestroy()
        repeatRunnable?.let { handler.removeCallbacks(it) }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val EXTRA_CRITICAL = "extra_critical"
        const val EXTRA_RECORD_ID = "extra_record_id"
        private const val REPEAT_INTERVAL_MS = 5 * 60 * 1000L // re-alert every 5 minutes until acknowledged
    }
}
