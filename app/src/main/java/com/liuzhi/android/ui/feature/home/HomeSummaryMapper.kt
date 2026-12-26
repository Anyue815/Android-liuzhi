package com.liuzhi.android.ui.feature.home

import com.liuzhi.android.R
import com.liuzhi.android.ui.feature.disaster.DisasterTextMapper

/**
 * 首页风险条与地块行的文案映射。
 * 文案与小程 序 pages/farmer/index.js 的 buildSummary 对齐，颜色复用灾害页那套，
 * 保证同一个 summary 在两个页面不出现两种颜色。
 */
object HomeSummaryMapper {

    fun riskTitleRes(summary: String?): Int = when (summary?.lowercase()) {
        "danger" -> R.string.m1_home_risk_danger
        "warning" -> R.string.m1_home_risk_warning
        "normal" -> R.string.m1_home_risk_normal
        "empty" -> R.string.m1_home_risk_empty
        else -> R.string.m1_home_risk_unknown
    }

    /** 有参数的文案由调用处传入 total；无参数的直接 getString。 */
    fun riskTitleNeedsCount(summary: String?): Boolean =
        summary?.lowercase() in listOf("danger", "warning")

    fun riskColorRes(summary: String?): Int = DisasterTextMapper.summaryColorRes(summary)

    /** 2.0 → "2"，2.5 → "2.5"；为空返回 null，界面不显示该段。 */
    fun formatArea(areaMu: Double?): String? = when {
        areaMu == null -> null
        areaMu % 1.0 == 0.0 -> areaMu.toInt().toString()
        else -> String.format(java.util.Locale.US, "%.1f", areaMu)
    }

    fun plantYearLabel(year: Int?): String? = year?.takeIf { it > 0 }?.toString()
}
