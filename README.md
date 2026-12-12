# 齿守 Android（Phase 02）

微信小程式（Phase 01，`../../Widget/`）的機制、規則、資料和文案搬到 Android 原生。
遷移的是機制和規則，不是小程式的寫法：小程式用 WXSS 手刻的 MD3 元件，這裡一律換成 Compose Material 3 的官方元件。

- Kotlin＋Jetpack Compose＋Material 3 1.5.0（M3 Expressive）；單一 Activity
- minSdk 24、targetSdk 36、compileSdk 37.2；applicationId `com.ch1sho.app`（待確認）
- 不依賴 Google Play 服務、不連網（沒有 INTERNET 權限）、沒有收集資料的 SDK

## 建置與安裝

需要 Android Studio 內附的 JDK（JBR）和 Android SDK（`local.properties` 的 `sdk.dir`，不提交）。

```powershell
$env:JAVA_HOME = "D:\Google\Android\Android Studio\jbr"
.\gradlew.bat assembleDebug
& "D:\Google\Android\SDK\platform-tools\adb.exe" install -r app\build\outputs\apk\debug\app-debug.apk
```

APK：`app/build/outputs/apk/debug/app-debug.apk`。也可以在 Android Studio 開這個資料夾（Ch1Sho），Sync 之後按 Run。

## 架構

| 層 | 位置 | 做什麼 |
|---|---|---|
| 資料 | `data/Model.kt`、`Store.kt` | 一份 JSON（typed DataStore，`files/datastore/ch1sho.json`）。欄位名稱和小程式本機儲存一致；`version`＋`migrate()` 讓結構能升級 |
| 規則 | `data/Time.kt`、`Rules.kt`、`Assessment.kt`、`Collection.kt`、`Oobe.kt` | 小程式 `utils/*.js`、`data/*.js` 的純函式移植（一天的起點、階段、補記、熬夜、甜的、抽卡、小測、2 週回顧、開場步驟） |
| 文案 | `res/values/strings.xml`、`content_*.xml` | 全部使用者看得到的文字（簡體中文）。`content_*.xml` 由 `tools/import_content.mjs` 從小程式原樣產生 |
| 狀態 | `AppViewModel.kt` | 整個 App 一份 `StateFlow<AppData>`；改資料都經過 `update { 規則函式 }` |
| 畫面 | `ui/App.kt`、`ui/screens/*` | Navigation Compose（型別安全路由）；今天／日曆／我的三個分頁，卡冊、2 週回顧、計時、開場 |
| 主題 | `ui/theme/*` | MCU 固定種子色產生的色票、霞鹜文楷子集（改名 TK WenKai）、MotionScheme.expressive() |
| 動畫 | `ui/ToothPlanet.kt`、`Freehand.kt`、`CheckMorph.kt`、`Common.kt`（水波） | Compose Canvas＋逐幀時鐘重做小程式手繪的動畫 |

為什麼這樣：資料很小（最多保留 400 天），規則全是「整份資料進、整份資料出」的純函式，所以用一份 DataStore 文件比 Room 簡單，
也方便以後做小程式資料匯入（欄位一樣）。沒有 Repository／UseCase 等額外抽象層。

工具（`tools/`，只在開發時用，不進 APK）：`gen_colors.mjs`（MCU 色票）、`gen_fonts.py`（字型子集）、`gen_symbols.py`（Material Symbols）、
`import_content.mjs`（文案）、`gen_icon.py`（App 圖示）。授權文字在 `tools/licenses/`。

## 平台差異

| 小程式 | Android | 原因 |
|---|---|---|
| `wx.setStorageSync`（本機） | typed DataStore 一份 JSON | 欄位一樣、可升級；不需要 SQL |
| 微信訂閱訊息提醒（N7、N9、「我的 → 提醒」、刷完「明天这个时间提醒我」；雲端沒部署） | 先不做 | 不新增小程式沒有的提醒；Android 怎麼提醒待確認（見下） |
| WXSS 手刻 MD3（按鈕、分段清單、單選、核取、底部面板、對話框、分頁、時間 picker） | Compose Material 3 官方元件 | 照 MD3 |
| 四區呼吸計時環（手刻） | `CircularWavyProgressIndicator`＋環內四個 `MaterialShapes.Fan` 象限＋中間膠囊 | 官方元件和官方形狀；見「介面規則 → 計時器方位」 |
| clip-path 逐點變形（圖示 ↔ 下一步） | `androidx.graphics.shapes.Morph`＋`MaterialShapes.Cookie4Sided` | M3 Expressive 的形狀變形 |
| canvas 2d＋requestAnimationFrame | Compose Canvas＋`withFrameMillis`；前景（RESUMED）才跑 | 頁面不可見時暫停 |
| `prefers-reduced-motion` | 系統「移除動畫」（動畫時長縮放＝0） | Android 的對應設定 |
| 自訂頂部欄、tabBar | `TopAppBar`、`ShortNavigationBar`；邊到邊顯示 | 官方元件；系統列不蓋內容 |
| `wx.setClipboardData` 自帶提示 | 系統剪貼簿；Android 12 以下補一個 Toast「内容已复制」 | Android 13 起系統自己會提示 |
| 微信 picker mode="time" | MD3 `TimePickerDialog`（24 小時制） | 官方元件 |
| 文案提到「微信」「小程序」「云端」 | 改成 Android 的說法（`strings.xml` 註解標「平台」，下表） | 原句在 Android 上不成立 |

