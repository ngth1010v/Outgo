package io.github.ngth1010v.outgo.ui.trade

import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.focus.FocusRequester
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.clickable
import androidx.compose.material3.IconButton
import androidx.compose.runtime.key
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarDuration
import io.github.ngth1010v.outgo.ui.component.SwipeableSnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Density
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.ngth1010v.outgo.R
import io.github.ngth1010v.outgo.ui.nav.placedIf
import io.github.ngth1010v.outgo.data.db.dao.BudgetWithProgress
import io.github.ngth1010v.outgo.data.db.entity.AccountEntity
import io.github.ngth1010v.outgo.data.db.entity.CategoryEntity
import io.github.ngth1010v.outgo.domain.CategoryKind
import io.github.ngth1010v.outgo.domain.TradeType
import io.github.ngth1010v.outgo.ui.LocalAppContainer
import io.github.ngth1010v.outgo.ui.component.rememberDiscardGuard
import io.github.ngth1010v.outgo.ui.component.EditorButtons
import io.github.ngth1010v.outgo.ui.component.EditorTitle
import io.github.ngth1010v.outgo.ui.theme.CardColor
import io.github.ngth1010v.outgo.util.ThemePrefs
import io.github.ngth1010v.outgo.ui.theme.WarningDarkYellow
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.material3.OutlinedButton
import io.github.ngth1010v.outgo.ui.component.OutgoSegmentedButton
import io.github.ngth1010v.outgo.ui.component.AmountField
import io.github.ngth1010v.outgo.ui.component.ConfirmDialog
import io.github.ngth1010v.outgo.ui.component.AccountSheet
import io.github.ngth1010v.outgo.ui.component.BudgetSheet
import io.github.ngth1010v.outgo.ui.component.GroupedPickerSheet
import io.github.ngth1010v.outgo.ui.category.SectionHeader
import io.github.ngth1010v.outgo.ui.component.SectionSwitch
import io.github.ngth1010v.outgo.ui.component.ExceptionBadge
import io.github.ngth1010v.outgo.ui.component.IconView
import io.github.ngth1010v.outgo.ui.component.PickCell
import io.github.ngth1010v.outgo.ui.component.rememberSwipeLevel
import io.github.ngth1010v.outgo.ui.component.swipeNeighbor
import io.github.ngth1010v.outgo.ui.component.swipeShift
import io.github.ngth1010v.outgo.ui.component.swipeStep
import io.github.ngth1010v.outgo.util.DateTimePrefs
import io.github.ngth1010v.outgo.util.formatDate
import io.github.ngth1010v.outgo.util.formatTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TradeScreen(
    editingTradeId: Long?,
    onClose: () -> Unit,
    visible: Boolean = true,
    /** Edits this transaction of the draft list instead of a saved one. */
    editingDraftId: Long? = null,
    /** The Add screen's "Draft (n)" button. */
    onOpenDrafts: () -> Unit = {},
) {
    val container = LocalAppContainer.current
    val viewModel: TradeViewModel = viewModel(
        key = "trade-$editingTradeId-$editingDraftId",
        factory = viewModelFactory {
            initializer {
                TradeViewModel(
                    container.categoryRepository,
                    container.accountRepository,
                    container.tradeRepository,
                    container.budgetRepository,
                    container.settingRepository,
                    container.draftStore,
                    container.appModeRepository,
                    editingTradeId,
                    editingDraftId,
                )
            }
        },
    )
    // The tab stays composed: on coming back, re-read the quick picks so a category edited meanwhile
    // (name, icon, parent budget exception) shows as it is now. Not on first show: init loads them.
    var wasHidden by remember { mutableStateOf(false) }
    LaunchedEffect(visible) {
        if (!visible) {
            wasHidden = true
            // Errors marked by an earlier save don't greet the user on coming back.
            viewModel.clearErrors()
        } else if (wasHidden) {
            viewModel.refreshPickers()
        }
    }
    // A new trade's time follows the clock while the form is on screen, and on coming back to it
    // (from another tab, or the app from the background) until the user picks a date or time.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(visible, lifecycle) {
        if (!visible) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                viewModel.refreshTime()
                delay(TIME_REFRESH_MS)
            }
        }
    }
    val state by viewModel.state.collectAsStateWithLifecycle()
    // A new trade starts at its amount: focused, keyboard up, when the tab is shown with nothing
    // typed yet. A form already holding an amount is left alone, so the keyboard doesn't cover it
    // and its save button. After the first frame, so the keyboard never holds up the cold start's
    // first paint.
    val amountFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(visible) {
        if (!visible || editingTradeId != null || editingDraftId != null) return@LaunchedEffect
        withFrameNanos { }
        val now = viewModel.state.value
        if (now.amount > 0 && PredictField.AMOUNT !in now.predicted) return@LaunchedEffect
        runCatching { amountFocus.requestFocus() }
        keyboard?.show()
    }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showAllCategories by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    // Expense <-> Income <-> Transfer; past either end the tab level takes the swipe.
    val typeSwipe = rememberSwipeLevel { next, _ ->
        val type = TRADE_TYPES.getOrNull(TRADE_TYPES.indexOf(state.type) + if (next) 1 else -1)
        if (state.isEditing || state.simple || type == null) null else { { viewModel.onTypeChange(type) } }
    }
    // Editing only: the loaded trade's fields, to tell whether leaving would drop changes.
    val fields = listOf(state.type, state.amount, state.selectedCategory?.id, state.selectedAccountId, state.selectedToAccountId, state.occurredAt, state.note, state.effectiveToBudget?.id)
    var initialFields by remember { mutableStateOf<List<Any?>?>(null) }
    LaunchedEffect(state.isLoading) { if (!state.isLoading && initialFields == null) initialFields = fields }
    val cancel = if (state.isEditing) rememberDiscardGuard(initialFields != null && fields != initialFields, onClose) else onClose
    // The Add tab's form: Back with something typed asks before the app closes and drops it.
    var askDiscardInput by remember { mutableStateOf(false) }
    var leaveAfterDiscard by remember { mutableStateOf(false) }
    val backDispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    // Off while the keyboard is up: Back then only hides it. The keyboard's own Back callback was
    // registered before the first digit turned this one on, so this one would be called instead.
    BackHandler(enabled = !state.isEditing && visible && state.hasInput && !WindowInsets.isImeVisible) { askDiscardInput = true }
    // Once the input is gone this handler is off, so passing Back on does what Back would have done.
    LaunchedEffect(leaveAfterDiscard, state.hasInput) {
        if (leaveAfterDiscard && !state.hasInput) {
            leaveAfterDiscard = false
            backDispatcher?.onBackPressed()
        }
    }
    if (askDiscardInput) {
        ConfirmDialog(
            title = stringResource(R.string.trade_discard_input_title),
            message = stringResource(R.string.trade_discard_input_message),
            confirmLabel = stringResource(R.string.discard_confirm),
            dismissLabel = stringResource(R.string.discard_keep_editing),
            onConfirm = {
                askDiscardInput = false
                viewModel.discardInput()
                leaveAfterDiscard = true
            },
            onDismiss = { askDiscardInput = false },
        )
    }
    val savedLabel = stringResource(R.string.trade_saved)
    val undoLabel = stringResource(R.string.trade_undo)
    val draftedLabel = stringResource(R.string.draft_added)
    val cleanedLabel = stringResource(R.string.trade_cleaned)
    val resources = LocalContext.current.resources
    // The save button's sideways shake, in dp, played once per save tapped with errors.
    val saveShake = remember { Animatable(0f) }
    LaunchedEffect(state.invalidSaveCount) {
        if (state.invalidSaveCount == 0) return@LaunchedEffect
        saveShake.snapTo(0f)
        saveShake.animateTo(
            0f,
            keyframes {
                durationMillis = 250
                -5f at 40
                5f at 90
                -3f at 140
                3f at 190
            },
        )
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collectLatest { event ->
            when (event) {
                is TradeEvent.Saved -> {
                    val result = snackbarHostState.showSnackbar(savedLabel, actionLabel = undoLabel, duration = SnackbarDuration.Short)
                    if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                        viewModel.undo(event.tradeId)
                    }
                }
                is TradeEvent.Drafted -> {
                    val result = snackbarHostState.showSnackbar(draftedLabel, actionLabel = undoLabel, duration = SnackbarDuration.Short)
                    if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                        viewModel.undoDraft(event.draftId)
                    }
                }
                TradeEvent.Cleaned -> {
                    val result = snackbarHostState.showSnackbar(cleanedLabel, actionLabel = undoLabel, duration = SnackbarDuration.Short)
                    if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) viewModel.undoClean()
                }
                is TradeEvent.Pushed -> scope.launch {
                    snackbarHostState.showSnackbar(resources.getQuantityString(R.plurals.draft_pushed, event.count, event.count))
                }
                TradeEvent.SavedAndClose, TradeEvent.DeletedAndClose -> onClose()
                is TradeEvent.Error -> scope.launch { snackbarHostState.showSnackbar(event.message) }
            }
        }
    }

    Scaffold(snackbarHost = { SwipeableSnackbarHost(snackbarHostState) }) { padding ->
        // The Add form fills the screen (without the keyboard, so it doesn't jump when that shows):
        // what is left over widens the gaps around the amount, see TradeForm.
        BoxWithConstraints(Modifier.fillMaxSize().swipeStep(typeSwipe).padding(padding)) {
        val topPadding = if (state.isEditing) 16.dp else 0.dp
        val bottomPadding = 16.dp
        val fillHeight = if (state.isEditing) 0.dp else maxHeight - topPadding - bottomPadding
        Layout(
            modifier = Modifier
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, top = topPadding, end = 16.dp, bottom = bottomPadding)
                .heightIn(min = fillHeight),
            content = {
            // Add screen: the toggle sits half its 40dp outline lower. The body's minimum shrinks by as
            // much, so the quick-pick panel (placed from the bottom, see TradeForm) stays put.
            Column(Modifier.padding(top = if (state.isEditing) 0.dp else TOGGLE_DROP)) {
                if (state.isEditing) {
                    EditorTitle(
                        stringResource(if (state.isDraftEdit) R.string.draft_edit_title else R.string.trade_edit_title),
                        onBack = cancel,
                        modifier = Modifier.padding(bottom = 12.dp),
                    )
                }
                // Simple mode has no toggle; the Add screen keeps its room, so the rest sits as in expert mode.
                if (!state.simple || !state.isEditing) Box(Modifier.placedIf(!state.simple)) {
                    ExpenseIncomeToggle(type = state.type, onTypeChange = viewModel::onTypeChange, enabled = !state.locked)
                }
            }
            // Passes on the height left under the toggle as each form's minimum.
            Box(propagateMinConstraints = true) {
                @Composable
                fun form(shown: TradeUiState, modifier: Modifier, shake: () -> Float = { 0f }, focus: FocusRequester? = null) = TradeForm(
                    state = shown,
                    viewModel = viewModel,
                    amountFocus = focus,
                    onSeeAll = { showAllCategories = true },
                    onClose = cancel,
                    onDelete = { showDeleteConfirm = true },
                    onOpenDrafts = onOpenDrafts,
                    saveShake = shake,
                    modifier = modifier,
                )
                form(state, Modifier.swipeShift(typeSwipe), { saveShake.value }, amountFocus)
                // The neighbor types' forms, as the type switch would show them.
                if (typeSwipe.moving) {
                    listOf(-1, 1).forEach { page ->
                        TRADE_TYPES.getOrNull(TRADE_TYPES.indexOf(state.type) + page)?.let { type ->
                            // Its own predictions (account, ...), so it doesn't change when the swipe lands.
                            val shown = remember(state, type) { viewModel.preview(type) }
                            form(shown, Modifier.swipeNeighbor().swipeShift(typeSwipe, page))
                        }
                    }
                }
            }
            },
        ) { (header, body), constraints ->
            // A Column, except the body's minimum height is what the header leaves of the minimum.
            val top = header.measure(constraints.copy(minHeight = 0))
            val rest = body.measure(constraints.copy(minHeight = (constraints.minHeight - top.height).coerceAtLeast(0)))
            layout(constraints.maxWidth, top.height + rest.height) {
                top.place(0, 0)
                rest.place(0, top.height)
            }
        }
        }
    }

    if (showAllCategories) {
        AllCategoriesSheet(
            type = state.type,
            selectedId = state.selectedCategory?.id.takeIf { PredictField.CATEGORY !in state.predicted },
            onSelect = {
                viewModel.onCategorySelected(it)
                showAllCategories = false
            },
            onDismiss = { showAllCategories = false },
        )
    }

    if (showDeleteConfirm && state.isDraftEdit) {
        // Not in the balances yet: removing a draft needs no warning, just the question.
        ConfirmDialog(
            title = stringResource(R.string.draft_remove_confirm_title),
            message = "",
            onConfirm = {
                showDeleteConfirm = false
                viewModel.deleteEditingTrade()
            },
            onDismiss = { showDeleteConfirm = false },
        )
    } else if (showDeleteConfirm) {
        ConfirmDialog(
            title = stringResource(R.string.history_delete_confirm_title),
            // Allowed, but said first: deleting (an income, say) takes this account below 0.
            message = state.overdrawnByDelete?.takeIf { !state.simple }?.let { stringResource(R.string.trade_delete_negative_warning, it.name) }.orEmpty(),
            onConfirm = {
                showDeleteConfirm = false
                viewModel.deleteEditingTrade()
            },
            onDismiss = { showDeleteConfirm = false },
        )
    }
}

