package com.liuzhi.android.data.dto

import com.google.gson.annotations.SerializedName

data class VarietyOptionsDto(
    val options: List<VarietyOptionDto>? = null,
    val wholeVariety: String? = null
)

data class VarietyOptionDto(
    val name: String? = null,
    val label: String? = null,
    val hasData: Boolean = false
)

data class MarketDto(
    val rows: List<MarketRowDto>? = null,
    val analysis: MarketAnalysisDto? = null,
    val dataSource: String? = null,
    val varietyName: String? = null,
    val wholeVariety: String? = null,
    val statisticNote: String? = null
)

data class MarketRowDto(
    @SerializedName("data_year") val dataYear: Int = 0,
    @SerializedName("average_price") val averagePrice: Double? = null,
    @SerializedName("output_ton") val outputTon: Double? = null,
    @SerializedName("planting_area_mu") val plantingAreaMu: Double? = null,
    @SerializedName("price_per_jin") val pricePerJin: Double? = null,
    val region: String? = null,
    @SerializedName("variety_name") val varietyName: String? = null,
    val source: String? = null,
    @SerializedName("data_quality") val dataQuality: String? = null
)

data class MarketAnalysisDto(
    val period: String? = null,
    val yearCount: Int = 0,
    val summary: Map<String, MarketMetricDto>? = null,
    val methodology: String? = null
)

data class MarketMetricDto(
    val label: String? = null,
    val unit: String? = null,
    val startValue: Double? = null,
    val endValue: Double? = null,
    val average: Double? = null,
    val minimum: Double? = null,
    val maximum: Double? = null,
    val minimumYear: Int? = null,
    val maximumYear: Int? = null,
    val overallChangePct: Double? = null,
    val trend: String? = null,
    val trendText: String? = null,
    val volatilityPct: Double? = null,
    val risk: String? = null,
    val riskText: String? = null
)

data class QuotesDto(
    val rows: List<QuoteRowDto>? = null,
    val stat: QuoteStatDto? = null
)

data class QuoteRowDto(
    @SerializedName("dataYear") val dataYear: Int? = null,
    @SerializedName("dataMonth") val dataMonth: Int? = null,
    val region: String? = null,
    val variety: String? = null,
    val grade: String? = null,
    val spec: String? = null,
    @SerializedName("priceYuanPerJin") val priceYuanPerJin: Double? = null,
    @SerializedName("priceUnit") val priceUnit: String? = null,
    val channel: String? = null,
    @SerializedName("sourceType") val sourceType: String? = null,
    @SerializedName("collectedAt") val collectedAt: String? = null,
    val note: String? = null,
    val priceText: String? = null
)

data class QuoteStatDto(
    val total: Int = 0,
    val monthMissing: Int = 0,
    val minYear: Int? = null,
    val maxYear: Int? = null
)
