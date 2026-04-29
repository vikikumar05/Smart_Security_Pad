package com.smartsecurity.pad.ui.history

import android.os.Bundle
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.smartsecurity.pad.databinding.ActivityHistoryBinding
import com.smartsecurity.pad.repository.AlertRepository

/**
 * Displays the in-memory alert history in a RecyclerView.
 * Pull-to-refresh re-loads the current in-memory list.
 */
class HistoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityHistoryBinding
    private val adapter = AlertHistoryAdapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityHistoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupRecyclerView()
        setupSwipeRefresh()
        loadAlerts()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }
    }

    private fun setupRecyclerView() {
        binding.recyclerView.layoutManager = LinearLayoutManager(this)
        binding.recyclerView.adapter = adapter
    }

    private fun setupSwipeRefresh() {
        binding.swipeRefresh.setOnRefreshListener {
            loadAlerts()
            binding.swipeRefresh.isRefreshing = false
        }
    }

    private fun loadAlerts() {
        val alerts = AlertRepository.alerts
        adapter.submitList(alerts)

        // Show / hide empty state
        if (alerts.isEmpty()) {
            binding.layoutEmpty.visibility  = View.VISIBLE
            binding.recyclerView.visibility = View.GONE
        } else {
            binding.layoutEmpty.visibility  = View.GONE
            binding.recyclerView.visibility = View.VISIBLE
        }
    }
}