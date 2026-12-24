package com.liuzhi.android.core.net

import com.google.gson.JsonParser
import retrofit2.HttpException
import java.io.IOException

data class ApiResponse<T>(
    val code: Int = 0,
    val message: String? = null,
    val data: T? = null
)

open class ApiException(
    val code: Int,
    override val message: String,
    val httpStatus: Int = 0
) : Exception(message)

class UnauthorizedException(message: String) : ApiException(401, message, 401)

object ApiCall {

    suspend fun <T> run(block: suspend () -> ApiResponse<T>): T {
        val response = try {
            block()
        } catch (e: ApiException) {
            throw e
        } catch (e: HttpException) {
            throw fromHttp(e)
        } catch (e: IOException) {
            throw ApiException(-1, "网络连接失败，请确认服务地址与后端服务是否可用")
        }
        if (response.code != 0) {
            if (response.code == 401) throw UnauthorizedException(response.message ?: "登录已过期")
            throw ApiException(response.code, response.message ?: "请求失败")
        }
        return response.data ?: throw ApiException(0, "接口未返回数据")
    }

    private fun fromHttp(e: HttpException): ApiException {
        val raw = runCatching { e.response()?.errorBody()?.string() }.getOrNull()
        val message = runCatching {
            JsonParser.parseString(raw).asJsonObject.get("message").asString
        }.getOrNull() ?: "请求失败（HTTP ${e.code()}）"
        return if (e.code() == 401) UnauthorizedException(message) else ApiException(e.code(), message, e.code())
    }
}
