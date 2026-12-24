package com.liuzhi.android.domain.model

/**
 * 品种选择弹层条目，字段对齐后端 /api/varieties 与小程序 pages/plot/index.js。
 * 产地与成熟期未知时留空，不编造，分组会落到「未标注成熟期」。
 */
data class VarietyOption(
    val id: Long,
    val name: String,
    val origin: String = "",
    val harvestStart: Int? = null,
    val paramNote: String = ""
)
