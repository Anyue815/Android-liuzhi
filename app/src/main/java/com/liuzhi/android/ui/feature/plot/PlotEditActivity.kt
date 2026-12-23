package com.liuzhi.android.ui.feature.plot

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.ScrollView
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.liuzhi.android.R
import com.liuzhi.android.data.local.InMemoryPlotRepository
import com.liuzhi.android.data.local.PlotRepository
import com.liuzhi.android.domain.model.Plot
import com.liuzhi.android.ui.common.BaseActivity
import com.liuzhi.android.ui.common.CommonUi
import kotlinx.coroutines.launch
import java.util.Calendar

/** 地块详情/编辑：照搬小程序 pages/plot 的字段、口径与交互。 */
class PlotEditActivity : BaseActivity() {

    private val repository: PlotRepository = InMemoryPlotRepository()
    private var editId: Long? = null
    private var baggedIndex = 0 // 0 未设置，1 套袋，2 未套袋
    private var locMode = "profile" // profile / gps / custom
    private var latitude: Double? = null
    private var longitude: Double? = null
    private var selectedVariety: String? = null
    private var varieties: List<String> = emptyList()

    private lateinit var soilTypes: Array<String>
    private lateinit var scroll: ScrollView
    private lateinit var fieldName: EditText
    private lateinit var varietyPicker: TextView
    private lateinit var fieldCropName: EditText
    private lateinit var fieldArea: EditText
    private lateinit var fieldYear: EditText
    private lateinit var yearTip: TextView
    private lateinit var fieldSoil: AutoCompleteTextView
    private lateinit var customLocGroup: LinearLayout
    private lateinit var fieldAddress: EditText
    private lateinit var locTip: TextView

