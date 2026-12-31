package io.github.ngth1010v.outgo.ui.analysis

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import io.github.ngth1010v.outgo.ui.component.DayCalendarDialog
import io.github.ngth1010v.outgo.ui.component.MonthGridDialog
import io.github.ngth1010v.outgo.ui.component.YearGridDialog
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.Stable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.BoxWithConstraints
import io.github.ngth1010v.outgo.ui.component.ShowOverlay
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import io.github.ngth1010v.outgo.ui.component.SwipeableSnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.heightIn
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.github.ngth1010v.outgo.ui.component.OutgoSegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.ngth1010v.outgo.R
import io.github.ngth1010v.outgo.util.DateTimePrefs
import io.github.ngth1010v.outgo.util.formatDate
import io.github.ngth1010v.outgo.util.formatHour
import io.github.ngth1010v.outgo.domain.CategoryKind
import io.github.ngth1010v.outgo.ui.LocalAppContainer
import io.github.ngth1010v.outgo.ui.component.reorderableItem
import io.github.ngth1010v.outgo.ui.component.DeleteZone
import io.github.ngth1010v.outgo.ui.component.rememberDeleteZone
import io.github.ngth1010v.outgo.ui.component.rememberReorderState
import io.github.ngth1010v.outgo.ui.nav.HistoryType
import io.github.ngth1010v.outgo.ui.theme.BudgetWarningYellow
import io.github.ngth1010v.outgo.ui.theme.CardColor
import io.github.ngth1010v.outgo.util.AppMode
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/**
 * One flat pager: every year's months, then that year's page. Only
 * three pages are ever composed (`beyondViewportPageCount = 1`) and the ViewModel keeps the last
 * five months' results, so swiping back to a page already seen renders straight from cache with no
 * skeleton.
 *
 * Every month page shows the same chart list, each card at a height that does not depend on the
 * data (see [chartHeight]); the year pages share a list of their own. The month pages follow one
 * scroll position ([ScrollAnchor]) and the year pages another: a swipe or a caret lands on the next
 * month with the same chart in the same place, and stepping over a year page keeps that position.
 */
@Composable
fun AnalysisScreen(
    visible: Boolean = true,
    onOpenTrade: (Long) -> Unit = {},
    onOpenDay: (HistoryType, Long) -> Unit = { _, _ -> },
    /** A day (`yyyyMMdd`) to show in Day mode, asked for by History; [onDayOpened] clears it. */
    openDay: Int? = null,
    onDayOpened: () -> Unit = {},
) {
    val container = LocalAppContainer.current
    val viewModel: AnalysisViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                AnalysisViewModel(
                    container.statDao,
                    container.tradeRepository,
                    container.categoryRepository,
                    container.accountRepository,
                    container.budgetRepository,
                    container.settingRepository,
                )
            }
        },
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Shown again after another tab: budget and savings settings may have changed there.
    var wasVisible by remember { mutableStateOf(visible) }
    LaunchedEffect(visible) {
        if (visible && !wasVisible) viewModel.onShown()
        wasVisible = visible
    }
    val actions = remember(onOpenTrade, onOpenDay) { InsightActions(onOpenTrade, onOpenDay) }
    val monthAnchor = remember { ScrollAnchor() }
    val yearAnchor = remember { ScrollAnchor() }
    val dayAnchor = remember { ScrollAnchor() }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val snackbar = remember { SnackbarHostState() }
    val deletedLabel = stringResource(R.string.analysis_chart_deleted)
    val undoLabel = stringResource(R.string.trade_undo)
    val onDeleted: (LayoutSlot, Int, ChartCard) -> Unit = { slot, index, card ->
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            if (snackbar.showSnackbar(deletedLabel, actionLabel = undoLabel, duration = SnackbarDuration.Short) == SnackbarResult.ActionPerformed) {
                viewModel.restoreCard(slot, index, card)
            }
        }
    }

    // Days and months are two pagers: switching between them builds the other one, opened on the
    // page picked.
    val dayMode = state.selected is AnalysisPage.Day
    val pages: List<AnalysisPage> = if (dayMode) state.dayPages else state.pages
    // Opens on the current month, not on the first page of the list.
    val pageCount by rememberUpdatedState(pages.size)
    val pagerState = remember(dayMode) {
        PagerState(currentPage = pages.indexOf(state.selected).coerceAtLeast(0)) { pageCount }
    }
    // The page fades in after a mode switch, the same way between all three modes.
    val fade = remember { Animatable(1f) }

    // The page list starts as [this month, this year] and grows backwards once the earliest month
    // with data is known; keep the selected page under the same index when that happens.
    LaunchedEffect(pages) {
        val index = pages.indexOf(state.selected)
        if (index >= 0 && index != pagerState.currentPage) pagerState.scrollToPage(index)
    }

    // Same as the header's Day switch: in Day mode jump there, else switch modes onto that day.
    LaunchedEffect(openDay) {
        val target = AnalysisPage.Day(openDay ?: return@LaunchedEffect)
        onDayOpened()
        val at = pages.indexOf(target)
        if (dayMode && at >= 0) scope.launch { pagerState.scrollToPage(at) } else viewModel.selectPage(target)
    }

    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.drop(1).collect { index ->
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            viewModel.state.value.let { if (dayMode) it.dayPages else it.pages }.getOrNull(index)?.let(viewModel::onPageSettled)
        }
    }

    Scaffold(
        topBar = {
            AnalysisHeader(
                pages = pages,
                monthPages = state.pages,
                index = pagerState.currentPage,
                currentMonth = viewModel.currentMonth,
                today = viewModel.today,
                // Tied to the pager, so it follows a finger and a caret's slide alike: the period slips
                // aside and fades until half way, where the next one comes in from the other side.
                labelMotion = Modifier.graphicsLayer {
                    val away = pagerState.currentPageOffsetFraction * 2
                    translationX = -away * LabelShift.toPx()
                    alpha = (1f - away * away).coerceIn(0f, 1f) * fade.value
                },
                onGoTo = { target -> scope.launch { pagerState.animateScrollToPage(target) } },
                onSwitch = { target ->
                    scope.launch {
                        fade.snapTo(0f)
                        // Straight there: a slide would run through every month before the year's page.
                        val at = pages.indexOf(target)
                        if (at >= 0) pagerState.scrollToPage(at) else viewModel.selectPage(target)
                        // Building the page takes a long frame, which would swallow the fade.
                        repeat(2) { withFrameNanos { } }
                        fade.animateTo(1f, tween(ModeFadeMs))
                    }
                },
            )
        },
        snackbarHost = { SwipeableSnackbarHost(snackbar) },
    ) { padding ->
        // Only the pager is rebuilt between days and months: the header stays, so its switch animates.
        key(dayMode) { HorizontalPager(
            state = pagerState,
            beyondViewportPageCount = 1,
            modifier = Modifier.fillMaxSize().padding(padding).graphicsLayer { alpha = fade.value },
            // Must be a Bundle-storable type: a data class key crashes the lazy layout.
            key = { pages.getOrNull(it)?.key ?: -it },
        ) { index ->
            when (val page = pages.getOrNull(index) ?: return@HorizontalPager) {
                is AnalysisPage.Month -> {
                    // By page rather than index: the index shifts when the list grows backwards.
                    val listState = rememberSyncedListState(monthAnchor) { pages.getOrNull(pagerState.settledPage) == page }
                    ProvideInsightFormats { MonthPage(page, listState, state, viewModel, onDeleted, actions) }
                }
                is AnalysisPage.Year -> {
                    val listState = rememberSyncedListState(yearAnchor) { pages.getOrNull(pagerState.settledPage) == page }
                    ProvideInsightFormats { YearPage(page, listState, state, viewModel, onDeleted, actions) }
                }
                is AnalysisPage.Day -> {
                    val listState = rememberSyncedListState(dayAnchor) { pages.getOrNull(pagerState.settledPage) == page }
                    ProvideInsightFormats { DayPage(page, listState, state, viewModel, onDeleted, actions) }
                }
            }
        } }
    }
}

