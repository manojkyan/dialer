package com.smartdialer.app.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.os.Bundle
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * "Louder name reader" — speaks the caller's name (or number, if unsaved) aloud when
 * the phone rings, at a boosted STREAM_RING volume so it's audible over ambient noise.
 * Deliberately skipped for any contact with isSilenced = true (that's the whole point
 * of marking someone silent).
 */
object CallerAnnouncerManager {

    private var tts: TextToSpeech? = null
    private var ready = false

    fun init(context: Context) {
        if (tts != null) return
        tts = TextToSpeech(context.applicationContext) { status ->
            ready = status == TextToSpeech.SUCCESS
            tts?.language = Locale.getDefault()
        }
    }

    /**
     * @param boostVolume when true, temporarily raises STREAM_RING to max for the
     * announcement, then restores the prior level. Intended for VIP / alertOnMissedCall
     * contacts where the user wants to be sure they notice the call.
     */
    fun announce(context: Context, callerLabel: String, boostVolume: Boolean = false) {
        if (!ready) return
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        var previousVolume: Int? = null

        if (boostVolume) {
            previousVolume = audioManager.getStreamVolume(AudioManager.STREAM_RING)
            val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_RING)
            audioManager.setStreamVolume(AudioManager.STREAM_RING, max, 0)
        }

        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()
        tts?.setAudioAttributes(attributes)
        tts?.speak("Call from $callerLabel", TextToSpeech.QUEUE_FLUSH, Bundle.EMPTY, "caller_announce")

        previousVolume?.let { level ->
            // Restore shortly after; a full implementation would hook an UtteranceProgressListener
            // instead of a fixed delay, but this keeps the util dependency-free.
            android.os.Handler(context.mainLooper).postDelayed({
                audioManager.setStreamVolume(AudioManager.STREAM_RING, level, 0)
            }, 4000)
        }
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        ready = false
    }
}
