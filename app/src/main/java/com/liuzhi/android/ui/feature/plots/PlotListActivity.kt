package com.liuzhi.android.ui.feature.plots

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridView
import android.widget.TextView
import androidx.lifecycle.lifecycleScope
import com.liuzhi.android.R
import com.liuzhi.android.data.local.PlotRepository
import com.liuzhi.android.data.local.RemotePlotRepository
import com.liuzhi.android.domain.model.Plot
import com.liuzhi.android.ui.recommend.RecommendActivity
import com.liuzhi.android.ui.common.BaseActivity
import com.liuzhi.android.ui.common.CommonUi
import com.liuzhi.android.ui.common.UiState
import com.liuzhi.android.ui.feature.plot.PlotEditActivity
import kotlinx.coroutines.launch

/** 地块列表：三列 1:1 宫格、搜索、底部菜单、带地块名的删除二次确认（对齐 pages/plots）。 */
class PlotListActivity : BaseActivity() {

    private val repository: PlotRepository by lazy { RemotePlotRepository(this) }
    private var allPlots: List<Plot> = emptyList()
    private var keyword: String = ""

    private lateinit var grid: GridView
    private lateinit var container: FrameLayout
    private lateinit var emptyText: TextView
    private lateinit var adapter: PlotTileAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_plot_list)
        findViewById<TextView>(R.id.topTitle).text = "我的地块"

        grid = findViewById(R.id.plotGrid)
        container = findViewById(R.id.plotContainer)
        emptyText = findViewById(R.id.plotEmpty)
        adapter = PlotTileAdapter()
        grid.adapter = adapter

        findViewById<EditText>(R.id.plotSearch).addTextChangedListener(object :
            android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                keyword = s?.toString()?.trim().orEmpty()
                refreshGrid()
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })

        grid.setOnItemClickListener { _, _, position, _ ->
            if (position == filteredPlots.size) {
                PlotEditActivity.start(this)
            } else {
                showPlotMenu(filteredPlots[position])
            }
        }
        grid.setOnItemLongClickListener { _, _, position, _ ->
            if (position < filteredPlots.size) {
                confirmDelete(filteredPlots[position])
                true
            } else false
        }

        load()
    }

    override fun onResume() {
        super.onResume()
        load()
    }

    private fun load() {
        lifecycleScope.launch {
            CommonUi.renderState(container, UiState.Loading)
            try {
                allPlots = repository.list()
                CommonUi.renderState(container, UiState.Content)
                refreshGrid()
            } catch (e: Exception) {
                CommonUi.renderState(container, UiState.Error("地块加载失败：${e.message ?: "请稍后重试"}")) { load() }
            }
        }
    }

    /** 空结果时仍保留「新增地块」块，只在宫格下方显示提示，与小程序一致。 */
    private fun refreshGrid() {
        adapter.notifyDataSetChanged()
        emptyText.visibility = if (filteredPlots.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun showPlotMenu(plot: Plot) {
        CommonUi.showActionSheet(
            this,
            title = plot.name,
            actions = listOf(
                CommonUi.SheetAction(
                    "编辑地块", R.drawable.ic_edit_w, R.drawable.bg_icon_blue
                ) { PlotEditActivity.start(this, plot.id) },
                CommonUi.SheetAction(
                    "品种推荐", R.drawable.ic_sprout_w, R.drawable.bg_icon_green
                ) {
                    val intent = Intent(this, RecommendActivity::class.java)
                    plot.id?.let { intent.putExtra("extra_plot_id", it) }
                    startActivity(intent)
                },
                CommonUi.SheetAction(
                    "灾害预警", R.drawable.ic_warning_w, R.drawable.bg_icon_red
                ) { toast("天气与灾害页由成员1 开发，待合流后接入") }
            )
        )
    }

    private fun confirmDelete(plot: Plot) {
        CommonUi.showConfirm(
            this,
            title = "删除地块",
            message = "确定删除「${plot.name}」这块地吗？",
            confirmText = "删除",
            danger = true
        ) {
            lifecycleScope.launch {
                try {
                    plot.id?.let { repository.delete(it) }
                    toast("已删除")
                    load()
                } catch (e: Exception) {
                    toast("删除失败：${e.message ?: "请稍后重试"}")
                }
            }
        }
    }

    private fun toast(message: String) = CommonUi.toast(applicationContext, message)

    private val filteredPlots: List<Plot>
        get() = if (keyword.isEmpty()) allPlots else allPlots.filter {
            it.name.contains(keyword, true) ||
                it.cropName.contains(keyword, true) ||
                it.region.contains(keyword, true)
        }

    private inner class PlotTileAdapter : BaseAdapter() {
        override fun getCount(): Int = filteredPlots.size + 1
        override fun getItem(position: Int): Plot? = filteredPlots.getOrNull(position)
        override fun getItemId(position: Int): Long =
            filteredPlots.getOrNull(position)?.id ?: -1L

        override fun getViewTypeCount(): Int = 2
        override fun getItemViewType(position: Int): Int =
            if (position == filteredPlots.size) 1 else 0

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val inflater = LayoutInflater.from(parent.context)
            if (position == filteredPlots.size) {
                return convertView ?: inflater.inflate(R.layout.item_plot_add, parent, false)
            }
            val view = convertView ?: inflater.inflate(R.layout.item_plot_tile, parent, false)
            val plot = filteredPlots[position]
            val area = if (plot.areaMu % 1.0 == 0.0) plot.areaMu.toLong().toString()
            else plot.areaMu.toString()
            view.findViewById<TextView>(R.id.tileName).text = plot.name
            view.findViewById<TextView>(R.id.tileInfo).text =
                "${plot.cropName.ifBlank { "未种植" }} · ${area}亩"
            view.findViewById<TextView>(R.id.tileRegion).text = plot.region
            return view
        }
    }

    companion object {
        fun start(context: Context) {
            context.startActivity(Intent(context, PlotListActivity::class.java))
        }
    }
}