private const val ModeFadeMs = 220

/** How far the header's period slips aside while the page changes. */
private val LabelShift = 20.dp

// ---------------------------------------------------------------- scroll sync

/**
 * The one scroll position every month page shares. The settled page writes it as it scrolls; every
 * other composed month page — the neighbours a swipe reveals, a page a caret jumps to — reads it.
 * The cards are the same list at the same heights on every month page, so the same item index and
 * offset put the same chart at the same place.
 */
@Stable
private class ScrollAnchor {
    var index by mutableIntStateOf(0)
    var offset by mutableIntStateOf(0)
}

@Composable
private fun rememberSyncedListState(anchor: ScrollAnchor, isLeader: () -> Boolean): LazyListState {
    val listState = rememberLazyListState(anchor.index, anchor.offset)
    val leader by rememberUpdatedState(isLeader)
    LaunchedEffect(listState, anchor) {
        snapshotFlow {
            SyncPoint(leader(), listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset, anchor.index, anchor.offset)
        }.collect { point ->
            if (point.leader) {
                anchor.index = point.index
                anchor.offset = point.offset
            } else if (point.index != point.anchorIndex || point.offset != point.anchorOffset) {
                listState.scrollToItem(point.anchorIndex, point.anchorOffset)
            }
        }
    }
    return listState
}

private data class SyncPoint(val leader: Boolean, val index: Int, val offset: Int, val anchorIndex: Int, val anchorOffset: Int)

// --------------------------------------------------------------------- header

/**
 * One period picker: the carets step through the periods of the mode shown (days, months, or
 * years), the double carets by a bigger one (see [jumpTarget]), the label names the period, "Now"
 * leads to the last one, and the Day / Month / Year switch under them changes the mode. The
 * month pager's swipe still walks its flat list, a year's summary after its December, and the
 * switch follows the page it settles on; days have a pager of their own.
 */
@Composable
private fun AnalysisHeader(
    /** The pages of the pager shown: the days, or the months and years. */
    pages: List<AnalysisPage>,
    /** The month pager's pages, where the Month and Year switches lead from a day. */
    monthPages: List<AnalysisPage>,
    index: Int,
    currentMonth: Int,
    today: Int,
    /** Moves the period's label with the pages. */
    labelMotion: Modifier,
    onGoTo: (Int) -> Unit,
    /** Opens a page of the other pager. */
    onSwitch: (AnalysisPage) -> Unit,
) {
    val current = pages.getOrNull(index)
    val year = current?.year ?: (currentMonth / 100)
    val yearMode = current is AnalysisPage.Year
    val dayMode = current is AnalysisPage.Day
    // The neighbouring period of the same mode: the day, month (or year summary) before or after.
    fun step(delta: Int): Int? {
        var i = index + delta
        while (i in pages.indices) {
            if ((pages[i] is AnalysisPage.Year) == yearMode) return i
            i += delta
        }
        return null
    }
    fun jump(delta: Long): Int? = jumpTarget(current, delta)?.let(pages::indexOf)?.takeIf { it >= 0 }
    // The switch to Month opens the year on its last month (this month, for the current year); from a day, its month.
    val monthTarget: AnalysisPage? = when (current) {
        is AnalysisPage.Day -> AnalysisPage.Month(current.dayKey / 100).takeIf { it in monthPages }
        is AnalysisPage.Year -> monthPages.lastOrNull { it is AnalysisPage.Month && it.year == year }
        else -> null
    }
    val yearTarget = AnalysisPage.Year(year).takeIf { it in monthPages && !yearMode }
    val dayTarget = current?.takeIf { !dayMode }?.let { AnalysisPage.Day(dayFor(it, today)) }

    Column(
        modifier = Modifier.fillMaxWidth().padding(start = PageGutter, end = PageGutter, top = 2.dp, bottom = 6.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            val previous = when {
                dayMode -> R.string.analysis_previous_day
                yearMode -> R.string.analysis_previous_year
                else -> R.string.analysis_previous_month
            }
            val next = when {
                dayMode -> R.string.analysis_next_day
                yearMode -> R.string.analysis_next_year
                else -> R.string.analysis_next_month
            }
            // In Year mode they lead nowhere, but stay so nothing moves; TalkBack skips their name.
            val jumpBack = if (dayMode) R.string.analysis_previous_month else R.string.analysis_previous_year
            val jumpOn = if (dayMode) R.string.analysis_next_month else R.string.analysis_next_year
            ArrowButton(
                jump(-1), if (yearMode) null else stringResource(jumpBack), rotation = 180f, onGoTo = onGoTo,
                icon = R.drawable.ph_caret_double_right, width = JumpButtonWidth,
            )
            ArrowButton(step(-1), stringResource(previous), rotation = 180f, onGoTo = onGoTo)
            // Always numbers ("16/12/2026", "11/2026"): one form for every period and language. The
            // box is as wide as the longest (a day) in every mode, so the arrows
            // never move between days, months and years.
            val labelStyle = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            val measurer = rememberTextMeasurer()
            val density = LocalDensity.current
            var picking by remember { mutableStateOf(false) }
            val labelWidth = remember(labelStyle, density) {
                with(density) { measurer.measure("00/00/0000", labelStyle, maxLines = 1, softWrap = false).size.width.toDp() }
            }
            Text(
                when (current) {
                    is AnalysisPage.Day -> formatDate(dateOfDayKey(current.dayKey))
                    is AnalysisPage.Month -> String.format(Locale.US, "%02d/%d", current.monthKey % 100, current.year)
                    else -> year.toString()
                },
                style = labelStyle,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                modifier = labelMotion
                    .width(labelWidth)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(enabled = current != null, onClickLabel = stringResource(R.string.analysis_pick_period)) { picking = true }
                    .padding(vertical = 6.dp),
            )
            if (picking && current != null) {
                PeriodPickerDialog(current, pages, currentMonth, today, onDismiss = { picking = false }) { target ->
                    picking = false
                    pages.indexOf(target).takeIf { it >= 0 && it != index }?.let(onGoTo)
                }
            }
            ArrowButton(step(1), stringResource(next), rotation = 0f, onGoTo = onGoTo)
            ArrowButton(
                jump(1), if (yearMode) null else stringResource(jumpOn), rotation = 0f, onGoTo = onGoTo,
                icon = R.drawable.ph_caret_double_right, width = JumpButtonWidth,
            )
            Spacer(Modifier.weight(1f))
            // Leads to today, this month, or this year's summary; off when already there.
            val latest = pages.indexOf(
                when {
                    dayMode -> AnalysisPage.Day(today)
                    yearMode -> AnalysisPage.Year(currentMonth / 100)
                    else -> AnalysisPage.Month(currentMonth)
                },
            )
            TextButton(
                onClick = { onGoTo(latest) },
                enabled = latest >= 0 && latest != index,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier.heightIn(min = 32.dp),
            ) {
                Text(stringResource(R.string.analysis_now), style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false)
            }
        }
        ModeSwitch(
            selected = when {
                dayMode -> 0
                yearMode -> 2
                else -> 1
            },
            targets = listOf(dayTarget, monthTarget, yearTarget),
            onSwitch = onSwitch,
        )
    }
}

