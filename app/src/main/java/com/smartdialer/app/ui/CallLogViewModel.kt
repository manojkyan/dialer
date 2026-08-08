package com.smartdialer.app.ui

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.smartdialer.app.data.AppDatabase
import com.smartdialer.app.data.CallRecordEntity
import kotlinx.coroutines.launch

class CallLogViewModel(private val database: AppDatabase) : ViewModel() {

    val callRecords: LiveData<List<CallRecordEntity>> = database.callRecordDao().observeAll()

    fun acknowledgeMissedCall(id: Long) {
        viewModelScope.launch { database.callRecordDao().acknowledgeMissedCall(id) }
    }

    class Factory(private val database: AppDatabase) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            CallLogViewModel(database) as T
    }
}
