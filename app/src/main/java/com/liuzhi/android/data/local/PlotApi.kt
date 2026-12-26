package com.liuzhi.android.data.local

import com.google.gson.JsonObject
import com.google.gson.annotations.SerializedName
import com.liuzhi.android.core.net.ApiResponse
import com.liuzhi.android.data.dto.RecognitionFieldsDto
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * 地块模块自己的 Retrofit 接口定义，复用成员4 已落地的 ApiClient / ApiResponse。
 * 放在成员2 包下，避免与公共 LiuzhiApi 产生合流冲突；成员1 统一公共接口后可迁出。
 */
internal interface PlotApi {

    @GET("api/plots")
    suspend fun plots(): ApiResponse<List<PlotRowDto>>

    @GET("api/plots/{id}")
    suspend fun plot(@Path("id") id: Long): ApiResponse<PlotRowDto>

    @POST("api/plots")
    suspend fun create(@Body body: PlotSaveRequest): ApiResponse<PlotRowDto>

    @PUT("api/plots/{id}")
    suspend fun update(@Path("id") id: Long, @Body body: PlotSaveRequest): ApiResponse<PlotRowDto>

    @DELETE("api/plots/{id}")
    suspend fun delete(@Path("id") id: Long): ApiResponse<JsonObject>

    @GET("api/weather/geocode")
    suspend fun geocode(@Query("name") name: String): ApiResponse<List<GeoPlaceDto>>

    @Multipart
    @POST("api/recognition/voice")
    suspend fun recognizeVoice(
        @Part file: MultipartBody.Part,
        @Part("format") format: RequestBody
    ): ApiResponse<VoiceRecognitionDto>
}

/** 语音识别返回（含 fields，成员4 的 RecognitionVoiceDto 仅声明了 transcript/text）。 */
data class VoiceRecognitionDto(
    val transcript: String? = null,
    val text: String? = null,
    val fields: RecognitionFieldsDto? = null
)

/** 与后端 plots 表返回列一致（snake_case）。 */
data class PlotRowDto(
    val id: Long = 0,
    val name: String? = null,
    @SerializedName("crop_name") val cropName: String? = null,
    @SerializedName("area_mu") val areaMu: String? = null,
    @SerializedName("soil_type") val soilType: String? = null,
    val region: String? = null,
    val latitude: String? = null,
    val longitude: String? = null,
    @SerializedName("variety_id") val varietyId: Long? = null,
    @SerializedName("plant_year") val plantYear: Int? = null,
    val bagged: Int? = null
)

/** 后端 routes/plots.js 接收 camelCase 请求体。 */
data class PlotSaveRequest(
    val name: String,
    val cropName: String,
    val areaMu: Double,
    val soilType: String? = null,
    val region: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val varietyId: Long? = null,
    val plantYear: Int? = null,
    val bagged: Int? = null
)

data class GeoPlaceDto(
    val name: String? = null,
    val country: String? = null,
    val admin1: String? = null,
    val admin2: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val elevation: Double? = null
)
