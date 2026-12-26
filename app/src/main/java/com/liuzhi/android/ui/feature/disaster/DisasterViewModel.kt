package com.liuzhi.android.ui.feature.disaster

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.liuzhi.android.R
import com.liuzhi.android.data.location.GeoPoint
import com.liuzhi.android.data.location.LocationResolver
import com.liuzhi.android.data.remote.ApiClient
import com.liuzhi.android.data.remote.ApiResult
import com.liuzhi.android.data.remote.dto.CurrentWeatherDto
import com.liuzhi.android.data.remote.dto.DisasterOverviewDto
import com.liuzhi.android.data.repository.WeatherRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 天气与灾害页状态。
 *
 * 与页面对齐的三条硬规则：
 * 1. stale（上游失败退回缓存）必须标"为上次结果"，不能冒充实时；
 * 2. summary=unknown（天气全失败）必须说明"无法判断"，不能显示成绿色安全；
 * 3. 401 只提示重新登录，不清页面里已展示的历史数据。
 */
class DisasterViewModel(application: Application) : AndroidViewModel(application) {

    sealed class Freshness {
        data class Live(val at: String?) : Freshness()
        data class Cached(val at: String?) : Freshness()
        data class Stale(val at: String?, val failReason: String?) : Freshness()
    }

    data class UiState(
        val loading: Boolean = false,
        val hasLocationPermission: Boolean = false,
        /** 坐标来源说明；为 null 时界面不显示说明行。 */
        val locationLabelRes: Int? = null,
        val locationLabelArg: String? = null,
        val showUseLocationButton: Boolean = false,
        val weather: CurrentWeatherDto? = null,
        val freshness: Freshness? = null,
        /** true 表示没有坐标、天气根本没请求，不是"请求失败"。 */
        val weatherNotRequested: Boolean = false,
        val overview: DisasterOverviewDto? = null,
        val errorRes: Int? = null,
        val errorArg: String? = null
    )

    private val repository = WeatherRepository(ApiClient.service, LocationResolver(application))

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state

    fun refresh() {
        if (_state.value.loading) return
        viewModelScope.launch {
            _state.update { it.copy(loading = true, errorRes = null, errorArg = null) }
            val snapshot = runCatching { repository.load() }.getOrNull()
            _state.value = if (snapshot == null) {
                _state.value.copy(loading = false, errorRes = R.string.m1_disaster_error_network, errorArg = "读取数据失败")
            } else {
                render(snapshot)
            }
        }
    }

    /** 授权结果回来后重新取数；拿不到定位就继续用地块坐标，不阻断页面。 */
    fun onLocationPermissionChanged() = refresh()

    private fun render(snapshot: WeatherRepository.Snapshot): UiState {
        val app = getApplication<Application>()

        // 无坐标时不设来源说明：天气卡位置已经有"没有可用坐标"的提示，避免同一句话出现两遍
        val labelRes: Int? = when (snapshot.geo?.source) {
            GeoPoint.Source.GPS -> R.string.m1_disaster_location_gps
            GeoPoint.Source.PLOT -> R.string.m1_disaster_location_plot
            null -> null
        }
        val labelArg: String? = when (snapshot.geo?.source) {
            GeoPoint.Source.PLOT ->
                snapshot.geo.plotName ?: app.getString(R.string.m1_disaster_no_plot_name)
            else -> null
        }

        val weather = when (val result = snapshot.weather) {
            is ApiResult.Success -> result.data
            else -> null
        }

        val freshness = weather?.let {
            val at = DisasterTextMapper.formatUpdatedAt(it.time ?: it.fetchedAt)
            when {
                it.stale -> Freshness.Stale(at, it.failReason)
                it.cached -> Freshness.Cached(at)
                else -> Freshness.Live(at)
            }
        }

        val error = when (val overview = snapshot.overview) {
            is ApiResult.Unauthorized -> R.string.m1_disaster_error_unauthorized to null
            is ApiResult.NetworkError -> R.string.m1_disaster_error_network to overview.reason
            is ApiResult.BusinessError -> R.string.m1_disaster_error_network to overview.message
            is ApiResult.Success -> when (val w = snapshot.weather) {
                is ApiResult.Unauthorized -> R.string.m1_disaster_error_unauthorized to null
                is ApiResult.NetworkError -> R.string.m1_disaster_error_network to w.reason
                is ApiResult.BusinessError -> R.string.m1_disaster_error_network to w.message
                else -> null to null
            }
        }

        return UiState(
            loading = false,
            hasLocationPermission = snapshot.hasLocationPermission,
            locationLabelRes = labelRes,
            locationLabelArg = labelArg,
            showUseLocationButton = !snapshot.hasLocationPermission,
            weather = weather,
            freshness = freshness,
            weatherNotRequested = snapshot.geo == null,
            overview = when (val overview = snapshot.overview) {
                is ApiResult.Success -> overview.data
                else -> null
            },
            errorRes = error.first,
            errorArg = error.second
        )
    }
}
