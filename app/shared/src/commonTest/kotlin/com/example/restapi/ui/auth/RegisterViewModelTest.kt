package com.example.restapi.ui.auth

import com.example.restapi.domain.auth.EmailError
import com.example.restapi.domain.auth.NameError
import com.example.restapi.domain.auth.PasswordError
import com.example.restapi.domain.auth.RegisterUseCase
import com.example.restapi.domain.auth.UsernameError
import com.example.restapi.domain.auth.ValidateEmailUseCase
import com.example.restapi.domain.auth.ValidateNameUseCase
import com.example.restapi.domain.auth.ValidatePasswordUseCase
import com.example.restapi.domain.auth.ValidateUsernameUseCase
import com.example.restapi.domain.common.AppError
import com.example.restapi.domain.common.AppResult
import com.example.restapi.testing.FakeAuthRepository
import com.example.restapi.testing.installTestMain
import com.example.restapi.testing.removeTestMain
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RegisterViewModelTest {

    @BeforeTest
    fun setUp() = installTestMain()

    @AfterTest
    fun tearDown() = removeTestMain()

    private fun viewModel(repository: FakeAuthRepository) = RegisterViewModel(
        validateName = ValidateNameUseCase(),
        validateUsername = ValidateUsernameUseCase(),
        validateEmail = ValidateEmailUseCase(),
        validatePassword = ValidatePasswordUseCase(),
        register = RegisterUseCase(repository),
    )

    private fun RegisterViewModel.fillValidForm() {
        onAction(RegisterAction.FirstNameChanged(" Emily "))
        onAction(RegisterAction.LastNameChanged("Johnson"))
        onAction(RegisterAction.UsernameChanged("emilys"))
        onAction(RegisterAction.EmailChanged("emily@example.com"))
        onAction(RegisterAction.PasswordChanged("secret1"))
        onAction(RegisterAction.ConfirmPasswordChanged("secret1"))
    }

    @Test
    fun fieldsAreNotScoldedBeforeTheFirstSubmit() {
        val vm = viewModel(FakeAuthRepository())

        vm.onAction(RegisterAction.EmailChanged("not-an-email"))

        assertNull(vm.state.value.emailError)
        assertFalse(vm.state.value.submitAttempted)
    }

    @Test
    fun emptyFormShowsEveryErrorAndSendsNothing() {
        val repository = FakeAuthRepository()
        val vm = viewModel(repository)

        vm.onAction(RegisterAction.Submit)

        val state = vm.state.value
        assertEquals(NameError.Empty, state.firstNameError)
        assertEquals(NameError.Empty, state.lastNameError)
        assertEquals(UsernameError.Empty, state.usernameError)
        assertEquals(EmailError.Empty, state.emailError)
        assertEquals(PasswordError.Empty, state.passwordError)
        assertTrue(state.submitAttempted)
        assertEquals(0, repository.registerCalls)
    }

    @Test
    fun differentPasswordsAreRejected() {
        val repository = FakeAuthRepository()
        val vm = viewModel(repository)
        vm.fillValidForm()
        vm.onAction(RegisterAction.ConfirmPasswordChanged("other-pass"))

        vm.onAction(RegisterAction.Submit)

        assertTrue(vm.state.value.passwordsMismatch)
        assertEquals(0, repository.registerCalls)
    }

    @Test
    fun afterTheFirstSubmitEveryChangeIsCheckedAtOnce() {
        val vm = viewModel(FakeAuthRepository())
        vm.onAction(RegisterAction.Submit)
        assertEquals(EmailError.Empty, vm.state.value.emailError)

        vm.onAction(RegisterAction.EmailChanged("emily@example.com"))
        assertNull(vm.state.value.emailError)

        vm.onAction(RegisterAction.EmailChanged("broken"))
        assertEquals(EmailError.Invalid, vm.state.value.emailError)
    }

    @Test
    fun successfulRegistrationSendsRegisteredWithTrimmedValues() = runTest {
        val repository = FakeAuthRepository()
        val vm = viewModel(repository)
        vm.fillValidForm()

        vm.onAction(RegisterAction.Submit)

        assertEquals(RegisterEvent.Registered, vm.events.first())
        assertEquals(listOf("emilys", "secret1", "emily@example.com", "Emily", "Johnson"), repository.lastRegistration)
        assertFalse(vm.state.value.isLoading)
    }

    @Test
    fun takenUsernameIsReportedAndTheFormIsUnlocked() = runTest {
        val repository = FakeAuthRepository(registerResult = AppResult.Failure(AppError.UsernameTaken))
        val vm = viewModel(repository)
        vm.fillValidForm()

        vm.onAction(RegisterAction.Submit)

        assertEquals(RegisterEvent.ShowError(AppError.UsernameTaken), vm.events.first())
        assertFalse(vm.state.value.isLoading)
    }

    @Test
    fun passwordVisibilityIsToggled() {
        val vm = viewModel(FakeAuthRepository())

        vm.onAction(RegisterAction.TogglePasswordVisibility)
        assertTrue(vm.state.value.isPasswordVisible)

        vm.onAction(RegisterAction.TogglePasswordVisibility)
        assertFalse(vm.state.value.isPasswordVisible)
    }
}
