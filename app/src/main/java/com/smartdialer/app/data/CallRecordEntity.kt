package com.smartdialer.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class CallDirection { INCOMING, OUTGOING, MISSED }

@Entity(tableName = "call_records")
data class CallRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val phoneNumber: String,
    val contactName: String?,
    val direction: CallDirection,
    val timestampMillis: Long,
    val durationSeconds: Int,
    val recordingFilePath: String? = null,
    val wasSilenced: Boolean = false,
    val reminderAcknowledged: Boolean = false
)