/** How often the shown time of a new trade catches up with the clock. */
private const val TIME_REFRESH_MS = 30_000L

/** Between the form's sections: type toggle, amount, quick picks, fields, buttons. */
private val SECTION_GAP = 16.dp

/** Around the amount section, at least. */
private val WIDE_GAP = SECTION_GAP * 2

/** Above the buttons. */
private val BUTTONS_GAP = WIDE_GAP * 0.6f

/** How far the Add screen's type toggle sits below the top: half its 40dp outline. */
private val TOGGLE_DROP = 20.dp

/** The type toggle's 48dp touch target reaches this far below its 40dp outline. */
private val TOGGLE_SLACK = 4.dp

/** About how far a line of text's glyphs sit below its top: taken off a gap above text to make it look even. */
private val TEXT_INSET = 4.dp

/** Simple mode's Add screen: the amount goes up this far into the room of the hidden type toggle, or it looks low. */
private val SIMPLE_AMOUNT_LIFT = 20.dp

/** How far the amount's digits sit above the bottom of their line. */
private val AMOUNT_BOTTOM_INSET = 6.dp

/** Taken off the gap over the exception row: its title sits lower in its row than a field's label. */
private val EXEMPT_ROW_LIFT = 4.dp

/**
 * The usual height of what sits under the quick-pick panel: the exception row, a labelled field
 * (account, or the budgets), date/time, note, and the buttons. Text lines follow the font size.
 * The same in simple mode, which has no account field: the panel stays put, what is under it moves up.
 * ponytail: mirrors those composables' sizes by hand; update it when they change.
 */
