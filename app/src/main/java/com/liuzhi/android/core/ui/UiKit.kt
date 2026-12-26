package com.liuzhi.android.core.ui

import android.app.Activity
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.card.MaterialCardView
import com.liuzhi.android.R
import com.liuzhi.android.core.SessionStore
import com.liuzhi.android.core.net.ApiException
import com.liuzhi.android.core.net.UnauthorizedException

/**
 * 成员4 四页共用的轻量 UI 构件。成员2 的视觉组件就位后，这里只保留页面级组合。
 */
object UiKit {

    /** 让页面内容避开状态栏/导航栏/输入法（targetSdk 35+ 强制 edge-to-edge）。 */
    fun applySystemBars(view: View) {
        ViewCompat.setOnApplyWindowInsetsListener(view) { v, insets ->
            val system = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            v.setPadding(system.left, system.top, system.right, maxOf(system.bottom, ime.bottom))
            insets
        }
        ViewCompat.requestApplyInsets(view)
    }
    fun dp(context: Context, value: Float): Int =
        (value * context.resources.displayMetrics.density + 0.5f).toInt()

    fun color(context: Context, colorRes: Int): Int = ContextCompat.getColor(context, colorRes)

    fun text(
        context: Context,
        value: CharSequence,
        sizeSp: Float = 14f,
        colorRes: Int = R.color.text_primary,
        bold: Boolean = false
    ): TextView = TextView(context).apply {
        text = value
        textSize = sizeSp
        setTextColor(color(context, colorRes))
        if (bold) setTypeface(typeface, Typeface.BOLD)
        setLineSpacing(0f, 1.25f)
    }

