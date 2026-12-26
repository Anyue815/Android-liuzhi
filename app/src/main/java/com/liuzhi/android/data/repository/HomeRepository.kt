package com.liuzhi.android.data.repository

import com.liuzhi.android.data.remote.ApiClient
import com.liuzhi.android.data.remote.ApiResult
import com.liuzhi.android.data.remote.ApiService
import com.liuzhi.android.data.remote.dto.DisasterOverviewDto
import com.liuzhi.android.data.remote.dto.PlotDto
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/**
 * 首页数据：地块列表 + 灾害总览。
 *
 * 与小程序 pages/farmer/index.js 一致，两处都不传坐标：
 * 后端按各地块自身经纬度评估，比"用一个城市坐标套所有地块"更准确。
 *
 * 后端目前没有"未来三天预报"接口（只有 /api/weather/current），
 * 所以首页不展示预报，等后端补接口后再加，不在客户端编造。
 */
class HomeRepository(private val service: ApiService) {

    data class Snapshot(
        val plots: ApiResult<List<PlotDto>>,
        val overview: ApiResult<DisasterOverviewDto>
    )

    /** 两个接口互不依赖，并行取，失败时能更快出提示。 */
    suspend fun load(): Snapshot = coroutineScope {
        val plotsJob = async { ApiClient.call { service.plots() } }
        val overviewJob = async { ApiClient.call { service.disasterOverview() } }
        Snapshot(plotsJob.await(), overviewJob.await())
    }
}
