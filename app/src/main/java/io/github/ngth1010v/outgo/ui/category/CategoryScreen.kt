package io.github.ngth1010v.outgo.ui.category

import io.github.ngth1010v.outgo.ui.component.RowTitle
import io.github.ngth1010v.outgo.ui.component.SectionSwitch
import io.github.ngth1010v.outgo.ui.component.MoneyTextField
import io.github.ngth1010v.outgo.util.MonthKey
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.rotate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.Surface
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.imePadding
import androidx.activity.ComponentActivity
import io.github.ngth1010v.outgo.data.db.entity.AccountEntity
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.ngth1010v.outgo.R
import io.github.ngth1010v.outgo.data.db.dao.BudgetWithProgress
import io.github.ngth1010v.outgo.data.db.entity.CategoryEntity
import io.github.ngth1010v.outgo.data.repo.BudgetSetting
import io.github.ngth1010v.outgo.data.repo.DefaultCategoryColor
import io.github.ngth1010v.outgo.domain.BudgetOffset
import io.github.ngth1010v.outgo.domain.CategoryKind
import io.github.ngth1010v.outgo.ui.LocalAppContainer
import io.github.ngth1010v.outgo.ui.component.AccountSheet
import io.github.ngth1010v.outgo.ui.component.BudgetProgressBlock
import io.github.ngth1010v.outgo.ui.component.BudgetSheet
import io.github.ngth1010v.outgo.ui.component.OutgoSegmentedButton
import io.github.ngth1010v.outgo.ui.component.IconColorField
import io.github.ngth1010v.outgo.ui.component.ConfirmDialog
import io.github.ngth1010v.outgo.ui.component.EditorScaffold
import io.github.ngth1010v.outgo.ui.component.IconPickerSheet
import io.github.ngth1010v.outgo.ui.component.ExceptionBadge
import io.github.ngth1010v.outgo.ui.component.IconView
import io.github.ngth1010v.outgo.ui.component.MonthPicker
import io.github.ngth1010v.outgo.ui.component.SwitchField
import io.github.ngth1010v.outgo.ui.component.TreeList
import io.github.ngth1010v.outgo.ui.component.WarningBadge
import io.github.ngth1010v.outgo.ui.theme.CardColor
import io.github.ngth1010v.outgo.ui.theme.WarningCardColor
import io.github.ngth1010v.outgo.ui.component.budgetRemainingColor
import io.github.ngth1010v.outgo.ui.component.budgetRemainingText
import io.github.ngth1010v.outgo.ui.component.rememberSwipeLevel
import io.github.ngth1010v.outgo.ui.component.swipeShift
import io.github.ngth1010v.outgo.ui.component.swipeStep
import io.github.ngth1010v.outgo.util.AppMode
import io.github.ngth1010v.outgo.util.Money
import kotlinx.coroutines.launch

