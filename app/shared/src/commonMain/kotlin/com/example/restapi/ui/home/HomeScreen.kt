package com.example.restapi.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import com.example.restapi.domain.common.AppError
import com.example.restapi.domain.recipes.Recipe
import com.example.restapi.domain.recipes.RecipeSort
import com.example.restapi.ui.common.rememberAdaptiveLayout
import com.example.restapi.ui.common.RecipeListDetail
import com.example.restapi.ui.saved.SavedRoute
import com.example.restapi.ui.common.GlassSurface
import com.example.restapi.ui.common.ObserveEvents
import com.example.restapi.ui.common.glassBackdrop
import com.example.restapi.ui.common.message
import com.example.restapi.ui.recipes.RecipeCard
import com.example.restapi.ui.recipes.difficultyLabel
import com.example.restapi.ui.recipes.mealTypeLabel
import com.example.restapi.ui.recipes.sortLabel
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import restapi.app.shared.generated.resources.Res
import restapi.app.shared.generated.resources.filter_cuisine
import restapi.app.shared.generated.resources.filter_difficulty
import restapi.app.shared.generated.resources.filter_meal
import restapi.app.shared.generated.resources.home_clear_filters
import restapi.app.shared.generated.resources.ic_favorite
import restapi.app.shared.generated.resources.ic_restaurant
import restapi.app.shared.generated.resources.home_empty
import restapi.app.shared.generated.resources.home_greeting
import restapi.app.shared.generated.resources.home_heading
import restapi.app.shared.generated.resources.tab_recipes
import restapi.app.shared.generated.resources.tab_saved
import restapi.app.shared.generated.resources.home_refresh
import restapi.app.shared.generated.resources.home_shown
import restapi.app.shared.generated.resources.home_retry
import restapi.app.shared.generated.resources.home_search_hint
import restapi.app.shared.generated.resources.home_show_intro
import restapi.app.shared.generated.resources.home_sign_out
import restapi.app.shared.generated.resources.sort_label

/** The home of the app: two pages under a bottom navigation bar. */
@Composable
internal fun HomeRoute(
    onNavigateToOnboarding: () -> Unit,
    onNavigateToAuth: () -> Unit,
    onOpenRecipe: (Int) -> Unit,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val recipes = viewModel.recipes.collectAsLazyPagingItems()
    val layout = rememberAdaptiveLayout()
    // 0 = recipes from the network, 1 = saved recipes from the database (an Int, because it must survive rotation)
    var tab by rememberSaveable { mutableIntStateOf(0) }
    // The recipe shown in the right pane of the split layout; survives rotation and window resizing.
    var selectedId by rememberSaveable { mutableStateOf<Int?>(null) }

    ObserveEvents(viewModel.events) { event ->
        when (event) {
            HomeEvent.NavigateToOnboarding -> onNavigateToOnboarding()
            HomeEvent.NavigateToAuth -> onNavigateToAuth()
        }
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(Modifier.weight(1f)) {
            RecipeListDetail(
                layout = layout,
                selectedId = selectedId,
                onSelect = { selectedId = it },
                onOpenSeparately = onOpenRecipe,
            ) { modifier, onOpen, selected ->
                when (tab) {
                    // Page 1: the recipes from the network.
                    0 -> HomeScreen(
                        state = state,
                        recipes = recipes,
                        onAction = viewModel::onAction,
                        onOpenRecipe = onOpen,
                        modifier = modifier,
                        selectedId = selected,
                    )
                    // Page 2: what the SQL queries return from the database.
                    else -> SavedRoute(onOpenRecipe = onOpen, selectedId = selected, modifier = modifier)
                }
            }
        }
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            tonalElevation = 0.dp,
        ) {
            NavigationBarItem(
                selected = tab == 0,
                onClick = { tab = 0 },
                icon = { Icon(painterResource(Res.drawable.ic_restaurant), contentDescription = null) },
                label = { Text(stringResource(Res.string.tab_recipes)) },
            )
            NavigationBarItem(
                selected = tab == 1,
                onClick = { tab = 1 },
                icon = { Icon(painterResource(Res.drawable.ic_favorite), contentDescription = null) },
                label = { Text(stringResource(Res.string.tab_saved)) },
            )
        }
    }
}

/**
 * Recipes under a floating glass header. The grid scrolls below the header, so the photos blur through it.
 * The recipes arrive page by page: the next page is requested when the user nears the end of the list.
 */
@Composable
internal fun HomeScreen(
    state: HomeState,
    recipes: LazyPagingItems<Recipe>,
    onAction: (HomeAction) -> Unit,
    onOpenRecipe: (Int) -> Unit,
    modifier: Modifier = Modifier,
    selectedId: Int? = null,
) {
    val hazeState = rememberHazeState()
    val density = LocalDensity.current
    var headerHeight by remember { mutableStateOf(0.dp) }
    val refresh = recipes.loadState.refresh
    val append = recipes.loadState.append

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeContentPadding(),
    ) {
        // Everything inside is the "source" that the glass header blurs.
        Box(Modifier.fillMaxSize().hazeSource(hazeState).glassBackdrop()) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 320.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = headerHeight + 12.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Stable keys: the grid keeps its scroll position and animates correctly when the list changes.
                items(count = recipes.itemCount, key = recipes.itemKey { it.id }) { index ->
                    recipes[index]?.let { recipe ->
                        RecipeCard(
                            recipe = recipe,
                            onClick = { onOpenRecipe(recipe.id) },
                            selected = recipe.id == selectedId,
                            isSaved = recipe.id in state.savedIds,
                            onToggleSaved = { onAction(HomeAction.ToggleSaved(recipe)) },
                        )
                    }
                }

                // First load (or reload from the start).
                if (refresh is LoadState.Loading && recipes.itemCount == 0) {
                    item(span = { GridItemSpan(maxLineSpan) }) { LoadingIndicator() }
                }
                if (refresh is LoadState.Error && recipes.itemCount == 0) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        ErrorWithRetry(refresh.error.toAppError(), onRetry = { recipes.retry() })
                    }
                }
                if (refresh is LoadState.NotLoading && recipes.itemCount == 0) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = stringResource(Res.string.home_empty),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                // Next page.
                if (append is LoadState.Loading) {
                    item(span = { GridItemSpan(maxLineSpan) }) { LoadingIndicator() }
                }
                if (append is LoadState.Error) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        ErrorWithRetry(append.error.toAppError(), onRetry = { recipes.retry() })
                    }
                }
            }
        }

        HomeHeader(
            state = state,
            shownCount = recipes.itemCount,
            showCount = refresh is LoadState.NotLoading,
            hazeState = hazeState,
            onAction = onAction,
            onRefresh = {
                recipes.refresh()
                onAction(HomeAction.Refresh)
            },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .onSizeChanged { size -> headerHeight = with(density) { size.height.toDp() } + 8.dp },
        )
    }
}

