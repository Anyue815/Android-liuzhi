package com.liuzhi.android.ui.feature.disaster

import android.Manifest
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.liuzhi.android.R
import com.liuzhi.android.databinding.FragmentDisasterBinding
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * 天气与灾害页（成员1）。
 *
 * 数据来自 /api/weather/current 与 /api/disaster-alerts/overview，坐标按
 * 定位 → 地块 → 无 的顺序回退，任何一档拿不到都把原因写在界面上：
 * 天气缺失 ≠ 请求失败 ≠ 风险为零，三者分开表达。
 */
class DisasterFragment : Fragment() {

    private var _binding: FragmentDisasterBinding? = null
    private val binding get() = _binding!!

    private val viewModel: DisasterViewModel by lazy {
        ViewModelProvider(this)[DisasterViewModel::class.java]
    }

    private val alertAdapter = DisasterAlertAdapter()

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        if (granted.values.any { it }) {
            viewModel.onLocationPermissionChanged()
        } else {
            Toast.makeText(requireContext(), R.string.m1_disaster_location_denied, Toast.LENGTH_SHORT).show()
            viewModel.refresh()
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDisasterBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.rvAlerts.layoutManager = LinearLayoutManager(requireContext())
        binding.rvAlerts.adapter = alertAdapter

        binding.tvRefresh.setOnClickListener { if (_binding != null) viewModel.refresh() }
        binding.tvUseLocation.setOnClickListener { if (_binding != null) requestLocationPermission() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { render(it) }
            }
        }

        viewModel.refresh()
    }

    private fun requestLocationPermission() {
        locationPermissionLauncher.launch(
            arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    }

    private fun render(state: DisasterViewModel.UiState) {
        val views = _binding ?: return

        views.progressLoading.isVisible = state.loading
        views.tvRefresh.isEnabled = !state.loading

        views.tvLocationLabel.isVisible = state.locationLabelRes != null
        views.tvLocationLabel.text = state.locationLabelRes?.let { resId ->
            state.locationLabelArg?.let { getString(resId, it) } ?: getString(resId)
        }.orEmpty()

        views.tvUseLocation.isVisible = state.showUseLocationButton

        views.tvError.isVisible = state.errorRes != null
        views.tvError.text = state.errorRes?.let { resId ->
            state.errorArg?.let { getString(resId, it) } ?: getString(resId)
        }.orEmpty()

        renderWeather(state)
        renderSummary(state)
    }

    private fun renderWeather(state: DisasterViewModel.UiState) {
        val views = _binding ?: return
        val weather = state.weather

        views.cardWeather.isVisible = weather != null
        views.tvWeatherMissing.isVisible = weather == null && state.weatherNotRequested

        if (weather == null) return

        views.tvTemperature.text = weather.temperature
            ?.let { getString(R.string.m1_disaster_temp_unit, formatNumber(it)) }
            ?: getString(R.string.m1_disaster_temp_unknown)

        views.tvWeatherDesc.setText(DisasterTextMapper.wmoLabelRes(weather.weatherCode))

        views.tvFeels.text = if (weather.feelsLike != null && weather.humidity != null) {
            getString(R.string.m1_disaster_feels, formatNumber(weather.feelsLike), weather.humidity)
        } else {
            getString(R.string.m1_disaster_feels_null)
        }

        val unknownTime = "时间未知"
        views.tvWeatherStatus.text = when (val freshness = state.freshness) {
            is DisasterViewModel.Freshness.Live ->
                getString(R.string.m1_disaster_live, freshness.at ?: unknownTime)
            is DisasterViewModel.Freshness.Cached ->
                getString(R.string.m1_disaster_cached, freshness.at ?: unknownTime)
            is DisasterViewModel.Freshness.Stale ->
                getString(R.string.m1_disaster_stale, freshness.at ?: unknownTime)
            null -> ""
        }

        val failReason = (state.freshness as? DisasterViewModel.Freshness.Stale)?.failReason
        views.tvWeatherFailReason.isVisible = !failReason.isNullOrBlank()
        views.tvWeatherFailReason.text = failReason
            ?.let { getString(R.string.m1_disaster_fail_reason, it) }
            .orEmpty()
    }

    private fun renderSummary(state: DisasterViewModel.UiState) {
        val views = _binding ?: return
        val overview = state.overview

        views.cardSummary.isVisible = overview != null
        views.tvAlertsHeader.isVisible = overview != null

        if (overview == null) {
            alertAdapter.submitList(emptyList())
            views.tvAlertsEmpty.isVisible = false
            views.tvSkipped.isVisible = false
            return
        }

        val summary = overview.summary
        views.tvSummaryTitle.setText(DisasterTextMapper.summaryTitleRes(summary))
        views.tvSummaryTitle.setTextColor(
            ContextCompat.getColor(requireContext(), DisasterTextMapper.summaryColorRes(summary))
        )

        views.tvSummaryBody.text = when (summary?.lowercase()) {
            "empty" -> getString(R.string.m1_disaster_summary_empty_body)
            "danger", "warning" -> getString(DisasterTextMapper.summaryBodyRes(summary), overview.total)
            "normal" -> getString(
                R.string.m1_disaster_summary_normal_body,
                overview.weatherOk + overview.weatherFail
            )
            else -> getString(R.string.m1_disaster_summary_unknown_body, overview.weatherFail)
        }

        views.tvSummaryMeta.text = getString(
            R.string.m1_disaster_summary_meta,
            overview.weatherOk + overview.weatherFail,
            overview.weatherOk,
            overview.weatherFail
        )

        alertAdapter.submitList(overview.alerts)
        views.tvAlertsEmpty.isVisible = overview.alerts.isEmpty() &&
            summary != null &&
            summary.lowercase() !in listOf("empty", "unknown")

        val skipped = overview.skipped
        views.tvSkipped.isVisible = skipped.isNotEmpty()
        views.tvSkipped.text = if (skipped.isEmpty()) {
            ""
        } else {
            getString(R.string.m1_disaster_skipped, skipped.size, skipped.joinToString("、"))
        }
    }

    /** 气温去掉无意义的 ".0"，其余保留一位小数。 */
    private fun formatNumber(value: Double): String =
        if (value % 1.0 == 0.0) value.toInt().toString() else String.format(Locale.US, "%.1f", value)

    override fun onDestroyView() {
        binding.rvAlerts.adapter = null
        super.onDestroyView()
        _binding = null
    }
}