private sealed interface EditTarget {
    data object NewParent : EditTarget
    data class NewChild(val parentId: Long, val parentColor: Int, val parentIconId: Long?) : EditTarget
    data class Edit(val category: CategoryEntity) : EditTarget
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryScreen(onOpenEditor: (id: Long?, parentId: Long?) -> Unit) {
    val viewModel = categoryViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    var expanded by remember { mutableStateOf(setOf<Long>()) }
    // Expense <-> Income; past either end the tab level takes the swipe.
    val typeSwipe = rememberSwipeLevel { next, _ ->
        val type = if (next) CategoryKind.INCOME else CategoryKind.EXPENSE
        if (type == state.type || AppMode.simple) null else { { viewModel.setType(type) } }
    }
    LaunchedEffect(AppMode.simple) { if (AppMode.simple) viewModel.setType(CategoryKind.EXPENSE) }
    val listState = rememberLazyListState()
    // A row dropped into the delete zone, waiting for its confirm dialog.
    var deleting by remember { mutableStateOf<CategoryEntity?>(null) }

    Scaffold(topBar = { CenterAlignedTopAppBar(title = { Text(stringResource(R.string.nav_category)) }) }) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).swipeStep(typeSwipe),
        ) {
            if (!AppMode.simple) SingleChoiceSegmentedButtonRow(
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 16.dp),
            ) {
                OutgoSegmentedButton(
                    selected = state.type == CategoryKind.EXPENSE,
                    onClick = { viewModel.setType(CategoryKind.EXPENSE) },
                    shape = SegmentedButtonDefaults.itemShape(0, 2),
                ) { Text(stringResource(R.string.category_expense_tab)) }
                OutgoSegmentedButton(
                    selected = state.type == CategoryKind.INCOME,
                    onClick = { viewModel.setType(CategoryKind.INCOME) },
                    shape = SegmentedButtonDefaults.itemShape(1, 2),
                ) { Text(stringResource(R.string.category_income_tab)) }
            }

            Box(Modifier.weight(1f)) {
                @Composable
                fun list(shown: CategoryUiState, shownListState: LazyListState, modifier: Modifier) = CategoryList(
                    state = shown,
                    listState = shownListState,
                    expanded = expanded,
                    onToggle = { id -> expanded = if (id in expanded) expanded - id else expanded + id },
                    onEdit = { target ->
                        when (target) {
                            is EditTarget.Edit -> onOpenEditor(target.category.id, null)
                            is EditTarget.NewChild -> onOpenEditor(null, target.parentId)
                            EditTarget.NewParent -> onOpenEditor(null, null)
                        }
                    },
                    onReorder = viewModel::reorder,
                    onDelete = { deleting = it },
                    modifier = modifier,
                )
                list(state, listState, Modifier.swipeShift(typeSwipe))
                val other = state.other
                if (typeSwipe.moving && other != null) {
                    // At the scroll position the type switch would keep.
                    val otherListState = rememberLazyListState(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
                    val page = if (other.type == CategoryKind.INCOME) 1 else -1
                    list(other, otherListState, Modifier.swipeShift(typeSwipe, page))
                }
            }
        }
    }

    deleting?.let { category ->
        // Read first, so the dialog opens with the right message (delete or archive).
        val facts by produceState<Pair<Boolean, Int>?>(null, category.id) {
            value = viewModel.hasTrades(category.id) to (if (category.isParent) viewModel.childCount(category.id) else 0)
        }
        facts?.let { (hasTrades, childCount) ->
            CategoryDeleteDialog(category, hasTrades, childCount, viewModel, onDone = { deleting = null })
        }
    }
}

/**
 * The Category tab's own ViewModel, from the activity's store: the tab lives outside the NavHost,
 * and the editor route shares it so a save outlives the editor being popped.
 */
@Composable
private fun categoryViewModel(): CategoryViewModel {
    val container = LocalAppContainer.current
    return viewModel(
        viewModelStoreOwner = LocalContext.current as ComponentActivity,
        factory = viewModelFactory { initializer { CategoryViewModel(container.categoryRepository, container.budgetRepository, container.accountRepository) } },
    )
}

/** The category editor as its own screen; see [Routes.CATEGORY_EDIT_PATTERN][io.github.ngth1010v.outgo.ui.nav.Routes.CATEGORY_EDIT_PATTERN]. */
@Composable
fun CategoryEditScreen(categoryId: Long?, parentId: Long?, onClose: () -> Unit, openBudget: Boolean = false) {
    val viewModel = categoryViewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val all = listOfNotNull(state, state.other).flatMap { it.parents + it.childrenByParent.values.flatten() }
    // Nothing to draw for the moment a deleted category is still on screen before the pop.
    val target = when {
        categoryId != null -> all.firstOrNull { it.id == categoryId }?.let { EditTarget.Edit(it) }
        parentId != null -> all.firstOrNull { it.id == parentId }?.let { EditTarget.NewChild(it.id, it.color, it.iconId) }
        else -> EditTarget.NewParent
    } ?: return
    EditCategoryScreen(target, state.type, state.budgetsByCategory, state.accounts, viewModel, onClose, openBudget)
}

/** One type's categories; drawn for both types while a type swipe moves. */
@Composable
private fun CategoryList(
    state: CategoryUiState,
    listState: LazyListState,
    expanded: Set<Long>,
    onToggle: (Long) -> Unit,
    onEdit: (EditTarget) -> Unit,
    onReorder: (Map<Long?, List<Long>>) -> Unit,
    onDelete: (CategoryEntity) -> Unit,
    modifier: Modifier = Modifier,
) {
    TreeList(
        parents = state.parents,
        childrenByParent = state.childrenByParent,
        id = { it.id },
        name = { it.name },
        listState = listState,
        expanded = expanded,
        onToggle = onToggle,
        onOpen = { onEdit(EditTarget.Edit(it)) },
        onAddChild = { onEdit(EditTarget.NewChild(it.id, it.color, it.iconId)) },
        onAddParent = { onEdit(EditTarget.NewParent) },
        addChildLabel = stringResource(R.string.category_add_sub),
        addParentLabel = stringResource(R.string.category_add),
        onReorder = onReorder,
        onDelete = onDelete,
        deleteLabel = stringResource(R.string.category_delete_drop),
        row = { category, onClick, rowModifier, trailing ->
            CategoryRow(category, state.budgetsByCategory[category.id]?.takeIf { it.enabled }, onClick, rowModifier, trailing)
        },
        modifier = modifier,
        addParentKey = "add-${state.type}",
    )
}

