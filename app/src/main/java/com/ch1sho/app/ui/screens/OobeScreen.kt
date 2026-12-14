@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.ch1sho.app.ui.screens

import androidx.compose.material3.ListItem
import androidx.compose.ui.graphics.Shape
import com.ch1sho.app.LauncherIcon
import com.ch1sho.app.ui.quizShape
import com.ch1sho.app.ui.MARK_ICON_ALPHA
import com.ch1sho.app.ui.MARK_SHAPE_ALPHA
import com.ch1sho.app.ui.MARK_BLEED
import com.ch1sho.app.ui.MARK_SIZE
import com.ch1sho.app.ui.CategoryMark
import com.ch1sho.app.ui.CardMark
import androidx.annotation.DrawableRes
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.zIndex
import com.ch1sho.app.ui.IconArt
import androidx.compose.foundation.layout.requiredSize
import kotlinx.coroutines.delay
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Dp
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.core.content.ContextCompat
import com.ch1sho.app.data.Remind
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.rectangle
import androidx.graphics.shapes.toPath
import androidx.graphics.shapes.transformed
import com.ch1sho.app.R
import com.ch1sho.app.data.AppData
import com.ch1sho.app.data.Assessment
import com.ch1sho.app.data.Consent
import com.ch1sho.app.data.NO_ANSWER
import com.ch1sho.app.data.Oobe
import com.ch1sho.app.data.Opening
import com.ch1sho.app.data.Openings
import com.ch1sho.app.data.Records
import com.ch1sho.app.data.SavedAssessment
import com.ch1sho.app.data.T
import com.ch1sho.app.ui.AppActions
import com.ch1sho.app.ui.BrushRoute
import com.ch1sho.app.ui.CheckRow
import com.ch1sho.app.ui.Gap
import com.ch1sho.app.ui.HomeRoute
import com.ch1sho.app.ui.LocalSnackbar
import com.ch1sho.app.ui.ControlListItem
import com.ch1sho.app.ui.Sym
import com.ch1sho.app.ui.TimeDialog
import com.ch1sho.app.ui.theme.LocalReducedMotion
import com.ch1sho.app.ui.theme.OobeSchemes
import kotlinx.coroutines.launch

/**
 * 開場（小程式 pages/oobe）：一個畫面一步，中途離開，下次從同一步繼續。adjust＝從「我的 → 调整牙齿卫生状况」進來，只改小測。
 * - 顏色：N0～N2 中性灰；小測和結果跟著評估（每答完一題才變一次，選「不想回答」不變）；之後換回首頁的起點顏色。
 * - 小測一題一頁，答案是 MD3 Expressive 的分段清單＋單選按鈕，「不想回答」是最後一個選項；題目不預先選好。
 * - 右下角半透明的類別圖示（每一類一個形狀，docs/DEVELOPMENT.md「類別圖示」）在選了答案時變形成「下一步」按鈕，取消選擇再變回來（M3 Expressive shape morph：
 *   androidx.graphics.shapes.Morph）。
 * - 步驟之間用 MD3 forward／backward 轉場（舊的一步往左淡出，新的一步從右邊滑進來）。
 * 小程式的 N7（設定提醒時間）和 N9（每天提醒）在 Android 合成一步 N9（提醒時間照作息算），見 data/Oobe.kt、docs/DEVELOPMENT.md「刷牙提醒」。
 */
private val NODES = setOf("N0", "N1", "N1K", "N2", "N3", "N4R", "N5", "N6", "N9")
private val BRUSH_PERIODS = setOf("morning", "night", "late")

// MD3 easing tokens（m3.material.io/styles/motion/easing-and-duration/tokens-specs）：轉場照小程式用 duration＋easing
private val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
private val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

// M3 Expressive 的 default effects 給其他平台的 cubic-bezier 近似（m3.material.io/styles/motion/overview/specs）：要加延遲時用
private val ExpressiveDefaultEffects = CubicBezierEasing(0.34f, 0.80f, 0.34f, 1.00f)

// spatial 的 cubic-bezier 近似（同上）：要加延遲時用
private val ExpressiveDefaultSpatial = CubicBezierEasing(0.38f, 1.21f, 0.22f, 1.00f)
private val ExpressiveSlowSpatial = CubicBezierEasing(0.39f, 1.29f, 0.35f, 0.98f)

/** 換頁時舊頁淡出的時間（和 AnimatedContent 的退場一樣） */
private const val PAGE_EXIT_MS = 150L

// 右下角圖示的位置（和小程式一樣）：320×320dp、超出右邊 76dp、下邊 48dp，向左傾斜 15°
private const val ICON_SIZE = 320f
private const val ICON_RIGHT = -76f
private const val ICON_BOTTOM = -48f
private const val ICON_ROTATE = -15f

private val AnswersSaver = Saver<Map<String, Int>, String>(
    save = { m -> m.entries.joinToString(";") { "${it.key}=${it.value}" } },
    restore = { s -> if (s.isEmpty()) emptyMap() else s.split(";").associate { it.substringBefore("=") to it.substringAfter("=").toInt() } },
)

