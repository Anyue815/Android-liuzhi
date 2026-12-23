package com.liuzhi.android.ui.common

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.DrawableRes
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.liuzhi.android.R

/** 供成员1–5 共用的通用视图与交互组件。 */
object CommonUi {

    private const val STATE_TAG = "liuzhi_state_view"

    fun toast(context: Context, message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    /**
     * 在页面内容容器上统一渲染加载 / 空态 / 错误重试 / 无网络状态。
     * 调用方在 UiState.Content 时自行显示真实内容。
     */
    fun renderState(container: ViewGroup, state: UiState, onRetry: () -> Unit = {}) {
        var stateView = container.findViewWithTag<View>(STATE_TAG)
        if (stateView == null) {
            stateView = LayoutInflater.from(container.context)
                .inflate(R.layout.view_state, container, false)
            stateView.tag = STATE_TAG
            container.addView(stateView)
        }
        val progress = stateView.findViewById<ProgressBar>(R.id.stateProgress)
        val message = stateView.findViewById<TextView>(R.id.stateMessage)
        val retry = stateView.findViewById<Button>(R.id.stateRetry)

        when (state) {
            is UiState.Loading -> {
                stateView.visibility = View.VISIBLE
                progress.visibility = View.VISIBLE
                message.visibility = View.GONE
                retry.visibility = View.GONE
            }
            is UiState.Empty -> {
                stateView.visibility = View.VISIBLE
                progress.visibility = View.GONE
                message.visibility = View.VISIBLE
                message.text = state.message
                retry.visibility = View.GONE
            }
            is UiState.Error -> {
                stateView.visibility = View.VISIBLE
                progress.visibility = View.GONE
                message.visibility = View.VISIBLE
                message.text = state.message
                retry.visibility = View.VISIBLE
                retry.setOnClickListener { onRetry() }
            }
            UiState.Offline -> {
                stateView.visibility = View.VISIBLE
                progress.visibility = View.GONE
                message.visibility = View.VISIBLE
                message.text = "当前无网络，请检查连接后重试"
                retry.visibility = View.VISIBLE
                retry.setOnClickListener { onRetry() }
            }
            UiState.Content -> stateView.visibility = View.GONE
        }
    }

    /** 统一确认对话框；危险操作（删除、退出）用 danger=true。 */
    fun showConfirm(
        context: Context,
        title: String,
        message: String,
        confirmText: String = "确定",
        danger: Boolean = false,
        onConfirm: () -> Unit
    ) {
        MaterialAlertDialogBuilder(context)
            .setTitle(title)
            .setMessage(message)
            .setNegativeButton("取消", null)
            .setPositiveButton(confirmText) { _, _ -> onConfirm() }
            .show()
            .let { dialog ->
                if (danger) {
                    dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE)
                        ?.setTextColor(
                            androidx.core.content.ContextCompat.getColor(context, R.color.danger)
                        )
                }
            }
    }

    data class SheetAction(
        val text: String,
        @param:DrawableRes val iconRes: Int,
        @param:DrawableRes val iconBgRes: Int = R.drawable.bg_icon_green,
        val onClick: () -> Unit
    )

    /** 底部操作菜单（对齐小程序 pages/plots 的 menu-sheet）。 */
    fun showActionSheet(context: Context, title: String, actions: List<SheetAction>) {
        val dialog = BottomSheetDialog(context)
        val sheet = LayoutInflater.from(context).inflate(R.layout.view_action_sheet, null)
        sheet.findViewById<TextView>(R.id.sheetTitle).text = title
        val list = sheet.findViewById<LinearLayout>(R.id.sheetItems)
        actions.forEach { action ->
            val row = LayoutInflater.from(context)
                .inflate(R.layout.item_action_sheet, list, false)
            row.findViewById<ImageView>(R.id.actionIcon).apply {
                setImageResource(action.iconRes)
                setBackgroundResource(action.iconBgRes)
            }
            row.findViewById<TextView>(R.id.actionText).text = action.text
            row.setOnClickListener {
                dialog.dismiss()
                action.onClick()
            }
            list.addView(row)
        }
        sheet.findViewById<View>(R.id.sheetCancel).setOnClickListener { dialog.dismiss() }
        dialog.setContentView(sheet)
        dialog.show()
    }
}
