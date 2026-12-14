@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.ch1sho.app.ui

import androidx.graphics.shapes.RoundedPolygon
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.Image
import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemColors
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * 區段標題（首頁、我的共用）：titleSmall、primary，左邊 16dp。
 * 首頁和「我的」的區段用同一個樣式，同一層的東西長得一樣（MD3 spacing：相似的元素用一樣的間距和尺寸）。
 */
@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) = Text(
    text,
    modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp).semantics { heading() },
    style = MaterialTheme.typography.titleSmall,
    color = MaterialTheme.colorScheme.primary,
)

/**
 * 專案裡唯一的「有核取方塊或單選按鈕的列」（docs/DEVELOPMENT.md「清單與核取」）：M3 Expressive SegmentedListItem。
 * - 左右內距照 ListItem 預設的 16dp（ListItemDefaults.ContentPadding），選取時只換容器色、位置不變。
 * - [control] 只顯示狀態（Checkbox／RadioButton 的 onClick＝null，一律 24dp），點擊交給整列：觸控範圍是整列。
 * - [checked]＝核取（官方 checked 版本，讀屏是可切換的）；[selected]＝單選（官方 selected 版本）；都沒有＝一般可點的列（例如作息的時間列）。
 * Prob08：表單裡原本另外用 ListItem＋左右內距 0，勾了以後出現已選取的色塊，核取方塊就貼在色塊邊上。現在只剩這一種寫法。
 */
@Composable
fun ControlListItem(
    shapes: ListItemShapes,
    modifier: Modifier = Modifier,
    control: (@Composable () -> Unit)? = null,
    checked: Boolean? = null,
    selected: Boolean? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    colors: ListItemColors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    supportingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    when {
        onClick != null && checked != null -> SegmentedListItem(
            checked = checked,
            onCheckedChange = { onClick() },
            shapes = shapes,
            modifier = modifier,
            enabled = enabled,
            leadingContent = control,
            trailingContent = trailingContent,
            supportingContent = supportingContent,
            colors = colors,
            content = content,
        )
        onClick != null && selected != null -> SegmentedListItem(
            selected = selected,
            onClick = onClick,
            shapes = shapes,
            modifier = modifier,
            enabled = enabled,
            leadingContent = control,
            trailingContent = trailingContent,
            supportingContent = supportingContent,
            colors = colors,
            content = content,
        )
        onClick != null -> SegmentedListItem(
            onClick = onClick,
            shapes = shapes,
            modifier = modifier,
            enabled = enabled,
            leadingContent = control,
            trailingContent = trailingContent,
            supportingContent = supportingContent,
            colors = colors,
            content = content,
        )
        else -> SegmentedListItem(
            shapes = shapes,
            modifier = modifier,
            enabled = enabled,
            leadingContent = control,
            trailingContent = trailingContent,
            supportingContent = supportingContent,
            colors = colors,
            content = content,
        )
    }
}

/**
 * 桌面圖示的圖（開場的品牌圖、N5 的桌面圖示旅程）：自適應圖示的背景＋前景兩層。
 * 圖層是 108dp、中間 72dp＝1024 的原圖，所以放大 1.5 倍讓原圖剛好是 [size]，外圍切掉；圓角用 MD3 的形狀 token。
 * 只用現有的圖示資源（tools/gen_icon.py 從 IconResource 的 SVG 轉的），不另外畫。圖是裝飾，讀屏不讀。
 */
@Composable
fun IconArt(
    @DrawableRes background: Int,
    size: Dp,
    shape: Shape,
    modifier: Modifier = Modifier,
    foreground: @Composable BoxScope.(layer: Dp) -> Unit,
) {
    val layer = size * 1.5f
    Box(modifier.size(size).clip(shape), contentAlignment = Alignment.Center) {
        Image(painterResource(background), null, Modifier.requiredSize(layer))
        foreground(layer)
    }
}

/** 類別圖示整組向左傾斜的角度（和開場原本的類別圖示一樣） */
const val MARK_TILT = -15f

/** 卡片上的類別圖示：72dp，往右、往下推出 16dp，讓卡片的圓角切掉一塊（docs/DEVELOPMENT.md「類別圖示」） */
val MARK_SIZE = 72.dp
val MARK_BLEED = 16.dp

