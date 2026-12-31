package io.github.ngth1010v.outgo.ui.nav

import io.github.ngth1010v.outgo.ui.balance.AccountEditScreen
import io.github.ngth1010v.outgo.ui.category.CategoryEditScreen
import androidx.activity.compose.BackHandler
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import io.github.ngth1010v.outgo.ui.LocalAppContainer
import kotlinx.coroutines.flow.combine
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalContext
import androidx.activity.ComponentActivity
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.ngth1010v.outgo.ui.analysis.AnalysisScreen
import io.github.ngth1010v.outgo.ui.balance.BalanceScreen
import io.github.ngth1010v.outgo.ui.category.CategoryScreen
import io.github.ngth1010v.outgo.ui.component.LeaveGuard
import io.github.ngth1010v.outgo.ui.draft.DraftListScreen
import io.github.ngth1010v.outgo.ui.component.LocalLeaveGuard
import io.github.ngth1010v.outgo.ui.component.LocalSwipeParent
import io.github.ngth1010v.outgo.ui.component.rememberSwipeLevel
import io.github.ngth1010v.outgo.ui.component.swipeShift
import io.github.ngth1010v.outgo.ui.component.swipeStep
import io.github.ngth1010v.outgo.ui.guide.Guide
import io.github.ngth1010v.outgo.ui.guide.GuideDialog
import io.github.ngth1010v.outgo.ui.guide.GuideScreen
import io.github.ngth1010v.outgo.ui.history.HistoryScreen
import io.github.ngth1010v.outgo.ui.history.HistoryTabScreen
import io.github.ngth1010v.outgo.ui.home.HomeScreen
import io.github.ngth1010v.outgo.ui.setting.SettingScreen
import io.github.ngth1010v.outgo.ui.component.LocalOverlayHost
import io.github.ngth1010v.outgo.ui.component.OverlayHost
import io.github.ngth1010v.outgo.ui.component.OverlayHostContent
import io.github.ngth1010v.outgo.ui.trade.TradeScreen
import io.github.ngth1010v.outgo.ui.mode.ModeDialog
import io.github.ngth1010v.outgo.util.AppMode
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Wait after launch before composing the not-yet-visited tabs, so cold start stays untouched. */
private const val PREWARM_DELAY_MS = 800L

/** The bottom bar's indicator moving to a tapped tab. */
private const val TAB_SLIDE_MS = 250

