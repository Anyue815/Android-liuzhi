package com.liuzhi.android.core

import android.content.Context

/**
 * 服务地址预设（成员1 的公共层落地后可直接替换，方法名保持一致）。
 * 真机默认连 staging；模拟器走 10.0.2.2；本机联调走 127.0.0.1。
 */
object AppConfig {

    const val PRESET_STAGING = "http://106.52.196.104/"
    const val PRESET_EMULATOR = "http://10.0.2.2:3000/"
    const val PRESET_LOCALHOST = "http://127.0.0.1:3000/"

    private const val PREF = "liuzhi_app"
    private const val KEY_BASE_URL = "base_url"

    val presets: List<Pair<String, String>> = listOf(
        "云端 staging" to PRESET_STAGING,
        "模拟器 10.0.2.2" to PRESET_EMULATOR,
        "本机 127.0.0.1" to PRESET_LOCALHOST
    )

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    fun baseUrl(context: Context): String =
        prefs(context).getString(KEY_BASE_URL, PRESET_STAGING) ?: PRESET_STAGING

    fun setBaseUrl(context: Context, url: String) {
        val normalized = if (url.endsWith("/")) url else "$url/"
        prefs(context).edit().putString(KEY_BASE_URL, normalized).apply()
    }

    fun presetLabel(context: Context): String {
        val current = baseUrl(context)
        return presets.firstOrNull { it.second == current }?.first ?: current
    }

    fun presetIndexOf(context: Context): Int {
        val current = baseUrl(context)
        val index = presets.indexOfFirst { it.second == current }
        return if (index >= 0) index else 0
    }
}
