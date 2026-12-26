package com.liuzhi.android.core.net

import com.google.gson.JsonObject
import com.liuzhi.android.data.dto.GraftCandidatesDto
import com.liuzhi.android.data.dto.GraftCardDto
import com.liuzhi.android.data.dto.GraftRequest
import com.liuzhi.android.data.dto.GraftResultDto
import com.liuzhi.android.data.dto.HarvestRequest
import com.liuzhi.android.data.dto.HarvestResultDto
import com.liuzhi.android.data.dto.LoginRequest
import com.liuzhi.android.data.dto.LoginResultDto
import com.liuzhi.android.data.dto.MarketDto
import com.liuzhi.android.data.dto.PestRiskDto
import com.liuzhi.android.data.dto.PlotDto
import com.liuzhi.android.data.dto.QuotesDto
import com.liuzhi.android.data.dto.RecommendFeedbackRequest
import com.liuzhi.android.data.dto.RecommendationDto
import com.liuzhi.android.data.dto.RecommendationRequest
import com.liuzhi.android.data.dto.RecognitionImageDto
import com.liuzhi.android.data.dto.RecognitionVoiceDto
import com.liuzhi.android.data.dto.ReferenceCaseWrapperDto
import com.liuzhi.android.data.dto.VarietyBriefDto
import com.liuzhi.android.data.dto.VarietyOptionsDto
import com.liuzhi.android.data.dto.WeatherDto
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Query

interface LiuzhiApi {

    @POST("api/auth/login")
    suspend fun login(@Body body: LoginRequest): ApiResponse<LoginResultDto>

    @GET("api/plots")
    suspend fun plots(): ApiResponse<List<PlotDto>>

    @GET("api/varieties")
    suspend fun varieties(): ApiResponse<List<VarietyBriefDto>>

    @GET("api/weather/current")
    suspend fun currentWeather(
        @Query("lat") lat: String,
        @Query("lng") lng: String
    ): ApiResponse<WeatherDto>

    @GET("api/market-data/variety-options")
    suspend fun varietyOptions(): ApiResponse<VarietyOptionsDto>

    @GET("api/market-data")
    suspend fun marketData(
        @Query("cropName") cropName: String,
        @Query("varietyName") varietyName: String,
        @Query("region") region: String,
        @Query("startYear") startYear: Int,
        @Query("endYear") endYear: Int
    ): ApiResponse<MarketDto>

    @GET("api/market-data/quotes")
    suspend fun quotes(
        @Query("region") region: String,
        @Query("variety") variety: String?,
        @Query("limit") limit: Int = 20
    ): ApiResponse<QuotesDto>

    @POST("api/recommendations")
    suspend fun recommendations(@Body body: RecommendationRequest): ApiResponse<RecommendationDto>

    @POST("api/feedback/recommend")
    suspend fun recommendFeedback(@Body body: RecommendFeedbackRequest): ApiResponse<JsonObject>

    @POST("api/feedback/harvest")
    suspend fun harvestFeedback(@Body body: HarvestRequest): ApiResponse<HarvestResultDto>

    @GET("api/grafting")
    suspend fun graftingCards(): ApiResponse<List<GraftCardDto>>

    @GET("api/grafting/candidates")
    suspend fun graftingCandidates(): ApiResponse<GraftCandidatesDto>

    @POST("api/grafting/evaluate")
    suspend fun graftingEvaluate(@Body body: GraftRequest): ApiResponse<GraftResultDto>

    @POST("api/pest-risk")
    suspend fun pestRisk(@Body body: Map<String, Any?>): ApiResponse<PestRiskDto>

    @GET("api/reference-cases")
    suspend fun referenceCases(@Query("model") model: String): ApiResponse<ReferenceCaseWrapperDto>

    @Multipart
    @POST("api/recognition/image")
    suspend fun recognizeImage(@Part file: MultipartBody.Part): ApiResponse<RecognitionImageDto>

    @Multipart
    @POST("api/recognition/voice")
    suspend fun recognizeVoice(
        @Part file: MultipartBody.Part,
        @Part("format") format: RequestBody
    ): ApiResponse<RecognitionVoiceDto>
}
