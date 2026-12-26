package com.liuzhi.android.data.remote

import okhttp3.Interceptor
import okhttp3.Response

/**
 * 统一注入 Authorization: Bearer <token>，并在 401 时通知会话层。
 * 只在有 token 时添加请求头，未登录请求保持原样（例如登录接口本身）。
 */
class AuthInterceptor(private val tokenProvider: () -> TokenProvider) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val provider = tokenProvider()
        val token = provider.currentToken()
        val original = chain.request()

        val request = if (token.isNullOrBlank()) {
            original
        } else {
            original.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        }

        val response = chain.proceed(request)
        if (response.code == 401) {
            // 会话失效统一从这里发出，页面不各自判断，保证"只跳一次"
            provider.onUnauthorized()
        }
        return response
    }
}
