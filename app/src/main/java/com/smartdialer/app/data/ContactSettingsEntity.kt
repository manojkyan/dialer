package com.smartdialer.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class CallPriority { VIP, NORMAL, LOW }

@Entity(tableName = "contact_settings")
data class ContactSettingsEntity(
    @PrimaryKey val phoneNumber: String,
    val contactName: String? = null,
    val priority: CallPriority = CallPriority.NORMAL,
    val isSilenced: Boolean = false,
    val autoRecord: Boolean = true,
    /** Foreign key to ContactGroupEntity.id; null = ungrouped. */
    val groupId: String? = null,
    /** When true, a missed call from this contact triggers an escalating reminder
     *  (repeating/urgent notification) instead of the normal single reminder. */
    val alertOnMissedCall: Boolean = false,
    /** When true, the caller's name is read aloud loudly when they call, unless isSilenced. */
    val announceCallerName: Boolean = true
)
