package com.liuzhi.android.ui.graft

import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.liuzhi.android.R
import com.liuzhi.android.core.SessionStore
import com.liuzhi.android.core.ui.UiKit
import com.liuzhi.android.core.util.Format
import com.liuzhi.android.core.util.RegionGuard
import com.liuzhi.android.core.util.TtsSpeaker
import com.liuzhi.android.data.dto.GraftCandidateDto
import com.liuzhi.android.data.dto.GraftCardDto
import com.liuzhi.android.data.dto.GraftResultDto
import com.liuzhi.android.data.dto.PestRiskDto
import com.liuzhi.android.data.dto.PlotDto
import com.liuzhi.android.data.dto.ReferenceCaseWrapperDto
import com.liuzhi.android.data.repo.CommonRepo
import com.liuzhi.android.data.repo.GraftRepo
import com.liuzhi.android.databinding.ActivityGraftBinding
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * 嫁接与引种评估：/api/grafting/evaluate + 候选对比 + 品种档案 + 病害处方 + 病害风险参考 + 相似产区案例 + 嫁接方案卡。
 * 非会理地块只做气候初筛，不加载市场/成本口径数据，页面显式提示缺失项。
 */
class GraftActivity : AppCompatActivity() {

    private companion object {
        val HOT_CROPS = listOf("突尼斯软籽", "会理青皮软籽", "中农红软籽")
        val LEVELS = listOf("初级", "中等", "熟练")
    }

    private lateinit var binding: ActivityGraftBinding
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var repo: GraftRepo
    private lateinit var commonRepo: CommonRepo
    private lateinit var tts: TtsSpeaker

    private lateinit var plotSpinner: Spinner
    private lateinit var cropInput: EditText
    private lateinit var experienceSpinner: Spinner
    private lateinit var submitButton: TextView
    private lateinit var resultBox: LinearLayout

