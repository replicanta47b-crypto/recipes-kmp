package com.example.restapi.ui.saved

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.restapi.domain.favorites.ObserveSavedRecipesUseCase
import com.example.restapi.domain.favorites.RemoveSavedRecipeUseCase
import com.example.restapi.domain.favorites.SavedRecipe
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

internal data class SavedState(
    val recipes: List<SavedRecipe> = emptyList(),
    val isLoading: Boolean = true,
)

internal sealed interface SavedAction {
    data class Remove(val id: Int) : SavedAction
}

internal class SavedViewModel(
    observeSaved: ObserveSavedRecipesUseCase,
    private val removeSaved: RemoveSavedRecipeUseCase,
) : ViewModel() {

    /** Every change of the table (a heart tapped on the other page, a delete here) arrives by itself as a new list. */
    val state: StateFlow<SavedState> = observeSaved()
        .map { SavedState(recipes = it, isLoading = false) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SavedState())

    fun onAction(action: SavedAction) {
        when (action) {
            is SavedAction.Remove -> viewModelScope.launch { removeSaved(action.id) }
        }
    }
}
