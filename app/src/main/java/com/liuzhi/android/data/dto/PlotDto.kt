package com.liuzhi.android.data.dto

import com.google.gson.annotations.SerializedName

data class PlotDto(
    val id: Long = 0,
    val name: String? = null,
    @SerializedName("crop_name") val cropName: String? = null,
    @SerializedName("area_mu") val areaMu: String? = null,
    @SerializedName("soil_type") val soilType: String? = null,
    val region: String? = null,
    val latitude: String? = null,
    val longitude: String? = null,
    @SerializedName("plant_year") val plantYear: Int? = null,
    val bagged: Int? = null
) {
    val displayName: String
        get() = "${name ?: "未命名地块"}（${region ?: "区域未知"} · ${areaMu ?: "?"} 亩）"
}