文案的平台改動（其他文案都是小程式定稿原句）：

| 位置 | 小程式原句 | Android |
|---|---|---|
| N2 第一點 | …只存在这台手机的微信里，不会上传 | …只存在这台手机里，不会上传 |
| 第一次記甜的 | 记录只存在这台手机的微信里… | 记录只存在这台手机里… |
| 我的 → 数据 | …只存在这台手机的微信里。开通提醒后，只有提醒时间和剩余提醒次数会存在云端。 | …只存在这台手机里。 |
| 我的 → 数据（小字） | 换手机或删除小程序后… | 换手机或卸载齿守后… |
| 我的 → 頁尾 | 齿守 Phase 01 · … | 齿守 Phase 02 · … |
| 刪除確認 | …作息与提醒设置和卡册；开通了提醒的话，也会删除云端的提醒时间。… | …作息设置和卡册。… |
| N6 次要按鈕 | 先设提醒（→ N7） | 稍后再刷，先继续（小程式計時頁已有的句子） |
| 新增 | （微信自帶） | 内容已复制（Android 12 以下複製連結後） |
| 拿掉 | 请先确认已满 14 岁 | MD3 停用按鈕取代 |
| 拿掉 | 我的 → 作息小字「…入睡时间用来安排睡前提醒。」 | Android 沒有提醒，這句不成立（待確認要不要改寫） |

## 介面規則（設計原則）

這一節是 Android 版的介面規則，和小程式帶過來的原則（一個資訊只呈現一次、主題色只當暗示、健康說法只用白名單、文案語氣規範、同意只在開場取得一次）一起用。
品牌只透過 MD3 的客製化管道表現（色彩角色、字級、形狀、動效），不在單一元件上硬改。
MD3 出處在每一條後面；m3.material.io 用瀏覽器讀（2026-12-13），Compose 的數值讀 material3 1.5.0 原始碼。

### 首頁層級

| 層級 | 內容 | MD3 元件 | 字級角色 | 理由 |
|---|---|---|---|---|
| 0 頁首 | 日期「12月13日 周日」 | `TopAppBar`（small） | titleLarge | 頁面標題，只出現一次 |
| 1 hero | 第一次刷牙：建議時間＋「现在刷」（只在還沒完成第一次計時刷牙時） | `Card`（primaryContainer、`shapes.extraLarge`）＋ medium `Button`（56dp）滿寬 | headlineSmall／bodyLarge | 你決定的 hero；第一次刷牙是這時候唯一要做的事 |
| 2 區段標題 | 「刷牙」「甜饮和甜食」 | 區段標題（`SectionHeader`，和「我的」同一個） | titleSmall、primary | 分類；兩個字串都是原本就有的，「甜饮和甜食」從卡片裡移出來，不重複 |
| 3 刷牙 | 早上／午间／睡前（／熬夜后护理）：核取方塊、說明、「开始刷」或「再刷一次」 | `SegmentedListItem` 一組（M3 Expressive 分段清單，surfaceContainer） | bodyLarge／bodyMedium | MD3 lists guidelines：用分段間隙加填色的清單項目來定義一個清單群組 |
| 3 飲食 | 今天的次數＋「记一杯甜饮」「记一次甜食」 | `Card`（surfaceContainer、`shapes.large`＝16dp）＋ `FilledTonalButton` | bodyLarge | 和刷牙那一組同樣的容器色和外圓角（MD3 spacing：相似的元素用一樣的間距和尺寸，看得出是同一類） |
| 背景 | 這一週的水位 | `WaterBackground` | — | 一週進度只在背景 |

區段之間 24dp、區段標題和內容之間 8dp（MD3 spacing：用間距把相關的東西綁在一起，不相關的分開）。只重排層級，沒有新增資訊或功能。

### 清單與核取（勾選框的內距）

- **根因**（Prob01、Prob02）：首頁原本自己用 `Row` 排核取方塊，核取方塊自己接點擊。Compose 的 `Checkbox` 只在 `onClick != null` 時加 `minimumInteractiveComponentSize()`（48dp 觸控外框），
  所以有動作（補記、白開水、提前睡）的那幾列多了 12dp，沒動作的那幾列貼著卡片邊——同一頁的核取方塊位置不一樣。
