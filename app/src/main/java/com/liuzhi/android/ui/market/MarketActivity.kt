package com.liuzhi.android.ui.market

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.liuzhi.android.R
import com.liuzhi.android.core.SessionStore
import com.liuzhi.android.core.ui.UiKit
import com.liuzhi.android.core.util.Format
import com.liuzhi.android.core.util.TtsSpeaker
import com.liuzhi.android.core.util.VoiceRecorder
import com.liuzhi.android.data.dto.MarketDto
import com.liuzhi.android.data.dto.MarketMetricDto
import com.liuzhi.android.data.repo.CommonRepo
import com.liuzhi.android.data.repo.MarketRepo
import com.liuzhi.android.databinding.ActivityMarketBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.Calendar

/**
 * 市场行情：区域/品种/年份筛选，价格-产量-面积三指标切换，年度分析口径照搬 utils/market.js，
 * 分等级点价单列（与年度均线是两个口径，不画曲线）。
 */
class MarketActivity : AppCompatActivity() {

    private companion object {
        const val CROP_NAME = "石榴"
        val METRICS = linkedMapOf(
            "price" to Triple("价格", "元/公斤", "#6B8E4E"),
            "output" to Triple("产量", "吨", "#B0703C"),
            "area" to Triple("种植面积", "亩", "#4A6B8A")
        )
    }

    private lateinit var binding: ActivityMarketBinding
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var repo: MarketRepo
    private lateinit var commonRepo: CommonRepo
    private lateinit var tts: TtsSpeaker
    private val recorder by lazy { VoiceRecorder(this) }

    private lateinit var regionInput: EditText
    private lateinit var varietySpinner: Spinner
    private lateinit var startInput: EditText
    private lateinit var endInput: EditText
    private lateinit var chart: MarketChartView
    private lateinit var chartTitle: TextView
    private lateinit var summaryBox: LinearLayout
    private lateinit var quotesBox: LinearLayout
    private lateinit var sourceText: TextView
    private lateinit var queryButton: TextView
    private val metricButtons = mutableMapOf<String, TextView>()

    private var metric = "price"
    private var wholeVariety = "石榴（全品种）"
    private var optionNames: List<String> = listOf("石榴（全品种）")
    private var lastMarket: MarketDto? = null
    private var recording = false
    private var lastSpeakText = ""

    private val recordPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startRegionVoice() else UiKit.toast(this, "没有麦克风权限")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMarketBinding.inflate(layoutInflater)
        setContentView(binding.root)
        UiKit.applySystemBars(binding.root)
        if (!SessionStore.isLoggedIn(this)) {
            UiKit.toast(this, "请先登录")
            finish()
            return
        }
        repo = MarketRepo(this)
        commonRepo = CommonRepo(this)
        tts = TtsSpeaker(this).also { it.init() }