    fun card(context: Context): MaterialCardView = MaterialCardView(context).apply {
        radius = dp(context, 14f).toFloat()
        cardElevation = 0f
        strokeWidth = dp(context, 1f)
        strokeColor = color(context, R.color.card_stroke)
        setCardBackgroundColor(color(context, R.color.card_white))
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(context, 12f) }
    }

    fun column(context: Context, paddingDp: Float = 14f): LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        val padding = dp(context, paddingDp)
        setPadding(padding, padding, padding, padding)
    }

    fun sectionTitle(context: Context, value: String): TextView =
        text(context, value, 15f, R.color.olive_green_dark, true).apply {
            setPadding(0, dp(context, 6f), 0, dp(context, 6f))
        }

    fun divider(context: Context): View = View(context).apply {
        setBackgroundColor(color(context, R.color.divider))
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            dp(context, 1f)
        ).apply {
            topMargin = dp(context, 8f)
            bottomMargin = dp(context, 8f)
        }
    }

    fun kv(context: Context, key: String, value: CharSequence): LinearLayout {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, dp(context, 3f), 0, dp(context, 3f))
        }
        val keyView = text(context, key, 13f, R.color.text_secondary).apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 0.9f)
        }
        val valueView = text(context, value, 13f, R.color.text_primary).apply {
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 2.1f)
            gravity = Gravity.END
        }
        row.addView(keyView)
        row.addView(valueView)
        return row
    }

    fun body(context: Context, value: CharSequence, colorRes: Int = R.color.text_primary): TextView =
        text(context, value, 13f, colorRes).apply {
            setPadding(0, dp(context, 4f), 0, dp(context, 2f))
        }

    fun bullet(context: Context, value: String): TextView =
        text(context, "· $value", 13f, R.color.text_primary).apply {
            setPadding(0, dp(context, 2f), 0, dp(context, 2f))
        }

    fun rounded(context: Context, fillColor: Int, radiusDp: Float): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            setColor(fillColor)
            cornerRadius = dp(context, radiusDp).toFloat()
        }

    fun pill(
        context: Context,
        value: String,
        bgColorRes: Int = R.color.chip_bg,
        textColorRes: Int = R.color.olive_green_dark
    ): TextView = text(context, value, 12f, textColorRes).apply {
        setPadding(dp(context, 8f), dp(context, 4f), dp(context, 8f), dp(context, 4f))
        background = rounded(context, color(context, bgColorRes), 9f)
    }

    fun chipGrid(context: Context, items: List<Pair<String, String>>, columns: Int = 3): LinearLayout {
        val grid = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        items.chunked(columns).forEach { chunk ->
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, dp(context, 3f), 0, dp(context, 3f))
            }
            chunk.forEach { (label, value) ->
                val cell = text(context, "$label $value", 12.5f, R.color.text_primary).apply {
                    gravity = Gravity.CENTER
                    setPadding(dp(context, 6f), dp(context, 6f), dp(context, 6f), dp(context, 6f))
                    background = rounded(context, color(context, R.color.chip_bg), 9f)
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        1f
                    ).apply { marginEnd = dp(context, 6f) }
                }
                row.addView(cell)
            }
            while (row.childCount < columns) {
                row.addView(View(context).apply {
                    layoutParams = LinearLayout.LayoutParams(0, 1, 1f)
                })
            }
            grid.addView(row)
        }
        return grid
    }

    fun input(context: Context, hint: String, value: String = "", number: Boolean = false): EditText =
        EditText(context).apply {
            this.hint = hint
            setText(value)
            textSize = 14f
            setSingleLine(true)
            if (number) inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            setPadding(dp(context, 10f), dp(context, 8f), dp(context, 10f), dp(context, 8f))
        }

    fun button(context: Context, label: String, primary: Boolean = true): TextView =
        text(
            context,
            label,
            14f,
            if (primary) R.color.card_white else R.color.olive_green_dark,
            true
        ).apply {
            gravity = Gravity.CENTER
            setPadding(dp(context, 12f), dp(context, 10f), dp(context, 12f), dp(context, 10f))
            background = if (primary) {
                rounded(context, color(context, R.color.olive_green), 11f)
            } else {
                rounded(context, color(context, R.color.chip_bg), 11f)
            }
        }

    fun banner(context: Context, value: String, level: String?): TextView {
        val bg = when (level) {
            "bad" -> R.color.banner_bad_bg
            "warn" -> R.color.banner_warn_bg
            else -> R.color.banner_good_bg
        }
        val fg = when (level) {
            "bad" -> R.color.danger
            "warn" -> R.color.warn
            else -> R.color.good
        }
        return text(context, value, 13f, fg).apply {
            setPadding(dp(context, 10f), dp(context, 8f), dp(context, 10f), dp(context, 8f))
            background = rounded(context, color(context, bg), 10f)
            setLineSpacing(0f, 1.3f)
        }
    }

    fun toast(context: Context, message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    fun loading(activity: Activity, message: String): AlertDialog {
        val row = LinearLayout(activity).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val padding = dp(activity, 18f)
            setPadding(padding, padding, padding, padding)
        }
        row.addView(ProgressBar(activity))
        row.addView(text(activity, "  $message", 14f, R.color.text_primary))
        return AlertDialog.Builder(activity)
            .setCancelable(false)
            .setView(row)
            .create()
    }

    fun confirm(context: Context, title: String, message: String, onConfirm: () -> Unit) {
        AlertDialog.Builder(context)
            .setTitle(title)
            .setMessage(message)
            .setNegativeButton("取消", null)
            .setPositiveButton("确定") { _, _ -> onConfirm() }
            .show()
    }

    fun singleChoice(
        context: Context,
        title: String,
        options: List<String>,
        checkedIndex: Int,
        onPick: (Int) -> Unit
    ) {
        AlertDialog.Builder(context)
            .setTitle(title)
            .setSingleChoiceItems(options.toTypedArray(), checkedIndex) { dialog, which ->
                onPick(which)
                dialog.dismiss()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    fun errorText(error: Throwable): String = when (error) {
        is UnauthorizedException -> "登录已过期，请重新登录"
        is ApiException -> error.message
        else -> error.message ?: "操作失败，请稍后重试"
    }

    fun handleError(activity: Activity, error: Throwable) {
        if (error is UnauthorizedException) {
            SessionStore.clear(activity)
            toast(activity, "登录已过期，请重新登录")
            return
        }
        toast(activity, errorText(error))
    }
}