/**
 * Where a double caret leads from [current]: a month away from a day, a year away from a month. A day
 * the other month doesn't have becomes its last one (31/10 to 30/9). A year has no bigger step.
 */
private fun jumpTarget(current: AnalysisPage?, delta: Long): AnalysisPage? = when (current) {
    is AnalysisPage.Day -> AnalysisPage.Day(dayKeyOf(dateOfDayKey(current.dayKey).plusMonths(delta)))
    is AnalysisPage.Month -> AnalysisPage.Month(current.monthKey + 100 * delta.toInt())
    else -> null
}

/**
 * Tapping the period opens a picker of the mode shown: a calendar for a day, a month grid, or a
 * year grid. Only periods with a page in [pages] can be picked.
 */
@Composable
private fun PeriodPickerDialog(current: AnalysisPage, pages: List<AnalysisPage>, currentMonth: Int, today: Int, onDismiss: () -> Unit, onPick: (AnalysisPage) -> Unit) {
    when (current) {
        is AnalysisPage.Day -> DayCalendarDialog(
            selected = current.dayKey,
            first = (pages.first() as AnalysisPage.Day).dayKey,
            last = (pages.last() as AnalysisPage.Day).dayKey,
            today = today,
            todayLabel = stringResource(R.string.analysis_today),
            onDismiss = onDismiss,
        ) { onPick(AnalysisPage.Day(it)) }
        is AnalysisPage.Month -> MonthGridDialog(
            selected = current.monthKey,
            onDismiss = onDismiss,
            enabled = { AnalysisPage.Month(it) in pages },
        ) { onPick(AnalysisPage.Month(it)) }
        is AnalysisPage.Year -> YearGridDialog(
            selected = current.year,
            years = pages.filterIsInstance<AnalysisPage.Year>().map { it.year },
            current = currentMonth / 100,
            currentLabel = stringResource(R.string.analysis_this_year),
            onDismiss = onDismiss,
        ) { onPick(AnalysisPage.Year(it)) }
    }
}

/**
 * Day / Month / Year, across the screen. [targets] are where each segment leads; a null one is the
 * mode shown, or a period with no page.
 */
@Composable
private fun ModeSwitch(selected: Int, targets: List<AnalysisPage?>, onSwitch: (AnalysisPage) -> Unit) {
    val labels = listOf(R.string.analysis_mode_day, R.string.analysis_mode_month, R.string.analysis_mode_year).map { stringResource(it) }
    // 32dp at the default font, plus however much the label's line grows on a larger one.
    val label = MaterialTheme.typography.labelLarge.lineHeight
    val switchHeight = ModeSwitchHeight + with(LocalDensity.current) { label.toDp() } - label.value.dp
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth().height(switchHeight)) {
        labels.indices.forEach { i ->
            OutgoSegmentedButton(
                selected = i == selected,
                onClick = { targets[i]?.let(onSwitch) },
                enabled = i == selected || targets[i] != null,
                shape = SegmentedButtonDefaults.itemShape(i, labels.size),
            ) {
                Text(
                    labels[i],
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    softWrap = false,
                    modifier = FullLine,
                )
            }
        }
    }
}

/**
 * The switch's labels at their full line height: the button's 8dp vertical padding leaves less
 * than a line inside 32dp, which would cut the descenders ("g" in "Tháng").
 */
private val FullLine = Modifier.wrapContentHeight(unbounded = true)

/** 80% of a segmented button's 40dp height. */
private val ModeSwitchHeight = 32.dp

/** The row of the arrows and the period. */
private val HeaderRowHeight = 40.dp
private val HeaderIconSize = 20.dp
private val ArrowButtonWidth = 36.dp
private val JumpButtonWidth = 28.dp

@Composable
private fun ArrowButton(
    target: Int?,
    description: String?,
    rotation: Float,
    onGoTo: (Int) -> Unit,
    @DrawableRes icon: Int = R.drawable.ph_caret_right,
    width: Dp = ArrowButtonWidth,
) {
    IconButton(
        onClick = { target?.let(onGoTo) },
        enabled = target != null,
        modifier = Modifier.size(width, HeaderRowHeight).alpha(if (target != null) 1f else 0.3f),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = description,
            modifier = Modifier.size(HeaderIconSize).rotate(rotation),
        )
    }
}

// ------------------------------------------------------------------ chart list

/** Space between the screen edge and a card; the card's own padding brings its content to 20dp. */
private val PageGutter = 12.dp
private val CardPadding = 8.dp
private val CardShape = RoundedCornerShape(12.dp)

/** Shared with the budget, savings, category and account rows. */
@Composable
private fun cardColor(): Color = CardColor

/**
 * One page's cards. A long press lifts a card (see [rememberReorderState]); dropping it with the
 * finger inside the red zone on the right edge deletes it instead of placing it.
 */
@Composable
private fun ChartList(
    month: Int,
    slot: LayoutSlot,
    cards: List<ChartCard>,
    state: AnalysisUiState,
    listState: LazyListState,
    viewModel: AnalysisViewModel,
    onDeleted: (LayoutSlot, Int, ChartCard) -> Unit,
    /** Draws a card's section; its content gets the given height (the card's, or the full screen's). */
    chart: @Composable (ChartCard, Dp) -> Unit,
) {
    val reorder = rememberReorderState(listState)
    val scope = rememberCoroutineScope()
    val deleteZone = rememberDeleteZone(reorder)
    var showAdd by remember { mutableStateOf(false) }
    // The card shown full screen, by id: chip changes made there replace the card, so it is looked up again.
    var expandedId by rememberSaveable(slot) { mutableStateOf<Long?>(null) }
    reorder.update(
        keys = cards.map { it.id },
        canDrag = { true },
        isSlot = { _, _ -> true },
        onMove = { key, to -> viewModel.moveCard(slot, key as Long, to) },
        onDrop = { key ->
            val card = cards.firstOrNull { it.id == key }
            if (card != null && deleteZone.isActive()) {
                onDeleted(slot, viewModel.removeCard(slot, card.id), card)
            } else {
                viewModel.saveLayout(slot)
            }
        },
    )

    Box(modifier = Modifier.fillMaxSize().then(deleteZone.edge)) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = PageGutter, end = PageGutter, top = 4.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(cards, key = { it.id }, contentType = { it.type }) { card ->
                val action = cardAction(card, state, month) { viewModel.updateCard(slot, it) }
                Box(
                    modifier = reorderableItem(reorder, card.id)
                        // Opaque, so a lifted card hides what it passes over; its shadow comes from the lift.
                        .background(cardColor(), CardShape)
                        .padding(CardPadding)
                        // Fixed per chart and chip, never per data: every page lays out alike.
                        .height(chartHeight(card.type)),
                ) {
                    CompositionLocalProvider(
                        LocalSectionAction provides action,
                        LocalSectionInfo provides card.type,
                        LocalSectionExpand provides { expandedId = card.id },
                    ) { chart(card, chartContentHeight(card.type)) }
                }
            }
            item(key = "add", contentType = "add") {
                FilledTonalButton(
                    onClick = { showAdd = true },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.filledTonalButtonColors(containerColor = cardColor()),
                ) {
                    Icon(painterResource(R.drawable.ph_plus), contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.analysis_add_chart))
                }
            }
        }
        DeleteZone(deleteZone, stringResource(R.string.analysis_delete_chart), Modifier.align(Alignment.CenterEnd))
    }

    val expanded = cards.firstOrNull { it.id == expandedId }
    if (expanded != null) {
        FullscreenCard(
            card = expanded,
            action = cardAction(expanded, state, month) { viewModel.updateCard(slot, it) },
            onClose = { expandedId = null },
            chart = chart,
        )
    }

    if (showAdd) {
        AddChartSheet(
            slot = slot,
            onSelect = { type ->
                showAdd = false
                viewModel.addCard(slot, type)
                scope.launch { listState.animateScrollToItem(cards.size) }
            },
            onDismiss = { showAdd = false },
        )
    }
}

