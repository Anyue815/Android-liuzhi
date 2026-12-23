package com.liuzhi.android

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.liuzhi.android.databinding.ActivityMainBinding
import com.liuzhi.android.ui.feature.plots.PlotListActivity

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        // TODO(m1): 四入口导航落地后移除该预览入口
        binding.btnPreviewPlots.setOnClickListener {
            startActivity(android.content.Intent(this, PlotListActivity::class.java))
        }
    }
}