package com.example.restapi.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeContentPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.example.restapi.ui.recipes.RecipeDetailRoute
import org.jetbrains.compose.resources.stringResource
import restapi.app.shared.generated.resources.Res
import restapi.app.shared.generated.resources.home_pick_recipe

/**
 * The list-detail layout. In a split window the list stays on the left and the chosen recipe opens on the right;
 * in a narrow window only the list is shown and a tap opens the recipe as a separate screen ([onOpenSeparately]).
 */
@Composable
internal fun RecipeListDetail(
    layout: AdaptiveLayout,
    selectedId: Int?,
    onSelect: (Int) -> Unit,
    onOpenSeparately: (Int) -> Unit,
    list: @Composable (modifier: Modifier, onOpen: (Int) -> Unit, selectedId: Int?) -> Unit,
) {
    if (layout.isSplit) {
        Row(Modifier.fillMaxSize()) {
            list(Modifier.weight(0.42f).fillMaxHeight(), onSelect, selectedId)
            Box(Modifier.weight(0.58f).fillMaxHeight()) {
                if (selectedId == null) {
                    DetailPlaceholder()
                } else {
                    RecipeDetailRoute(id = selectedId, onBack = null)
                }
            }
        }
    } else {
        list(Modifier.fillMaxSize(), onOpenSeparately, null)
    }
}

@Composable
private fun DetailPlaceholder() {
    Box(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeContentPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(Res.string.home_pick_recipe),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