@Composable
private fun CategoryRow(
    category: CategoryEntity,
    budget: BudgetWithProgress?,
    onRowClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) = Box(modifier) {
    // Its own budget only: an overspent subcategory doesn't mark its parent.
    val over = budget != null && budget.spent > budget.effectiveLimit
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (over) WarningCardColor else CardColor, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().heightIn(min = 36.dp).clickable(onClick = onRowClick),
        ) {
            Box {
                IconView(iconId = category.iconId, size = 28.dp, color = category.color)
                if (category.isExempt) ExceptionBadge(28.dp)
            }
            Spacer(Modifier.width(12.dp))
            RowTitle(
                name = category.name,
                description = category.description,
                modifier = Modifier.weight(1f),
            )
            trailing?.invoke()
        }
        if (budget != null) {
            val trades = LocalAppContainer.current.tradeRepository
            val limit = budget.effectiveLimit
            BudgetProgressBlock(
                remainingText = budgetRemainingText(budget.spent, limit),
                spentOfTotalText = stringResource(
                    R.string.category_spent_of_budget,
                    Money.groupThousands(budget.spent),
                    Money.groupThousands(limit),
                ),
                progress = if (limit > 0) budget.spent.toFloat() / limit.toFloat() else 0f,
                color = budgetRemainingColor(budget.spent, limit),
                current = budget.spent,
                total = limit,
                lineName = stringResource(R.string.progress_line_spent),
                loadDays = { trades.budgetDays(category.id) },
                greenWhenLower = true,
            )
        }
    }
    if (over) WarningBadge(stringResource(R.string.category_over_budget_warning))
}

