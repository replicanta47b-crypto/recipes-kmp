package com.example.restapi.ui.recipes

import com.example.restapi.domain.common.AppError
import com.example.restapi.domain.common.AppResult
import com.example.restapi.domain.recipes.GetRecipeUseCase
import com.example.restapi.testing.FakeRecipeRepository
import com.example.restapi.testing.installTestMain
import com.example.restapi.testing.removeTestMain
import com.example.restapi.testing.sampleRecipe
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RecipeDetailViewModelTest {

    @BeforeTest
    fun setUp() = installTestMain()

    @AfterTest
    fun tearDown() = removeTestMain()

    private fun viewModel(repository: FakeRecipeRepository) = RecipeDetailViewModel(GetRecipeUseCase(repository))

    @Test
    fun theScreenStartsInTheLoadingState() {
        val state = viewModel(FakeRecipeRepository()).state.value

        assertTrue(state.isLoading)
        assertNull(state.recipe)
        assertNull(state.error)
    }

    @Test
    fun loadedRecipeReplacesTheLoadingState() {
        val vm = viewModel(FakeRecipeRepository(recipeResult = { AppResult.Success(sampleRecipe(it, name = "Pizza")) }))

        vm.load(5)

        val state = vm.state.value
        assertFalse(state.isLoading)
        assertEquals("Pizza", state.recipe?.name)
        assertEquals(5, state.recipe?.id)
        assertNull(state.error)
    }

    @Test
    fun aFailureIsShownAsAnError() {
        val vm = viewModel(FakeRecipeRepository(recipeResult = { AppResult.Failure(AppError.Network) }))

        vm.load(5)

        assertFalse(vm.state.value.isLoading)
        assertNull(vm.state.value.recipe)
        assertEquals(AppError.Network, vm.state.value.error)
    }

    @Test
    fun theSameIdIsLoadedOnlyOnce() {
        val repository = FakeRecipeRepository()
        val vm = viewModel(repository)

        vm.load(5)
        vm.load(5)

        assertEquals(1, repository.getRecipeCalls)
    }

    @Test
    fun forceReloadsAndAnotherIdLoadsAgain() {
        val repository = FakeRecipeRepository()
        val vm = viewModel(repository)

        vm.load(5)
        vm.load(5, force = true)
        vm.load(6)

        assertEquals(3, repository.getRecipeCalls)
        assertEquals(6, vm.state.value.recipe?.id)
    }

    @Test
    fun retryAfterAFailureClearsTheError() {
        var fail = true
        val vm = viewModel(FakeRecipeRepository(recipeResult = {
            if (fail) AppResult.Failure(AppError.Timeout) else AppResult.Success(sampleRecipe(it))
        }))
        vm.load(2)
        assertEquals(AppError.Timeout, vm.state.value.error)

        fail = false
        vm.load(2, force = true)

        assertNull(vm.state.value.error)
        assertEquals(2, vm.state.value.recipe?.id)
    }
}