- **規則**：有核取方塊或單選按鈕的列，一律用官方 `ListItem`／`SegmentedListItem`；控制項 `onClick = null`（一律 24dp），點擊交給整列。
  左邊內距照 MD3 lists specs 的 16dp（前置元素左側 16dp；觸控範圍至少 48×48dp）。首頁刷牙、開場選項、開場作息都照這條。
- 表單裡的單行核取（開場 N2「我已年满 14 岁」、補記面板）用 `ListItem(checked, onCheckedChange)`，左右內距 0，核取方塊和上面的文字左緣對齊。
  原本 N2 用 `offset(x = -12dp)` 個別往左推，已經拿掉。

### 卡片裝飾

前置圖示＝「這張卡是什麼」；左下徽章＝「卡片內容講什麼」。徽章是 `MaterialShapes.Cookie9Sided`（邊緣圓潤的扇貝形；不用 Burst 那類尖角的），52dp、secondaryContainer，
往左下推出 8dp 讓卡片圓角切掉一角；只在左邊那一欄，不墊在文字底下。圖示都是裝飾，讀屏只讀文字。元件：`ui/Decor.kt` 的 `DecoratedCard`。

| 卡片 | 前置圖示 | 徽章形狀 | 徽章圖示 | 和前置圖示重複嗎 |
|---|---|---|---|---|
| 2 周回顾的须知（灰色卡） | `info` | Cookie9Sided | `compare_arrows`（比較兩週） | 否 |
| 2 周回顾的第 1／2 周 | —（三個數字列各有引導圖示：`dentistry`、`cake`、`water_drop`） | — | — | — |
| 卡冊的每一張卡 | —（只留徽章，見待確認 23） | Cookie9Sided | 每張卡的主題（`data/Content.kt` 的 `Cards.badge`） | 只放一個，所以不重複 |

出處：MD3 cards guidelines（卡片可以放照片、插圖和圖示之類的圖形；不建議把文字疊在圖上）；
MD3 shape（抽象形狀可以用來強調和裝飾；裝飾性的地方是形狀最能自由發揮的地方）。

### 水波的使用範圍

水波＝這一週的進度（記錄表現），只放在第一層、看紀錄的頁面。取代小程式第四輪「今天、日曆、卡冊、2 週回顧都有水」的規則。

| 頁面 | 保留或移除 | 理由 |
|---|---|---|
| 今天 | 保留（水面會動） | 第一層；一週進度的主要位置 |
| 日曆 | 保留（靜止） | 第一層；看紀錄的頁面；水母牙齒和星球要靠水面 |
| 2 周回顾 | 移除 | 第二層的頁面，自己就是兩週的紀錄，和一週水位層級不一樣（Prob03） |
| 卡冊 | 移除 | 第二層的頁面，內容是知識卡，不是紀錄 |
| 計時 | 移除 | 任務中的頁面；水會和計時環、象限搶注意力（Prob04-2） |
| 我的、開場 | 不放（和原本一樣） | 不是看紀錄的頁面 |

### 計時器方位

照 Prob04-1 的十字，把計時環裡面分成四個象限。形狀是 `MaterialShapes.Fan`（四分之一圓、圓角）轉 90° 放到四個位置；位置全部從元件實際的尺寸算，不寫死座標。
「右上」是使用者自己的右上（看著螢幕的方向），畫面不做鏡像；文案裡沒有用牙醫的鏡像說法。

| 象限 | 觸發時機 | 提示方式 | 動效參數 | 關閉動畫時 |
|---|---|---|---|---|
| 右上 | 0:00–0:30 | 輪到的象限 primaryContainer 慢慢呼吸；其他三塊 surfaceContainerLow（只讓人看出分成四塊）；環下方「换到右上」 | 亮暗各 1000ms（MD3 extra-long4）、standard easing（0.2, 0, 0, 1）；一個循環 2 秒＝每秒 0.5 次；亮度只在 primaryContainer 55%～100% 之間 | 靜態高亮（不呼吸） |
| 右下 | 0:30–1:00 | 同上；舊的慢慢退、新的慢慢亮（motionScheme slow effects） | 同上 | 直接切換 |
| 左下 | 1:00–1:30 | 同上 | 同上 | 同上 |
| 左上 | 1:30–2:00 | 同上 | 同上 | 同上 |
| 暫停 | — | 靜態高亮 | 不呼吸 | — |

- 中間的時間是膠囊（`Surface`＋`CircleShape`＝MD3 full 圓角，surfaceContainerHigh，displayMedium），畫在象限上面，不屬於任何象限，不會被高亮蓋到。
- 換區文字從環內移到環下方，不壓在象限上（文字和高亮講同一件事，見待確認 24）。
- 出處：MD3 motion tokens（超過 600ms 的 extra-long 時長很少用，通常給不需要使用者操作的環境動效）；
  WCAG 2.3.1（任何一秒內閃爍不可超過三次）。

### 波浪參數

