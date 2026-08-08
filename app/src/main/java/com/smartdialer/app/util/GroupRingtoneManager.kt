package com.smartdialer.app.util

import android.content.Context
import android.media.Ringtone
import android.media.RingtoneManager
import android.net.Uri

/**
 * Plays a per-group ringtone for incoming calls. This supplements (does not replace)
 * the system ringer — it's triggered from PhoneStateReceiver when a call rings in from
 * a number whose ContactSettingsEntity.groupId has a non-null ringtoneUri set.
 *
 * Note: for a fully native "this call literally rings with a different sound" experience
 * on the *system* incoming-call screen, the group's ringtone should instead be written to
 * that contact's android.provider.ContactsContract.Contacts.CUSTOM_RINGTONE field so the
 * platform's own dialer/telecom stack plays it — that's the more robust approach and is
 * what `applyRingtoneToContact` below does when contact write permission is available.
 * The manual play() path here is a fallback for numbers not saved in the system contacts.
 */
object GroupRingtoneManager {

    private var activeRingtone: Ringtone? = null

    fun play(context: Context, ringtoneUriString: String) {
        stop()
        val uri = Uri.parse(ringtoneUriString)
        activeRingtone = RingtoneManager.getRingtone(context, uri)?.also { it.play() }
    }

    fun stop() {
        activeRingtone?.stop()
        activeRingtone = null
    }

    fun applyRingtoneToContact(context: Context, contactLookupUri: Uri, ringtoneUri: String) {
        val values = android.content.ContentValues().apply {
            put(android.provider.ContactsContract.Contacts.CUSTOM_RINGTONE, ringtoneUri)
        }
        context.contentResolver.update(contactLookupUri, values, null, null)
    }
}