@Composable
fun OobeScreen(d: AppData, adjust: Boolean, app: AppActions, start: String = "", onScheme: (ColorScheme?) -> Unit) {
    val context = LocalContext.current
    val snackbar = LocalSnackbar.current
    val scope = rememberCoroutineScope()
    val reduced = LocalReducedMotion.current

    var node by rememberSaveable {
        mutableStateOf(if (adjust) "N3" else start.takeIf { it in NODES } ?: d.oobe.node.takeIf { it in NODES } ?: "N0")
    }
    var qIndex by rememberSaveable { mutableIntStateOf(if (adjust) 0 else d.oobe.qIndex) }
    var answers by rememberSaveable(stateSaver = AnswersSaver) {
        mutableStateOf(if (adjust) d.assessment?.answers ?: d.oobe.answers else d.oobe.answers)
    }
    var selected by rememberSaveable { mutableIntStateOf(-1) }
    var age14 by rememberSaveable { mutableStateOf(false) }
    var showAll by rememberSaveable { mutableStateOf(false) }
    var wake by rememberSaveable { mutableStateOf(d.profile.wake ?: T.DEFAULT_WAKE) }
    var bed by rememberSaveable { mutableStateOf(d.profile.bed ?: T.DEFAULT_BED) }
    var picking by rememberSaveable { mutableStateOf<String?>(null) }
    // 結果頁卡片上的類別圖示看得到了沒：從最後一題進來時先藏著，等「下一步」飛進卡片角落（M2）之後才出現
    var marksOn by rememberSaveable { mutableStateOf(true) }
    var dockDone by rememberSaveable { mutableStateOf(true) } // 飛的那組淡出完了沒（和卡片的圖示交叉淡入淡出）
    var stepCardBottom by remember { mutableFloatStateOf(-1f) }
    // 開場的兩個版本隨機抽一個，存在開場進度裡（中途離開再回來還是同一個）
    val opening = remember { Openings.byId(d.oobe.opening) ?: Openings.pick() }
    // 開場金句的打字效果只播一次（docs/DEVELOPMENT.md「文字動效與自稱」）：播完記在開場進度裡；關閉動畫時不播
    val typeOpening = remember { !adjust && !d.oobe.openingTyped && !reduced }
    var openingReady by rememberSaveable { mutableStateOf(!typeOpening) }
    var openingButton by remember { mutableStateOf(openingReady) }
    LaunchedEffect(openingReady) {
        if (openingReady && !openingButton) {
            delay(60) // 按鈕比正文晚 60ms（M1）
            openingButton = true
        }
    }
    // N1 的牙齒山冒出問號（M6）也只在開場播一次；關閉動畫時不播
    var knowPlayed by rememberSaveable { mutableStateOf(adjust || reduced) }
    LaunchedEffect(Unit) {
        if (!adjust && d.oobe.opening != opening.id) app.update { it.copy(oobe = it.oobe.copy(opening = opening.id)) }
    }

    fun persist(n: String, q: Int, a: Map<String, Int>) {
        if (!adjust) app.update { it.copy(oobe = it.oobe.copy(node = n, qIndex = q, answers = a)) }
    }

    fun finish(waitFirst: Boolean) {
        val now = System.currentTimeMillis()
        app.update { s ->
            val next = Records.ensureStart(s, now)
            if (adjust) next else next.copy(oobe = next.oobe.copy(waitFirstBrush = waitFirst, node = Oobe.EXIT_WAIT))
        }
        app.nav.navigate(HomeRoute) { popUpTo(0) { inclusive = true } }
    }

    // N9 結束：存下提醒開不開；從計時頁來的（[OobeState.afterBrush]）開場就完成，其他的回首頁等第一次刷牙
    fun endN9(remind: Remind) {
        val now = System.currentTimeMillis()
        app.update { s ->
            val next = Records.ensureStart(s, now)
            next.copy(
                profile = next.profile.copy(remind = remind),
                oobe = if (next.oobe.afterBrush) next.oobe.copy(done = true, waitFirstBrush = false, node = "DONE", afterBrush = false)
                else next.oobe.copy(waitFirstBrush = true, node = Oobe.EXIT_WAIT),
            )
        }
        app.nav.navigate(HomeRoute) { popUpTo(0) { inclusive = true } }
    }

    // 「好，每天提醒我」：Android 13 起先跳系統的通知權限（在情境裡問；拒絕了提醒就是關的）
    val askNotify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        endN9(if (ok) Remind(morning = true, bedtime = true) else Remind())
    }
    fun remindYes() {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) askNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
        else endN9(Remind(morning = true, bedtime = true))
    }

    // 跳過不用問的題（例如幾乎不喝甜飲，就不問怎麼喝）
    fun nextIndex(i: Int, a: Map<String, Int>): Int {
        var k = i
        while (k < Assessment.FLOW.size && Assessment.skipped(a, Assessment.byId(Assessment.FLOW[k]))) k += 1
        return k
    }

    lateinit var advance: (String) -> Unit

    fun go(n: String, q: Int, a: Map<String, Int> = answers) {
        if (n == "N3") {
            val i = nextIndex(q, a)
            if (i >= Assessment.FLOW.size) {
                node = "N3"
                advance("next")
                return
            }
            node = n
            qIndex = i
        } else {
            if (n == "N4R") {
                marksOn = reduced || node != "N3"
                dockDone = marksOn
                stepCardBottom = -1f
            }
            // 現在不是刷牙時間（N5 之後過了時段）：不問現在刷不刷，直接問每天提醒（N9），之後首頁顯示「第一次刷牙」
            node = if (n == "N6" && T.period(System.currentTimeMillis(), d.profile) !in BRUSH_PERIODS) "N9" else n
            qIndex = 0
        }
        selected = -1
        showAll = false
        persist(node, qIndex, a)
    }

    advance = { action ->
        val from = node
        val hasScored = Assessment.QUESTIONS.any { Assessment.answered(answers, it) }
        val next = Oobe.next(from, action, hasScored, T.period(System.currentTimeMillis(), d.profile))
        if (from == "N3") {
            val a = answers
            app.update { it.copy(assessment = SavedAssessment(a, System.currentTimeMillis())) }
        }
        when {
            // 調整牙齒衛生狀況：看完結果就回到「我的」；開場的其他步驟都不動
            adjust && (next == "N5" || next == "N6" || next == Oobe.EXIT_WAIT || next == Oobe.BRUSH) -> app.nav.popBackStack()
            next == Oobe.EXIT_WAIT -> finish(waitFirst = true)
            next == Oobe.BRUSH -> {
                persist("N6", 0, answers)
                app.nav.navigate(BrushRoute(from = "oobe"))
            }
            else -> go(next, 0)
        }
    }

    // 開場的顏色：N0～N2 中性灰；小測和結果跟著評估；之後換回首頁的起點顏色（null）
    val scheme = when (node) {
        in Oobe.GRAY_NODES -> OobeSchemes.Gray
        in Oobe.ASSESS_NODES -> when (Assessment.stateOf(answers)) {
            "good" -> OobeSchemes.Good
            "watch" -> OobeSchemes.Watch
            "risk" -> OobeSchemes.Risk
            else -> OobeSchemes.Gray
        }
        else -> null
    }
    // 進 N5：舊頁先用原來的顏色淡出（150ms），再開始換色（M4；換色本身由 Ch1ShoTheme 用 slow effects 過渡）
    var emitted by remember { mutableStateOf(scheme) }
    LaunchedEffect(scheme) {
        if (node == "N5" && !reduced && emitted != scheme) delay(PAGE_EXIT_MS)
        emitted = scheme
    }
    SideEffect { onScheme(emitted) }
    val gray = scheme == OobeSchemes.Gray

    val question = if (node == "N3") Assessment.byId(Assessment.FLOW[qIndex.coerceIn(0, Assessment.FLOW.size - 1)]) else null
    val isTimes = question?.id == Assessment.TIMES.id
    val result = if (node == "N4R") Assessment.evaluate(answers) else null
    // 背景的類別圖示只在小測出現（每一類一個形狀，docs/DEVELOPMENT.md「類別圖示」）；結果頁的圖示在卡片右下角（Prob06-2）。
    // 離開小測時整組跟著淡出，所以記住最後一組
    val lastMark = remember { arrayOf<Any>(Assessment.catIcon("sugar"), quizShape("sugar")) }
    if (question != null) {
        lastMark[0] = Assessment.catIcon(question.cat)
        lastMark[1] = quizShape(question.cat)
    }
    val catIcon = lastMark[0] as Int
    val catShape = lastMark[1] as RoundedPolygon
    val docking = node == "N4R" && !dockDone
    val dock = if (docking && result != null && stepCardBottom >= 0f) Dock(stepCardBottom, quizShape(result.stepCat), Assessment.catIcon(result.stepCat)) else null
    val wantButton = node == "N3" && (isTimes || selected != -1)

    fun onNext() {
        val q = question ?: return
        if (!isTimes && selected == -1) {
            scope.launch { snackbar.showSnackbar(context.getString(R.string.snack_pick)) }
            return
        }
        var a = answers
        if (isTimes) {
            if (selected == NO_ANSWER) a = a + (q.id to NO_ANSWER)
            else {
                a = a - q.id
                val w = wake
                val b = bed
                app.update { it.copy(profile = it.profile.copy(wake = w, bed = b)) }
            }
        } else a = a + (q.id to selected)
        answers = a
        if (qIndex + 1 < Assessment.FLOW.size) go("N3", qIndex + 1, a) else advance("next")
    }

    val density = LocalDensity.current
    var boxW by remember { mutableFloatStateOf(0f) }
    var boxH by remember { mutableFloatStateOf(0f) }
    var originY by remember { mutableFloatStateOf(0f) }
    var btnTop by remember { mutableFloatStateOf(-1f) }
    var btnH by remember { mutableFloatStateOf(0f) }
    var nextOn by remember { mutableStateOf(false) } // 「下一步」看得到了沒（形狀變成膠囊之後）

    Box(
        Modifier.fillMaxSize().onGloballyPositioned {
            boxW = it.size.width.toFloat()
            boxH = it.size.height.toFloat()
            originY = it.positionInRoot().y
        },
    ) {
        if (boxW > 0f) {
            // 往卡片角落移的時候畫在內容上面（不然會被卡片蓋住）；平常在內容下面
            Box(Modifier.fillMaxSize().zIndex(if (docking) 1f else 0f)) {
                CatMorph(
                    catIcon, catShape, wantButton, gray, boxW, boxH, btnTop, btnH, reduced, nextOn, { nextOn = it },
                    present = question != null, docking = docking, dock = dock,
                    onDocked = { marksOn = true }, onDockDone = { dockDone = true },
                )
            }
        }
        Column(Modifier.fillMaxSize()) {
            TopAppBar(
                title = {},
                navigationIcon = {
                    if (adjust) IconButton({ app.nav.popBackStack() }) { Sym(R.drawable.ms_arrow_back, contentDescription = stringResource(R.string.back)) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
            if (node != "N0") {
                val target = (if (node == "N3") 20 + Math.round(44f * qIndex / Assessment.FLOW.size) else Oobe.PROGRESS[node] ?: 0) / 100f
                val p by animateFloatAsState(target, if (reduced) snap() else MaterialTheme.motionScheme.defaultSpatialSpec(), label = "progress")
                LinearProgressIndicator({ p }, Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 8.dp))
            }
            AnimatedContent(
                targetState = node to qIndex,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    if (reduced) fadeIn(tween(150, easing = LinearEasing)) togetherWith fadeOut(snap())
                    else (slideInHorizontally(tween(300, 150, EmphasizedDecelerate)) { with(density) { 30.dp.roundToPx() } } +
                        fadeIn(tween(300, 150, EmphasizedDecelerate))) togetherWith
                        (slideOutHorizontally(tween(150, easing = EmphasizedAccelerate)) { -with(density) { 30.dp.roundToPx() } } +
                            fadeOut(tween(150, easing = EmphasizedAccelerate)))
                },
                label = "step",
            ) { (n, qi) ->
                // 這一頁自己的題目（轉場時離開的那一頁照舊顯示它的題目）
                val stepQ = if (n == "N3") Assessment.byId(Assessment.FLOW[qi.coerceIn(0, Assessment.FLOW.size - 1)]) else null
                val stepTimes = stepQ?.id == Assessment.TIMES.id
                // 這一頁自己的評估結果（用這一頁的步驟 n 算，不用目前的 node）：換頁時舊頁還在淡出，用目前的 node 會在退場時先變成空的
                val pageResult = if (n == "N4R") Assessment.evaluate(answers) else null
                val actions: @Composable ColumnScope.() -> Unit = when (n) {
                    "N0" -> ({
                        val a by animateFloatAsState(if (openingButton) 1f else 0f, MaterialTheme.motionScheme.defaultEffectsSpec(), label = "startA")
                        val y by animateFloatAsState(if (openingButton) 0f else 8f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "startY")
                        MButton(
                            stringResource(R.string.oobe_start), true, { advance("start") },
                            Modifier.graphicsLayer {
                                alpha = a
                                translationY = y * this.density
                            },
                            enabled = openingButton,
                        )
                    })
                    "N1" -> ({
                        MButton(stringResource(R.string.n1_know), true, {
                            scope.launch { snackbar.showSnackbar(context.getString(R.string.snack_n1_know)) }
                            advance("know")
                        })
                        Gap(12.dp)
                        MButton(stringResource(R.string.n1_unsure), true, { advance("unsure") })
                    })
                    "N1K" -> ({ MButton(stringResource(R.string.n1k_ok), true, { advance("ok") }) })
                    "N2" -> ({
                        MButton(stringResource(R.string.n2_agree), true, {
                            val now = System.currentTimeMillis()
                            app.update { it.copy(profile = it.profile.copy(consent = Consent(questionnaire = true, age14 = true, at = now))) }
                            advance("agree")
                        }, enabled = age14)
                        Gap(8.dp)
                        TextButton({ advance("decline") }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.n2_decline)) }
                    })
                    "N3" -> ({
                        if (stepTimes || selected != -1) {
                            val a by animateFloatAsState(
                                if (nextOn) 1f else 0f,
                                if (reduced || !nextOn) snap() else MaterialTheme.motionScheme.fastEffectsSpec(),
                                label = "next",
                            )
                            MButton(
                                stringResource(R.string.next_step), gray, ::onNext,
                                Modifier.alpha(a).onGloballyPositioned {
                                    btnTop = it.positionInRoot().y - originY
                                    btnH = it.size.height.toFloat()
                                },
                            )
                        }
                    })
                    "N4R" -> ({
                        MButton(stringResource(R.string.n4r_ok), false, { advance("ok") })
                        if (pageResult != null && pageResult.tips.size > 1) {
                            Gap(8.dp)
                            TextButton({ showAll = !showAll }, Modifier.fillMaxWidth()) {
                                Text(stringResource(if (showAll) R.string.n4r_less else R.string.n4r_more))
                            }
                        }
                    })
                    "N5" -> ({ MButton(stringResource(R.string.btn_continue), false, { advance("next") }) })
                    "N6" -> ({
                        MButton(stringResource(R.string.n6_brush), true, { advance("brush") })
                        Gap(8.dp)
                        TextButton({ advance("later") }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.n6_remind)) }
                    })
                    "N9" -> ({
                        MButton(stringResource(R.string.n9_yes), true, ::remindYes)
                        Gap(8.dp)
                        TextButton({ endN9(Remind()) }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.n9_no)) }
                    })
                    else -> ({})
                }
                Column(Modifier.fillMaxSize().padding(horizontal = 16.dp).navigationBarsPadding()) {
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                        when (n) {
                            "N0" -> StepOpening(opening, play = typeOpening && !openingReady, ready = openingReady) {
                                openingReady = true
                                app.update { it.copy(oobe = it.oobe.copy(openingTyped = true)) }
                            }
                            "N1" -> StepKnow(play = !knowPlayed) { knowPlayed = true }
                            "N1K" -> StepKeys()
                            "N2" -> StepConsent(age14) { age14 = it }
                            "N3" -> if (stepQ != null) {
                                Gap(8.dp)
                                Text(stringResource(stepQ.text), style = MaterialTheme.typography.headlineSmall)
                                Gap(16.dp)
                                if (stepTimes) {
                                    TimesGroup(wake, bed, selected == NO_ANSWER, onOpen = { picking = it }) {
                                        selected = if (selected == NO_ANSWER) -1 else NO_ANSWER
                                    }
                                } else {
                                    Options(stepQ.options?.let { stringArrayResource(it).toList() }.orEmpty(), selected) {
                                        selected = if (selected == it) -1 else it // 再點一次已選的答案＝取消選擇
                                    }
                                }
                            }
                            "N4R" -> StepResult(pageResult, showAll, marksOn) { c ->
                                stepCardBottom = c.positionInRoot().y + c.size.height - originY
                            }
                            "N5" -> StepValues(Assessment.evaluate(answers), reduced)
                            "N6" -> {
                                val late = T.period(System.currentTimeMillis(), d.profile) == "late"
                                Headline(stringResource(if (late) R.string.n6_late_title else R.string.n6_title), top = 32)
                                Gap(12.dp)
                                Text(stringResource(if (late) R.string.n6_late_body else R.string.n6_body), style = MaterialTheme.typography.bodyLarge)
                            }
                            "N9" -> StepRemind(T.suggestedTimes(d.profile))
                        }
                    }
                    Column(Modifier.padding(top = 16.dp, bottom = 16.dp), content = actions)
                }
            }
        }
    }

    picking?.let { k ->
        TimeDialog(
            value = if (k == "wake") wake else bed,
            onPick = { v ->
                if (k == "wake") wake = v else bed = v
                picking = null
            },
            onDismiss = { picking = null },
        )
    }
}

