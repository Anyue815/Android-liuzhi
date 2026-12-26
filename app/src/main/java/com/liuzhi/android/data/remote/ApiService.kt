package com.liuzhi.android.data.remote

import com.liuzhi.android.data.remote.dto.CurrentWeatherDto
import com.liuzhi.android.data.remote.dto.DisasterOverviewDto
import com.liuzhi.android.data.remote.dto.HealthDto
import com.liuzhi.android.data.remote.dto.PlotDto
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * 成员1 负责的接口域：健康检查、天气、灾害预警、地块列表。
 * 只声明后端已存在的路径，不造接口；其他成员在自己模块扩展自己的 Service。
 */
interface ApiService {

    /** 无需登录，用于连通性自检。 */
    @GET("api/health")
    suspend fun health(): ApiEnvelope<HealthDto>

    /** 需要登录；lat/lng 必填，缺参后端返回 400。 */
    @GET("api/weather/current")
    suspend fun currentWeather(
        @Query("lat") lat: Double,
        @Query("lng") lng: Double
    ): ApiEnvelope<CurrentWeatherDto>

    /** 需要登录 + farmer 角色；不带 lat/lng 时后端用各地块自身坐标，失败项进 skipped。 */
    @GET("api/disaster-alerts/overview")
    suspend fun disasterOverview(
        @Query("lat") lat: Double? = null,
        @Query("lng") lng: Double? = null
    ): ApiEnvelope<DisasterOverviewDto>

    /** 需要登录 + farmer 角色；返回当前用户全部地块。 */
    @GET("api/plots")
    suspend fun plots(): ApiEnvelope<List<PlotDto>>
}
