package com.liuzhi.android.data.dto

import com.google.gson.JsonObject

data class GraftRequest(
    val plotId: Long,
    val cropName: String,
    val experienceLevel: String
)

data class GraftCandidatesDto(
    val candidates: List<GraftCandidateDto>? = null,
    val climateSource: String? = null
)

data class GraftCandidateDto(
    val name: String? = null,
    val known: Boolean = false,
    val gate: String? = null,
    val grade: String? = null,
    val weakItems: List<String>? = null,
    val verdict: String? = null,
    val verdictLevel: String? = null,
    val zoneLabel: String? = null,
    val harvestText: String? = null,
    val marketAvgPerJin: Double? = null,
    val crackNote: String? = null,
    val isRequested: Boolean = false
)

data class GraftResultDto(
    val cropName: String? = null,
    val varietyName: String? = null,
    val known: Boolean = false,
    val plotName: String? = null,
    val plotRegion: String? = null,
    val areaMu: Double? = null,
    val verdict: String? = null,
    val verdictLevel: String? = null,
    val gate: String? = null,
    val grade: String? = null,
    val gateItems: List<GateItemDto>? = null,
    val weakItems: List<String>? = null,
    val climateAvailable: Boolean = false,
    val climateMissing: Boolean = false,
    val scope: String? = null,
    val evaluationMode: String? = null,
    val missingData: List<String>? = null,
    val missingDataText: String? = null,
    val dataQuality: String? = null,
    val note: String? = null,
    val dimensions: DimensionsDto? = null,
    val notes: GraftNotesDto? = null,
    val riskList: List<String>? = null,
    val areaAdvice: String? = null,
    val candidates: List<GraftCandidateDto>? = null,
    val varietyProfile: VarietyProfileDto? = null,
    val climateSource: String? = null,
    val market: MarketBriefDto? = null,
    val costPerMu: Double? = null,
    val paybackYears: Int? = null,
    val diseasePlan: List<String>? = null,
    val graftAdvice: List<JsonObject>? = null,
    val temperature: Double? = null,
    val gdd10: Double? = null,
    val elevation: Double? = null
)

data class GraftNotesDto(
    val climate: String? = null,
    val soil: String? = null,
    val market: String? = null,
    val experience: String? = null,
    val cost: String? = null,
    val adapt: String? = null,
    val cold: String? = null,
    val crack: String? = null
)

data class VarietyProfileDto(
    val name: String? = null,
    val zoneLabel: String? = null,
    val suitRegion: String? = null,
    val coldLimitTemp: Double? = null,
    val crackResistance: String? = null,
    val harvestText: String? = null,
    val experienceLevel: String? = null,
    val costPerMu: Double? = null,
    val fruitChar: String? = null,
    val paramNote: String? = null
)

data class MarketBriefDto(
    val avgPrice: Double? = null,
    val rows: Int = 0
)

data class GraftCardDto(
    val id: Long = 0,
    val crop: String? = null,
    val rootstock: String? = null,
    val scion: String? = null,
    val method: String? = null,
    val survivalRate: String? = null,
    val advantages: String? = null,
    val notes: String? = null,
    val source: String? = null,
    val title: String? = null,
    val target: String? = null,
    val season: String? = null,
    val keyPoints: String? = null
)

data class PestRiskDto(
    val modelAvailable: Boolean = false,
    val baselineOnly: Boolean = false,
    val referenceOnly: Boolean = false,
    val level: String? = null,
    val score: Double? = null,
    val value: Double? = null,
    val confidence: String? = null,
    val ood: Boolean = false,
    val relativeRiskNote: String? = null,
    val source: String? = null,
    val message: String? = null
)

data class ReferenceCaseWrapperDto(
    val references: List<ReferenceCaseDto>? = null,
    val disclaimer: String? = null,
    val count: Int = 0
)

data class ReferenceCaseDto(
    val caseRow: Int? = null,
    val model: String? = null,
    val sourceYear: String? = null,
    val location: String? = null,
    val zone: String? = null,
    val variety: String? = null,
    val elev: String? = null,
    val rain: String? = null,
    val trait: String? = null,
    val metric: String? = null,
    val value: String? = null,
    val caliber: String? = null,
    val climateMatch: String? = null,
    val basis: String? = null,
    val comparableDims: String? = null,
    val reason: String? = null,
    val boundaryNote: String? = null,
    val sourceType: String? = null,
    val sourceRef: String? = null,
    val sourceUrl: String? = null,
    val auth: String? = null
)
