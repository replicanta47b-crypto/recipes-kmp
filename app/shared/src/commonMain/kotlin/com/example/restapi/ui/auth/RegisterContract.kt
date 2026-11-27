package com.example.restapi.ui.auth

import com.example.restapi.domain.auth.EmailError
import com.example.restapi.domain.auth.NameError
import com.example.restapi.domain.auth.PasswordError
import com.example.restapi.domain.auth.UsernameError
import com.example.restapi.domain.common.AppError

internal data class RegisterState(
    val firstName: String = "",
    val lastName: String = "",
    val username: String = "",
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val firstNameError: NameError? = null,
    val lastNameError: NameError? = null,
    val usernameError: UsernameError? = null,
    val emailError: EmailError? = null,
    val passwordError: PasswordError? = null,
    val passwordsMismatch: Boolean = false,
    val isPasswordVisible: Boolean = false,
    val submitAttempted: Boolean = false,
    val isLoading: Boolean = false,
)

internal sealed interface RegisterAction {
    data class FirstNameChanged(val value: String) : RegisterAction
    data class LastNameChanged(val value: String) : RegisterAction
    data class UsernameChanged(val value: String) : RegisterAction
    data class EmailChanged(val value: String) : RegisterAction
    data class PasswordChanged(val value: String) : RegisterAction
    data class ConfirmPasswordChanged(val value: String) : RegisterAction
    data object TogglePasswordVisibility : RegisterAction
    data object Submit : RegisterAction
}

internal sealed interface RegisterEvent {
    /** The account is created and the user is signed in. */
    data object Registered : RegisterEvent
    data class ShowError(val error: AppError) : RegisterEvent
}
