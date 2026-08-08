package com.smartdialer.app.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.smartdialer.app.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val requiredPermissions = mutableListOf(
        Manifest.permission.READ_PHONE_STATE,
        Manifest.permission.READ_CALL_LOG,
        Manifest.permission.WRITE_CALL_LOG,
        Manifest.permission.READ_CONTACTS,
        Manifest.permission.CALL_PHONE,
        Manifest.permission.RECORD_AUDIO,
        Manifest.permission.PROCESS_OUTGOING_CALLS
    ).apply {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) add(Manifest.permission.ANSWER_PHONE_CALLS)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Manifest.permission.POST_NOTIFICATIONS)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        com.smartdialer.app.util.ThemeManager.applyNightMode(
            this, com.smartdialer.app.util.ThemeManager.getSavedNightMode(this)
        )
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        requestMissingPermissions()

        binding.bottomNav.setOnItemSelectedListener { item ->
            val fragment = when (item.itemId) {
                com.smartdialer.app.R.id.nav_dialer -> DialerFragment()
                com.smartdialer.app.R.id.nav_contacts -> ContactsFragment()
                com.smartdialer.app.R.id.nav_analytics -> AnalyticsFragment()
                com.smartdialer.app.R.id.nav_settings -> SettingsFragment()
                else -> DialerFragment()
            }
            supportFragmentManager.beginTransaction()
                .replace(com.smartdialer.app.R.id.fragment_container, fragment)
                .commit()
            true
        }

        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(com.smartdialer.app.R.id.fragment_container, DialerFragment())
                .commit()
        }

        maybePromptDefaultDialerRole()
    }

    private fun requestMissingPermissions() {
        val missing = requiredPermissions.filter {
            ContextCompat.checkSelfPermission(this, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, missing.toTypedArray(), REQUEST_CODE_PERMISSIONS)
        }
    }

    /** Recording, call-log writes, and answer/reject all require this app be the default dialer on API 23+. */
    private fun maybePromptDefaultDialerRole() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val roleManager = getSystemService(android.app.role.RoleManager::class.java)
            if (roleManager != null &&
                !roleManager.isRoleHeld(android.app.role.RoleManager.ROLE_DIALER) &&
                roleManager.isRoleAvailable(android.app.role.RoleManager.ROLE_DIALER)
            ) {
                startActivityForResult(
                    roleManager.createRequestRoleIntent(android.app.role.RoleManager.ROLE_DIALER),
                    REQUEST_CODE_DEFAULT_DIALER
                )
            }
        }
    }

    companion object {
        const val EXTRA_OPEN_MISSED_CALL_ID = "extra_open_missed_call_id"
        private const val REQUEST_CODE_PERMISSIONS = 100
        private const val REQUEST_CODE_DEFAULT_DIALER = 101
    }
}
