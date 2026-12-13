// 計時象限的對比實算：Compose Canvas 在 sRGB（gamma）空間做 alpha 合成，畫在頁面的 surface 上
import { Hct, argbFromHex, SchemeTonalSpot, MaterialDynamicColors } from '@material/material-color-utilities';
const mdc = new MaterialDynamicColors();
const seeds = [['S0 土壤棕（0 轮）','#8B5A2B'],['S1 麦秆金（1 轮）','#8C6A27'],['S2 新芽黄绿（2 轮）','#807A35'],['S3 温暖绿（3 轮）','#5B8C32'],['S4 薄荷绿（熬夜）','#3EB489']];
const rgb = (a) => [(a >> 16) & 255, (a >> 8) & 255, a & 255];
const lin = (c) => { c /= 255; return c <= 0.04045 ? c / 12.92 : ((c + 0.055) / 1.055) ** 2.4; };
const L = ([r, g, b]) => 0.2126 * lin(r) + 0.7152 * lin(g) + 0.0722 * lin(b);
const cr = (a, b) => { const x = L(a), y = L(b); return (Math.max(x, y) + 0.05) / (Math.min(x, y) + 0.05); };
const over = (fg, a, bg) => fg.map((c, i) => c * a + bg[i] * (1 - a));
const hex = (c) => '#' + c.map((v) => Math.round(v).toString(16).padStart(2, '0')).join('').toUpperCase();
const rows = [];
for (const dark of [false, true]) for (const [name, h] of seeds) {
  const s = new SchemeTonalSpot(Hct.fromInt(argbFromHex(h)), dark, 0);
  const g = (r) => rgb(mdc[r]().getArgb(s));
  const surface = g('surface'), low = g('surfaceContainerLow'), pc = g('primaryContainer'), p = g('primary');
  // 舊版（第 2 輪）：primaryContainer 55%～100%
  const oldHi = pc, oldLo = over(pc, 0.55, surface);
  // 新版：primary 70%～100%
  const newHi = p, newLo = over(p, 0.7, surface);
  rows.push({ theme: (dark ? '深色 ' : '淺色 ') + name, inactive: hex(low), oldHi: cr(oldHi, low).toFixed(2), oldLo: cr(oldLo, low).toFixed(2), active: hex(newHi), activeDim: hex(newLo), newHi: cr(newHi, low).toFixed(2), newLo: cr(newLo, low).toFixed(2), vsSurfaceLo: cr(newLo, surface).toFixed(2) });
}
console.table(rows);