/** A card's gear (its settings sheet), or null for a chart without settings. */
private fun cardAction(card: ChartCard, state: AnalysisUiState, month: Int, onChange: (ChartCard) -> Unit): (@Composable () -> Unit)? =
    if ((card.type.hasMode && !AppMode.simple) || card.type.hasParent || card.type.hasToggles || card.type.pick != null || card.type.hasMetric) {
        { CardChips(card, state, month, onChange) }
    } else {
        null
    }

/**
 * One card over the whole app (see [ShowOverlay]), in portrait like the app: the same section with
 * the same chips, its content given all the room under the title row (see [LocalFullscreenChart]).
 * The arrows next to the (i), or Back, close it.
 */
@Composable
private fun FullscreenCard(
    card: ChartCard,
    action: (@Composable () -> Unit)?,
    onClose: () -> Unit,
    chart: @Composable (ChartCard, Dp) -> Unit,
) {
    BackHandler(onBack = onClose)
    ShowOverlay {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(FullscreenPadding),
        ) {
            // The section's title row and the gap under it come off the top.
            val content = maxHeight - chartHeight(card.type) + chartContentHeight(card.type)
            CompositionLocalProvider(
                LocalSectionAction provides action,
                LocalSectionInfo provides card.type,
                LocalSectionExpand provides onClose,
                LocalFullscreenChart provides remember(content) { FullscreenChart(content) },
            ) { chart(card, content) }
        }
    }
}

private val FullscreenPadding = 12.dp

@Composable
private fun CardChips(card: ChartCard, state: AnalysisUiState, month: Int, onChange: (ChartCard) -> Unit) {
    var showOptions by remember { mutableStateOf(false) }
    // Every setting lives in the gear sheet: nothing else sits on the title row.
    IconButton(onClick = { showOptions = true }, modifier = Modifier.size(28.dp)) {
        Icon(
            painter = painterResource(R.drawable.ph_gear_six),
            contentDescription = stringResource(R.string.analysis_chart_settings),
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
        )
    }
    if (showOptions && card.type.isCashFlow) {
        CashFlowOptionsSheet(
            title = chartName(card.type),
            card = card,
            tree = CashTree(state.allAccountTree, state.incomeTree, state.expenseTree),
            onChange = onChange,
            onDismiss = { showOptions = false },
        )
    } else if (showOptions) {
        ChartOptionsSheet(
            title = chartName(card.type),
            card = card,
            options = chartOptions(card, state, month),
            onChange = onChange,
            onDismiss = { showOptions = false },
        )
    }
}

/** What [card]'s settings sheet offers: one pick (a parent, savings account or budget) and the items to show. */
@Composable
private fun chartOptions(card: ChartCard, state: AnalysisUiState, month: Int): ChartOptions {
    val type = card.type
    val kind = type.categoryKind
    val pick = when {
        type.pick != null -> pickOptions(type, month, state).map { OptionItem(it.id, it.name, it.iconId, it.color) }
        type.hasParent -> treeOf(type, state).map { OptionItem(it.id, it.name, it.iconId, it.color) }
        else -> emptyList()
    }
    val pickTitle = when {
        type.pick == Pick.BUDGET -> stringResource(R.string.analysis_options_budget)
        type.pick != null -> stringResource(R.string.analysis_options_savings)
        kind != null -> stringResource(R.string.analysis_options_parent_category)
        else -> stringResource(R.string.analysis_options_parent_account)
    }
    val shown = if (type.hasToggles) {
        balanceGroups(treeOf(type, state), card.accountId, type.hasParent).map { (node, _) -> OptionItem(node.id, node.name, node.iconId, node.color) }
    } else {
        emptyList()
    }
    val pickedId = card.accountId?.takeIf { picked -> pick.any { it.id == picked } } ?: pick.firstOrNull()?.id
    return ChartOptions(pickTitle, pick, pickedId, shown, mode = type.hasMode && !AppMode.simple, metric = type.hasMetric)
}

private val ChartType.isCashFlow: Boolean get() = (base ?: this) == ChartType.TRADE_CASH_FLOW

/** What a [ChartType.hasParent]/[ChartType.hasToggles] chart picks from: categories of its kind, or accounts. */
private fun treeOf(type: ChartType, state: AnalysisUiState): List<AccountNode> = when (type.categoryKind) {
    CategoryKind.EXPENSE -> state.expenseTree
    CategoryKind.INCOME -> state.incomeTree
    else -> state.accountTree
}

