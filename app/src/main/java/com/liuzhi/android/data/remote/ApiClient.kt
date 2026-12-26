package com.liuzhi.android.data.remote

import com.google.gson.GsonBuilder
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

/**
 * 网络层入口。业务代码只通过 ApiClient.service 发请求、通过 ApiClient.call 收敛结果，
 * 不直接 new OkHttpClient / Retrofit，也不自行判断 HTTP 码。
 */
object ApiClient {

    /** 由 SessionStore（成员3）在应用启动时注入；未注入时按未登录处理。 */
    var tokenProvider: TokenProvider = NoTokenProvider

    /** 连接 10s，读 30s，与分工规范一致；SSE 需要长连接，另行 60–120s。 */
    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .addInterceptor(AuthInterceptor { tokenProvider })
            .build()
    }

    private val gson = GsonBuilder().setLenient().create()

    val service: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(Environment.normalizedBaseUrl())
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
            .create(ApiService::class.java)
    }

    /**
     * 把一次接口调用收敛成 ApiResult，页面只处理四种结果。
     * 注意：code !== 0 属于业务失败（如地块不存在），不是网络异常。
     */
    suspend fun <T> call(block: suspend () -> ApiEnvelope<T>): ApiResult<T> {
        return try {
            val envelope = block()
            when {
                envelope.isSuccess -> ApiResult.Success(envelope.data)
                envelope.code == 401 -> ApiResult.Unauthorized
                else -> ApiResult.BusinessError(
                    envelope.code,
                    envelope.message.ifBlank { "请求失败（${envelope.code}）" }
                )
            }
        } catch (e: HttpException) {
            ErrorMapper.fromHttpException(e)
        } catch (e: Throwable) {
            ErrorMapper.fromException(e)
        }
    }
}
