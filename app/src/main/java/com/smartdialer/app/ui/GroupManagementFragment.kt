package com.smartdialer.app.ui

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.smartdialer.app.SmartDialerApp
import com.smartdialer.app.databinding.FragmentGroupManagementBinding

class GroupManagementFragment : Fragment() {

    private var _binding: FragmentGroupManagementBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: ContactPriorityViewModel
    private var pendingRingtoneGroupId: String? = null

    private val pickRingtoneLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.getParcelableExtra<android.net.Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            pendingRingtoneGroupId?.let { groupId ->
                viewModel.setGroupRingtone(groupId, uri?.toString())
            }
        }
        pendingRingtoneGroupId = null
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentGroupManagementBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val app = requireActivity().application as SmartDialerApp
        viewModel = ViewModelProvider(
            this, ContactPriorityViewModel.Factory(app.database)
        )[ContactPriorityViewModel::class.java]

        val adapter = GroupAdapter(
            onSetRingtone = { groupId -> launchRingtonePicker(groupId) },
            onDelete = { groupId -> viewModel.deleteCustomGroup(groupId) }
        )
        binding.recyclerGroups.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerGroups.adapter = adapter

        viewModel.groups.observe(viewLifecycleOwner) { adapter.submitList(it) }

        binding.buttonAddGroup.setOnClickListener {
            val name = binding.inputGroupName.text?.toString()?.trim()
            if (!name.isNullOrEmpty()) {
                val color = CUSTOM_GROUP_COLORS.random()
                viewModel.addCustomGroup(name, color)
                binding.inputGroupName.text?.clear()
            }
        }
    }

    private fun launchRingtonePicker(groupId: String) {
        pendingRingtoneGroupId = groupId
        val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
            putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_RINGTONE)
            putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, "Choose group ringtone")
            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
        }
        pickRingtoneLauncher.launch(intent)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        private val CUSTOM_GROUP_COLORS = listOf("#9C27B0", "#009688", "#607D8B", "#795548", "#00BCD4")
    }
}