private fun Density.restReference(): Int {
    val field = maxOf(24.dp.toPx(), 24.sp.toPx()) + 24.dp.toPx() // icon or bodyLarge line + 2 x 12dp padding
    val row = 10.dp.toPx() + maxOf(28.dp.toPx(), 20.sp.toPx()) // SectionHeader: 6dp + 4dp padding around its line
    val label = 20.sp.toPx() // labelLarge line
    val button = maxOf(48.dp.toPx(), 20.sp.toPx() + 16.dp.toPx())
    val gaps = (SECTION_GAP - TEXT_INSET - EXEMPT_ROW_LIFT).toPx() + 2 * FIELD_GAP.toPx() + BUTTONS_GAP.toPx()
    return (gaps + row + label + 3 * field + button).roundToInt()
}

/**
 * How much taller than [state]'s own quick-pick panel the tallest type's is, at a form width in px.
 * Only the rows' cells differ between types: their names wrap to as many lines as
 * [ThemePrefs.nameLines] lets them, and a row with nothing to pick is just a line of text.
 * ponytail: mirrors [PickerCard], [PickerSection] and [PickCell] by hand; update it when they change.
 */
@Composable
private fun rememberPanelNames(state: TradeUiState): (Int) -> Int {
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    val nameStyle = MaterialTheme.typography.labelSmall
    val emptyStyle = MaterialTheme.typography.bodySmall
    val noCategories = stringResource(R.string.trade_no_categories)
    val noAccounts = stringResource(R.string.trade_no_accounts)
    val lines = ThemePrefs.nameLines
    return remember(state.type, state.simple, state.pickers, state.accounts, state.transferFromIds, state.transferToIds, density, lines, nameStyle, noCategories, noAccounts) {
        fun Density.row(names: List<String>, empty: String, width: Int): Int {
            if (names.isEmpty()) return measurer.measure(empty, emptyStyle, constraints = Constraints(maxWidth = width)).size.height
            // The cells' widths as a Row shares them out: the first ones take what rounding leaves or lacks.
            val cell = (width / 5f).roundToInt()
            val left = width - cell * 5
            return 56.dp.roundToPx() + names.withIndex().maxOf { (i, name) ->
                val room = cell + (if (i < abs(left)) left.sign else 0) - 2 * 4.dp.roundToPx()
                measurer.measure(name, nameStyle, TextOverflow.Ellipsis, maxLines = lines, constraints = Constraints(maxWidth = room.coerceAtLeast(0))).size.height
            }
        }
        fun Density.rows(type: Int, width: Int): Int {
            if (type == TradeType.TRANSFER) {
                return row(state.fromPicks.map { it.name }, noAccounts, width) + row(state.toPicks.map { it.name }, noAccounts, width)
            }
            val picker = state.pickers[type]
            return row(picker?.recent.orEmpty().take(5).map { it.name }, noCategories, width) +
                row(picker?.top.orEmpty().take(5).map { it.name }, noCategories, width)
        }
        // Measured once per width, not on every frame of an animation under the panel.
        val byWidth = HashMap<Int, Int>()
        return@remember { formWidth: Int ->
            byWidth.getOrPut(formWidth) {
                with(density) {
                    val width = (formWidth - 2 * 12.dp.roundToPx()).coerceAtLeast(0)
                    // Simple mode has one type only.
                    val types = if (state.simple) listOf(state.type) else TRADE_TYPES
                    types.maxOf { rows(it, width) } - rows(state.type, width)
                }
            }
        }
    }
}

/** [content], with a layer over it that eats the taps when [locked]. */
@Composable
private fun Locked(locked: Boolean, content: @Composable () -> Unit) {
    if (!locked) return content()
    Box {
        content()
        Box(Modifier.matchParentSize().pointerInput(Unit) { detectTapGestures { } })
    }
}

/** Between the fields of the fields section (account, budgets, date/time, note). */
private val FIELD_GAP = 8.dp

private val TRADE_TYPES = listOf(CategoryKind.EXPENSE, CategoryKind.INCOME, TradeType.TRANSFER)

