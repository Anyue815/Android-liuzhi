package com.liuzhi.android.ui.feature.tech

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import com.liuzhi.android.R
import com.liuzhi.android.databinding.FragmentTechBinding

/**
 * 农技（tab，入口页）：四个入口只做跳转，不承载业务数据。
 * 目标页未上线前点击仅提示负责人，不进入空白页。
 */
class TechFragment : Fragment() {

    private var _binding: FragmentTechBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTechBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.btnEntryChat.setOnClickListener { notifyPending("成员4") }
        binding.btnEntryVarieties.setOnClickListener { notifyPending("成员5") }
        binding.btnEntryPests.setOnClickListener { notifyPending("成员5") }
        binding.btnEntryGrafting.setOnClickListener { notifyPending("成员4") }
    }

    private fun notifyPending(owner: String) {
        Toast.makeText(requireContext(), getString(R.string.m1_pending_target, owner), Toast.LENGTH_SHORT).show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