@Composable
private fun EditCategoryScreen(
    target: EditTarget,
    currentType: Int,
    budgets: Map<Long, BudgetWithProgress>,
    accounts: List<AccountEntity>,
    viewModel: CategoryViewModel,
    onDismiss: () -> Unit,
    /** Opened to add a budget: this month's is turned on once read, and its limit focused. */
    openBudget: Boolean = false,
) {
    val existing = (target as? EditTarget.Edit)?.category
    val effectiveType = existing?.type ?: currentType
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var description by remember { mutableStateOf(existing?.description.orEmpty()) }
    var iconId by remember { mutableStateOf(if (existing != null) existing.iconId else (target as? EditTarget.NewChild)?.parentIconId) }
    var color by remember {
        mutableStateOf(existing?.color ?: (target as? EditTarget.NewChild)?.parentColor ?: DefaultCategoryColor)
    }
    // The Budget section shows (and saves) one month's settings; it opens on this month's.
    var month by remember { mutableIntStateOf(MonthKey.current()) }
    var form by remember { mutableStateOf(BudgetForm.of(existing?.let { budgets[it.id] })) }
    // Only a parent category's budget can sum its subcategories' limits.
    val canSumChildren = existing?.isParent ?: (target is EditTarget.NewParent)
    // The shown month's sum of subcategory limits, read while the budget sums them.
    var childSum by remember { mutableLongStateOf(0L) }
    var exempt by remember { mutableStateOf(existing?.parentBudgetExempt ?: false) }
    var showIconPicker by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var hasTrades by remember { mutableStateOf(false) }
    var childCount by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(existing?.id) {
        if (existing != null) {
            hasTrades = viewModel.hasTrades(existing.id)
            if (existing.isParent) childCount = viewModel.childCount(existing.id)
        }
    }

    // Editing saves on Save only. Each month's budget as read, and as changed since: Save writes
    // every changed month, so moving between months keeps what was typed.
    val hasBudget = existing != null && effectiveType == CategoryKind.EXPENSE
    var budgetOpened by remember { mutableStateOf(false) }
    // Set when opened to add a budget: the limit field takes focus, which scrolls it into view.
    var focusLimit by remember { mutableStateOf(false) }
    val limitFocus = remember { FocusRequester() }
    val loadedForms = remember { mutableStateMapOf<Int, BudgetForm>() }
    val editedForms = remember { mutableStateMapOf<Int, BudgetForm>() }
    fun showMonth(m: Int) {
        if (!hasBudget || existing == null) {
            month = m
            return
        }
        // The month being left keeps its pending change.
        if (loadedForms[month] != null) editedForms[month] = form
        month = m
        editedForms[m]?.let {
            form = it
            return
        }
        scope.launch {
            val loaded = BudgetForm.of(viewModel.budgetAt(existing.id, m))
            loadedForms[m] = loaded
            if (month == m) form = loaded
            // Once, on the month it opens on: an unsaved change, like flipping the switch.
            if (openBudget && !budgetOpened && month == m) {
                budgetOpened = true
                if (!loaded.enabled) form = loaded.copy(enabled = true)
                focusLimit = true
            }
        }
    }
    // Every month whose budget differs from what was read, the shown one included.
    fun changedForms(): Map<Int, BudgetForm> =
        (editedForms + (loadedForms[month]?.let { mapOf(month to form) } ?: emptyMap()))
            .filter { (m, f) -> loadedForms[m] != null && f != loadedForms[m] }

    // The row only knows the month's limit in effect (a sum while summing): read this month's in full.
    LaunchedEffect(Unit) { if (hasBudget) showMonth(month) }
    LaunchedEffect(month, form.sumChildren) {
        if (existing != null && form.sumChildren) childSum = viewModel.childLimitSum(existing.id, month)
    }

    val title = when {
        existing != null -> stringResource(R.string.category_edit_title)
        target is EditTarget.NewChild -> stringResource(R.string.category_create_child_title)
        else -> stringResource(R.string.category_create_parent_title)
    }

    // Compared against the values the editor opened with, for the discard check. Editing, the
    // month shown is not a change; the Budget section counts through changedForms.
    val fields = listOf(name, description, iconId, color, exempt) + if (existing == null) listOf(month, form) else emptyList()
    val initialFields = remember { fields }
    val changed = changedForms()
    // Like the trade form, fields are marked only once a save was tapped with something missing.
    var showErrors by remember { mutableStateOf(false) }
    // Set by a Save that found the name already used beside it; typing clears it.
    var nameTaken by remember { mutableStateOf(false) }
    var checkingName by remember { mutableStateOf(false) }
    val valid = name.isNotBlank() && iconId != null &&
        (effectiveType != CategoryKind.EXPENSE || form.complete) && changed.values.all { it.complete }
    val save: () -> Unit = if (existing != null) {
            {
                viewModel.update(existing, name.trim(), iconId, color, description.trim().ifEmpty { null })
                if (exempt != existing.parentBudgetExempt) viewModel.setParentBudgetExempt(existing.id, exempt)
                changed.forEach { (m, f) -> viewModel.setBudgetMonth(existing.id, m, f.toSetting()) }
                onDismiss()
            }
        } else {
            {
                val setting = form.toSetting().takeIf { form.enabled && effectiveType == CategoryKind.EXPENSE }
                if (target is EditTarget.NewChild) {
                    viewModel.createChild(target.parentId, name.trim(), iconId, color, setting, month, description.trim().ifEmpty { null }, exempt)
                } else {
                    viewModel.createParent(name.trim(), iconId, color, setting, month, description.trim().ifEmpty { null })
                }
                onDismiss()
            }
        }
    EditorScaffold(
        title = title,
        onCancel = onDismiss,
        dirty = fields != initialFields || changed.isNotEmpty(),
        onSave = {
            when {
                !valid -> showErrors = true
                // A name already used beside it (a parent among its type's parents, a sub among
                // its parent's subs) would be two rows no one can tell apart.
                !checkingName -> scope.launch {
                    checkingName = true
                    val parentId = existing?.parentId ?: (target as? EditTarget.NewChild)?.parentId
                    nameTaken = viewModel.nameTaken(existing?.type, parentId, name, existing?.id)
                    if (nameTaken) checkingName = false else save()
                }
            }
        },
        saveEnabled = true,
        onDelete = if (existing != null) { { showDeleteConfirm = true } } else null,
    ) {
        SectionHeader(stringResource(R.string.category_section_general), stringResource(R.string.category_general_info))
        IconColorField(iconId, color, onColorChange = { color = it }, onPickIcon = { showIconPicker = true }, iconError = showErrors && iconId == null)
        Spacer(Modifier.height(12.dp))
        val nameError = when {
            showErrors && name.isBlank() -> stringResource(R.string.category_error_name)
            nameTaken -> stringResource(R.string.category_error_name_taken)
            else -> null
        }
        OutlinedTextField(
            value = name,
            onValueChange = {
                name = it
                nameTaken = false
            },
            label = { Text(stringResource(R.string.category_name_hint)) },
            singleLine = true,
            isError = nameError != null,
            supportingText = nameError?.let { { Text(it) } },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text(stringResource(R.string.common_description_hint)) },
            minLines = 1,
            maxLines = 4,
            modifier = Modifier.fillMaxWidth(),
        )

        // A spending sub-category can stay out of its parent's budget.
        val isChild = existing?.let { !it.isParent } ?: (target is EditTarget.NewChild)
        if (effectiveType == CategoryKind.EXPENSE && isChild) {
            Spacer(Modifier.height(24.dp))
            SectionHeader(
                stringResource(R.string.category_parent_budget_exception),
                stringResource(R.string.category_parent_budget_exception_info),
            ) {
                SectionSwitch(checked = exempt, onCheckedChange = { exempt = it })
            }
        }

        // Only spending categories have a budget.
        if (effectiveType == CategoryKind.EXPENSE) {
            Spacer(Modifier.height(24.dp))
            SectionHeader(stringResource(R.string.category_section_budget), stringResource(R.string.category_budget_info) + if (AppMode.simple) "" else " " + stringResource(R.string.category_budget_info_account)) {
                MonthPicker(month, ::showMonth)
                SectionSwitch(checked = form.enabled, onCheckedChange = { form = form.copy(enabled = it) })
            }
            if (form.enabled) {
                val none = stringResource(R.string.budget_offset_none)
                val budgetLabel = stringResource(R.string.budget_offset_budget)
                val selfLabel = stringResource(R.string.budget_offset_self)
                val otherBudgets = budgets.values.filter { it.categoryId != null && it.categoryId != existing?.id }
                val budgetTargets = listOf(PickOption(BudgetOffset.SELF, selfLabel, iconId, color)) +
                    otherBudgets.map { PickOption(it.categoryId!!, it.displayName, it.displayIconId, it.categoryColor) }
                val accountOptions = accounts.filter { !it.isParent }.map { PickOption<Long?>(it.id, it.name, it.iconId, it.color) }
                // The budget and account choices open the same sheets as the trade form's; "This budget" sits above the budgets.
                fun budgetSheet(value: Long, set: (Long) -> Unit): @Composable (() -> Unit) -> Unit = { dismiss ->
                    BudgetSheet(otherBudgets, value, { set(it ?: BudgetOffset.SELF); dismiss() }, dismiss, noneLabel = selfLabel)
                }
                fun accountSheet(value: Long?, shown: List<AccountEntity>, set: (Long) -> Unit): @Composable (() -> Unit) -> Unit = { dismiss ->
                    AccountSheet(shown, value, { set(it.id); dismiss() }, dismiss)
                }
                val to = stringResource(R.string.budget_offset_add_to)

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (canSumChildren) {
                        SwitchField(
                            stringResource(R.string.category_budget_sum_children),
                            checked = form.sumChildren,
                            onCheckedChange = { form = form.copy(sumChildren = it) },
                        )
                    }
                    // Summing: the limit shows the sum, and nothing else in the section can be set.
                    MoneyTextField(
                        text = if (form.sumChildren) Money.groupThousands(childSum) else form.limitText,
                        onTextChange = { form = form.copy(limitText = it) },
                        label = stringResource(R.string.category_budget_limit),
                        enabled = !form.sumChildren,
                        isError = showErrors && !form.sumChildren && Money.parseInput(form.limitText) <= 0,
                        supportingText = if (showErrors && !form.sumChildren && Money.parseInput(form.limitText) <= 0) {
                            { Text(stringResource(R.string.category_error_limit)) }
                        } else {
                            null
                        },
                        modifier = Modifier.fillMaxWidth().focusRequester(limitFocus),
                    )
                    if (focusLimit && !form.sumChildren) {
                        LaunchedEffect(Unit) {
                            focusLimit = false
                            runCatching { limitFocus.requestFocus() }
                        }
                    }

                    if (!form.sumChildren) {
                        OffsetPicker(
                            stringResource(R.string.budget_over_action),
                            form.overOn,
                            listOf(PickOption(false, none), PickOption(true, budgetLabel)),
                        ) { form = form.copy(overOn = it) }
                        if (form.overOn) {
                            OffsetPicker(budgetLabel, form.overTarget, budgetTargets, indent = true, sheet = budgetSheet(form.overTarget) { form = form.copy(overTarget = it) }) {}
                        }

                        OffsetPicker(
                            stringResource(R.string.budget_under_action),
                            form.underMode,
                            listOfNotNull(
                                PickOption(UnderMode.NONE, none),
                                PickOption(UnderMode.BUDGET, budgetLabel),
                                // Simple mode shows no accounts: a choice made in expert mode stays, a new one isn't offered.
                                PickOption(UnderMode.ACCOUNT, stringResource(R.string.budget_offset_account))
                                    .takeIf { !AppMode.simple || form.underMode == UnderMode.ACCOUNT },
                            ),
                        ) { form = form.copy(underMode = it) }
                        when (form.underMode) {
                            UnderMode.NONE -> Unit
                            UnderMode.BUDGET ->
                                OffsetPicker(to, form.underTarget, budgetTargets, indent = true, sheet = budgetSheet(form.underTarget) { form = form.copy(underTarget = it) }) {}
                            UnderMode.ACCOUNT -> if (!AppMode.simple) {
                                OffsetPicker(
                                    stringResource(R.string.budget_offset_from_account), form.fromAccount, accountOptions, indent = true,
                                    sheet = accountSheet(form.fromAccount, accounts) { form = form.copy(fromAccount = it, toAccount = form.toAccount.takeIf { a -> a != it }) },
                                ) {}
                                OffsetPicker(
                                    to, form.toAccount, accountOptions, indent = true,
                                    sheet = accountSheet(form.toAccount, accounts.filter { it.id != form.fromAccount }) { form = form.copy(toAccount = it) },
                                ) {}
                            }
                        }
                    }
                }
            }
        }
    }

    if (showIconPicker) {
        IconPickerSheet(selectedIconId = iconId, onIconSelected = { iconId = it; showIconPicker = false }, onDismiss = { showIconPicker = false })
    }

    if (showDeleteConfirm && existing != null) {
        CategoryDeleteDialog(existing, hasTrades, childCount, viewModel) { deleted ->
            showDeleteConfirm = false
            if (deleted) onDismiss()
        }
    }
}

