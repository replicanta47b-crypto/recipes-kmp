package com.example.restapi.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import com.example.restapi.domain.auth.RegisterUseCase
import com.example.restapi.domain.auth.ValidateEmailUseCase
import com.example.restapi.domain.auth.ValidateNameUseCase
import com.example.restapi.domain.auth.ValidatePasswordUseCase
import com.example.restapi.domain.auth.ValidateUsernameUseCase
import com.example.restapi.domain.common.AppResult
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal class RegisterViewModel(
    private val validateName: ValidateNameUseCase,
    private val validateUsername: ValidateUsernameUseCase,
    private val validateEmail: ValidateEmailUseCase,
    private val validatePassword: ValidatePasswordUseCase,
    private val register: RegisterUseCase,
) : ViewModel() {

    private val log = Logger.withTag("RegisterViewModel")

    private val _state = MutableStateFlow(RegisterState())
    val state: StateFlow<RegisterState> = _state.asStateFlow()

    private val _events = Channel<RegisterEvent>(Channel.BUFFERED)
    val events: Flow<RegisterEvent> = _events.receiveAsFlow()

    // Before the first attempt the fields are not scolded; after it every change is checked at once.
    fun onAction(action: RegisterAction) {
        when (action) {
            is RegisterAction.FirstNameChanged -> _state.update {
                it.copy(firstName = action.value, firstNameError = if (it.submitAttempted) validateName(action.value) else null)
            }
            is RegisterAction.LastNameChanged -> _state.update {
                it.copy(lastName = action.value, lastNameError = if (it.submitAttempted) validateName(action.value) else null)
            }
            is RegisterAction.UsernameChanged -> _state.update {
                it.copy(username = action.value, usernameError = if (it.submitAttempted) validateUsername(action.value) else null)
            }
            is RegisterAction.EmailChanged -> _state.update {
                it.copy(email = action.value, emailError = if (it.submitAttempted) validateEmail(action.value) else null)
            }
            is RegisterAction.PasswordChanged -> _state.update {
                it.copy(
                    password = action.value,
                    passwordError = if (it.submitAttempted) validatePassword(action.value) else null,
                    passwordsMismatch = it.submitAttempted && action.value != it.confirmPassword,
                )
            }
            is RegisterAction.ConfirmPasswordChanged -> _state.update {
                it.copy(
                    confirmPassword = action.value,
                    passwordsMismatch = it.submitAttempted && it.password != action.value,
                )
            }
            RegisterAction.TogglePasswordVisibility -> _state.update { it.copy(isPasswordVisible = !it.isPasswordVisible) }
            RegisterAction.Submit -> submit()
        }
    }

    private fun submit() {
        val current = _state.value
        if (current.isLoading) return // a double tap must not create the account twice

        val firstNameError = validateName(current.firstName)
        val lastNameError = validateName(current.lastName)
        val usernameError = validateUsername(current.username)
        val emailError = validateEmail(current.email)
        val passwordError = validatePassword(current.password)
        val mismatch = current.password != current.confirmPassword
        _state.update {
            it.copy(
                submitAttempted = true,
                firstNameError = firstNameError,
                lastNameError = lastNameError,
                usernameError = usernameError,
                emailError = emailError,
                passwordError = passwordError,
                passwordsMismatch = mismatch,
            )
        }
        val valid = listOf(firstNameError, lastNameError, usernameError, emailError, passwordError).all { it == null } && !mismatch
        if (!valid) {
            log.d { "Registration rejected by validation" }
            return
        }

        log.i { "Registration requested for '${current.username}'" }
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            val result = register(current.username, current.password, current.email, current.firstName, current.lastName)
            _state.update { it.copy(isLoading = false) }
            when (result) {
                is AppResult.Success -> _events.send(RegisterEvent.Registered)
                is AppResult.Failure -> {
                    log.w { "Registration failed: ${result.error}" }
                    _events.send(RegisterEvent.ShowError(result.error))
                }
            }
        }
    }
}
