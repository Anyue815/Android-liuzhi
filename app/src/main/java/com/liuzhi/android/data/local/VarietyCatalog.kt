package com.liuzhi.android.data.local

import com.liuzhi.android.domain.model.VarietyOption

/**
 * 品种选择弹层的数据入口。
 *
 * TODO(m5): 成员5 的 /api/varieties 接口就绪后，由真实网络实现替换 [PreviewVarietyCatalog]，
 * 页面无需改动。未知字段（产地、成熟期）保持留空，不编造数据。
 */
interface VarietyCatalog {
    suspend fun list(): List<VarietyOption>
}

/** 仅供 UI 开发联调的占位实现，不代表真实品种库数据。 */
class PreviewVarietyCatalog(
    private val names: List<String>
) : VarietyCatalog {
    override suspend fun list(): List<VarietyOption> =
        names.mapIndexed { index, name ->
            VarietyOption(id = index + 1L, name = name)
        }
}
