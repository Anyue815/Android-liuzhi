package com.liuzhi.android.domain.model

/** 地块领域模型，字段与后端 /api/plots* 一致。 */
data class Plot(
    val id: Long? = null,
    val name: String = "",
    val cropName: String = "",
    val areaMu: Double = 0.0,
    val region: String = "",
    val soilType: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val varietyId: Long? = null,
    val plantYear: Int? = null,
    val bagged: Int? = null // null 未设置，1 套袋，0 未套袋
)
