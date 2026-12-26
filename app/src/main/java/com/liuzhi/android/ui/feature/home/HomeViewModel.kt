package com.liuzhi.android.ui.feature.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.liuzhi.android.R
import com.liuzhi.android.data.remote.ApiClient
import com.liuzhi.android.data.remote.ApiResult
import com.liuzhi.android.data.remote.dto.PlotDto
import com.liuzhi.android.data.repository.HomeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 首页状态：风险条 + 地块摘要。
 *
 * - 401 只提示登录，不把空列表当成"没有地块"；
 * - 总览取不到时 summary 为 null，风险条显示灰色"无法判断"，不显示成正常；
 * - 首页最多展示 2 条地块，条数另给，避免首页堆成列表页。
 */
class HomeViewModel(application: Application) : AndroidViewModel(application) {

    data class UiState(
        val loading: Boolean = false,
        val plots: List<PlotDto> = emptyList(),
        val plotTotal: Int = 0,
        /** 地块接口是否真的成功返回。失败时不能显示"还没有地块"，那是两回事。 */
        val plotsLoaded: Boolean = false,
        val summary: String? = null,
        val alertTotal: Int = 0,
        val unauthorized: Boolean = false,
        val errorRes: Int? = null,
        val errorArg: String? = null
    )

    private val repository = HomeRepository(ApiClient.service)

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state

    fun refresh() {
        if (_state.value.loading) return
        viewModelScope.launch {
            _state.update { it.copy(loading = true, errorRes = null, errorArg = null) }
            val snapshot = runCatching { repository.load() }.getOrNull()
            _state.value = if (snapshot == null) {
                _state.value.copy(
                    loading = false,
                    errorRes = R.string.m1_disaster_error_network,
                    errorArg = "读取数据失败"
                )
            } else {
                render(snapshot)
            }
        }
    }

    private fun render(snapshot: HomeRepository.Snapshot): UiState {
        val plots = when (val result = snapshot.plots) {
            is ApiResult.Success -> result.data.orEmpty()
            else -> emptyList()
        }
        val overview = when (val result = snapshot.overview) {
            is ApiResult.Success -> result.data
            else -> null
        }

        val unauthorized = snapshot.plots is ApiResult.Unauthorized ||
            snapshot.overview is ApiResult.Unauthorized

        val (errorRes, errorArg) = when {
            unauthorized -> R.string.m1_home_unauthorized to null
            else -> when (val overviewResult = snapshot.overview) {
                is ApiResult.NetworkError -> R.string.m1_disaster_error_network to overviewResult.reason
                is ApiResult.BusinessError -> R.string.m1_disaster_error_network to overviewResult.message
                else -> when (val plotResult = snapshot.plots) {
                    is ApiResult.NetworkError -> R.string.m1_disaster_error_network to plotResult.reason
                    is ApiResult.BusinessError -> R.string.m1_disaster_error_network to plotResult.message
                    else -> null to null
                }
            }
        }

        return UiState(
            loading = false,
            plots = plots.take(MAX_PREVIEW_PLOTS),
            plotTotal = plots.size,
            plotsLoaded = snapshot.plots is ApiResult.Success,
            summary = overview?.summary,
            alertTotal = overview?.total ?: 0,
            unauthorized = unauthorized,
            errorRes = errorRes,
            errorArg = errorArg
        )
    }

    companion object {
        const val MAX_PREVIEW_PLOTS = 2
    }
}
