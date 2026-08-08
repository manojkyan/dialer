package com.smartdialer.app.util

import android.content.Context
import android.media.AudioManager

/**
 * Temporarily mutes the ringer for a single incoming call from a contact that's
 * been marked "silenced", then restores the previous ringer mode once the call
 * state returns to idle. This avoids permanently changing the user's system-wide
 * ringer setting.
 */
object SilentModeManager {

    private var previousRingerMode: Int? = null

    fun silenceRingerForCurrentCall(context: Context) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (previousRingerMode == null) {
            previousRingerMode = audioManager.ringerMode
        }
        // Requires Notification Policy Access on API 23+ for RINGER_MODE_SILENT in some OEM configs;
        // VIBRATE is used as a safer default that doesn't require that extra permission.
        audioManager.ringerMode = AudioManager.RINGER_MODE_VIBRATE
    }

    fun restoreRingerMode(context: Context) {
        val mode = previousRingerMode ?: return
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audioManager.ringerMode = mode
        previousRingerMode = null
    }
}
