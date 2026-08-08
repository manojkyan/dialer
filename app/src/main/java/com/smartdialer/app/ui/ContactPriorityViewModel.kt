package com.smartdialer.app.ui

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.smartdialer.app.data.AppDatabase
import com.smartdialer.app.data.CallPriority
import com.smartdialer.app.data.ContactGroupEntity
import com.smartdialer.app.data.ContactSettingsEntity
import kotlinx.coroutines.launch

class ContactPriorityViewModel(private val database: AppDatabase) : ViewModel() {

    val contactSettings: LiveData<List<ContactSettingsEntity>> = database.contactSettingsDao().observeAll()
    val groups: LiveData<List<ContactGroupEntity>> = database.contactGroupDao().observeAll()

    fun setPriority(phoneNumber: String, priority: CallPriority) = viewModelScope.launch {
        val existing = database.contactSettingsDao().getForNumber(phoneNumber)
        database.contactSettingsDao().upsert(
            (existing ?: ContactSettingsEntity(phoneNumber = phoneNumber)).copy(priority = priority)
        )
    }

    fun setSilenced(phoneNumber: String, silenced: Boolean) = viewModelScope.launch {
        val existing = database.contactSettingsDao().getForNumber(phoneNumber)
        database.contactSettingsDao().upsert(
            (existing ?: ContactSettingsEntity(phoneNumber = phoneNumber)).copy(isSilenced = silenced)
        )
    }

    fun setGroup(phoneNumber: String, groupId: String?) = viewModelScope.launch {
        val existing = database.contactSettingsDao().getForNumber(phoneNumber)
        database.contactSettingsDao().upsert(
            (existing ?: ContactSettingsEntity(phoneNumber = phoneNumber)).copy(groupId = groupId)
        )
    }

    fun setAlertOnMissedCall(phoneNumber: String, alert: Boolean) = viewModelScope.launch {
        val existing = database.contactSettingsDao().getForNumber(phoneNumber)
        database.contactSettingsDao().upsert(
            (existing ?: ContactSettingsEntity(phoneNumber = phoneNumber)).copy(alertOnMissedCall = alert)
        )
    }

    fun upsertContact(phoneNumber: String, name: String?, priority: CallPriority) = viewModelScope.launch {
        val existing = database.contactSettingsDao().getForNumber(phoneNumber)
        database.contactSettingsDao().upsert(
            (existing ?: ContactSettingsEntity(phoneNumber = phoneNumber)).copy(
                contactName = name ?: existing?.contactName,
                priority = priority
            )
        )
    }

    fun addCustomGroup(name: String, colorHex: String) = viewModelScope.launch {
        val id = "custom_" + System.currentTimeMillis()
        database.contactGroupDao().upsert(
            ContactGroupEntity(id = id, name = name, colorHex = colorHex, isBuiltIn = false)
        )
    }

    fun setGroupRingtone(groupId: String, ringtoneUri: String?) = viewModelScope.launch {
        val group = database.contactGroupDao().getById(groupId) ?: return@launch
        database.contactGroupDao().upsert(group.copy(ringtoneUri = ringtoneUri))
    }

    fun deleteCustomGroup(groupId: String) = viewModelScope.launch {
        database.contactGroupDao().deleteCustomGroup(groupId)
    }

    class Factory(private val database: AppDatabase) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            ContactPriorityViewModel(database) as T
    }
}
