package com.liuzhi.android.data.remote

import android.os.Build
import com.liuzhi.android.BuildConfig

/**
 * 环境地址注入：业务代码禁止硬编码域名，统一从这里取。
 * 地址由 buildTypes 的 BASE_URL 注入（debug / staging / release 三套）。
 */
object Environment {

    /** 当前生效的基础地址，不含结尾斜杠。 */
    val baseUrl: String by lazy { adaptForEmulator(BuildConfig.BASE_URL) }

    /** Retrofit 要求 baseUrl 以 "/" 结尾。 */
    fun normalizedBaseUrl(): String = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"

    /** 当前环境标识，便于日志与错误提示定位。 */
    val name: String get() = BuildConfig.BUILD_TYPE

    /**
     * 模拟器访问宿主机不能用 127.0.0.1，必须走 10.0.2.2。
     * 真机 debug 走 127.0.0.1 时需执行 adb reverse tcp:3000 tcp:3000。
     */
    private fun adaptForEmulator(url: String): String {
        if (!url.contains("127.0.0.1") || !isEmulator()) return url
        return url.replace("127.0.0.1", "10.0.2.2")
    }

    private fun isEmulator(): Boolean {
        val fingerprint = Build.FINGERPRINT ?: ""
        val model = Build.MODEL ?: ""
        val product = Build.PRODUCT ?: ""
        val hardware = Build.HARDWARE ?: ""
        return fingerprint.startsWith("generic") ||
            fingerprint.contains("emulator", ignoreCase = true) ||
            model.contains("Emulator", ignoreCase = true) ||
            model.contains("Android SDK built for", ignoreCase = true) ||
            product.contains("sdk", ignoreCase = true) ||
            product.contains("emulator", ignoreCase = true) ||
            hardware.contains("goldfish") ||
            hardware.contains("ranchu")
    }
}
