package com.liuzhi.android.ui.feature.production

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.liuzhi.android.R
import com.liuzhi.android.databinding.FragmentProductionBinding

/**
 * 生产（tab，入口页）：我的地块、天气与风险、农事历、市场行情四个入口。
 * 目标页未上线前点击仅提示负责人。
 */
class ProductionFragment : Fragment() {

    private var _binding: FragmentProductionBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProductionBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnEntryPlots.setOnClickListener { notifyPending("成员2") }
        binding.btnEntryWeather.setOnClickListener { notifyPending("成员1") }
        binding.btnEntryCalendar.setOnClickListener { notifyPending("成员5") }
        binding.btnEntryMarket.setOnClickListener { notifyPending("成员4") }
    }

    private fun notifyPending(owner: String) {
        Toast.makeText(requireContext(), getString(R.string.m1_pending_target, owner), Toast.LENGTH_SHORT).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
