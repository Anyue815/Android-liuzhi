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
import com.liuzhi.android.data.local.PreviewVarietyCatalog
import com.liuzhi.android.data.local.VarietyCatalog
import com.liuzhi.android.domain.model.Plot
import com.liuzhi.android.domain.model.VarietyOption
import com.liuzhi.android.ui.common.BaseActivity
import com.liuzhi.android.ui.common.CommonUi
import com.liuzhi.android.util.LocationHelper
import kotlinx.coroutines.launch
import java.util.Calendar

/** 地块详情/编辑：照搬小程序 pages/plot 的字段、口径与交互。 */
class PlotEditActivity : BaseActivity() {

    private val repository: PlotRepository = InMemoryPlotRepository()
    private val varietyCatalog: VarietyCatalog by lazy {
        PreviewVarietyCatalog(resources.getStringArray(R.array.preview_varieties).toList())
    }
    private var editId: Long? = null
    private var baggedIndex = 0 // 0 未设置，1 套袋，2 未套袋
    private var locMode = "profile" // profile / gps / custom
    private var latitude: Double? = null
    private var longitude: Double? = null
    private var region: String = ""
    private var selectedVariety: VarietyOption? = null
    private var varieties: List<VarietyOption> = emptyList()

    private lateinit var soilTypes: Array<String>
    private lateinit var scroll: ScrollView
    private lateinit var fieldName: EditText
    private lateinit var varietyPicker: View
    private lateinit var varietyPickerText: TextView
    private lateinit var fieldCropName: EditText
    private lateinit var fieldArea: EditText
    private lateinit var fieldYear: EditText
    private lateinit var yearTip: TextView
    private lateinit var fieldSoil: AutoCompleteTextView
    private lateinit var customLocGroup: LinearLayout
    private lateinit var fieldAddress: EditText
    private lateinit var addressResult: TextView
    private lateinit var locTip: TextView

