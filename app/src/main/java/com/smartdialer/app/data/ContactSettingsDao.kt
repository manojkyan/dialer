package com.smartdialer.app.data

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface ContactSettingsDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: ContactSettingsEntity)

    @Query("SELECT * FROM contact_settings ORDER BY priority ASC")
    fun observeAll(): LiveData<List<ContactSettingsEntity>>

    @Query("SELECT * FROM contact_settings WHERE phoneNumber = :phoneNumber LIMIT 1")
    suspend fun getForNumber(phoneNumber: String): ContactSettingsEntity?

    @Query("SELECT * FROM contact_settings WHERE groupId = :groupId")
    fun observeGroupMembers(groupId: String): LiveData<List<ContactSettingsEntity>>

    @Query("SELECT isSilenced FROM contact_settings WHERE phoneNumber = :phoneNumber LIMIT 1")
    suspend fun isSilenced(phoneNumber: String): Boolean?

    @Query("SELECT priority FROM contact_settings WHERE phoneNumber = :phoneNumber LIMIT 1")
    suspend fun getPriority(phoneNumber: String): CallPriority?
}
