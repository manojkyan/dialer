package com.smartdialer.app.data

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update

@Dao
interface CallRecordDao {

    @Insert
    suspend fun insert(record: CallRecordEntity): Long

    @Update
    suspend fun update(record: CallRecordEntity)

    @Query("SELECT * FROM call_records ORDER BY timestampMillis DESC")
    fun observeAll(): LiveData<List<CallRecordEntity>>

    @Query("SELECT * FROM call_records WHERE direction = 'MISSED' AND reminderAcknowledged = 0 ORDER BY timestampMillis DESC")
    suspend fun getUnacknowledgedMissedCalls(): List<CallRecordEntity>

    @Query("UPDATE call_records SET reminderAcknowledged = 1 WHERE id = :id")
    suspend fun acknowledgeMissedCall(id: Long)

    // --- Analytics dashboard queries ---

    @Query("SELECT COUNT(*) FROM call_records WHERE direction = 'INCOMING' AND timestampMillis >= :sinceMillis")
    suspend fun countIncoming(sinceMillis: Long): Int

    @Query("SELECT COUNT(*) FROM call_records WHERE direction = 'OUTGOING' AND timestampMillis >= :sinceMillis")
    suspend fun countOutgoing(sinceMillis: Long): Int

    @Query("SELECT COUNT(*) FROM call_records WHERE direction = 'MISSED' AND timestampMillis >= :sinceMillis")
    suspend fun countMissed(sinceMillis: Long): Int

    @Query("SELECT AVG(durationSeconds) FROM call_records WHERE direction != 'MISSED' AND timestampMillis >= :sinceMillis")
    suspend fun averageDurationSeconds(sinceMillis: Long): Float?

    @Query("""
        SELECT phoneNumber, contactName, COUNT(*) as callCount
        FROM call_records
        WHERE timestampMillis >= :sinceMillis
        GROUP BY phoneNumber
        ORDER BY callCount DESC
        LIMIT :limit
    """)
    suspend fun getTopCallers(sinceMillis: Long, limit: Int = 5): List<TopCaller>
}

data class TopCaller(
    val phoneNumber: String,
    val contactName: String?,
    val callCount: Int
)
