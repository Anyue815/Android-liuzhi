package com.liuzhi.android.core

import android.content.Context
import com.google.gson.JsonParser

/**
 * 登录态存储（成员3 的 SessionStore 落地后可直接替换，方法名保持一致）。
 */
object SessionStore {

    private const val PREF = "liuzhi_session"
    private const val KEY_TOKEN = "token"
    private const val KEY_USER = "user_json"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREF, Context.MODE_PRIVATE)

    fun token(context: Context): String? =
        prefs(context).getString(KEY_TOKEN, null)?.takeIf { it.isNotBlank() }

    fun isLoggedIn(context: Context): Boolean = token(context) != null

    fun save(context: Context, token: String, userJson: String?) {
        prefs(context).edit()
            .putString(KEY_TOKEN, token)
            .putString(KEY_USER, userJson ?: "")
            .apply()
    }

    fun clear(context: Context) {
        prefs(context).edit().remove(KEY_TOKEN).remove(KEY_USER).apply()
    }

    fun nickname(context: Context): String {
        val raw = prefs(context).getString(KEY_USER, null)
        if (raw.isNullOrBlank()) return ""
        return runCatching {
            JsonParser.parseString(raw).asJsonObject.getAsJsonObject("user").get("nickname").asString
        }.getOrDefault("")
    }

    fun role(context: Context): String {
        val raw = prefs(context).getString(KEY_USER, null)
        if (raw.isNullOrBlank()) return ""
        return runCatching {
            JsonParser.parseString(raw).asJsonObject.getAsJsonObject("user").get("role").asString
        }.getOrDefault("")
    }
}
