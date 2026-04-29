package com.smartsecurity.pad.ui.history

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.smartsecurity.pad.databinding.ItemAlertHistoryBinding
import com.smartsecurity.pad.model.AlertRecord
import com.smartsecurity.pad.util.DateUtils

/**
 * RecyclerView adapter for displaying the alert history list.
 * Uses [ListAdapter] with [DiffUtil] for efficient updates.
 */
class AlertHistoryAdapter :
    ListAdapter<AlertRecord, AlertHistoryAdapter.AlertViewHolder>(DIFF_CALLBACK) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AlertViewHolder {
        val binding = ItemAlertHistoryBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return AlertViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AlertViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class AlertViewHolder(
        private val binding: ItemAlertHistoryBinding
    ) : RecyclerView.ViewHolder(binding.root) {

        fun bind(record: AlertRecord) {
            binding.tvAlertTitle.text  = "⚠ ALERT – ${record.deviceId}"
            binding.tvAlertWeight.text = "Weight: ${record.weight} g"
            binding.tvAlertTime.text   = DateUtils.formatTimestamp(record.timestamp)
        }
    }

    companion object {
        private val DIFF_CALLBACK = object : DiffUtil.ItemCallback<AlertRecord>() {
            override fun areItemsTheSame(old: AlertRecord, new: AlertRecord) =
                old.timestamp == new.timestamp

            override fun areContentsTheSame(old: AlertRecord, new: AlertRecord) =
                old == new
        }
    }
}