    private val currentYear = Calendar.getInstance().get(Calendar.YEAR)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_plot_edit)
        editId = intent.getLongExtraOrNull(EXTRA_PLOT_ID)

        soilTypes = resources.getStringArray(R.array.soil_types)
        varieties = resources.getStringArray(R.array.preview_varieties).toList()

        scroll = findViewById(R.id.plotEditScroll)
        fieldName = findViewById(R.id.fieldName)
        varietyPicker = findViewById(R.id.varietyPicker)
        fieldCropName = findViewById(R.id.fieldCropName)
        fieldArea = findViewById(R.id.fieldArea)
        fieldYear = findViewById(R.id.fieldYear)
        yearTip = findViewById(R.id.yearTip)
        fieldSoil = findViewById(R.id.fieldSoil)
        customLocGroup = findViewById(R.id.customLocGroup)
        fieldAddress = findViewById(R.id.fieldAddress)
        locTip = findViewById(R.id.locTip)

        findViewById<TextView>(R.id.topTitle).text =
            if (editId == null) "新增地块" else "编辑地块"
        findViewById<View>(R.id.topBack).visibility = View.VISIBLE
        findViewById<View>(R.id.editHeading).visibility = View.GONE

        fieldSoil.setAdapter(
            ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, soilTypes)
        )

        varietyPicker.setOnClickListener { showVarietySheet() }
        findViewById<View>(R.id.btnCamera).setOnClickListener { recognitionHint("拍照识别") }
        findViewById<View>(R.id.btnAlbum).setOnClickListener { recognitionHint("相册识别") }
        findViewById<View>(R.id.btnVoice).setOnClickListener { recognitionHint("语音录入") }

        findViewById<View>(R.id.chipYoung).setOnClickListener { quickYear(2) }
        findViewById<View>(R.id.chipMature).setOnClickListener { quickYear(6) }
        findViewById<View>(R.id.chipOld).setOnClickListener { quickYear(12) }
        fieldYear.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                yearTip.visibility = View.GONE
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })

        findViewById<View>(R.id.segUnset).setOnClickListener { setBaggedIndex(0) }
        findViewById<View>(R.id.segBagged).setOnClickListener { setBaggedIndex(1) }
        findViewById<View>(R.id.segUnbagged).setOnClickListener { setBaggedIndex(2) }
        setBaggedIndex(0)

        findViewById<View>(R.id.locProfile).setOnClickListener { setLocMode("profile") }
        findViewById<View>(R.id.locGps).setOnClickListener { setLocMode("gps") }
        findViewById<View>(R.id.locCustom).setOnClickListener { setLocMode("custom") }
        setLocMode("profile")
        findViewById<View>(R.id.btnGeocode).setOnClickListener {
            CommonUi.showConfirm(
                this,
                "地址解析",
                "地理编码接口 /api/weather/geocode 由成员1 维护，待网络层接入后启用。当前可先手动填写所在区域。",
                confirmText = "知道了"
            ) {}
        }

        listOf(fieldName, fieldCropName, fieldArea, fieldYear, fieldSoil, fieldAddress)
            .forEach { field ->
                field.setOnFocusChangeListener { v, hasFocus ->
                    if (hasFocus) scroll.post { scroll.smoothScrollTo(0, v.bottom + 160) }
                }
            }

        findViewById<View>(R.id.btnSave).setOnClickListener { submit() }

        editId?.let { load(it) }
    }

    private fun load(id: Long) {
        lifecycleScope.launch {
            val plot = repository.get(id) ?: return@launch
            fieldName.setText(plot.name)
            fieldCropName.setText(plot.cropName)
            fieldArea.setText(if (plot.areaMu > 0) plot.areaMu.toString() else "")
            fieldYear.setText(plot.plantYear?.toString().orEmpty())
            fieldSoil.setText(plot.soilType.orEmpty())
            latitude = plot.latitude
            longitude = plot.longitude
            plot.varietyId?.let { vid ->
                varieties.getOrNull(vid.toInt() - 1)?.let { setSelectedVariety(it) }
            }
            setBaggedIndex(if (plot.bagged == null) 0 else if (plot.bagged == 1) 1 else 2)
            if (plot.region.isNotBlank()) {
                setLocMode("custom")
                fieldAddress.setText(plot.region)
            }
        }
    }

    private fun recognitionHint(feature: String) {
        CommonUi.toast(this, "$feature 入口已就位，待成员1 网络层与识别接口接入后启用")
    }

    private fun toast(message: String) = CommonUi.toast(this, message)

    private fun quickYear(age: Int) {
        val y = currentYear - age
        fieldYear.setText(y.toString())
        yearTip.text = "已按估算填写 $y 年，可改成精确年份"
        yearTip.visibility = View.VISIBLE
    }

    private fun setBaggedIndex(index: Int) {
        baggedIndex = index
        val ids = arrayOf(R.id.segUnset, R.id.segBagged, R.id.segUnbagged)
        ids.forEachIndexed { idx, id ->
            findViewById<TextView>(id).apply {
                val on = idx == index
                setBackgroundColor(
                    androidx.core.content.ContextCompat.getColor(
                        this@PlotEditActivity,
                        if (on) R.color.form_green else R.color.card_background
                    )
                )
                setTextColor(
                    androidx.core.content.ContextCompat.getColor(
                        this@PlotEditActivity,
                        if (on) android.R.color.white else R.color.form_text
                    )
                )
            }
        }
    }

    private fun setLocMode(mode: String) {
        locMode = mode
        customLocGroup.visibility = if (mode == "custom") View.VISIBLE else View.GONE
        val modes = mapOf(
            "profile" to R.id.locProfile,
            "gps" to R.id.locGps,
            "custom" to R.id.locCustom
        )
        modes.forEach { (key, id) ->
            findViewById<LinearLayout>(id).setBackgroundColor(
                androidx.core.content.ContextCompat.getColor(
                    this,
                    if (key == mode) R.color.form_green_bg else R.color.card_background
                )
            )
        }
        locTip.visibility = View.GONE
    }

    private fun showVarietySheet() {
        val dialog = BottomSheetDialog(this)
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_variety_picker, null)
        val search = view.findViewById<EditText>(R.id.varietySearch)
        val list = view.findViewById<ListView>(R.id.varietyList)
        val empty = view.findViewById<TextView>(R.id.varietyEmpty)
        val foot = view.findViewById<TextView>(R.id.varietyFoot)
        var filtered = varieties.toList()
        var pending = selectedVariety
        fun updateFoot() {
            foot.text = pending?.let { "已选：$it" } ?: "未选择"
        }
        val adapter = object : BaseAdapter() {
            override fun getCount(): Int = filtered.size
            override fun getItem(position: Int): String = filtered[position]
            override fun getItemId(position: Int): Long = position.toLong()
            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val row = convertView ?: LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_variety_row, parent, false)
                val item = filtered[position]
                row.findViewById<TextView>(R.id.varietyRowName).text = item
                row.findViewById<ImageView>(R.id.varietyRowCheck).visibility =
                    if (item == pending) View.VISIBLE else View.GONE
                row.setBackgroundColor(
                    androidx.core.content.ContextCompat.getColor(
                        parent.context,
                        if (item == pending) R.color.form_green_bg else R.color.card_background
                    )
                )
                row.setOnClickListener {
                    pending = item
                    updateFoot()
                    notifyDataSetChanged()
                }
                return row
            }
        }
        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val kw = s?.toString()?.trim().orEmpty()
                filtered = if (kw.isEmpty()) varieties.toList()
                else varieties.filter { it.contains(kw, true) }
                empty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
                list.visibility = if (filtered.isEmpty()) View.GONE else View.VISIBLE
                adapter.notifyDataSetChanged()
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
        list.adapter = adapter
        updateFoot()
        view.findViewById<View>(R.id.varietyCancel).setOnClickListener { dialog.dismiss() }
        view.findViewById<View>(R.id.varietyConfirm).setOnClickListener {
            if (pending != null) setSelectedVariety(pending!!)
            dialog.dismiss()
        }
        dialog.setContentView(view)
        dialog.show()
    }

    private fun setSelectedVariety(name: String) {
        selectedVariety = name
        varietyPicker.text = name
        varietyPicker.setTextColor(
            androidx.core.content.ContextCompat.getColor(this, R.color.form_text)
        )
    }

    private fun resolvedRegion(): String? = when (locMode) {
        "custom" -> fieldAddress.text.toString().trim().ifBlank { null }
        "profile" -> null // TODO(m3): 接入 /api/profile 的 homeRegion
        "gps" -> null     // TODO(m2): 接入 FusedLocationProvider + 地理编码
        else -> null
    }

    private fun validate(): Boolean {
        val name = fieldName.text.toString().trim()
        if (name.isEmpty()) {
            fieldName.error = "请填写地块名称"
            fieldName.requestFocus()
            return false
        }
        val area = fieldArea.text.toString().trim().toDoubleOrNull()
        if (area == null || area < 0.01 || area > 1000.0) {
            fieldArea.error = "请填写有效面积（0.01～1000 亩）"
            fieldArea.requestFocus()
            return false
        }
        val region = resolvedRegion()
        if (region.isNullOrBlank()) {
            locTip.text = "当前位置来源暂未接入，请切换「手动输地址」填写所在区域"
            locTip.visibility = View.VISIBLE
            setLocMode("custom")
            return false
        }
        val soil = fieldSoil.text.toString().trim()
        if (soil.isNotEmpty() && soil !in soilTypes) {
            fieldSoil.error = "土壤类型请选择：${soilTypes.joinToString("/")}"
            fieldSoil.requestFocus()
            return false
        }
        val yearStr = fieldYear.text.toString().trim()
        if (yearStr.isNotEmpty()) {
            val y = yearStr.toIntOrNull()
            if (yearStr.length != 4 || y == null || y < 1900 || y > currentYear) {
                fieldYear.error = "定植年份需在 1900–$currentYear 之间"
                fieldYear.requestFocus()
                return false
            }
        }
        if (latitude != null && longitude != null &&
            (kotlin.math.abs(latitude!!) > 90 || kotlin.math.abs(longitude!!) > 180)
        ) {
            locTip.text = "位置坐标无效，可修正或留空暂不设置"
            locTip.visibility = View.VISIBLE
            return false
        }
        return true
    }

    private fun submit() {
        if (!validate()) return
        val plot = Plot(
            id = editId,
            name = fieldName.text.toString().trim(),
            cropName = fieldCropName.text.toString().trim().ifBlank { selectedVariety.orEmpty() },
            areaMu = fieldArea.text.toString().trim().toDouble(),
            region = resolvedRegion().orEmpty(),
            soilType = fieldSoil.text.toString().trim().ifBlank { null },
            latitude = latitude,
            longitude = longitude,
            // TODO(m5): 品种库接口就绪后改为真实品种 ID；当前为 UI 预览序号
            varietyId = selectedVariety?.let { varieties.indexOf(it) + 1 }
                ?.takeIf { it > 0 }?.toLong(),
            plantYear = fieldYear.text.toString().trim().toIntOrNull(),
            bagged = when (baggedIndex) {
                1 -> 1
                2 -> 0
                else -> null
            }
        )
        lifecycleScope.launch {
            try {
                repository.save(plot)
                CommonUi.toast(this@PlotEditActivity, "保存成功")
                setResult(Activity.RESULT_OK)
                finish()
            } catch (e: Exception) {
                // 保存失败保留已填内容，不清空表单
                CommonUi.toast(
                    this@PlotEditActivity,
                    "保存失败：${e.message ?: "请稍后重试"}"
                )
            }
        }
    }

    private fun Intent.getLongExtraOrNull(key: String): Long? {
        val value = getLongExtra(key, -1L)
        return if (value > 0) value else null
    }

    companion object {
        private const val EXTRA_PLOT_ID = "extra_plot_id"

        fun start(context: Context, plotId: Long? = null) {
            val intent = Intent(context, PlotEditActivity::class.java)
            if (plotId != null) intent.putExtra(EXTRA_PLOT_ID, plotId)
            context.startActivity(intent)
        }
    }
}