    private val currentYear = Calendar.getInstance().get(Calendar.YEAR)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_plot_edit)
        editId = intent.getLongExtraOrNull(EXTRA_PLOT_ID)

        soilTypes = resources.getStringArray(R.array.soil_types)

        scroll = findViewById(R.id.plotEditScroll)
        fieldName = findViewById(R.id.fieldName)
        varietyPicker = findViewById(R.id.varietyPicker)
        varietyPickerText = findViewById(R.id.varietyPickerText)
        fieldCropName = findViewById(R.id.fieldCropName)
        fieldArea = findViewById(R.id.fieldArea)
        fieldYear = findViewById(R.id.fieldYear)
        yearTip = findViewById(R.id.yearTip)
        fieldSoil = findViewById(R.id.fieldSoil)
        customLocGroup = findViewById(R.id.customLocGroup)
        fieldAddress = findViewById(R.id.fieldAddress)
        addressResult = findViewById(R.id.addressResult)
        locTip = findViewById(R.id.locTip)

        val heading = if (editId == null) "新增地块" else "编辑地块"
        findViewById<TextView>(R.id.topTitle).text = heading
        findViewById<TextView>(R.id.editHeading).text = heading
        findViewById<View>(R.id.topBack).apply {
            visibility = View.VISIBLE
            setOnClickListener { finish() }
        }

        fieldSoil.setAdapter(
            ArrayAdapter(this, android.R.layout.simple_dropdown_item_1line, soilTypes)
        )

        varietyPicker.setOnClickListener { showVarietySheet() }
        findViewById<View>(R.id.btnCamera).setOnClickListener { recognitionHint("拍照识别") }
        findViewById<View>(R.id.btnAlbum).setOnClickListener { recognitionHint("相册识别") }
        findViewById<View>(R.id.btnVoice).setOnClickListener { recognitionHint("语音录入") }

        // 手填品种名时解除与品种库的绑定，避免 id 与文本不一致（对齐小程序 input）
        fieldCropName.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                clearSelectedVariety()
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })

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
            val addr = fieldAddress.text.toString().trim()
            if (addr.isEmpty()) {
                toast("请输入地址")
                return@setOnClickListener
            }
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

        lifecycleScope.launch {
            varieties = varietyCatalog.list()
            editId?.let { load(it) }
        }
    }

    private fun load(id: Long) {
        lifecycleScope.launch {
            val plot = repository.get(id) ?: return@launch
            fieldName.setText(plot.name)
            fieldCropName.setText(plot.cropName)
            fieldArea.setText(if (plot.areaMu > 0) formatArea(plot.areaMu) else "")
            fieldYear.setText(plot.plantYear?.toString().orEmpty())
            fieldSoil.setText(plot.soilType.orEmpty())
            latitude = plot.latitude
            longitude = plot.longitude
            region = plot.region
            plot.varietyId?.let { vid -> varieties.firstOrNull { it.id == vid }?.let { setSelectedVariety(it) } }
            setBaggedIndex(if (plot.bagged == null) 0 else if (plot.bagged == 1) 1 else 2)
            if (plot.region.isNotBlank()) {
                setLocMode("custom")
                fieldAddress.setText(plot.region)
            }
            showLocTip(
                if (latitude != null && longitude != null) {
                    "当前位置：${String.format("%.4f", latitude)}, ${String.format("%.4f", longitude)}"
                } else {
                    "暂未设置位置"
                }
            )
        }
    }

    private fun formatArea(value: Double): String =
        if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()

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
        // 切到手动输地址时，把当前区域回填进输入框，避免编辑已有地块时显示空白
        if (mode == "custom" && fieldAddress.text.toString().isBlank() && region.isNotBlank()) {
            fieldAddress.setText(region)
        }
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
        addressResult.visibility = View.GONE
        if (mode == "gps") useGps()
    }

    /** 当前 GPS 定位，权限被拒时引导手动输地址（对齐小程序 useGps）。 */
    private fun useGps() {
        if (!LocationHelper.hasPermission(this)) {
            LocationHelper.requestPermission(this)
            return
        }
        LocationHelper.currentLocation(this) { location ->
            if (location == null) {
                showLocTip("GPS 定位失败，可手动输地址")
                return@currentLocation
            }
            latitude = location.latitude
            longitude = location.longitude
            showLocTip(
                "GPS位置：${String.format("%.4f", location.latitude)}, " +
                    "${String.format("%.4f", location.longitude)}"
            )
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        LocationHelper.handlePermissionResult(
            requestCode,
            grantResults,
            onGranted = { useGps() },
            onDenied = {
                LocationHelper.deniedDialog(this) {
                    setLocMode("custom")
                    showLocTip("已切换手动输地址")
                }
            }
        )
    }

    private fun showLocTip(message: String) {
        locTip.text = message
        locTip.visibility = View.VISIBLE
    }

    /** 品种选择弹层：按成熟月分组、搜索名称/产地/别名、空结果可转手填（对齐小程序）。 */
    private fun showVarietySheet() {
        val dialog = BottomSheetDialog(this)
        val view = LayoutInflater.from(this).inflate(R.layout.dialog_variety_picker, null)
        val search = view.findViewById<EditText>(R.id.varietySearch)
        val clear = view.findViewById<View>(R.id.varietySearchClear)
        val list = view.findViewById<ListView>(R.id.varietyList)
        val empty = view.findViewById<View>(R.id.varietyEmpty)
        val emptyText = view.findViewById<TextView>(R.id.varietyEmptyText)
        val manualInput = view.findViewById<View>(R.id.varietyManualInput)
        val foot = view.findViewById<TextView>(R.id.varietyFoot)
        val confirm = view.findViewById<TextView>(R.id.varietyConfirm)

        var keyword = ""
        var pending: VarietyOption? = selectedVariety
        var rows: List<Any> = emptyList()

        fun updateFoot() {
            foot.text = pending?.let { "已选：${it.name}" } ?: "未选择"
            confirm.setBackgroundColor(
                androidx.core.content.ContextCompat.getColor(
                    this,
                    if (pending != null) R.color.form_green else R.color.form_stroke
                )
            )
        }

        val adapter = object : BaseAdapter() {
            override fun getCount(): Int = rows.size
            override fun getItem(position: Int): Any = rows[position]
            override fun getItemId(position: Int): Long = position.toLong()
            override fun getViewTypeCount(): Int = 2
            override fun getItemViewType(position: Int): Int =
                if (rows[position] is String) 0 else 1

            override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                val item = rows[position]
                if (item is String) {
                    val header = convertView ?: LayoutInflater.from(parent.context)
                        .inflate(R.layout.item_variety_group, parent, false)
                    header.findViewById<TextView>(R.id.varietyGroupTitle).text = item
                    return header
                }
                val v = item as VarietyOption
                val row = convertView ?: LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_variety_row, parent, false)
                row.findViewById<TextView>(R.id.varietyRowName).text = v.name
                row.findViewById<TextView>(R.id.varietyRowSub).apply {
                    if (v.origin.isNotBlank()) {
                        text = v.origin
                        visibility = View.VISIBLE
                    } else {
                        visibility = View.GONE
                    }
                }
                val on = pending?.id == v.id
                row.findViewById<ImageView>(R.id.varietyRowCheck).visibility =
                    if (on) View.VISIBLE else View.GONE
                row.setBackgroundColor(
                    androidx.core.content.ContextCompat.getColor(
                        parent.context,
                        if (on) R.color.form_green_bg else R.color.card_background
                    )
                )
                row.setOnClickListener {
                    pending = v
                    updateFoot()
                    notifyDataSetChanged()
                }
                return row
            }
        }

        fun refresh() {
            val k = keyword.trim().lowercase()
            val filtered = if (k.isEmpty()) varieties else varieties.filter {
                it.name.lowercase().contains(k) ||
                    it.origin.lowercase().contains(k) ||
                    it.paramNote.lowercase().contains(k)
            }
            val buckets = LinkedHashMap<String, MutableList<VarietyOption>>()
            filtered.forEach { v ->
                val key = v.harvestStart?.let { "${it} 月成熟 · " } ?: "未标注成熟期 · "
                buckets.getOrPut(key) { mutableListOf() }.add(v)
            }
            rows = buckets.flatMap { (title, items) ->
                listOf<Any>("$title${items.size} 个") + items
            }
            val noResult = filtered.isEmpty()
            list.visibility = if (noResult) View.GONE else View.VISIBLE
            empty.visibility = if (noResult) View.VISIBLE else View.GONE
            emptyText.text = if (keyword.isNotBlank()) "没有匹配的品种" else "品种库暂无可用品种"
            manualInput.visibility = if (keyword.isNotBlank()) View.VISIBLE else View.GONE
            clear.visibility = if (keyword.isNotBlank()) View.VISIBLE else View.GONE
            adapter.notifyDataSetChanged()
        }

        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                keyword = s?.toString().orEmpty()
                refresh()
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
        clear.setOnClickListener { search.setText("") }
        manualInput.setOnClickListener {
            dialog.dismiss()
            fieldCropName.requestFocus()
        }
        list.adapter = adapter
        updateFoot()
        refresh()
        view.findViewById<View>(R.id.varietyCancel).setOnClickListener { dialog.dismiss() }
        confirm.setOnClickListener {
            val v = pending
            if (v == null) {
                toast("请先选择品种")
                return@setOnClickListener
            }
            fieldCropName.setText(v.name)
            setSelectedVariety(v)
            dialog.dismiss()
        }
        dialog.setContentView(view)
        dialog.show()
    }

    private fun setSelectedVariety(v: VarietyOption) {
        selectedVariety = v
        varietyPickerText.text = v.name
        varietyPickerText.setTextColor(
            androidx.core.content.ContextCompat.getColor(this, R.color.form_text)
        )
    }

    private fun clearSelectedVariety() {
        if (selectedVariety == null) return
        selectedVariety = null
        varietyPickerText.text = "未选择（点此从品种库选择）"
        varietyPickerText.setTextColor(
            androidx.core.content.ContextCompat.getColor(this, R.color.form_placeholder)
        )
    }

    private fun resolvedRegion(): String = when (locMode) {
        "custom" -> fieldAddress.text.toString().trim()
        "profile" -> region // TODO(m3): 从 /api/profile 读取 homeRegion 与 home_lat/home_lng
        "gps" -> region     // TODO(m2): 接入 FusedLocationProvider + 地理编码
        else -> ""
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
        val resolved = resolvedRegion()
        if (resolved.isBlank()) {
            setLocMode("custom")
            showLocTip("请填写所在区域")
            fieldAddress.requestFocus()
            return false
        }
        val soil = fieldSoil.text.toString().trim()
        if (soil.isNotEmpty() && soil !in soilTypes) {
            fieldSoil.error = "土壤类型：${soilTypes.joinToString("/")}"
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
            (kotlin.math.abs(latitude!!) > 90 || kotlin.math.abs(longitude!!) > 180 ||
                (kotlin.math.abs(latitude!!) < 1e-9 && kotlin.math.abs(longitude!!) < 1e-9))
        ) {
            showLocTip("位置坐标无效，可修正或留空暂不设置")
            return false
        }
        return true
    }

    private fun submit() {
        if (!validate()) return
        val plot = Plot(
            id = editId,
            name = fieldName.text.toString().trim(),
            cropName = fieldCropName.text.toString().trim(),
            areaMu = fieldArea.text.toString().trim().toDouble(),
            region = resolvedRegion(),
            soilType = fieldSoil.text.toString().trim().ifBlank { null },
            latitude = latitude,
            longitude = longitude,
            // TODO(m5): 品种库接口就绪后使用真实品种 ID；当前为 UI 预览序号
            varietyId = selectedVariety?.id,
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
                CommonUi.toast(this@PlotEditActivity, if (editId == null) "保存成功" else "已保存修改")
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