/** Everything below the type toggle; drawn once per type while a type swipe moves. */
@Composable
private fun TradeForm(
    state: TradeUiState,
    viewModel: TradeViewModel,
    /** The shown form's amount field; null on the neighbor forms a type swipe draws. */
    amountFocus: FocusRequester?,
    onSeeAll: () -> Unit,
    onClose: () -> Unit,
    onDelete: () -> Unit,
    onOpenDrafts: () -> Unit,
    saveShake: () -> Float,
    modifier: Modifier = Modifier,
) {
    val errors = state.shownErrors
    @Composable
    fun errorFor(error: TradeError, message: Int): String? = if (error in errors) stringResource(message) else null
    val selfTransferBudgetError = errorFor(TradeError.SELF_TRANSFER_BUDGET, R.string.trade_error_self_transfer_budget)
    val pickedCategoryId = state.selectedCategory?.id.takeIf { PredictField.CATEGORY !in state.predicted }
    // The "Don't count toward budgets / savings" row at the top of the fields.
    val exemptShown = if (state.type == CategoryKind.EXPENSE) state.showBudgetExempt else state.showSavingExempt
    // The transfer's longest messages under its panel, measured at the form's width: room for them
    // is kept under every type's panel, so they never push the buttons off the screen.
    val measurer = rememberTextMeasurer()
    val messageStyle = MaterialTheme.typography.bodySmall
    val selfNote = stringResource(R.string.trade_self_transfer_note)
    val selfBudgetMessage = stringResource(R.string.trade_error_self_transfer_budget)
    val fromMessage = stringResource(R.string.trade_error_account)
    val toMessage = stringResource(R.string.trade_error_to_account)
    // Three blocks: the amount section, the quick-pick panel, and the rest (fields, buttons). An
    // automatic transfer shows its fields but takes no input: a layer on top of each eats the taps.
    // With nothing picked the amount sits in the middle of its own line and the chip's; it goes up to
    // make room for the chip. Per type: another type's form starts where it should be.
    val nothingPicked = if (state.isTransfer) state.selectedAccount == null && state.selectedToAccount == null else state.selectedCategory == null
    val amountDrop = key(state.type) { animateDpAsState(if (nothingPicked) CHIP_HEIGHT / 2 else 0.dp, tween(CHIP_MS), label = "amountDrop") }
    val panelNames = rememberPanelNames(state)
    // How much taller than one line the picked names under the amount are; set as they are measured.
    val chipExtra = remember { IntArray(1) }
    Layout(
        modifier = modifier,
        content = {
            Locked(state.locked) {
                Column {
                    // In front of the chip, which slides out from behind it.
                    Column(Modifier.zIndex(1f).graphicsLayer { translationY = amountDrop.value.toPx() }) {
                        AmountField(
                            // A predicted amount shows faded where the "0" goes; typing replaces it.
                            amount = if (PredictField.AMOUNT in state.predicted) 0 else state.amount,
                            predicted = if (PredictField.AMOUNT in state.predicted) state.amount else 0,
                            onAmountChange = viewModel::onAmountChange,
                            isIncome = state.type == CategoryKind.INCOME,
                            isTransfer = state.isTransfer,
                            // Its own height only: the amount and its chip read as one section.
                            minHeight = 0.dp,
                            focusRequester = amountFocus ?: remember { FocusRequester() },
                        )
                        ErrorText(errorFor(TradeError.AMOUNT, R.string.trade_error_amount), centered = true)
                    }

                        // Its row's height is kept with nothing picked, so the amount section stays the same size
                        // and the quick picks don't move when something is picked.
                        Box(
                            Modifier
                                .layout { measurable, constraints ->
                                    val placeable = measurable.measure(constraints)
                                    chipExtra[0] = placeable.height - CHIP_HEIGHT.roundToPx()
                                    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                                }
                                .fillMaxWidth()
                                .heightIn(min = CHIP_HEIGHT),
                        ) {
                            if (state.isTransfer) {
                                SelectedAccountsChip(state, onDismiss = viewModel::dismissPrediction)
                            } else {
                                key(state.type) {
                                    SelectedCategoryChip(
                                        state.selectedParentCategory,
                                        state.selectedCategory,
                                        predicted = PredictField.CATEGORY in state.predicted,
                                        onDismiss = { viewModel.dismissPrediction(PredictField.CATEGORY) },
                                    )
                                }
                            }
                        }
                        if (!state.isTransfer) ErrorText(errorFor(TradeError.CATEGORY, R.string.trade_error_category), centered = true)
                }
            }
            Locked(state.locked) {
                Column {
                        if (state.isTransfer) {
                            TransferAccountPanel(state = state, viewModel = viewModel)
                        } else {
                            // Both quick-pick rows share one card, like the rows on the Accounts and Categories screens.
                            PickerCard {
                                CategoryPickerSection(
                                    title = stringResource(R.string.trade_recent),
                                    categories = state.picker.recent,
                                    selectedId = pickedCategoryId,
                                    onSelect = viewModel::onCategorySelected,
                                    onSeeAll = onSeeAll,
                                )
                                Spacer(Modifier.height(8.dp))
                                CategoryPickerSection(
                                    title = stringResource(R.string.trade_top_used),
                                    categories = state.picker.top,
                                    selectedId = pickedCategoryId,
                                    onSelect = viewModel::onCategorySelected,
                                )
                            }
                        }
                }
            }
            Column {
                Locked(state.locked) {
                    Column {
                            if (state.isTransfer) {
                                TransferAccountMessages(
                                    state = state,
                                    fromError = errorFor(TradeError.ACCOUNT, R.string.trade_error_account),
                                    toError = errorFor(TradeError.TO_ACCOUNT, R.string.trade_error_to_account),
                                )
                            }
                            // The exception row's title sits lower in its row than a field's label: 4dp less over it.
                            // Per type, like the amount: another type's form starts with its row in place.
                            key(state.type) {
                                val rowLift by animateDpAsState(if (exemptShown) EXEMPT_ROW_LIFT else 0.dp, tween(CHIP_MS), label = "exemptRowLift")
                                Spacer(Modifier.height(SECTION_GAP - TEXT_INSET - rowLift))
                                // At the top of the fields, as part of their section: its own bottom padding is the gap.
                                PushedRow(exemptShown) {
                                    val shown = lastWhile(exemptShown, state)
                                    if (shown.type == CategoryKind.EXPENSE) BudgetExemptRow(shown, viewModel::onBudgetExemptChange, gapBelow = 0.dp)
                                    else SavingExemptRow(shown, viewModel::onSavingExemptChange, gapBelow = 0.dp)
                                }
                            }

                            if (state.isTransfer) {
                                PushedRow(state.isSelfTransfer) {
                                    Text(
                                        stringResource(R.string.trade_self_transfer_note),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(bottom = FIELD_GAP),
                                    )
                                }
                                // "From budget" and "To budget" side by side (the first alone while the second can't
                                // apply). A self-transfer missing both marks both; the message goes under the row.
                                // The second one's width grows from 0 and pushes the first one's edge; it is
                                // drawn at its full width all along, so it slides in from the right.
                                Row {
                                    BudgetDropdown(
                                        label = stringResource(R.string.trade_from_budget_label),
                                        budgets = state.budgetOptions,
                                        selected = state.selectedCategory,
                                        onSelect = viewModel::onBudgetSelected,
                                        predicted = PredictField.CATEGORY in state.predicted,
                                        onOpen = { viewModel.dismissPrediction(PredictField.CATEGORY) },
                                        isError = selfTransferBudgetError != null,
                                        modifier = Modifier.weight(1f),
                                    )
                                    AnimatedVisibility(
                                        state.showToBudget,
                                        enter = expandHorizontally(tween(CHIP_MS), expandFrom = Alignment.Start, clip = false) + fadeIn(tween(CHIP_MS)),
                                        exit = shrinkHorizontally(tween(CHIP_MS), shrinkTowards = Alignment.Start, clip = false) + fadeOut(tween(CHIP_MS)),
                                        label = "toBudget",
                                    ) {
                                        val shown = lastWhile(state.showToBudget, state)
                                        BudgetDropdown(
                                            label = stringResource(R.string.trade_to_budget_label),
                                            budgets = shown.toBudgetOptions,
                                            selected = shown.effectiveToBudget,
                                            onSelect = viewModel::onToBudgetSelected,
                                            predicted = PredictField.TO_BUDGET in shown.predicted,
                                            onOpen = { viewModel.dismissPrediction(PredictField.TO_BUDGET) },
                                            isError = selfTransferBudgetError != null,
                                            // Half the row, with the gap between the two at its start.
                                            modifier = Modifier
                                                .layout { measurable, constraints ->
                                                    val width = (constraints.maxWidth + FIELD_GAP.roundToPx()) / 2
                                                    val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
                                                    layout(width, placeable.height) { placeable.place(0, 0) }
                                                }
                                                .padding(start = FIELD_GAP),
                                        )
                                    }
                                }
                                ErrorText(selfTransferBudgetError)
                                Spacer(Modifier.height(FIELD_GAP))
                            } else if (!state.simple) {
                                AccountDropdown(
                                    label = stringResource(R.string.trade_account_label),
                                    accounts = state.accounts,
                                    selectedAccount = state.selectedAccount,
                                    onSelect = { viewModel.onAccountSelected(it.id) },
                                    predicted = PredictField.ACCOUNT in state.predicted,
                                    onOpen = { viewModel.dismissPrediction(PredictField.ACCOUNT) },
                                    error = errorFor(TradeError.ACCOUNT, R.string.trade_error_account),
                                    // Live, and only a warning: the account the trade takes below 0.
                                    warning = state.overdrawnBySave?.let { stringResource(R.string.trade_warning_negative_balance, it.name) },
                                )
                                Spacer(Modifier.height(FIELD_GAP))
                            }

                            DateTimeRow(
                                occurredAt = state.occurredAt,
                                onDateChange = viewModel::onDateChange,
                                onTimeChange = viewModel::onTimeChange,
                            )
                            Spacer(Modifier.height(FIELD_GAP))

                            NoteField(state, viewModel)
                    }
                }
                // The Add screen's button row: as close as the fields are to each other. restReference
                // keeps BUTTONS_GAP, so the panel stays put and the row moves up by the difference.
                Spacer(Modifier.height(if (state.isEditing || state.locked) BUTTONS_GAP else FIELD_GAP))
                if (state.locked) {
                    Text(
                        stringResource(R.string.trade_auto_transfer_locked),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                    )
                    Spacer(Modifier.height(SECTION_GAP))
                    TextButton(
                        onClick = onClose,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp)),
                    ) {
                        Text(stringResource(R.string.common_close))
                    }
                    return@Column
                }

                if (state.isEditing) {
                    // Always tappable: a save with errors marks them and shakes the button instead.
                    // The editors' shared row (see EditorScaffold): Cancel, Save, then Delete.
                    EditorButtons(
                        onSave = viewModel::save,
                        saveEnabled = !state.isSaving,
                        onCancel = onClose,
                        onDelete = onDelete,
                        saveModifier = Modifier.offset { IntOffset(saveShake().dp.roundToPx(), 0) },
                        deleteLabel = stringResource(if (state.isDraftEdit) R.string.draft_remove else R.string.common_delete),
                        shortDeleteLabel = stringResource(if (state.isDraftEdit) R.string.draft_remove_short else R.string.common_delete),
                    )
                } else {
                    AddButtons(state, viewModel, onOpenDrafts, Modifier.offset { IntOffset(saveShake().dp.roundToPx(), 0) })
                }
            }
        },
    ) { (amountBlock, panelBlock, restBlock), constraints ->
        val free = constraints.copy(minHeight = 0)
        val amountPlaced = amountBlock.measure(free)
        val panelPlaced = panelBlock.measure(free)
        val restPlaced = restBlock.measure(free)
        // The panel's top is set by the screen, not by what is around it: the form's minimum height
        // (the Add screen fills the screen) less the panel and what usually sits under it. So errors,
        // warnings, notes and rows under it push the rest down, and every type puts it at one place.
        // Never closer than the minimum gaps around the amount allow (a short screen, or editing).
        val above = (WIDE_GAP - TOGGLE_SLACK - TEXT_INSET).roundToPx()
        val below = WIDE_GAP.roundToPx()
        // ErrorText: 4dp over it, 4dp in from the start; the self-transfer note: FIELD_GAP under it.
        fun textHeight(text: String, start: Dp = 4.dp) =
            measurer.measure(text, messageStyle, constraints = Constraints(maxWidth = (constraints.maxWidth - start.roundToPx()).coerceAtLeast(0))).size.height
        val messages = maxOf(
            textHeight(selfNote, 0.dp) + FIELD_GAP.roundToPx() + 4.dp.roundToPx() + textHeight(selfBudgetMessage),
            2 * 4.dp.roundToPx() + textHeight(fromMessage) + textHeight(toMessage),
        )
        // Names that wrap make one type's panel taller than another's: every type leaves room for the tallest.
        val tallestPanel = panelPlaced.height + panelNames(constraints.maxWidth)
        val panelTop = maxOf(
            above + amountPlaced.height - chipExtra[0] + below,
            // Names that wrap under the amount take from the gap below them before they push the panel.
            above + amountPlaced.height + FIELD_GAP.roundToPx(),
            constraints.minHeight - restReference() - messages - tallestPanel,
        )
        // The amount section in the middle of the room it has.
        val lift = if (state.simple && !state.isEditing) SIMPLE_AMOUNT_LIFT.roundToPx() else 0
        val amountTop = above + (panelTop - above - below - amountPlaced.height) / 2 - lift
        val height = maxOf(constraints.minHeight, panelTop + panelPlaced.height + restPlaced.height)
        layout(constraints.maxWidth, height) {
            amountPlaced.place(0, amountTop)
            panelPlaced.place(0, panelTop)
            restPlaced.place(0, panelTop + panelPlaced.height)
        }
    }
}

