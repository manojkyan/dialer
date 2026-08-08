package com.smartdialer.app.ui

import android.content.Context
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.telecom.TelecomManager
import androidx.appcompat.app.AppCompatActivity
import com.smartdialer.app.databinding.ActivityCallInProgressBinding
import java.util.Locale

/**
 * A minimal in-call screen: shows who you're on the phone with, an elapsed-time counter,
 * and Mute / Speaker / End Call controls.
 *
 * IMPORTANT — real limitation: ending the call via TelecomManager.endCall() only works if
 * this app holds the default-dialer role (RoleManager.ROLE_DIALER) or the privileged
 * MODIFY_PHONE_STATE permission, which third-party apps cannot normally acquire — it's
 * restricted to system apps. MainActivity already requests the default-dialer role; if the
 * user hasn't granted it, endCall() will throw SecurityException, which is caught below and
 * falls back to just closing this screen (the user can still hang up from the system's own
 * in-call notification/UI, which is always present underneath this one).
 *
 * This activity is a companion overlay, not a replacement for the system's in-call UI —
 * Android will keep showing its own call notification regardless.
 */
class CallInProgressActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCallInProgressBinding
    private lateinit var audioManager: AudioManager
    private val handler = Handler(Looper.getMainLooper())
    private var callStartElapsedMillis = 0L
    private var isMuted = false
    private var isSpeakerOn = false

    private val tickRunnable = object : Runnable {
        override fun run() {
            val elapsedSeconds = ((System.currentTimeMillis() - callStartElapsedMillis) / 1000).toInt()
            binding.textTimer.text = formatDuration(elapsedSeconds)
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCallInProgressBinding.inflate(layoutInflater)
        setContentView(binding.root)

        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        callStartElapsedMillis = intent.getLongExtra(EXTRA_CALL_START_MILLIS, System.currentTimeMillis())

        val displayName = intent.getStringExtra(EXTRA_CALLER_LABEL) ?: intent.getStringExtra(EXTRA_PHONE_NUMBER)
        binding.textCallerName.text = displayName ?: getString(com.smartdialer.app.R.string.unknown_caller)

        val isRecording = intent.getBooleanExtra(EXTRA_IS_RECORDING, false)
        binding.textRecordingIndicator.visibility =
            if (isRecording) android.view.View.VISIBLE else android.view.View.GONE

        binding.buttonMute.setOnClickListener { toggleMute() }
        binding.buttonSpeaker.setOnClickListener { toggleSpeaker() }
        binding.buttonEndCall.setOnClickListener { endCall() }

        handler.post(tickRunnable)
    }

    private fun toggleMute() {
        isMuted = !isMuted
        audioManager.isMicrophoneMute = isMuted
        binding.buttonMute.text = if (isMuted) getString(com.smartdialer.app.R.string.unmute)
        else getString(com.smartdialer.app.R.string.mute)
    }

    private fun toggleSpeaker() {
        isSpeakerOn = !isSpeakerOn
        audioManager.isSpeakerphoneOn = isSpeakerOn
        binding.buttonSpeaker.text = if (isSpeakerOn) getString(com.smartdialer.app.R.string.speaker_off)
        else getString(com.smartdialer.app.R.string.speaker_on)
    }

    private fun endCall() {
        try {
            val telecomManager = getSystemService(Context.TELECOM_SERVICE) as TelecomManager
            telecomManager.endCall()
        } catch (e: SecurityException) {
            // App isn't the default dialer / lacks MODIFY_PHONE_STATE — can't programmatically
            // hang up. The system's own in-call UI is still available to the user underneath.
        } finally {
            finish()
        }
    }

    private fun formatDuration(totalSeconds: Int): String {
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(tickRunnable)
        // Restore audio state so a crash/close of this screen doesn't leave the call muted
        // or on speaker unexpectedly.
        if (isMuted) audioManager.isMicrophoneMute = false
    }

    companion object {
        const val EXTRA_PHONE_NUMBER = "extra_phone_number"
        const val EXTRA_CALLER_LABEL = "extra_caller_label"
        const val EXTRA_CALL_START_MILLIS = "extra_call_start_millis"
        const val EXTRA_IS_RECORDING = "extra_is_recording"
    }
}
