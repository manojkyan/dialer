package com.smartdialer.app.ui

import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.smartdialer.app.SmartDialerApp
import com.smartdialer.app.data.CallPriority
import com.smartdialer.app.databinding.FragmentContactsBinding

/**
 * The "Contacts" tab: shows every contact the user has configured (priority / group /
 * silent settings), and a "+ Add from Contacts" button that opens the real Android
 * contact picker (ContactsContract.CommonDataKinds.Phone.CONTENT_URI) rather than a
 * free-text phone number field.
 */
class ContactsFragment : Fragment() {

    private var _binding: FragmentContactsBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: ContactPriorityViewModel

    private val pickContactLauncher = registerForActivityResult(
        ActivityResultContracts.PickContact()
    ) { uri: Uri? -> uri?.let { resolvePickedContact(it) } }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentContactsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val app = requireActivity().application as SmartDialerApp
        viewModel = ViewModelProvider(
            this, ContactPriorityViewModel.Factory(app.database)
        )[ContactPriorityViewModel::class.java]

        val adapter = ContactPriorityAdapter(
            onPriorityChanged = { number, priority -> viewModel.setPriority(number, priority) },
            onSilentToggled = { number, silenced -> viewModel.setSilenced(number, silenced) },
            onGroupChanged = { number, groupId -> viewModel.setGroup(number, groupId) },
            onAlertToggled = { number, alert -> viewModel.setAlertOnMissedCall(number, alert) }
        )
        binding.recyclerContacts.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerContacts.adapter = adapter

        viewModel.contactSettings.observe(viewLifecycleOwner) { contacts ->
            adapter.submitList(contacts)
            binding.emptyState.visibility = if (contacts.isEmpty()) View.VISIBLE else View.GONE
        }
        viewModel.groups.observe(viewLifecycleOwner) { groups ->
            adapter.updateGroups(groups)
        }

        binding.buttonPickContact.setOnClickListener {
            pickContactLauncher.launch(null)
        }

        binding.buttonManageGroups.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(com.smartdialer.app.R.id.fragment_container, GroupManagementFragment())
                .addToBackStack(null)
                .commit()
        }
    }

    /** Pulls the display name + primary phone number out of the picked contact URI. */
    private fun resolvePickedContact(contactUri: Uri) {
        val resolver = requireContext().contentResolver
        val contactId: String
        val hasPhone: Boolean

        resolver.query(contactUri, null, null, null, null)?.use { cursor: Cursor ->
            if (!cursor.moveToFirst()) return
            contactId = cursor.getString(cursor.getColumnIndexOrThrow(ContactsContract.Contacts._ID))
            hasPhone = cursor.getInt(
                cursor.getColumnIndexOrThrow(ContactsContract.Contacts.HAS_PHONE_NUMBER)
            ) > 0
            val name = cursor.getString(
                cursor.getColumnIndexOrThrow(ContactsContract.Contacts.DISPLAY_NAME)
            )

            if (!hasPhone) return

            resolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                null,
                "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?",
                arrayOf(contactId),
                null
            )?.use { phoneCursor ->
                if (phoneCursor.moveToFirst()) {
                    val number = phoneCursor.getString(
                        phoneCursor.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER)
                    )
                    viewModel.upsertContact(number, name, CallPriority.NORMAL)
                }
            }
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