@Composable
fun OutgoRoot(openSetting: Boolean = false) {
    val navController = rememberNavController()
    // Relaunched after a backup restore: land back on Setting (Back still returns to Trade).
    var tab by rememberSaveable { mutableStateOf(if (openSetting) Routes.SETTING else Routes.TRADE) }
    // Tabs stay composed once visited, so a tap only changes which one is placed: no screen is
    // rebuilt on switch. The cost is memory and the hidden tabs' Flows staying live.
    val composedTabs = remember { mutableStateListOf(tab) }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val onTabs = backStackEntry?.destination?.route.let { it == null || it == Routes.TABS }
    val focusManager = LocalFocusManager.current
    // An editor pushed on top with unsaved changes (or History's selection) asks before a tab takes the user away from it.
    val leaveGuard = remember { LeaveGuard() }
    // How far the bottom bar's indicator still is from the current tab, in tabs, after a tap.
    val tabSlide = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    /** [then] runs once the tab is switched (not if the user stays on an unsaved editor). */
    fun selectTab(route: String, then: () -> Unit = {}) {
        // Read now, not as composed: the bottom bar can hold on to an older copy of this function,
        // and a stale "on the tabs" would change the tab under a pushed screen without closing it.
        val pushed = navController.currentBackStackEntry?.destination?.route.let { it != null && it != Routes.TABS }
        fun go() {
            focusManager.clearFocus() // a focused field in a hidden tab would keep the keyboard up
            if (route !in composedTabs) composedTabs += route
            val from = bottomItems.indexOfFirst { it.route == tab }
            val to = bottomItems.indexOfFirst { it.route == route }
            // Undispatched: set before the frame that shows the new tab.
            if (from >= 0) scope.launch(start = CoroutineStart.UNDISPATCHED) {
                tabSlide.snapTo(tabSlide.value + from - to)
                tabSlide.animateTo(0f, tween(TAB_SLIDE_MS))
            }
            tab = route
            if (pushed) navController.popBackStack(Routes.TABS, inclusive = false)
            then()
        }
        if (!pushed && route == tab) return
        // Asks first while a pushed editor has unsaved changes, or History has trades selected to delete.
        leaveGuard.leave(::go)
    }

    // A day (`yyyyMMdd`) History asked Analysis to open; Analysis clears it once shown.
    var analysisDay by remember { mutableStateOf<Int?>(null) }

    BackHandler(enabled = onTabs && tab != Routes.TRADE) { selectTab(Routes.TRADE) }

    val tabIndex = bottomItems.indexOfFirst { it.route == tab }
    // Wraps around: Home's left neighbor is Setting and the reverse.
    fun tabAt(page: Int) = bottomItems[(tabIndex + page).mod(bottomItems.size)].route
    // Shared by all tabs and relative to the current one, whichever tab's box gets the touch.
    val tabSwipe = rememberSwipeLevel { next, _ ->
        tabAt(if (next) 1 else -1).let { route ->
            {
                selectTab(route)
                // The swipe itself carries the indicator over. (Not switched yet when the leave guard asks first.)
                if (tab == route) scope.launch(start = CoroutineStart.UNDISPATCHED) { tabSlide.snapTo(0f) }
            }
        }
    }
    val moving = tabSwipe.moving
    // A swipe before the prewarm below reached a neighbor composes it now.
    LaunchedEffect(moving) {
        if (moving) listOf(tabAt(-1), tabAt(1)).forEach { if (it !in composedTabs) composedTabs += it }
    }

    // Also when expert mode brings the Accounts tab back; simple mode drops it.
    LaunchedEffect(AppMode.simple) {
        if (AppMode.simple) {
            composedTabs -= Routes.BALANCE
            if (tab == Routes.BALANCE) selectTab(Routes.TRADE)
        }
        delay(PREWARM_DELAY_MS)
        // One tab at a time so no single frame composes several screens.
        for (item in bottomItems) {
            if (item.route !in composedTabs) {
                composedTabs += item.route
                delay(100)
            }
        }
    }

    val accounts = LocalAppContainer.current.accountRepository
    // The guide popup on screen, if any: the tour on a fresh install, or one picked on GuideScreen.
    var guide by rememberSaveable { mutableStateOf<Guide?>(null) }
    val settings = LocalAppContainer.current.settingRepository
    val modes = LocalAppContainer.current.appModeRepository
    // A negative subaccount marks the Accounts tab; not the system account, which only ever gets expenses.
    val negativeBalance by remember {
        combine(accounts.observeActive(), modes.observeSystemAccountId()) { all, system ->
            all.any { !it.isParent && it.balance < 0 && it.id != system }
        }
    }.collectAsState(initial = false)
    // A new install picks its mode first; the tour, which follows the mode, opens after that.
    var pickMode by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(pickMode) {
        withFrameNanos { } // the first frame never waits for the database
        if (pickMode) return@LaunchedEffect
        if (modes.isPickPending()) pickMode = true else if (settings.takeTourPending()) guide = Guide.TOUR
    }

    // A page over the whole app, bottom bar included (a chart shown full screen).
    val overlay = remember { OverlayHost() }
    CompositionLocalProvider(LocalOverlayHost provides overlay) {
    // Blurred behind a guide. Does nothing below Android 12, where the popup only dims the app.
    Box(if (guide != null || pickMode) Modifier.blur(12.dp) else Modifier) {
    Scaffold(
        bottomBar = {
            OutgoBottomBar(
                selectedRoute = if (onTabs) tab else null,
                position = { tabIndex + tabSwipe.pages + tabSlide.value },
                onSelect = { selectTab(it) },
                warnedRoutes = if (negativeBalance) setOf(Routes.BALANCE) else emptySet(),
            )
        },
    ) { padding ->
        CompositionLocalProvider(LocalLeaveGuard provides leaveGuard) {
        Box(Modifier.padding(padding).consumeWindowInsets(padding)) {
            composedTabs.filter { it != Routes.BALANCE || !AppMode.simple }.forEach { route ->
                key(route) {
                    val shown = onTabs && route == tab
                    // Neighbors are placed beside the current tab while it is dragged or settling.
                    val page = when (route) {
                        tab -> 0
                        tabAt(-1) -> -1
                        tabAt(1) -> 1
                        else -> null
                    }?.takeIf { it == 0 || moving }
                    Box(
                        Modifier.fillMaxSize().placedIf(onTabs && page != null).swipeStep(tabSwipe)
                            .swipeShift(tabSwipe, page ?: 0),
                    ) {
                        CompositionLocalProvider(LocalSwipeParent provides tabSwipe) { TabContent(
                            route, shown, navController,
                            analysisDay = analysisDay,
                            onAnalysisDayShown = { analysisDay = null },
                            onOpenDayAnalysis = { day -> selectTab(Routes.ANALYSIS) { analysisDay = day } },
                            onCompareModes = { guide = Guide.MODES },
                        )
                    }
                    }
                }
            }

            // Only the screens pushed on top of the tabs; the empty start destination lets the
            // tabs underneath show through.
            NavHost(
                navController = navController,
                startDestination = Routes.TABS,
                enterTransition = { EnterTransition.None },
                exitTransition = { ExitTransition.None },
                popEnterTransition = { EnterTransition.None },
                popExitTransition = { ExitTransition.None },
            ) {
                composable(Routes.TABS) {}

                composable(
                    route = Routes.HISTORY_PATTERN,
                    arguments = listOf(
                        navArgument("type") { type = NavType.StringType },
                        navArgument("day") { type = NavType.LongType; defaultValue = 0L },
                    ),
                ) { entry ->
                    val type = HistoryType.fromArg(entry.arguments?.getString("type"))
                    HistoryScreen(
                        type = type,
                        dayStartMillis = entry.arguments?.getLong("day")?.takeIf { it > 0L },
                        onBack = { navController.popBackStack() },
                        onOpenTrade = { tradeId -> navController.navigate(Routes.tradeEdit(tradeId)) },
                    )
                }

                composable(
                    route = Routes.TRADE_EDIT_PATTERN,
                    arguments = listOf(navArgument("tradeId") { type = NavType.LongType }),
                ) { entry ->
                    val tradeId = entry.arguments?.getLong("tradeId") ?: return@composable
                    TradeScreen(editingTradeId = tradeId, onClose = { navController.popBackStack() })
                }

                composable(Routes.GUIDE) {
                    GuideScreen(
                        onBack = { navController.popBackStack(Routes.GUIDE, inclusive = true) },
                        onOpen = { guide = it },
                    )
                }

                composable(Routes.DRAFTS) {
                    DraftListScreen(
                        // Only while it is on the stack: it can close itself and be closed by Back at once.
                        onBack = { navController.popBackStack(Routes.DRAFTS, inclusive = true) },
                        onOpenDraft = { draftId -> navController.navigate(Routes.draftEdit(draftId)) },
                    )
                }

                composable(
                    route = Routes.DRAFT_EDIT_PATTERN,
                    arguments = listOf(navArgument("draftId") { type = NavType.LongType }),
                ) { entry ->
                    val draftId = entry.arguments?.getLong("draftId") ?: return@composable
                    TradeScreen(editingTradeId = null, editingDraftId = draftId, onClose = { navController.popBackStack() })
                }

                composable(
                    route = Routes.ACCOUNT_EDIT_PATTERN,
                    arguments = listOf(
                        navArgument("id") { type = NavType.LongType; defaultValue = 0L },
                        navArgument("parent") { type = NavType.LongType; defaultValue = 0L },
                        navArgument("savings") { type = NavType.BoolType; defaultValue = false },
                    ),
                ) { entry ->
                    AccountEditScreen(
                        accountId = entry.arguments?.getLong("id")?.takeIf { it > 0L },
                        parentId = entry.arguments?.getLong("parent")?.takeIf { it > 0L },
                        openSavings = entry.arguments?.getBoolean("savings") ?: false,
                        onClose = { navController.popBackStack() },
                    )
                }

                composable(
                    route = Routes.CATEGORY_EDIT_PATTERN,
                    arguments = listOf(
                        navArgument("id") { type = NavType.LongType; defaultValue = 0L },
                        navArgument("parent") { type = NavType.LongType; defaultValue = 0L },
                        navArgument("budget") { type = NavType.BoolType; defaultValue = false },
                    ),
                ) { entry ->
                    CategoryEditScreen(
                        categoryId = entry.arguments?.getLong("id")?.takeIf { it > 0L },
                        parentId = entry.arguments?.getLong("parent")?.takeIf { it > 0L },
                        openBudget = entry.arguments?.getBoolean("budget") ?: false,
                        onClose = { navController.popBackStack() },
                    )
                }
            }
        }
        }
    }
    OverlayHostContent(overlay)
    }
    }
    if (pickMode) {
        val activity = LocalContext.current as? ComponentActivity
        val scope = rememberCoroutineScope()
        ModeDialog(
            current = null,
            onPick = { simple ->
                scope.launch {
                    modes.setSimple(simple)
                    pickMode = false
                }
            },
            onCompare = { guide = Guide.MODES },
            onDismiss = { activity?.moveTaskToBack(true) },
        )
    }
    // After the mode picker, so it is on top of it when both come back (e.g. after a rotation).
    guide?.let { GuideDialog(it, onDismiss = { guide = null }) }
}

