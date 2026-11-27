package com.hacybeyker.cartera.feature.movements.ui.detail

import android.content.ClipData
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import com.hacybeyker.cartera.R
import com.hacybeyker.cartera.core.designsystem.CarteraTheme
import com.hacybeyker.cartera.core.designsystem.component.BackTopBar
import com.hacybeyker.cartera.core.designsystem.component.ErrorState
import com.hacybeyker.cartera.core.designsystem.component.LabeledRow
import com.hacybeyker.cartera.core.designsystem.component.LoadingState
import com.hacybeyker.cartera.core.designsystem.sizes
import com.hacybeyker.cartera.core.designsystem.spacing
import com.hacybeyker.cartera.core.ui.LoadUiState
import com.hacybeyker.cartera.core.ui.format.formatted
import com.hacybeyker.cartera.core.ui.format.formattedSigned
import com.hacybeyker.cartera.core.ui.isRetryable
import com.hacybeyker.cartera.core.ui.messageRes
import com.hacybeyker.cartera.core.ui.movement.CategoryIllustration
import com.hacybeyker.cartera.core.ui.movement.labelRes
import com.hacybeyker.cartera.core.ui.preview.previewMovements
import com.hacybeyker.cartera.feature.movements.domain.model.MovementDetail
import com.hacybeyker.cartera.feature.movements.ui.MovementDetailTestTags
import com.hacybeyker.cartera.feature.movements.ui.channelLabel
import com.hacybeyker.cartera.feature.movements.ui.statusLabel
import kotlinx.coroutines.launch

@Composable
fun MovementDetailContent(
    uiState: MovementDetailUiState,
    onAction: (MovementDetailAction) -> Unit,
    onBack: () -> Unit,
    onBreakdownClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snackbarHostState = remember { SnackbarHostState() }
    UserMessageEffect(
        message = uiState.userMessage,
        snackbarHostState = snackbarHostState,
        onShown = { onAction(MovementDetailAction.UserMessageShown) }
    )
    Box(modifier = modifier.fillMaxSize().testTag(MovementDetailTestTags.SCREEN)) {
        Column(modifier = Modifier.fillMaxSize()) {
            BackTopBar(title = stringResource(R.string.movement_detail_title), onBack = onBack)
            val error = uiState.detail.error
            val detail = uiState.detail.content
            when {
                uiState.detail.isLoading -> LoadingState(screen = MovementDetailTestTags.STATES)
                error != null -> ErrorState(
                    screen = MovementDetailTestTags.STATES,
                    message = stringResource(error.messageRes()),
                    onRetry = { onAction(MovementDetailAction.RetryClicked) }.takeIf { error.isRetryable }
                )
                detail != null -> DetailBody(
                    detail = detail,
                    onOperationNumberCopied = { onAction(MovementDetailAction.OperationNumberCopied) },
                    onBreakdownClick = onBreakdownClick
                )
            }
        }
        SnackbarHost(hostState = snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter)) { data ->
            Snackbar(snackbarData = data, modifier = Modifier.testTag(MovementDetailTestTags.MESSAGE))
        }
    }
}

/** Muestra el aviso pendiente y lo confirma cuando el snackbar se fue; si la pantalla se va antes, sigue pendiente. */
@Composable
private fun UserMessageEffect(
    message: MovementDetailMessage?,
    snackbarHostState: SnackbarHostState,
    onShown: () -> Unit
) {
    if (message == null) return
    val text = stringResource(message.textRes())
    val currentOnShown by rememberUpdatedState(onShown)
    LaunchedEffect(message, snackbarHostState) {
        snackbarHostState.showSnackbar(text)
        currentOnShown()
    }
}

@StringRes
private fun MovementDetailMessage.textRes(): Int = when (this) {
    MovementDetailMessage.OPERATION_NUMBER_COPIED -> R.string.movement_operation_number_copied
}

@Composable
private fun DetailBody(detail: MovementDetail, onOperationNumberCopied: () -> Unit, onBreakdownClick: () -> Unit) {
    val movement = detail.movement
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = MaterialTheme.spacing.md),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CategoryIllustration(category = movement.category, size = MaterialTheme.sizes.listIcon)
        Text(
            text = movement.amount.formattedSigned(),
            modifier = Modifier.testTag(MovementDetailTestTags.AMOUNT),
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            text = movement.description,
            modifier = Modifier.padding(horizontal = MaterialTheme.spacing.screen),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center
        )
        HorizontalDivider()
        LabeledRow(label = stringResource(R.string.movement_date), value = movement.date.formatted())
        LabeledRow(
            label = stringResource(R.string.movement_category),
            value = stringResource(movement.category.labelRes())
        )
        OperationNumberRow(operationNumber = detail.operationNumber, onCopied = onOperationNumberCopied)
        LabeledRow(label = stringResource(R.string.movement_channel), value = channelLabel(detail.channel))
        LabeledRow(label = stringResource(R.string.movement_status), value = statusLabel(detail.status))
        LabeledRow(label = stringResource(R.string.movement_counterparty), value = detail.counterpartyName)
        LabeledRow(label = stringResource(R.string.movement_reference), value = detail.counterpartyReference)
        Button(
            onClick = onBreakdownClick,
            modifier = Modifier
                .fillMaxWidth()
                .padding(MaterialTheme.spacing.screen)
                .testTag(MovementDetailTestTags.BREAKDOWN)
        ) {
            Text(text = stringResource(R.string.movement_view_breakdown))
        }
    }
}

/** Copia desde la UI, que es quien tiene el portapapeles: el ViewModel solo se entera de que se copió. */
@Composable
private fun OperationNumberRow(operationNumber: String, onCopied: () -> Unit) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val label = stringResource(R.string.movement_operation_number)
    val copyDescription = stringResource(R.string.movement_copy_operation_number_description)
    Row(verticalAlignment = Alignment.CenterVertically) {
        LabeledRow(label = label, value = operationNumber, modifier = Modifier.weight(1f))
        TextButton(
            onClick = {
                scope.launch {
                    clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(label, operationNumber)))
                    onCopied()
                }
            },
            modifier = Modifier
                .padding(end = MaterialTheme.spacing.xs)
                .testTag(MovementDetailTestTags.COPY_OPERATION_NUMBER)
                .semantics { contentDescription = copyDescription }
        ) {
            Text(text = stringResource(R.string.movement_copy_operation_number))
        }
    }
}

@PreviewLightDark
@Composable
private fun MovementDetailContentPreview() {
    CarteraTheme {
        MovementDetailContent(
            uiState = MovementDetailUiState(
                detail = LoadUiState(
                    isLoading = false,
                    content = MovementDetail(
                        movement = previewMovements.first(),
                        operationNumber = "20000001",
                        channel = "POS",
                        status = "COMPLETED",
                        counterpartyName = "Supermercado La Canasta",
                        counterpartyReference = "VISA ****9034"
                    )
                )
            ),
            onAction = {},
            onBack = {},
            onBreakdownClick = {}
        )
    }
}
