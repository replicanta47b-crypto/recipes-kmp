package com.example.restapi.ui.onboarding

import com.example.restapi.domain.onboarding.CompleteOnboardingUseCase
import com.example.restapi.testing.FakeOnboardingRepository
import com.example.restapi.testing.installTestMain
import com.example.restapi.testing.removeTestMain
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OnboardingViewModelTest {

    @BeforeTest
    fun setUp() = installTestMain()

    @AfterTest
    fun tearDown() = removeTestMain()

    private fun viewModel(repository: FakeOnboardingRepository) = OnboardingViewModel(CompleteOnboardingUseCase(repository))

    @Test
    fun startsOnTheFirstSlide() {
        val vm = viewModel(FakeOnboardingRepository())

        assertEquals(0, vm.state.value.currentPage)
        assertFalse(vm.state.value.isCompleting)
    }

    @Test
    fun pageChangeIsRemembered() {
        val vm = viewModel(FakeOnboardingRepository())

        vm.onAction(OnboardingAction.PageChanged(2))

        assertEquals(2, vm.state.value.currentPage)
    }

    @Test
    fun skipMarksOnboardingAsCompletedAndNavigatesToAuth() = runTest {
        val repository = FakeOnboardingRepository()
        val vm = viewModel(repository)

        vm.onAction(OnboardingAction.Skip)

        assertTrue(repository.completed)
        assertEquals(OnboardingEvent.NavigateToAuth, vm.events.first())
    }

    @Test
    fun finishDoesTheSameAsSkip() = runTest {
        val repository = FakeOnboardingRepository()
        val vm = viewModel(repository)
        vm.onAction(OnboardingAction.PageChanged(2))

        vm.onAction(OnboardingAction.Finish)

        assertTrue(repository.completed)
        assertEquals(OnboardingEvent.NavigateToAuth, vm.events.first())
    }

    @Test
    fun aDoubleTapCompletesOnlyOnce() {
        val repository = FakeOnboardingRepository()
        val vm = viewModel(repository)

        vm.onAction(OnboardingAction.Finish)
        vm.onAction(OnboardingAction.Finish)

        assertEquals(1, repository.writes)
        assertTrue(vm.state.value.isCompleting)
    }
}
