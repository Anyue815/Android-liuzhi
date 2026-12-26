package com.liuzhi.android.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * 后端 DTO。字段名与后端同名（snake_case 用 SerializedName 映射），不私自改语义。
 * 字段一律可空并给默认值：后端缺列或历史数据为空时，界面显示"暂无"，不能崩。
 */

data class HealthDto(
    @SerializedName("service") val service: String? = null,
    @SerializedName("status") val status: String? = null
)

/** GET /api/weather/current 的 data，字段与 routes/weather.js 一致。 */
data class CurrentWeatherDto(
    @SerializedName("temperature") val temperature: Double? = null,
    @SerializedName("feelsLike") val feelsLike: Double? = null,
    @SerializedName("humidity") val humidity: Int? = null,
    @SerializedName("weatherCode") val weatherCode: Int? = null,
    @SerializedName("time") val time: String? = null,
    @SerializedName("source") val source: String? = null,
    /** 上游失败时为 true：界面必须提示"为上次结果"，不能当作实时。 */
    @SerializedName("stale") val stale: Boolean = false,
    @SerializedName("cached") val cached: Boolean = false,
    @SerializedName("fetchedAt") val fetchedAt: String? = null,
    @SerializedName("failReason") val failReason: String? = null
)

/** 预警单项，字段与 services/disaster.js 的 evaluate/alerts 一致。 */
data class AlertDto(
    @SerializedName("id") val id: String? = null,
    @SerializedName("date") val date: String? = null,
    @SerializedName("type") val type: String? = null,
    /** high / medium / low，对应首页三色条的高危 / 注意 / 正常。 */
    @SerializedName("level") val level: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("trigger") val trigger: String? = null,
    @SerializedName("impact") val impact: String? = null,
    @SerializedName("measures") val measures: String? = null,
    @SerializedName("source") val source: String? = null,
    @SerializedName("plotId") val plotId: Long? = null,
    @SerializedName("plotName") val plotName: String? = null,
    @SerializedName("region") val region: String? = null
)

/** GET /api/disaster-alerts/overview 的 data。 */
data class DisasterOverviewDto(
    /** empty（无地块）/ unknown（天气全失败）/ danger / warning / normal。 */
    @SerializedName("summary") val summary: String? = null,
    @SerializedName("weatherAvailable") val weatherAvailable: Boolean = false,
    @SerializedName("weatherOk") val weatherOk: Int = 0,
    @SerializedName("weatherFail") val weatherFail: Int = 0,
    @SerializedName("total") val total: Int = 0,
    @SerializedName("alerts") val alerts: List<AlertDto> = emptyList(),
    @SerializedName("skipped") val skipped: List<String> = emptyList()
)

/** GET /api/plots 的元素，字段与 plots 表一致（area_mu / crop_name / plant_year 为 snake_case）。 */
data class PlotDto(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("user_id") val userId: Long? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("crop_name") val cropName: String? = null,
    @SerializedName("area_mu") val areaMu: Double? = null,
    @SerializedName("soil_type") val soilType: String? = null,
    @SerializedName("region") val region: String? = null,
    @SerializedName("latitude") val latitude: Double? = null,
    @SerializedName("longitude") val longitude: Double? = null,
    @SerializedName("variety_id") val varietyId: Long? = null,
    @SerializedName("plant_year") val plantYear: Int? = null,
    /** 1 = 套袋，0 = 未套袋，null = 未设置。 */
    @SerializedName("bagged") val bagged: Int? = null,
    @SerializedName("created_at") val createdAt: String? = null
)
