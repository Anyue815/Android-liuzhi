package com.liuzhi.android.ui.common

/** 各页面统一加载状态，配合 [CommonUi.renderState] 使用。 */
sealed class UiState {
    object Loading : UiState()
    data class Empty(val message: String = "暂无数据") : UiState()
    data class Error(val message: String = "加载失败，请稍后重试") : UiState()
    object Offline : UiState()
    object Content : UiState()
}
