package com.smartdialer.app.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.smartdialer.app.data.ContactSettingsEntity
import com.smartdialer.app.databinding.ActivityGroupCallBinding

/**
 * "Group call / parallel ringing" for a set of contacts (e.g. everyone in the Family group).
 *
 * IMPORTANT — real limitation, not a bug: regular third-party Android apps cannot create a
 * genuine multi-party conference bridge. Merging multiple live calls into one audio
 * conference is a carrier network feature, only exposed to the phone's built-in Phone/
 * InCallService app via Telecom's native "merge" action — and even that requires carrier
 * support (VoLTE conference calling, Wi-Fi calling conference, etc.). A third-party app has
 * no API to combine two independent PSTN calls into one audio stream.
 *
 * What this screen actually does, honestly:
 *   1. Dials the first group member normally.
 *   2. Once you're on that call, tap "Add next" to place the next member on hold and dial
 *      them — this uses the same system "Add call" action your Phone app's own conference
 *      UI uses, so if your carrier supports conference calling, the standard system in-call
 *      screen's "Merge" button will combine them exactly as it would for any manual 3-way call.
 *   3. This screen is a dialing queue/checklist to make that faster for a saved group —
 *      it is not a VoIP/parallel-ringing broadcast call.
 *
 * If you want genuine simultaneous "ring everyone at once, join in one room" calling
 * (like a conference-call service), that requires either carrier conference support
 * (as above) or a VoIP backend (e.g. Twilio Conference, WebRTC) rather than the cellular
 * network — a materially different, cloud-calling architecture from a native dialer app.
 */
class GroupCallActivity : AppCompatActivity() {

    private lateinit var binding: ActivityGroupCallBinding
    private var members: List<ContactSettingsEntity> = emptyList()
    private var currentIndex = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGroupCallBinding.inflate(layoutInflater)
        setContentView(binding.root)

        val numbers = intent.getStringArrayListExtra(EXTRA_PHONE_NUMBERS).orEmpty()
        val names = intent.getStringArrayListExtra(EXTRA_CONTACT_NAMES).orEmpty()
        members = numbers.mapIndexed { i, number ->
            ContactSettingsEntity(phoneNumber = number, contactName = names.getOrNull(i))
        }

        binding.textQueue.text = members.joinToString("\n") { it.contactName ?: it.phoneNumber }

        binding.buttonStartFirst.setOnClickListener {
            currentIndex = 0
            dialCurrent()
        }

        binding.buttonAddNext.setOnClickListener {
            if (currentIndex < members.size - 1) {
                currentIndex++
                dialCurrent()
            }
        }
    }

    private fun dialCurrent() {
        val member = members.getOrNull(currentIndex) ?: return
        binding.textStatus.text = "Dialing ${member.contactName ?: member.phoneNumber}…"
        // ACTION_CALL here places a normal call. When already on a call, the system dialer
        // will offer to hold the current call and dial this one as an "Add call" — the
        // merge into a real conference (if your carrier supports it) happens from the
        // system in-call screen, not from this app.
        startActivity(Intent(Intent.ACTION_CALL, Uri.parse("tel:${member.phoneNumber}")))
    }

    companion object {
        const val EXTRA_PHONE_NUMBERS = "extra_phone_numbers"
        const val EXTRA_CONTACT_NAMES = "extra_contact_names"
    }
}
