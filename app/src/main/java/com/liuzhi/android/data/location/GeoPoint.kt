package com.liuzhi.android.data.location

import com.liuzhi.android.data.remote.dto.PlotDto

/**
 * 页面可用的坐标。来源必须带出来，界面要如实说明"用的是定位还是地块坐标"，
 * 不能把地块坐标当成"当前位置"显示。
 */
data class GeoPoint(
    val lat: Double,
    val lng: Double,
    val source: Source,
    /** 来源为 PLOT 时带地块名，便于提示"取自地块「一号地」"。 */
    val plotName: String? = null
) {
    enum class Source { GPS, PLOT }
}

/**
 * 坐标回退策略，纯函数便于单测：
 * 1. 有定位直接用定位；
 * 2. 没有定位取第一个经纬度齐全的地块；
 * 3. 都没有返回 null —— 天气无法查询，界面必须显示原因，不允许编造坐标。
 */
object CoordinatePolicy {

    fun resolve(gps: GeoPoint?, plots: List<PlotDto>?): GeoPoint? {
        if (gps != null) return gps

        val plot = plots.orEmpty().firstOrNull { it.latitude != null && it.longitude != null }
            ?: return null

        return GeoPoint(
            lat = plot.latitude!!,
            lng = plot.longitude!!,
            source = GeoPoint.Source.PLOT,
            plotName = plot.name
        )
    }
}
