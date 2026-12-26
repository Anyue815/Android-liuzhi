package com.liuzhi.android.data.dto

data class ChatTurnDto(
    val role: String,
    val text: String
)

data class ChatImageDto(
    val name: String? = null,
    val score: Double? = null,
    val recognized: Boolean? = null,
    val variety: String? = null,
    val base64: String? = null,
    val mime: String? = null
)

data class ChatMetaDto(
    val source: String? = null,
    val route: String? = null,
    val refs: List<ChatRefDto>? = null,
    val risk: String? = null,
    val rewritten: Boolean? = null,
    val searchQuery: String? = null
)

data class ChatRefDto(
    val table: String? = null,
    val title: String? = null,
    val chunkId: String? = null,
    val score: Double? = null,
    val source: String? = null,
    val text: String? = null
)
