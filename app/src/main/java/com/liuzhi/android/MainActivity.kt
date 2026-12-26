package com.liuzhi.android

import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.liuzhi.android.core.AppConfig
import com.liuzhi.android.core.SessionStore
import com.liuzhi.android.core.ui.UiKit
import com.liuzhi.android.data.repo.CommonRepo
import com.liuzhi.android.databinding.ActivityMainBinding
import com.liuzhi.android.ui.chat.ChatActivity
import com.liuzhi.android.ui.feature.plots.PlotListActivity
import com.liuzhi.android.ui.graft.GraftActivity
import com.liuzhi.android.ui.market.MarketActivity
import com.liuzhi.android.ui.recommend.RecommendActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * 临时调试入口（成员4 自测用）。
 * 成员1 的首页落地后，把本文件的入口卡片替换为正式首页即可，页面本身不依赖这里。
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var repo: CommonRepo
    private var accountInput: EditText? = null
    private var passwordInput: EditText? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        UiKit.applySystemBars(binding.root)
        repo = CommonRepo(this)
    }

    override fun onResume() {
        super.onResume()
        render()
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }

    private fun render() {
        binding.llMain.removeAllViews()

        binding.llMain.addView(UiKit.text(this, "榴知", 28f, R.color.text_primary, true))
        binding.llMain.addView(
            UiKit.text(this, "会理石榴智能决策 · Android 客户端（成员4 调试入口）", 13.5f, R.color.olive_green)
        )
        binding.llMain.addView(
            UiKit.body(this, "本页只用于联调四个页面；正式首页由成员1 实现后替换。", R.color.muted)
        )

        // 服务地址
        val serverCard = UiKit.card(this)
        val serverColumn = UiKit.column(this)
        serverColumn.addView(UiKit.sectionTitle(this, "服务地址"))
        val labels = AppConfig.presets.map { "${it.first}  ${it.second}" }
        val spinner = Spinner(this).apply {
            adapter = ArrayAdapter(
                this@MainActivity,
                android.R.layout.simple_spinner_dropdown_item,
                labels
            )
            setSelection(AppConfig.presetIndexOf(this@MainActivity))
        }
        spinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: View?, position: Int, id: Long) {
                AppConfig.setBaseUrl(this@MainActivity, AppConfig.presets[position].second)
            }

            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) = Unit
        }
        serverColumn.addView(spinner)
        serverCard.addView(serverColumn)
        binding.llMain.addView(serverCard)

        // 登录态
        val authCard = UiKit.card(this)
        val authColumn = UiKit.column(this)
        if (SessionStore.isLoggedIn(this)) {
            authColumn.addView(UiKit.sectionTitle(this, "已登录"))
            authColumn.addView(
                UiKit.body(
                    this,
                    "账号：${SessionStore.nickname(this).ifBlank { "—" }}（${SessionStore.role(this).ifBlank { "—" }}）"
                )
            )
            authColumn.addView(
                UiKit.button(this, "退出登录", primary = false).apply {
                    setOnClickListener {
                        SessionStore.clear(this@MainActivity)
                        render()
                    }
                }
            )
        } else {
            authColumn.addView(UiKit.sectionTitle(this, "登录"))
            accountInput = UiKit.input(this, "账号", "demo")
            passwordInput = UiKit.input(this, "密码", "123456")
            authColumn.addView(accountInput)
            authColumn.addView(passwordInput)
            authColumn.addView(
                UiKit.button(this, "登录").apply {
                    setOnClickListener { login() }
                }
            )
            authColumn.addView(UiKit.body(this, "演示账号 demo / 123456", R.color.muted))
        }
        authCard.addView(authColumn)
        binding.llMain.addView(authCard)

        // 页面入口
        val entryCard = UiKit.card(this)
        val entryColumn = UiKit.column(this)
        entryColumn.addView(UiKit.sectionTitle(this, "页面入口"))
        entryColumn.addView(
            entryRow(
                "我的地块",
                "地块列表、详情编辑与定位识别",
                PlotListActivity::class.java
            )
        )
        entryColumn.addView(UiKit.divider(this))
        entryColumn.addView(
            entryRow(
                "AI 问答",
                "流式回答、拍照/相册随问、语音提问、来源标注",
                ChatActivity::class.java
            )
        )
        entryColumn.addView(UiKit.divider(this))
        entryColumn.addView(
            entryRow(
                "市场行情",
                "三指标年度分析、分等级点价、语音输入",
                MarketActivity::class.java
            )
        )
        entryColumn.addView(UiKit.divider(this))
        entryColumn.addView(
            entryRow(
                "品种推荐",
                "五维评估、非会理仅气候初筛、采纳与收成反馈",
                RecommendActivity::class.java
            )
        )
        entryColumn.addView(UiKit.divider(this))
        entryColumn.addView(
            entryRow(
                "嫁接与引种评估",
                "门槛结论、品种档案、病害处方、相似产区案例",
                GraftActivity::class.java
            )
        )
        entryCard.addView(entryColumn)
        binding.llMain.addView(entryCard)
    }

    private fun entryRow(title: String, subtitle: String, target: Class<*>): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, UiKit.dp(this@MainActivity, 10f), 0, UiKit.dp(this@MainActivity, 10f))
        }
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        }
        column.addView(UiKit.text(this, title, 15f, R.color.text_primary, true))
        column.addView(UiKit.body(this, subtitle, R.color.text_secondary))
        row.addView(column)
        row.addView(UiKit.text(this, "进入 ›", 14f, R.color.olive_green))
        row.setOnClickListener {
            if (!SessionStore.isLoggedIn(this)) {
                UiKit.toast(this, "请先登录")
                return@setOnClickListener
            }
            startActivity(android.content.Intent(this, target))
        }
        return row
    }

    private fun login() {
        val account = accountInput?.text?.toString()?.trim().orEmpty()
        val password = passwordInput?.text?.toString().orEmpty()
        if (account.isEmpty() || password.isEmpty()) {
            UiKit.toast(this, "请输入账号和密码")
            return
        }
        scope.launch {
            val dialog = UiKit.loading(this@MainActivity, "登录中…")
            dialog.show()
            try {
                val result = repo.login(account, password)
                UiKit.toast(this@MainActivity, "登录成功：${result.user?.nickname ?: account}")
                render()
            } catch (e: Exception) {
                UiKit.handleError(this@MainActivity, e)
            } finally {
                dialog.dismiss()
            }
        }
    }
}
