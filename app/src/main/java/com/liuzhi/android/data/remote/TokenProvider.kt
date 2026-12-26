package com.liuzhi.android.data.remote

/**
 * 登录态来源。由成员3 的 SessionStore 实现并在应用启动时注入 ApiClient。
 * 在注入之前，应用以"未登录"状态运行：请求不带 token，401 回调为空实现。
 */
interface TokenProvider {
    /** 当前 token，未登录返回 null。 */
    fun currentToken(): String?

    /** 收到 401 时回调：清会话并触发单次跳转登录页。 */
    fun onUnauthorized()
}

/** 默认实现：未接入 SessionStore 时使用，保证网络层可独立编译与调试。 */
object NoTokenProvider : TokenProvider {
    override fun currentToken(): String? = null
    override fun onUnauthorized() = Unit
}