| 參數 | 原本 | 調整後 | 理由 |
|---|---|---|---|
| 波長 | 15dp（官方預設，給 48dp 指示器的 token） | 2π×(124−2)dp÷9 ≈ 85dp | MD3 progress indicators guidelines：波形要跟著尺寸縮放，不同尺寸看起來比例一樣。48dp 時一圈約 9 個波，248dp 用 15dp 會變成約 51 個（Prob04-2 的鋸齒感） |
| 一圈的波數 | 約 51 | 9 | 同上 |
| 振幅（0～1） | 1（開頭 10%、最後 5% 是 0） | 0.25（開頭 10%、最後 5% 一樣是 0） | 波比較淺、比較平順 |
| 波移動速度 | 一秒一個波長（15dp/s） | 15dp/s（線速度不變；一個波約 5.5 秒） | 波長變長後如果照預設「一秒一個波長」會變成 85dp/s，太快 |
| 粗細、間隙、顏色 | 4dp、4dp、primary／secondaryContainer | 不變 | — |

### 開場一致性（作息題）

| 元素 | 原本 | 統一後 |
|---|---|---|
| 容器 | 起床、入睡：filled `TextField`（上方 4dp 圓角＋底線）；不想回答：`SegmentedListItem` | 三列同一組 `SegmentedListItem`（surfaceContainer、分段間隙） |
| 形狀 | 4dp 上圓角 vs 16dp 外圓角／4dp 內圓角 | 都是 `ListItemDefaults.segmentedShapes`（外 16dp、內 4dp） |
| 字級 | 欄位標籤 bodySmall＋值 bodyLarge；選項 bodyLarge | 標題 bodyLarge；時間在右邊 titleMedium、primary（和「我的 → 作息」一樣） |
| 前置 | 無 vs 單選按鈕 | 起床 `wb_sunny`、入睡 `bedtime`、不想回答單選按鈕，三列的文字對齊 |
| 選取方式 | 點欄位開時間選擇器；點選項選取 | 點整列：時間列開時間選擇器、不想回答整列選取；選了不想回答時時間兩列停用 |

### 出處網址（2026-12-13 讀取）

- 客製化：https://m3.material.io/foundations/customization
- 清單：https://m3.material.io/components/lists/specs 、https://m3.material.io/components/lists/guidelines
- 卡片：https://m3.material.io/components/cards/guidelines
- 形狀：https://m3.material.io/styles/shape/overview-principles
- 動效時長和 easing：https://m3.material.io/styles/motion/easing-and-duration/tokens-specs
- 進度指示器：https://m3.material.io/components/progress-indicators/specs 、https://m3.material.io/components/progress-indicators/guidelines
- 間距：https://m3.material.io/foundations/layout/grids-spacing/spacing
- 閃爍：https://www.w3.org/WAI/WCAG22/Understanding/three-flashes-or-below-threshold.html
- Compose 的數值：material3 1.5.0 原始碼（`Checkbox.kt`、`ListItem.kt`、`ListItemDefaults.kt`、`tokens/ListTokens.kt`、`tokens/CircularProgressIndicatorTokens.kt`、`tokens/MotionTokens.kt`、`MaterialShapes.kt`）

## 提示的時間和頻率

Android 版**沒有系統通知**（沒有通知權限、沒有排程）：下面的提示都要使用者自己打開齿守才會看到。時間用預設作息（起床 07:30、入睡 23:30）算；改了作息會跟著移動。

| 提示 | 什麼時候出現 | 頻率 |
|---|---|---|
| 「开始刷」按鈕（首頁那個時段的卡） | 早上 05:30–11:00、午間 11:00–18:00、睡前 18:00–隔天 05:30；睡前那張卡 15:00 起可以提前開始 | 每個時段一張卡，刷完就變成勾 |
| 第一次刷牙卡 | 開場結束、還沒計時刷過時，在首頁最上面；寫建議時間（早上 07:45、睡前 23:00） | 一輩子一次 |
| 睡前兩題（只喝白開水？→ 会熬夜吗？） | 睡前刷滿兩分鐘、圓環收成勾後 1 秒 | 每晚最多一輪；刷完又吃了，卡片改成「再刷一次」 |
| 早上補問昨晚 | 隔天第一次打開齿守（05:30 以後），昨晚刷了睡前牙但沒回答白開水那題 | 每天最多一次，回答了才關 |
| 熬夜後護理卡 | 回答「会熬夜」，而且睡前刷完 60 分鐘後還打開齿守 | 每晚最多一次 |
| 你知道吗 | 計時的時候逐字揭示 | 每次計時 |
| 甜的說明 | 第一次記甜飲或甜食之前 | 一輩子一次 |
| 2 周回顧的結果 | 第 14 天過完，在「我的 → 2 周回顾」 | 一次（不會主動跳出來） |
| 桌面圖示換階段 | 連續記錄滿 7／14／30 天、離開齿守的時候 | 第一個月最多 3 次；斷掉時回到預設 |