/** Every chart this page offers, grouped, as icon cells — the same shape as the Trade screen's category sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddChartSheet(slot: LayoutSlot, onSelect: (ChartType) -> Unit, onDismiss: () -> Unit) {
    // The chart whose description a long press opened.
    var info by remember { mutableStateOf<ChartType?>(null) }
    val onInfo: (ChartType) -> Unit = { info = it }
    info?.let { ChartInfoDialog(it, chartName(it)) { info = null } }
    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(
            modifier = Modifier.padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            item(key = "title") {
                Column {
                    Text(stringResource(R.string.analysis_add_chart), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(R.string.analysis_add_chart_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            items(if (AppMode.simple) slot.groups.mapNotNull { it.simple() } else slot.groups, key = { it.title }) { group ->
                Column {
                    Text(stringResource(group.title), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(8.dp))
                    ChartCells(group.charts, short = false, onSelect, onInfo)
                    group.sub.forEach { sub ->
                        Text(
                            stringResource(sub.title),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                        ChartCells(sub.charts, short = true, onSelect, onInfo)
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartCells(charts: List<ChartType>, short: Boolean, onSelect: (ChartType) -> Unit, onInfo: (ChartType) -> Unit) {
    charts.chunked(6).forEach { row ->
        Row(modifier = Modifier.fillMaxWidth()) {
            row.forEach { type -> ChartCell(type, short, { onSelect(type) }, { onInfo(type) }, Modifier.weight(1f)) }
            repeat(6 - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

@Composable
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
private fun ChartCell(type: ChartType, short: Boolean, onClick: () -> Unit, onLongClick: () -> Unit, modifier: Modifier = Modifier) {
    val haptic = LocalHapticFeedback.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClickLabel = stringResource(R.string.analysis_info_open, chartName(type)),
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                },
            )
            .padding(vertical = 8.dp, horizontal = 2.dp),
    ) {
        Box(
            modifier = Modifier.size(40.dp).background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(type.icon),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(20.dp),
            )
            if (type in RecommendedCharts) {
                // The ring in the sheet's own color cuts the star out of the icon's circle.
                Icon(
                    painter = painterResource(R.drawable.ph_star_fill),
                    contentDescription = stringResource(R.string.analysis_recommended),
                    tint = BudgetWarningYellow,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 3.dp, y = 3.dp)
                        .size(18.dp)
                        .background(BottomSheetDefaults.ContainerColor, CircleShape)
                        .padding(2.dp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            if (short) shortChartName(type) else chartName(type),
            // Six cells a row leave ~55dp each: no extra tracking, and long words hyphenate instead of splitting anywhere.
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.sp, hyphens = Hyphens.Auto),
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * A sub-grouped chart's name under its sub-header (Accounts and Categories groups): which account
 * level or category kind on the first line, which of the three charts on the second.
 */
@Composable
private fun shortChartName(type: ChartType): String {
    val name = type.name.removePrefix("YEAR_").removePrefix("DAY_")
    val kind = when {
        name.startsWith("ACCOUNT_") -> R.string.analysis_short_account
        name.startsWith("SUBACCOUNT_") -> R.string.analysis_short_subaccount
        name.startsWith("EXPENSE_") -> R.string.analysis_short_expense
        else -> R.string.analysis_short_income
    }
    val chart = when {
        type.isAverage && type.count -> R.string.analysis_short_count_avg_share
        type.isAverage -> R.string.analysis_short_avg_share
        type.count && name.endsWith("_DAILY") -> R.string.analysis_short_count_daily
        type.count && name.endsWith("_HOURLY") -> R.string.analysis_short_count_hourly
        type.count && name.endsWith("_MONTHLY") -> R.string.analysis_short_count_monthly
        type.count -> R.string.analysis_short_count_share
        name.endsWith("_DAILY") -> R.string.analysis_short_daily
        name.endsWith("_HOURLY") -> R.string.analysis_short_hourly
        name.endsWith("_MONTHLY") -> R.string.analysis_short_monthly
        name.endsWith("_SHARE") -> R.string.analysis_short_share
        name.endsWith("_YEARS") -> R.string.analysis_short_years
        else -> R.string.analysis_short_months
    }
    return stringResource(kind) + "\n" + stringResource(chart)
}