/** Confirms deleting [category], or archiving it when it has trades, from its editor or the delete zone. */
@Composable
private fun CategoryDeleteDialog(category: CategoryEntity, hasTrades: Boolean, childCount: Int, viewModel: CategoryViewModel, onDone: (deleted: Boolean) -> Unit) {
    ConfirmDialog(
        title = stringResource(R.string.category_delete_confirm_title),
        message = when {
            category.isParent && childCount > 0 -> stringResource(R.string.category_delete_parent_confirm_message, childCount)
            hasTrades -> stringResource(R.string.category_archive_confirm_message)
            else -> stringResource(R.string.category_delete_child_confirm_message)
        },
        onConfirm = {
            viewModel.deleteOrArchive(category)
            onDone(true)
        },
        onDismiss = { onDone(false) },
    )
}

/**
 * A section's title, then a small (i) opening [info] (what the section and its inputs do) in a
 * dialog, with an optional control (a [SectionSwitch]) at its right end.
 */
@Composable
internal fun SectionHeader(title: String, info: String, action: (@Composable () -> Unit)? = null) {
    var showInfo by rememberSaveable { mutableStateOf(false) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        // Title sits 10dp below the section above and 8dp above its content.
        modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 4.dp).heightIn(min = 28.dp),
    ) {
        // The title wraps within what the action leaves, so a long one (large font) keeps the info
        // button and the action on screen instead of pushing them off the edge.
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f, fill = false),
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.padding(start = 2.dp).size(28.dp).clip(CircleShape).clickable { showInfo = true },
            ) {
                Icon(
                    painterResource(R.drawable.ph_info),
                    contentDescription = stringResource(R.string.home_balance_info, title),
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        action?.invoke()
    }
    if (showInfo) {
        AlertDialog(
            onDismissRequest = { showInfo = false },
            title = { Text(title) },
            text = { Text(info, modifier = Modifier.verticalScroll(rememberScrollState())) },
            confirmButton = { TextButton(onClick = { showInfo = false }) { Text(stringResource(R.string.common_ok)) } },
        )
    }
}