小程式的微信訂閱提醒（早上、睡前各一則，到點推送，每次要使用者重新訂閱；雲端沒部署）沒有搬過來，見待確認 1。

## 隱私

- 同意只在開場 N2 取得一次（問卷用途＋已滿 14 歲）。沒同意＝不問小測、不寫答案。同意之前只寫開場進度（第幾步、抽到 A／B 版），沒有個人資料。
- 全部資料只存在這台手機；沒有網路權限、沒有統計或推送 SDK；拿掉 EmojiCompat 的自動初始化（它會找 Google Play 服務的字型）。
- 系統備份：`allowBackup="false"`＋`data_extraction_rules.xml` 把雲端備份和換機傳輸都排除（待確認）。
- 「初始化并删除所有数据」：DataStore 重設、`files`／`cache` 其他檔案刪除、取消所有通知（目前沒有排程通知），回到開場。

| 欄位 | 用途 | 敏感個資 | 同意方式 | 存放位置 | 刪除範圍 |
|---|---|---|---|---|---|
| `days[*].brushes`（時間、秒數、補記） | 每日進度、日曆、回顧 | 否（習慣紀錄） | 使用 App 即產生（和小程式一樣） | 本機 DataStore | 是 |
| `days[*].late`、`lateAnswer` | 熬夜後護理 | 否 | 同上 | 本機 | 是 |
| `nights`（刷完只喝白開水） | 日曆、回顧 | 否 | 同上 | 本機 | 是 |
| `sugar`（甜飲／甜食時間） | 飲食記錄、日曆建議 | 保守視為敏感（飲食習慣） | N2 同意＋第一次記之前說明 | 本機 | 是 |
| `assessment.answers`（小測答案、年齡段） | 評估、抽卡順序 | 保守視為敏感（健康相關、年齡） | N2 同意（含已滿 14 歲） | 本機 | 是 |
| `profile.wake`／`bed` | 一天的起點、時段 | 否 | 小測作息題（同意後）或「我的」 | 本機 | 是 |
| `profile.consent` | 記錄同意時間 | 否 | N2 | 本機 | 是 |
| `profile.startKey`、`cardPlan`、`sugarIntro` | 開始那天、每日卡、說明看過了 | 否 | — | 本機 | 是 |
| `oobe`（步驟、A／B 版、小測暫存答案） | 中途離開能接著做 | 答案同上 | 答案只在同意後寫入 | 本機 | 是 |

## App 圖示

`python -I tools/gen_icon.py`：四個階段一起產生（來源都只讀：`../IconResource/ChiSho-Icon-*.svg`，和 Affinity 輸出資料夾 `05-Alternate-Icons` 的 SVG 逐位元組相同；Android 7.x 的點陣圖用預設的 `../../Widget/ChiSho-Icon-Default-rounded-1024.png`、替代圖示的 `E:\Affinity Creation Files\Affinity\Products\Ch!Sho\05-Alternate-Icons\<階段>\Masked\*-rounded-1024.png`）。下表是預設圖示；三個替代圖示的分層見下一節。

| 來源 | Android 資源 | 圖層／密度 | 轉換方式 | 和原圖的差異 |
|---|---|---|---|---|
| SVG `00-background` | `drawable/ic_launcher_background.xml` | 背景層 | 路徑原樣轉 VectorDrawable；矩形鋪滿 108dp | 外圍 18dp（桌面做視差、縮放時才露出）只有背景色 |
| SVG `01-ridge` | 同上 | 背景層 | 原樣 | 遠山停在原圖邊界，不往外延伸 |
| SVG `02-crown-fill`、`03-crown-ink`、`04-earth` | `drawable/ic_launcher_foreground.xml` | 前景層 | 原樣（大地壓在牙根上，所以和牙冠同層） | 大地停在原圖邊界，不往外延伸 |
| SVG `02-crown-fill`、`03-crown-ink`、`04-earth` | `drawable/ic_launcher_monochrome.xml` | 單色層（Android 13 主題圖示） | 原樣、填黑（系統只看 alpha） | 剪影：牙冠是實心的、看不到筆線（照替代圖示 `stage.json` 的 silhouette 規則：crown＋ink＋earth；Phase 02 第一版只用了筆線＋大地） |
| 上面三層 | `mipmap-anydpi-v26/ic_launcher(_round).xml` | Android 8 起 | adaptive-icon | 遮罩形狀由桌面決定（圓、方圓、水滴…），原圖四角會被切掉 |
| 扁平 PNG（1024 圓角版） | `mipmap-{m,h,xh,xxh,xxx}hdpi/ic_launcher.png` | 48／72／96／144／192px | 縮小（LANCZOS） | 無（顏色抽查和 SVG 一致） |
| 同上 | `…/ic_launcher_round.png` | 同上 | 內切圓遮罩 | 四角切成圓形 |

