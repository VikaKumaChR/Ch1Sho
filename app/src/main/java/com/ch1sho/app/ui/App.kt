package com.ch1sho.app.ui

import com.ch1sho.app.ui.theme.StageSchemesDark
import androidx.compose.ui.graphics.luminance
import androidx.core.view.WindowCompat
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.SideEffect
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.ch1sho.app.AppViewModel
import com.ch1sho.app.R
import com.ch1sho.app.data.AppData
import com.ch1sho.app.data.Records
import com.ch1sho.app.ui.screens.BrushScreen
import com.ch1sho.app.ui.screens.CalendarScreen
import com.ch1sho.app.ui.screens.CardsScreen
import com.ch1sho.app.ui.screens.HomeScreen
import com.ch1sho.app.ui.screens.MeScreen
import com.ch1sho.app.ui.screens.OobeScreen
import com.ch1sho.app.ui.screens.ReviewScreen
import com.ch1sho.app.ui.theme.Ch1ShoTheme
import com.ch1sho.app.ui.theme.LocalReducedMotion
import com.ch1sho.app.ui.theme.StageSchemes
import kotlinx.serialization.Serializable

// ---------- 導覽（單一 Activity＋Navigation Compose 的型別安全路由） ----------
@Serializable object HomeRoute
@Serializable object CalendarRoute
@Serializable object MeRoute
@Serializable object CardsRoute
@Serializable object ReviewRoute

/**
 * from：home／oobe（開場裡、或首頁「第一次刷牙」）／reminder（點刷牙提醒的通知：倒數 3 秒自動開始）；
 * stage＝bedtime：要提前睡的人從睡前那張卡（或睡前的提醒）進來；again：刷完又吃了，再刷一次
 */
@Serializable data class BrushRoute(val from: String = "home", val stage: String = "", val again: Boolean = false)

/** adjust：從「我的 → 调整牙齿卫生状况」進來，只改小測答案；node：直接到哪一步（計時頁回到開場問提醒＝N9；資料還沒寫完也不會走錯步） */
@Serializable data class OobeRoute(val adjust: Boolean = false, val node: String = "")

/** 只讓畫面拿到資料和改資料的方法（規則在 data/ 的純函式） */
class AppActions(val vm: AppViewModel, val nav: NavHostController) {
    fun update(f: (AppData) -> AppData) = vm.update(f)
}

/** 導覽列牙齒的填色高度（由下往上；和小程式 .tooth-fill-0～3 一樣按牙齒圖形的三等分） */
private val TOOTH_FILL = floatArrayOf(0f, 9.9f / 24f, 15.9f / 24f, 1f)

