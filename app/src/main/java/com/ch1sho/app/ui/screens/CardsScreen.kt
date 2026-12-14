@file:OptIn(ExperimentalMaterial3Api::class)

package com.ch1sho.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.ch1sho.app.R
import com.ch1sho.app.data.AppData
import com.ch1sho.app.data.Card
import com.ch1sho.app.data.Cards
import com.ch1sho.app.data.Collection
import com.ch1sho.app.data.Sources
import com.ch1sho.app.ui.AppActions
import com.ch1sho.app.ui.BlockTonal
import com.ch1sho.app.ui.DecoratedCard
import com.ch1sho.app.ui.cardShape
import com.ch1sho.app.ui.Gap
import com.ch1sho.app.ui.Sheet
import com.ch1sho.app.ui.SheetTitle
import com.ch1sho.app.ui.Sym

/**
 * 卡冊（小程式 pages/cards）：只列出已經完整解鎖的「你知道吗」；還沒解鎖的不顯示、也不提示怎麼解鎖。
 * 從「我的」進來。收集數量只在「我的」的卡冊入口顯示，分頁標籤不再重複。出處只在這裡（點開某張卡才看得到）。
 * 第二層的頁面，不放一週進度的水波（docs/DEVELOPMENT.md「水波的使用範圍」）。
 */
@Composable
fun CardsScreen(d: AppData, now: Long, app: AppActions) {
    val got = Collection.collected(d, now)
    val all = Cards.ALL.values.filter { it.id in got }
    var active by rememberSaveable { mutableStateOf(Cards.CATS.first()) }
    var detail by rememberSaveable { mutableStateOf<String?>(null) }
    val list = all.filter { it.cat == active }
    val cs = MaterialTheme.colorScheme

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(stringResource(R.string.cards_title)) },
            navigationIcon = {
                IconButton({ app.nav.popBackStack() }) { Sym(R.drawable.ms_arrow_back, contentDescription = stringResource(R.string.back)) }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        )
        // MD3 primary tabs。「牙医在想什么」放不進四等分的固定分頁（會折成兩行），照 MD3 改用可捲動的分頁，標籤保持一行
        PrimaryScrollableTabRow(selectedTabIndex = Cards.CATS.indexOf(active), containerColor = Color.Transparent, edgePadding = 0.dp) {
            Cards.CATS.forEach { cat ->
                Tab(selected = cat == active, onClick = { active = cat }, text = { Text(stringResource(Cards.catLabel(cat))) })
            }
        }
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 類別圖示：右下角，形狀＝分類、圖示＝這張卡的主題；沒有前置圖示——兩個都放會講同一件事（docs/DEVELOPMENT.md「類別圖示」，Prob10）
            list.forEach { c ->
                DecoratedCard(mark = cardShape(c.cat) to Cards.badge(c.id), outlined = true, onClick = { detail = c.id }) {
                    Text(stringResource(c.title), style = MaterialTheme.typography.titleMedium)
                    Gap(4.dp)
                    Text(stringResource(c.question), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                }
            }
            if (list.isEmpty()) {
                Text(stringResource(R.string.cards_empty), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
            }
        }
    }

    detail?.let { id -> Cards.ALL[id]?.let { CardSheet(it) { detail = null } } }
}

@Composable
private fun CardSheet(c: Card, onClose: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    var sources by rememberSaveable { mutableStateOf(false) }
    Sheet(onClose) {
        Text(stringResource(R.string.card_label, stringResource(Cards.catLabel(c.cat))), style = MaterialTheme.typography.labelLarge, color = cs.primary)
        Gap(8.dp)
        SheetTitle(stringResource(c.title))
        Gap(8.dp)
        Text(stringResource(c.question), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
        Gap(12.dp)
        Text(stringArrayResource(c.parts).joinToString(""), style = MaterialTheme.typography.bodyLarge)
        SourceLine(c.sources) { sources = true }
        Column(Modifier.padding(top = 12.dp)) {
            Text(stringResource(R.string.today_try), style = MaterialTheme.typography.labelLarge, color = cs.primary)
            Text(stringResource(c.tip), style = MaterialTheme.typography.bodyMedium)
        }
        c.extra?.let {
            Text(stringResource(it), Modifier.padding(top = 12.dp), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
        }
        Gap(16.dp)
        BlockTonal(stringResource(R.string.close), onClose)
    }
    if (sources) SourceSheet(c.sources) { sources = false }
}

/** 內文只顯示「来源：国家卫生健康委 · 2026」（重複的合併）；點一下打開來源面板 */
@Composable
private fun SourceLine(ids: List<String>, onOpen: () -> Unit) {
    val items = ids.mapNotNull { Sources.ALL[it] }.map { stringResource(R.string.source_item, stringResource(it.org), it.year) }.distinct()
    if (items.isEmpty()) return
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp).clickable(onClick = onOpen).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.source_short, items.joinToString(stringResource(R.string.source_join))),
            Modifier.weight(1f, fill = false),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Sym(R.drawable.ms_chevron_right, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** 完整出處：同一份文件合併，列出用到的章節和摘要。連結用「复制链接」（和小程式一樣，不在 App 裡開網頁） */
@Composable
private fun SourceSheet(ids: List<String>, onClose: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val context = LocalContext.current
    val list = ids.mapNotNull { Sources.ALL[it] }
    val groups = list.groupBy { it.doc }.values
    Sheet(onClose) {
        SheetTitle(stringResource(R.string.source_title))
        Gap(8.dp)
        groups.forEach { g ->
            val s = g.first()
            Column(Modifier.padding(bottom = 12.dp)) {
                Text(stringResource(R.string.source_group, stringResource(s.org), s.year, stringResource(s.region)), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(s.doc), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                g.distinctBy { it.summary }.forEach { it ->
                    val part = stringResource(R.string.source_part, stringResource(it.part))
                    val summary = stringResource(it.summary)
                    Text(
                        buildAnnotatedString {
                            withStyle(SpanStyle(color = cs.onSurfaceVariant)) { append(part) }
                            append(summary)
                        },
                        Modifier.padding(top = 4.dp),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                TextButton({
                    val cm = context.getSystemService(ClipboardManager::class.java)
                    cm?.setPrimaryClip(ClipData.newPlainText(context.getString(s.doc), s.url))
                    // Android 13 起系統自己會提示已複製；更早的版本沒有提示，用一個 Toast 代替（對應微信 setClipboardData 自帶的提示）
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                        Toast.makeText(context, R.string.copied, Toast.LENGTH_SHORT).show()
                    }
                }) {
                    Sym(R.drawable.ms_content_copy, Modifier.size(18.dp))
                    Text(stringResource(R.string.copy_link), Modifier.padding(start = 8.dp))
                }
            }
        }
        Gap(16.dp)
        BlockTonal(stringResource(R.string.close), onClose)
    }
}
