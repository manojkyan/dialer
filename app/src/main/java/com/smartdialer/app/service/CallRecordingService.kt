package com.smartdialer.app.service

import android.app.Service
import android.content.Intent
import android.media.MediaRecorder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.smartdialer.app.SmartDialerApp
import com.smartdialer.app.data.CallDirection
import com.smartdialer.app.data.CallRecordEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * IMPORTANT (see README "Legal considerations"): call-recording consent laws vary
 * by jurisdiction. This service always shows a persistent, dismiss-proof notification
 * while recording is active so the user (and, on speaker, the other party) can see it
 * is happening. Do not remove NOTIFICATION_ID / ongoing flag below — that's what makes
 * the recording state visible rather than silent.
 */
class CallRecordingService : Service() {

    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var currentNumber: String? = null
    private var startTimeMillis = 0L

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startRecording(intent.getStringExtra(EXTRA_PHONE_NUMBER))
            ACTION_STOP -> stopRecordingAndSave()
        }
        return START_NOT_STICKY
    }

    private fun startRecording(number: String?) {
        currentNumber = number
        startTimeMillis = System.currentTimeMillis()

        val dir = File(getExternalFilesDir(null), "call_recordings").apply { mkdirs() }
        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        outputFile = File(dir, "call_${number ?: "unknown"}_$timestamp.m4a")

        recorder = MediaRecorder().apply {
            setAudioSource(MediaRecorder.AudioSource.VOICE_CALL)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setOutputFile(outputFile!!.absolutePath)
            try {
                prepare()
                start()
            } catch (e: Exception) {
                // VOICE_CALL source is restricted/unavailable on many OEMs & Android 10+;
                // fall back gracefully rather than crash the call.
                stopSelf()
                return
            }
        }

        startForeground(NOTIFICATION_ID, buildRecordingNotification(number))
    }

    private fun stopRecordingAndSave() {
        val number = currentNumber ?: "unknown"
        val duration = ((System.currentTimeMillis() - startTimeMillis) / 1000).toInt()

        try {
            recorder?.stop()
            recorder?.release()
        } catch (_: Exception) {
            // Recorder may not have started successfully; nothing to persist.
        }
        recorder = null

        val app = application as SmartDialerApp
        CoroutineScope(Dispatchers.IO).launch {
            val contact = app.database.contactSettingsDao().getForNumber(number)
            app.database.callRecordDao().insert(
                CallRecordEntity(
                    phoneNumber = number,
                    contactName = contact?.contactName,
                    direction = CallDirection.INCOMING, // caller/receiver direction is set by PhoneStateReceiver in a full impl
                    timestampMillis = startTimeMillis,
                    durationSeconds = duration,
                    recordingFilePath = outputFile?.absolutePath
                )
            )
        }

        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun buildRecordingNotification(number: String?) =
        NotificationCompat.Builder(this, SmartDialerApp.CHANNEL_RECORDING)
            .setContentTitle("Recording call")
            .setContentText(number?.let { "Recording call with $it" } ?: "Recording active call")
            .setSmallIcon(android.R.drawable.presence_audio_online)
            .setOngoing(true) // user cannot swipe it away while recording is active
            .setOnlyAlertOnce(true)
            .build()

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "com.smartdialer.app.action.START_RECORDING"
        const val ACTION_STOP = "com.smartdialer.app.action.STOP_RECORDING"
        const val EXTRA_PHONE_NUMBER = "extra_phone_number"
        private const val NOTIFICATION_ID = 1001
    }
}
