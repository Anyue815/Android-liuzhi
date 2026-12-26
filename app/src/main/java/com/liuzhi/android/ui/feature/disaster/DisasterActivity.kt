package com.liuzhi.android.ui.feature.disaster

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.liuzhi.android.R
import com.liuzhi.android.databinding.ActivityDisasterBinding

/**
 * 天气与灾害页的独立承载页。
 * 该页不在底部四入口里（对应小程序从首页/生产入口进入），
 * 用独立 Activity 承载，避免改动 MainActivity 的 show/hide 导航状态。
 */
class DisasterActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val binding = ActivityDisasterBinding.inflate(layoutInflater)
        setContentView(binding.root)
        binding.toolbar.setNavigationOnClickListener { finish() }

        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                .replace(R.id.pageContainer, DisasterFragment())
                .commit()
        }
    }
}
