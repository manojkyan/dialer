package com.smartdialer.app.ui

import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.smartdialer.app.data.AppDatabase
import com.smartdialer.app.data.TopCaller
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

data class CallStats(
    val incoming: Int,
    val outgoing: Int,
    val missed: Int,
    val avgDurationSeconds: Float
)

class AnalyticsViewModel(private val database: AppDatabase) : ViewModel() {

    private val _stats = MutableLiveData<CallStats>()
    val stats: LiveData<CallStats> = _stats

    private val _topCallers = MutableLiveData<List<TopCaller>>()
    val topCallers: LiveData<List<TopCaller>> = _topCallers

    fun loadLast30Days() {
        val since = System.currentTimeMillis() - TimeUnit.DAYS.toMillis(30)
        viewModelScope.launch {
            val dao = database.callRecordDao()
            _stats.value = CallStats(
                incoming = dao.countIncoming(since),
                outgoing = dao.countOutgoing(since),
                missed = dao.countMissed(since),
                avgDurationSeconds = dao.averageDurationSeconds(since) ?: 0f
            )
            _topCallers.value = dao.getTopCallers(since)
        }
    }

    class Factory(private val database: AppDatabase) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            AnalyticsViewModel(database) as T
    }
}
