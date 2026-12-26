package com.liuzhi.android.core.util

import java.util.Locale

object Format {

    fun number(value: Double?, digits: Int = 1, fallback: String = "—"): String {
        if (value == null) return fallback
        return String.format(Locale.CHINA, "%,.${digits}f", value)
    }

    fun integer(value: Double?, fallback: String = "—"): String = number(value, 0, fallback)

    fun money(value: Double?, digits: Int = 0, fallback: String = "—"): String {
        if (value == null) return fallback
        return String.format(Locale.CHINA, "%,.${digits}f 元", value)
    }

    fun percent(value: Double?, digits: Int = 1, fallback: String = "—"): String {
        if (value == null) return fallback
        val sign = if (value > 0) "+" else ""
        return sign + String.format(Locale.CHINA, "%.${digits}f", value) + "%"
    }

    fun score(value: Double?): String {
        if (value == null) return "—"
        return String.format(Locale.CHINA, "%.0f", value)
    }

    fun text(value: String?, fallback: String = "—"): String {
        val v = value?.trim().orEmpty()
        return if (v.isEmpty()) fallback else v
    }
}
