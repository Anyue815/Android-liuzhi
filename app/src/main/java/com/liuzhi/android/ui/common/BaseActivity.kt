package com.liuzhi.android.ui.common

import android.content.Context
import android.os.Bundle
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity

/**
 * 所有页面基类：统一接入大字模式（主题层 fontScale）。
 * 成员1–5 新建 Activity 时继承本类即可自动响应「我的」页的字号开关。
 */
abstract class BaseActivity : AppCompatActivity() {

    protected val elderModeOn: Boolean get() = ElderMode.isOn(this)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(ElderMode.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}