/** 類別圖示的形狀：只用邊緣圓潤的 MaterialShapes（不用 Burst、Boom、VerySunny、SoftBurst 這類尖角的）。開場小測的類別 */
fun quizShape(cat: String?): RoundedPolygon = when (cat) {
    "sugar" -> MaterialShapes.Cookie6Sided
    "night" -> MaterialShapes.Sunny // Sample01 的形狀
    "clean" -> MaterialShapes.Cookie9Sided
    "rhythm" -> MaterialShapes.Clover4Leaf
    "you" -> MaterialShapes.Puffy
    else -> MaterialShapes.Cookie4Sided // 評估結果（開場原本的形狀）
}

/** 卡冊的分類 */
fun cardShape(cat: String): RoundedPolygon = when (cat) {
    "teeth" -> MaterialShapes.Cookie7Sided
    "history" -> MaterialShapes.Clover8Leaf
    "dentist" -> MaterialShapes.PuffyDiamond
    else -> MaterialShapes.Cookie12Sided // 护理工具
}

/**
 * 一組類別圖示（docs/DEVELOPMENT.md「類別圖示」，Prob10）：形狀和圖示是一組，一起向左傾斜 15°、一起半透明。
 * 圖示在形狀裡偏左上（中心在 0.45、0.4），露在卡片圓角沒切掉的那一塊。顏色由呼叫的地方給（卡片上＝內容色的 10%／36%）。
 * 是裝飾，讀屏不讀。
 */
@Composable
fun CategoryMark(
    shape: RoundedPolygon,
    @DrawableRes icon: Int,
    size: Dp,
    shapeColor: Color,
    iconColor: Color,
    modifier: Modifier = Modifier,
    alpha: Float = 1f,
    scale: Float = 1f,
) {
    val iconSize = size * 0.375f
    Box(
        modifier.size(size).graphicsLayer {
            rotationZ = MARK_TILT
            this.alpha = alpha
            scaleX = scale
            scaleY = scale
        },
    ) {
        Box(Modifier.matchParentSize().background(shapeColor, shape.toShape()))
        Sym(icon, Modifier.offset(x = size * 0.45f - iconSize / 2, y = size * 0.4f - iconSize / 2).size(iconSize), tint = iconColor)
    }
}

/** 卡片上的類別圖示：右下角、往外推出 [MARK_BLEED]，顏色跟著卡片的內容色（形狀 10%、圖示 36%） */
@Composable
fun BoxScope.CardMark(shape: RoundedPolygon, @DrawableRes icon: Int, modifier: Modifier = Modifier, alpha: Float = 1f, scale: Float = 1f) {
    val content = LocalContentColor.current
    CategoryMark(
        shape, icon, MARK_SIZE, content.copy(alpha = MARK_SHAPE_ALPHA), content.copy(alpha = MARK_ICON_ALPHA),
        modifier.align(Alignment.BottomEnd).offset(x = MARK_BLEED, y = MARK_BLEED), alpha, scale,
    )
}

/** 卡片上的類別圖示顏色：內容色的 10%（形狀）和 36%（圖示） */
const val MARK_SHAPE_ALPHA = 0.10f
const val MARK_ICON_ALPHA = 0.36f

/**
 * 卡片裝飾規格（docs/DEVELOPMENT.md「類別圖示」）：
 * - [leading]：標題前的引導圖示（24dp，onSurfaceVariant），說「這張卡是什麼」，例如须知＝info。
 * - [mark]：右下角的類別圖示（形狀＋圖示），說「內容講什麼」；在文字下面那一層，不碰到文字的起點。
 * - 同一張卡的前置圖示和類別圖示不能講同一件事；會重複時只留一個。
 */
@Composable
fun DecoratedCard(
    modifier: Modifier = Modifier,
    @DrawableRes leading: Int? = null,
    mark: Pair<RoundedPolygon, Int>? = null,
    outlined: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val inner: @Composable ColumnScope.() -> Unit = {
        Box(Modifier.fillMaxWidth().heightIn(min = if (mark != null) MARK_SIZE - MARK_BLEED + 16.dp else 0.dp)) {
            if (mark != null) CardMark(mark.first, mark.second)
            Row(Modifier.fillMaxWidth().padding(16.dp)) {
                if (leading != null) Sym(leading, Modifier.padding(end = 16.dp).size(24.dp), tint = cs.onSurfaceVariant)
                Column(Modifier.weight(1f), content = content)
            }
        }
    }
    when {
        outlined && onClick != null -> OutlinedCard(onClick, modifier.fillMaxWidth(), content = inner)
        outlined -> OutlinedCard(modifier.fillMaxWidth(), content = inner)
        onClick != null -> Card(onClick, modifier.fillMaxWidth(), content = inner)
        else -> Card(modifier.fillMaxWidth(), content = inner)
    }
}
