package com.liuzhi.android.ui.feature.disaster

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.liuzhi.android.databinding.FragmentDisasterBinding

/**
 * 天气与灾害页。本轮只落布局骨架，实时天气与预警待
 * /api/weather/current、/api/disaster-alerts 接入后填充，取不到数据时显示原因与重试。
 */
class DisasterFragment : Fragment() {

    private var _binding: FragmentDisasterBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDisasterBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
