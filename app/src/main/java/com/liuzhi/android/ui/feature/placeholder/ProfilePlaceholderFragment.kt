package com.liuzhi.android.ui.feature.placeholder

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import com.liuzhi.android.databinding.FragmentM1ProfilePlaceholderBinding

/**
 * 「我的」tab 的临时占位（成员3 负责该页：登录/注册、我的、使用帮助）。
 * 成员3 的 profile 页面合入后，删除本类与对应布局，MainActivity 改指向真实页面。
 */
class ProfilePlaceholderFragment : Fragment() {

    private var _binding: FragmentM1ProfilePlaceholderBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentM1ProfilePlaceholderBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
