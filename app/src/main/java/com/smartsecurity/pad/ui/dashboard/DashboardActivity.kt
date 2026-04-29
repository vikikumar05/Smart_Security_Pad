package com.smartsecurity.pad.ui.dashboard

import android.animation.AnimatorInflater
import android.animation.ObjectAnimator
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.ToneGenerator
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseAuth
import com.smartsecurity.pad.firebase.SmartSecurityMessagingService
import com.smartsecurity.pad.R
import com.smartsecurity.pad.databinding.ActivityDashboardBinding
import com.smartsecurity.pad.model.AlertRecord
import com.smartsecurity.pad.model.DeviceStatus
import com.smartsecurity.pad.ui.history.HistoryActivity
import com.smartsecurity.pad.util.NetworkUtils

/**
 * Main dashboard screen showing real-time device status from Firebase.
 */
class DashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDashboardBinding
    private val viewModel: DashboardViewModel by viewModels()

    /** Animator used to blink the status card on ALERT */
    private var blinkAnimator: ObjectAnimator? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setSupportActionBar(binding.toolbar)

        setupSwipeRefresh()
        setupClickListeners()
        observeViewModel()
    }

    // ──────────────────────────────────────────────────────────
    // Setup helpers
    // ──────────────────────────────────────────────────────────

    private fun setupSwipeRefresh() {
        binding.swipeRefresh.setColorSchemeResources(R.color.colorPrimary, R.color.colorSecondary)
        // Pull-to-refresh simply shows "Listening…" — the real-time listener handles data
        binding.swipeRefresh.setOnRefreshListener {
            binding.tvConnectionStatus.text = getString(R.string.msg_listening)
            binding.swipeRefresh.isRefreshing = false
        }
    }

    private fun setupClickListeners() {
        binding.btnLogout.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("Logout")
                .setMessage("Are you sure you want to log out?")
                .setPositiveButton("Logout") { _, _ ->
                    // Unsubscribe from push alerts so this device stops receiving notifications
                    SmartSecurityMessagingService.unsubscribeFromAlerts()
                    FirebaseAuth.getInstance().signOut()
                    finish()
                }
                .setNegativeButton("Cancel", null)
                .show()
        }

        binding.btnHistory.setOnClickListener {
            startActivity(Intent(this, HistoryActivity::class.java))
        }
    }

    private fun observeViewModel() {
        // Observe UI state (loading, data, error)
        viewModel.uiState.observe(this) { state ->
            when (state) {
                is DashboardViewModel.UiState.Loading -> {
                    showLoading(true)
                }
                is DashboardViewModel.UiState.Data -> {
                    showLoading(false)
                    updateUI(state.status, state.timestamp)
                    hideError()
                }
                is DashboardViewModel.UiState.Error -> {
                    showLoading(false)
                    showError(getString(R.string.msg_firebase_error, state.message))
                }
            }
        }

        // Observe single-fire alert events
        viewModel.alertEvent.observe(this) { record ->
            record ?: return@observe
            triggerAlert(record)
            viewModel.clearAlertEvent()
        }
    }

    // ──────────────────────────────────────────────────────────
    // UI update helpers
    // ──────────────────────────────────────────────────────────

    private fun updateUI(status: DeviceStatus, timestamp: String) {
        binding.tvWeight.text      = status.weight.toString()
        binding.tvLastUpdated.text = timestamp
        binding.tvDeviceId.text    = com.smartsecurity.pad.firebase.FirebaseHelper.DEVICE_ID

        if (status.isAlert) {
            applyAlertStyle()
        } else {
            applySafeStyle()
        }
    }

    private fun applyAlertStyle() {
        // Red background & border on status badge
        binding.tvStatus.text = getString(R.string.status_alert)
        binding.tvStatus.setTextColor(ContextCompat.getColor(this, R.color.colorAlert))
        binding.tvStatus.setBackgroundResource(R.drawable.bg_status_alert)

        // Warning icon
        binding.ivStatusIcon.setImageResource(R.drawable.ic_warning)

        // Start blinking animation on the status card
        startBlinkAnimation()
    }

    private fun applySafeStyle() {
        binding.tvStatus.text = getString(R.string.status_safe)
        binding.tvStatus.setTextColor(ContextCompat.getColor(this, R.color.colorSafe))
        binding.tvStatus.setBackgroundResource(R.drawable.bg_status_safe)

        binding.ivStatusIcon.setImageResource(R.drawable.ic_shield)
        binding.ivStatusIcon.imageTintList = ContextCompat.getColorStateList(this, R.color.colorSafe)

        // Stop blink and restore full opacity
        stopBlinkAnimation()
    }

    private fun startBlinkAnimation() {
        if (blinkAnimator?.isRunning == true) return
        blinkAnimator = AnimatorInflater.loadAnimator(this, R.animator.blink) as? ObjectAnimator
        blinkAnimator?.target = binding.tvStatus
        blinkAnimator?.start()
    }

    private fun stopBlinkAnimation() {
        blinkAnimator?.cancel()
        blinkAnimator = null
        binding.tvStatus.alpha = 1f
    }

    private fun showLoading(show: Boolean) {
        binding.progressConnection.visibility = if (show) View.VISIBLE else View.GONE
        if (!show) {
            binding.tvConnectionStatus.text = "Connected – Live"
        }
    }

    private fun showError(message: String) {
        binding.cardError.visibility = View.VISIBLE
        binding.tvError.text = message
        binding.tvConnectionStatus.text = "Connection issue"
    }

    private fun hideError() {
        binding.cardError.visibility = View.GONE
    }

    // ──────────────────────────────────────────────────────────
    // Alert: dialog + sound + vibration
    // ──────────────────────────────────────────────────────────

    private fun triggerAlert(record: AlertRecord) {
        playAlertSound()
        vibrateDevice()
        showAlertDialog(record)
    }

    private fun showAlertDialog(record: AlertRecord) {
        AlertDialog.Builder(this)
            .setTitle(getString(R.string.alert_title))
            .setMessage(getString(R.string.alert_message, record.weight))
            .setIcon(R.drawable.ic_warning)
            .setPositiveButton(getString(R.string.btn_dismiss)) { dialog, _ -> dialog.dismiss() }
            .setCancelable(false)
            .show()
    }

    private fun playAlertSound() {
        try {
            val toneGen = ToneGenerator(AudioManager.STREAM_ALARM, 80)
            toneGen.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 1500)
        } catch (e: Exception) {
            // Device may not support ToneGenerator; fail silently
        }
    }

    private fun vibrateDevice() {
        val vibrator = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        val pattern = longArrayOf(0, 400, 200, 400, 200, 400)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(pattern, -1)
        }
    }

    override fun onDestroy() {
        stopBlinkAnimation()
        super.onDestroy()
    }
}