package com.smartdialer.app.ui

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.smartdialer.app.data.CallPriority
import com.smartdialer.app.data.ContactGroupEntity
import com.smartdialer.app.data.ContactSettingsEntity
import com.smartdialer.app.databinding.ItemContactPriorityBinding

class ContactPriorityAdapter(
    private val onPriorityChanged: (String, CallPriority) -> Unit,
    private val onSilentToggled: (String, Boolean) -> Unit,
    private val onGroupChanged: ((String, String?) -> Unit)? = null,
    private val onAlertToggled: ((String, Boolean) -> Unit)? = null
) : ListAdapter<ContactSettingsEntity, ContactPriorityAdapter.ViewHolder>(DIFF) {

    private var groups: List<ContactGroupEntity> = emptyList()

    fun updateGroups(newGroups: List<ContactGroupEntity>) {
        groups = newGroups
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemContactPriorityBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.bind(getItem(position))

    inner class ViewHolder(private val binding: ItemContactPriorityBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(contact: ContactSettingsEntity) {
            binding.textName.text = contact.contactName ?: contact.phoneNumber
            binding.textNumber.text = contact.phoneNumber

            val priorities = CallPriority.entries.map { it.name }
            binding.spinnerPriority.adapter = ArrayAdapter(
                binding.root.context, android.R.layout.simple_spinner_dropdown_item, priorities
            )
            binding.spinnerPriority.setSelection(contact.priority.ordinal)
            binding.spinnerPriority.setOnItemSelectedListenerCompat { position ->
                onPriorityChanged(contact.phoneNumber, CallPriority.entries[position])
            }

            // Group spinner: "None" + every available group
            val groupLabels = listOf("No group") + groups.map { it.name }
            binding.spinnerGroup.adapter = ArrayAdapter(
                binding.root.context, android.R.layout.simple_spinner_dropdown_item, groupLabels
            )
            val currentGroupIndex = groups.indexOfFirst { it.id == contact.groupId }.let { if (it == -1) 0 else it + 1 }
            binding.spinnerGroup.setSelection(currentGroupIndex)
            binding.spinnerGroup.setOnItemSelectedListenerCompat { position ->
                val groupId = if (position == 0) null else groups[position - 1].id
                onGroupChanged?.invoke(contact.phoneNumber, groupId)
            }

            binding.switchSilent.setOnCheckedChangeListener(null)
            binding.switchSilent.isChecked = contact.isSilenced
            binding.switchSilent.setOnCheckedChangeListener { _, checked ->
                onSilentToggled(contact.phoneNumber, checked)
            }

            binding.switchAlert.setOnCheckedChangeListener(null)
            binding.switchAlert.isChecked = contact.alertOnMissedCall
            binding.switchAlert.setOnCheckedChangeListener { _, checked ->
                onAlertToggled?.invoke(contact.phoneNumber, checked)
            }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<ContactSettingsEntity>() {
            override fun areItemsTheSame(old: ContactSettingsEntity, new: ContactSettingsEntity) =
                old.phoneNumber == new.phoneNumber
            override fun areContentsTheSame(old: ContactSettingsEntity, new: ContactSettingsEntity) = old == new
        }
    }
}

/** Small helper to avoid boilerplate AdapterView.OnItemSelectedListener anonymous classes at each call site. */
private fun android.widget.Spinner.setOnItemSelectedListenerCompat(onSelected: (Int) -> Unit) {
    onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
        override fun onItemSelected(
            parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long
        ) = onSelected(position)
        override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
    }
}
