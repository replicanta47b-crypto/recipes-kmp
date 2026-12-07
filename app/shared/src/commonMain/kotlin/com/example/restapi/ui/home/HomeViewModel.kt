package com.example.restapi.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.filter
import co.touchlab.kermit.Logger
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
import com.example.restapi.domain.recipes.Recipe
import com.example.restapi.domain.recipes.RecipeFilter
import com.example.restapi.domain.recipes.RecipeSort
import com.example.restapi.domain.recipes.matchesOptions
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class HomeState(
    /** Name of the signed-in user; null until the profile is loaded. */
    val userName: String? = null,
    val filter: RecipeFilter = RecipeFilter(),
    /** Values of the drop-downs; empty until the catalogue facets are loaded. */
    val facets: RecipeFacets = RecipeFacets(),
    /** Ids of the recipes that are in the database: they get a filled heart. */
    val savedIds: Set<Int> = emptySet(),
) {
    /** Options of the drop-downs, in a natural order instead of the order of the server. */
    val mealTypes: List<String>
        get() {
            val order = listOf("Breakfast", "Lunch", "Dinner", "Snack", "Appetizer", "Side Dish", "Dessert", "Beverage")
            return facets.mealTypes.sortedBy { order.indexOf(it).let { index -> if (index < 0) order.size else index } }
        }

    val cuisines: List<String> get() = facets.cuisines

    val difficulties: List<String>
        get() {
            val order = listOf("Easy", "Medium", "Hard")
            return facets.difficulties.sortedBy { order.indexOf(it).let { index -> if (index < 0) order.size else index } }
        }
}

internal sealed interface HomeAction {
    data class QueryChanged(val value: String) : HomeAction
    data class ToggleMealType(val value: String) : HomeAction
    data class ToggleCuisine(val value: String) : HomeAction
    data class ToggleDifficulty(val value: String) : HomeAction
    data class SortChanged(val value: RecipeSort) : HomeAction
    data object ClearFilters : HomeAction
    /** The list itself is reloaded by the screen (`refresh()`); this only retries the options of the drop-downs. */
    data object Refresh : HomeAction
    data class ToggleSaved(val recipe: Recipe) : HomeAction
    data object ShowIntroAgain : HomeAction
    data object SignOut : HomeAction
}

internal sealed interface HomeEvent {
    data object NavigateToOnboarding : HomeEvent
    data object NavigateToAuth : HomeEvent
}

internal class HomeViewModel(
    private val resetOnboarding: ResetOnboardingUseCase,
    private val getCurrentUser: GetCurrentUserUseCase,
    private val getRecipesPage: GetRecipesPageUseCase,
    private val getFacets: GetRecipeFacetsUseCase,
    private val observeSavedIds: ObserveSavedIdsUseCase,
    private val toggleSaved: ToggleSavedRecipeUseCase,
    private val logout: LogoutUseCase,
) : ViewModel() {

    private val log = Logger.withTag("HomeViewModel")

    private val _state = MutableStateFlow(HomeState())
    val state: StateFlow<HomeState> = _state.asStateFlow()

    private val _events = Channel<HomeEvent>(Channel.BUFFERED)
    val events: Flow<HomeEvent> = _events.receiveAsFlow()

    /**
     * The list. Every change of the search text, the sort order or a drop-down creates a new [Pager]
     * (so a new PagingSource), `flatMapLatest` forgets the previous one, and `cachedIn` keeps the loaded pages
     * alive while the screen rotates or sits in the back stack.
     *
     * The text and the sort order are answered by the server. It cannot combine several meal types or cuisines,
     * so the drop-downs filter every loaded page on the device; while one is active the pages are large,
     * because a page that is filtered down to nothing would never ask for the next one.
     */
    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    val recipes: Flow<PagingData<Recipe>> = _state
        .map { it.filter }
        .distinctUntilChanged()
        .debounce(SEARCH_DEBOUNCE_MS) // typing "pasta" must not send five requests
        .flatMapLatest { filter ->
            val config = if (filter.activeCount > 0) {
                PagingConfig(pageSize = FILTERED_PAGE_SIZE, initialLoadSize = FILTERED_PAGE_SIZE, enablePlaceholders = false)
            } else {
                PagingConfig(pageSize = PAGE_SIZE, initialLoadSize = PAGE_SIZE * 2, prefetchDistance = PAGE_SIZE / 2, enablePlaceholders = false)
            }
            Pager(config) { RecipesPagingSource(getRecipesPage, filter.query, filter.sort) }
                .flow
                .map { data -> data.filter { recipe -> recipe.matchesOptions(filter) } }
        }
        .cachedIn(viewModelScope)

    init {
        loadUser()
        loadFacets()
        observeSaved()
    }

    /**
     * An authorized request: the HTTP client adds the access token and, if the server says it has expired,
     * refreshes it by itself. Only when even the refresh fails the user has to sign in again.
     */
    private fun loadUser() {
        viewModelScope.launch {
            when (val result = getCurrentUser()) {
                is AppResult.Success -> _state.update { it.copy(userName = result.data.displayName) }
                is AppResult.Failure -> {
                    log.w { "Profile was not loaded: ${result.error}" }
                    if (result.error == AppError.Unauthorized) signOut()
                }
            }
        }
    }

    /** The hearts always show what is in the database, also right after the app is started. */
    private fun observeSaved() {
        viewModelScope.launch {
            observeSavedIds().collect { ids -> _state.update { it.copy(savedIds = ids) } }
        }
    }

    private fun loadFacets() {
        viewModelScope.launch {
            when (val result = getFacets()) {
                is AppResult.Success -> _state.update { it.copy(facets = result.data) }
                is AppResult.Failure -> log.w { "Filter options were not loaded: ${result.error}" }
            }
        }
    }

    fun onAction(action: HomeAction) {
        when (action) {
            is HomeAction.QueryChanged -> updateFilter { it.copy(query = action.value) }
            is HomeAction.ToggleMealType -> updateFilter { it.copy(mealTypes = it.mealTypes.toggled(action.value)) }
            is HomeAction.ToggleCuisine -> updateFilter { it.copy(cuisines = it.cuisines.toggled(action.value)) }
            is HomeAction.ToggleDifficulty -> updateFilter { it.copy(difficulties = it.difficulties.toggled(action.value)) }
            is HomeAction.SortChanged -> updateFilter { it.copy(sort = action.value) }
            HomeAction.ClearFilters -> updateFilter { it.copy(query = "", mealTypes = emptySet(), cuisines = emptySet(), difficulties = emptySet()) }
            is HomeAction.ToggleSaved -> viewModelScope.launch { toggleSaved(action.recipe) }
            HomeAction.Refresh -> if (_state.value.facets.cuisines.isEmpty()) loadFacets()
            HomeAction.ShowIntroAgain -> {
                log.i { "Intro requested again" }
                resetOnboarding()
                _events.trySend(HomeEvent.NavigateToOnboarding)
            }
            HomeAction.SignOut -> viewModelScope.launch { signOut() }
        }
    }

    private companion object {
        const val PAGE_SIZE = 10
        const val FILTERED_PAGE_SIZE = 50
        const val SEARCH_DEBOUNCE_MS = 300L
    }

    private fun updateFilter(transform: (RecipeFilter) -> RecipeFilter) =
        _state.update { it.copy(filter = transform(it.filter)) }

    private fun Set<String>.toggled(value: String): Set<String> = if (value in this) this - value else this + value

    private suspend fun signOut() {
        logout()
        _events.send(HomeEvent.NavigateToAuth)
    }
}