@Composable
private fun TabContent(
    route: String,
    shown: Boolean,
    navController: NavHostController,
    analysisDay: Int?,
    onAnalysisDayShown: () -> Unit,
    onOpenDayAnalysis: (Int) -> Unit,
    onCompareModes: () -> Unit,
) {
    when (route) {
        Routes.TRADE -> TradeScreen(
            editingTradeId = null,
            onClose = {},
            visible = shown,
            onOpenDrafts = { navController.navigate(Routes.DRAFTS) { launchSingleTop = true } },
        )
        Routes.HOME -> HomeScreen(
            onAddBudget = { id -> navController.navigate(Routes.categoryEdit(id, budget = true)) },
            onAddSaving = { id -> navController.navigate(Routes.accountEdit(id, savings = true)) },
        )
        Routes.BALANCE -> BalanceScreen(onOpenEditor = { id, parentId -> navController.navigate(Routes.accountEdit(id, parentId)) })
        Routes.CATEGORY -> CategoryScreen(
            onOpenEditor = { id, parentId -> navController.navigate(Routes.categoryEdit(id, parentId)) },
        )
        Routes.ANALYSIS -> AnalysisScreen(
            visible = shown,
            onOpenTrade = { tradeId -> navController.navigate(Routes.tradeEdit(tradeId)) },
            onOpenDay = { type, day -> navController.navigate(Routes.history(type, day)) },
            openDay = analysisDay,
            onDayOpened = onAnalysisDayShown,
        )
        Routes.HISTORY -> HistoryTabScreen(
            visible = shown,
            onOpenTrade = { tradeId -> navController.navigate(Routes.tradeEdit(tradeId)) },
            onOpenDay = onOpenDayAnalysis,
        )
        Routes.SETTING -> SettingScreen(onOpenGuide = { navController.navigate(Routes.GUIDE) { launchSingleTop = true } }, onCompareModes = onCompareModes)
    }
}

/**
 * Measures the content either way (so showing it needs no new layout pass) but places it only
 * when [shown]. Unplaced content is not drawn, gets no touches, and is not in the accessibility tree.
 */
internal fun Modifier.placedIf(shown: Boolean) = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    layout(placeable.width, placeable.height) { if (shown) placeable.place(0, 0) }
}
