package com.smartdialer.app.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.smartdialer.app.data.CallDirection
import com.smartdialer.app.data.CallRecordEntity
import com.smartdialer.app.databinding.ItemCallLogBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CallLogAdapter(
    private val onCallClick: (String) -> Unit,
    private val onPlayRecordingClick: (String) -> Unit
) : ListAdapter<CallRecordEntity, CallLogAdapter.ViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemCallLogBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.bind(getItem(position))

    inner class ViewHolder(private val binding: ItemCallLogBinding) :
        RecyclerView.ViewHolder(binding.root) {

        private val dateFormat = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())

        fun bind(record: CallRecordEntity) {
            binding.textName.text = record.contactName ?: record.phoneNumber
            binding.textSubtitle.text = buildString {
                append(
                    when (record.direction) {
                        CallDirection.INCOMING -> "Incoming"
                        CallDirection.OUTGOING -> "Outgoing"
                        CallDirection.MISSED -> "Missed"
                    }
                )
                append(" · ")
                append(dateFormat.format(Date(record.timestampMillis)))
                if (record.durationSeconds > 0) append(" · ${record.durationSeconds}s")
                if (record.wasSilenced) append(" · Silenced")
            }

            binding.iconRecording.visibility =
                if (record.recordingFilePath != null) android.view.View.VISIBLE else android.view.View.GONE
            binding.iconRecording.setOnClickListener {
                record.recordingFilePath?.let(onPlayRecordingClick)
            }

            binding.root.setOnClickListener { onCallClick(record.phoneNumber) }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<CallRecordEntity>() {
            override fun areItemsTheSame(old: CallRecordEntity, new: CallRecordEntity) = old.id == new.id
            override fun areContentsTheSame(old: CallRecordEntity, new: CallRecordEntity) = old == new
        }
    }
}
