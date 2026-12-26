package com.liuzhi.android.ui.feature.disaster

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.liuzhi.android.R
import com.liuzhi.android.data.remote.dto.AlertDto
import com.liuzhi.android.databinding.ItemDisasterAlertBinding

/**
 * 预警列表。后端已按等级（high→medium→low）与日期排好序，客户端不再重排。
 * 空字段一律隐藏对应行，不显示"null"或空冒号。
 */
class DisasterAlertAdapter : ListAdapter<AlertDto, DisasterAlertAdapter.ViewHolder>(DIFF) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemDisasterAlertBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    class ViewHolder(private val binding: ItemDisasterAlertBinding) : RecyclerView.ViewHolder(binding.root) {

        fun bind(item: AlertDto) {
            val context = binding.root.context

            binding.tvLevel.setText(DisasterTextMapper.levelLabelRes(item.level))
            binding.tvLevel.backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(context, DisasterTextMapper.levelColorRes(item.level))
            )

            binding.tvTitle.text = item.title?.takeIf { it.isNotBlank() }
                ?: context.getString(R.string.m1_disaster_alert_untitled)

            binding.tvDate.showOrGone(
                DisasterTextMapper.formatUpdatedAt(item.date)?.let { context.getString(R.string.m1_disaster_date, it) }
            )

            val place = listOfNotNull(
                item.plotName?.takeIf { it.isNotBlank() },
                item.region?.takeIf { it.isNotBlank() }
            ).joinToString(" · ")
            binding.tvPlot.showOrGone(place.ifBlank { null })

            binding.tvTrigger.showOrGone(
                item.trigger?.takeIf { it.isNotBlank() }?.let { context.getString(R.string.m1_disaster_trigger, it) }
            )
            binding.tvImpact.showOrGone(
                item.impact?.takeIf { it.isNotBlank() }?.let { context.getString(R.string.m1_disaster_impact, it) }
            )
            binding.tvMeasures.showOrGone(
                item.measures?.takeIf { it.isNotBlank() }?.let { context.getString(R.string.m1_disaster_measures, it) }
            )
            binding.tvSource.showOrGone(
                item.source?.takeIf { it.isNotBlank() }?.let { context.getString(R.string.m1_disaster_source, it) }
            )
        }

        private fun View.showOrGone(text: String?) {
            if (text == null) {
                visibility = View.GONE
            } else {
                visibility = View.VISIBLE
                (this as android.widget.TextView).text = text
            }
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<AlertDto>() {
            override fun areItemsTheSame(oldItem: AlertDto, newItem: AlertDto): Boolean =
                oldItem.id != null && oldItem.id == newItem.id

            override fun areContentsTheSame(oldItem: AlertDto, newItem: AlertDto): Boolean =
                oldItem == newItem
        }
    }
}
