package com.liuzhi.android.data.remote

import com.google.gson.annotations.SerializedName

/**
 * 后端统一响应体：{ code, message, data }，code === 0 视为成功。
 * 与小程序 utils/request.js 的口径一致，Android 侧不做二次包装。
 */
data class ApiEnvelope<T>(
    @SerializedName("code") val code: Int = -1,
    @SerializedName("message") val message: String = "",
    @SerializedName("data") val data: T? = null
) {
    val isSuccess: Boolean get() = code == 0
}