/** The "+" sheet's name for a chart: never names a kind, since the card's own chip picks that. */
@Composable
fun chartName(type: ChartType): String = if (type.insight != null) insightChartName(type) else stringResource(
    when (type) {
        ChartType.SUMMARY -> R.string.analysis_summary_title
        ChartType.OVERVIEW_RUNNING -> R.string.analysis_overview_running_title
        ChartType.OVERVIEW_RATE -> R.string.analysis_overview_rate_title
        ChartType.OVERVIEW_SHARE -> R.string.analysis_overview_share_title
        ChartType.YEAR_OVERVIEW_RUNNING -> R.string.analysis_year_overview_running_title
        ChartType.YEAR_OVERVIEW_RATE -> R.string.analysis_year_overview_rate_title
        ChartType.YEAR_OVERVIEW_SHARE -> R.string.analysis_year_overview_share_title
        ChartType.ACCOUNT_DAILY -> R.string.analysis_account_daily_title
        ChartType.SUBACCOUNT_DAILY -> R.string.analysis_subaccount_daily_title
        ChartType.ACCOUNT_SHARE -> R.string.analysis_account_share_title
        ChartType.SUBACCOUNT_SHARE -> R.string.analysis_subaccount_share_title
        ChartType.ACCOUNT_MONTHS -> R.string.analysis_account_months_title
        ChartType.SUBACCOUNT_MONTHS -> R.string.analysis_subaccount_months_title
        ChartType.EXPENSE_CATEGORY_DAILY -> R.string.analysis_expense_category_daily_title
        ChartType.EXPENSE_SUBCATEGORY_DAILY -> R.string.analysis_expense_subcategory_daily_title
        ChartType.EXPENSE_CATEGORY_SHARE -> R.string.analysis_expense_category_share_title
        ChartType.EXPENSE_SUBCATEGORY_SHARE -> R.string.analysis_expense_subcategory_share_title
        ChartType.EXPENSE_CATEGORY_MONTHS -> R.string.analysis_expense_category_months_title
        ChartType.EXPENSE_SUBCATEGORY_MONTHS -> R.string.analysis_expense_subcategory_months_title
        ChartType.INCOME_CATEGORY_DAILY -> R.string.analysis_income_category_daily_title
        ChartType.INCOME_SUBCATEGORY_DAILY -> R.string.analysis_income_subcategory_daily_title
        ChartType.INCOME_CATEGORY_SHARE -> R.string.analysis_income_category_share_title
        ChartType.INCOME_SUBCATEGORY_SHARE -> R.string.analysis_income_subcategory_share_title
        ChartType.INCOME_CATEGORY_MONTHS -> R.string.analysis_income_category_months_title
        ChartType.INCOME_SUBCATEGORY_MONTHS -> R.string.analysis_income_subcategory_months_title
        ChartType.EXPENSE_CATEGORY_COUNT_DAILY -> R.string.analysis_expense_category_count_daily_title
        ChartType.EXPENSE_SUBCATEGORY_COUNT_DAILY -> R.string.analysis_expense_subcategory_count_daily_title
        ChartType.EXPENSE_CATEGORY_COUNT_SHARE -> R.string.analysis_expense_category_count_share_title
        ChartType.EXPENSE_SUBCATEGORY_COUNT_SHARE -> R.string.analysis_expense_subcategory_count_share_title
        ChartType.INCOME_CATEGORY_COUNT_DAILY -> R.string.analysis_income_category_count_daily_title
        ChartType.INCOME_SUBCATEGORY_COUNT_DAILY -> R.string.analysis_income_subcategory_count_daily_title
        ChartType.INCOME_CATEGORY_COUNT_SHARE -> R.string.analysis_income_category_count_share_title
        ChartType.INCOME_SUBCATEGORY_COUNT_SHARE -> R.string.analysis_income_subcategory_count_share_title
        ChartType.YEAR_EXPENSE_CATEGORY_COUNT_MONTHLY -> R.string.analysis_year_expense_category_count_monthly_title
        ChartType.YEAR_EXPENSE_SUBCATEGORY_COUNT_MONTHLY -> R.string.analysis_year_expense_subcategory_count_monthly_title
        ChartType.YEAR_EXPENSE_CATEGORY_AVG_SHARE -> R.string.analysis_year_expense_category_avg_share_title
        ChartType.YEAR_EXPENSE_SUBCATEGORY_AVG_SHARE -> R.string.analysis_year_expense_subcategory_avg_share_title
        ChartType.YEAR_INCOME_CATEGORY_AVG_SHARE -> R.string.analysis_year_income_category_avg_share_title
        ChartType.YEAR_INCOME_SUBCATEGORY_AVG_SHARE -> R.string.analysis_year_income_subcategory_avg_share_title
        ChartType.YEAR_EXPENSE_CATEGORY_COUNT_AVG_SHARE -> R.string.analysis_year_expense_category_count_avg_share_title
        ChartType.YEAR_EXPENSE_SUBCATEGORY_COUNT_AVG_SHARE -> R.string.analysis_year_expense_subcategory_count_avg_share_title
        ChartType.YEAR_INCOME_CATEGORY_COUNT_AVG_SHARE -> R.string.analysis_year_income_category_count_avg_share_title
        ChartType.YEAR_INCOME_SUBCATEGORY_COUNT_AVG_SHARE -> R.string.analysis_year_income_subcategory_count_avg_share_title
        ChartType.YEAR_EXPENSE_CATEGORY_COUNT_SHARE -> R.string.analysis_year_expense_category_count_share_title
        ChartType.YEAR_EXPENSE_SUBCATEGORY_COUNT_SHARE -> R.string.analysis_year_expense_subcategory_count_share_title
        ChartType.YEAR_INCOME_CATEGORY_COUNT_MONTHLY -> R.string.analysis_year_income_category_count_monthly_title
        ChartType.YEAR_INCOME_SUBCATEGORY_COUNT_MONTHLY -> R.string.analysis_year_income_subcategory_count_monthly_title
        ChartType.YEAR_INCOME_CATEGORY_COUNT_SHARE -> R.string.analysis_year_income_category_count_share_title
        ChartType.YEAR_INCOME_SUBCATEGORY_COUNT_SHARE -> R.string.analysis_year_income_subcategory_count_share_title
        ChartType.YEAR_SUMMARY -> R.string.analysis_year_summary_title
        ChartType.YEAR_ACCOUNT_MONTHLY -> R.string.analysis_year_account_monthly_title
        ChartType.YEAR_SUBACCOUNT_MONTHLY -> R.string.analysis_year_subaccount_monthly_title
        ChartType.YEAR_ACCOUNT_SHARE -> R.string.analysis_year_account_share_title
        ChartType.YEAR_SUBACCOUNT_SHARE -> R.string.analysis_year_subaccount_share_title
        ChartType.YEAR_ACCOUNT_YEARS -> R.string.analysis_year_account_years_title
        ChartType.YEAR_SUBACCOUNT_YEARS -> R.string.analysis_year_subaccount_years_title
        ChartType.YEAR_EXPENSE_CATEGORY_MONTHLY -> R.string.analysis_year_expense_category_monthly_title
        ChartType.YEAR_EXPENSE_SUBCATEGORY_MONTHLY -> R.string.analysis_year_expense_subcategory_monthly_title
        ChartType.YEAR_EXPENSE_CATEGORY_SHARE -> R.string.analysis_year_expense_category_share_title
        ChartType.YEAR_EXPENSE_SUBCATEGORY_SHARE -> R.string.analysis_year_expense_subcategory_share_title
        ChartType.YEAR_EXPENSE_CATEGORY_YEARS -> R.string.analysis_year_expense_category_years_title
        ChartType.YEAR_EXPENSE_SUBCATEGORY_YEARS -> R.string.analysis_year_expense_subcategory_years_title
        ChartType.YEAR_INCOME_CATEGORY_MONTHLY -> R.string.analysis_year_income_category_monthly_title
        ChartType.YEAR_INCOME_SUBCATEGORY_MONTHLY -> R.string.analysis_year_income_subcategory_monthly_title
        ChartType.YEAR_INCOME_CATEGORY_SHARE -> R.string.analysis_year_income_category_share_title
        ChartType.YEAR_INCOME_SUBCATEGORY_SHARE -> R.string.analysis_year_income_subcategory_share_title
        ChartType.YEAR_INCOME_CATEGORY_YEARS -> R.string.analysis_year_income_category_years_title
        ChartType.YEAR_INCOME_SUBCATEGORY_YEARS -> R.string.analysis_year_income_subcategory_years_title
        ChartType.DAY_SUMMARY -> R.string.analysis_day_summary_title
        ChartType.DAY_OVERVIEW_RUNNING -> R.string.analysis_day_overview_running_title
        ChartType.DAY_EXPENSE_CATEGORY_SHARE -> R.string.analysis_day_expense_category_share_title
        ChartType.DAY_EXPENSE_SUBCATEGORY_SHARE -> R.string.analysis_day_expense_subcategory_share_title
        ChartType.DAY_INCOME_CATEGORY_SHARE -> R.string.analysis_day_income_category_share_title
        ChartType.DAY_INCOME_SUBCATEGORY_SHARE -> R.string.analysis_day_income_subcategory_share_title
        ChartType.DAY_EXPENSE_CATEGORY_COUNT_SHARE -> R.string.analysis_day_expense_category_count_share_title
        ChartType.DAY_EXPENSE_SUBCATEGORY_COUNT_SHARE -> R.string.analysis_day_expense_subcategory_count_share_title
        ChartType.DAY_INCOME_CATEGORY_COUNT_SHARE -> R.string.analysis_day_income_category_count_share_title
        ChartType.DAY_INCOME_SUBCATEGORY_COUNT_SHARE -> R.string.analysis_day_income_subcategory_count_share_title
        ChartType.DAY_EXPENSE_CATEGORY_HOURLY -> R.string.analysis_day_expense_category_hourly_title
        ChartType.DAY_EXPENSE_SUBCATEGORY_HOURLY -> R.string.analysis_day_expense_subcategory_hourly_title
        ChartType.DAY_INCOME_CATEGORY_HOURLY -> R.string.analysis_day_income_category_hourly_title
        ChartType.DAY_INCOME_SUBCATEGORY_HOURLY -> R.string.analysis_day_income_subcategory_hourly_title
        ChartType.DAY_EXPENSE_CATEGORY_COUNT_HOURLY -> R.string.analysis_day_expense_category_count_hourly_title
        ChartType.DAY_EXPENSE_SUBCATEGORY_COUNT_HOURLY -> R.string.analysis_day_expense_subcategory_count_hourly_title
        ChartType.DAY_INCOME_CATEGORY_COUNT_HOURLY -> R.string.analysis_day_income_category_count_hourly_title
        ChartType.DAY_INCOME_SUBCATEGORY_COUNT_HOURLY -> R.string.analysis_day_income_subcategory_count_hourly_title
        else -> 0
    },
)

// ----------------------------------------------------------------- month page

