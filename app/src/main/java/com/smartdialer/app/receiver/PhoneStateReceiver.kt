package com.smartdialer.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.smartdialer.app.SmartDialerApp
import com.smartdialer.app.data.CallDirection
import com.smartdialer.app.data.CallRecordEntity
import com.smartdialer.app.data.ContactSettingsEntity
import com.smartdialer.app.service.CallRecordingService
import com.smartdialer.app.service.MissedCallMonitorService
import com.smartdialer.app.util.CallerAnnouncerManager
import com.smartdialer.app.util.GroupRingtoneManager
import com.smartdialer.app.util.SilentModeManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Watches call state transitions (IDLE -> RINGING -> OFFHOOK -> IDLE) to:
 *  - apply per-contact silent mode before the phone rings
 *  - play a group ringtone and/or announce the caller's name aloud (unless silenced)
 *  - kick off call recording once the call connects (if enabled for that contact)
 *  - detect missed calls (RINGING -> IDLE with no OFFHOOK in between) and, for contacts
 *    flagged alertOnMissedCall, trigger the escalating reminder path
 */
class PhoneStateReceiver : BroadcastReceiver() {

    private var lastState = TelephonyManager.EXTRA_STATE_IDLE
    private var wasRinging = false
    private var callStartTime = 0L
    private var currentNumber: String? = null

    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext as SmartDialerApp
        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return
        val incomingNumber = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER)

        when (state) {
            TelephonyManager.EXTRA_STATE_RINGING -> {
                wasRinging = true
                currentNumber = incomingNumber
                incomingNumber?.let { number -> handleRinging(context, app, number) }
            }

            TelephonyManager.EXTRA_STATE_OFFHOOK -> {
                callStartTime = System.currentTimeMillis()
                GroupRingtoneManager.stop()
                currentNumber?.let { number ->
                    maybeStartRecording(context, app, number)
                    launchInCallScreen(context, app, number)
                }
            }

            TelephonyManager.EXTRA_STATE_IDLE -> {
                val number = currentNumber
                GroupRingtoneManager.stop()

                if (wasRinging && callStartTime == 0L && number != null) {
                    // Rang, never went off-hook -> missed call
                    recordMissedCall(context, app, number)
                } else if (number != null && callStartTime > 0) {
                    context.startService(Intent(context, CallRecordingService::class.java).apply {
                        action = CallRecordingService.ACTION_STOP
                    })
                }

                wasRinging = false
                callStartTime = 0L
                currentNumber = null
            }
        }

        if (intent.action == "android.intent.action.NEW_OUTGOING_CALL") {
            currentNumber = intent.getStringExtra(Intent.EXTRA_PHONE_NUMBER)
        }

        lastState = state
    }

    private fun handleRinging(context: Context, app: SmartDialerApp, number: String) {
        CallerAnnouncerManager.init(context)
        CoroutineScope(Dispatchers.IO).launch {
            val settings = app.database.contactSettingsDao().getForNumber(number)

            if (settings?.isSilenced == true) {
                SilentModeManager.silenceRingerForCurrentCall(context)
                return@launch // no ringtone, no announcement for a silenced contact
            }

            // Group ringtone
            settings?.groupId?.let { groupId ->
                app.database.contactGroupDao().getById(groupId)?.ringtoneUri?.let { uri ->
                    GroupRingtoneManager.play(context, uri)
                }
            }

            // Loud caller-name announcement — boosted volume for contacts flagged
            // as needing a can't-miss-this alert (mirrors the missed-call escalation flag).
            if (settings?.announceCallerName != false) {
                val label = settings?.contactName ?: number
                CallerAnnouncerManager.announce(context, label, boostVolume = settings?.alertOnMissedCall == true)
            }
        }
    }

    private fun launchInCallScreen(context: Context, app: SmartDialerApp, number: String) {
        CoroutineScope(Dispatchers.IO).launch {
            val settings = app.database.contactSettingsDao().getForNumber(number)
            val intent = Intent(context, com.smartdialer.app.ui.CallInProgressActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                putExtra(com.smartdialer.app.ui.CallInProgressActivity.EXTRA_PHONE_NUMBER, number)
                putExtra(com.smartdialer.app.ui.CallInProgressActivity.EXTRA_CALLER_LABEL, settings?.contactName)
                putExtra(com.smartdialer.app.ui.CallInProgressActivity.EXTRA_CALL_START_MILLIS, callStartTime)
                putExtra(
                    com.smartdialer.app.ui.CallInProgressActivity.EXTRA_IS_RECORDING,
                    settings?.autoRecord ?: true
                )
            }
            context.startActivity(intent)
        }
    }

    private fun maybeStartRecording(context: Context, app: SmartDialerApp, number: String) {
        CoroutineScope(Dispatchers.IO).launch {
            val settings = app.database.contactSettingsDao().getForNumber(number)
            val shouldRecord = settings?.autoRecord ?: true // default: record all calls
            if (shouldRecord) {
                val serviceIntent = Intent(context, CallRecordingService::class.java).apply {
                    action = CallRecordingService.ACTION_START
                    putExtra(CallRecordingService.EXTRA_PHONE_NUMBER, number)
                }
                ContextCompat.startForegroundService(context, serviceIntent)
            }
        }
    }

    private fun recordMissedCall(context: Context, app: SmartDialerApp, number: String) {
        CoroutineScope(Dispatchers.IO).launch {
            val settings: ContactSettingsEntity? = app.database.contactSettingsDao().getForNumber(number)
            val recordId = app.database.callRecordDao().insert(
                CallRecordEntity(
                    phoneNumber = number,
                    contactName = settings?.contactName,
                    direction = CallDirection.MISSED,
                    timestampMillis = System.currentTimeMillis(),
                    durationSeconds = 0,
                    wasSilenced = settings?.isSilenced == true
                )
            )
            context.startService(Intent(context, MissedCallMonitorService::class.java).apply {
                putExtra(MissedCallMonitorService.EXTRA_CRITICAL, settings?.alertOnMissedCall == true)
                putExtra(MissedCallMonitorService.EXTRA_RECORD_ID, recordId)
            })
        }
    }
}
