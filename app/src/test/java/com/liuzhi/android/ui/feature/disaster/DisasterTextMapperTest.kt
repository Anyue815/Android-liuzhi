package com.liuzhi.android.ui.feature.disaster

import com.liuzhi.android.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * 文案映射单测，重点守住"不虚报风险"这条：
 * unknown / empty 不能被显示成正常绿色，未知等级不能被当成高危。
 */
class DisasterTextMapperTest {

    @Test
    fun unknownSummaryIsNeverShownAsNormal() {
        assertNotEquals(
            R.string.m1_disaster_summary_normal_title,
            DisasterTextMapper.summaryTitleRes("unknown")
        )
        assertNotEquals(
            R.color.level_normal,
            DisasterTextMapper.summaryColorRes("unknown")
        )
    }

    @Test
    fun emptySummaryExplainsMissingPlots() {
        assertEquals(R.string.m1_disaster_summary_empty_title, DisasterTextMapper.summaryTitleRes("empty"))
        assertEquals(R.color.level_unknown, DisasterTextMapper.summaryColorRes("empty"))
    }

    @Test
    fun dangerAndWarningMapToDedicatedColors() {
        assertEquals(R.color.level_high, DisasterTextMapper.summaryColorRes("danger"))
        assertEquals(R.color.level_medium, DisasterTextMapper.summaryColorRes("warning"))
        assertEquals(R.color.level_normal, DisasterTextMapper.summaryColorRes("normal"))
    }

    @Test
    fun nullSummaryFallsBackToUnknownCopy() {
        assertEquals(R.string.m1_disaster_summary_unknown_title, DisasterTextMapper.summaryTitleRes(null))
        assertEquals(R.color.level_unknown, DisasterTextMapper.summaryColorRes(null))
    }

    @Test
    fun unknownLevelIsNotStyledAsHighRisk() {
        assertNotEquals(R.string.m1_disaster_level_high, DisasterTextMapper.levelLabelRes(null))
        assertNotEquals(R.color.level_high, DisasterTextMapper.levelColorRes(null))
        assertEquals(R.color.level_high, DisasterTextMapper.levelColorRes("high"))
        assertEquals(R.color.level_medium, DisasterTextMapper.levelColorRes("MEDIUM"))
    }

    @Test
    fun wmoCodesMapToChineseLabels() {
        assertEquals(R.string.m1_wmo_0, DisasterTextMapper.wmoLabelRes(0))
        assertEquals(R.string.m1_wmo_61, DisasterTextMapper.wmoLabelRes(61))
        assertEquals(R.string.m1_wmo_95, DisasterTextMapper.wmoLabelRes(95))
        assertEquals(R.string.m1_wmo_unknown, DisasterTextMapper.wmoLabelRes(999))
        assertEquals(R.string.m1_wmo_unknown, DisasterTextMapper.wmoLabelRes(null))
    }

    @Test
    fun updatedAtIsShortenedForDisplay() {
        assertEquals("12-26 14:00", DisasterTextMapper.formatUpdatedAt("2026-12-26T14:00"))
        assertEquals("12-26 14:00", DisasterTextMapper.formatUpdatedAt("2026-12-26 14:00:00"))
        assertEquals("12-26", DisasterTextMapper.formatUpdatedAt("2026-12-26"))
        assertNull(DisasterTextMapper.formatUpdatedAt(null))
        assertNull(DisasterTextMapper.formatUpdatedAt("   "))
        // 解析不了的原样返回，不吞掉后端给的文本
        assertEquals("刚刚", DisasterTextMapper.formatUpdatedAt("刚刚"))
    }
}
