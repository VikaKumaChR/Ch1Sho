// 主題色票：和小程式（Widget/tools/gen-themes.mjs）同一個種子色、同一個 MCU 版本（0.4.0）和同一種配色方案，
// 所以 Android 和小程式的顏色完全一樣。
// - 首頁（今天完成幾輪）：SchemeTonalSpot、contrast 0。s0 土壤棕／s1 麥稈金（小程式第三輪的提案色）／s2 新芽黃綠／s3 溫暖綠／s4 薄荷綠（3 輪且熬夜）
// - 開場（OOBE）：SchemeFidelity、contrast 0。gray 中性灰／good 黃綠／watch 黃／risk 茶棕
// 首頁另外產生同一組種子色的深色版（StageSchemesDark）：只給睡前和熬夜後護理的計時頁用（docs/DEVELOPMENT.md「刷牙計時 → 睡前的深色版」）。
// 其他頁面仍只有淺色（深色主題列在 docs/DEVELOPMENT.md 待確認）。
// 用法：cd tools && npm install && npm run gen:colors
import { writeFileSync } from 'node:fs';
import {
  Hct, argbFromHex, hexFromArgb, SchemeTonalSpot, SchemeFidelity, MaterialDynamicColors,
} from '@material/material-color-utilities';

const STAGE_SEEDS = [
  { id: 'S0', name: '土壤棕（0 轮）', hex: '#8B5A2B' },
  { id: 'S1', name: '麦秆金（1 轮，小程序第三轮的提案色）', hex: '#8C6A27' },
  { id: 'S2', name: '新芽黄绿（2 轮）', hex: '#807A35' },
  { id: 'S3', name: '温暖绿（3 轮）', hex: '#5B8C32' },
  { id: 'S4', name: '薄荷绿（3 轮且熬夜）', hex: '#3EB489' },
];
const OOBE_SEEDS = [
  { id: 'Gray', name: '中性灰（还没有答案）', hex: '#8C8C8C' },
  { id: 'Good', name: '黄绿（习惯良好；同首页 s2 的种子色）', hex: '#807A35' },
  { id: 'Watch', name: '黄（值得留意）', hex: '#E5B635' },
  { id: 'Risk', name: '茶棕（需要多照顾；同首页 s0 的种子色）', hex: '#8B5A2B' },
];

// Compose lightColorScheme 的參數名＝MCU MaterialDynamicColors 的方法名
const ROLES = [
  'primary', 'onPrimary', 'primaryContainer', 'onPrimaryContainer', 'inversePrimary',
  'secondary', 'onSecondary', 'secondaryContainer', 'onSecondaryContainer',
  'tertiary', 'onTertiary', 'tertiaryContainer', 'onTertiaryContainer',
  'background', 'onBackground', 'surface', 'onSurface', 'surfaceVariant', 'onSurfaceVariant',
  'surfaceTint', 'inverseSurface', 'inverseOnSurface',
  'error', 'onError', 'errorContainer', 'onErrorContainer',
  'outline', 'outlineVariant', 'scrim',
  'surfaceBright', 'surfaceContainer', 'surfaceContainerHigh', 'surfaceContainerHighest',
  'surfaceContainerLow', 'surfaceContainerLowest', 'surfaceDim',
  'primaryFixed', 'primaryFixedDim', 'onPrimaryFixed', 'onPrimaryFixedVariant',
  'secondaryFixed', 'secondaryFixedDim', 'onSecondaryFixed', 'onSecondaryFixedVariant',
  'tertiaryFixed', 'tertiaryFixedDim', 'onTertiaryFixed', 'onTertiaryFixedVariant',
];

const mdc = new MaterialDynamicColors();
const kt = (hex) => '0xFF' + hex.slice(1).toUpperCase();

function scheme(Scheme, seed, dark = false) {
  const s = new Scheme(Hct.fromInt(argbFromHex(seed.hex)), dark, 0.0);
  const lines = ROLES.map((r) => `        ${r} = Color(${kt(hexFromArgb(mdc[r]().getArgb(s)))}),`);
  const fn = dark ? 'darkColorScheme' : 'lightColorScheme';
  return `    /** ${seed.name}${dark ? '（深色）' : ''}：種子色 ${seed.hex} */\n    val ${seed.id} = ${fn}(\n${lines.join('\n')}\n    )\n`;
}

let out = `// 由 tools/gen_colors.mjs 生成，勿手改。
// @material/material-color-utilities 0.4.0；首頁 SchemeTonalSpot、開場 SchemeFidelity，contrast 0。首頁另有深色版（只給睡前的計時頁）。
package com.ch1sho.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme

/** 首頁的主題色（今天完成幾輪，見 data/Rules.kt themeState）。顏色只當暗示，畫面上不解釋。 */
object StageSchemes {
${STAGE_SEEDS.map((s) => scheme(SchemeTonalSpot, s)).join('\n')}
    val all = listOf(S0, S1, S2, S3, S4)
}

/** 同一組種子色的深色版：睡前和熬夜後護理的計時頁（浴室暗的時候不刺眼）。主題色的意義不變，只是明暗不同。 */
object StageSchemesDark {
${STAGE_SEEDS.map((s) => scheme(SchemeTonalSpot, s, true)).join('\n')}
    val all = listOf(S0, S1, S2, S3, S4)
}

/** 開場（OOBE）的狀態色：跟著護牙小測的評估變（data/Assessment.kt stateOf）。 */
object OobeSchemes {
${OOBE_SEEDS.map((s) => scheme(SchemeFidelity, s)).join('\n')}}
`;
writeFileSync(new URL('../app/src/main/java/com/ch1sho/app/ui/theme/Schemes.kt', import.meta.url), out);
console.log('colors generated');
