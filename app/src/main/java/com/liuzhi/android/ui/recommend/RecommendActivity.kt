package com.liuzhi.android.ui.recommend

import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.liuzhi.android.R
import com.liuzhi.android.core.SessionStore
import com.liuzhi.android.core.ui.UiKit
import com.liuzhi.android.core.util.Format
import com.liuzhi.android.core.util.RegionGuard
import com.liuzhi.android.core.util.TtsSpeaker
import com.liuzhi.android.data.dto.HarvestRequest
import com.liuzhi.android.data.dto.PlotDto
import com.liuzhi.android.data.dto.RecommendationDto
import com.liuzhi.android.data.dto.RecommendationItemDto
import com.liuzhi.android.data.dto.RecommendationRequest
import com.liuzhi.android.data.dto.VarietyBriefDto
import com.liuzhi.android.data.repo.CommonRepo
import com.liuzhi.android.data.repo.RecommendRepo
import com.liuzhi.android.databinding.ActivityRecommendBinding
import com.liuzhi.android.databinding.DialogHarvestBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * 品种推荐：地块+条件 -> /api/recommendations；非会理地块走 climate_only，
 * 页面明确列出未匹配数据，不拿会理本地数据兜底。
 */
class RecommendActivity : AppCompatActivity() {

    private companion object {
        val EXPERIENCE_LEVELS = listOf("初级", "中等", "熟练")
        val SIMILAR_OPTIONS = listOf("是", "否", "不清楚")
        val REJECT_REASONS = listOf(
            "price" to "价格不划算",
            "habit" to "种植习惯",
            "plot" to "地块不合适",
            "untrust" to "不太信这个结果",
            "other" to "其他原因"
        )
    }

    private lateinit var binding: ActivityRecommendBinding
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var repo: RecommendRepo
    private lateinit var commonRepo: CommonRepo
    private lateinit var tts: TtsSpeaker

    private lateinit var plotSpinner: Spinner
    private lateinit var weatherText: TextView
    private lateinit var temperatureInput: EditText
    private lateinit var budgetInput: EditText
    private lateinit var experienceSpinner: Spinner
    private lateinit var fruitYearsInput: EditText
    private lateinit var totalYearsInput: EditText
    private lateinit var grewAreaInput: EditText
    private lateinit var similarSpinner: Spinner
    private lateinit var submitButton: TextView
    private lateinit var resultBox: LinearLayout

