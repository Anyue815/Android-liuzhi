package com.liuzhi.android.ui.feature.home

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.liuzhi.android.R
import com.liuzhi.android.data.remote.ApiClient
import com.liuzhi.android.data.remote.ApiResult
import com.liuzhi.android.data.remote.Environment
import com.liuzhi.android.data.remote.dto.PlotDto
import com.liuzhi.android.databinding.FragmentHomeBinding
import com.liuzhi.android.databinding.ItemHomePlotBinding
import com.liuzhi.android.ui.feature.disaster.DisasterActivity
import kotlinx.coroutines.launch

/**
 * 首页（tab）：风险三色条 + 我的地块摘要（最多 2 条）+ 无地块引导。
 *
 * 数据只有两个来源，与小程序首页一致：/api/disaster-alerts/overview、/api/plots。
 * 后端没有"未来三天预报"接口，首页因此不展示预报，等后端补接口再加。
 */
class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    private val viewModel: HomeViewModel by lazy {
        ViewModelProvider(this)[HomeViewModel::class.java]
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.tvRefresh.setOnClickListener { if (_binding != null) viewModel.refresh() }
        binding.cardRisk.setOnClickListener { openDisasterPage() }
        binding.btnAddPlot.setOnClickListener {
            if (_binding != null) toast(R.string.m1_home_add_pending)
        }
        binding.btnNetworkCheck.setOnClickListener { checkBackend() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.state.collect { render(it) }
            }
        }

        viewModel.refresh()
    }

    private fun render(state: HomeViewModel.UiState) {
        val views = _binding ?: return

        views.progressLoading.isVisible = state.loading
        views.tvRefresh.isEnabled = !state.loading

        views.tvError.isVisible = state.errorRes != null
        views.tvError.text = state.errorRes?.let { resId ->
            state.errorArg?.let { getString(resId, it) } ?: getString(resId)
        }.orEmpty()

        renderRisk(state)
        renderPlots(state)
    }

    private fun renderRisk(state: HomeViewModel.UiState) {
        val views = _binding ?: return
        val summary = state.summary

        val titleRes = HomeSummaryMapper.riskTitleRes(summary)
        views.tvRiskTitle.text = if (HomeSummaryMapper.riskTitleNeedsCount(summary)) {
            getString(titleRes, state.alertTotal)
        } else {
            getString(titleRes)
        }

        val color = ContextCompat.getColor(requireContext(), HomeSummaryMapper.riskColorRes(summary))
        views.tvRiskTitle.setTextColor(color)
        views.viewRiskBar.setBackgroundColor(color)

        views.tvRiskDetail.setText(
            when (summary?.lowercase()) {
                "danger" -> R.string.m1_home_risk_detail_danger
                "warning" -> R.string.m1_home_risk_detail_warning
                "normal" -> R.string.m1_home_risk_detail_normal
                "empty" -> R.string.m1_home_risk_detail_empty
                else -> R.string.m1_home_risk_detail_unknown
            }
        )
    }

    private fun renderPlots(state: HomeViewModel.UiState) {
        val views = _binding ?: return

        views.layoutPlots.removeAllViews()

        views.tvPlotCount.isVisible = state.plotTotal > 0
        views.tvPlotCount.text = if (state.plotTotal > 0) {
            getString(R.string.m1_home_plots_count, state.plotTotal)
        } else {
            ""
        }

        // 只有地块接口确实成功、且真的 0 条时才算"没有地块"；网络失败不能冒充空数据
        val showEmpty = state.plotsLoaded && state.plotTotal == 0 && !state.unauthorized
        views.tvPlotsEmpty.isVisible = showEmpty
        views.btnAddPlot.isVisible = showEmpty

        state.plots.forEach { plot ->
            val item = ItemHomePlotBinding.inflate(layoutInflater, views.layoutPlots, false)
            bindPlotRow(item, plot)
            views.layoutPlots.addView(item.root)
        }
    }

    private fun bindPlotRow(item: ItemHomePlotBinding, plot: PlotDto) {
        item.tvPlotName.text = plot.name?.takeIf { it.isNotBlank() }
            ?: getString(R.string.m1_home_plot_name_fallback)

        val meta = listOfNotNull(
            plot.cropName?.takeIf { it.isNotBlank() },
            HomeSummaryMapper.formatArea(plot.areaMu)
                ?.let { getString(R.string.m1_home_plot_area, it) },
            plot.region?.takeIf { it.isNotBlank() },
            HomeSummaryMapper.plantYearLabel(plot.plantYear)
                ?.let { getString(R.string.m1_home_plot_year, it) }
        ).joinToString(" · ")
        item.tvPlotMeta.isVisible = meta.isNotEmpty()
        item.tvPlotMeta.text = meta

        when (plot.bagged) {
            1, 0 -> {
                item.tvPlotBadge.isVisible = true
                item.tvPlotBadge.setText(
                    if (plot.bagged == 1) R.string.m1_home_bagged_yes else R.string.m1_home_bagged_no
                )
                val badgeColor = ContextCompat.getColor(
                    requireContext(),
                    if (plot.bagged == 1) R.color.olive_green else R.color.level_medium
                )
                item.tvPlotBadge.backgroundTintList = ColorStateList.valueOf(badgeColor)
            }
            else -> item.tvPlotBadge.isVisible = false
        }

        item.root.setOnClickListener {
            if (_binding != null) toast(R.string.m1_home_plot_pending)
        }
    }

    private fun openDisasterPage() {
        if (_binding == null) return
        startActivity(Intent(requireContext(), DisasterActivity::class.java))
    }

    /** 健康检查接口不需要登录，用它验证基础地址、超时与错误映射是否生效。 */
    private fun checkBackend() {
        binding.tvNetworkResult.setText(R.string.m1_network_checking)
        binding.btnNetworkCheck.isEnabled = false

        viewLifecycleOwner.lifecycleScope.launch {
            val result = ApiClient.call { ApiClient.service.health() }
            val views = _binding ?: return@launch

            views.tvNetworkResult.text = when (result) {
                is ApiResult.Success -> getString(
                    R.string.m1_network_ok,
                    result.data?.status ?: "unknown",
                    Environment.baseUrl
                )
                is ApiResult.BusinessError -> getString(R.string.m1_network_fail, result.message)
                ApiResult.Unauthorized -> getString(R.string.m1_network_fail, "401 登录态失效")
                is ApiResult.NetworkError -> getString(R.string.m1_network_fail, result.reason)
            }
            views.btnNetworkCheck.isEnabled = true
        }
    }

    private fun toast(resId: Int) {
        Toast.makeText(requireContext(), resId, Toast.LENGTH_SHORT).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