對位：1024 的原圖對到 108dp 中間 72dp（每邊留 18dp）。官方文件說「the inner 66x66 dp of the icon appears within the masked viewport」、
外圍 18dp 留給遮罩和視差。牙冠離中心最遠約 28.4dp，在 66dp 安全區內；但遮罩只露 66dp 的桌面，原圖最外圈約 3dp（遠山和大地的邊）會被切掉（待確認）。
來源：<https://developer.android.com/develop/ui/views/launch/icon_design_adaptive>

### 連續記錄換圖示（7／14／30 天）

![四個階段](docs/launcher-icon-stages.png)

| 連續記錄 | 桌面圖示 | 來源 SVG | 背景層 | 前景層 | 單色層（照設計稿 `stage.json` 的 silhouette） |
|---|---|---|---|---|---|
| 0～6 天 | 預設（根植於大地） | `ChiSho-Icon-Default.svg` | 00、01-ridge | 02、03、04-earth | crown＋ink＋earth |
| 7～13 天 | 升天（牙齒扯裂大地掙脫） | `ChiSho-Icon-Stage2-Sky.svg` | 00、01-cloud、02-ridge | 03～06（牙齒、大地、裂縫） | crown＋ink＋earth＋crack |
| 14～29 天 | 升入宇宙（衝破大氣層） | `ChiSho-Icon-Stage3-Breakthrough.svg` | 00 漸層、01-star、02-sparkle、03-speed、04-cloud | 05、06（牙齒） | crown＋ink |
| 30 天起 | 牙齒星球＋牙齒衛星 | `ChiSho-Icon-Stage4-Planet.svg` | 00、01-star | 02-ring-back～07（光環、牙齒、衛星） | crown＋ink＋ring |

- **怎麼算「連續」**（`Records.streak`）：一天裡至少有一次算數的刷牙（計時滿兩分鐘，或補記並勾了「刷滿兩分鐘」）就算記錄了，「一天」照一天的起點（起床前兩小時）算。
  今天還沒記錄時從昨天往回數，所以早上還沒刷牙，圖示不會先退回去；中間少一天就從頭數，圖示回到預設。
- **怎麼換**（`LauncherIcon.kt`）：manifest 裡四個 `activity-alias` 都指向 `MainActivity`，各帶一組圖示，同一時間只開一個。
  只在離開齿守（`MainActivity.onStop`）時換：沒打開齿守的日子圖示不會自己變（沒有背景工作）。
- **和原圖的差異**：第 3 階段的背景漸層轉成 VectorDrawable 的線性漸層（原圖 y 0～1024 對到 viewport 256～1280，外圍 18dp 延伸兩端的顏色）。
  第 4 階段的 `02-ring-back` 設計稿放在 Backdrop，這裡放前景層，光環前後兩半才在同一層（桌面做視差時不會錯開）。其他和預設一樣只轉格式。
- **測試版的開關**：debug 版「我的」最下面有「测试版：桌面图标」（`app/src/debug/.../Demo.kt`）：選 7／14／30 天，回到桌面圖示就換，不改任何紀錄；
  選「实际」回到照紀錄算。正式版（release）沒有這張卡，也沒有這些字。
- **Android Studio 按 ▶ 的注意事項**：▶ 的「Default Activity」固定開預設圖示的入口（`.IconDefault`）。圖示換成別的階段之後，那個入口是關的，
  ▶ 會裝好 App 但開不起來（找不到 Activity）。這時直接點手機桌面上的圖示，或先在測試卡片選「实际」再回桌面。

## 依賴

| 套件 | 版本 | 用途 | 授權 | 需要 Google 服務 |
|---|---|---|---|---|
| Compose BOM（material3 1.5.0、ui 1.13.1） | 2026.12.00 | UI、M3 Expressive | Apache 2.0 | 否 |
| androidx.activity:activity-compose | 1.13.0 | Activity、邊到邊、返回手勢 | Apache 2.0 | 否 |
| androidx.navigation:navigation-compose | 2.10.2 | 導覽、返回預覽 | Apache 2.0 | 否 |
| androidx.lifecycle（viewmodel-compose、runtime-compose） | 2.11.1 | ViewModel、前景才跑動畫 | Apache 2.0 | 否 |
| androidx.datastore:datastore | 1.3.0 | 本機儲存 | Apache 2.0 | 否 |
| androidx.core:core-ktx | 1.19.1 | 通知取消等 | Apache 2.0 | 否 |
| androidx.graphics:graphics-shapes | 1.0.1 | 形狀變形（和 material3 同版） | Apache 2.0 | 否 |
| kotlinx-serialization-json | 1.13.0 | 資料 JSON、型別安全路由 | Apache 2.0 | 否 |
| desugar_jdk_libs | 2.1.5 | minSdk 24 用 java.time | GPL v2＋Classpath Exception | 否 |
| 霞鹜文楷 GB 1.530（子集，改名 TK WenKai） | — | 字型 | SIL OFL 1.1 | 否 |
| Material Symbols Rounded（XML） | — | 圖示 | Apache 2.0 | 否 |
| perfect-freehand（Kotlin 移植） | 1.2.3 | 手繪線條 | MIT | 否 |
| Material Color Utilities（只在 tools/） | 0.4.0 | 產生色票 | Apache 2.0 | 否 |

