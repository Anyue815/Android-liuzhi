package com.liuzhi.android.core.net

import android.content.Context
import com.google.gson.GsonBuilder
import com.liuzhi.android.core.AppConfig
import com.liuzhi.android.core.SessionStore
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

class ApiClient(private val context: Context) {

    val gson = GsonBuilder().setLenient().create()

    val okHttp: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .addInterceptor(AuthInterceptor(context))
        .addInterceptor(HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC })
        .build()

    private var retrofit: Retrofit? = null
    private var retrofitBase: String? = null

    fun retrofit(): Retrofit {
        val base = AppConfig.baseUrl(context)
        val current = retrofit
        if (current != null && retrofitBase == base) return current
        val built = Retrofit.Builder()
            .baseUrl(base)
            .client(okHttp)
            .addConverterFactory(GsonConverterFactory.create(gson))
            .build()
        retrofit = built
        retrofitBase = base
        return built
    }

    fun api(): LiuzhiApi = retrofit().create(LiuzhiApi::class.java)

    fun absoluteUrl(path: String): String {
        val base = AppConfig.baseUrl(context)
        return if (path.startsWith("http")) path else base + path.trimStart('/')
    }
}

private class AuthInterceptor(private val context: Context) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val builder = chain.request().newBuilder()
        SessionStore.token(context)?.let { builder.header("Authorization", "Bearer $it") }
        return chain.proceed(builder.build())
    }
}