    private var plots: List<PlotDto> = emptyList()
    private var varieties: List<VarietyBriefDto> = emptyList()
    private var lastResult: RecommendationDto? = null
    private var feedbackState = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRecommendBinding.inflate(layoutInflater)
        setContentView(binding.root)
        UiKit.applySystemBars(binding.root)
        if (!SessionStore.isLoggedIn(this)) {
            UiKit.toast(this, "请先登录")
            finish()
            return
        }
        repo = RecommendRepo(this)
        commonRepo = CommonRepo(this)
        tts = TtsSpeaker(this).also { it.init() }
        binding.btnBack.setOnClickListener { finish() }
        buildForm()
        loadPlots()
    }

    override fun onDestroy() {
        super.onDestroy()
        tts.release()
        scope.cancel()
    }

    private fun addCard(block: (LinearLayout) -> Unit): LinearLayout {
        val card = UiKit.card(this)
        val column = UiKit.column(this)
        block(column)
        card.addView(column)
        binding.llRecommend.addView(card)
        return column
    }

    private fun buildForm() {
        addCard { column ->
            column.addView(UiKit.sectionTitle(this, "评估地块"))
            plotSpinner = Spinner(this)
            plotSpinner.adapter = ArrayAdapter(
                this,
                android.R.layout.simple_spinner_dropdown_item,
                listOf("加载地块中…")
            )
            plotSpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                    if (position in plots.indices) loadWeather(plots[position])
                }

                override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
            }
            column.addView(plotSpinner)

            weatherText = UiKit.text(this, "选地块后自动取当地天气", 12f, R.color.muted).apply {
                setPadding(0, UiKit.dp(this@RecommendActivity, 6f), 0, 0)
            }
            column.addView(weatherText)

            column.addView(UiKit.body(this, "当前温度（℃）", R.color.text_secondary))
            temperatureInput = UiKit.input(this, "可手动填写", number = true)
            column.addView(temperatureInput)

            column.addView(UiKit.body(this, "预算（元，可不填）", R.color.text_secondary))
            budgetInput = UiKit.input(this, "例如 20000", number = true)
            column.addView(budgetInput)

            column.addView(UiKit.body(this, "种植经验", R.color.text_secondary))
            experienceSpinner = Spinner(this).apply {
                adapter = ArrayAdapter(
                    this@RecommendActivity,
                    android.R.layout.simple_spinner_dropdown_item,
                    EXPERIENCE_LEVELS
                )
                setSelection(1)
            }
            column.addView(experienceSpinner)

            val yearRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            fruitYearsInput = UiKit.input(this, "结果年数（年）", number = true).apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            totalYearsInput = UiKit.input(this, "种植年限（年）", number = true).apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = UiKit.dp(this@RecommendActivity, 8f)
                }
            }
            yearRow.addView(fruitYearsInput)
            yearRow.addView(totalYearsInput)
            column.addView(yearRow)

            column.addView(UiKit.body(this, "已种面积（亩，可不填）", R.color.text_secondary))
            grewAreaInput = UiKit.input(this, "例如 5", number = true)
            column.addView(grewAreaInput)

            column.addView(UiKit.body(this, "是否种过相似品种", R.color.text_secondary))
            similarSpinner = Spinner(this).apply {
                adapter = ArrayAdapter(
                    this@RecommendActivity,
                    android.R.layout.simple_spinner_dropdown_item,
                    SIMILAR_OPTIONS
                )
                setSelection(2)
            }
            column.addView(similarSpinner)

            submitButton = UiKit.button(this, "开始评估").apply {
                setPadding(0, UiKit.dp(this@RecommendActivity, 11f), 0, UiKit.dp(this@RecommendActivity, 11f))
                setOnClickListener { submit() }
            }
            column.addView(submitButton)
        }

        resultBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        binding.llRecommend.addView(resultBox)
    }

    private fun loadPlots() {
        scope.launch {
            try {
                plots = commonRepo.plots()
                val labels = if (plots.isEmpty()) listOf("暂无地块，请先新建") else plots.map { it.displayName }
                plotSpinner.adapter = ArrayAdapter(
                    this@RecommendActivity,
                    android.R.layout.simple_spinner_dropdown_item,
                    labels
                )
                if (plots.isEmpty()) {
                    weatherText.text = "当前账号没有地块，请先在“地块”里新增"
                }
            } catch (e: Exception) {
                android.util.Log.e("Liuzhi", "loadPlots failed", e)
                weatherText.text = "地块加载失败：${e.message}"
                UiKit.handleError(this@RecommendActivity, e)
            }
        }
    }

    private fun loadWeather(plot: PlotDto) {
        val lat = plot.latitude
        val lng = plot.longitude
        if (lat.isNullOrBlank() || lng.isNullOrBlank()) {
            weatherText.text = "地块未记录经纬度，无法自动取天气，可手动填写温度"
            return
        }
        weatherText.text = "按地块位置获取天气中…"
        scope.launch {
            try {
                val weather = commonRepo.currentWeather(lat, lng)
                temperatureInput.setText(weather.temperature?.let { Format.number(it, 1) } ?: "")
                weatherText.text = buildString {
                    append("地块（${plot.region ?: "区域未知"}）当前 ${Format.number(weather.temperature, 1)}℃")
                    weather.feelsLike?.let { append("，体感 ${Format.number(it, 1)}℃") }
                    weather.humidity?.let { append("，湿度 ${Format.number(it, 0)}%") }
                }
            } catch (e: Exception) {
                weatherText.text = "天气暂未取到，气候部分按中性参考；可手动填写当前温度"
            }
        }
    }

    private fun submit() {
        val plot = plots.getOrNull(plotSpinner.selectedItemPosition)
        if (plot == null) {
            UiKit.toast(this, "请先选择地块")
            return
        }
        submitButton.text = "评估中…"
        submitButton.isEnabled = false
        scope.launch {
            try {
                val request = RecommendationRequest(
                    plotId = plot.id,
                    temperature = temperatureInput.text.toString().trim().toDoubleOrNull(),
                    budget = budgetInput.text.toString().trim().toDoubleOrNull(),
                    experienceLevel = EXPERIENCE_LEVELS[experienceSpinner.selectedItemPosition],
                    fruitYears = fruitYearsInput.text.toString().trim().toIntOrNull(),
                    totalYears = totalYearsInput.text.toString().trim().toIntOrNull(),
                    grewAreaMu = grewAreaInput.text.toString().trim().toDoubleOrNull(),
                    grewSimilar = when (similarSpinner.selectedItemPosition) {
                        0 -> "yes"
                        1 -> "no"
                        else -> "unknown"
                    }
                )
                val data = repo.recommend(request)
                lastResult = data
                feedbackState = ""
                renderResult(data, plot.id, plot)
            } catch (e: Exception) {
                UiKit.handleError(this@RecommendActivity, e)
            } finally {
                submitButton.text = "开始评估"
                submitButton.isEnabled = true
            }
        }
    }

    private fun renderResult(data: RecommendationDto, plotId: Long, plot: PlotDto) {
        resultBox.removeAllViews()
        val serverClimateOnly = data.evaluationMode == "climate_only" || data.scope == "outside_huili"
        val outsideHuili = !RegionGuard.isInHuili(plot.region, plot.latitude, plot.longitude)
        val climateOnly = serverClimateOnly || outsideHuili
        if (climateOnly) {
            val missing = data.missingData?.joinToString("、") ?: "土壤数据、市场行情、成本与收益"
            addResultCard {
                it.addView(
                    UiKit.banner(
                        this,
                        "该地块不在会理市服务范围：仅完成气候初筛，$missing 未匹配，不能作为引种决策依据。",
                        "warn"
                    )
                )
                if (outsideHuili && !serverClimateOnly) {
                    it.addView(
                        UiKit.body(
                            this,
                            "服务端本次未返回地域标记，本页按会理口径之外处理：土壤、市场、成本三项目不展示数值。",
                            R.color.warn
                        )
                    )
                }
                data.note?.let { note -> it.addView(UiKit.body(this, note, R.color.text_secondary)) }
            }
        } else {
            data.note?.takeIf { it.isNotBlank() }?.let { note ->
                addResultCard { it.addView(UiKit.body(this, note, R.color.text_secondary)) }
            }
        }

        val items = data.top3.orEmpty()
        if (items.isEmpty()) {
            addResultCard { column ->
                column.addView(UiKit.banner(this, "本次没有可推荐的品种", "warn"))
                val reason = data.note?.takeIf { it.isNotBlank() }
                    ?: data.missingData?.joinToString("、")?.takeIf { it.isNotBlank() }
                    ?: "当前地块条件、预算或种植经验下没有通过门槛的品种。"
                column.addView(UiKit.body(this, "原因：$reason", R.color.text_secondary))
                if (climateOnly) {
                    column.addView(UiKit.body(this, "该地块不在会理市服务范围，仅完成气候初筛，无法给出完整推荐。", R.color.warn))
                }
                column.addView(
                    UiKit.button(this, "返回修改条件", primary = false).apply {
                        setPadding(0, UiKit.dp(this@RecommendActivity, 10f), 0, UiKit.dp(this@RecommendActivity, 10f))
                        setOnClickListener {
                            binding.svRecommend.smoothScrollTo(0, 0)
                            UiKit.toast(this@RecommendActivity, "请修改地块、温度、预算或经验条件后重新评估")
                        }
                    }
                )
            }
            return
        }
        items.forEachIndexed { index, item -> addResultCard { renderItem(it, index, item, data, climateOnly) } }

        addResultCard { column ->
            column.addView(UiKit.sectionTitle(this, "这次推荐是否可用"))
            val stateText = UiKit.text(this, "", 12.5f, R.color.text_secondary)
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, UiKit.dp(this@RecommendActivity, 4f), 0, 0)
            }
            val adopt = UiKit.button(this, "采纳").apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                setOnClickListener { sendFeedback(true, null, data, plotId, stateText) }
            }
            val reject = UiKit.button(this, "不合适", primary = false).apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = UiKit.dp(this@RecommendActivity, 8f)
                }
                setOnClickListener { openReject(data, plotId, stateText) }
            }
            row.addView(adopt)
            row.addView(reject)
            column.addView(row)
            column.addView(stateText)
            if (feedbackState.isNotBlank()) {
                stateText.text = if (feedbackState == "adopted") "已记录：采纳" else "已记录：不合适"
            }

            val harvest = UiKit.button(this, "填报本季收成", primary = false).apply {
                setPadding(0, UiKit.dp(this@RecommendActivity, 10f), 0, UiKit.dp(this@RecommendActivity, 10f))
                setOnClickListener { openHarvest(plotId) }
            }
            column.addView(harvest)
        }
    }

    private fun addResultCard(block: (LinearLayout) -> Unit) {
        val card = UiKit.card(this)
        val column = UiKit.column(this)
        block(column)
        card.addView(column)
        resultBox.addView(card)
    }

    private fun renderItem(
        column: LinearLayout,
        index: Int,
        item: RecommendationItemDto,
        data: RecommendationDto,
        climateOnly: Boolean
    ) {
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(UiKit.pill(this, "第 ${index + 1} 名", R.color.chip_bg))
        header.addView(
            UiKit.text(this, "  ${item.cropName ?: "未知品种"}", 16f, R.color.text_primary, true).apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
        )
        header.addView(UiKit.pill(this, item.grade ?: "待评估", gradeBg(item), gradeFg(item)))
        column.addView(header)

        item.gateItems?.forEach { gate ->
            val statusText = when (gate.status) {
                "pass", "ok" -> "通过"
                "warn" -> "注意"
                "blocked", "fail" -> "不通过"
                else -> gate.status ?: "—"
            }
            column.addView(
                UiKit.bullet(
                    this,
                    "${gate.label ?: gate.key}：$statusText${gate.note?.let { "，$it" } ?: ""}"
                )
            )
        }

        val dimensions = item.dimensions
        val display = item.display
        column.addView(
            UiKit.chipGrid(
                this,
                if (climateOnly) {
                    listOf(
                        "土壤" to "未匹配",
                        "气候" to (display?.climate ?: Format.score(dimensions?.climate)),
                        "市场" to "未匹配",
                        "成本" to "不参与评估",
                        "经验" to Format.score(dimensions?.experience)
                    )
                } else {
                    listOf(
                        "土壤" to (display?.soil ?: Format.score(dimensions?.soil)),
                        "气候" to (display?.climate ?: Format.score(dimensions?.climate)),
                        "市场" to (display?.market ?: Format.score(dimensions?.market)),
                        "成本" to (display?.cost ?: Format.score(dimensions?.cost)),
                        "经验" to Format.score(dimensions?.experience)
                    )
                }
            )
        )

        if (climateOnly) {
            val missing = item.missingData?.joinToString("、") ?: "土壤数据、市场行情、成本与收益"
            column.addView(UiKit.body(this, "未匹配：$missing（仅气候初筛）", R.color.warn))
        } else {
            column.addView(UiKit.kv(this, "一季成本", Format.money(item.expectedCost)))
            column.addView(UiKit.kv(this, "参考收入", Format.money(item.expectedRevenue)))
            column.addView(UiKit.kv(this, "参考净收益", Format.money(item.expectedProfit)))
            column.addView(
                UiKit.kv(
                    this,
                    "亩产 / 均价",
                    "${Format.number(item.avgYield, 0)} 斤 / ${Format.number(item.avgPricePerJin, 2)} 元/斤"
                )
            )
            item.revenueNote?.takeIf { it.isNotBlank() }?.let {
                column.addView(UiKit.body(this, it, R.color.muted))
            }
        }

        val weak = item.weakItems.orEmpty()
        if (weak.isNotEmpty()) {
            column.addView(UiKit.body(this, "弱项：${weak.joinToString("、")}", R.color.warn))
        }
        item.experienceNote?.takeIf { it.isNotBlank() }?.let {
            column.addView(UiKit.body(this, it, R.color.text_secondary))
        }
        item.reasons.orEmpty()
            .filterNot { climateOnly && isLocalDataText(it) }
            .forEach { column.addView(UiKit.bullet(this, it)) }
        item.risks.orEmpty().forEach {
            column.addView(UiKit.text(this, "· $it", 13f, R.color.danger))
        }

        val speak = UiKit.button(this, "朗读这条推荐", primary = false).apply {
            setPadding(0, UiKit.dp(this@RecommendActivity, 8f), 0, UiKit.dp(this@RecommendActivity, 8f))
            setOnClickListener { tts.speak(speakText(index, item, data, climateOnly)) }
        }
        column.addView(speak)
    }

    private fun isLocalDataText(text: String): Boolean =
        listOf("土壤适配度", "市场稳定度", "成本", "收入", "净收益", "亩产", "行情折算").any { text.contains(it) }

    private fun speakText(
        index: Int,
        item: RecommendationItemDto,
        data: RecommendationDto,
        climateOnly: Boolean
    ): String = buildString {
        append("推荐第 ${index + 1} 名，${item.cropName}，${item.grade}。")
        if (climateOnly) {
            append("该地块不在会理市服务范围，仅完成气候初筛，土壤、行情、成本和收益数据未匹配，不能作为引种推荐依据。")
        }
        if (!climateOnly) item.expectedProfit?.let { append("参考净收益约 ${Format.integer(it)} 元，为产区行情折算，仅供参考。") }
        item.reasons.orEmpty().filterNot { climateOnly && isLocalDataText(it) }.take(3).forEach { append("推荐理由：$it。") }
        item.risks.orEmpty().take(2).forEach { append("风险提示：$it。") }
    }

    private fun gradeBg(item: RecommendationItemDto): Int = when {
        item.gate == "blocked" -> R.color.banner_bad_bg
        item.grade?.contains("不适宜") == true -> R.color.banner_bad_bg
        item.grade?.contains("谨慎") == true || item.grade?.contains("初筛") == true -> R.color.banner_warn_bg
        else -> R.color.banner_good_bg
    }

    private fun gradeFg(item: RecommendationItemDto): Int = when {
        item.gate == "blocked" -> R.color.danger
        item.grade?.contains("不适宜") == true -> R.color.danger
        item.grade?.contains("谨慎") == true || item.grade?.contains("初筛") == true -> R.color.warn
        else -> R.color.good
    }

    private fun openReject(data: RecommendationDto, plotId: Long, stateText: TextView) {
        UiKit.singleChoice(this, "不适用的原因", REJECT_REASONS.map { it.second }, -1) { index ->
            sendFeedback(false, REJECT_REASONS[index].first, data, plotId, stateText)
        }
    }

    private fun sendFeedback(adopted: Boolean, reason: String?, data: RecommendationDto, plotId: Long, stateText: TextView) {
        val batchId = data.batchId
        if (batchId.isNullOrBlank()) {
            UiKit.toast(this, "本次推荐未生成批次，无法记录反馈")
            return
        }
        scope.launch {
            try {
                repo.feedback(batchId, adopted, reason, plotId)
                feedbackState = if (adopted) "adopted" else "rejected"
                stateText.text = if (adopted) "已记录：采纳" else "已记录：不合适"
                UiKit.toast(this@RecommendActivity, "已记录，感谢反馈")
            } catch (e: Exception) {
                UiKit.handleError(this@RecommendActivity, e)
            }
        }
    }

    private fun openHarvest(plotId: Long) {
        val plot = plots.firstOrNull { it.id == plotId } ?: return
        val dialogBinding = DialogHarvestBinding.inflate(layoutInflater)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .create()

        val now = Calendar.getInstance().get(Calendar.YEAR)
        val years = listOf(now, now - 1, now - 2)
        dialogBinding.spYear.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            years.map { "$it 年" }
        )
        dialogBinding.spDisease.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            listOf("未填", "无", "轻", "中", "重")
        )
        dialogBinding.btnCancel.setOnClickListener { dialog.dismiss() }

        scope.launch {
            if (varieties.isEmpty()) {
                varieties = runCatching { commonRepo.varieties() }.getOrDefault(emptyList())
            }
            val recommendedIds = lastResult?.top3.orEmpty().mapNotNull { it.varietyId }
            val sorted = varieties.sortedBy { variety: VarietyBriefDto ->
                val index = recommendedIds.indexOf(variety.id)
                if (index >= 0) index else 1000
            }
            dialogBinding.spVariety.adapter = ArrayAdapter(
                this@RecommendActivity,
                android.R.layout.simple_spinner_dropdown_item,
                sorted.map { it.name ?: "未命名品种" }
            )
            if (sorted.isEmpty()) {
                dialogBinding.tvHarvestHint.text = "品种库未取到，请稍后重试"
            }
        }

        dialogBinding.btnSubmit.setOnClickListener {
            val variety = varieties.getOrNull(dialogBinding.spVariety.selectedItemPosition)
            if (variety == null) {
                UiKit.toast(this, "请选择品种")
                return@setOnClickListener
            }
            val diseaseLevel = when (dialogBinding.spDisease.selectedItemPosition) {
                0 -> null
                1 -> 0
                2 -> 1
                3 -> 2
                else -> 3
            }
            val request = HarvestRequest(
                plotId = plotId,
                varietyId = variety.id,
                cropYear = years[dialogBinding.spYear.selectedItemPosition],
                yieldPerMuKg = dialogBinding.etYield.text.toString().trim().toDoubleOrNull(),
                gradeARatio = dialogBinding.etGradeA.text.toString().trim().toDoubleOrNull(),
                unitPrice = dialogBinding.etPrice.text.toString().trim().toDoubleOrNull(),
                actualCost = dialogBinding.etCost.text.toString().trim().toDoubleOrNull(),
                diseaseLevel = diseaseLevel,
                diseaseName = dialogBinding.etDiseaseName.text.toString().trim().ifBlank { null },
                crackRatio = dialogBinding.etCrack.text.toString().trim().toDoubleOrNull(),
                brix = dialogBinding.etBrix.text.toString().trim().toDoubleOrNull()
            )
            dialogBinding.btnSubmit.isEnabled = false
            scope.launch {
                try {
                    val result = repo.harvest(request)
                    val revenue = result.revenue
                    UiKit.toast(
                        this@RecommendActivity,
                        if (revenue != null) "已记录，折算收入 ${Format.integer(revenue)} 元" else "收成已记录"
                    )
                    dialog.dismiss()
                } catch (e: Exception) {
                    UiKit.handleError(this@RecommendActivity, e)
                } finally {
                    dialogBinding.btnSubmit.isEnabled = true
                }
            }
        }
        dialog.show()
    }
}