## 待確認

1. **提醒**：小程式的微信訂閱提醒在 Android 怎麼做？建議：先不做；要做的話用本機 AlarmManager＋通知（Android 13 起要通知權限，各家系統會限制背景），只做小程式有的早上／睡前兩個時間。
2. **小程式資料匯入**：建議先不做（微信本機儲存匯不出來）；欄位已經一致，之後要做可以用匯出碼。
3. **動態取色**（Android 12+）：建議不開，會蓋掉「主題色只當暗示」。
4. **深色主題**：小程式只有淺色，Android 目前也只有淺色。建議之後用同一組種子色產生深色色票。
5. **系統備份**：目前雲端備份和換機都不帶走。建議維持（敏感資料只在本機）。
6. **上架前的隱私政策**：大陸應用市場要求首次啟動彈出隱私政策並同意；小程式沒有這一步。建議上架前在 N0 之前加，文案由你定。
7. **applicationId**：`com.ch1sho.app`，上架後不能改。
8. **四區呼吸環**：已改成環內四個象限（見「介面規則 → 計時器方位」），這一題結束。
9. **我的 → 作息小字**：原句後半提到提醒，Android 不成立。建議改成「起床时间用来分开早上和午间。」或拿掉（目前拿掉）。
10. **單色圖示**：四個階段都照替代圖示 `stage.json` 的 silhouette（牙冠實心＋筆線＋大地／光環）。預設圖示沒有 `stage.json`，用同一個規則推得的 crown＋ink＋earth（第一版是只有筆線＋大地）。
11. **圖示對位**：原圖對 72dp（目前）或 66dp（所有桌面都看得到整張，但 72dp 遮罩的桌面四周會露出背景色）。
12. **時區**：和小程式一樣用手機目前的時區算「哪一天」；換時區不搬舊紀錄。
13. **App 語言**：手機語言不是中文時，Material 內建字串（例如時間選擇器標題）會是英文。要不要固定 App 語言為簡體中文？
14. **計時中被系統殺掉**：計時狀態用 `rememberSaveable`＋開機時鐘（elapsedRealtime）保存；程序在背景被系統殺掉再回來的行為沒有測過。建議驗收時試一次（開發人員選項「不保留活動」）。
15. **「連續」怎麼算**：目前＝一天至少一次算數的刷牙（含補記）。也可以改成「早晚兩輪都完成」，或把記甜的也算進去。
16. **斷掉之後**：目前少一天就從頭數，圖示馬上回到預設。也可以改成一次退一階，或保留最高到過的階段（比較不會讓人焦慮）。
17. **要不要告訴使用者圖示換了**：目前什麼都不說，只有桌面圖示換。第一次換的時候使用者可能以為 App 被換掉了。
18. **桌面捷徑消失**：有些桌面（包括 Pixel）在入口換掉時，會把主畫面上的捷徑拿掉、只留在 App 列表；各家 ROM 的行為不同，需要實機確認。
19. **星球有兩個意思**：日曆的牙齒星球＝這一週的水位到一半；桌面的牙齒星球＝連續 30 天。同一個圖案代表兩件事，要不要區分？
20. **首頁 hero**：目前只有「第一次刷牙」（你的決定）。另一個做法是「當天下一個要做的階段」：一天開始時是第一次刷牙，做完之後換成下一個階段的「开始刷」。建議改成後者——第一次刷牙之後首頁還有 hero，而且「开始刷」會從清單尾端移到 hero（見 22）。
21. **區段標題的文字**：目前沿用原本就有的「刷牙」和「甜饮和甜食」。「刷牙」和下面的「早上刷牙」有兩個字重複；要不要換成別的標題由你定（不改階段名稱）。
22. **清單尾端的「开始刷」按鈕**：MD3 lists guidelines 說清單尾端要放動作時用圖示按鈕，文字按鈕不在清單尾端允許的元素裡。目前保留（文案不變）。建議跟著 20 移到 hero；不移的話可以改成圖示按鈕（文字只給讀屏）。
23. **卡冊的前置圖示**：卡冊的卡如果再放前置圖示，會和徽章一樣講主題，所以只留徽章。每張卡的徽章圖示在 `data/Content.kt` 的 `Cards.badge`，請看一遍是否貼切（例如 T3 牙線＝`gesture`）。
24. **換區文字**：環下方的「换到右上」和象限高亮講同一件事。目前保留文字（文案不改）。也可以改成只給讀屏朗讀，畫面只留高亮。建議先保留，實際用過再決定。
25. **計時頁和卡冊的水波**：小程式第四輪這兩頁有水，這一輪照「層級不同就不放」一起拿掉了。要恢復哪一頁，告訴我。
26. **波浪的振幅**：0.25、一圈 9 個波。如果還覺得不夠平順，可以再降到 0.15，或改成平的（MD3 的 flat 版本）。
27. **hero 的裝飾**：hero 目前只靠容器色、字級和大按鈕。要不要也照「卡片裝飾」加一個徽章（例如 Cookie9Sided＋`dentistry`）？這一輪沒加（不新增任務以外的裝飾）。
28. **深色主題下的徽章和灰卡**：目前只有淺色主題；做深色主題（待確認 4）時，徽章用 secondaryContainer 角色會自動換成深色版的對應色，需要那時再看一次對比。

