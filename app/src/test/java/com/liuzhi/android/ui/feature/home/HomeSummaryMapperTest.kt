package com.liuzhi.android.ui.feature.home

import com.liuzhi.android.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeSummaryMapperTest {

    @Test
    fun summaryDrivesHomeCopy() {
        assertEquals(R.string.m1_home_risk_danger, HomeSummaryMapper.riskTitleRes("danger"))
        assertEquals(R.string.m1_home_risk_warning, HomeSummaryMapper.riskTitleRes("warning"))
        assertEquals(R.string.m1_home_risk_normal, HomeSummaryMapper.riskTitleRes("normal"))
        assertEquals(R.string.m1_home_risk_empty, HomeSummaryMapper.riskTitleRes("empty"))
        assertEquals(R.string.m1_home_risk_unknown, HomeSummaryMapper.riskTitleRes(null))
        assertEquals(R.string.m1_home_risk_unknown, HomeSummaryMapper.riskTitleRes("something-new"))
    }

    @Test
    fun onlyDangerAndWarningCarryCount() {
        assertTrue(HomeSummaryMapper.riskTitleNeedsCount("danger"))
        assertTrue(HomeSummaryMapper.riskTitleNeedsCount("WARNING"))
        assertFalse(HomeSummaryMapper.riskTitleNeedsCount("normal"))
        assertFalse(HomeSummaryMapper.riskTitleNeedsCount("empty"))
        assertFalse(HomeSummaryMapper.riskTitleNeedsCount(null))
    }

    @Test
    fun unknownNeverLooksNormalOnHome() {
        assertNotEquals(R.color.level_normal, HomeSummaryMapper.riskColorRes("unknown"))
        assertEquals(R.color.level_unknown, HomeSummaryMapper.riskColorRes(null))
        assertEquals(R.color.level_high, HomeSummaryMapper.riskColorRes("danger"))
        assertEquals(R.color.level_normal, HomeSummaryMapper.riskColorRes("normal"))
    }

    @Test
    fun areaDropsTrailingZero() {
        assertEquals("2", HomeSummaryMapper.formatArea(2.0))
        assertEquals("2.5", HomeSummaryMapper.formatArea(2.5))
        assertEquals("12", HomeSummaryMapper.formatArea(12.0))
        assertNull(HomeSummaryMapper.formatArea(null))
    }

    @Test
    fun invalidPlantYearIsHidden() {
        assertEquals("2020", HomeSummaryMapper.plantYearLabel(2020))
        assertNull(HomeSummaryMapper.plantYearLabel(0))
        assertNull(HomeSummaryMapper.plantYearLabel(null))
    }
}
