package com.example.restapi.ui.saved

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.example.restapi.domain.favorites.SavedRecipe
import com.example.restapi.ui.common.GlassSurface
import com.example.restapi.ui.common.glassBackdrop
import com.example.restapi.ui.recipes.SaveButton
import com.example.restapi.ui.recipes.difficultyLabel
import com.example.restapi.ui.recipes.formatRating
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import restapi.app.shared.generated.resources.Res
import restapi.app.shared.generated.resources.recipe_kcal
import restapi.app.shared.generated.resources.recipe_minutes
import restapi.app.shared.generated.resources.recipe_servings
import restapi.app.shared.generated.resources.saved_count
import restapi.app.shared.generated.resources.saved_empty
import restapi.app.shared.generated.resources.saved_heading

@Composable
internal fun SavedRoute(
    onOpenRecipe: (Int) -> Unit,
    selectedId: Int?,
    modifier: Modifier = Modifier,
    viewModel: SavedViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SavedScreen(state = state, onAction = viewModel::onAction, onOpenRecipe = onOpenRecipe, selectedId = selectedId, modifier = modifier)
}

/** The saved recipes, read from the database, under the same glass header style as the home page. */
@Composable
internal fun SavedScreen(
    state: SavedState,
    onAction: (SavedAction) -> Unit,
    onOpenRecipe: (Int) -> Unit,
    selectedId: Int?,
    modifier: Modifier = Modifier,
) {
    val hazeState = rememberHazeState()
    val density = LocalDensity.current
    var headerHeight by remember { mutableStateOf(0.dp) }

    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeContentPadding()) {
        Box(Modifier.fillMaxSize().hazeSource(hazeState).glassBackdrop()) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 320.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = headerHeight + 12.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                when {
                    state.isLoading -> item(span = { GridItemSpan(maxLineSpan) }) {
                        Box(Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    state.recipes.isEmpty() -> item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            text = stringResource(Res.string.saved_empty),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                    else -> items(state.recipes, key = { it.id }) { recipe ->
                        SavedRecipeCard(
                            recipe = recipe,
                            selected = recipe.id == selectedId,
                            onClick = { onOpenRecipe(recipe.id) },
                            onRemove = { onAction(SavedAction.Remove(recipe.id)) },
                        )
                    }
                }
            }
        }

        GlassSurface(
            hazeState = hazeState,
            shape = RoundedCornerShape(28.dp),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .fillMaxWidth()
                .onSizeChanged { size -> headerHeight = with(density) { size.height.toDp() } + 8.dp },
            tintAlpha = 0.50f,
        ) {
            Column(Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(Res.string.saved_heading),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (!state.isLoading) {
                    Text(
                        text = stringResource(Res.string.saved_count, state.recipes.size),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SavedRecipeCard(recipe: SavedRecipe, selected: Boolean, onClick: () -> Unit, onRemove: () -> Unit) {
    val photoState = rememberHazeState()
    val shape = RoundedCornerShape(28.dp)

    Box(
        Modifier
            .fillMaxWidth()
            .height(280.dp)
            .clip(shape)
            .border(if (selected) 3.dp else 0.dp, if (selected) MaterialTheme.colorScheme.primary else Color.Transparent, shape)
            .clickable(onClick = onClick),
    ) {
        AsyncImage(
            model = recipe.image,
            contentDescription = recipe.name,
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceContainer)
                .hazeSource(photoState),
            contentScale = ContentScale.Crop,
        )
        GlassSurface(
            hazeState = photoState,
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(10.dp),
            tintAlpha = 0.50f,
        ) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = recipe.name,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    // Always filled here: every card on this page is in the database. Tapping deletes the row.
                    SaveButton(isSaved = true, onClick = onRemove)
                }
                Text(
                    text = "${recipe.cuisine}  ·  ${difficultyLabel(recipe.difficulty)}  ·  ★ ${formatRating(recipe.rating)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = recipe.ingredients.take(4).joinToString(", "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(Res.string.recipe_minutes, recipe.totalMinutes) + "  ·  " +
                        stringResource(Res.string.recipe_servings, recipe.servings) + "  ·  " +
                        stringResource(Res.string.recipe_kcal, recipe.caloriesPerServing),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }
    }
}