/** Where a budget's unspent amount goes: nowhere, another budget's limit, or another account. */
private enum class UnderMode { NONE, BUDGET, ACCOUNT }

/** The Budget section's inputs for one month, as typed (the limit is still text). */
private data class BudgetForm(
    val enabled: Boolean,
    val limitText: String,
    val overOn: Boolean,
    val overTarget: Long,
    val underMode: UnderMode,
    val underTarget: Long,
    val fromAccount: Long?,
    val toAccount: Long?,
    /** The limit is the subcategories' summed; the inputs above are kept but not used. */
    val sumChildren: Boolean,
) {
    /** On needs a limit (unless summed), and an account offset two different accounts. */
    val complete: Boolean
        get() = !enabled || sumChildren || (Money.parseInput(limitText) > 0 &&
            (underMode != UnderMode.ACCOUNT || (fromAccount != null && toAccount != null && fromAccount != toAccount)))

    fun toSetting() = BudgetSetting(
        enabled = enabled,
        limit = Money.parseInput(limitText),
        overTarget = overTarget.takeIf { overOn },
        underTarget = underTarget.takeIf { underMode == UnderMode.BUDGET },
        underFromAccount = fromAccount.takeIf { underMode == UnderMode.ACCOUNT },
        underToAccount = toAccount.takeIf { underMode == UnderMode.ACCOUNT },
        sumChildren = sumChildren,
    )

    companion object {
        fun of(s: BudgetSetting?) = BudgetForm(
            enabled = s?.enabled ?: false,
            limitText = Money.inputText(s?.limit ?: 0L),
            overOn = s?.overTarget != null,
            overTarget = s?.overTarget ?: BudgetOffset.SELF,
            underMode = when {
                s?.underFromAccount != null -> UnderMode.ACCOUNT
                s?.underTarget != null -> UnderMode.BUDGET
                else -> UnderMode.NONE
            },
            underTarget = s?.underTarget ?: BudgetOffset.SELF,
            fromAccount = s?.underFromAccount,
            toAccount = s?.underToAccount,
            sumChildren = s?.sumChildren ?: false,
        )

        /** A budget row's settings in the month it was read for. */
        fun of(b: BudgetWithProgress?) = of(
            b?.let {
                // While summing, limitAmount is the sum, not the budget's own limit (read in full later).
                val limit = if (it.sumChildren) 0L else it.limitAmount ?: 0L
                BudgetSetting(it.enabled, limit, it.overTarget, it.underTarget, it.underFromAccount, it.underToAccount, it.sumChildren)
            },
        )
    }
}

