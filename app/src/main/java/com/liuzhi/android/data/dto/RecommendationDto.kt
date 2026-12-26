package com.liuzhi.android.data.dto

data class RecommendationRequest(
    val plotId: Long,
    val temperature: Double? = null,
    val budget: Double? = null,
    val experienceLevel: String? = null,
    val fruitYears: Int? = null,
    val totalYears: Int? = null,
    val grewAreaMu: Double? = null,
    val grewSimilar: String? = null
)

data class RecommendationDto(
    val batchId: String? = null,
    val logWarning: String? = null,
    val top3: List<RecommendationItemDto>? = null,
    val climateAvailable: Boolean = true,
    val climateMissing: Boolean = false,
    val note: String? = null,
    val scope: String? = null,
    val evaluationMode: String? = null,
    val missingData: List<String>? = null,
    val ruleVersion: String? = null
)

data class RecommendationItemDto(
    val varietyId: Long? = null,
    val cropName: String? = null,
    val paramSource: String? = null,
    val costPending: Boolean = false,
    val score: Double? = null,
    val gate: String? = null,
    val gateItems: List<GateItemDto>? = null,
    val grade: String? = null,
    val weakCount: Int = 0,
    val weakItems: List<String>? = null,
    val dimensions: DimensionsDto? = null,
    val display: DimensionsDisplayDto? = null,
    val evaluationMode: String? = null,
    val missingData: List<String>? = null,
    val experienceLevel: String? = null,
    val experienceNote: String? = null,
    val costBreakdown: CostBreakdownDto? = null,
    val climateMissing: Boolean = false,
    val expectedCost: Double? = null,
    val expectedRevenue: Double? = null,
    val expectedProfit: Double? = null,
    val avgYield: Double? = null,
    val avgPrice: Double? = null,
    val avgPricePerJin: Double? = null,
    val revenueNote: String? = null,
    val areaMu: Double? = null,
    val reasons: List<String>? = null,
    val risks: List<String>? = null
)

data class GateItemDto(
    val key: String? = null,
    val label: String? = null,
    val status: String? = null,
    val note: String? = null
)

data class DimensionsDto(
    val soil: Double? = null,
    val climate: Double? = null,
    val market: Double? = null,
    val experience: Double? = null,
    val cost: Double? = null,
    val adapt: Double? = null,
    val cold: Double? = null,
    val crack: Double? = null
)

data class DimensionsDisplayDto(
    val soil: String? = null,
    val climate: String? = null,
    val market: String? = null,
    val cost: String? = null
)

data class CostBreakdownDto(
    val areaMu: Double? = null,
    val currency: String? = null,
    val status: String? = null,
    val note: String? = null,
    val items: List<CostItemDto>? = null
)

data class CostItemDto(
    val key: String? = null,
    val label: String? = null,
    val amount: Double? = null,
    val status: String? = null
)

data class RecommendFeedbackRequest(
    val batchId: String,
    val adopted: Int,
    val reasonCode: String? = null,
    val plotId: Long
)

data class HarvestRequest(
    val plotId: Long,
    val varietyId: Long,
    val cropYear: Int,
    val yieldPerMuKg: Double? = null,
    val gradeARatio: Double? = null,
    val unitPrice: Double? = null,
    val actualCost: Double? = null,
    val diseaseLevel: Int? = null,
    val diseaseName: String? = null,
    val crackRatio: Double? = null,
    val brix: Double? = null
)

data class HarvestResultDto(
    val revenue: Double? = null
)