        binding.btnBack.setOnClickListener { finish() }
        binding.btnSpeak.setOnClickListener { speakSummary() }
        buildForm()
        loadVarietyOptions()
        query()
    }

    override fun onDestroy() {
        super.onDestroy()
        tts.release()
        if (recording) recorder.cancel()
        scope.cancel()
    }

    private fun addCard(block: (LinearLayout) -> Unit): LinearLayout {
        val card = UiKit.card(this)
        val column = UiKit.column(this)
        block(column)
        card.addView(column)
        binding.llMarket.addView(card)
        return column
    }

    private fun buildForm() {
        val year = Calendar.getInstance().get(Calendar.YEAR)
        addCard { column ->
            column.addView(UiKit.sectionTitle(this, "查询条件"))
            column.addView(UiKit.body(this, "作物：石榴（会理石榴数据口径）", R.color.text_secondary))

            val regionRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            regionInput = UiKit.input(this, "区域，如 会理").apply {
                setText("会理")
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            val voiceButton = UiKit.button(this, "语音", primary = false).apply {
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { marginStart = UiKit.dp(this@MarketActivity, 8f) }
                setOnClickListener { toggleRegionVoice(voiceButton = this) }
            }
            regionRow.addView(regionInput)
            regionRow.addView(voiceButton)
            column.addView(regionRow)

            column.addView(UiKit.body(this, "品种", R.color.text_secondary))
            varietySpinner = Spinner(this).apply {
                adapter = ArrayAdapter(
                    this@MarketActivity,
                    android.R.layout.simple_spinner_dropdown_item,
                    listOf("全部品种")
                )
            }
            column.addView(varietySpinner)

            val yearRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, UiKit.dp(this@MarketActivity, 8f), 0, 0)
            }
            startInput = UiKit.input(this, "起始年", (year - 8).toString(), number = true).apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            }
            endInput = UiKit.input(this, "结束年", year.toString(), number = true).apply {
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = UiKit.dp(this@MarketActivity, 8f)
                }
            }
            yearRow.addView(startInput)
            yearRow.addView(endInput)
            column.addView(yearRow)

            queryButton = UiKit.button(this, "查询行情").apply {
                setPadding(0, UiKit.dp(this@MarketActivity, 11f), 0, UiKit.dp(this@MarketActivity, 11f))
                setOnClickListener { query() }
            }
            column.addView(queryButton)
            sourceText = UiKit.text(this, "", 11.5f, R.color.muted).apply {
                setPadding(0, UiKit.dp(this@MarketActivity, 6f), 0, 0)
            }
            column.addView(sourceText)
        }

        addCard { column ->
            chartTitle = UiKit.sectionTitle(this, "价格趋势（元/公斤）")
            column.addView(chartTitle)
            val metricRow = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, 0, 0, UiKit.dp(this@MarketActivity, 6f))
            }
            METRICS.forEach { (key, config) ->
                val button = UiKit.pill(this, config.first).apply {
                    gravity = Gravity.CENTER
                    setPadding(0, UiKit.dp(this@MarketActivity, 7f), 0, UiKit.dp(this@MarketActivity, 7f))
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply {
                        marginEnd = UiKit.dp(this@MarketActivity, 6f)
                    }
                    setOnClickListener {
                        if (metric != key) {
                            metric = key
                            renderMetricButtons()
                            renderAnalysis()
                        }
                    }
                }
                metricButtons[key] = button
                metricRow.addView(button)
            }
            column.addView(metricRow)

            chart = MarketChartView(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    UiKit.dp(this@MarketActivity, 210f)
                )
            }
            column.addView(chart)
            summaryBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            column.addView(summaryBox)
            renderMetricButtons()
        }

        addCard { column ->
            column.addView(UiKit.sectionTitle(this, "分等级点价"))
            column.addView(
                UiKit.body(
                    this,
                    "点价与年度均线是两个口径；零散点价不画曲线，只逐条列出。",
                    R.color.text_secondary
                )
            )
            quotesBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            column.addView(quotesBox)
            quotesBox.addView(UiKit.body(this, "加载中…", R.color.muted))
        }
    }

    private fun renderMetricButtons() {
        metricButtons.forEach { (key, button) ->
            val selected = key == metric
            button.setTextColor(
                UiKit.color(this, if (selected) R.color.card_white else R.color.olive_green_dark)
            )
            button.background = UiKit.rounded(
                this,
                UiKit.color(this, if (selected) R.color.olive_green else R.color.chip_bg),
                9f
            )
        }
        metricButtons[metric]?.let { chartTitle.text = "${METRICS[metric]?.first}趋势（${METRICS[metric]?.second}）" }
    }

    private fun loadVarietyOptions() {
        scope.launch {
            try {
                val result = repo.varietyOptions()
                wholeVariety = result.wholeVariety ?: wholeVariety
                optionNames = (result.options ?: emptyList()).mapNotNull { it.name }.ifEmpty { listOf(wholeVariety) }
                val labels = optionNames.map { if (it == wholeVariety) "全部品种" else it }
                varietySpinner.adapter = ArrayAdapter(
                    this@MarketActivity,
                    android.R.layout.simple_spinner_dropdown_item,
                    labels
                )
            } catch (e: Exception) {
                UiKit.handleError(this@MarketActivity, e)
            }
        }
    }

    private fun selectedVariety(): String {
        val index = varietySpinner.selectedItemPosition
        if (index in optionNames.indices) return optionNames[index]
        return wholeVariety
    }

    private fun query() {
        val region = regionInput.text.toString().trim()
        val startText = startInput.text.toString().trim()
        val endText = endInput.text.toString().trim()
        val start = startText.toIntOrNull()
        val end = endText.toIntOrNull()
        if (region.isEmpty() || start == null || end == null || startText.length != 4 || endText.length != 4 || start > end) {
            UiKit.toast(this, "请完整填写区域和有效年份")
            return
        }
        val variety = selectedVariety().ifBlank { wholeVariety }
        queryButton.text = "查询中…"
        queryButton.isEnabled = false
        scope.launch {
            try {
                val data = repo.market(CROP_NAME, variety, region, start, end)
                lastMarket = data
                sourceText.text = listOfNotNull(
                    data.dataSource?.let { "数据来源：$it" },
                    data.statisticNote
                ).joinToString(" ｜ ")
                renderAnalysis()
                loadQuotes(region, variety)
            } catch (e: Exception) {
                UiKit.handleError(this@MarketActivity, e)
            } finally {
                queryButton.text = "查询行情"
                queryButton.isEnabled = true
            }
        }
    }

    private fun loadQuotes(region: String, variety: String) {
        scope.launch {
            try {
                val result = repo.quotes(region, if (variety == wholeVariety) null else variety)
                renderQuotes(result.rows ?: emptyList(), result.stat)
            } catch (e: Exception) {
                quotesBox.removeAllViews()
                quotesBox.addView(UiKit.body(this@MarketActivity, "分等级点价暂未取到", R.color.muted))
            }
        }
    }

    private fun renderQuotes(rows: List<com.liuzhi.android.data.dto.QuoteRowDto>, stat: com.liuzhi.android.data.dto.QuoteStatDto?) {
        quotesBox.removeAllViews()
        val statText = buildString {
            append("${stat?.total ?: rows.size} 条")
            if ((stat?.monthMissing ?: 0) > 0) append(" · ${stat?.monthMissing} 条未标月份")
            if (stat?.minYear != null && stat.maxYear != null) append(" · ${stat?.minYear}–${stat?.maxYear}")
        }
        quotesBox.addView(UiKit.body(this, statText, R.color.text_secondary))
        if (rows.isEmpty()) {
            quotesBox.addView(UiKit.body(this, "暂无分等级点价", R.color.muted))
            return
        }
        rows.forEach { row ->
            val month = row.dataMonth?.takeIf { it > 0 }?.let { "%02d 月".format(it) } ?: "月份未标"
            val price = row.priceText?.takeIf { it.isNotBlank() }
                ?: row.priceYuanPerJin?.let { "${Format.number(it, 2)} 元/斤" }
                ?: "—"
            val head = listOfNotNull(row.dataYear?.let { "$it 年" }, month, row.grade, row.spec)
                .filter { it.isNotBlank() }.joinToString(" · ")
            quotesBox.addView(UiKit.text(this, head, 13f, R.color.text_primary, true))
            quotesBox.addView(
                UiKit.text(
                    this,
                    listOfNotNull(price, row.channel, row.sourceType).filter { !it.isNullOrBlank() }.joinToString(" ｜ "),
                    12.5f,
                    R.color.text_secondary
                )
            )
            quotesBox.addView(UiKit.divider(this))
        }
    }

    private fun renderAnalysis() {
        val data = lastMarket
        val config = METRICS[metric] ?: METRICS.getValue("price")
        summaryBox.removeAllViews()
        if (data == null) return
        val rows = data.rows.orEmpty()
        if (rows.isEmpty()) {
            summaryBox.addView(UiKit.banner(this, "暂无行情数据", "warn"))
            chart.submit(emptyList(), emptyMap(), config.second, config.third)
            return
        }

        val start = startInput.text.toString().trim().toIntOrNull() ?: rows.minOf { it.dataYear }
        val end = endInput.text.toString().trim().toIntOrNull() ?: rows.maxOf { it.dataYear }
        val years = (start..end).toList()
        val byYear = rows.associateBy { it.dataYear }
        val values: Map<Int, Double?> = years.associateWith { year ->
            val row = byYear[year]
            when (metric) {
                "price" -> row?.averagePrice
                "output" -> row?.outputTon
                else -> row?.plantingAreaMu
            }
        }
        chart.submit(years, values, config.second, config.third)

        val summary: MarketMetricDto? = data.analysis?.summary?.get(metric)
        if (summary == null) {
            summaryBox.addView(UiKit.body(this, "样本年份不足，未生成年度分析。", R.color.text_secondary))
            return
        }
        val unit = summary.unit ?: config.second
        summaryBox.addView(
            UiKit.text(
                this,
                "${summary.label ?: config.first}｜${data.analysis?.period ?: "—"}（${data.analysis?.yearCount ?: years.size} 年）",
                13.5f,
                R.color.text_primary,
                true
            )
        )
        summaryBox.addView(
            UiKit.body(
                this,
                "均值 ${Format.number(summary.average, 2)} $unit ｜ 区间 ${Format.number(summary.minimum, 2)}–${Format.number(summary.maximum, 2)} $unit" +
                    (summary.minimumYear?.let { "（最低 ${it} 年）" } ?: "") +
                    (summary.maximumYear?.let { "（最高 ${it} 年）" } ?: "")
            )
        )
        summaryBox.addView(
            UiKit.body(
                this,
                "首末年变化 ${Format.percent(summary.overallChangePct, 2)}；${summary.trendText ?: "—"}"
            )
        )
        summaryBox.addView(
            UiKit.body(this, "波动 ${Format.percent(summary.volatilityPct, 2)}；${summary.riskText ?: "—"}", R.color.warn)
        )
        data.analysis?.methodology?.let {
            summaryBox.addView(UiKit.body(this, it, R.color.muted))
        }
        lastSpeakText = buildString {
            append("${data.varietyName ?: CROP_NAME}，${data.analysis?.period ?: ""}。")
            append("${summary.label ?: config.first}均值 ${Format.number(summary.average, 2)} $unit。")
            append("${summary.trendText ?: ""}。")
            append("${summary.riskText ?: ""}。")
        }
    }

    private fun speakSummary() {
        if (lastSpeakText.isBlank()) {
            UiKit.toast(this, "先查询一次行情再播报")
            return
        }
        tts.speak(lastSpeakText)
    }

    private fun toggleRegionVoice(voiceButton: TextView) {
        if (recording) {
            val file = recorder.stop()
            recording = false
            voiceButton.text = "语音"
            if (file == null) {
                UiKit.toast(this, "没有录到声音")
                return
            }
            scope.launch {
                val dialog = UiKit.loading(this@MarketActivity, "识别中…")
                dialog.show()
                try {
                    val result = commonRepo.recognizeVoice(file)
                    val text = (result.transcript ?: result.text).orEmpty().trim()
                    if (text.isBlank()) {
                        UiKit.toast(this@MarketActivity, "没听清，再说一次")
                    } else {
                        regionInput.setText(text)
                        UiKit.toast(this@MarketActivity, "已填入区域")
                    }
                } catch (e: Exception) {
                    UiKit.handleError(this@MarketActivity, e)
                } finally {
                    dialog.dismiss()
                }
            }
            return
        }
        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) {
            recordPermission.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        tts.stop()
        runCatching { recorder.start() }.onSuccess {
            recording = true
            voiceButton.text = "停止"
            UiKit.toast(this, "正在听…再点一下结束")
        }.onFailure {
            UiKit.toast(this, "录音启动失败：${it.message}")
        }
    }

    private fun startRegionVoice() {
        UiKit.toast(this, "请再点一次语音按钮开始录音")
    }
}
