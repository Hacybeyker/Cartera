package com.hacybeyker.cartera.core.ui.movement

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.hacybeyker.cartera.R
import com.hacybeyker.cartera.core.designsystem.sizes
import com.hacybeyker.cartera.core.designsystem.spacing
import com.hacybeyker.cartera.core.domain.movement.Movement
import com.hacybeyker.cartera.core.ui.format.formatted
import com.hacybeyker.cartera.core.ui.format.formattedSigned
import com.hacybeyker.cartera.core.ui.messageRes
import com.hacybeyker.cartera.core.ui.paging.PagedList
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

// Se pide la página siguiente cuando faltan estas filas por mostrar, para que llegue antes del final.
private const val PREFETCH_DISTANCE = 5

// Desde este tamaño de fuente del sistema (150 %), la fila apila el monto bajo la descripción y la fecha.
private const val STACKED_FONT_SCALE = 1.5f
private const val STACKED_DESCRIPTION_LINES = 3

/**
 * testTags de una lista de movimientos: `<lista>`, `<prefijo>_item_<id>`, `<prefijo>_mas_cargando`, `_mas_reintentar`
 * y `_volver_arriba`.
 */
class MovementListTags(val list: String, prefix: String) {
    private val item = "${prefix}_item_"
    val loadingMore = "${prefix}_mas_cargando"
    val retryLoadMore = "${prefix}_mas_reintentar"
    val backToTop = "${prefix}_volver_arriba"

    fun item(id: String) = item + id
}

/**
 * Lista paginada de movimientos. Pide la página siguiente al acercarse al final; si esa carga falla, muestra una
 * fila con Reintentar y mantiene lo ya cargado. Cuando la primera fila ya no se ve, ofrece volver arriba.
 */
@Composable
fun PagedMovementList(
    movements: PagedList<Movement>,
    tags: MovementListTags,
    onMovementClick: (String) -> Unit,
    onLoadMore: () -> Unit,
    onRetryLoadMore: () -> Unit,
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    header: LazyListScope.() -> Unit = {}
) {
    val currentOnLoadMore by rememberUpdatedState(onLoadMore)
    LaunchedEffect(state, movements.items.size, movements.canLoadMore) {
        if (!movements.canLoadMore) return@LaunchedEffect
        snapshotFlow {
            // Antes del primer layout no hay filas visibles: sin este cuidado, se pediría al abrir la pantalla.
            val layout = state.layoutInfo
            val lastVisible = layout.visibleItemsInfo.lastOrNull()?.index ?: return@snapshotFlow false
            lastVisible >= layout.totalItemsCount - PREFETCH_DISTANCE
        }.first { it }
        currentOnLoadMore()
    }
    // El scroll cambia en cada frame: con derivedStateOf solo se recompone cuando la lista deja el inicio o vuelve.
    val isScrolled by remember(state) { derivedStateOf { state.firstVisibleItemIndex > 0 } }
    val scope = rememberCoroutineScope()
    Box(modifier = modifier) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().testTag(tags.list),
            state = state,
            // La última fila puede subir por encima del botón de volver arriba.
            contentPadding = PaddingValues(bottom = MaterialTheme.sizes.floatingButtonClearance)
        ) {
            header()
            items(items = movements.items, key = { it.id }) { movement ->
                MovementRow(
                    movement = movement,
                    onClick = { onMovementClick(movement.id) },
                    modifier = Modifier.testTag(tags.item(movement.id))
                )
                HorizontalDivider()
            }
            loadMoreFooter(movements = movements, tags = tags, onRetry = onRetryLoadMore)
        }
        if (isScrolled) {
            BackToTopButton(
                onClick = { scope.launch { state.animateScrollToItem(0) } },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(MaterialTheme.spacing.md)
                    .testTag(tags.backToTop)
            )
        }
    }
}

@Composable
private fun BackToTopButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    SmallFloatingActionButton(onClick = onClick, modifier = modifier) {
        Icon(
            imageVector = Icons.Filled.KeyboardArrowUp,
            contentDescription = stringResource(R.string.movements_back_to_top)
        )
    }
}

private fun LazyListScope.loadMoreFooter(movements: PagedList<Movement>, tags: MovementListTags, onRetry: () -> Unit) {
    val error = movements.loadMoreError
    when {
        error != null -> item(key = tags.retryLoadMore) { LoadMoreError(message = error.messageRes(), tags, onRetry) }
        movements.isLoadingMore -> item(key = tags.loadingMore) { LoadingMore(tags) }
        else -> Unit
    }
}

@Composable
private fun LoadingMore(tags: MovementListTags) {
    val description = stringResource(R.string.common_loading)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(MaterialTheme.spacing.md)
            .testTag(tags.loadingMore)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun LoadMoreError(@StringRes message: Int, tags: MovementListTags, onRetry: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(MaterialTheme.spacing.md),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = stringResource(message), style = MaterialTheme.typography.bodyMedium)
        OutlinedButton(onClick = onRetry, modifier = Modifier.testTag(tags.retryLoadMore)) {
            Text(text = stringResource(R.string.movements_load_more_retry))
        }
    }
}

@Composable
fun MovementRow(movement: Movement, onClick: () -> Unit, modifier: Modifier = Modifier) {
    // Con la fuente grande, el monto al lado deja sin ancho a la descripción y parte la fecha: pasa debajo.
    val isStacked = LocalDensity.current.fontScale >= STACKED_FONT_SCALE
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = MaterialTheme.spacing.screen, vertical = MaterialTheme.spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.md),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryIllustration(category = movement.category, size = MaterialTheme.sizes.listIcon)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = movement.description,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = if (isStacked) STACKED_DESCRIPTION_LINES else 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = movement.date.formatted(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (isStacked) MovementAmount(movement)
        }
        if (!isStacked) MovementAmount(movement)
    }
}

@Composable
private fun MovementAmount(movement: Movement) {
    Text(
        text = movement.amount.formattedSigned(),
        style = MaterialTheme.typography.bodyLarge,
        color = if (movement.amount.amount.signum() > 0) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurface
        }
    )
}