@Composable
private fun MonthPage(
    page: AnalysisPage.Month,
    listState: LazyListState,
    state: AnalysisUiState,
    viewModel: AnalysisViewModel,
    onDeleted: (LayoutSlot, Int, ChartCard) -> Unit,
    actions: InsightActions,
) {
    val month = page.monthKey
    val summary = state.monthSummary[month] ?: Stage.Loading
    val animate = rememberIntroAnimation(page, summary, viewModel)

    LoadTradesAfterFirstFrame(page, viewModel)

    val cards = state.layouts[LayoutSlot.MONTH] ?: return
    ChartList(month, LayoutSlot.MONTH, cards, state, listState, viewModel, onDeleted) { card, height ->
        when (card.type) {
            ChartType.SUMMARY -> StageSection(summary, stringResource(R.string.analysis_summary_title), height) {
                SummarySection(it, state.monthTransfers[month]?.dataOrNull)
            }
            ChartType.OVERVIEW_SHARE -> StageSection(summary, chartName(card.type), height) {
                OverviewShareSection(chartName(card.type), it, remember(month, card.id) { AnalysisSelection() }, animate)
            }
            ChartType.OVERVIEW_RUNNING, ChartType.OVERVIEW_RATE -> {
                val title = chartName(card.type)
                StageSection((state.monthCategories[month] ?: Stage.Loading).map { it.running }, title, height) {
                    if (card.type == ChartType.OVERVIEW_RATE) OverviewRateSection(title, it, animate) else OverviewRunningSection(title, it, animate)
                }
            }
            in MonthBalanceCharts ->
                BalanceCard(card, height, state.monthBalances[month] ?: Stage.Loading, state.accountTree, month, animate)
            in MonthCategoryGroupCharts, in MonthCategoryCountCharts ->
                CategoryCard(card, height, state.monthCategories[month] ?: Stage.Loading, treeOf(card.type, state), month, animate)
            // Every chart a list can hold is one of the above; decodeLayout drops the rest.
            else -> if (card.type.insight != null) InsightCard(card, height, state, month, animate, actions)
        }
    }
}

/**
 * An Accounts-group chart: each parent account (its subaccounts added up), or one parent's
 * subaccounts, without the ones the card switched off.
 */
@Composable
private fun BalanceCard(card: ChartCard, height: Dp, accounts: Stage<BalancesUi>, tree: List<AccountNode>, month: Int, animate: Boolean) {
    val sub = card.type.hasParent
    val title = chartName(card.type)
    val groups = remember(tree, card.accountId, sub, card.hidden) {
        balanceGroups(tree, card.accountId, sub).filter { it.first.id !in card.hidden }
    }
    StageSection(accounts, title, height) { data ->
        when (card.type) {
            ChartType.ACCOUNT_DAILY, ChartType.SUBACCOUNT_DAILY -> {
                val lines = remember(data.daily, groups) {
                    val length = data.daily.lines.maxOfOrNull { it.start + it.values.size } ?: 0
                    if (length == 0) emptyList() else sumLines(data.daily.lines, groups, length)
                }
                BalanceDaysSection(title, lines, data.daily.daysInMonth, animate)
            }
            ChartType.ACCOUNT_SHARE, ChartType.SUBACCOUNT_SHARE -> {
                val selection = remember(month, card.id) { AnalysisSelection() }
                val rows = remember(data.balance, groups) {
                    buildShare(sumLines(data.balance.lines, groups, data.balance.months.size), groups.associate { it.first.id to it.first })
                }
                BalanceShareSection(title, rows, selection, animate, emptyNote = stringResource(R.string.analysis_no_positive_balance))
            }
            else -> {
                val months = data.balance.months.takeLast(BALANCE_MONTH_COUNT)
                val lines = remember(data.balance, groups) {
                    sumLines(data.balance.lines, groups, data.balance.months.size).map { it.copy(values = it.values.takeLast(BALANCE_MONTH_COUNT)) }
                }
                BalanceMonthsSection(title, lines, months, animate)
            }
        }
    }
}

/**
 * A Categories-group chart: each parent category of the card's kind (its subcategories added up),
 * or one parent's subcategories, without the ones switched off or without money in the window.
 */
@Composable
private fun CategoryCard(card: ChartCard, height: Dp, data: Stage<CategoryChartsUi>, tree: List<AccountNode>, month: Int, animate: Boolean) {
    val title = chartName(card.type)
    val kind = card.type.categoryKind ?: CategoryKind.EXPENSE
    val groups = remember(tree, card.accountId, card.type, card.hidden) {
        balanceGroups(tree, card.accountId, card.type.hasParent).filter { it.first.id !in card.hidden }
    }
    val counts = card.type.count
    StageSection(data, title, height) { charts ->
        val name = card.type.name
        when {
            name.endsWith("_DAILY") -> {
                val daily = if (counts) charts.dailyCount else charts.daily
                val lines = remember(daily, groups) {
                    val length = daily.maxOfOrNull { it.start + it.values.size } ?: 0
                    if (length == 0) emptyList() else sumLines(daily, groups, length).filter { line -> line.values.any { it != 0L } }
                }
                BalanceDaysSection(title, lines, charts.daysInMonth, animate, counts = counts)
            }
            name.endsWith("_SHARE") -> {
                val selection = remember(month, card.id) { AnalysisSelection() }
                val monthly = if (counts) charts.monthlyCount else charts.monthly
                val rows = remember(monthly, charts.months, groups) {
                    // This month and the one before; a category at 0 in both has nothing to show.
                    val lines = sumLines(monthly, groups, charts.months.size).map { it.copy(values = it.values.takeLast(2)) }
                    buildShare(lines.filter { line -> line.values.any { it != 0L } }, groups.associate { it.first.id to it.first })
                }
                BalanceShareSection(title, rows, selection, animate, kind, counts = counts)
            }
            else -> {
                val lines = remember(charts, groups) {
                    sumLines(charts.monthly, groups, charts.months.size).filter { line -> line.values.any { it != 0L } }
                }
                BalanceMonthsSection(title, lines, charts.months, animate)
            }
        }
    }
}

// ------------------------------------------------------------------ year page

/**
 * The year's own chart list. Its cards are the month cards drawn from the year's data: Accounts
 * and Categories from [YearUi], Trades, Savings and Budgets from the insight maps under the year's
 * page key.
 */
@Composable
private fun YearPage(
    page: AnalysisPage.Year,
    listState: LazyListState,
    state: AnalysisUiState,
    viewModel: AnalysisViewModel,
    onDeleted: (LayoutSlot, Int, ChartCard) -> Unit,
    actions: InsightActions,
) {
    val data = state.years[page.year] ?: Stage.Loading
    val animate = rememberIntroAnimation(page, data, viewModel)

    LoadTradesAfterFirstFrame(page, viewModel)

    val cards = state.layouts[LayoutSlot.YEAR] ?: return
    ChartList(page.key, LayoutSlot.YEAR, cards, state, listState, viewModel, onDeleted) { card, height ->
        val base = card.type.base ?: card.type
        when {
            base == ChartType.SUMMARY -> StageSection(data.map { it.summary }, chartName(card.type), height) {
                SummarySection(it, data.dataOrNull?.transfers, yearly = true)
            }
            base == ChartType.OVERVIEW_SHARE -> StageSection(data.map { it.summary }, chartName(card.type), height) {
                OverviewShareSection(chartName(card.type), it, remember(page.key, card.id) { AnalysisSelection() }, animate)
            }
            base == ChartType.OVERVIEW_RUNNING || base == ChartType.OVERVIEW_RATE -> {
                val title = chartName(card.type)
                val months = stringArrayResource(R.array.month_abbrev).let { names -> remember(*names) { names.toList() } }
                StageSection(data.map { it.running }, title, height) {
                    if (base == ChartType.OVERVIEW_RATE) OverviewRateSection(title, it, animate, months) else OverviewRunningSection(title, it, animate, months)
                }
            }
            base in MonthBalanceCharts -> YearLinesCard(card, height, data.map { it.balances }, state.accountTree, page.key, animate)
            base in MonthCategoryGroupCharts -> YearLinesCard(card, height, data.map { it.categories }, treeOf(card.type, state), page.key, animate)
            base in MonthCategoryCountCharts -> YearLinesCard(card, height, data.map { it.categoryCounts }, treeOf(card.type, state), page.key, animate)
            card.type.insight != null -> InsightCard(card, height, state, page.key, animate, actions)
        }
    }
}