/**
 * The Add screen's buttons, in one row: a round Clean, then [Add to draft] [Save], or, with a
 * draft list started, [Draft (n)] [Add to draft] (the filled one last).
 */
@Composable
private fun AddButtons(state: TradeUiState, viewModel: TradeViewModel, onOpenDrafts: () -> Unit, modifier: Modifier) {
    val drafting = state.drafting
    val enabled = !state.isSaving
    val focusManager = LocalFocusManager.current
    // Every button closes the keyboard first: it would cover the snackbar with Undo.
    fun press(action: () -> Unit): () -> Unit = { focusManager.clearFocus(); action() }
    // As tall and as far apart as the fields above (24dp icon + 2 x 12dp padding), still pill-shaped.
    val buttonModifier = Modifier.heightIn(min = 48.dp)
    @Composable
    fun label(text: String, bold: Boolean = false) =
        Text(text, fontWeight = if (bold) FontWeight.Bold else null, maxLines = 1, overflow = TextOverflow.Ellipsis)

    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(FIELD_GAP), verticalAlignment = Alignment.CenterVertically) {
        val error = MaterialTheme.colorScheme.error
        androidx.compose.material3.OutlinedIconButton(
            onClick = press(viewModel::clean),
            enabled = enabled,
            border = androidx.compose.foundation.BorderStroke(1.dp, error),
            modifier = Modifier.size(48.dp),
        ) {
            Icon(painterResource(R.drawable.ph_broom), contentDescription = stringResource(R.string.trade_clean), tint = error, modifier = Modifier.size(20.dp))
        }
        if (drafting) {
            OutlinedButton(onClick = press(onOpenDrafts), enabled = enabled, modifier = buttonModifier.weight(1f)) {
                label(stringResource(R.string.draft_view, state.draftCount))
            }
            // Always tappable: a save with errors marks them and shakes the buttons instead.
            androidx.compose.material3.Button(onClick = press(viewModel::addToDraft), enabled = enabled, modifier = buttonModifier.weight(1f)) {
                label(stringResource(R.string.draft_add), bold = true)
            }
        } else {
            OutlinedButton(onClick = press(viewModel::addToDraft), enabled = enabled, modifier = buttonModifier.weight(1f)) {
                label(stringResource(R.string.draft_add))
            }
            androidx.compose.material3.Button(onClick = press(viewModel::save), enabled = enabled, modifier = buttonModifier.weight(1f)) {
                label(stringResource(R.string.common_save), bold = true)
            }
        }
    }
}

@Composable
private fun ExpenseIncomeToggle(type: Int, onTypeChange: (Int) -> Unit, enabled: Boolean = true) {
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        OutgoSegmentedButton(
            selected = type == CategoryKind.EXPENSE,
            onClick = { onTypeChange(CategoryKind.EXPENSE) },
            enabled = enabled,
            shape = SegmentedButtonDefaults.itemShape(0, 3),
        ) { Text(stringResource(R.string.trade_expense), maxLines = 1) }
        OutgoSegmentedButton(
            selected = type == CategoryKind.INCOME,
            onClick = { onTypeChange(CategoryKind.INCOME) },
            enabled = enabled,
            shape = SegmentedButtonDefaults.itemShape(1, 3),
        ) { Text(stringResource(R.string.trade_income), maxLines = 1) }
        val transfer = type == TradeType.TRANSFER
        // The full label when it fits on one line, else the short one ("CK"). Re-measured when the
        // check mark comes or goes, or the font size changes.
        var short by remember(transfer, LocalDensity.current.fontScale) { mutableStateOf(false) }
        OutgoSegmentedButton(
            selected = transfer,
            onClick = { onTypeChange(TradeType.TRANSFER) },
            enabled = enabled,
            shape = SegmentedButtonDefaults.itemShape(2, 3),
        ) {
            Text(
                stringResource(if (short) R.string.trade_transfer_short else R.string.trade_transfer),
                maxLines = 1,
                softWrap = false,
                onTextLayout = { if (it.hasVisualOverflow) short = true },
            )
        }
    }
}

/**
 * The trade's "Budget exception" row (an expense only) and "Saving exception"
 * row (an income or a transfer). A row's switch is off and disabled where it can't matter (see
 * [TradeUiState.showBudgetExempt]), and on and disabled for a subcategory or subaccount that is a
 * parent exception (see [TradeUiState.budgetExemptLocked]).
 */
@Composable
private fun BudgetExemptRow(state: TradeUiState, onChange: (Boolean) -> Unit, gapBelow: Dp = FIELD_GAP) {
    SectionHeader(stringResource(R.string.trade_budget_exception), stringResource(R.string.trade_budget_exception_info)) {
        SectionSwitch(
            checked = state.effectiveBudgetExempt,
            onCheckedChange = onChange,
            enabled = state.showBudgetExempt && !state.budgetExemptLocked,
            modifier = Modifier.predictedAlpha(PredictField.EXEMPT in state.predicted),
        )
    }
    Spacer(Modifier.height(gapBelow))
}

