package com.liuzhi.android.data.remote

import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * 错误语义照搬小程序 utils/request.js：
 * - 400：参数或密码错误，只提示 message，**不动登录态**
 * - 401：会话失效，清会话并跳登录页（由 AuthInterceptor 统一触发，页面只负责展示）
 * - 5xx：服务端异常，提示稍后重试，不把异常文案直接抛给用户
 */
object ErrorMapper {

    fun fromHttpException(e: HttpException): ApiResult<Nothing> {
        val code = e.code()
        val body = runCatching { e.response()?.errorBody()?.string() }.getOrNull()
        val serverMessage = extractMessage(body)
        return when {
            code == 401 -> ApiResult.Unauthorized
            code == 400 -> ApiResult.BusinessError(400, serverMessage ?: "请求参数有误")
            code in 401..499 -> ApiResult.BusinessError(code, serverMessage ?: "请求失败（$code）")
            code in 500..599 -> ApiResult.BusinessError(code, serverMessage ?: "服务暂时不可用，请稍后重试")
            else -> ApiResult.BusinessError(code, serverMessage ?: "请求失败（$code）")
        }
    }

    fun fromException(e: Throwable): ApiResult<Nothing> = when (e) {
        is SocketTimeoutException -> ApiResult.NetworkError("连接超时，请检查网络后重试", e)
        is UnknownHostException -> ApiResult.NetworkError("无法连接服务器，请检查网络", e)
        is IOException -> ApiResult.NetworkError("网络异常，请稍后重试", e)
        else -> ApiResult.NetworkError(e.message ?: "未知错误", e)
    }

    /** 后端错误体是 { code, message, data }，尽量取出 message 给用户看。 */
    private fun extractMessage(body: String?): String? {
        if (body.isNullOrBlank()) return null
        return runCatching {
            val json = com.google.gson.JsonParser.parseString(body).asJsonObject
            json.get("message")?.takeIf { !it.isJsonNull }?.asString
        }.getOrNull()?.takeIf { it.isNotBlank() }
    }
}
