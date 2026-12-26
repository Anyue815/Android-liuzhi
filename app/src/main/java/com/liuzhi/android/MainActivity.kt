package com.liuzhi.android

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.liuzhi.android.databinding.ActivityMainBinding
import com.liuzhi.android.ui.feature.home.HomeFragment
import com.liuzhi.android.ui.feature.placeholder.ProfilePlaceholderFragment
import com.liuzhi.android.ui.feature.production.ProductionFragment
import com.liuzhi.android.ui.feature.tech.TechFragment

/**
 * 四入口容器：首页 / 农技 / 生产 / 我的。
 * 用 show/hide 切换已创建的 Fragment，避免每次切 tab 重建页面状态。
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        binding.bottomNav.setOnItemSelectedListener { item ->
            showTab(item.itemId)
            true
        }

        // 首次进入定位到首页；进程重建时由 FragmentManager 恢复已有实例，不再重复设置
        if (savedInstanceState == null) {
            binding.bottomNav.selectedItemId = R.id.nav_home
        }
    }

    private fun showTab(itemId: Int) {
        val tag = TAB_TAG_PREFIX + itemId
        val fm = supportFragmentManager
        val existing = fm.findFragmentByTag(tag)

        val transaction = fm.beginTransaction()
        fm.fragments.forEach { fragment ->
            if (fragment.tag != tag) transaction.hide(fragment)
        }
        if (existing == null) {
            transaction.add(R.id.fragmentContainer, createFragment(itemId), tag)
        } else {
            transaction.show(existing)
        }
        // commitNow 保证选中态与内容同帧生效，避免切 tab 时闪空白
        transaction.commitNow()
    }

    private fun createFragment(itemId: Int): Fragment = when (itemId) {
        R.id.nav_tech -> TechFragment()
        R.id.nav_production -> ProductionFragment()
        R.id.nav_profile -> ProfilePlaceholderFragment()
        // 天气与灾害为独立页面，从入口进入，暂不占 tab
        R.id.nav_home -> HomeFragment()
        else -> HomeFragment()
    }

    companion object {
        private const val TAB_TAG_PREFIX = "tab-"
    }
}