/** One choice of an [OffsetPicker]; a budget or account choice carries its icon. */
internal data class PickOption<T>(val value: T, val label: String, val iconId: Long? = null, val color: Int? = null) {
    val hasIcon: Boolean get() = iconId != null || color != null
}

/**
 * "Label ........ [icon] Choice ▾" in a bordered row. A value missing from [options] (not picked yet,
 * or gone) shows "—". Tapping it opens [sheet] when given (it calls dismiss once done), else a menu of [options].
 */
@Composable
internal fun <T> OffsetPicker(
    label: String,
    value: T,
    options: List<PickOption<T>>,
    indent: Boolean = false,
    sheet: (@Composable (dismiss: () -> Unit) -> Unit)? = null,
    onSelect: (T) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    // Same corners as the outlined text fields above.
    val shape = OutlinedTextFieldDefaults.shape
    val selected = options.firstOrNull { it.value == value }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(start = if (indent) 16.dp else 0.dp)
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(shape)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .clickable { open = true }
            .padding(horizontal = 12.dp),
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Box {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (selected?.hasIcon == true) {
                    IconView(iconId = selected.iconId, size = 22.dp, color = selected.color)
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    selected?.label ?: "—",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Icon(
                    painter = painterResource(R.drawable.ph_caret_down),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp).size(12.dp),
                )
            }
            if (sheet != null) {
                if (open) sheet { open = false }
            } else DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                options.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(option.label) },
                        leadingIcon = if (option.hasIcon) {
                            { IconView(iconId = option.iconId, size = 24.dp, color = option.color) }
                        } else {
                            null
                        },
                        onClick = {
                            open = false
                            onSelect(option.value)
                        },
                    )
                }
            }
        }
    }
}