/**
 * N9「要我作为你的齿守，每天提醒你吗？」（小程式 N7＋N9；docs/DEVELOPMENT.md「刷牙提醒」）：
 * 下面列出兩個提醒時間（照作息算：起床後 15 分鐘、入睡前 30 分鐘），標籤用「我的 → 提醒」同一組字。
 */
@Composable
private fun StepRemind(times: Pair<String, String>) {
    val clear = ListItemDefaults.colors(containerColor = Color.Transparent)
    Headline(stringResource(R.string.n9_title), top = 32)
    Gap(12.dp)
    Text(stringResource(R.string.n9_body), style = MaterialTheme.typography.bodyLarge)
    Gap(16.dp)
    Card(Modifier.fillMaxWidth()) {
        listOf(R.string.remind_morning to times.first, R.string.remind_bedtime to times.second).forEachIndexed { i, (label, time) ->
            if (i > 0) HorizontalDivider()
            ListItem(
                trailingContent = { Text(time, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary) },
                colors = clear,
            ) { Text(stringResource(label)) }
        }
    }
}

/** MD3 Expressive 的 medium 按鈕（56dp）；filled＝true 是 filled，false 是 tonal */
@Composable
private fun MButton(text: String, filled: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val h = ButtonDefaults.MediumContainerHeight
    val m = modifier.fillMaxWidth().heightIn(min = h)
    val pad = ButtonDefaults.contentPaddingFor(h)
    val content: @Composable RowScope.() -> Unit = { Text(text, style = ButtonDefaults.textStyleFor(h)) }
    if (filled) Button(onClick, ButtonDefaults.shapesFor(h), m, enabled, contentPadding = pad, content = content)
    else FilledTonalButton(onClick, ButtonDefaults.shapesFor(h), m, enabled, contentPadding = pad, content = content)
}

