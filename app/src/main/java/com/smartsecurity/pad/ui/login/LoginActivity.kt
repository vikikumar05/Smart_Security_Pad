package com.smartsecurity.pad.ui.login

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.animation.AnimationUtils
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.smartsecurity.pad.firebase.SmartSecurityMessagingService
import com.smartsecurity.pad.R
import com.smartsecurity.pad.databinding.ActivityLoginBinding
import com.smartsecurity.pad.ui.dashboard.DashboardActivity
import com.smartsecurity.pad.util.NetworkUtils

/**
 * Login screen – email/password via Firebase Authentication.
 */
class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private val viewModel: LoginViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Skip login if the user already has an active session
        if (viewModel.isUserLoggedIn()) {
            navigateToDashboard()
            return
        }

        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupClickListeners()
        observeLoginState()
        playEntranceAnimation()
    }

    private fun setupClickListeners() {
        binding.btnLogin.setOnClickListener {
            clearErrors()

            // Guard: internet check
            if (!NetworkUtils.isInternetAvailable(this)) {
                binding.tilEmail.error = getString(R.string.error_no_internet)
                return@setOnClickListener
            }

            val email    = binding.etEmail.text?.toString()?.trim() ?: ""
            val password = binding.etPassword.text?.toString() ?: ""
            viewModel.login(email, password)
        }

        // Allow IME "Done" to trigger login
        binding.etPassword.setOnEditorActionListener { _, _, _ ->
            binding.btnLogin.performClick()
            true
        }
    }

    private fun observeLoginState() {
        viewModel.loginState.observe(this) { state ->
            when (state) {
                is LoginViewModel.LoginState.Idle -> {
                    showLoading(false)
                }
                is LoginViewModel.LoginState.Loading -> {
                    showLoading(true)
                }
                is LoginViewModel.LoginState.Success -> {
                    showLoading(false)
                    // Subscribe to FCM topic so the device receives push alerts even when app is closed
                    SmartSecurityMessagingService.subscribeToAlerts()
                    navigateToDashboard()
                }
                is LoginViewModel.LoginState.Error -> {
                    showLoading(false)
                    handleError(state.message)
                }
            }
        }
    }

    private fun handleError(errorCode: String) {
        when {
            errorCode == "EMAIL_EMPTY"    -> binding.tilEmail.error = getString(R.string.error_empty_email)
            errorCode == "EMAIL_INVALID"  -> binding.tilEmail.error = getString(R.string.error_invalid_email)
            errorCode == "PASSWORD_EMPTY" -> binding.tilPassword.error = getString(R.string.error_empty_password)
            errorCode == "PASSWORD_SHORT" -> binding.tilPassword.error = getString(R.string.error_password_short)
            errorCode.startsWith("FIREBASE:") -> {
                val msg = errorCode.removePrefix("FIREBASE:")
                binding.tilEmail.error = getString(R.string.error_login_failed)
                binding.tilPassword.error = " " // triggers red underline without text overlap
            }
        }
    }

    private fun clearErrors() {
        binding.tilEmail.error = null
        binding.tilPassword.error = null
    }

    private fun showLoading(loading: Boolean) {
        binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnLogin.isEnabled     = !loading
        binding.etEmail.isEnabled      = !loading
        binding.etPassword.isEnabled   = !loading
    }

    private fun navigateToDashboard() {
        startActivity(Intent(this, DashboardActivity::class.java))
        finish()
    }

    private fun playEntranceAnimation() {
        val fadeIn   = AnimationUtils.loadAnimation(this, R.anim.fade_in)
        val slideUp  = AnimationUtils.loadAnimation(this, R.anim.slide_up)
        binding.cardLogin.startAnimation(slideUp)
    }
}