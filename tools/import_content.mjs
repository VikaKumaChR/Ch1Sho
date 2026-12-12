// 把小程式定稿的內容（Widget/miniprogram/data/*.js，只讀）原樣轉成 Android 字串資源，不改一個字。
// 用法：cd tools && node import_content.mjs [小程式 data 資料夾]
// 輸出：app/src/main/res/values/content_cards.xml、content_assessment.xml、content_sources.xml、content_opening.xml
// 程式裡的結構（哪張卡有幾段、哪題幾個選項和分數、出處 ID）寫在 data/Content.kt，這裡只產生文字。
import { createRequire } from 'node:module';
import { writeFileSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import path from 'node:path';

const here = path.dirname(fileURLToPath(import.meta.url));
const dataDir = process.argv[2] || path.resolve(here, '../../../Widget/miniprogram/data');
const require = createRequire(import.meta.url);
const C = require(path.join(dataDir, 'cards.js'));
const A = require(path.join(dataDir, 'assessment.js'));
const SRC = require(path.join(dataDir, 'sources.js'));
const OP = require(path.join(dataDir, 'opening.js'));

const esc = (s) => String(s)
  .replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
  .replace(/\\/g, '\\\\').replace(/'/g, "\\'").replace(/"/g, '\\"')
  .replace(/^([@?])/, '\\$1');
const str = (name, v) => `    <string name="${name}">${esc(v)}</string>`;
const arr = (name, list) => `    <string-array name="${name}">\n${list.map((v) => `        <item>${esc(v)}</item>`).join('\n')}\n    </string-array>`;
const file = (name, title, lines) => {
  const out = `<?xml version="1.0" encoding="utf-8"?>\n<!-- 由 tools/import_content.mjs 從小程式 ${title} 原樣產生，勿手改。 -->\n<resources>\n${lines.join('\n')}\n</resources>\n`;
  writeFileSync(path.resolve(here, '../app/src/main/res/values', name), out);
};
const id = (s) => s.toLowerCase().replace(/[^a-z0-9]/g, '_');

// ---------- 卡片 ----------
const cards = [];
Object.entries(C.CATS).forEach(([k, v]) => cards.push(str('card_cat_' + k, v)));
Object.entries(C.CARDS).forEach(([key, c]) => {
  const n = 'card_' + id(key);
  cards.push(str(n + '_title', c.title), str(n + '_question', c.question), arr(n + '_parts', c.parts), str(n + '_tip', c.tip));
  if (c.extra) cards.push(str(n + '_extra', c.extra));
});
file('content_cards.xml', 'data/cards.js', cards);

// ---------- 護牙小測 ----------
const qa = [];
[...A.QUESTIONS, A.LATE, A.TIMES, A.AGE].forEach((q) => {
  const n = 'q_' + id(q.id);
  qa.push(str(n + '_text', q.text));
  if (q.options) qa.push(arr(n + '_options', q.options.map((o) => o.label)));
  if (q.good) qa.push(str(n + '_good', q.good));
  if (q.tip) qa.push(str(n + '_tip', q.tip));
});
qa.push(str('q_keep_going', A.KEEP_GOING));
Object.entries(A.DAY_NOTES).forEach(([k, v]) => qa.push(str('diet_note_' + id(k), v)));
file('content_assessment.xml', 'data/assessment.js', qa);

// ---------- 出處 ----------
const src = [];
Object.entries(SRC.SOURCES).forEach(([key, s]) => {
  const n = 'src_' + id(key);
  src.push(str(n + '_org', s.org), str(n + '_doc', s.doc), str(n + '_region', s.region), str(n + '_part', s.part), str(n + '_summary', s.summary));
});
file('content_sources.xml', 'data/sources.js', src);

// ---------- 開場的兩個版本 ----------
const op = [];
OP.OPENINGS.forEach((o) => op.push(str('opening_' + o.id + '_title', o.title), str('opening_' + o.id + '_body', o.body)));
file('content_opening.xml', 'data/opening.js', op);

// 結構檢查用：印出資料的形狀，方便對照 data/Content.kt
console.log(JSON.stringify({
  order: C.ORDER,
  cards: Object.fromEntries(Object.entries(C.CARDS).map(([k, c]) => [k, { cat: c.cat, parts: c.parts.length, extra: !!c.extra, night: !!c.night, sources: c.sources }])),
  questions: [...A.QUESTIONS, A.LATE, A.AGE].map((q) => ({ id: q.id, cat: q.cat, scores: q.options.map((o) => o.score), skipIf: q.skipIf })),
  flow: A.FLOW, priority: A.PRIORITY, categories: A.CATEGORIES, resultIcons: A.RESULT_ICONS,
  sources: Object.fromEntries(Object.entries(SRC.SOURCES).map(([k, s]) => [k, { year: s.year, url: s.url }])),
  openings: OP.OPENINGS.map((o) => ({ id: o.id, icon: o.icon, art: o.art })),
}, null, 1));