/** The inner data of a loaded stage, or [Stage.Empty] where it is null. */
private inline fun <T, R> Stage<T>.map(inner: (T) -> R?): Stage<R> = when (this) {
    is Stage.Loading -> Stage.Loading
    is Stage.Empty -> Stage.Empty
    is Stage.Ready -> inner(data)?.let { Stage.Ready(it) } ?: Stage.Empty
}

/**
 * A year Accounts or Categories chart, drawn by its month chart's section: a line per month of
 * the year, the year's pie, or a bar per year. Categories without money in the window are left out.
 */
@Composable
private fun YearLinesCard(
    card: ChartCard,
    height: Dp,
    data: Stage<YearLinesUi>,
    tree: List<AccountNode>,
    key: Int,
    animate: Boolean,
    hourLabels: List<String> = emptyList(),
) {
    val title = chartName(card.type)
    val category = card.type.categoryKind != null
    val groups = remember(tree, card.accountId, card.type, card.hidden) {
        balanceGroups(tree, card.accountId, card.type.hasParent).filter { it.first.id !in card.hidden }
    }
    fun List<BalanceLine>.kept() = if (category) filter { line -> line.values.any { it != 0L } } else this
    val months = stringArrayResource(R.array.month_abbrev).let { names -> remember(*names) { names.toList() } }
    StageSection(data, title, height) { year ->
        val name = card.type.name
        when {
            name.endsWith("_MONTHLY") -> {
                val lines = remember(year, groups) {
                    if (year.months.isEmpty()) emptyList() else sumLines(year.monthly, groups, year.months.size).kept()
                }
                BalanceDaysSection(title, lines, MONTHS_IN_YEAR, animate, xLabels = months, counts = card.type.count)
            }
            // A day page's lines: one point per hour so far (see buildDay).
            name.endsWith("_HOURLY") -> {
                val lines = remember(year, groups) {
                    if (year.months.isEmpty()) emptyList() else sumLines(year.monthly, groups, year.months.size).kept()
                }
                BalanceDaysSection(title, lines, HOURS_PER_DAY, animate, xLabels = hourLabels, counts = card.type.count)
            }
            card.type.isAverage -> {
                val selection = remember(key, card.id) { AnalysisSelection() }
                val rows = remember(year, groups, tree) {
                    val average = year.average
                    if (average == null) {
                        emptyList()
                    } else {
                        // Every category of the kind, so a month counts for all of its charts alike.
                        val ids = tree.flatMapTo(HashSet()) { node -> listOf(node.id) + node.children.map { it.id } }
                        val lines = averageLines(average, sumLines(average.lines, groups, 3), ids, tenths = card.type.count)
                        buildShare(lines.kept(), groups.associate { it.first.id to it.first })
                    }
                }
                BalanceShareSection(
                    title, rows, selection, animate, card.type.categoryKind ?: CategoryKind.INCOME,
                    counts = card.type.count, tenths = card.type.count,
                )
            }
            name.endsWith("_SHARE") -> {
                val selection = remember(key, card.id) { AnalysisSelection() }
                val rows = remember(year, groups) {
                    buildShare(sumLines(year.share, groups, 2).kept(), groups.associate { it.first.id to it.first })
                }
                BalanceShareSection(
                    title, rows, selection, animate, card.type.categoryKind ?: CategoryKind.INCOME, counts = card.type.count,
                    emptyNote = stringResource(if (category) R.string.analysis_no_data else R.string.analysis_no_positive_balance),
                )
            }
            else -> {
                val lines = remember(year, groups) { sumLines(year.yearly, groups, year.years.size).kept() }
                BalanceMonthsSection(title, lines, emptyList(), animate, barLabels = year.years.map { it.toString() })
            }
        }
    }
}

private const val MONTHS_IN_YEAR = 12

// ------------------------------------------------------------------- day page

/**
 * The day's own chart list: its summary, hours and category pies from [DayUi], drawn by the month
 * and year cards, and its Trades charts from the insight maps under the day's `yyyyMMdd` key.
 */
@Composable
private fun DayPage(
    page: AnalysisPage.Day,
    listState: LazyListState,
    state: AnalysisUiState,
    viewModel: AnalysisViewModel,
    onDeleted: (LayoutSlot, Int, ChartCard) -> Unit,
    actions: InsightActions,
) {
    val data = state.days[page.dayKey] ?: Stage.Loading
    val animate = rememberIntroAnimation(page, data, viewModel)

    LoadTradesAfterFirstFrame(page, viewModel)

    val cards = state.layouts[LayoutSlot.DAY] ?: return
    val hours = remember(DateTimePrefs.amPm) { (0 until HOURS_PER_DAY).map(::formatHour) }
    ChartList(page.key, LayoutSlot.DAY, cards, state, listState, viewModel, onDeleted) { card, height ->
        val base = card.type.base ?: card.type
        when {
            base == ChartType.SUMMARY -> StageSection(data.map { it.summary }, chartName(card.type), height) {
                SummarySection(it, data.dataOrNull?.transfers, daily = true)
            }
            base == ChartType.OVERVIEW_RUNNING -> {
                val title = chartName(card.type)
                StageSection(data.map { it.running }, title, height) { OverviewRunningSection(title, it, animate, hours) }
            }
            base in MonthCategoryGroupCharts -> YearLinesCard(card, height, data.map { it.categories }, treeOf(card.type, state), page.key, animate, hours)
            base in MonthCategoryCountCharts -> YearLinesCard(card, height, data.map { it.categoryCounts }, treeOf(card.type, state), page.key, animate, hours)
            card.type.insight != null -> InsightCard(card, height, state, page.key, animate, actions)
        }
    }
}

// ---------------------------------------------------------------------- shared

/** The raw-trade query starts only after this page has put a frame on screen. */
@Composable
private fun LoadTradesAfterFirstFrame(page: AnalysisPage, viewModel: AnalysisViewModel) {
    LaunchedEffect(page) {
        withFrameNanos { }
        viewModel.loadTrades(page)
        viewModel.loadInsights(page)
    }
}

/** Charts animate once per page; coming back to a cached page draws them finished. */
@Composable
private fun rememberIntroAnimation(page: AnalysisPage, stats: Stage<*>, viewModel: AnalysisViewModel): Boolean {
    var animate by remember(page) { mutableStateOf(false) }
    val ready = stats !is Stage.Loading
    LaunchedEffect(page, ready) {
        if (ready) animate = viewModel.consumeIntroAnimation(page)
    }
    return animate
}
