package com.liuzhi.android.ui.common

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.ImageView
import androidx.annotation.DrawableRes
import com.liuzhi.android.R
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
        @DrawableRes placeholder: Int = DEFAULT_PLACEHOLDER
    ) {
        // TODO: Glide.with(imageView).load(url).placeholder(placeholder).error(placeholder).into(imageView)
        imageView.setImageResource(placeholder)
    }

    fun loadLocal(
        imageView: ImageView,
        file: File?,
        @DrawableRes placeholder: Int = DEFAULT_PLACEHOLDER
    ) {
        // TODO: Glide 加载本地文件并按显示尺寸压缩（长图防 OOM）
        if (file == null || !file.exists()) {
            imageView.setImageResource(placeholder)
            return
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        val target = imageView.height.takeIf { it > 0 } ?: 512
        val scale = maxOf(1, (bounds.outHeight / target).coerceAtMost(8))
        val options = BitmapFactory.Options().apply { inSampleSize = scale }
        val bitmap = BitmapFactory.decodeFile(file.path, options)
        if (bitmap != null) imageView.setImageBitmap(bitmap)
        else imageView.setImageResource(placeholder)
    }
}
