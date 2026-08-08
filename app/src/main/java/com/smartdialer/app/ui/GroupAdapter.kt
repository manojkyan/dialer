package com.smartdialer.app.ui

import android.graphics.Color
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.smartdialer.app.data.ContactGroupEntity
import com.smartdialer.app.databinding.ItemGroupBinding

class GroupAdapter(
    private val onSetRingtone: (String) -> Unit,
    private val onDelete: (String) -> Unit
) : ListAdapter<ContactGroupEntity, GroupAdapter.ViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemGroupBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.bind(getItem(position))

    inner class ViewHolder(private val binding: ItemGroupBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(group: ContactGroupEntity) {
            binding.textGroupName.text = group.name
            binding.colorSwatch.setBackgroundColor(Color.parseColor(group.colorHex))
            binding.textRingtoneStatus.text =
                if (group.ringtoneUri != null) "Custom ringtone set" else "Default ringtone"

            binding.buttonSetRingtone.setOnClickListener { onSetRingtone(group.id) }
            binding.buttonDeleteGroup.visibility =
                if (group.isBuiltIn) android.view.View.GONE else android.view.View.VISIBLE
            binding.buttonDeleteGroup.setOnClickListener { onDelete(group.id) }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<ContactGroupEntity>() {
            override fun areItemsTheSame(old: ContactGroupEntity, new: ContactGroupEntity) = old.id == new.id
            override fun areContentsTheSame(old: ContactGroupEntity, new: ContactGroupEntity) = old == new
        }
    }
}
