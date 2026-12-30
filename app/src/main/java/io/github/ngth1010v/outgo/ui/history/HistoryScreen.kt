package io.github.ngth1010v.outgo.ui.history

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.text.style.TextOverflow
import io.github.ngth1010v.outgo.ui.component.ConfirmDialog
import io.github.ngth1010v.outgo.ui.component.rememberDiscardGuard
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import io.github.ngth1010v.outgo.data.db.entity.TradeEntity
import io.github.ngth1010v.outgo.util.MonthKey
import io.github.ngth1010v.outgo.ui.component.OutgoSegmentedButton
import io.github.ngth1010v.outgo.ui.component.rememberSwipeLevel
import io.github.ngth1010v.outgo.ui.component.swipeShift
import io.github.ngth1010v.outgo.ui.component.swipeStep
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.ngth1010v.outgo.R
import io.github.ngth1010v.outgo.util.AppMode
import io.github.ngth1010v.outgo.ui.LocalAppContainer
import io.github.ngth1010v.outgo.ui.nav.HistoryType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    type: HistoryType,
    onBack: () -> Unit,
    onOpenTrade: (Long) -> Unit,
    dayStartMillis: Long? = null,
) {
    val container = LocalAppContainer.current
    val viewModel: HistoryViewModel = viewModel(
        key = "history-${type.arg}-${dayStartMillis ?: 0L}",
        factory = viewModelFactory {
            initializer {
                HistoryViewModel(
                    container.tradeRepository,
                    container.accountRepository,
                    container.categoryRepository,
                    type,
                    dayStartMillis,
                )
            }
        },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    LaunchedEffect(viewModel) { viewModel.refresh() }

    val items = state.items
    LoadMoreOnScrollEnd(listState, state.canLoadMore, viewModel::loadMore)

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        when (type) {
                            HistoryType.EXPENSE -> stringResource(R.string.home_expense_history)
                            HistoryType.INCOME -> stringResource(R.string.home_income_history)
                            HistoryType.TRANSFER -> stringResource(R.string.home_transfer_history)
                        },
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(painterResource(R.drawable.ph_caret_right), contentDescription = null, modifier = Modifier.rotate(180f))
                    }
                },
            )
        },
    ) { padding ->
        if (items.isEmpty() && !state.isLoading) {
            Column(
                modifier = Modifier.fillMaxSize().padding(padding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(stringResource(R.string.history_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            return@Scaffold
        }

        LazyColumn(state = listState, modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            historyItems(items, state.categoriesById, state.accountsById, onOpenTrade, openingIds = state.openingIds)
        }
    }
}

/**
 * The History tab: every expense, income and transfer in one list, newest first, narrowed by the
 * filter (type, account, category, dates, note, amount). [visible] re-reads the list when the tab
 * shows again.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryTabScreen(visible: Boolean, onOpenTrade: (Long) -> Unit, onOpenDay: (Int) -> Unit = {}) {
    val container = LocalAppContainer.current
    val viewModel = viewModel<HistoryViewModel>(
        key = "tab-history",
        factory = viewModelFactory {
            initializer {
                HistoryViewModel(container.tradeRepository, container.accountRepository, container.categoryRepository, null)
            }
        },
    )
    // The list is a one-shot fetch, not a Flow: re-read it whenever the tab is shown again (it
    // stays composed while hidden), e.g. after adding or editing a trade.
    LaunchedEffect(viewModel, visible) { viewModel.refresh() }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()
    val pendingTransfers by remember { container.tradeRepository.pendingCount }.collectAsStateWithLifecycle(0)
    // The Transfer filter's budget choices.
    val budgets by remember { container.budgetRepository.observeWithProgress(MonthKey.current()) }
        .collectAsStateWithLifecycle(emptyList())
    var showFilter by rememberSaveable { mutableStateOf(false) }
    // Trades waiting for the delete dialog; true: delete mode's "Delete all".
    var pendingDelete by remember { mutableStateOf<Pair<Set<Long>, Boolean>?>(null) }
    val openTrade by rememberUpdatedState(onOpenTrade)
    val actions = remember { HistoryRowActions(onEdit = { openTrade(it) }, onDelete = { pendingDelete = setOf(it) to false }) }
    fun exitSelection() {
        actions.selecting = false
        actions.selected = emptySet()
    }
    // Leaving the tab (or opening a trade) shuts a swiped row and drops delete mode with its selection.
    LaunchedEffect(visible) { if (!visible) actions.reset() }
    // With trades selected, leaving delete mode (its icon, Back, another tab) asks first.
    val leaveSelection = rememberDiscardGuard(
        dirty = visible && actions.selected.isNotEmpty(),
        onLeave = ::exitSelection,
        title = stringResource(R.string.history_leave_selection_title),
        message = stringResource(R.string.history_leave_selection_message),
        confirmLabel = stringResource(R.string.history_leave_selection_confirm),
        dismissLabel = stringResource(R.string.history_leave_selection_stay),
    )
    BackHandler(enabled = visible && actions.selecting && actions.selected.isEmpty()) { exitSelection() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val onRetry: (TradeEntity) -> Unit = { trade ->
        scope.launch {
            if (container.tradeRepository.settle(trade.id)) {
                viewModel.refresh()
            } else {
                val from = viewModel.state.value.accountsById[trade.accountId]?.name.orEmpty()
                Toast.makeText(context, context.getString(R.string.history_retry_not_enough, from), Toast.LENGTH_SHORT).show()
            }
        }
    }
    LoadMoreOnScrollEnd(listState, state.canLoadMore, viewModel::loadMore)
    // A new filter shows its list from the top, with nothing selected.
    LaunchedEffect(state.filter) {
        listState.scrollToItem(0)
        actions.selected = emptySet()
    }

    Scaffold(topBar = { CenterAlignedTopAppBar(title = { Text(stringResource(R.string.nav_history)) }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            HistoryFilterRow(
                state.filter, state.accountsById, state.categoriesById, budgets,
                onOpen = { showFilter = true },
                modifier = Modifier.padding(start = 16.dp, top = 4.dp, end = 8.dp),
                deleteMode = actions.selecting,
                onDeleteMode = {
                    if (actions.selecting) {
                        leaveSelection()
                    } else {
                        actions.swipedId = null
                        actions.selecting = true
                    }
                },
            )
            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxSize().padding(horizontal = 16.dp)
                    .onGloballyPositioned { actions.listBottom = it.boundsInWindow().bottom.toInt() },
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Unfinished transfers are a transfer matter: not shown while another type is picked.
                if (pendingTransfers > 0 && !AppMode.simple && (state.filter.type == null || state.filter.isTransfer)) {
                    item { PendingBanner(pendingTransfers) }
                }
                if (state.items.isEmpty()) {
                    if (!state.isLoading) {
                        item {
                            Text(
                                stringResource(R.string.history_empty),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    historyItems(
                        state.items, state.categoriesById, state.accountsById, onOpenTrade,
                        onRetry = onRetry, openingIds = state.openingIds, actions = actions,
                        onOpenDay = onOpenDay,
                    )
                }
            }
            AnimatedVisibility(actions.selecting, enter = expandVertically(), exit = shrinkVertically()) {
                SelectionBar(
                    count = actions.selected.size,
                    onClear = { actions.selected = emptySet() },
                    onDelete = { pendingDelete = actions.selected to true },
                )
            }
        }
    }
    pendingDelete?.let { (ids, bulk) ->
        ConfirmDialog(
            title = if (bulk) {
                pluralStringResource(R.plurals.history_delete_selected_title, ids.size, ids.size)
            } else {
                stringResource(R.string.history_delete_confirm_title)
            },
            message = if (bulk) stringResource(R.string.history_delete_selected_message) else "",
            confirmLabel = stringResource(R.string.common_delete),
            onConfirm = {
                viewModel.delete(ids)
                pendingDelete = null
                actions.swipedId = null
                if (bulk) exitSelection()
            },
            onDismiss = { pendingDelete = null },
        )
    }
    if (showFilter) {
        HistoryFilterSheet(
            state.filter, state.accountsById, state.categoriesById, budgets,
            onChange = viewModel::setFilter,
            onDismiss = { showFilter = false },
        )
    }
}

/** Delete mode's bar, right above the bottom bar: "Clear" unselects, "Delete all (n)" asks, then deletes. */
@Composable
private fun SelectionBar(count: Int, onClear: () -> Unit, onDelete: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedButton(onClick = onClear, enabled = count > 0, modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.history_clear_selection), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Button(
            onClick = onDelete,
            enabled = count > 0,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
            ),
            modifier = Modifier.weight(1f),
        ) {
            Text(stringResource(R.string.history_delete_selected, count), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