@Composable
private fun Headline(text: String, top: Int) {
    Gap(top.dp)
    Text(text, style = MaterialTheme.typography.headlineSmall)
}

/** 開場品牌圖的邊長（N0、N1 一樣，接得上） */
private val BRAND_SIZE = 128.dp

/**
 * 山脊、牙冠沉到底時往下移多少（圖示邊長的比例）：預設圖示原圖 1024 裡，牙冠頂 y 319、山脊頂 y 522，大地上緣最低 753；
 * 都移到 y≈770 以下，整個藏在大地後面。
 */
private const val CROWN_SINK = 0.44f
private const val RIDGE_SINK = 0.25f

/**
 * 品牌圖（docs/DEVELOPMENT.md「品牌圖跟著文字動」）：預設桌面圖示的四個圖層原樣疊起來（tools/gen_icon.py 從 IconResource 的 SVG 拆的），
 * 天空、山脊、牙冠，大地在最上層。[ridge]、[crown] 是下沉的比例（0＝原位＝預設圖示，1＝整個沉在大地後面），在 graphicsLayer 裡讀。
 * 牙冠不往上超過原位：原圖牙冠的底只比大地上緣低一點，往上會露出一條縫，所以過衝只留在往下那一邊。
 */
@Composable
private fun BrandArt(side: Dp, modifier: Modifier = Modifier, ridge: () -> Float = { 0f }, crown: () -> Float = { 0f }) {
    IconArt(R.drawable.brand_sky, side, MaterialTheme.shapes.extraLarge, modifier) { layer ->
        Image(
            painterResource(R.drawable.brand_ridge), null,
            Modifier.requiredSize(layer).graphicsLayer { translationY = ridge() * RIDGE_SINK * side.toPx() },
        )
        Image(
            painterResource(R.drawable.brand_crown), null,
            Modifier.requiredSize(layer).graphicsLayer { translationY = crown().coerceAtLeast(0f) * CROWN_SINK * side.toPx() },
        )
        Image(painterResource(R.drawable.brand_earth), null, Modifier.requiredSize(layer))
    }
}

/** 動效 M6：N1 進頁後牙冠縮一下（150ms）再探出來（500ms），頭頂冒出一大一小兩個問號 */
private const val KNOW_DUCK_AT_MS = 250L
private const val KNOW_DUCK_MS = 150
private const val KNOW_UP_MS = 500
private const val KNOW_Q_AT_MS = 450L
private const val KNOW_Q2_LAG_MS = 120L
private const val KNOW_DUCK = 0.12f

/**
 * N1「你知道怎么刷牙、怎么护牙吗？」（Prob11-2；docs/DEVELOPMENT.md「品牌圖跟著文字動」）：上方是和 N0 同一個品牌圖，
 * 牙冠縮一下再探出來，頭頂冒出一大一小兩個問號（好奇、關注）。只在開場播一次（[play]）；沒播時直接是問號已經冒出來的樣子。
 * 圖是裝飾，讀屏只讀問題。
 */
@Composable
private fun StepKnow(play: Boolean, onPlayed: () -> Unit) {
    val crown = remember { Animatable(0f) }
    val q1 = remember { Animatable(if (play) 0f else 1f) }
    val q2 = remember { Animatable(if (play) 0f else 1f) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        if (!play) return@LaunchedEffect
        onPlayed() // 開始播就算播過（中途離開再回來不重播）
        scope.launch {
            delay(KNOW_DUCK_AT_MS)
            crown.animateTo(KNOW_DUCK, tween(KNOW_DUCK_MS, easing = FastOutSlowInEasing))
            crown.animateTo(0f, tween(KNOW_UP_MS, easing = ExpressiveDefaultSpatial))
        }
        scope.launch {
            delay(KNOW_Q_AT_MS)
            q1.animateTo(1f, tween(KNOW_UP_MS, easing = LinearEasing))
        }
        scope.launch {
            delay(KNOW_Q_AT_MS + KNOW_Q2_LAG_MS)
            q2.animateTo(1f, tween(KNOW_UP_MS, easing = LinearEasing))
        }
    }
    Box(Modifier.padding(top = 24.dp).size(BRAND_SIZE)) {
        BrandArt(BRAND_SIZE, crown = { crown.value })
        // 從牙冠頂冒出來（中心的位置是圖示邊長的比例），往右上飛、放大、歪一點
        Question({ q1.value }, 36.dp, Offset(0.58f, 0.32f), Offset(0.84f, 0.02f), 14f)
        Question({ q2.value }, 22.dp, Offset(0.58f, 0.32f), Offset(1.06f, 0.20f), -10f)
    }
    Headline(stringResource(R.string.n1_title), top = 24)
}

