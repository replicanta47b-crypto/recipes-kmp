package com.example.restapi.ui.main

import com.example.restapi.domain.auth.IsAuthorizedUseCase
import com.example.restapi.domain.onboarding.IsOnboardingCompletedUseCase
import com.example.restapi.navigation.Route
import com.example.restapi.testing.FakeAuthRepository
import com.example.restapi.testing.FakeOnboardingRepository
import com.example.restapi.testing.installTestMain
import com.example.restapi.testing.removeTestMain
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class MainViewModelTest {

    @BeforeTest
    fun setUp() = installTestMain()

    @AfterTest
    fun tearDown() = removeTestMain()

    private fun viewModel(onboardingCompleted: Boolean, authorized: Boolean) = MainViewModel(
        isOnboardingCompleted = IsOnboardingCompletedUseCase(FakeOnboardingRepository(completed = onboardingCompleted)),
        isAuthorized = IsAuthorizedUseCase(FakeAuthRepository(authorized = authorized)),
    )

    @Test
    fun aNewUserSeesTheOnboarding() {
        assertEquals(Route.Onboarding, viewModel(onboardingCompleted = false, authorized = false).startDestination.value)
    }

    @Test
    fun theOnboardingComesFirstEvenWhenTokensAreStored() {
        assertEquals(Route.Onboarding, viewModel(onboardingCompleted = false, authorized = true).startDestination.value)
    }

    @Test
    fun aSignedOutReturningUserSeesTheLogin() {
        assertEquals(Route.Auth, viewModel(onboardingCompleted = true, authorized = false).startDestination.value)
    }

    @Test
    fun aSignedInUserGoesStraightToHome() {
        assertEquals(Route.Home, viewModel(onboardingCompleted = true, authorized = true).startDestination.value)
    }

    @Test
    fun afterTheOnboardingTheRouteDependsOnTheSession() = runTest {
        assertEquals(Route.Auth, viewModel(onboardingCompleted = true, authorized = false).routeAfterOnboarding())
        assertEquals(Route.Home, viewModel(onboardingCompleted = true, authorized = true).routeAfterOnboarding())
    }
}
