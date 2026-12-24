package com.liuzhi.android.ui.common

import android.content.Context
import android.util.AttributeSet
import android.widget.LinearLayout

/**
 * 1:1 正方形容器，用于地块宫格（对齐小程序 pages/plots/index.wxss 的 aspect-ratio: 1）。
 */
class SquareLinearLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        super.onMeasure(
            widthMeasureSpec,
            MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY)
        )
    }
}
