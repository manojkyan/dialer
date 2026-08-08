package com.smartdialer.app.ui

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.github.mikephil.charting.components.XAxis
import com.github.mikephil.charting.data.BarData
import com.github.mikephil.charting.data.BarDataSet
import com.github.mikephil.charting.data.BarEntry
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import com.smartdialer.app.SmartDialerApp
import com.smartdialer.app.databinding.FragmentAnalyticsBinding

class AnalyticsFragment : Fragment() {

    private var _binding: FragmentAnalyticsBinding? = null
    private val binding get() = _binding!!
    private lateinit var viewModel: AnalyticsViewModel

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentAnalyticsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val app = requireActivity().application as SmartDialerApp
        viewModel = ViewModelProvider(
            this, AnalyticsViewModel.Factory(app.database)
        )[AnalyticsViewModel::class.java]

        viewModel.stats.observe(viewLifecycleOwner) { stats ->
            binding.textIncomingCount.text = stats.incoming.toString()
            binding.textOutgoingCount.text = stats.outgoing.toString()
            binding.textMissedCount.text = stats.missed.toString()
            binding.textAvgDuration.text = "%.0fs".format(stats.avgDurationSeconds)
            renderChart(stats.incoming, stats.outgoing, stats.missed)
        }

        viewModel.topCallers.observe(viewLifecycleOwner) { callers ->
            binding.textTopCallers.text = callers.joinToString("\n") {
                "${it.contactName ?: it.phoneNumber} — ${it.callCount} calls"
            }
        }

        viewModel.loadLast30Days()
    }

    private fun renderChart(incoming: Int, outgoing: Int, missed: Int) {
        val entries = listOf(
            BarEntry(0f, incoming.toFloat()),
            BarEntry(1f, outgoing.toFloat()),
            BarEntry(2f, missed.toFloat())
        )
        val dataSet = BarDataSet(entries, "Calls (last 30 days)").apply {
            colors = listOf(Color.parseColor("#4CAF50"), Color.parseColor("#2196F3"), Color.parseColor("#F44336"))
            valueTextSize = 12f
        }
        binding.barChart.apply {
            data = BarData(dataSet)
            xAxis.valueFormatter = IndexAxisValueFormatter(arrayOf("Incoming", "Outgoing", "Missed"))
            xAxis.position = XAxis.XAxisPosition.BOTTOM
            xAxis.granularity = 1f
            description.isEnabled = false
            legend.isEnabled = false
            animateY(500)
            invalidate()
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
