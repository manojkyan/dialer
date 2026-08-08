package com.smartdialer.app.ui

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.smartdialer.app.SmartDialerApp
import com.smartdialer.app.databinding.FragmentDialerBinding

class DialerFragment : Fragment() {

    private var _binding: FragmentDialerBinding? = null
    private val binding get() = _binding!!
    private lateinit var adapter: CallLogAdapter
    private lateinit var viewModel: CallLogViewModel

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDialerBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val app = requireActivity().application as SmartDialerApp
        viewModel = ViewModelProvider(
            this, CallLogViewModel.Factory(app.database)
        )[CallLogViewModel::class.java]

        adapter = CallLogAdapter(
            onCallClick = { number -> dial(number) },
            onPlayRecordingClick = { path -> playRecording(path) }
        )
        binding.recyclerCallLog.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerCallLog.adapter = adapter

        viewModel.callRecords.observe(viewLifecycleOwner) { records ->
            adapter.submitList(records)
            binding.emptyState.visibility = if (records.isEmpty()) View.VISIBLE else View.GONE
        }
        // binding.buttonCall corresponds to @id/button_call in fragment_dialer.xml

        binding.fabDial.setOnClickListener {
            binding.dialInput.visibility =
                if (binding.dialInput.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }

        binding.buttonCall.setOnClickListener {
            val number = binding.dialInputField.text?.toString()?.trim()
            if (!number.isNullOrEmpty()) dial(number)
        }
    }

    private fun dial(number: String) {
        startActivity(Intent(Intent.ACTION_CALL, Uri.parse("tel:$number")))
    }

    private fun playRecording(path: String) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse("file://$path"), "audio/*")
            flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
        }
        startActivity(intent)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
