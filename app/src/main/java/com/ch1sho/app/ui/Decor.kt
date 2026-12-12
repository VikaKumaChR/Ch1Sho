@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.ch1sho.app.ui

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
 * 首頁和「我的」的區段用同一個樣式，同一層的東西長得一樣（MD3 spacing：Similar elements should have the same spacing and sizing）。
 */
@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier) = Text(
    text,
    modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp).semantics { heading() },
    style = MaterialTheme.typography.titleSmall,
    color = MaterialTheme.colorScheme.primary,
)

/** 徽章：MaterialShapes 的 Cookie9Sided（邊緣圓潤的扇貝形，不用 Burst 那類尖角的），上面一個 Material Symbol */
private val BADGE = 52.dp
private val BADGE_BLEED = 8.dp // 往左、往下推出卡片，讓卡片的圓角切掉一角，看起來是「墊在角落」
private val LEAD_COL = 56.dp // 前置圖示或徽章那一欄：16 + 24 + 16，文字從這裡開始

@Composable
private fun CornerBadge(@DrawableRes icon: Int, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    Box(
        modifier.size(BADGE).clip(MaterialShapes.Cookie9Sided.toShape()).background(cs.secondaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        // 圖示放在露出來的那一塊的中間（徽章被切掉的是左下角）
        Sym(icon, Modifier.offset(x = BADGE_BLEED / 2, y = -BADGE_BLEED / 2).size(20.dp), tint = cs.onSecondaryContainer)
    }
}

/**
 * 卡片裝飾規格（README「卡片裝飾」）：
 * - [leading]：標題前的引導圖示（24dp，onSurfaceVariant），說「這張卡是什麼」，例如须知＝info。
 * - [badge]：左下角的 Cookie9Sided 徽章（secondaryContainer），上面的圖示說「卡片內容講什麼」。
 *   徽章只在左邊那一欄，不墊在文字底下（MD3 cards：不建議把文字疊在圖上）。
 * - 同一張卡的前置圖示和徽章圖示不能講同一件事；會重複時只留一個。
 * - 圖示都是裝飾（contentDescription＝null），讀屏只讀文字。
 */
@Composable
fun DecoratedCard(
    modifier: Modifier = Modifier,
    @DrawableRes leading: Int? = null,
    @DrawableRes badge: Int? = null,
    outlined: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    // 前置圖示在左上、徽章在左下：兩個都有時，卡片至少要放得下兩個，不讓它們疊在一起
    val minH = when {
        leading != null && badge != null -> 16.dp + 24.dp + 8.dp + (BADGE - BADGE_BLEED)
        badge != null -> 16.dp + (BADGE - BADGE_BLEED)
        else -> 0.dp
    }
    val inner: @Composable ColumnScope.() -> Unit = {
        Box(Modifier.fillMaxWidth().heightIn(min = minH)) {
            if (badge != null) CornerBadge(badge, Modifier.align(Alignment.BottomStart).offset(x = -BADGE_BLEED, y = BADGE_BLEED))
            Row(Modifier.fillMaxWidth().padding(start = if (leading != null) 16.dp else if (badge != null) LEAD_COL else 16.dp, top = 16.dp, end = 16.dp, bottom = 16.dp)) {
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
