package io.github.ngth1010v.outgo.ui.history

import io.github.ngth1010v.outgo.ui.component.MoneyTextField
import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import io.github.ngth1010v.outgo.ui.theme.isAppInDarkTheme
import androidx.compose.ui.platform.LocalContext
import androidx.annotation.PluralsRes
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.ngth1010v.outgo.R
import io.github.ngth1010v.outgo.util.ThemePrefs
import io.github.ngth1010v.outgo.data.db.dao.BudgetWithProgress
import io.github.ngth1010v.outgo.data.db.entity.AccountEntity
import io.github.ngth1010v.outgo.data.db.entity.CategoryEntity
import io.github.ngth1010v.outgo.domain.CategoryKind
import io.github.ngth1010v.outgo.domain.TradeType
import io.github.ngth1010v.outgo.ui.category.OffsetPicker
import io.github.ngth1010v.outgo.ui.category.PickOption
import io.github.ngth1010v.outgo.ui.component.BudgetSheet
import io.github.ngth1010v.outgo.ui.component.CompactOutlinedTextField
import io.github.ngth1010v.outgo.ui.component.GroupedPickerSheet
import io.github.ngth1010v.outgo.ui.component.IconView
import io.github.ngth1010v.outgo.ui.component.PickCell
import io.github.ngth1010v.outgo.ui.component.lighten
import io.github.ngth1010v.outgo.util.AppMode
import io.github.ngth1010v.outgo.util.Money
import io.github.ngth1010v.outgo.util.formatDate
import java.util.Calendar

/** An account, category or budget as the filter row and sheet show it. */
private data class FilterItem(val label: String, val iconId: Long?, val color: Int?)

private fun AccountEntity.item() = FilterItem(name, iconId, color)
private fun CategoryEntity.item() = FilterItem(name, iconId, color)
private fun text(label: String) = FilterItem(label, null, null)

/** A budget by its category: from the budget list, else the category itself (a budget since removed). */
private fun budgetItem(categoryId: Long, budgets: List<BudgetWithProgress>, categoriesById: Map<Long, CategoryEntity>): FilterItem? =
    budgets.firstOrNull { it.categoryId == categoryId }?.let { FilterItem(it.displayName, it.displayIconId, it.categoryColor) }
        ?: categoriesById[categoryId]?.item()

/** The one of [ids] picked, or just how many when there are more ([count]). */
@Composable
private fun pickedItem(ids: Set<Long>, @PluralsRes count: Int, item: (Long) -> FilterItem?): FilterItem? =
    if (ids.size > 1) text(pluralStringResource(count, ids.size, ids.size)) else ids.firstOrNull()?.let(item)

/** The parent accounts, then their subaccounts when some are picked. */
@Composable
private fun accountItems(parentIds: Set<Long>, subIds: Set<Long>, accountsById: Map<Long, AccountEntity>): List<FilterItem> = listOfNotNull(
    pickedItem(parentIds, R.plurals.history_filter_accounts) { accountsById[it]?.item() },
    pickedItem(subIds, R.plurals.history_filter_subaccounts) { accountsById[it]?.item() },
)

@Composable
private fun typeLabel(type: Int?): String = stringResource(
    when (type) {
        TradeType.EXPENSE -> R.string.trade_expense
        TradeType.INCOME -> R.string.trade_income
        TradeType.TRANSFER -> R.string.trade_transfer
        HistoryFilter.ADJUSTMENT -> R.string.history_type_adjustment
        else -> R.string.history_filter_any
    },
)

/**
 * The row atop the History list: the current filter on the left, the filter button on the right.
 * `<type> | <account>/<subaccount> | <category>/<subcategory>`, or for transfers
 * `<type> | <kind> | <from>/<subaccount>/<budget> > <to>/<subaccount>`,
 * then the dates, the note searched and the amount range. Several picks of one kind show as their count.
 */