/** 冒出來的問號：[p] 0→1 是線性的進度，位置和大小走 default spatial（略過衝），透明度在前 40% 走 default effects */
@Composable
private fun Question(p: () -> Float, glyph: Dp, from: Offset, to: Offset, tilt: Float) {
    val color = MaterialTheme.colorScheme.primary
    Sym(
        R.drawable.ms_question_mark,
        Modifier.size(glyph).graphicsLayer {
            val t = p()
            val e = ExpressiveDefaultSpatial.transform(t)
            val side = BRAND_SIZE.toPx()
            val half = glyph.toPx() / 2f
            translationX = (from.x + (to.x - from.x) * e) * side - half
            translationY = (from.y + (to.y - from.y) * e) * side - half
            val sc = 0.3f + 0.7f * e
            scaleX = sc
            scaleY = sc
            rotationZ = tilt * e
            alpha = ExpressiveDefaultEffects.transform((t / 0.4f).coerceAtMost(1f))
        },
        tint = color,
    )
}

/**
 * 開場金句的節奏（動效 M1；Figma motion 頁 M1）：品牌圖先出來（只有天空和大地），400ms 後第一拍逐字＋山脊升起、停半拍、
 * 第二拍逐字＋牙冠升起，再出正文和按鈕。圖層升起的時間＝那一拍的字數 × 70ms＋[RISE_TAIL_MS]（最後略過衝再落定）。
 */
private const val TYPE_START_MS = 400L
private const val TYPE_CHAR_MS = 70L
private const val TYPE_BEAT_PAUSE_MS = 500L
private const val TYPE_AFTER_MS = 120L
private const val RISE_TAIL_MS = 300L

/**
 * N0（welcome）。Prob06-1：文字上方是品牌圖（A 版＝預設桌面圖示；B 版照舊是線稿）。
 * 金句一字不改，只在逗號後斷成兩拍；打字效果只在這裡、只播一次（[play]）：播過、或關閉動畫時直接完整顯示。
 * 讀屏一次讀完整句（金句是標題）。正文在 [ready] 之後才淡入。
 */
@Composable
private fun StepOpening(o: Opening, play: Boolean, ready: Boolean, onTyped: () -> Unit) {
    val motion = MaterialTheme.motionScheme
    val full = stringResource(o.title)
    val comma = full.indexOf('，')
    val cut = if (comma < 0) full.length else comma + 1
    var shown by remember { mutableIntStateOf(if (play) 0 else full.length) }
    var started by remember { mutableStateOf(!play) }
    // 品牌圖的山脊、牙冠下沉多少（1＝整個在大地後面，0＝預設圖示）。用這一頁的 scope 跑：打完字 play 變成 false 時，最後的落定不會被切掉
    val ridge = remember { Animatable(if (play) 1f else 0f) }
    val crown = remember { Animatable(if (play) 1f else 0f) }
    val artScope = rememberCoroutineScope()
    LaunchedEffect(play) {
        if (!play) {
            shown = full.length
            return@LaunchedEffect
        }
        started = true
        delay(TYPE_START_MS)
        artScope.launch { ridge.animateTo(0f, tween((cut * TYPE_CHAR_MS + RISE_TAIL_MS).toInt(), easing = ExpressiveSlowSpatial)) }
        for (k in 1..cut) {
            shown = k
            delay(TYPE_CHAR_MS)
        }
        delay(TYPE_BEAT_PAUSE_MS)
        // 第二拍「但牙齿不是……」：牙冠從大地升起
        artScope.launch { crown.animateTo(0f, tween(((full.length - cut) * TYPE_CHAR_MS + RISE_TAIL_MS).toInt(), easing = ExpressiveSlowSpatial)) }
        for (k in cut + 1..full.length) {
            shown = k
            delay(TYPE_CHAR_MS)
        }
        delay(TYPE_AFTER_MS)
        onTyped()
    }
    val artA by animateFloatAsState(if (started) 1f else 0f, motion.slowEffectsSpec(), label = "brandAlpha")
    val artS by animateFloatAsState(if (started) 1f else 0.9f, motion.defaultSpatialSpec(), label = "brandScale")
    val art = Modifier.graphicsLayer {
        alpha = artA
        scaleX = artS
        scaleY = artS
    }
    if (o.brand) {
        BrandArt(BRAND_SIZE, Modifier.padding(top = 24.dp).then(art), ridge = { ridge.value }, crown = { crown.value })
    } else if (o.art != null) {
        // B 版：第一輪的線稿（600×360），靠左
        Image(painterResource(o.art), null, Modifier.padding(top = 24.dp).offset(x = (-16).dp).width(280.dp).heightIn(max = 168.dp).then(art))
    }
    Gap(24.dp)
    // 兩拍各一行（不然「牙齿」會被拆在兩行）；還沒打出來的字先佔位（透明），版面不跳
    val display = if (comma < 0) full else full.substring(0, cut) + "\n" + full.substring(cut)
    Text(
        buildAnnotatedString {
            display.forEachIndexed { k, c ->
                val visible = (comma >= 0 && k == cut) || (if (k < cut) k else k - 1) < shown
                if (visible) append(c) else withStyle(SpanStyle(color = Color.Transparent)) { append(c) }
            }
        },
        Modifier.clearAndSetSemantics {
            contentDescription = full
            heading()
        },
        style = MaterialTheme.typography.displaySmall,
    )
    Gap(16.dp)
    val bodyA by animateFloatAsState(if (ready) 1f else 0f, motion.defaultEffectsSpec(), label = "bodyAlpha")
    val bodyY by animateFloatAsState(if (ready) 0f else 8f, motion.defaultSpatialSpec(), label = "bodyY")
    Text(
        stringResource(o.body),
        Modifier.graphicsLayer {
            alpha = bodyA
            translationY = bodyY * density
        },
        style = MaterialTheme.typography.bodyLarge,
    )
}

