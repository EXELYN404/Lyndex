package com.exelyn.lyndex.ui.composables.session

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.exelyn.lyndex.di.AppScope
import com.exelyn.lyndex.domain.service.general.AuthService
import dev.zacsweers.metro.ContributesIntoMap
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.binding
import dev.zacsweers.metrox.viewmodel.ViewModelKey
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

enum class LoginMode {
    SIGN_IN, REGISTER
}

@Inject
@ViewModelKey
@ContributesIntoMap(AppScope::class, binding<ViewModel>())
class LoginViewModel(
    private val authService: AuthService
) : ViewModel() {

    var mode by mutableStateOf(LoginMode.SIGN_IN)
        private set

    var email by mutableStateOf("")
        private set

    var password by mutableStateOf("")
        private set

    var username by mutableStateOf("")
        private set

    var displayName by mutableStateOf("")
        private set

    var isLoading by mutableStateOf(false)
        private set

    var error by mutableStateOf<String?>(null)

    private var authJob: Job? = null

    val isRegister: Boolean
        get() = mode == LoginMode.REGISTER

    val canSubmit: Boolean
        get() = email.isNotBlank() && password.length >= 6 &&
            (!isRegister || username.length in 3..30) && !isLoading

    fun updateEmail(value: String) {
        email = value
    }

    fun updatePassword(value: String) {
        password = value
    }

    fun updateUsername(value: String) {
        username = value.lowercase().filter { it.isLetterOrDigit() || it == '_' || it == '.' }
    }

    fun updateDisplayName(value: String) {
        displayName = value
    }

    fun toggleMode() {
        mode = if (isRegister) LoginMode.SIGN_IN else LoginMode.REGISTER
        error = null
    }

    fun cancelAuth() {
        authJob?.cancel()
        authJob = null
        isLoading = false
    }

    fun submit() {
        if (isLoading) return
        error = null
        isLoading = true
        authJob = viewModelScope.launch {
            try {
                if (isRegister) {
                    authService.register(email, password, username, displayName)
                } else {
                    authService.login(email, password)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: "Could not sign in to Lyndex"
            } finally {
                isLoading = false
                authJob = null
            }
        }
    }
}
