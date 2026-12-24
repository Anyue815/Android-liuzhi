package com.liuzhi.android.data.dto

data class VarietyBriefDto(
    val id: Long = 0,
    val name: String? = null,
    val zone: String? = null,
    val origin: String? = null
)

data class WeatherDto(
    val temperature: Double? = null,
    val feelsLike: Double? = null,
    val humidity: Double? = null,
    val text: String? = null,
    val updateTime: String? = null
)

data class RecognitionImageDto(
    val recognized: Boolean = false,
    val requiresConfirmation: Boolean = false,
    val description: String? = null,
    val fields: RecognitionFieldsDto? = null,
    val alternatives: List<RecognitionAltDto>? = null,
    val matchedVariety: RecognitionVarietyDto? = null,
    val message: String? = null
)

data class RecognitionFieldsDto(
    val cropName: String? = null
)

data class RecognitionAltDto(
    val name: String? = null,
    val score: Double? = null
)

data class RecognitionVarietyDto(
    val name: String? = null
)

data class RecognitionVoiceDto(
    val transcript: String? = null,
    val text: String? = null
)
