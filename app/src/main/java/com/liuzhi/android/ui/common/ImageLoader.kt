package com.liuzhi.android.ui.common

import android.graphics.Bitmap
import android.widget.ImageView
import androidx.annotation.DrawableRes
import com.liuzhi.android.R
import com.liuzhi.android.util.ImageUtils
import java.io.File

/**
 * 图片加载统一入口（占位、失败占位、圆角、长图按显示尺寸压缩）。
 *
 * TODO(m1/ui-common): 成员1 在 app/build.gradle.kts 加入 Glide 依赖后，
 * 将 load/loadLocal 内部替换为 Glide 实现，调用方签名保持不变。
 */
object ImageLoader {

    @DrawableRes
    const val DEFAULT_PLACEHOLDER = R.drawable.ic_pomegranate

    fun load(
        imageView: ImageView,
        url: String?,
        @DrawableRes placeholder: Int = DEFAULT_PLACEHOLDER,
        radiusDp: Float = 0f
    ) {
        // TODO: Glide.with(imageView).load(url).placeholder(placeholder).error(placeholder).into(imageView)
        imageView.setImageResource(placeholder)
    }

    fun loadLocal(
        imageView: ImageView,
        file: File?,
        @DrawableRes placeholder: Int = DEFAULT_PLACEHOLDER,
        radiusDp: Float = 0f
    ) {
        if (!ImageUtils.loadLocal(imageView, file, radiusDp)) {
            imageView.setImageResource(placeholder)
        }
    }
}
