package com.liuzhi.android.ui.feature.home

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.liuzhi.android.R
import com.liuzhi.android.data.remote.ApiClient
import com.liuzhi.android.data.remote.ApiResult
import com.liuzhi.android.data.remote.Environment
import com.liuzhi.android.databinding.FragmentHomeBinding
import kotlinx.coroutines.launch

/**
 * 首页（tab）。本轮先落地导航与网络层自检；
 * 风险三色条、三天天气、地块摘要待 /api/disaster-alerts/overview 与 /api/plots 接入后填充。
 */
class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnNetworkCheck.setOnClickListener { checkBackend() }
    }

    /** 健康检查接口不需要登录，用它验证基础地址、超时与错误映射是否生效。 */
    private fun checkBackend() {
        binding.tvNetworkResult.setText(R.string.m1_network_checking)
        binding.btnNetworkCheck.isEnabled = false

        viewLifecycleOwner.lifecycleScope.launch {
            val result = ApiClient.call { ApiClient.service.health() }
            val views = _binding ?: return@launch

            views.tvNetworkResult.text = when (result) {
                is ApiResult.Success -> getString(
                    R.string.m1_network_ok,
                    result.data?.status ?: "unknown",
                    Environment.baseUrl
                )
                is ApiResult.BusinessError -> getString(R.string.m1_network_fail, result.message)
                ApiResult.Unauthorized -> getString(R.string.m1_network_fail, "401 登录态失效")
                is ApiResult.NetworkError -> getString(R.string.m1_network_fail, result.reason)
            }
            views.btnNetworkCheck.isEnabled = true
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
