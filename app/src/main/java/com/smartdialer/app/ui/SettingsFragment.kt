package com.smartdialer.app.ui

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.smartdialer.app.databinding.FragmentSettingsBinding
import com.smartdialer.app.util.ThemeManager

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val currentMode = ThemeManager.getSavedNightMode(requireContext())
        binding.radioGroupNightMode.check(
            when (currentMode) {
                ThemeManager.NightMode.LIGHT -> binding.radioLight.id
                ThemeManager.NightMode.DARK -> binding.radioDark.id
                ThemeManager.NightMode.SYSTEM -> binding.radioSystem.id
            }
        )
        binding.radioGroupNightMode.setOnCheckedChangeListener { _, checkedId ->
            val mode = when (checkedId) {
                binding.radioLight.id -> ThemeManager.NightMode.LIGHT
                binding.radioDark.id -> ThemeManager.NightMode.DARK
                else -> ThemeManager.NightMode.SYSTEM
            }
            ThemeManager.applyNightMode(requireContext(), mode)
            requireActivity().recreate()
        }

        renderAccentSwatches()
    }

    private fun renderAccentSwatches() {
        binding.accentSwatchContainer.removeAllViews()
        val currentAccent = ThemeManager.getAccentColor(requireContext())

        ThemeManager.accentOptions.forEach { (name, hex) ->
            val swatch = View(requireContext()).apply {
                layoutParams = android.widget.LinearLayout.LayoutParams(0, 96).apply {
                    weight = 1f
                    marginEnd = 8
                }
                setBackgroundColor(Color.parseColor(hex))
                contentDescription = name
                if (hex == currentAccent) {
                    // Simple selected-state indicator without needing a drawable resource.
                    alpha = 1f
                } else {
                    alpha = 0.55f
                }
                setOnClickListener {
                    ThemeManager.setAccentColor(requireContext(), hex)
                    renderAccentSwatches()
                }
            }
            binding.accentSwatchContainer.addView(swatch)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