@Composable
private fun SavingExemptRow(state: TradeUiState, onChange: (Boolean) -> Unit, gapBelow: Dp = FIELD_GAP) {
    SectionHeader(stringResource(R.string.trade_saving_exception), stringResource(R.string.trade_saving_exception_info)) {
        SectionSwitch(
            checked = state.effectiveSavingExempt,
            onCheckedChange = onChange,
            enabled = state.showSavingExempt && !state.savingExemptLocked,
            modifier = Modifier.predictedAlpha(PredictField.EXEMPT in state.predicted),
        )
    }
    Spacer(Modifier.height(gapBelow))
}

/**
 * A row that comes and goes between the form's sections: it slides out from under the section above,
 * cut off at that edge, and pushes what is below it down; the same backwards when it goes.
 */
@Composable
private fun ColumnScope.PushedRow(visible: Boolean, content: @Composable () -> Unit) = AnimatedVisibility(
    visible,
    enter = expandVertically(tween(CHIP_MS), expandFrom = Alignment.Bottom),
    exit = shrinkVertically(tween(CHIP_MS), shrinkTowards = Alignment.Bottom),
    label = "pushedRow",
) { Column { content() } }

/** [value] while [shown], then the last one it had: what something on its way out keeps showing. */
@Composable
private fun lastWhile(shown: Boolean, value: TradeUiState): TradeUiState {
    val last = remember { arrayOf(value) }
    if (shown) last[0] = value
    return last[0]
}

/** How opaque a predicted field's value is drawn. */
private const val PREDICTED_ALPHA = 0.4f

private fun Modifier.predictedAlpha(predicted: Boolean) = if (predicted) alpha(PREDICTED_ALPHA) else this

/** The row under the amount that shows what is picked: a 20dp icon, 2dp under the amount. */
private val CHIP_HEIGHT = 22.dp
private const val CHIP_MS = 220

/** What [SelectedCategoryChip] shows: [root] is the parent category, or [category] itself when it has none. */
private data class PickedCategory(val root: CategoryEntity, val category: CategoryEntity, val predicted: Boolean)

/**
 * The picked category under the amount. The first one slides down from behind the amount; another
 * one comes up from below as the old one leaves upwards. With the same parent only the subcategory
 * does so, and the parent moves aside to keep the row centered. Nothing fades: the row's edges cut
 * them off (see [CropSwap]). A predicted category is drawn faded; tapping it takes the prediction away.
 */
@Composable
private fun SelectedCategoryChip(parent: CategoryEntity?, category: CategoryEntity?, predicted: Boolean, onDismiss: () -> Unit) {
    // A pick's parent is read a moment after the pick: until then what was shown stays.
    val last = remember { arrayOfNulls<PickedCategory>(1) }
    if (category == null || category.parentId == parent?.id) {
        last[0] = category?.let { PickedCategory(parent ?: it, it, predicted) }
    }
    val picked = last[0]
    CropSwap(picked?.root, { it?.id }, label = "pickedCategory") { root ->
        // On its way out it keeps the subcategory it had.
        val own = remember { arrayOfNulls<PickedCategory>(1) }
        if (root != null && picked?.root?.id == root.id) own[0] = picked
        val shown = own[0]
        if (shown == null) Spacer(Modifier.fillMaxWidth().height(CHIP_HEIGHT)) else CategoryChipRow(shown, onDismiss)
    }
}

/**
 * Swaps [target]'s content: the old one leaves upwards, the new one comes up from below, or down from
 * above when there was none. They are cut off at the top and bottom edge, never at the sides: the
 * width changes along with the move, and would cut a name short.
 */
@Composable
private fun <T> CropSwap(target: T, key: (T) -> Any?, label: String, modifier: Modifier = Modifier, content: @Composable (T) -> Unit) {
    val hang = with(LocalDensity.current) { BADGE_HANG.roundToPx() }
    AnimatedContent(
        targetState = target,
        contentKey = key,
        transitionSpec = {
            val swap = key(initialState) != null && key(targetState) != null
            ContentTransform(
                slideInVertically(tween(CHIP_MS)) { if (swap) it + hang else -it - hang },
                slideOutVertically(tween(CHIP_MS)) { -it - hang },
                sizeTransform = SizeTransform(clip = false) { _, _ -> tween(CHIP_MS) },
            )
        },
        contentAlignment = Alignment.CenterStart,
        modifier = modifier.drawWithContent {
            clipRect(left = -CROP_SIDE, right = size.width + CROP_SIDE, bottom = size.height + hang) { this@drawWithContent.drawContent() }
        },
        label = label,
    ) { content(it) }
}

/** Wider than any screen: [CropSwap] doesn't cut at the sides. */
private const val CROP_SIDE = 10_000f

/** How far an [ExceptionBadge] and its shadow reach below a 20dp icon: [CropSwap] cuts under it. */
private val BADGE_HANG = 6.dp

@Composable
private fun CategoryChipRow(picked: PickedCategory, onDismiss: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .let { if (picked.predicted) it.clickable(onClick = onDismiss) else it }
            .predictedAlpha(picked.predicted)
            .padding(top = 2.dp),
    ) {
        val sub = picked.category.takeIf { it.id != picked.root.id }
        // Names that wrap share the row: a long parent would else leave its subcategory no width.
        val share = if (sub != null && ThemePrefs.nameLines > 1) Modifier.weight(1f, fill = false) else Modifier
        CategoryLabel(picked.root, badge = sub == null && picked.root.isExempt, share)
        // The "/" comes and goes with having a subcategory, and stays while one swaps for another.
        CropSwap(sub, { if (it == null) null else true }, label = "hasSubcategory", share) { shown ->
            if (shown != null) Row(verticalAlignment = Alignment.CenterVertically) {
                Text("/", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 6.dp))
                CropSwap(shown, { it.id }, label = "pickedSubcategory") { CategoryLabel(it, badge = it.isExempt) }
            }
        }
    }
}

@Composable
private fun CategoryLabel(category: CategoryEntity, badge: Boolean, modifier: Modifier = Modifier) = Row(modifier, verticalAlignment = Alignment.CenterVertically) {
    Box {
        IconView(iconId = category.iconId, size = 20.dp, color = category.color)
        if (badge) ExceptionBadge(20.dp)
    }
    Spacer(Modifier.width(6.dp))
    Text(category.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = ThemePrefs.nameLines, overflow = TextOverflow.Ellipsis)
}

/** The quick picks' card: its rows share one background, like the rows on the Accounts and Categories screens. */
@Composable
private fun PickerCard(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier
        .fillMaxWidth()
        .background(CardColor, RoundedCornerShape(12.dp))
        .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 12.dp),
    content = content,
)

/**
 * A transfer's accounts under its amount, "From → To"; a predicted one is faded, and a tap takes it
 * away. It moves like [SelectedCategoryChip]: the first account brings the row down from behind the
 * amount, then each side swaps on its own while the rest moves aside to stay centered.
 */
@Composable
private fun SelectedAccountsChip(state: TradeUiState, onDismiss: (PredictField) -> Unit) {
    val picked = state.selectedAccount != null || state.selectedToAccount != null
    CropSwap(picked, { if (it) true else null }, label = "pickedAccounts") { shown ->
        if (shown) AccountsChipRow(lastWhile(picked, state), onDismiss) else Spacer(Modifier.fillMaxWidth().height(CHIP_HEIGHT))
    }
}