@Composable
fun Ch1ShoRoot(vm: AppViewModel) {
    val data by vm.data.collectAsStateWithLifecycle()
    val d = data ?: return // 只在啟動時讀檔的一瞬間
    val nav = rememberNavController()
    val now by rememberNow()
    val start = remember { if (d.oobe.done || d.oobe.waitFirstBrush) HomeRoute else OobeRoute() }
    var oobeScheme by remember { mutableStateOf<ColorScheme?>(null) }
    var brushDark by remember { mutableStateOf(false) } // 計時頁是睡前或熬夜後護理（深色版）
    val entry by nav.currentBackStackEntryAsState()
    val dest = entry?.destination
    val today = Records.today(d, now)
    val st = Records.statusOf(d, today)
    val stageScheme = StageSchemes.all[Records.themeState(st)]
    val onOobe = dest?.hasRoute<OobeRoute>() == true
    val onBrush = dest?.hasRoute<BrushRoute>() == true
    val tab = when {
        dest?.hasRoute<HomeRoute>() == true -> 0
        dest?.hasRoute<CalendarRoute>() == true -> 1
        dest?.hasRoute<MeRoute>() == true -> 2
        else -> -1
    }
    val actions = remember(nav) { AppActions(vm, nav) }

    // 點了刷牙提醒的通知：直接打開計時頁（開場還沒走完就不開；docs/DEVELOPMENT.md「刷牙提醒」）
    val openBrush by vm.openBrush.collectAsStateWithLifecycle()
    LaunchedEffect(openBrush) {
        val slot = openBrush ?: return@LaunchedEffect
        vm.openBrush.value = null
        val ready = vm.data.value?.oobe?.let { it.done || it.waitFirstBrush } == true
        if (!ready || nav.currentBackStackEntry?.destination?.hasRoute<OobeRoute>() == true) return@LaunchedEffect
        nav.navigate(BrushRoute(from = "reminder", stage = if (slot == "bedtime") "bedtime" else "")) {
            popUpTo<HomeRoute>()
            launchSingleTop = true
        }
    }
    val snackbar = remember { SnackbarHostState() }
    var navHeight by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current

    // 主題色：開場跟著評估；睡前和熬夜後護理的計時頁用同一個種子色的深色版（docs/DEVELOPMENT.md「刷牙計時 → 睡前的深色版」）；其他是今天完成幾輪
    val scheme = when {
        onOobe -> oobeScheme ?: stageScheme
        onBrush && brushDark -> StageSchemesDark.all[Records.themeState(st)]
        else -> stageScheme
    }
    Ch1ShoTheme(scheme) {
        SystemBarIcons(MaterialTheme.colorScheme.surface.luminance() < 0.5f)
        CompositionLocalProvider(LocalSnackbar provides snackbar) {
            Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
                // 一週的進度只在背景的水波，而且只在第一層、看紀錄的兩頁：今天（水面會動）、日曆（靜止）。
                // 卡冊、2 週回顧、計時頁是第二層或任務中的頁面，我的、開場也不放（docs/DEVELOPMENT.md「水波的使用範圍」）。
                if (tab == 0 || tab == 1) {
                    val week = Records.weekLevel(d, now)
                    WaterBackground(week, week >= 1f - 1e-6f, animated = tab == 0, base = with(density) { navHeight.toDp() })
                }
                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets(0),
                    bottomBar = {
                        if (tab >= 0) NavBar(tab, st.count.coerceAtMost(3), Modifier.onSizeChanged { navHeight = it.height }) { i ->
                            if (i == tab) return@NavBar
                            val route: Any = when (i) {
                                0 -> HomeRoute
                                1 -> CalendarRoute
                                else -> MeRoute
                            }
                            nav.navigate(route) {
                                popUpTo<HomeRoute> { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                    snackbarHost = { SnackbarHost(snackbar, if (tab >= 0) Modifier else Modifier.navigationBarsPadding()) },
                ) { pad ->
                    NavHost(
                        navController = nav,
                        startDestination = start,
                        modifier = Modifier.padding(pad),
                        enterTransition = { enter() },
                        exitTransition = { exit() },
                        popEnterTransition = { popEnter() },
                        popExitTransition = { popExit() },
                    ) {
                        composable<HomeRoute> { HomeScreen(d, now, actions) }
                        composable<CalendarRoute> { CalendarScreen(d, now, actions) }
                        composable<MeRoute> { MeScreen(d, now, actions) }
                        composable<BrushRoute> { e -> BrushScreen(d, e.toRoute(), actions) { brushDark = it } }
                        composable<CardsRoute> { CardsScreen(d, now, actions) }
                        composable<ReviewRoute> { ReviewScreen(d, now, actions) }
                        composable<OobeRoute> { e ->
                            val r = e.toRoute<OobeRoute>()
                            OobeScreen(d, r.adjust, actions, start = r.node) { oobeScheme = it }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 系統列的圖示顏色跟著目前的頁面走（深色頁面＝淺色圖示）。enableEdgeToEdge 預設看的是系統的深淺模式，
 * 齿守的頁面深淺由主題色決定（目前只有睡前的計時頁是深色），所以在這裡跟著頁面設定。
 */
@Composable
private fun SystemBarIcons(darkPage: Boolean) {
    val view = LocalView.current
    if (view.isInEditMode) return
    SideEffect {
        val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = !darkPage
            isAppearanceLightNavigationBars = !darkPage
        }
    }
}

// ---------- 轉場（MD3 transition patterns：分頁之間 fade through；往下一層 forward／backward，返回手勢可預覽） ----------
private fun NavBackStackEntry.isTab() =
    destination.hasRoute<HomeRoute>() || destination.hasRoute<CalendarRoute>() || destination.hasRoute<MeRoute>()

private fun AnimatedContentTransitionScope<NavBackStackEntry>.bothTabs() = initialState.isTab() && targetState.isTab()

private fun AnimatedContentTransitionScope<NavBackStackEntry>.enter(): EnterTransition =
    if (bothTabs()) fadeIn() else slideInHorizontally { it / 10 } + fadeIn()

private fun AnimatedContentTransitionScope<NavBackStackEntry>.exit(): ExitTransition =
    if (bothTabs()) fadeOut() else slideOutHorizontally { -it / 10 } + fadeOut()

private fun AnimatedContentTransitionScope<NavBackStackEntry>.popEnter(): EnterTransition =
    if (bothTabs()) fadeIn() else slideInHorizontally { -it / 10 } + fadeIn()

private fun AnimatedContentTransitionScope<NavBackStackEntry>.popExit(): ExitTransition =
    if (bothTabs()) fadeOut() else slideOutHorizontally { it / 10 } + fadeOut()

/**
 * MD3 Expressive 的導覽列（ShortNavigationBar）。三個圖示都是 Material Symbols Rounded：
 * 「今天」是 dentistry，今天完成幾輪（0～3）就由下往上填幾分；選中改用 semibold（wght600），不用填色表示選中（小程式第四輪）。
 */
@Composable
private fun NavBar(selected: Int, tooth: Int, modifier: Modifier, onSelect: (Int) -> Unit) {
    val reduced = LocalReducedMotion.current
    val fill by animateFloatAsState(
        TOOTH_FILL[tooth],
        if (reduced) androidx.compose.animation.core.snap() else MaterialTheme.motionScheme.defaultSpatialSpec(),
        label = "tooth",
    )
    ShortNavigationBar(modifier) {
        ShortNavigationBarItem(
            selected = selected == 0,
            onClick = { onSelect(0) },
            icon = {
                Box(Modifier.size(24.dp)) {
                    Sym(if (selected == 0) R.drawable.ms_dentistry_wght600 else R.drawable.ms_dentistry)
                    Sym(
                        if (selected == 0) R.drawable.ms_dentistry_wght600fill1 else R.drawable.ms_dentistry_fill1,
                        Modifier.drawWithContent { clipRect(top = size.height * (1f - fill)) { this@drawWithContent.drawContent() } },
                    )
                }
            },
            label = { Text(stringResource(R.string.tab_today)) },
        )
        ShortNavigationBarItem(
            selected = selected == 1,
            onClick = { onSelect(1) },
            icon = { Sym(if (selected == 1) R.drawable.ms_calendar_month_fill1 else R.drawable.ms_calendar_month) },
            label = { Text(stringResource(R.string.tab_calendar)) },
        )
        ShortNavigationBarItem(
            selected = selected == 2,
            onClick = { onSelect(2) },
            icon = { Sym(if (selected == 2) R.drawable.ms_person_fill1 else R.drawable.ms_person) },
            label = { Text(stringResource(R.string.tab_me)) },
        )
    }
}
