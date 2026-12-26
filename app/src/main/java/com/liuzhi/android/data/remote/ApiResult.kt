package com.liuzhi.android.data.remote

/**
 * 网络调用结果。四种状态对应四种界面处理，不允许页面自行猜测：
 * - Success：拿到 data，可能为 null（例如 data 为空的列表接口）
 * - BusinessError：业务失败或 400，只提示 message，**不清登录态**
 * - Unauthorized：401，清会话并跳登录页，并发请求只跳一次
 * - NetworkError：连不上、超时、DNS 失败，提示重试，不伪造数据
 */
sealed class ApiResult<out T> {
    data class Success<out T>(val data: T?) : ApiResult<T>()
    data class BusinessError(val code: Int, val message: String) : ApiResult<Nothing>()
    object Unauthorized : ApiResult<Nothing>()
    data class NetworkError(val reason: String, val cause: Throwable? = null) : ApiResult<Nothing>()
}