@Composable
internal fun HistoryFilterRow(
    filter: HistoryFilter,
    accountsById: Map<Long, AccountEntity>,
    categoriesById: Map<Long, CategoryEntity>,
    budgets: List<BudgetWithProgress>,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    /** Whether delete mode is on; its trash icon (at the end) is shown only with [onDeleteMode]. */
    deleteMode: Boolean = false,
    onDeleteMode: (() -> Unit)? = null,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(
            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (filter.isEmpty) {
                Text(
                    stringResource(R.string.history_filter_none),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                // Groups of chips, "|" between groups.
                val groups = mutableListOf<List<FilterItem>>()
                filter.type?.let { groups += listOf(text(typeLabel(it))) }
                if (filter.isTransfer) {
                    filter.automatic?.let {
                        groups += listOf(text(stringResource(if (it) R.string.history_filter_automatic else R.string.history_filter_manual)))
                    }
                    groups += accountItems(filter.accountIds, filter.subAccountIds, accountsById) +
                        listOfNotNull(filter.budgetId?.let { budgetItem(it, budgets, categoriesById) })
                } else {
                    groups += accountItems(filter.accountIds, filter.subAccountIds, accountsById)
                    groups += listOfNotNull(
                        pickedItem(filter.categoryIds, R.plurals.history_filter_categories) { categoriesById[it]?.item() },
                        pickedItem(filter.subCategoryIds, R.plurals.history_filter_subcategories) { categoriesById[it]?.item() },
                    )
                }
                val from = filter.fromDay?.let(::formatDate)
                val to = filter.toDay?.let(::formatDate)
                when {
                    from != null && to != null -> groups += listOf(text("$from – $to"))
                    from != null -> groups += listOf(text(stringResource(R.string.history_filter_since, from)))
                    to != null -> groups += listOf(text(stringResource(R.string.history_filter_until, to)))
                }
                if (filter.note.isNotBlank()) groups += listOf(text("“${filter.note.trim()}”"))
                val min = filter.minAmount?.let(Money::groupThousands)
                val max = filter.maxAmount?.let(Money::groupThousands)
                when {
                    min != null && max != null -> groups += listOf(text("$min – $max"))
                    min != null -> groups += listOf(text("≥ $min"))
                    max != null -> groups += listOf(text("≤ $max"))
                }
                val shown = groups.filter { it.isNotEmpty() }
                shown.forEachIndexed { index, group ->
                    if (index > 0) Separator("|")
                    ChipGroup(group)
                }
                val toAccount = if (filter.isTransfer) accountItems(filter.toAccountIds, filter.toSubAccountIds, accountsById) else emptyList()
                if (toAccount.isNotEmpty()) {
                    Icon(
                        painterResource(R.drawable.ph_arrow_right),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp),
                    )
                    ChipGroup(toAccount)
                }
            }
        }
        // 32dp, not the default 48dp: keeps the row tight above the list.
        IconButton(onClick = onOpen, modifier = Modifier.size(32.dp)) {
            Icon(
                painterResource(R.drawable.ph_funnel_simple),
                contentDescription = stringResource(R.string.history_filter),
                tint = if (filter.isEmpty) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
            )
        }
        if (onDeleteMode != null) {
            IconButton(onClick = onDeleteMode, modifier = Modifier.size(32.dp)) {
                Icon(
                    painterResource(R.drawable.ph_trash),
                    contentDescription = stringResource(R.string.history_select_to_delete),
                    tint = if (deleteMode) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

/** [items], joined by "/". */
@Composable
private fun ChipGroup(items: List<FilterItem>) {
    items.forEachIndexed { index, item ->
        if (index > 0) Separator("/")
        FilterChip(item)
    }
}

@Composable
private fun Separator(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/**
 * Icon + name on one background: the item's color lightened, as behind its icon; darkened in the
 * dark theme instead, where the text is light.
 */
@Composable
private fun FilterChip(item: FilterItem) {
    val hasIcon = item.iconId != null || item.color != null
    val dark = isAppInDarkTheme()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .background(
                item.color?.let { if (dark) lerp(Color(it), Color.Black, 0.6f) else Color(it).lighten() } ?: MaterialTheme.colorScheme.surfaceVariant,
                RoundedCornerShape(50),
            )
            .padding(start = if (hasIcon) 3.dp else 10.dp, end = 10.dp, top = 3.dp, bottom = 3.dp),
    ) {
        if (hasIcon) {
            IconView(iconId = item.iconId, size = 20.dp, color = item.color)
            Spacer(Modifier.width(5.dp))
        }
        Text(item.label, style = MaterialTheme.typography.bodyMedium, maxLines = ThemePrefs.nameLines)
    }
}

/** Edits the History filter; every pick applies at once. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HistoryFilterSheet(
    filter: HistoryFilter,
    accountsById: Map<Long, AccountEntity>,
    categoriesById: Map<Long, CategoryEntity>,
    budgets: List<BudgetWithProgress>,
    onChange: (HistoryFilter) -> Unit,
    onDismiss: () -> Unit,
) {
    val any = stringResource(R.string.history_filter_any)
    val kind = if (filter.type == TradeType.INCOME) CategoryKind.INCOME else CategoryKind.EXPENSE
    fun categories(parentId: Long?) = categoriesById.values
        .filter { it.parentId == parentId && !it.archived && (parentId != null || it.type == kind) }
        .sortedBy { it.sortOrder }
        .map { PickOption(it.id, it.name, it.iconId, it.color) }
    val categoryTitle = stringResource(R.string.history_filter_select_categories)
    val categoryHint = stringResource(R.string.trade_search_category_hint)

    // Opened tall: the sheet has text fields, and the keyboard would cover a half-open one.
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.history_filter), style = MaterialTheme.typography.titleMedium)
            val simple = AppMode.simple
            if (!simple) OffsetPicker(
                stringResource(R.string.history_filter_type),
                filter.type,
                listOf(null, TradeType.EXPENSE, TradeType.INCOME, TradeType.TRANSFER, HistoryFilter.ADJUSTMENT).map { PickOption(it, typeLabel(it)) },
            ) {
                // Category, budget and transfer picks belong to one type: a new type drops them.
                if (it != filter.type) {
                    onChange(
                        filter.copy(
                            type = it, categoryIds = emptySet(), subCategoryIds = emptySet(), budgetId = null,
                            toAccountIds = emptySet(), toSubAccountIds = emptySet(), automatic = null,
                        ),
                    )
                }
            }
            // Right under the type, whatever it is: a new type keeps it.
            if (!simple) AccountPicker(
                stringResource(if (filter.isTransfer) R.string.history_filter_from else R.string.history_filter_account),
                filter.accountIds,
                filter.subAccountIds,
                accountsById,
            ) { parents, subs -> onChange(filter.copy(accountIds = parents, subAccountIds = subs)) }
            if (filter.isTransfer) {
                OffsetPicker(
                    stringResource(R.string.history_filter_kind),
                    filter.automatic,
                    listOf(
                        PickOption<Boolean?>(null, any),
                        PickOption(true, stringResource(R.string.history_filter_automatic)),
                        PickOption(false, stringResource(R.string.history_filter_manual)),
                    ),
                ) { onChange(filter.copy(automatic = it)) }
                OffsetPicker(
                    stringResource(R.string.history_filter_budget),
                    filter.budgetId,
                    anyAnd(any, budgets.filter { it.categoryId != null }) {
                        PickOption(it.categoryId, it.displayName, it.displayIconId, it.categoryColor)
                    },
                    sheet = { dismiss ->
                        BudgetSheet(
                            budgets = budgets,
                            selectedId = filter.budgetId,
                            onSelect = { onChange(filter.copy(budgetId = it)); dismiss() },
                            onDismiss = dismiss,
                            noneLabel = any,
                        )
                    },
                ) {}
                AccountPicker(
                    stringResource(R.string.history_filter_to),
                    filter.toAccountIds,
                    filter.toSubAccountIds,
                    accountsById,
                ) { parents, subs -> onChange(filter.copy(toAccountIds = parents, toSubAccountIds = subs)) }
            } else if (filter.hasCategories || simple) {
                // Categories are per type: pick Expense or Income first (adjustments have none).
                MultiPicker(
                    stringResource(R.string.history_filter_category),
                    filter.categoryIds,
                    listOf("" to categories(null)),
                    R.plurals.history_filter_categories,
                    categoryTitle,
                    categoryHint,
                ) { picked ->
                    // A dropped category takes its subcategories along.
                    onChange(
                        filter.copy(
                            categoryIds = picked,
                            subCategoryIds = filter.subCategoryIds.filterTo(mutableSetOf()) { categoriesById[it]?.parentId in picked },
                        ),
                    )
                }
                // Subcategories need their category.
                if (filter.categoryIds.isNotEmpty()) MultiPicker(
                    stringResource(R.string.history_filter_subcategory),
                    filter.subCategoryIds,
                    categories(null).filter { it.value in filter.categoryIds }.map { it.label to categories(it.value) },
                    R.plurals.history_filter_subcategories,
                    categoryTitle,
                    categoryHint,
                    indent = true,
                ) { onChange(filter.copy(subCategoryIds = it)) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DateField(stringResource(R.string.history_filter_from_date), filter.fromDay, Modifier.weight(1f)) {
                    onChange(filter.copy(fromDay = it))
                }
                DateField(stringResource(R.string.history_filter_to_date), filter.toDay, Modifier.weight(1f)) {
                    onChange(filter.copy(toDay = it))
                }
            }
            CompactOutlinedTextField(
                value = filter.note,
                onValueChange = { onChange(filter.copy(note = it.take(100))) },
                label = stringResource(R.string.history_filter_note),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AmountFilterField(stringResource(R.string.history_filter_min), filter.minAmount, Modifier.weight(1f)) {
                    onChange(filter.copy(minAmount = it))
                }
                AmountFilterField(stringResource(R.string.history_filter_max), filter.maxAmount, Modifier.weight(1f)) {
                    onChange(filter.copy(maxAmount = it))
                }
            }
            OutlinedButton(onClick = { onChange(HistoryFilter()) }, enabled = !filter.isEmpty, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.history_filter_clear))
            }
        }
    }
}

/** "Any", then [items] as picker options. */
private fun <T> anyAnd(any: String, items: List<T>, pick: (T) -> PickOption<Long?>): List<PickOption<Long?>> =
    listOf(PickOption<Long?>(null, any)) + items.map(pick)

/**
 * A parent accounts row, then, once some are picked, an indented subaccounts row. A parent with no
 * subaccount picked matches all of its own. [onChange] gets the new parents and subaccounts.
 */
@Composable
private fun AccountPicker(
    label: String,
    parentIds: Set<Long>,
    subIds: Set<Long>,
    accountsById: Map<Long, AccountEntity>,
    onChange: (parents: Set<Long>, subs: Set<Long>) -> Unit,
) {
    val title = stringResource(R.string.history_filter_select_accounts)
    val hint = stringResource(R.string.trade_search_account_hint)
    val active = accountsById.values.filter { !it.archived }.sortedBy { it.sortOrder }
    fun options(accounts: List<AccountEntity>) = accounts.map { PickOption(it.id, it.name, it.iconId, it.color) }
    val parents = active.filter { it.isParent }
    MultiPicker(label, parentIds, listOf("" to options(parents)), R.plurals.history_filter_accounts, title, hint) { picked ->
        // A dropped parent takes its subaccounts along.
        onChange(picked, subIds.filterTo(mutableSetOf()) { accountsById[it]?.parentId in picked })
    }
    if (parentIds.isNotEmpty()) MultiPicker(
        stringResource(R.string.history_filter_subaccount),
        subIds,
        parents.filter { it.id in parentIds }.map { parent -> parent.name to options(active.filter { it.parentId == parent.id }) },
        R.plurals.history_filter_subaccounts,
        title,
        hint,
        indent = true,
    ) { onChange(parentIds, it) }
}

/**
 * A row showing what is picked ("All", the one pick, or the [count] of them) that opens a grid of
 * [sections] (title, blank for none, to its options) to pick any number from.
 */
@Composable
private fun MultiPicker(
    label: String,
    selected: Set<Long>,
    sections: List<Pair<String, List<PickOption<Long>>>>,
    @PluralsRes count: Int,
    title: String,
    searchHint: String,
    indent: Boolean = false,
    onChange: (Set<Long>) -> Unit,
) {
    val shown = when (selected.size) {
        0 -> text(stringResource(R.string.history_filter_any))
        else -> pickedItem(selected, count) { id ->
            sections.firstNotNullOfOrNull { (_, options) -> options.firstOrNull { it.value == id } }?.let { FilterItem(it.label, it.iconId, it.color) }
        }
    }
    OffsetPicker(
        label,
        Unit,
        listOfNotNull(shown?.let { PickOption(Unit, it.label, it.iconId, it.color) }),
        indent = indent,
        sheet = { dismiss -> GridPickerSheet(title, searchHint, sections, selected, dismiss, onChange) },
    ) {}
}

/** One cell of [GridPickerSheet], or a section's header (no [parentId]; negative [id]s, clear of real ones). */
private data class GridPick(val id: Long, val parentId: Long?, val name: String, val iconId: Long?, val color: Int)

/**
 * [sections] as grids of icons, like the Trade screen's pickers. Each tap adds or drops one and
 * applies at once, the sheet staying open; "All" on top drops every pick and closes it, "OK" just closes it.
 */
@Composable
private fun GridPickerSheet(
    title: String,
    searchHint: String,
    sections: List<Pair<String, List<PickOption<Long>>>>,
    selected: Set<Long>,
    dismiss: () -> Unit,
    onChange: (Set<Long>) -> Unit,
) {
    val items = remember(sections) {
        sections.filter { it.second.isNotEmpty() }.flatMapIndexed { index, (name, options) ->
            val sectionId = -1L - index
            listOf(GridPick(sectionId, null, name, null, 0)) +
                options.map { GridPick(it.value, sectionId, it.label, it.iconId, it.color ?: 0) }
        }
    }
    GroupedPickerSheet(
        title = title,
        searchHint = searchHint,
        items = items,
        parentId = { it.parentId },
        id = { it.id },
        name = { it.name },
        // The sheet knows one pick only: the cells look theirs up in [selected] instead.
        selectedId = null,
        cell = { item, _, onClick, modifier ->
            val picked = item.id in selected
            PickCell(item.name, item.iconId, item.color, picked, onClick, modifier.semantics { this.selected = picked })
        },
        onSelect = { onChange(if (it.id in selected) selected - it.id else selected + it.id) },
        onDismiss = dismiss,
        header = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { onChange(emptySet()); dismiss() }) { Text(stringResource(R.string.history_filter_any)) }
                TextButton(onClick = dismiss) { Text(stringResource(R.string.common_ok)) }
            }
        },
    )
}

/**
 * A day picked in the system date picker, drawn like the amount fields: an outlined field with its
 * label inside; × clears it.
 */
@Composable
private fun DateField(label: String, dayStart: Long?, modifier: Modifier, onChange: (Long?) -> Unit) {
    val context = LocalContext.current
    Box(modifier) {
        CompactOutlinedTextField(
            value = dayStart?.let(::formatDate).orEmpty(),
            onValueChange = {},
            readOnly = true,
            label = label,
            trailingIcon = {
                if (dayStart == null) {
                    Icon(painterResource(R.drawable.ph_caret_down), contentDescription = null, modifier = Modifier.size(12.dp))
                } else {
                    IconButton(onClick = { onChange(null) }) {
                        Icon(painterResource(R.drawable.ph_x), contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        // Taps open the date picker instead of focusing the field; the × (48dp wide) stays tappable.
        Box(
            Modifier
                .matchParentSize()
                .padding(end = if (dayStart == null) 0.dp else 48.dp)
                .clickable(interactionSource = null, indication = null) {
                    val cal = Calendar.getInstance().apply { dayStart?.let { timeInMillis = it } }
                    DatePickerDialog(
                        context,
                        { _, year, month, day ->
                            val picked = Calendar.getInstance().apply {
                                clear()
                                set(year, month, day)
                            }
                            onChange(picked.timeInMillis)
                        },
                        cal.get(Calendar.YEAR),
                        cal.get(Calendar.MONTH),
                        cal.get(Calendar.DAY_OF_MONTH),
                    ).show()
                },
        )
    }
}

/** An amount bound; empty means none. Keeps its own text so "4." can be typed on the way to "4.5". */
@Composable
private fun AmountFilterField(label: String, amount: Long?, modifier: Modifier, onChange: (Long?) -> Unit) {
    var text by remember { mutableStateOf(amount?.let(Money::inputText).orEmpty()) }
    val shown = if (text.isEmpty() && amount == null || Money.parseInput(text) == amount) text else amount?.let(Money::inputText).orEmpty()
    MoneyTextField(
        text = shown,
        onTextChange = {
            text = it
            onChange(it.takeIf(String::isNotEmpty)?.let(Money::parseInput))
        },
        label = label,
        modifier = modifier,
        compact = true,
    )
}
