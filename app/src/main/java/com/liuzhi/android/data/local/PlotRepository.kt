package com.liuzhi.android.data.local

import android.content.Context
import com.liuzhi.android.core.net.ApiCall
import com.liuzhi.android.core.net.ApiClient
import com.liuzhi.android.core.net.ApiException
import com.liuzhi.android.data.dto.VarietyBriefDto
import com.liuzhi.android.domain.model.Plot
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File

/**
 * 地块数据入口，直接对接后端 /api/plots*（复用成员4 已落地的 ApiClient / CommonRepo 同款网络层）。
 */
interface PlotRepository {
    suspend fun list(): List<Plot>
    suspend fun get(id: Long): Plot?
    suspend fun save(plot: Plot): Plot
    suspend fun delete(id: Long)
    suspend fun varieties(): List<VarietyBriefDto>
    suspend fun geocode(name: String): List<GeoPlaceDto>
    suspend fun recognizeVoice(file: File): VoiceRecognitionDto
}

class RemotePlotRepository(context: Context) : PlotRepository {

    private val client = ApiClient(context)
    private val api = client.retrofit().create(PlotApi::class.java)
    private val commonApi = client.api()

    override suspend fun list(): List<Plot> =
        ApiCall.run { api.plots() }.map { it.toDomain() }

    override suspend fun get(id: Long): Plot? =
        ApiCall.run { api.plot(id) }.toDomain()

    override suspend fun save(plot: Plot): Plot {
        val body = PlotSaveRequest(
            name = plot.name,
            cropName = plot.cropName,
            areaMu = plot.areaMu,
            soilType = plot.soilType,
            region = plot.region,
            latitude = plot.latitude,
            longitude = plot.longitude,
            varietyId = plot.varietyId,
            plantYear = plot.plantYear,
            bagged = plot.bagged
        )
        val row = if (plot.id == null) {
            ApiCall.run { api.create(body) }
        } else {
            ApiCall.run { api.update(plot.id, body) }
        }
        return row.toDomain()
    }

    override suspend fun delete(id: Long) {
        // 后端删除接口 data 为 null，不能走 ApiCall.run（它要求 data 非空）
        val response = api.delete(id)
        if (response.code != 0) {
            throw ApiException(response.code, response.message ?: "删除失败")
        }
    }

    override suspend fun varieties(): List<VarietyBriefDto> =
        ApiCall.run { commonApi.varieties() }

    override suspend fun geocode(name: String): List<GeoPlaceDto> =
        ApiCall.run { api.geocode(name) }

    override suspend fun recognizeVoice(file: File): VoiceRecognitionDto {
        val part = MultipartBody.Part.createFormData(
            "file", file.name, file.asRequestBody("audio/mp4".toMediaTypeOrNull())
        )
        val format = "m4a".toRequestBody("text/plain".toMediaTypeOrNull())
        return ApiCall.run { api.recognizeVoice(part, format) }
    }
}

private fun PlotRowDto.toDomain(): Plot = Plot(
    id = id,
    name = name.orEmpty(),
    cropName = cropName.orEmpty(),
    areaMu = areaMu?.toDoubleOrNull() ?: 0.0,
    region = region.orEmpty(),
    soilType = soilType,
    latitude = latitude?.toDoubleOrNull(),
    longitude = longitude?.toDoubleOrNull(),
    varietyId = varietyId,
    plantYear = plantYear,
    bagged = bagged
)
