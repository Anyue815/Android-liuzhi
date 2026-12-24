package com.liuzhi.android.data.repo

import android.content.Context
import com.liuzhi.android.core.SessionStore
import com.liuzhi.android.core.net.ApiCall
import com.liuzhi.android.core.net.ApiClient
import com.liuzhi.android.data.dto.GraftCardDto
import com.liuzhi.android.data.dto.LoginRequest
import com.liuzhi.android.data.dto.LoginResultDto
import com.liuzhi.android.data.dto.PlotDto
import com.liuzhi.android.data.dto.RecognitionImageDto
import com.liuzhi.android.data.dto.RecognitionVoiceDto
import com.liuzhi.android.data.dto.VarietyBriefDto
import com.liuzhi.android.data.dto.WeatherDto
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File

/**
 * 地块、品种、登录、拍照识别、语音识别等跨页能力（成员1/2/3 的公共层就位后可替换实现）。
 */
class CommonRepo(private val context: Context) {

    private val client = ApiClient(context)
    private val api = client.api()

    suspend fun login(account: String, password: String): LoginResultDto {
        val result = ApiCall.run { api.login(LoginRequest(account, password)) }
        val token = result.token ?: throw IllegalStateException("登录未返回令牌")
        SessionStore.save(context, token, client.gson.toJson(result))
        return result
    }

    suspend fun plots(): List<PlotDto> = ApiCall.run { api.plots() }

    suspend fun varieties(): List<VarietyBriefDto> = ApiCall.run { api.varieties() }

    suspend fun currentWeather(lat: String, lng: String): WeatherDto =
        ApiCall.run { api.currentWeather(lat, lng) }

    suspend fun graftingCards(): List<GraftCardDto> = ApiCall.run { api.graftingCards() }

    suspend fun recognizeImage(file: File, mime: String = "image/jpeg"): RecognitionImageDto {
        val part = MultipartBody.Part.createFormData(
            "file",
            file.name,
            file.asRequestBody(mime.toMediaTypeOrNull())
        )
        return ApiCall.run { api.recognizeImage(part) }
    }

    suspend fun recognizeVoice(file: File): RecognitionVoiceDto {
        val part = MultipartBody.Part.createFormData(
            "file",
            file.name,
            file.asRequestBody("audio/mp4".toMediaTypeOrNull())
        )
        val format = "m4a".toRequestBody("text/plain".toMediaTypeOrNull())
        return ApiCall.run { api.recognizeVoice(part, format) }
    }
}
