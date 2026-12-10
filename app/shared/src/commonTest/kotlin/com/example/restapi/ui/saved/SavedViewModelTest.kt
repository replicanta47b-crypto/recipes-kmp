package com.example.restapi.ui.saved

import com.example.restapi.data.favorites.InMemoryFavoritesRepository
import com.example.restapi.domain.favorites.ObserveSavedRecipesUseCase
import com.example.restapi.domain.favorites.RemoveSavedRecipeUseCase
import com.example.restapi.testing.sampleRecipe
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SavedViewModelTest {

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(repository: InMemoryFavoritesRepository) = SavedViewModel(
        observeSaved = ObserveSavedRecipesUseCase(repository),
        removeSaved = RemoveSavedRecipeUseCase(repository),
    )

    @Test
    fun beforeTheFirstCollectionTheScreenIsLoading() {
        val state = viewModel(InMemoryFavoritesRepository()).state.value

        assertTrue(state.isLoading)
        assertTrue(state.recipes.isEmpty())
    }

    @Test
    fun savedRecipesArriveByThemselvesAndAreSortedByName() = runTest {
        val repository = InMemoryFavoritesRepository()
        val vm = viewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }

        repository.toggle(sampleRecipe(1, name = "Pizza"))
        repository.toggle(sampleRecipe(2, name = "Apple pie"))

        val state = vm.state.value
        assertFalse(state.isLoading)
        assertEquals(listOf("Apple pie", "Pizza"), state.recipes.map { it.name })
    }

    @Test
    fun removeDeletesTheRecipeFromTheList() = runTest {
        val repository = InMemoryFavoritesRepository()
        val vm = viewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }
        repository.toggle(sampleRecipe(1))
        repository.toggle(sampleRecipe(2))

        vm.onAction(SavedAction.Remove(1))

        assertEquals(listOf(2), vm.state.value.recipes.map { it.id })
    }

    @Test
    fun removingTheLastRecipeGivesAnEmptyListNotTheLoadingState() = runTest {
        val repository = InMemoryFavoritesRepository()
        val vm = viewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.collect {} }
        repository.toggle(sampleRecipe(1))

        vm.onAction(SavedAction.Remove(1))

        assertTrue(vm.state.value.recipes.isEmpty())
        assertFalse(vm.state.value.isLoading)
    }
}
