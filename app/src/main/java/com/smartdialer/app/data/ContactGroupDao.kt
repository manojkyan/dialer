package com.smartdialer.app.data

import androidx.lifecycle.LiveData
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface ContactGroupDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(group: ContactGroupEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(groups: List<ContactGroupEntity>)

    @Query("SELECT * FROM contact_groups ORDER BY isBuiltIn DESC, name ASC")
    fun observeAll(): LiveData<List<ContactGroupEntity>>

    @Query("SELECT * FROM contact_groups WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ContactGroupEntity?

    @Query("DELETE FROM contact_groups WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustomGroup(id: String)

    @Query("""
        SELECT * FROM contact_settings WHERE groupId = :groupId
    """)
    suspend fun getMembers(groupId: String): List<ContactSettingsEntity>
}
