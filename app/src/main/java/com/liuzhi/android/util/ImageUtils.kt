package com.liuzhi.android.util

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.widget.ImageView
import java.io.File
import kotlin.math.max
import kotlin.math.min

/**
 * 图片工具（成员2 维护）：按显示尺寸采样压缩、圆角裁剪、内存缓存。
 * 对齐小程序 utils/img-local.js 的本地图缓存与 pages 的圆角卡片，不依赖 Glide 依赖。
 */
object ImageUtils {

    // capacity 单位为 KB（与 sizeOf 一致），取堆内存的 1/8
    private val cache = object : android.util.LruCache<String, Bitmap>((Runtime.getRuntime().maxMemory() / 8 / 1024).toInt()) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    fun loadLocal(imageView: ImageView, file: File?, radiusDp: Float = 0f): Boolean {
        if (file == null || !file.exists()) return false
        val targetHeight = imageView.height.takeIf { it > 0 } ?: (imageView.layoutParams?.height ?: 0)
        val targetWidth = imageView.width.takeIf { it > 0 } ?: (imageView.layoutParams?.width ?: 0)
        val key = "${file.absolutePath}:$targetWidth:$targetHeight:$radiusDp"
        val cached = cache.get(key)
        if (cached != null) {
            imageView.setImageBitmap(cached)
            return true
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return false

        val reqW = targetWidth.takeIf { it > 0 } ?: bounds.outWidth
        val reqH = targetHeight.takeIf { it > 0 } ?: bounds.outHeight
        val ratio = max(bounds.outWidth / reqW.toFloat(), bounds.outHeight / reqH.toFloat())
        val sample = max(1, min(8, ratio.toInt()))
        val decoded = BitmapFactory.decodeFile(
            file.path,
            BitmapFactory.Options().apply { inSampleSize = sample }
        ) ?: return false
        val bitmap = if (radiusDp > 0) round(decoded, radiusDp * imageView.resources.displayMetrics.density) else decoded
        cache.put(key, bitmap)
        imageView.setImageBitmap(bitmap)
        return true
    }

    /** 圆角裁剪，长图/大图只保留可见尺寸，避免 OOM。 */
    fun round(source: Bitmap, radiusPx: Float): Bitmap {
        val radius = min(radiusPx, min(source.width, source.height) / 2f)
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(source, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(RectF(0f, 0f, source.width.toFloat(), source.height.toFloat()), radius, radius, paint)
        if (source !== out) source.recycle()
        return out
    }
}