@Composable
private fun AccountsChipRow(state: TradeUiState, onDismiss: (PredictField) -> Unit) {
    val from = state.selectedAccount
    val to = state.selectedToAccount
    @Composable
    fun side(current: AccountEntity?, field: PredictField) = CropSwap(current, { it?.id ?: "none" }, label = "pickedAccount") { account ->
        // On its way out it stays as faded as it was.
        val own = remember { booleanArrayOf(field in state.predicted) }
        if (account?.id == current?.id) own[0] = field in state.predicted
        val predicted = own[0]
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .let { if (predicted) it.clickable { onDismiss(field) } else it }
                .predictedAlpha(predicted),
        ) {
            if (account == null) {
                Text("—", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                return@Row
            }
            Box {
                IconView(iconId = account.iconId, size = 20.dp, color = account.color)
                if (account.isExempt) ExceptionBadge(20.dp)
            }
            Spacer(Modifier.width(6.dp))
            Text(account.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = ThemePrefs.nameLines, overflow = TextOverflow.Ellipsis)
        }
    }
    Row(
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
    ) {
        Box(Modifier.weight(1f, fill = false)) { side(from, PredictField.ACCOUNT) }
        // An icon, not "→": the glyph sits below the middle of the line.
        Icon(
            painterResource(R.drawable.ph_arrow_right),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp).size(16.dp),
        )
        Box(Modifier.weight(1f, fill = false)) { side(to, PredictField.TO_ACCOUNT) }
    }
}

/**
 * A transfer's "From account" and "To account" as quick picks, one row each: the accounts last
 * transferred from (to) first. "All ›" opens [AccountSheet] for any other. Its errors and the
 * below-0 warning are [TransferAccountMessages], under it but not part of it: the panel keeps one
 * height, so the form's layout keeps it in one place.
 */
@Composable
private fun TransferAccountPanel(state: TradeUiState, viewModel: TradeViewModel) {
    var openFrom by remember { mutableStateOf(false) }
    var openTo by remember { mutableStateOf(false) }
    val fromId = state.selectedAccountId.takeIf { PredictField.ACCOUNT !in state.predicted }
    val toId = state.selectedToAccountId.takeIf { PredictField.TO_ACCOUNT !in state.predicted }
    val empty = stringResource(R.string.trade_no_accounts)
    PickerCard {
        PickerSection(
            title = stringResource(R.string.trade_from_account_label),
            items = state.fromPicks,
            emptyText = empty,
            onSeeAll = { viewModel.dismissPrediction(PredictField.ACCOUNT); openFrom = true },
        ) { account, modifier ->
            AccountCell(account, account.id == fromId, { viewModel.onAccountSelected(account.id) }, modifier)
        }
        Spacer(Modifier.height(8.dp))
        PickerSection(
            title = stringResource(R.string.trade_to_account_label),
            items = state.toPicks,
            emptyText = empty,
            onSeeAll = { viewModel.dismissPrediction(PredictField.TO_ACCOUNT); openTo = true },
        ) { account, modifier ->
            AccountCell(account, account.id == toId, { viewModel.onToAccountSelected(account.id) }, modifier)
        }
    }
    if (openFrom || openTo) {
        AccountSheet(
            accounts = state.accounts,
            selectedId = if (openFrom) state.selectedAccountId else state.selectedToAccountId,
            onSelect = {
                if (openFrom) viewModel.onAccountSelected(it.id) else viewModel.onToAccountSelected(it.id)
                openFrom = false
                openTo = false
            },
            onDismiss = { openFrom = false; openTo = false },
        )
    }
}

/** The transfer's account errors and the below-0 warning, shown under [TransferAccountPanel]. */
@Composable
private fun TransferAccountMessages(state: TradeUiState, fromError: String?, toError: String?) {
    ErrorText(fromError)
    ErrorText(toError)
    // Live, and only a warning: any account the transfer takes below 0.
    if (fromError == null && toError == null) {
        state.overdrawnBySave?.let {
            Text(
                stringResource(R.string.trade_warning_negative_balance, it.name),
                style = MaterialTheme.typography.bodySmall,
                color = WarningDarkYellow,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, start = 4.dp),
            )
        }
    }
}

@Composable
private fun AccountCell(account: AccountEntity, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) =
    PickCell(account.name, account.iconId, account.color, selected, onClick, modifier, exception = account.isExempt)

@Composable
private fun CategoryPickerSection(
    title: String,
    categories: List<CategoryEntity>,
    selectedId: Long?,
    onSelect: (CategoryEntity) -> Unit,
    onSeeAll: (() -> Unit)? = null,
) = PickerSection(title, categories, stringResource(R.string.trade_no_categories), onSeeAll) { category, modifier ->
    CategoryCell(category, category.id == selectedId, { onSelect(category) }, modifier)
}

/** A quick-pick row: [title] (and "All ›" when [onSeeAll] is set) over up to 5 [cell]s. */
@Composable
private fun <T> PickerSection(
    title: String,
    items: List<T>,
    emptyText: String,
    onSeeAll: (() -> Unit)? = null,
    cell: @Composable (T, Modifier) -> Unit,
) {
    Column {
        // Every header is as tall as the compact "All" button, so the icons sit the same distance
        // under a title that has it as under one that doesn't.
        Row(
            modifier = Modifier.fillMaxWidth().heightIn(min = 26.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, style = MaterialTheme.typography.labelLarge)
            if (onSeeAll != null) {
                CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
                    // Shifted right by half its own padding: its text then ends a little inside the title's edge gap.
                    // widthIn(min = 1.dp) drops the button's 58dp minimum width, which centred the short text
                    // in a wider button (as heightIn drops its 40dp minimum height).
                    TextButton(onClick = onSeeAll, modifier = Modifier.offset(x = 4.dp).widthIn(min = 1.dp).heightIn(min = 26.dp), contentPadding = PaddingValues(horizontal = 8.dp)) {
                        Text(stringResource(R.string.trade_all_categories) + " ›")
                    }
                }
            }
        }
        if (items.isEmpty()) {
            Text(emptyText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                items.take(5).forEach { cell(it, Modifier.weight(1f)) }
                repeat(5 - items.size.coerceAtMost(5)) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun CategoryCell(category: CategoryEntity, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) =
    PickCell(category.name, category.iconId, category.color, selected, onClick, modifier, exception = category.isExempt)

/** A field's red error message under it; nothing when [message] is null. */
@Composable
private fun ErrorText(message: String?, centered: Boolean = false) {
    if (message == null) return
    Text(
        message,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
        textAlign = if (centered) TextAlign.Center else TextAlign.Start,
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp, start = if (centered) 0.dp else 4.dp),
    )
}

/** A dropdown field's border: red while it has an error. */
@Composable
private fun fieldBorderColor(isError: Boolean) =
    if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline

/**
 * The account field: tapping it opens [AccountSheet]. Shows only the picked (sub)account's own name.
 * An [error] turns the border red and shows under the field.
 */
@Composable
private fun AccountDropdown(
    accounts: List<AccountEntity>,
    selectedAccount: AccountEntity?,
    onSelect: (AccountEntity) -> Unit,
    label: String = stringResource(R.string.trade_account_label),
    error: String? = null,
    /** Shown in amber under the field while there is no [error]; doesn't block the save. */
    warning: String? = null,
    /** [selectedAccount] is a prediction: drawn faded, and [onOpen] (the tap) takes it away. */
    predicted: Boolean = false,
    onOpen: () -> Unit = {},
) {
    var open by remember { mutableStateOf(false) }
    Column {
        Text(label, style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, fieldBorderColor(error != null), RoundedCornerShape(8.dp))
                .clickable { onOpen(); open = true }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.predictedAlpha(predicted)) {
                IconView(iconId = selectedAccount?.iconId, size = 24.dp, color = selectedAccount?.color)
                if (selectedAccount?.isExempt == true) ExceptionBadge(24.dp)
            }
            Spacer(Modifier.width(8.dp))
            Text(selectedAccount?.name ?: "—", maxLines = ThemePrefs.nameLines, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).predictedAlpha(predicted))
            Icon(painterResource(R.drawable.ph_caret_down), contentDescription = null)
        }
        ErrorText(error)
        if (error == null && warning != null) {
            Text(
                warning,
                style = MaterialTheme.typography.bodySmall,
                color = WarningDarkYellow,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, start = 4.dp),
            )
        }
    }
    if (open) {
        AccountSheet(
            accounts = accounts,
            selectedId = selectedAccount?.id,
            onSelect = { onSelect(it); open = false },
            onDismiss = { open = false },
        )
    }
}