    private var plots: List<PlotDto> = emptyList()
    private var cards: List<GraftCardDto> = emptyList()
    private var lastResult: GraftResultDto? = null
    private var lastSpeakText = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityGraftBinding.inflate(layoutInflater)
        setContentView(binding.root)
        UiKit.applySystemBars(binding.root)
        if (!SessionStore.isLoggedIn(this)) {
            UiKit.toast(this, "请先登录")
            finish()
            return
        }
        repo = GraftRepo(this)
        commonRepo = CommonRepo(this)
        tts = TtsSpeaker(this).also { it.init() }
        binding.btnBack.setOnClickListener { finish() }
        binding.btnSpeak.setOnClickListener { speak() }
        buildForm()
        loadPlots()
        loadCards()
    }

    override fun onDestroy() {
        super.onDestroy()
        tts.release()
        scope.cancel()
    }

    private fun buildForm() {
        val card = UiKit.card(this)
        val column = UiKit.column(this)
        column.addView(UiKit.sectionTitle(this, "评估地块与品种"))
        plotSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@GraftActivity,
                android.R.layout.simple_spinner_dropdown_item,
                listOf("加载地块中…")
            )
        }
        column.addView(plotSpinner)

        column.addView(UiKit.body(this, "拟引种/嫁接品种", R.color.text_secondary))
        cropInput = UiKit.input(this, "如 突尼斯软籽")
        column.addView(cropInput)

        val chipRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, UiKit.dp(this@GraftActivity, 4f), 0, 0)
        }
        HOT_CROPS.forEach { crop ->
            val chip = UiKit.pill(this, crop).apply {
                setOnClickListener { cropInput.setText(crop) }
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = UiKit.dp(this@GraftActivity, 6f) }
            }
            chipRow.addView(chip)
        }
        column.addView(chipRow)

        column.addView(UiKit.body(this, "种植经验", R.color.text_secondary))
        experienceSpinner = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@GraftActivity,
                android.R.layout.simple_spinner_dropdown_item,
                LEVELS
            )
            setSelection(1)
        }
        column.addView(experienceSpinner)

        submitButton = UiKit.button(this, "开始评估").apply {
            setPadding(0, UiKit.dp(this@GraftActivity, 11f), 0, UiKit.dp(this@GraftActivity, 11f))
            setOnClickListener { submit() }
        }
        column.addView(submitButton)
        card.addView(column)
        binding.llGraft.addView(card)

        resultBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        binding.llGraft.addView(resultBox)
    }

    private fun loadPlots() {
        scope.launch {
            try {
                plots = commonRepo.plots()
                val labels = if (plots.isEmpty()) listOf("暂无地块，请先新建") else plots.map { it.displayName }
                plotSpinner.adapter = ArrayAdapter(
                    this@GraftActivity,
                    android.R.layout.simple_spinner_dropdown_item,
                    labels
                )
            } catch (e: Exception) {
                UiKit.handleError(this@GraftActivity, e)
            }
        }
    }

    private fun loadCards() {
        scope.launch {
            cards = runCatching { commonRepo.graftingCards() }.getOrDefault(emptyList())
            if (lastResult == null && cards.isNotEmpty()) showCardLibrary()
        }
    }

    private fun showCardLibrary() {
        resultBox.removeAllViews()
        addCard { column ->
            column.addView(UiKit.sectionTitle(this, "嫁接方案库（${cards.size} 条）"))
            column.addView(UiKit.body(this, "先选地块和品种开始评估，下面可先浏览现有嫁接方案。", R.color.text_secondary))
            cards.forEach { card -> renderGraftCard(column, card) }
        }
    }

    private fun submit() {
        val plot = plots.getOrNull(plotSpinner.selectedItemPosition)
        if (plot == null) {
            UiKit.toast(this, "请先选择地块")
            return
        }
        val crop = cropInput.text.toString().trim()
        if (crop.isEmpty()) {
            UiKit.toast(this, "请填写拟引种/嫁接品种")
            return
        }
        submitButton.text = "评估中…"
        submitButton.isEnabled = false
        scope.launch {
            try {
                val result = repo.evaluate(plot.id, crop, LEVELS[experienceSpinner.selectedItemPosition])
                lastResult = result
                render(result, plot)
            } catch (e: Exception) {
                UiKit.handleError(this@GraftActivity, e)
            } finally {
                submitButton.text = "开始评估"
                submitButton.isEnabled = true
            }
        }
    }

    private fun addCard(block: (LinearLayout) -> Unit) {
        val card = UiKit.card(this)
        val column = UiKit.column(this)
        block(column)
        card.addView(column)
        resultBox.addView(card)
    }

    private fun render(result: GraftResultDto, plot: PlotDto) {
        resultBox.removeAllViews()
        val serverClimateOnly = result.evaluationMode == "climate_only" || result.scope == "outside_huili"
        val outsideHuili = !RegionGuard.isInHuili(plot.region, plot.latitude, plot.longitude)
        val climateOnly = serverClimateOnly || outsideHuili

        addCard { column ->
            column.addView(UiKit.sectionTitle(this, "${result.cropName ?: result.varietyName ?: "未知品种"} 引种评估"))
            column.addView(
                UiKit.body(
                    this,
                    "地块：${result.plotName ?: "—"}（${result.plotRegion ?: "区域未知"} · ${Format.number(result.areaMu, 2)} 亩）",
                    R.color.text_secondary
                )
            )
            val level = when (result.verdictLevel) {
                "good" -> "good"
                "warn" -> "warn"
                "bad" -> "bad"
                else -> null
            }
            column.addView(
                UiKit.banner(
                    this,
                    listOfNotNull(result.verdict, result.grade?.let { "评级：$it" }).joinToString("｜").ifBlank { "暂无结论" },
                    level
                )
            )
            if (climateOnly) {
                column.addView(
                    UiKit.banner(
                        this,
                        "该地块不在会理市服务范围：仅气候初筛，${result.missingDataText ?: "土壤、市场、成本数据未匹配"}，不拿当地数据兜底。",
                        "warn"
                    )
                )
                if (outsideHuili && !serverClimateOnly) {
                    column.addView(
                        UiKit.body(
                            this,
                            "服务端本次未返回地域标记，本页按会理口径之外处理：市场、成本与相似产区案例不展示。",
                            R.color.warn
                        )
                    )
                }
            }
            result.note?.takeIf { it.isNotBlank() }?.let { column.addView(UiKit.body(this, it, R.color.text_secondary)) }
            result.dataQuality?.takeIf { it.isNotBlank() }?.let { column.addView(UiKit.body(this, "数据质量：$it", R.color.muted)) }
            result.climateSource?.takeIf { it.isNotBlank() }?.let { column.addView(UiKit.body(this, "气候来源：$it", R.color.muted)) }
            listOfNotNull(
                result.temperature?.let { "评估温度 ${Format.number(it, 1)}℃" },
                result.gdd10?.let { "≥10℃ 积温 ${Format.number(it, 0)}" },
                result.elevation?.let { "海拔 ${Format.number(it, 0)} m" }
            ).takeIf { it.isNotEmpty() }?.let {
                column.addView(UiKit.body(this, it.joinToString(" ｜ "), R.color.muted))
            }
            lastSpeakText = buildString {
                append("${result.cropName ?: result.varietyName}，${result.plotRegion ?: ""}地块引种评估。")
                append("${result.verdict ?: ""}。")
                if (climateOnly) append("该地块不在会理市服务范围，仅完成气候初筛，土壤、行情和成本数据未匹配。")
                result.areaAdvice?.let { append("地块建议：$it。") }
                result.riskList.orEmpty().take(2).forEach { append("风险：$it。") }
            }
        }

        result.gateItems?.takeIf { it.isNotEmpty() }?.let { items ->
            addCard { column ->
                column.addView(UiKit.sectionTitle(this, "评估门槛"))
                items.forEach { gate ->
                    val statusText = when (gate.status) {
                        "pass" -> "通过"
                        "warn" -> "注意"
                        "blocked" -> "不通过"
                        else -> gate.status ?: "—"
                    }
                    column.addView(
                        UiKit.bullet(
                            this,
                            "${gate.label ?: gate.key}：$statusText${gate.note?.let { "，$it" } ?: ""}"
                        )
                    )
                }
            }
        }

        val dimensions = result.dimensions
        if (dimensions != null) {
            addCard { column ->
                column.addView(UiKit.sectionTitle(this, "五维 + 适应性"))
                column.addView(
                    UiKit.chipGrid(
                        this,
                        if (climateOnly) {
                            listOf(
                                "气候" to Format.score(dimensions.climate),
                                "土壤" to "未匹配",
                                "市场" to "未匹配",
                                "成本" to "不参与评估",
                                "经验" to Format.score(dimensions.experience),
                                "适应" to Format.score(dimensions.adapt),
                                "抗寒" to Format.score(dimensions.cold),
                                "裂果" to Format.score(dimensions.crack)
                            )
                        } else {
                            listOf(
                                "气候" to Format.score(dimensions.climate),
                                "土壤" to Format.score(dimensions.soil),
                                "市场" to Format.score(dimensions.market),
                                "成本" to Format.score(dimensions.cost),
                                "经验" to Format.score(dimensions.experience),
                                "适应" to Format.score(dimensions.adapt),
                                "抗寒" to Format.score(dimensions.cold),
                                "裂果" to Format.score(dimensions.crack)
                            )
                        }
                    )
                )
                val notes = result.notes
                listOfNotNull(
                    notes?.climate?.let { "气候：$it" },
                    notes?.soil?.let { "土壤：$it" },
                    notes?.market?.let { "市场：$it" },
                    notes?.cost?.let { "成本：$it" },
                    notes?.experience?.let { "经验：$it" },
                    notes?.adapt?.let { "适应性：$it" },
                    notes?.cold?.let { "抗寒：$it" },
                    notes?.crack?.let { "裂果：$it" }
                ).forEach { column.addView(UiKit.bullet(this, it)) }
            }
        }

        result.areaAdvice?.takeIf { it.isNotBlank() }?.let { advice ->
            addCard { column ->
                column.addView(UiKit.sectionTitle(this, "地块建议"))
                column.addView(UiKit.body(this, advice))
            }
        }

        result.riskList?.takeIf { it.isNotEmpty() }?.let { risks ->
            addCard { column ->
                column.addView(UiKit.sectionTitle(this, "风险清单"))
                risks.forEach { column.addView(UiKit.text(this, "· $it", 13f, R.color.danger)) }
            }
        }

        result.diseasePlan?.takeIf { it.isNotEmpty() }?.let { plans ->
            addCard { column ->
                column.addView(UiKit.sectionTitle(this, "病害防治处方"))
                plans.forEach { column.addView(UiKit.bullet(this, it)) }
            }
        }

        result.candidates?.takeIf { it.isNotEmpty() }?.let { candidates ->
            addCard { column ->
                column.addView(UiKit.sectionTitle(this, "候选品种对比"))
                candidates.forEach { candidate -> renderCandidate(column, candidate) }
            }
        }

        result.varietyProfile?.let { profile ->
            addCard { column ->
                column.addView(UiKit.sectionTitle(this, "品种档案"))
                column.addView(UiKit.kv(this, "品种", profile.name ?: "—"))
                column.addView(UiKit.kv(this, "适生区", profile.zoneLabel ?: profile.suitRegion ?: "—"))
                column.addView(UiKit.kv(this, "采摘期", profile.harvestText ?: "—"))
                column.addView(UiKit.kv(this, "抗裂", profile.crackResistance ?: "—"))
                column.addView(UiKit.kv(this, "耐寒下限", profile.coldLimitTemp?.let { "${Format.number(it, 1)}℃" } ?: "—"))
                column.addView(UiKit.kv(this, "亩成本", Format.money(profile.costPerMu)))
                column.addView(UiKit.kv(this, "经验要求", profile.experienceLevel ?: "—"))
                profile.fruitChar?.takeIf { it.isNotBlank() }?.let { column.addView(UiKit.body(this, "果品特点：$it")) }
                profile.paramNote?.takeIf { it.isNotBlank() }?.let { column.addView(UiKit.body(this, it, R.color.muted)) }
            }
        }

        addCard { column ->
            column.addView(UiKit.sectionTitle(this, "病害风险（参考）"))
            val riskBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            column.addView(riskBox)
            riskBox.addView(UiKit.body(this, "加载中…", R.color.muted))
            scope.launch {
                val risk = runCatching { repo.pestRisk() }.getOrNull()
                renderPestRisk(riskBox, risk)
            }
        }

        if (!climateOnly) {
            addCard { column ->
                column.addView(UiKit.sectionTitle(this, "相似产区案例"))
                val caseBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
                column.addView(caseBox)
                caseBox.addView(UiKit.body(this, "加载中…", R.color.muted))
                scope.launch {
                    val wrapper = runCatching { repo.referenceCases("病害") }.getOrNull()
                    renderCases(caseBox, wrapper)
                }
            }
        }

        if (cards.isNotEmpty()) {
            addCard { column ->
                column.addView(UiKit.sectionTitle(this, "嫁接方案（${cards.size} 条）"))
                cards.forEach { card -> renderGraftCard(column, card) }
            }
        }
    }

    private fun renderCandidate(column: LinearLayout, candidate: GraftCandidateDto) {
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, UiKit.dp(this@GraftActivity, 6f), 0, 0)
        }
        header.addView(UiKit.text(this, candidate.name ?: "未命名", 14.5f, R.color.text_primary, true))
        if (candidate.isRequested) {
            header.addView(
                UiKit.pill(this, "本次评估").apply {
                    layoutParams = LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    ).apply { marginStart = UiKit.dp(this@GraftActivity, 6f) }
                }
            )
        }
        column.addView(header)
        column.addView(
            UiKit.body(
                this,
                listOfNotNull(candidate.verdict, candidate.grade, candidate.zoneLabel).joinToString("｜").ifBlank { "—" },
                R.color.text_secondary
            )
        )
        candidate.marketAvgPerJin?.let {
            column.addView(UiKit.body(this, "产区均价 ${Format.number(it, 2)} 元/斤", R.color.muted))
        }
        candidate.crackNote?.takeIf { it.isNotBlank() }?.let { column.addView(UiKit.body(this, it, R.color.muted)) }
        column.addView(UiKit.divider(this))
    }

    private fun renderPestRisk(box: LinearLayout, risk: PestRiskDto?) {
        box.removeAllViews()
        if (risk == null) {
            box.addView(UiKit.body(this, "暂时取不到病害风险", R.color.muted))
            return
        }
        if (risk.level.isNullOrBlank() && risk.score == null) {
            box.addView(UiKit.banner(this, "当前缺少逐日温度等输入，病害模型未启用，仅作参考。", "warn"))
            risk.message?.takeIf { it.isNotBlank() }?.let { box.addView(UiKit.body(this, it, R.color.muted)) }
            return
        }
        box.addView(UiKit.kv(this, "风险等级", risk.level ?: "—"))
        box.addView(UiKit.kv(this, "风险分值", Format.number(risk.score, 2)))
        box.addView(UiKit.kv(this, "置信度", risk.confidence ?: "—"))
        risk.relativeRiskNote?.takeIf { it.isNotBlank() }?.let { box.addView(UiKit.body(this, it, R.color.text_secondary)) }
    }

    private fun renderCases(box: LinearLayout, wrapper: ReferenceCaseWrapperDto?) {
        box.removeAllViews()
        if (wrapper == null || wrapper.references.isNullOrEmpty()) {
            box.addView(UiKit.body(this, "暂无可用参照", R.color.muted))
            return
        }
        wrapper.disclaimer?.takeIf { it.isNotBlank() }?.let { box.addView(UiKit.banner(this, it, "warn")) }
        wrapper.references.forEach { case ->
            box.addView(
                UiKit.text(
                    this,
                    listOfNotNull(case.location, case.variety, case.metric?.let { "$it：${case.value ?: "—"}" })
                        .joinToString("｜"),
                    13f,
                    R.color.text_primary,
                    true
                )
            )
            case.reason?.takeIf { it.isNotBlank() }?.let { box.addView(UiKit.body(this, it, R.color.text_secondary)) }
            case.boundaryNote?.takeIf { it.isNotBlank() }?.let { box.addView(UiKit.body(this, it, R.color.muted)) }
            box.addView(UiKit.divider(this))
        }
    }

    private fun renderGraftCard(column: LinearLayout, card: GraftCardDto) {
        column.addView(UiKit.text(this, card.title ?: card.crop ?: "嫁接方案", 14f, R.color.text_primary, true))
        column.addView(
            UiKit.body(
                this,
                listOfNotNull(
                    card.rootstock?.let { "砧木：$it" },
                    card.scion?.let { "接穗：$it" },
                    card.method?.let { "方法：$it" },
                    card.season?.let { "季节：$it" },
                    card.survivalRate?.let { "成活率：$it" }
                ).joinToString(" ｜ "),
                R.color.text_secondary
            )
        )
        card.target?.takeIf { it.isNotBlank() }?.let { column.addView(UiKit.body(this, "适用：$it")) }
        card.keyPoints?.takeIf { it.isNotBlank() }?.let { column.addView(UiKit.bullet(this, it)) }
        card.advantages?.takeIf { it.isNotBlank() }?.let { column.addView(UiKit.body(this, it, R.color.text_secondary)) }
        card.notes?.takeIf { it.isNotBlank() }?.let { column.addView(UiKit.body(this, it, R.color.muted)) }
        card.source?.takeIf { it.isNotBlank() }?.let { column.addView(UiKit.body(this, "来源：$it", R.color.muted)) }
        column.addView(UiKit.divider(this))
    }

    private fun speak() {
        if (lastSpeakText.isBlank()) {
            UiKit.toast(this, "先做一次评估再播报")
            return
        }
        tts.speak(lastSpeakText)
    }
}
