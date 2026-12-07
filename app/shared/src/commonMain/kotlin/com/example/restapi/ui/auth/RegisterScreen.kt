package com.example.restapi.ui.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.restapi.domain.auth.EmailError
import com.example.restapi.domain.auth.NameError
import com.example.restapi.ui.common.glassBackdrop
import com.example.restapi.ui.common.ObserveEvents
import com.example.restapi.ui.common.message
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import restapi.app.shared.generated.resources.Res
import restapi.app.shared.generated.resources.auth_hide_password
import restapi.app.shared.generated.resources.auth_password_label
import restapi.app.shared.generated.resources.auth_show_password
import restapi.app.shared.generated.resources.auth_username_label
import restapi.app.shared.generated.resources.register_confirm_password
import restapi.app.shared.generated.resources.register_confirm_error_mismatch
import restapi.app.shared.generated.resources.register_email
import restapi.app.shared.generated.resources.register_email_error_empty
import restapi.app.shared.generated.resources.register_email_error_invalid
import restapi.app.shared.generated.resources.register_first_name
import restapi.app.shared.generated.resources.register_have_account
import restapi.app.shared.generated.resources.register_last_name
import restapi.app.shared.generated.resources.register_name_error_empty
import restapi.app.shared.generated.resources.register_name_error_too_long
import restapi.app.shared.generated.resources.register_submit
import restapi.app.shared.generated.resources.register_subtitle
import restapi.app.shared.generated.resources.register_title

@Composable
internal fun RegisterRoute(
    onRegistered: () -> Unit,
    onBack: () -> Unit,
    viewModel: RegisterViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    ObserveEvents(viewModel.events) { event ->
        when (event) {
            RegisterEvent.Registered -> onRegistered()
            is RegisterEvent.ShowError -> scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(getString(event.error.message()))
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        RegisterScreen(state = state, onAction = viewModel::onAction, onBack = onBack)
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).safeContentPadding().imePadding(),
        )
    }
}

@Composable
internal fun RegisterScreen(
    state: RegisterState,
    onAction: (RegisterAction) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val submit = {
        keyboard?.hide()
        focusManager.clearFocus()
        onAction(RegisterAction.Submit)
    }
    val colors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        errorContainerColor = MaterialTheme.colorScheme.surfaceContainer,
        focusedBorderColor = MaterialTheme.colorScheme.primary,
        unfocusedBorderColor = Color.Transparent,
        errorBorderColor = MaterialTheme.colorScheme.error,
    )

    // One centered column on every window size; it scrolls when the keyboard or a short window needs the room.
    Box(
        modifier = modifier
            .fillMaxSize()
            .glassBackdrop()
            .safeContentPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 440.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(Res.string.register_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(Res.string.register_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(8.dp))

            Field(state.firstName, { onAction(RegisterAction.FirstNameChanged(it)) }, stringResource(Res.string.register_first_name), state.firstNameError?.message(), state.isLoading, colors, KeyboardType.Text, ImeAction.Next, capitalize = true)
            Field(state.lastName, { onAction(RegisterAction.LastNameChanged(it)) }, stringResource(Res.string.register_last_name), state.lastNameError?.message(), state.isLoading, colors, KeyboardType.Text, ImeAction.Next, capitalize = true)
            Field(state.username, { onAction(RegisterAction.UsernameChanged(it)) }, stringResource(Res.string.auth_username_label), state.usernameError?.message()?.let { stringResource(it) }, state.isLoading, colors, KeyboardType.Text, ImeAction.Next)
            Field(state.email, { onAction(RegisterAction.EmailChanged(it)) }, stringResource(Res.string.register_email), state.emailError?.message(), state.isLoading, colors, KeyboardType.Email, ImeAction.Next)

            val toggle: @Composable () -> Unit = {
                TextButton(onClick = { onAction(RegisterAction.TogglePasswordVisibility) }) {
                    Text(stringResource(if (state.isPasswordVisible) Res.string.auth_hide_password else Res.string.auth_show_password))
                }
            }
            Field(
                state.password, { onAction(RegisterAction.PasswordChanged(it)) }, stringResource(Res.string.auth_password_label),
                state.passwordError?.message()?.let { stringResource(it) }, state.isLoading, colors, KeyboardType.Password, ImeAction.Next,
                secret = !state.isPasswordVisible, trailing = toggle,
            )
            Field(
                state.confirmPassword, { onAction(RegisterAction.ConfirmPasswordChanged(it)) }, stringResource(Res.string.register_confirm_password),
                if (state.passwordsMismatch) stringResource(Res.string.register_confirm_error_mismatch) else null,
                state.isLoading, colors, KeyboardType.Password, ImeAction.Done,
                secret = !state.isPasswordVisible, onDone = { submit() },
            )
            Spacer(Modifier.height(4.dp))

            Button(
                onClick = { submit() },
                enabled = !state.isLoading,
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) {
                if (state.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                } else {
                    Text(stringResource(Res.string.register_submit), style = MaterialTheme.typography.labelLarge)
                }
            }
            TextButton(onClick = onBack, enabled = !state.isLoading) {
                Text(stringResource(Res.string.register_have_account))
            }
        }
    }
}

@Composable
private fun Field(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    error: String?,
    loading: Boolean,
    colors: androidx.compose.material3.TextFieldColors,
    keyboardType: KeyboardType,
    imeAction: ImeAction,
    capitalize: Boolean = false,
    secret: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
    onDone: () -> Unit = {},
) {
    val focusManager = LocalFocusManager.current
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = Modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = true,
        enabled = !loading,
        isError = error != null,
        supportingText = error?.let { { Text(it) } },
        shape = RoundedCornerShape(12.dp),
        colors = colors,
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        trailingIcon = trailing,
        keyboardOptions = KeyboardOptions(
            capitalization = if (capitalize) KeyboardCapitalization.Words else KeyboardCapitalization.None,
            autoCorrectEnabled = false,
            keyboardType = keyboardType,
            imeAction = imeAction,
        ),
        keyboardActions = KeyboardActions(
            onNext = { focusManager.moveFocus(FocusDirection.Next) },
            onDone = { onDone() },
        ),
    )
}

@Composable
private fun NameError.message(): String = stringResource(
    when (this) {
        NameError.Empty -> Res.string.register_name_error_empty
        NameError.TooLong -> Res.string.register_name_error_too_long
    },
)

@Composable
private fun EmailError.message(): String = stringResource(
    when (this) {
        EmailError.Empty -> Res.string.register_email_error_empty
        EmailError.Invalid -> Res.string.register_email_error_invalid
    },
)