/**
 * A transfer's optional "From budget" / "To budget", styled like [AccountDropdown]: tapping it opens
 * [BudgetSheet]. [selected] is the budget's category; a budget removed since still shows by its name.
 * [isError] turns the border red; [error], if any, shows under the field.
 */
@Composable
private fun BudgetDropdown(
    label: String,
    budgets: List<BudgetWithProgress>,
    selected: CategoryEntity?,
    onSelect: (Long?) -> Unit,
    isError: Boolean = false,
    error: String? = null,
    /** [selected] is a prediction: drawn faded, and [onOpen] (the tap) takes it away. */
    predicted: Boolean = false,
    onOpen: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }
    val budget = budgets.find { it.categoryId == selected?.id }
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, fieldBorderColor(isError), RoundedCornerShape(8.dp))
                .clickable { onOpen(); open = true }
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(Modifier.weight(1f).predictedAlpha(predicted), verticalAlignment = Alignment.CenterVertically) {
            if (selected != null) {
                IconView(iconId = budget?.displayIconId ?: selected.iconId, size = 24.dp, color = budget?.categoryColor ?: selected.color)
                Spacer(Modifier.width(8.dp))
            }
            Text(
                budget?.displayName ?: selected?.name ?: stringResource(R.string.trade_no_budget),
                color = if (selected == null) MaterialTheme.colorScheme.onSurfaceVariant else Color.Unspecified,
                maxLines = ThemePrefs.nameLines,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            }
            Icon(painterResource(R.drawable.ph_caret_down), contentDescription = null)
        }
        ErrorText(error)
    }
    if (open) {
        BudgetSheet(
            budgets = budgets,
            selectedId = selected?.id,
            onSelect = { onSelect(it); open = false },
            onDismiss = { open = false },
        )
    }
}

/**
 * The note. A predicted whole note shows faded in the empty field (as its label, so the two never
 * overlap) until the field is tapped. While typing, the predicted rest of the note shows faded
 * after the text; the check button takes it.
 */
@Composable
private fun NoteField(state: TradeUiState, viewModel: TradeViewModel) {
    val predicted = PredictField.NOTE in state.predicted
    val ghost = MaterialTheme.colorScheme.onSurface.copy(alpha = PREDICTED_ALPHA)
    // Still focused after a save, the field never gets a new focus event: a note predicted then goes too.
    var focused by remember { mutableStateOf(false) }
    LaunchedEffect(predicted, focused) { if (predicted && focused) viewModel.dismissPrediction(PredictField.NOTE) }
    // A plain field drawn like [OutlineBox] (same padding, border and corners, so the same height):
    // a Material text field is taller and its floating label adds a gap above it.
    val value = if (predicted) "" else state.note
    BasicTextField(
        value = value,
        // Wrapping, the field shows more lines but a note stays one line of text.
        onValueChange = { viewModel.onNoteChange(it.replace('\n', ' ')) },
        singleLine = ThemePrefs.nameLines == 1,
        maxLines = ThemePrefs.nameLines,
        textStyle = LocalTextStyle.current.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        visualTransformation = if (state.noteSuffix.isEmpty()) VisualTransformation.None else GhostSuffix(state.noteSuffix, ghost),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused },
        decorationBox = { inner ->
            Row(
                Modifier
                    .border(1.dp, if (focused) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // At least icon-tall, as the date and time boxes are (their 24dp icon).
                Box(Modifier.weight(1f).heightIn(min = 24.dp), contentAlignment = Alignment.CenterStart) {
                    if (value.isEmpty()) {
                        Text(
                            if (predicted) state.note else stringResource(R.string.trade_note_hint),
                            color = if (predicted) ghost else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = ThemePrefs.nameLines,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    inner()
                }
                if (state.noteSuffix.isNotEmpty()) {
                    // Icon-sized, so the field stays as tall as the others.
                    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 0.dp) {
                        IconButton(onClick = viewModel::acceptNoteSuffix, modifier = Modifier.padding(start = 8.dp).size(24.dp)) {
                            Icon(painterResource(R.drawable.ph_check), contentDescription = stringResource(R.string.trade_note_accept))
                        }
                    }
                }
            }
        },
    )
}

/** Draws [suffix] in [color] after the text; the cursor never goes into it. */
private data class GhostSuffix(val suffix: String, val color: Color) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText = TransformedText(
        buildAnnotatedString {
            append(text)
            withStyle(SpanStyle(color = color)) { append(suffix) }
        },
        object : OffsetMapping {
            override fun originalToTransformed(offset: Int) = offset
            override fun transformedToOriginal(offset: Int) = offset.coerceAtMost(text.length)
        },
    )
}

@Composable
private fun DateTimeRow(occurredAt: Long, onDateChange: (Long) -> Unit, onTimeChange: (Int, Int) -> Unit) {
    val context = LocalContext.current
    Row(horizontalArrangement = Arrangement.spacedBy(FIELD_GAP), modifier = Modifier.fillMaxWidth()) {
        OutlineBox(
            text = formatDate(occurredAt),
            icon = R.drawable.ph_calendar_blank,
            // 6/4: a date is longer than a time, "2:30 PM" too.
            modifier = Modifier.weight(6f),
            onClick = {
                val cal = Calendar.getInstance().apply { timeInMillis = occurredAt }
                DatePickerDialog(
                    context,
                    { _, year, month, day ->
                        val picked = Calendar.getInstance().apply { set(year, month, day, 0, 0, 0) }
                        onDateChange(picked.timeInMillis)
                    },
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH),
                ).show()
            },
        )
        OutlineBox(
            text = formatTime(occurredAt),
            icon = R.drawable.ph_clock,
            modifier = Modifier.weight(4f),
            onClick = {
                val cal = Calendar.getInstance().apply { timeInMillis = occurredAt }
                TimePickerDialog(
                    context,
                    { _, hour, minute -> onTimeChange(hour, minute) },
                    cal.get(Calendar.HOUR_OF_DAY),
                    cal.get(Calendar.MINUTE),
                    !DateTimePrefs.amPm,
                ).show()
            },
        )
    }
}

@Composable
private fun OutlineBox(text: String, icon: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Row(
        modifier = modifier
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(painterResource(icon), contentDescription = null)
        Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun AllCategoriesSheet(type: Int, selectedId: Long?, onSelect: (CategoryEntity) -> Unit, onDismiss: () -> Unit) {
    val container = LocalAppContainer.current
    // Remembered: a fresh Flow per recomposition would re-run the query.
    val all by remember(type) { container.categoryRepository.observeAllOfType(type) }.collectAsStateWithLifecycle(initialValue = emptyList())
    GroupedPickerSheet(
        title = stringResource(R.string.trade_select_category_title),
        searchHint = stringResource(R.string.trade_search_category_hint),
        items = all,
        parentId = { it.parentId },
        id = { it.id },
        name = { it.name },
        selectedId = selectedId,
        cell = { item, selected, onClick, modifier -> CategoryCell(item, selected, onClick, modifier) },
        onSelect = onSelect,
        onDismiss = onDismiss,
    )
}
