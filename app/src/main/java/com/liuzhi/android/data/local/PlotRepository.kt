package com.liuzhi.android.data.local

import com.liuzhi.android.domain.model.Plot

/**
 * 地块数据入口。成员1 的 ApiClient / ApiService 就绪后，
 * 由真实网络实现替换 [InMemoryPlotRepository]，页面无需改动。
 */
interface PlotRepository {
    suspend fun list(): List<Plot>
    suspend fun get(id: Long): Plot?
    suspend fun save(plot: Plot): Plot
    suspend fun delete(id: Long)
}

/**
 * 仅供 UI 开发联调的占位实现，不代表真实后端数据。
 * TODO(m1): 接入 /api/plots 后删除示例数据，改为 Retrofit + Room 缓存实现。
 */
class InMemoryPlotRepository : PlotRepository {
    private val items = mutableListOf(
        Plot(
            id = 1,
            name = "一号示范地块",
            cropName = "会理青皮软籽",
            areaMu = 3.5,
            region = "四川省凉山州会理市",
            soilType = "紫色土",
            latitude = 26.65,
            longitude = 102.25,
            plantYear = 2016,
            bagged = 1
        ),
        Plot(
            id = 2,
            name = "东坡果园",
            cropName = "突尼斯软籽",
            areaMu = 2.0,
            region = "四川省凉山州会理市",
            soilType = "砂壤土",
            latitude = 26.61,
            longitude = 102.31,
            plantYear = 2020,
            bagged = 0
        )
    )
    private var nextId = 3L

    override suspend fun list(): List<Plot> = items.toList()

    override suspend fun get(id: Long): Plot? = items.firstOrNull { it.id == id }

    override suspend fun save(plot: Plot): Plot {
        if (plot.id == null) {
            val saved = plot.copy(id = nextId++)
            items.add(0, saved)
            return saved
        }
        val index = items.indexOfFirst { it.id == plot.id }
        if (index >= 0) items[index] = plot else items.add(0, plot)
        return plot
    }

    override suspend fun delete(id: Long) {
        items.removeAll { it.id == id }
    }
}