@Composable
private fun LoadingIndicator() {
    Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Composable
private fun ErrorWithRetry(error: AppError, onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(error.message()),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Button(onClick = onRetry) { Text(stringResource(Res.string.home_retry)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeHeader(
    state: HomeState,
    shownCount: Int,
    showCount: Boolean,
    hazeState: HazeState,
    onAction: (HomeAction) -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val filter = state.filter

    GlassSurface(
        hazeState = hazeState,
        shape = RoundedCornerShape(28.dp),
        modifier = modifier.fillMaxWidth(),
        tintAlpha = 0.50f,
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = stringResource(Res.string.home_heading),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    state.userName?.let { name ->
                        Text(
                            text = stringResource(Res.string.home_greeting, name),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                AccountMenu(
                    onRefresh = onRefresh,
                    onShowIntro = { onAction(HomeAction.ShowIntroAgain) },
                    onSignOut = { onAction(HomeAction.SignOut) },
                )
            }

            OutlinedTextField(
                value = filter.query,
                onValueChange = { onAction(HomeAction.QueryChanged(it)) },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text(stringResource(Res.string.home_search_hint)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.35f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.35f),
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                ),
            )

            // Wraps to the next line on a narrow window, so every control is always reachable.
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MultiSelectDropdown(
                    title = stringResource(Res.string.filter_meal),
                    options = state.mealTypes,
                    selected = filter.mealTypes,
                    label = { mealTypeLabel(it) },
                    onToggle = { onAction(HomeAction.ToggleMealType(it)) },
                )
                MultiSelectDropdown(
                    title = stringResource(Res.string.filter_cuisine),
                    options = state.cuisines,
                    selected = filter.cuisines,
                    label = { it },
                    onToggle = { onAction(HomeAction.ToggleCuisine(it)) },
                )
                MultiSelectDropdown(
                    title = stringResource(Res.string.filter_difficulty),
                    options = state.difficulties,
                    selected = filter.difficulties,
                    label = { difficultyLabel(it) },
                    onToggle = { onAction(HomeAction.ToggleDifficulty(it)) },
                )
                SortDropdown(selected = filter.sort, onSelect = { onAction(HomeAction.SortChanged(it)) })
            }

            if (showCount) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(Res.string.home_shown, shownCount),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (filter.isActive) {
                        TextButton(onClick = { onAction(HomeAction.ClearFilters) }) {
                            Text(stringResource(Res.string.home_clear_filters))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountMenu(onRefresh: () -> Unit, onShowIntro: () -> Unit, onSignOut: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { expanded = true }) { Text("⋮", style = MaterialTheme.typography.titleLarge) }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.home_refresh)) },
                onClick = { expanded = false; onRefresh() },
            )
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.home_show_intro)) },
                onClick = { expanded = false; onShowIntro() },
            )
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.home_sign_out)) },
                onClick = { expanded = false; onSignOut() },
            )
        }
    }
}

/** A drop-down where several options can be ticked; the menu stays open until the user taps outside. */
@Composable
private fun MultiSelectDropdown(
    title: String,
    options: List<String>,
    selected: Set<String>,
    label: @Composable (String) -> String,
    onToggle: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        DropdownTrigger(
            text = if (selected.isEmpty()) title else "$title · ${selected.size}",
            highlighted = selected.isNotEmpty(),
            onClick = { expanded = true },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = option in selected, onCheckedChange = null)
                            Spacer(Modifier.width(12.dp))
                            Text(label(option))
                        }
                    },
                    onClick = { onToggle(option) },
                )
            }
        }
    }
}

@Composable
private fun SortDropdown(selected: RecipeSort, onSelect: (RecipeSort) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        DropdownTrigger(
            text = stringResource(Res.string.sort_label) + ": " + sortLabel(selected),
            highlighted = selected != RecipeSort.Default,
            onClick = { expanded = true },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            RecipeSort.entries.forEach { sort ->
                DropdownMenuItem(
                    text = { Text((if (sort == selected) "✓  " else "     ") + sortLabel(sort)) },
                    onClick = { expanded = false; onSelect(sort) },
                )
            }
        }
    }
}

@Composable
private fun DropdownTrigger(text: String, highlighted: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (highlighted) colors.primaryContainer.copy(alpha = 0.75f) else colors.surface.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, if (highlighted) colors.primary.copy(alpha = 0.6f) else colors.outline.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text, style = MaterialTheme.typography.labelLarge, color = colors.onSurface)
            Text("  ▾", style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
        }
    }
}