@Composable
private fun StepKeys() {
    Headline(stringResource(R.string.n1k_title), top = 32)
    Gap(16.dp)
    listOf(R.string.n1k_1, R.string.n1k_2, R.string.n1k_3).forEachIndexed { i, s ->
        OutlinedCard(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                Text(
                    (i + 1).toString(),
                    Modifier.width(28.dp),
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Medium,
                )
                Text(stringResource(s), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
private fun Bullet(text: String, style: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyMedium) {
    Row(Modifier.padding(vertical = 4.dp)) {
        Box(Modifier.padding(start = 2.dp, top = 9.dp, end = 8.dp).size(6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
        Text(text, style = style)
    }
}

@Composable
private fun StepConsent(age14: Boolean, onAge: (Boolean) -> Unit) {
    Headline(stringResource(R.string.n2_title), top = 32)
    Gap(12.dp)
    Text(stringResource(R.string.n2_body), style = MaterialTheme.typography.bodyLarge)
    Gap(16.dp)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Bullet(stringResource(R.string.n2_b1))
            Bullet(stringResource(R.string.n2_b2))
            Bullet(stringResource(R.string.n2_b3))
        }
    }
    Gap(8.dp)
    CheckRow(stringResource(R.string.n2_age), age14, onAge)
}

/** MD3 Expressive 的分段清單＋單選按鈕；最後一個選項是「不想回答」 */
@Composable
private fun Options(labels: List<String>, selected: Int, onPick: (Int) -> Unit) {
    val all = labels.mapIndexed { i, s -> i to s } + (NO_ANSWER to stringResource(R.string.no_answer))
    val colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
        all.forEachIndexed { k, (i, label) ->
            ControlListItem(
                shapes = ListItemDefaults.segmentedShapes(k, all.size),
                modifier = Modifier.semantics { role = Role.RadioButton },
                control = { RadioButton(selected = selected == i, onClick = null) },
                selected = selected == i,
                onClick = { onPick(i) },
                colors = colors,
            ) { Text(label) }
        }
    }
}

/**
 * 作息題：起床、入睡、不想回答放在同一組分段清單裡，和其他題的選項同一套容器、形狀、字級、選取方式（docs/DEVELOPMENT.md「開場一致性」）。
 * - 起床、入睡：點整列打開 MD3 時間選擇器；時間在右邊（titleMedium、primary，和「我的 → 作息」一樣）。
 * - 前置圖示讓兩列的文字和「不想回答」的單選按鈕對齊（leading 一律 24dp）。
 * - 選了「不想回答」時，時間兩列停用。
 */
@Composable
private fun TimesGroup(wake: String, bed: String, noAnswer: Boolean, onOpen: (String) -> Unit, onNoAnswer: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val colors = ListItemDefaults.segmentedColors(containerColor = cs.surfaceContainer)
    val rows = listOf(Triple("wake", R.string.wake, R.drawable.ms_wb_sunny), Triple("bed", R.string.bed, R.drawable.ms_bedtime))
    Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
        rows.forEachIndexed { k, (key, label, icon) ->
            ControlListItem(
                shapes = ListItemDefaults.segmentedShapes(k, rows.size + 1),
                control = { Sym(icon) },
                onClick = { onOpen(key) },
                enabled = !noAnswer,
                trailingContent = {
                    Text(
                        if (key == "wake") wake else bed,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (noAnswer) Color.Unspecified else cs.primary,
                    )
                },
                colors = colors,
            ) { Text(stringResource(label)) }
        }
        ControlListItem(
            shapes = ListItemDefaults.segmentedShapes(rows.size, rows.size + 1),
            modifier = Modifier.semantics { role = Role.RadioButton },
            control = { RadioButton(selected = noAnswer, onClick = null) },
            selected = noAnswer,
            onClick = onNoAnswer,
            colors = colors,
        ) { Text(stringResource(R.string.no_answer)) }
    }
}

/**
 * N4R。兩張卡的右下角各有一組類別圖示（docs/DEVELOPMENT.md「類別圖示」，Prob06-2）：
 * 「你已经做得不错的」＝評估結果的植物圖示（Cookie4Sided），「最值得先做的一件事」＝那件事的類別。
 * [marksOn] 之前先藏著：最後一題的「下一步」會飛進「最值得先做的一件事」的角落（M2），到了才換成卡片自己的圖示，
 * 另一張晚 60ms 出現。[onStepCard] 回報那張卡的位置。
 */
@Composable
private fun StepResult(result: Assessment.Result?, showAll: Boolean, marksOn: Boolean, onStepCard: (LayoutCoordinates) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val stepA by animateFloatAsState(if (marksOn) 1f else 0f, motion.fastEffectsSpec(), label = "stepMark")
    val goodsA by animateFloatAsState(if (marksOn) 1f else 0f, tween(200, 60, ExpressiveDefaultEffects), label = "goodsMark")
    val goodsS by animateFloatAsState(if (marksOn) 1f else 0.8f, motion.defaultSpatialSpec(), label = "goodsMarkScale")
    Headline(stringResource(R.string.n4r_title), top = 16)
    Gap(16.dp)
    if (result != null) {
        if (result.goods.isNotEmpty()) {
            Card(Modifier.fillMaxWidth()) {
                Box(Modifier.fillMaxWidth()) {
                    CardMark(quizShape(null), Assessment.resultIcon(result.level), alpha = goodsA, scale = goodsS)
                    Column(Modifier.padding(16.dp)) {
                        Text(stringResource(R.string.n4r_goods), style = MaterialTheme.typography.titleMedium)
                        Gap(8.dp)
                        result.goods.forEach { Bullet(stringResource(it)) }
                    }
                }
            }
            Gap(12.dp)
        }
        Card(
            Modifier.fillMaxWidth().onGloballyPositioned(onStepCard),
            colors = CardDefaults.cardColors(containerColor = cs.primaryContainer),
        ) {
            Box(Modifier.fillMaxWidth()) {
                CardMark(quizShape(result.stepCat), Assessment.catIcon(result.stepCat), alpha = stepA)
                Column(Modifier.padding(16.dp)) {
                    Text(stringResource(R.string.n4r_step), style = MaterialTheme.typography.titleMedium)
                    Gap(8.dp)
                    Text(stringResource(result.step), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        // 第一條已經在「最值得先做的一件事」，不再重複
        if (showAll) {
            result.tips.drop(1).forEach {
                OutlinedCard(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                    Text(stringResource(it), Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
    Gap(16.dp)
    Text(stringResource(R.string.n4r_note), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
}

/** N5 的四列：圖示徽章（前三個和 2 周回顾同一組）＋文字 */
private val VALUE_ROWS = listOf(
    R.drawable.ms_dentistry to R.string.n5_1,
    R.drawable.ms_water_drop to R.string.n5_2,
    R.drawable.ms_cake to R.string.n5_3,
    R.drawable.ms_chat_bubble to R.string.n5_4, // 你知道吗：牙齿会悄悄告诉你一个小秘密
)

/** 四列錯開出現的起點（M4）：舊頁淡出 150ms、新頁再過 60ms */
private const val ROWS_AT_MS = 210

/**
 * 「你的第一件事」對應哪一列（標亮）：甜的三題 → 第三列；睡前、熬夜、继续保持（今晚刷完只喝白开水）→ 第二列；怎麼刷牙 → 第一列。
 * 牙线（C2）、含氟牙膏（C3）四列都沒講到，不標（docs/DEVELOPMENT.md 待確認）。
 */
private fun firstRow(r: Assessment.Result?): Int? = when {
    r == null -> null
    r.stepId == null -> 1
    else -> when (r.stepId) {
        "S1", "S2", "S3" -> 2
        "N1", "R1" -> 1
        "C1" -> 0
        else -> null
    }
}

/**
 * N5「我会这样陪你」（M4）。標題下接一句「你的第一件事：…」，接上剛按的「好，就从这件事开始」，對應的那一列用 primaryContainer 標亮。
 * 編號換成圖示徽章（四項是並列的，沒有先後）。四列進頁後 210ms 起每列晚 60ms 出現（淡入＋往上 8dp，徽章 0.6→1），不撒花。
 * 下半頁是桌面圖示旅程（[Journey]）。沒有評估結果（不同意小測、或一題都沒答）時沒有「你的第一件事」，也不標亮。
 */
@Composable
private fun StepValues(result: Assessment.Result?, reduced: Boolean) {
    val cs = MaterialTheme.colorScheme
    var go by remember { mutableStateOf(reduced) }
    LaunchedEffect(Unit) { go = true }
    Headline(stringResource(R.string.n5_title), top = 24)
    if (result != null) {
        Gap(12.dp)
        Text(
            stringResource(R.string.n5_first, stringResource(result.step)),
            style = MaterialTheme.typography.bodyLarge,
            color = cs.onSurfaceVariant,
        )
    }
    Gap(16.dp)
    val hl = firstRow(result)
    VALUE_ROWS.forEachIndexed { k, (icon, text) ->
        val at = ROWS_AT_MS + STAGGER_MS * k
        val a by animateFloatAsState(if (go) 1f else 0f, if (reduced) snap() else tween(200, at, ExpressiveDefaultEffects), label = "rowA$k")
        val y by animateFloatAsState(if (go) 0f else 8f, if (reduced) snap() else tween(500, at, ExpressiveDefaultSpatial), label = "rowY$k")
        val bs by animateFloatAsState(if (go) 1f else 0.6f, if (reduced) snap() else tween(500, at, ExpressiveDefaultSpatial), label = "rowBadge$k")
        val on = k == hl
        ListItem(
            headlineContent = { Text(stringResource(text), fontWeight = if (on) FontWeight.Medium else null) },
            modifier = Modifier
                .padding(bottom = 4.dp)
                .graphicsLayer {
                    alpha = a
                    translationY = y * density
                }
                .clip(MaterialTheme.shapes.large),
            leadingContent = {
                Box(
                    Modifier.size(40.dp).graphicsLayer {
                        scaleX = bs
                        scaleY = bs
                    }.clip(CircleShape).background(if (on) cs.surface else cs.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Sym(icon, Modifier.size(24.dp), tint = if (on) cs.primary else cs.onSecondaryContainer)
                }
            },
            colors = ListItemDefaults.colors(
                containerColor = if (on) cs.primaryContainer else Color.Transparent,
                headlineColor = if (on) cs.onPrimaryContainer else cs.onSurface,
            ),
        )
    }
    Journey(reduced)
}

/** 動效 M3（Figma motion 頁 M3、M4）：從進 N5 那一刻算 */
private const val DROP_AT_MS = 450
private const val DROP_MS = 650 // expressive slow spatial
private const val JOURNEY_NEXT_AT_MS = 1100
private const val STAGGER_MS = 60
private val JOURNEY_TILE = 64.dp

/**
 * N5 下半頁：桌面圖示旅程（docs/DEVELOPMENT.md「桌面圖示旅程」；連續記錄 7／14／30 天換桌面圖示，LauncherIcon.kt）。
 * 第一格＝現在的預設圖示：牙冠從格子上方的天空掉下來，落在大地上（動效 M3）。slow spatial 會微微過衝再回到地面，有份量但不彈跳、不震畫面；
 * 大地的圖層在牙冠上面，所以落地後就是「根植於大地」的預設圖示。
 * 後三格只賣關子（Prob12）：同樣大小、同樣形狀的空格，中間一個問號，不寫天數，也不出現之後的圖示（換的那天才揭曉）。晚一點、每格晚 60ms 淡入。
 * 只在開場看一次；關閉動畫時直接是落地後的樣子。圖是裝飾，讀屏只讀標題和第一格的「现在」。
 */
@Composable
private fun Journey(reduced: Boolean) {
    val cs = MaterialTheme.colorScheme
    var go by remember { mutableStateOf(reduced) }
    LaunchedEffect(Unit) { go = true }
    val shape = MaterialTheme.shapes.large
    val firstA by animateFloatAsState(if (go) 1f else 0f, if (reduced) snap() else tween(200, DROP_AT_MS, ExpressiveDefaultEffects), label = "journeyA")
    val crownY by animateFloatAsState(if (go) 0f else -JOURNEY_TILE.value, if (reduced) snap() else tween(DROP_MS, DROP_AT_MS, ExpressiveSlowSpatial), label = "crownY")
    val crownA by animateFloatAsState(if (go) 1f else 0f, if (reduced) snap() else tween(150, DROP_AT_MS, LinearEasing), label = "crownA")
    Text(
        stringResource(R.string.journey_title),
        Modifier.padding(top = 24.dp, bottom = 12.dp).alpha(firstA),
        style = MaterialTheme.typography.titleSmall,
        color = cs.primary,
    )
    val stages = LauncherIcon.Stage.entries
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        stages.forEachIndexed { k, st ->
            val at = JOURNEY_NEXT_AT_MS + STAGGER_MS * k
            val a by animateFloatAsState(if (go) 1f else 0f, if (reduced) snap() else tween(200, at, ExpressiveDefaultEffects), label = "tileA$k")
            val sc by animateFloatAsState(if (go) 1f else 0.9f, if (reduced) snap() else tween(500, at, ExpressiveDefaultSpatial), label = "tileS$k")
            val tileA = if (k == 0) firstA else a
            Column(
                Modifier.graphicsLayer {
                    alpha = tileA
                    if (k > 0) {
                        scaleX = sc
                        scaleY = sc
                    }
                },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                when (st) {
                    LauncherIcon.Stage.DEFAULT -> IconArt(R.drawable.ic_launcher_background, JOURNEY_TILE, shape) { layer ->
                        Image(
                            painterResource(R.drawable.brand_crown), null,
                            Modifier.requiredSize(layer).graphicsLayer {
                                translationY = crownY * density
                                alpha = crownA
                            },
                        )
                        Image(painterResource(R.drawable.brand_earth), null, Modifier.requiredSize(layer))
                    }
                    else -> MysteryTile(shape)
                }
                if (st.fromDays == 0) {
                    Gap(6.dp)
                    Text(stringResource(R.string.journey_now), style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                }
            }
        }
    }
}

/** 還沒揭曉的那一格：surfaceContainerHighest 的空格＋問號（和 N1 冒出來的問號同一個符號，只代表「好奇」） */
@Composable
private fun MysteryTile(shape: Shape) {
    val cs = MaterialTheme.colorScheme
    Box(Modifier.size(JOURNEY_TILE).clip(shape).background(cs.surfaceContainerHighest), contentAlignment = Alignment.Center) {
        Sym(R.drawable.ms_question_mark, Modifier.size(28.dp), tint = cs.onSurfaceVariant)
    }
}

/** M2：結果頁「最值得先做的一件事」卡片的底邊（相對於開場的 Box），以及那張卡的類別圖示 */
private class Dock(val bottom: Float, val shape: RoundedPolygon, @DrawableRes val icon: Int)

/**
 * 單位大小的 MaterialShapes 放到 [size]、向左傾斜、移到 (left, top)。
 * 只拿來變換「畫出來的 Path」或把東西換算回單位座標：直接把 MaterialShapes 放大到螢幕像素再旋轉，
 * 浮點誤差會讓 RoundedPolygon 的「曲線要首尾相接」檢查失敗（Cookie6Sided、Sunny 等會當掉）。
 */
private fun placed(size: Float, left: Float, top: Float) = android.graphics.Matrix().apply {
    postScale(size, size)
    postRotate(ICON_ROTATE, size / 2, size / 2)
    postTranslate(left, top)
}

/**
 * 小測右下角的類別圖示 ↔「下一步」：同一個形狀（每一類一個形狀，docs/DEVELOPMENT.md「類別圖示」）。
 * 平常是右下角的形狀（primary-container、0.4），選了答案變形成按鈕的膠囊（不透明、按鈕的顏色），變好之後按鈕本身淡入、形狀藏起來。
 * 換題時膠囊變回下一類的形狀。離開小測時整組淡出（[present]），不在第一幀就消失。
 * [docking]（M2）：最後一題按「下一步」之後，膠囊縮小、變成那件事的形狀，飛進結果卡片的右下角，到了再換成卡片自己的圖示。
 * 系統移除動畫時直接切換。
 */
@Composable
private fun CatMorph(
    icon: Int,
    shape: RoundedPolygon,
    toButton: Boolean,
    filled: Boolean,
    w: Float,
    h: Float,
    btnTop: Float,
    btnH: Float,
    reduced: Boolean,
    buttonVisible: Boolean,
    onButtonVisible: (Boolean) -> Unit,
    present: Boolean,
    docking: Boolean,
    dock: Dock?,
    onDocked: () -> Unit,
    onDockDone: () -> Unit,
) {
    val density = LocalDensity.current
    val cs = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val d = density.density
    val size = ICON_SIZE * d
    val left = w - size - ICON_RIGHT * d
    val top = h - size - ICON_BOTTOM * d
    // 形狀和變形都在「背景圖示的單位座標」裡做（數值小、不會有上面說的誤差），畫的時候才套上 base
    val base = remember(w, h) { placed(size, left, top) }
    val inv = remember(base) { android.graphics.Matrix().also { base.invert(it) } }
    val canMorph = btnTop >= 0f && btnH > 0f
    val pill = remember(inv, btnTop, btnH) {
        if (!canMorph) null
        else {
            val pad = 16 * d + 0.5f // 左右照頁面的內距；往裡縮一點，按鈕蓋上去時不露邊
            RoundedPolygon.rectangle(
                width = w - pad * 2,
                height = btnH - 1f,
                rounding = CornerRounding((btnH - 1f) / 2),
                centerX = w / 2,
                centerY = btnTop + btnH / 2,
            ).transformed(inv)
        }
    }
    val morph = remember(shape, pill) { pill?.let { Morph(shape, it) } }
    val progress = remember { Animatable(if (toButton) 1f else 0f) }
    val spatial = motion.defaultSpatialSpec<Float>()
    LaunchedEffect(toButton, canMorph, docking) {
        if (docking) return@LaunchedEffect // 正在飛向卡片：不變回背景的形狀
        if (toButton && reduced) {
            progress.snapTo(1f)
            onButtonVisible(true)
        } else if (toButton && !canMorph) {
            onButtonVisible(false) // 還沒量到按鈕的位置：等下一次（量到了這個 effect 會重跑）
        } else if (toButton) {
            onButtonVisible(false)
            launch {
                progress.animateTo(1f, spatial)
            }
            delay(280) // 形狀變得差不多是膠囊了，按鈕本身淡入
            onButtonVisible(true)
        } else {
            onButtonVisible(false)
            if (reduced) progress.snapTo(0f) else progress.animateTo(0f, spatial)
        }
    }
    val presence by animateFloatAsState(
        if (present) 1f else 0f,
        if (reduced) snap() else tween(PAGE_EXIT_MS.toInt(), easing = if (present) EmphasizedDecelerate else EmphasizedAccelerate),
        label = "catPresence",
    )
    val btnColor = if (filled) cs.primary else cs.secondaryContainer
    val bgColor = cs.primaryContainer.copy(alpha = 0.4f)
    val path = remember { android.graphics.Path() }

    // ---- M2：飛進卡片角落 ----
    val dockP = remember { Animatable(0f) }
    val moverA = remember { Animatable(1f) }
    val markSize = MARK_SIZE.value * d
    val startIsPill = remember(docking) { pill != null && progress.value > 0.5f }
    val dockPoly = remember(dock?.bottom, dock?.shape, inv) {
        dock?.let {
            val m = placed(markSize, w - markSize, it.bottom - markSize + MARK_BLEED.value * d)
            m.postConcat(inv) // 卡片角落的位置換算成背景圖示的單位座標（兩邊一樣傾斜，旋轉互相抵消）
            it.shape.transformed(m)
        }
    }
    val dockMorph = remember(startIsPill, dockPoly) { dockPoly?.let { Morph(if (startIsPill && pill != null) pill else shape, it) } }
    LaunchedEffect(docking, dockPoly != null) {
        if (!docking) {
            dockP.snapTo(0f)
            moverA.snapTo(1f)
            return@LaunchedEffect
        }
        if (dockPoly == null) return@LaunchedEffect // 還沒量到卡片：先停在原地
        delay(PAGE_EXIT_MS) // 舊頁先淡出（M2：150ms 起才開始飛）
        dockP.animateTo(1f, motion.slowSpatialSpec())
        onDocked() // 卡片自己的圖示開始淡入，飛的那組同時淡出
        moverA.animateTo(0f, motion.fastEffectsSpec())
        onDockDone()
    }
    if (docking) {
        if (moverA.value > 0f) {
            Canvas(Modifier.fillMaxSize()) {
                val t = dockP.value
                val outline = dockMorph?.toPath(t.coerceIn(-0.1f, 1.1f), path)
                    ?: (if (startIsPill && pill != null) pill else shape).toPath(path)
                outline.transform(base)
                val c = lerp(if (startIsPill) btnColor else bgColor, cs.onPrimaryContainer.copy(alpha = MARK_SHAPE_ALPHA), t.coerceIn(0f, 1f))
                drawPath(outline.asComposePath(), c, alpha = moverA.value)
            }
        }
        if (dock != null) {
            // 圖示在後半段才淡入，停在卡片圖示的位置（同一個 CategoryMark，只是不畫形狀）
            CategoryMark(
                dock.shape, dock.icon, MARK_SIZE, Color.Transparent, cs.onPrimaryContainer.copy(alpha = MARK_ICON_ALPHA),
                Modifier.offset(
                    x = with(density) { (w - markSize).toDp() },
                    y = with(density) { (dock.bottom - markSize).toDp() } + MARK_BLEED,
                ),
                alpha = ((dockP.value - 0.5f) / 0.5f).coerceIn(0f, 1f) * moverA.value,
            )
        }
        return
    }

    val p = progress.value
    val hideShape = toButton && p >= 0.999f && buttonVisible
    if (!hideShape && presence > 0f) {
        Canvas(Modifier.fillMaxSize()) {
            val outline = morph?.toPath(p.coerceIn(-0.1f, 1.1f), path) ?: shape.toPath(path)
            outline.transform(base)
            val c = lerp(bgColor, btnColor, (if (morph == null) 0f else p).coerceIn(0f, 1f))
            drawPath(outline.asComposePath(), c, alpha = presence)
        }
    }
    // 圖示：320dp 的方框、向左傾斜 15°；往左上偏一點，露在按鈕上方。變成按鈕時先淡出、縮小
    val iconA by animateFloatAsState(if (toButton) 0f else 1f, if (reduced) snap() else motion.fastEffectsSpec(), label = "catIcon")
    val iconS by animateFloatAsState(if (toButton) 0.6f else 1f, if (reduced) snap() else motion.fastSpatialSpec(), label = "catIconScale")
    Box(
        Modifier.offset(x = with(density) { left.toDp() }, y = with(density) { top.toDp() }).size(ICON_SIZE.dp).rotate(ICON_ROTATE),
    ) {
        AnimatedContent(icon, Modifier.offset(x = (ICON_SIZE * 0.45f - 60).dp, y = (ICON_SIZE * 0.4f - 60).dp), label = "catIconSwap",
            transitionSpec = { fadeIn(tween(if (reduced) 0 else 300, easing = EmphasizedDecelerate)) togetherWith fadeOut(snap()) }) { id ->
            Sym(id, Modifier.size(120.dp).scale(iconS).alpha(iconA * 0.4f * presence), tint = cs.onPrimaryContainer)
        }
    }
}
