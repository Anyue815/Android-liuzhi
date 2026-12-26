package com.liuzhi.android.ui.feature.disaster

import com.liuzhi.android.R

/**
 * 天气与灾害页的文案/配色映射，纯函数，单测直接覆盖。
 *
 * 原则：
 * - 等级未知不给"高危"文案和颜色，宁可显示提示级，也不能虚报风险；
 * - summary 为 unknown / empty 时，标题必须说明"无法判断"或"没有地块"，
 *   不允许显示成绿色"暂无预警"；
 * - 天气码按 WMO（Open-Meteo weather_code）映射，未知码显示"天气现象未知"。
 */
object DisasterTextMapper {

    fun levelLabelRes(level: String?): Int = when (level?.lowercase()) {
        "high" -> R.string.m1_disaster_level_high
        "medium" -> R.string.m1_disaster_level_medium
        "low" -> R.string.m1_disaster_level_low
        else -> R.string.m1_disaster_level_low
    }

    fun levelColorRes(level: String?): Int = when (level?.lowercase()) {
        "high" -> R.color.level_high
        "medium" -> R.color.level_medium
        "low" -> R.color.level_low
        else -> R.color.level_unknown
    }

    fun summaryTitleRes(summary: String?): Int = when (summary?.lowercase()) {
        "empty" -> R.string.m1_disaster_summary_empty_title
        "unknown" -> R.string.m1_disaster_summary_unknown_title
        "danger" -> R.string.m1_disaster_summary_danger_title
        "warning" -> R.string.m1_disaster_summary_warning_title
        "normal" -> R.string.m1_disaster_summary_normal_title
        else -> R.string.m1_disaster_summary_unknown_title
    }

    fun summaryBodyRes(summary: String?): Int = when (summary?.lowercase()) {
        "empty" -> R.string.m1_disaster_summary_empty_body
        "unknown" -> R.string.m1_disaster_summary_unknown_body
        "danger" -> R.string.m1_disaster_summary_danger_body
        "warning" -> R.string.m1_disaster_summary_warning_body
        "normal" -> R.string.m1_disaster_summary_normal_body
        else -> R.string.m1_disaster_summary_unknown_body
    }

    fun summaryColorRes(summary: String?): Int = when (summary?.lowercase()) {
        "danger" -> R.color.level_high
        "warning" -> R.color.level_medium
        "normal" -> R.color.level_normal
        "empty", "unknown" -> R.color.level_unknown
        else -> R.color.level_unknown
    }

    fun wmoLabelRes(code: Int?): Int = when (code) {
        0 -> R.string.m1_wmo_0
        1 -> R.string.m1_wmo_1
        2 -> R.string.m1_wmo_2
        3 -> R.string.m1_wmo_3
        45 -> R.string.m1_wmo_45
        48 -> R.string.m1_wmo_48
        51 -> R.string.m1_wmo_51
        53 -> R.string.m1_wmo_53
        55 -> R.string.m1_wmo_55
        56 -> R.string.m1_wmo_56
        57 -> R.string.m1_wmo_57
        61 -> R.string.m1_wmo_61
        63 -> R.string.m1_wmo_63
        65 -> R.string.m1_wmo_65
        66 -> R.string.m1_wmo_66
        67 -> R.string.m1_wmo_67
        71 -> R.string.m1_wmo_71
        73 -> R.string.m1_wmo_73
        75 -> R.string.m1_wmo_75
        77 -> R.string.m1_wmo_77
        80 -> R.string.m1_wmo_80
        81 -> R.string.m1_wmo_81
        82 -> R.string.m1_wmo_82
        85 -> R.string.m1_wmo_85
        86 -> R.string.m1_wmo_86
        95 -> R.string.m1_wmo_95
        96 -> R.string.m1_wmo_96
        99 -> R.string.m1_wmo_99
        else -> R.string.m1_wmo_unknown
    }

    /** "2026-12-26T14:00" 或 "2026-12-26 14:00:00" → "12-26 14:00"，解析不了就原样返回。 */
    fun formatUpdatedAt(raw: String?): String? {
        val text = raw?.trim().orEmpty()
        if (text.isEmpty()) return null

        val date = DATE_PATTERN.find(text) ?: return text
        val month = date.groupValues[2]
        val day = date.groupValues[3]
        val time = TIME_PATTERN.find(text)
        return if (time != null) "$month-$day ${time.value}" else "$month-$day"
    }

    private val DATE_PATTERN = Regex("""(\d{4})-(\d{2})-(\d{2})""")
    private val TIME_PATTERN = Regex("""(\d{2}):(\d{2})""")
}
