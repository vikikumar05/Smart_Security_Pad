package com.smartsecurity.pad.ui.login

import android.util.Patterns
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * ViewModel for the Login screen.
 * Validates input and delegates authentication to Firebase Auth.
 */
class LoginViewModel : ViewModel() {

    private val auth = FirebaseAuth.getInstance()

    // Sealed state for the login UI
    sealed class LoginState {
        object Idle      : LoginState()
        object Loading   : LoginState()
        object Success   : LoginState()
        data class Error(val message: String) : LoginState()
    }

    private val _loginState = MutableLiveData<LoginState>(LoginState.Idle)
    val loginState: LiveData<LoginState> = _loginState

    /** Returns true if the current user is already signed in (skip login screen). */
    fun isUserLoggedIn(): Boolean = auth.currentUser != null

    /**
     * Validates inputs then calls Firebase Authentication.
     * Emits appropriate [LoginState] via [loginState] LiveData.
     */
    fun login(email: String, password: String) {
        // --- Validation ---
        if (email.isBlank()) {
            _loginState.value = LoginState.Error("EMAIL_EMPTY")
            return
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            _loginState.value = LoginState.Error("EMAIL_INVALID")
            return
        }
        if (password.isBlank()) {
            _loginState.value = LoginState.Error("PASSWORD_EMPTY")
            return
        }
        if (password.length < 6) {
            _loginState.value = LoginState.Error("PASSWORD_SHORT")
            return
        }

        // --- Firebase Auth ---
        _loginState.value = LoginState.Loading
        viewModelScope.launch {
            try {
                auth.signInWithEmailAndPassword(email, password).await()
                _loginState.value = LoginState.Success
            } catch (e: Exception) {
                _loginState.value = LoginState.Error("FIREBASE:${e.localizedMessage}")
            }
        }
    }
}