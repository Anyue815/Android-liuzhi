package com.liuzhi.android.data.repository

import com.liuzhi.android.data.location.CoordinatePolicy
import com.liuzhi.android.data.location.GeoPoint
import com.liuzhi.android.data.location.LocationResolver
import com.liuzhi.android.data.remote.ApiClient
import com.liuzhi.android.data.remote.ApiResult
import com.liuzhi.android.data.remote.ApiService
import com.liuzhi.android.data.remote.dto.CurrentWeatherDto
import com.liuzhi.android.data.remote.dto.DisasterOverviewDto
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/**
 * 天气与灾害的数据入口。
 *
 * 坐标顺序：定位 → 第一个有经纬度的地块 → 无。
 * 无坐标时不请求天气（后端会 400），但仍然请求灾害总览（后端会用地块自身坐标），
 * 所以"天气缺失"和"预警未知"要分开表达，不能混成一个"加载失败"。
 */
class WeatherRepository(
    private val service: ApiService,
    private val locationResolver: LocationResolver
) {

    data class Snapshot(
        val geo: GeoPoint?,
        /** 定位权限是否已授予，界面据此决定要不要显示"使用定位"按钮。 */
        val hasLocationPermission: Boolean,
        /** 无坐标时为 null，表示没发请求，不是失败。 */
        val weather: ApiResult<CurrentWeatherDto>?,
        val overview: ApiResult<DisasterOverviewDto>
    )

    suspend fun load(): Snapshot {
        val hasPermission = runCatching { locationResolver.hasPermission() }.getOrDefault(false)
        val gps = runCatching { locationResolver.lastKnown() }.getOrNull()
        val geo = if (gps != null) gps else resolveFromPlots()

        // 天气与总览互不依赖，并行取；无坐标时只在总览上少两个参数
        return coroutineScope {
            val weatherJob = geo?.let {
                async { ApiClient.call { service.currentWeather(it.lat, it.lng) } }
            }
            val overviewJob = async {
                ApiClient.call { service.disasterOverview(geo?.lat, geo?.lng) }
            }
            Snapshot(geo, hasPermission, weatherJob?.await(), overviewJob.await())
        }
    }

    private suspend fun resolveFromPlots(): GeoPoint? {
        val plots = ApiClient.call { service.plots() }
        val list = (plots as? ApiResult.Success)?.data
        return CoordinatePolicy.resolve(null, list)
    }
}
