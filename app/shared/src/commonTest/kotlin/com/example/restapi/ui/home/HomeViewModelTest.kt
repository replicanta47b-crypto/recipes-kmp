package com.example.restapi.ui.home

import com.example.restapi.data.favorites.InMemoryFavoritesRepository
import com.example.restapi.domain.auth.GetCurrentUserUseCase
import com.example.restapi.domain.auth.LogoutUseCase
import com.example.restapi.domain.common.AppError
import com.example.restapi.domain.common.AppResult
import com.example.restapi.domain.favorites.ObserveSavedIdsUseCase
import com.example.restapi.domain.favorites.ToggleSavedRecipeUseCase
import com.example.restapi.domain.onboarding.ResetOnboardingUseCase
import com.example.restapi.domain.recipes.GetRecipeFacetsUseCase
import com.example.restapi.domain.recipes.GetRecipesPageUseCase
import com.example.restapi.domain.recipes.RecipeFacets
import com.example.restapi.domain.recipes.RecipeSort
import com.example.restapi.testing.FakeAuthRepository
import com.example.restapi.testing.FakeOnboardingRepository
import com.example.restapi.testing.FakeRecipeRepository
import com.example.restapi.testing.installTestMain
import com.example.restapi.testing.removeTestMain
import com.example.restapi.testing.sampleRecipe
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The state of the home screen. The paged list (`recipes`) is covered by RecipesPagingSourceTest:
 * it is a cold Flow of PagingData and needs a collector of its own.
 */
class HomeViewModelTest {

    @BeforeTest
    fun setUp() = installTestMain()

    @AfterTest
    fun tearDown() = removeTestMain()

    private class Setup(
        val auth: FakeAuthRepository = FakeAuthRepository(),
        val onboarding: FakeOnboardingRepository = FakeOnboardingRepository(completed = true),
        val recipes: FakeRecipeRepository = FakeRecipeRepository(),
        val favorites: InMemoryFavoritesRepository = InMemoryFavoritesRepository(),
    ) {
        val viewModel = HomeViewModel(
            resetOnboarding = ResetOnboardingUseCase(onboarding),
            getCurrentUser = GetCurrentUserUseCase(auth),
            getRecipesPage = GetRecipesPageUseCase(recipes),
            getFacets = GetRecipeFacetsUseCase(recipes),
            observeSavedIds = ObserveSavedIdsUseCase(favorites),
            toggleSaved = ToggleSavedRecipeUseCase(favorites),
            logout = LogoutUseCase(auth),
        )
    }

    @Test
    fun theProfileNameIsShown() {
        val setup = Setup()

        assertEquals("Emily Johnson", setup.viewModel.state.value.userName)
    }

    @Test
    fun anExpiredSessionSignsTheUserOut() = runTest {
        val setup = Setup(auth = FakeAuthRepository(currentUserResult = AppResult.Failure(AppError.Unauthorized)))

        assertEquals(HomeEvent.NavigateToAuth, setup.viewModel.events.first())
        assertEquals(1, setup.auth.logoutCalls)
        assertNull(setup.viewModel.state.value.userName)
    }

    @Test
    fun aNetworkErrorKeepsTheUserSignedIn() {
        val setup = Setup(auth = FakeAuthRepository(currentUserResult = AppResult.Failure(AppError.Network)))

        assertEquals(0, setup.auth.logoutCalls)
    }

    @Test
    fun theFacetsFillTheDropDowns() {
        val facets = RecipeFacets(mealTypes = listOf("Dinner", "Breakfast"), cuisines = listOf("Italian"), difficulties = listOf("Hard", "Easy"))
        val state = Setup(recipes = FakeRecipeRepository(facetsResult = AppResult.Success(facets))).viewModel.state.value

        // The server's order is replaced by a natural one.
        assertEquals(listOf("Breakfast", "Dinner"), state.mealTypes)
        assertEquals(listOf("Easy", "Hard"), state.difficulties)
        assertEquals(listOf("Italian"), state.cuisines)
    }

    @Test
    fun refreshRetriesTheFacetsOnlyWhileTheyAreMissing() {
        val recipes = FakeRecipeRepository(facetsResult = AppResult.Failure(AppError.Network))
        val setup = Setup(recipes = recipes)
        assertEquals(1, recipes.facetsCalls)

        setup.viewModel.onAction(HomeAction.Refresh)
        assertEquals(2, recipes.facetsCalls)

        recipes.facetsResult = AppResult.Success(RecipeFacets(cuisines = listOf("Italian")))
        setup.viewModel.onAction(HomeAction.Refresh)
        setup.viewModel.onAction(HomeAction.Refresh)
        assertEquals(3, recipes.facetsCalls) // loaded now: the second Refresh does nothing
    }

    @Test
    fun dropDownOptionsAreToggledOnAndOff() {
        val vm = Setup().viewModel

        vm.onAction(HomeAction.ToggleMealType("Dinner"))
        vm.onAction(HomeAction.ToggleMealType("Lunch"))
        vm.onAction(HomeAction.ToggleCuisine("Italian"))
        vm.onAction(HomeAction.ToggleDifficulty("Easy"))
        assertEquals(setOf("Dinner", "Lunch"), vm.state.value.filter.mealTypes)
        assertEquals(4, vm.state.value.filter.activeCount)

        vm.onAction(HomeAction.ToggleMealType("Dinner"))
        assertEquals(setOf("Lunch"), vm.state.value.filter.mealTypes)
    }

    @Test
    fun queryAndSortAreStoredInTheFilter() {
        val vm = Setup().viewModel

        vm.onAction(HomeAction.QueryChanged("pasta"))
        vm.onAction(HomeAction.SortChanged(RecipeSort.Rating))

        assertEquals("pasta", vm.state.value.filter.query)
        assertEquals(RecipeSort.Rating, vm.state.value.filter.sort)
        assertTrue(vm.state.value.filter.isActive)
    }

    @Test
    fun clearFiltersResetsTheOptionsAndTheQueryButKeepsTheSortOrder() {
        val vm = Setup().viewModel
        vm.onAction(HomeAction.QueryChanged("pasta"))
        vm.onAction(HomeAction.ToggleCuisine("Italian"))
        vm.onAction(HomeAction.SortChanged(RecipeSort.Quickest))

        vm.onAction(HomeAction.ClearFilters)

        val filter = vm.state.value.filter
        assertEquals("", filter.query)
        assertEquals(0, filter.activeCount)
        assertEquals(RecipeSort.Quickest, filter.sort)
    }

    @Test
    fun theHeartFollowsTheDatabase() {
        val setup = Setup()
        val recipe = sampleRecipe(4)

        setup.viewModel.onAction(HomeAction.ToggleSaved(recipe))
        assertEquals(setOf(4), setup.viewModel.state.value.savedIds)

        setup.viewModel.onAction(HomeAction.ToggleSaved(recipe))
        assertTrue(setup.viewModel.state.value.savedIds.isEmpty())
    }

    @Test
    fun showIntroAgainResetsTheOnboardingAndNavigatesToIt() = runTest {
        val setup = Setup()

        setup.viewModel.onAction(HomeAction.ShowIntroAgain)

        assertEquals(false, setup.onboarding.completed)
        assertEquals(HomeEvent.NavigateToOnboarding, setup.viewModel.events.first())
    }

    @Test
    fun signOutClearsTheSessionAndNavigatesToTheLogin() = runTest {
        val setup = Setup()

        setup.viewModel.onAction(HomeAction.SignOut)

        assertEquals(1, setup.auth.logoutCalls)
        assertEquals(HomeEvent.NavigateToAuth, setup.viewModel.events.first())
    }
}