## 驗收清單

| 步驟 | 預期結果 |
|---|---|
| 1. 安裝後第一次打開 | 開場 N0（A 或 B 版隨機），中性灰，沒有導覽列 |
| 2. 开始 → 知道／不太清楚 | 「知道」有 snackbar；「不太清楚」先看三件事 |
| 3. N2 不勾「已满 14 岁」 | 「好的，开始」是停用的；勾了才能按 |
| 4. 小測任選答案 | 右下角圖示變成「下一步」；再點一次同一個答案，按鈕變回圖示；答完一題顏色跟著評估變 |
| 5. 作息題 | 起床、入睡、不想回答是同一組分段清單，文字對齊；選「不想回答」時起床、入睡兩列停用 |
| 6. 結果頁 | 不錯的地方、最值得先做的一件事；「看看其他建议」展開／收起 |
| 7. 開場結束 | 現在是刷牙時段＝N6；不是＝直接到「今天」，最上面是「第一次刷牙」的大卡片（hero），下面是「刷牙」「甜饮和甜食」兩個區段 |
| 8. 開始計時 | 中間是膠囊裡的倒數；環內四個象限，輪到的那塊慢慢呼吸（右上→右下→左下→左上，每 30 秒換），環下方「换到…」；波浪一圈約 9 個、很淺；你知道吗一個字一個字出來；滿兩分鐘圓環收成勾 |
| 9. 睡前刷完 | 1 秒後問「只喝白开水？」→「会熬夜吗？」 |
| 10. 記一杯甜飲（第一次） | 先說明為什麼要記；記下後 snackbar 可撤銷；睡前刷完之後記＝睡前卡變「再刷一次」 |
| 11. 日曆 | 今天用今天的狀態色填滿；點今天看到各階段、白開水（可改）、甜的和一句建議；水裡有三顆游泳的牙齒，水到一半星球才出現 |
| 12. 主題色 | 今天完成 0 輪茶棕、2 輪黃綠、3 輪綠（1 輪在茶棕和黃綠之間）；3 輪而且這晚出現熬夜後護理：薄荷綠 |
| 13. 我的 → 卡冊 | 只有完整解鎖的卡；點開看出處、复制链接 |
| 14. 我的 → 作息 | 時間選擇器（24 小時制），存檔後一天的起點跟著變 |
| 15. 我的 → 调整牙齿卫生状况 | 從小測開始，看完結果回到「我的」，打卡紀錄不變 |
| 16. 我的 → 初始化并删除所有数据 | 確認後回到開場，所有紀錄都不見 |
| 17. 系統設定 → 開發人員選項 → 動畫時長縮放＝關 | 星球、水波、變形都不動，直接切換；計時的象限不呼吸，輪到的那塊靜態高亮 |
| 18. 桌面圖示 | 牙冠在中間；長按桌面 → 主題圖示（Android 13+）有單色版（牙冠實心的剪影） |
| 19. 返回手勢 | 卡冊／回顧／計時往回滑有預覽動畫 |
| 20. 測試版：我的 → 测试版：桌面图标 → 7 天 → 回到桌面 | 圖示換成「升天」；14 天＝升入宇宙；30 天＝牙齒星球；「实际」→ 回到桌面＝照紀錄算（新裝是預設） |
| 21. 真的連續記錄（或改手機日期測） | 第 7 天刷完、離開齿守 → 升天；隔一天沒記錄，下次離開齿守 → 回到預設 |
| 22. 初始化并删除所有数据 → 回到桌面 | 圖示回到預設 |
| 23. 今天：各階段的核取方塊 | 不管有沒有勾、能不能點，核取方塊都在同一條直線上；點整列（不只核取方塊）就能補記 |
| 24. 我的 → 2 周回顾 | 沒有水波；须知卡左上 info、左下扇貝形徽章；兩週的三個數字前面有圖示 |
| 25. 我的 → 卡冊 | 沒有水波；每張卡左下有扇貝形徽章和主題圖示 |
| 26. 開場 N2 | 「我已年满 14 岁」的核取方塊和上面的文字左緣對齊；點整列都能勾 |
