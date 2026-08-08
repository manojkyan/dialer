package com.smartdialer.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "contact_groups")
data class ContactGroupEntity(
    @PrimaryKey val id: String,
    val name: String,
    /** Hex color used for the group's chip/badge and contact list highlighting. */
    val colorHex: String,
    /** content:// or android.resource:// URI of the ringtone assigned to this group, null = system default. */
    val ringtoneUri: String? = null,
    val isBuiltIn: Boolean = false
)

object DefaultGroups {
    val FAMILY = ContactGroupEntity("family", "Family", "#E91E63", isBuiltIn = true)
    val BEST_FRIENDS = ContactGroupEntity("best_friends", "Best Friends", "#FF9800", isBuiltIn = true)
    val BUSINESS = ContactGroupEntity("business", "Business", "#3F51B5", isBuiltIn = true)
    val EMERGENCY = ContactGroupEntity("emergency", "Emergency", "#F44336", isBuiltIn = true)

    val all = listOf(FAMILY, BEST_FRIENDS, BUSINESS, EMERGENCY)
}
