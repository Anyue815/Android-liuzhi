package com.liuzhi.android.ui.common

import android.content.Context
import android.content.res.Configuration

/**
 * 大字模式（老年农户字号开关）。
 *
 * 对齐小程序 utils/elder.js + app.wxss 的 .elder-mode：
 * - 标准档 1.0、大字档 1.3，两档通过主题层 fontScale 统一缩放，16 个页面只响应、不写死字号；
 * - 状态以本地存储为唯一权威，开关入口放在「我的」（成员3 提供入口）。
 */
object ElderMode {
    private const val PREF_NAME = "liuzhi_prefs"
    private const val KEY_ELDER_MODE = "elder_mode"
    private const val LARGE_SCALE = 1.3f

    fun isOn(context: Context): Boolean =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_ELDER_MODE, false)

    fun setMode(context: Context, on: Boolean) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ELDER_MODE, on)
            .apply()
    }

    /** 在 Activity.attachBaseContext 中调用，按当前档位包装 Configuration。 */
    fun wrap(context: Context): Context {
        val scale = if (isOn(context)) LARGE_SCALE else 1.0f
        val current = context.resources.configuration
        if (current.fontScale == scale) return context
        val config = Configuration(current).apply { fontScale = scale }
        return context.createConfigurationContext(config)
    }
}
