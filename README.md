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

- **第 2 輪的根因**（Prob01、Prob02）：首頁自己用 `Row` 排核取方塊，核取方塊自己接點擊。Compose 的 `Checkbox` 只在 `onClick != null` 時加 48dp 的觸控外框，
  所以能點的那幾列多了 12dp，不能點的貼著卡片邊。
- **第 3 輪又偏了的根因**（Prob08-1 補記面板、Prob08-2 開場 N2）：表單裡的單行核取用了另一個寫法 `CheckRow`＝`ListItem(checked, onCheckedChange)`，
  為了和上面的文字左緣對齊把左右內距設成 0。可是 `ListItem` 勾了以後會換成「已選取」的容器色（一塊圓角色塊），內距 0 的核取方塊就貼在色塊的左邊。
  第 2 輪的檢查截圖只拍了沒勾的狀態，所以沒發現。也就是說，第 2 輪只統一了首頁和開場選項，專案裡還留著第二種寫法。
- **規則**：專案裡所有核取方塊和單選按鈕只用一個元件：`ui/Decor.kt` 的 `ControlListItem`（M3 Expressive `SegmentedListItem`）。
  左右內距照 ListItem 預設的 16dp；控制項只顯示狀態（`onClick = null`，一律 24dp），點擊交給整列（觸控範圍是整列）；
  選取時換容器色，位置不變。首頁刷牙、開場選項、開場作息、N2 年齡、補記面板都用它。不再有其他寫法，也不在個別項目上往左／往右推。
  出處：MD3 lists specs（前置元素左側 16dp）；material3 1.5.0 `ListItemDefaults.ContentPadding`。

### 類別圖示（卡片和開場）

取代第 2 輪的「卡片裝飾」（左下角、不透明的 Cookie9Sided 徽章）。第 2 輪的任務寫的是「左下角放徽章當底圖」，我把「底圖」做成了不透明、貼在文字左緣的前景徽章，
而且所有卡都用同一個形狀，也沒有沿用開場已經有的類別圖示做法（右下、向左傾斜、半透明）——這是 Prob10 的問題。

- **位置**：卡片的右下角（開場是畫面的右下角），在文字下面那一層，往右下推出邊緣、讓卡片的圓角切掉一塊；不放在文字左緣或同一行，不和文字在同一條注意線上。
- **一組**：形狀和裡面的圖示是一組，一起向左傾斜 15°（和開場原本的類別圖示一樣），一起半透明。
- **顏色**（只用色彩角色，深色主題自動換）：卡片上跟著卡片的內容色（`LocalContentColor`，例如 onSurface、onPrimaryContainer），形狀 10%、圖示 36%；
  開場背景照舊：形狀 primaryContainer 40%、圖示 onPrimaryContainer 40%。
- **形狀**：每個類別一個 MaterialShapes 形狀，只用邊緣圓潤的（Cookie、Sunny、Clover、Puffy、Flower 系列）；不用 Burst、Boom、VerySunny、SoftBurst 這類尖角的。
  Sample01 的形狀是 Sunny（八個圓角的軟星形）。
- **尺寸**：卡片上 72dp（往右、往下推出 16dp）；開場背景 320dp（照舊）。它是底圖，長句的行尾可以壓在它上面（Prob06-2 的綠框也框到了行尾），但文字的起點（左緣）一定不碰到它。
- **前置圖示**（例如须知卡的 `info`）＝「這張卡是什麼」，留在標題前；類別圖示＝「內容講什麼」。同一張卡兩個不講同一件事，重複就只留一個。
- **結果頁**（N4R，Prob06-2）：背景的類別圖示拿掉，移到卡片右下角（動效 M2）：「最值得先做的一件事」＝那件事的類別；「你已经做得不错的」＝評估結果的植物圖示。
- 圖示都是裝飾，讀屏只讀文字。元件：`ui/Decor.kt` 的 `CategoryMark`、`DecoratedCard`。
- 出處：MD3 shape（抽象形狀可以用來強調和裝飾）https://m3.material.io/styles/shape/overview-principles ；MD3 cards guidelines（卡片可以放圖示這類圖形，不建議把文字疊在圖上）。

| 用在哪裡 | 類別 | 圖示 | 形狀 |
|---|---|---|---|
| 開場小測 | 甜的（S1～S3） | `cake` | Cookie6Sided |
| 開場小測 | 睡前（N1） | `bedtime` | Sunny |
| 開場小測 | 清潔（C1～C3） | `dentistry` | Cookie9Sided |
| 開場小測 | 作息（R1、R2） | `schedule` | Clover4Leaf |
| 開場小測 | 年齡段（Y1） | `accessibility_new` | Puffy |
| 結果頁「你已经做得不错的」 | 評估結果 | 植物三階段（`local_florist`／`potted_plant`／`psychiatry`） | Cookie4Sided（開場原本的形狀） |
| 結果頁「最值得先做的一件事」 | 那件事的類別 | 同上面四個類別 | 同上面四個類別 |
| 卡冊 | 牙齿知识 | 每張卡的主題（`Cards.badge`） | Cookie7Sided |
| 卡冊 | 牙科历史 | 同上 | Clover8Leaf |
| 卡冊 | 牙医在想什么 | 同上 | PuffyDiamond |
| 卡冊 | 护理工具 | 同上 | Cookie12Sided |
| 2 周回顾的须知卡 | 比較兩週（前置圖示 `info` 不重複） | `compare_arrows` | Flower |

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

### 刷牙計時

照 Prob04-1 的十字，把計時環裡面分成四個象限。形狀是 `MaterialShapes.Fan`（四分之一圓、圓角）轉 90° 放到四個位置；位置全部從元件實際的尺寸算，不寫死座標。
「右上」是使用者自己的右上（看著螢幕的方向），畫面不做鏡像；文案裡沒有用牙醫的鏡像說法。中間的時間是膠囊（`CircleShape`、surfaceContainerHigh），不屬於任何象限，畫在象限上面。

**象限的顏色和對比**（Prob07；取代第 2 輪的 primaryContainer 55%～100%）：輪到的象限用 primary，呼吸時透明度只在 70%～100% 之間；其他三塊 surfaceContainerLow。
規則：每一組主題色（淺色 5 組、深色 5 組）下，輪到的象限和其他象限的對比都要 ≥ 3:1，呼吸最暗的時候也是（WCAG 2.2 SC 1.4.11 非文字對比：有意義的圖形和相鄰顏色至少 3:1）。
實算：`cd tools && node --import ./esm-ext-register.mjs check_contrast.mjs`（MCU 0.4.0；Canvas 在 sRGB 空間做透明度合成，畫在 surface 上）。

| 主題色 | 目前象限（primary） | 其他象限（surfaceContainerLow） | 呼吸最暗時（70%） | 對比（最亮／最暗） | 第 2 輪（最亮／最暗） |
|---|---|---|---|---|---|
| 淺色 S0 土壤棕（0 輪） | #87521B | #FFF1E8 | #AB845C | 5.84／3.08 | 1.17／1.06 |
| 淺色 S1 麥稈金（1 輪） | #7B580C | #FDF2E5 | #A38851 | 5.86／3.07 | 1.17／1.07 |
| 淺色 S2 新芽黃綠（2 輪） | #666014 | #F8F3E6 | #948E55 | 5.84／3.04 | 1.17／1.06 |
| 淺色 S3 溫暖綠（3 輪） | #48672E | #F3F5EA | #7D9368 | 5.86／3.05 | 1.17／1.07 |
| 淺色 S4 薄荷綠（熬夜） | #1E6B4F | #EFF5EF | #5F9681 | 5.80／3.07 | 1.17／1.07 |
| 深色 S0 | #FFB878 | #221A14 | #BA8658 | 10.10／5.42 | — |
| 深色 S1 | #EDC06C | #201B13 | #AD8C4F | 10.07／5.41 | — |
| 深色 S2 | #D1C973 | #1D1C14 | #999354 | 10.02／5.40 | — |
| 深色 S3 | #AED18D | #1A1D16 | #7F9867 | 9.99／5.37 | — |
| 深色 S4 | #8CD5B4 | #171D1A | #679B83 | 10.02／5.39 | — |

淺色最暗時只比 3:1 多一點，所以呼吸用沒有過衝的 standard easing（不會暗過 70%）。

**呼吸和換區**（動效 M5）：亮暗各 1000ms（MD3 extra-long4）、standard easing（0.2, 0, 0, 1），一個循環 2 秒＝每秒 0.5 次，遠低於 WCAG 2.3.1 的每秒 3 次。
換區時舊的慢慢退、新的慢慢亮（motionScheme slow effects）。暫停、系統關閉動畫時不呼吸，輪到的那塊靜態 100%。

**換區文字**：第一區「先刷右上」（一開始沒有東西可以「換」），之後「换到右下」「换到左下」「换到左上」。文字和象限講同一件事，要不要只留給讀屏見待確認 24。

**震動**（刷牙時多半不看螢幕）：

| 事件 | 震動模式 | 時機 |
|---|---|---|
| 換區 | 兩下短震（60ms、停 100ms、60ms） | 0:30、1:00、1:30 |
| 刷滿兩分鐘 | 一下長一點的震（300ms） | 2:00，和勾一起 |

- 一次計時最多 4 次，不會比每 30 秒一次更頻繁；只在計時中、齿守在前景時震；暫停、提前結束、補記都不震。
- 照系統的設定：用通知類的震動（`VibrationAttributes.USAGE_NOTIFICATION`，Android 12 以下用對應的 AudioAttributes），系統的「通知震動」關掉或調低時跟著；
  手機在靜音模式（不響也不震）時不震；沒有震動馬達的手機不震。權限是 `VIBRATE`（一般權限，不跳授權）。App 裡要不要加關閉開關見待確認。
- 出處：https://developer.android.com/reference/android/os/VibrationAttributes

**你知道吗的節奏**（取代「整段逐字平均撒在兩分鐘」）：這一輪要揭示的那段拆成句子（以。！？；結尾），一句一句出現，對齊換區；最後一句和勾一起出現。

| 區段 | 句子 | 出現時機 |
|---|---|---|
| 右上 | 第 1 句 | 0:00（開始計時） |
| 右下 | 第 2 句 | 0:30 |
| 左下 | 第 3 句 | 1:00 |
| 左上 | 第 4 句 | 1:30 |
| 刷滿 | 最後一句（第三輪是「今天可以试试」那句） | 2:00，和勾一起 |

- 句子比 5 句多：最後一句照樣和勾一起，其他的平均分到四個換區；比 5 句少：從 0:00 起一區一句，最後一句還是和勾一起。只有一句（例如「不建议。」）：只在刷滿時出現。
- 每句淡入（motionScheme slow effects）；還沒出現的句子先佔位，版面不跳。關閉動畫時直接出現。
- 提前結束：已經出現的句子留著，後面接「……」，不算解鎖（和原本一樣）。

**睡前的深色版**：睡前和熬夜後護理的計時頁用同一個種子色的深色色票（MCU `SchemeTonalSpot`，isDark）；早上、午間是淺色。
主題色的意義不變：種子色還是「今天完成幾輪」那一個，只是明暗不同；所以三個時段的感覺也不一樣（早上茶棕、午間麥稈金，睡前是深色的黃綠或綠）。
系統列的圖示跟著換成淺色。出處：MD3 choosing a scheme（一套色彩方案描述淺色和深色兩種主題的所有顏色）https://m3.material.io/styles/color/choosing-a-scheme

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

### 每日階段與提前開始

規則：每日階段的開放時間全部從開場填的作息算（`data/Rules.kt` 的 `Stages`），不寫死鐘點。沒回答作息題＝用預設作息 07:30 起床、23:30 入睡（也是開場時間選擇器的預設值）。

| 階段 | 依據的作息 | 開放時間（預設作息時） | 可提前的範圍 |
|---|---|---|---|
| 早上 | 起床 | 一天的起點＝起床前 2 小時（05:30） | 不能提前 |
| 午間 | 起床 | 起床後 3.5 小時（11:00） | 不能提前 |
| 睡前 | 入睡 | 入睡前 5.5 小時（18:00），到下一個一天的起點 | 開放前 30 分鐘內＝入睡前 6 小時起（17:30）；只能從睡前那一列直接去計時 |
| 熬夜後護理 | 入睡＋睡前刷牙 | 睡前刷完 60 分鐘後（照舊） | 不能提前 |

- **Prob09 的根因**：小程式第六輪的規則照搬過來——睡前固定從 18:00 開始（`BEDTIME_CLOCK`），「睡前開始前 3 小時內可以提前」也是固定的（`EARLY_BEDTIME_MIN = 180`，＝15:00 起）。
  兩個數字都沒用到你填的入睡時間；作息只用來算一天的起點和早上結束。所以下午 4:54 睡前那一列可以點，直接去計時。
- **3.5 和 5.5 小時**：用預設作息算出來剛好是原本的 11:00 和 18:00，沒改作息的人行為不變；改了作息就跟著移動。
  小程式原本午間是「起床後 3 小時，限制在 11:00～15:00」，現在改成全部照起床時間算。
- **提前範圍 30 分鐘**：你說確認之前用最保守（最短）的範圍。我提的選項是 30／60／90 分鐘（待確認）。
- **範圍以外**：核取方塊停用、「开始刷」不出現，計時頁也不會把這一次算進還沒開放的階段。
- **順序**：睡前的開放時間不早於午間（醒著不到 9 小時的作息，午間會是空的）。
- **跨午夜**：全部用「從一天的起點算起的分鐘」比較（`T.logical`），入睡在午夜之後也對；換時區照手機目前的時區算（和原本一樣）。

### 文字動效與自稱

- **打字效果只在 welcome 用一次**：開場 N0 的金句第一次出現時逐字出現，之後（回到 N0、重開 App）直接顯示完整的句子，不重播。其他地方不用打字效果。
- **金句**一字不改，只在逗號後斷成兩拍：「你可能是盘子，」→ 停半拍 →「但牙齿不是……」→ 正文和按鈕。讀屏一次讀完整句；關閉動畫時直接完整顯示。
  （【任務】的 M1 寫成「但你牙齿不是啊」，和定稿的金句不一樣；照定稿，沒改。）
- **App 自稱「我」**：N0 自稱「我」，N5 的「齿守会这样陪你」改成「我会这样陪你」。其他提到「齿守」或「我们」的地方列在待確認，沒有一起改。

### 動效（M1～M5，Figma motion 頁）

修改前後的截圖在 `docs/ui-r3/`（411dp、360dp 各一組修改前和修改後）；動效的螢幕錄影在 `docs/ui-r3/motion/`（M1～M5，模擬器錄的，冷啟動比實機慢）。

設計稿在 Figma「Ch!Sho」的 Motion 頁（每個動效一個 section，裡面一支手機畫面＋一張規格卡）；只改了 Motion 頁，其他頁沒動。
「素材」section（5:2）是 IconResource 的桌面圖示 SVG 匯入（只轉格式），M1、M3、M4 的品牌圖和牙齒山都是它的複製。

原則：每個動效只在一個時刻出現一次（M1～M4 都是開場，每個人看一次）；每天都會看到的只有 M5，所以 M5 最安靜（只有透明度、沒有位移）。
時間用 MD3 Expressive 的 motionScheme（彈簧）。要加延遲的地方（Compose 的彈簧不能延遲），用 MD3 給其他平台的 cubic-bezier 近似＋tween：
expressive default spatial (0.38, 1.21, 0.22, 1.00) 500ms、slow spatial (0.39, 1.29, 0.35, 0.98) 650ms、default effects (0.34, 0.80, 0.34, 1.00) 200ms、
slow effects (0.34, 0.88, 0.34, 1.00) 300ms（https://m3.material.io/styles/motion/overview/specs ）。spatial 會微微過衝，effects（顏色、透明度）不過衝。

| 編號 | 動效 | Figma 節點 | 時長 | 緩動 | 延遲 | 關閉動畫時 |
|---|---|---|---|---|---|---|
| M1 | 開場：品牌圖出現 → 金句兩拍逐字 → 正文和按鈕 | section 6:2（畫面 6:3、規格 6:43） | 品牌圖 300ms；每字 70ms、兩拍之間停 500ms；正文 200ms＋往上 8dp 500ms | 品牌圖 slow effects＋0.9→1 default spatial；正文、按鈕 default effects／default spatial | 金句 400ms 起；正文在打完後 120ms；按鈕再晚 60ms | 金句、正文、按鈕直接完整出現；只播一次（`OobeState.openingTyped`） |
| M2 | 結果頁：最後一題的「下一步」縮小、變形、飛進「最值得先做的一件事」的右下角，換成卡片自己的類別圖示 | section 7:2（畫面 7:3、規格 7:92） | 舊頁淡出 150ms；飛 ≈650ms；交接 150ms | 舊頁 emphasized accelerate；飛 slow spatial（彈簧）；顏色跟著飛的進度；交接 fast effects | 150ms（舊頁淡出後）；另一張卡的圖示晚 60ms、0.8→1 | 兩張卡的類別圖示直接出現，不飛 |
| M3 | N5：牙冠從格子上方掉下來，落在大地上＝預設桌面圖示 | section 9:2（畫面 9:3、規格） | 650ms | expressive slow spatial（微微過衝再回到地面，不彈跳、不震畫面） | 進 N5 後 450ms | 直接是落地後的樣子 |
| M4 | 進 N5：舊頁（連同卡片裡的類別圖示）淡出 → 換色 → 四列錯開出現 → 桌面圖示旅程 | section 8:2（畫面 8:3、規格 8:216） | 舊頁 150ms；換色 slow effects；每列 200ms 淡入＋8dp 500ms；徽章 0.6→1 | 舊頁 emphasized accelerate；列 default effects／default spatial | 換色 150ms 起；列 210ms 起每列晚 60ms；旅程的另外三格 1100ms 起每格晚 60ms | 直接換頁、直接換色、全部直接出現 |
| M5 | 計時：輪到的象限呼吸 | section 9:32（淺色、深色兩支畫面＋規格） | 亮、暗各 1000ms | standard (0.2, 0, 0, 1)，不過衝 | — | 不呼吸，靜態 100% |

Figma 和 App 的差異（寫在這裡，免得以為是做錯）：
- Figma 的形狀是 Star＋圓角做的近似（標了「近似」），App 用真正的 MaterialShapes；Figma 的計時環是普通圓弧，App 是官方的 `CircularWavyProgressIndicator`。字型 Figma 用 Noto Sans SC。
- M2 的起點：Figma 畫的是背景的大形狀飛進卡片；App 裡選了最後一題的答案之後，背景形狀已經變成「下一步」按鈕，所以實際是從按鈕的膠囊飛過去。終點、時間一樣。
- M4 的「连续记录，桌面图标会变」：App 裡和第一格一起在 450ms 淡入；Figma 這一行沒有加關鍵幀（Figma MCP 的呼叫額度用完了），靜態畫面一樣。

### 出處網址（2026-12-13、12-14 讀取）

- 客製化：https://m3.material.io/foundations/customization
- 動效（spring、motion scheme）：https://m3.material.io/styles/motion/overview/how-it-works 、https://m3.material.io/styles/motion/overview/specs
- 色彩方案（淺色、深色）：https://m3.material.io/styles/color/choosing-a-scheme
- 非文字對比：https://www.w3.org/WAI/WCAG22/Understanding/non-text-contrast.html
- 震動：https://developer.android.com/reference/android/os/VibrationAttributes
- 清單：https://m3.material.io/components/lists/specs 、https://m3.material.io/components/lists/guidelines
- 卡片：https://m3.material.io/components/cards/guidelines
- 形狀：https://m3.material.io/styles/shape/overview-principles
- 動效時長和 easing：https://m3.material.io/styles/motion/easing-and-duration/tokens-specs
- 進度指示器：https://m3.material.io/components/progress-indicators/specs 、https://m3.material.io/components/progress-indicators/guidelines
- 間距：https://m3.material.io/foundations/layout/grids-spacing/spacing
- 閃爍：https://www.w3.org/WAI/WCAG22/Understanding/three-flashes-or-below-threshold.html
- Compose 的數值：material3 1.5.0 原始碼（`Checkbox.kt`、`ListItem.kt`、`ListItemDefaults.kt`、`tokens/ListTokens.kt`、`tokens/CircularProgressIndicatorTokens.kt`、`tokens/MotionTokens.kt`、`MaterialShapes.kt`）

## 提示的時間和頻率

Android 版**沒有系統通知**（沒有通知權限、沒有排程）：下面的提示都要使用者自己打開齿守才會看到（計時中的震動也是）。時間用預設作息（起床 07:30、入睡 23:30）算；改了作息會跟著移動。

| 提示 | 什麼時候出現 | 頻率 |
|---|---|---|
| 「开始刷」按鈕（首頁那個時段的卡） | 早上 05:30–11:00、午間 11:00–18:00、睡前 18:00–隔天 05:30（跟著作息移動，見「每日階段與提前開始」）；睡前那一列 17:30 起可以提前開始 | 每個時段一張卡，刷完就變成勾 |
| 第一次刷牙卡 | 開場結束、還沒計時刷過時，在首頁最上面；寫建議時間（早上 07:45、睡前 23:00） | 一輩子一次 |
| 睡前兩題（只喝白開水？→ 会熬夜吗？） | 睡前刷滿兩分鐘、圓環收成勾後 1 秒 | 每晚最多一輪；刷完又吃了，卡片改成「再刷一次」 |
| 早上補問昨晚 | 隔天第一次打開齿守（05:30 以後），昨晚刷了睡前牙但沒回答白開水那題 | 每天最多一次，回答了才關 |
| 熬夜後護理卡 | 回答「会熬夜」，而且睡前刷完 60 分鐘後還打開齿守 | 每晚最多一次 |
| 你知道吗 | 計時的時候一句一句出現，對齊換區；最後一句和勾一起 | 每次計時 |
| 震動 | 計時中換區時（0:30、1:00、1:30）震兩下；刷滿兩分鐘震一下長的 | 每次計時最多 4 次；照系統的震動設定 |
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
4. **深色主題**：小程式只有淺色。Android 目前只有睡前、熬夜後護理的計時頁用深色（同一組種子色產生的深色色票，`StageSchemesDark`）；其他頁面跟不跟系統的深色模式，建議之後再決定。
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
17. **要不要告訴使用者圖示換了**：開場 N5 的下半頁現在有一次「桌面圖示旅程」（现在／7 天／14 天／30 天），先讓使用者知道會換；換的當下還是什麼都不說。建議先這樣，實機看各家桌面換圖示的行為（18）再決定要不要在換的時候提示。
18. **桌面捷徑消失**：有些桌面（包括 Pixel）在入口換掉時，會把主畫面上的捷徑拿掉、只留在 App 列表；各家 ROM 的行為不同，需要實機確認。
19. **星球有兩個意思**：日曆的牙齒星球＝這一週的水位到一半；桌面的牙齒星球＝連續 30 天。同一個圖案代表兩件事，要不要區分？
20. **首頁 hero**：目前只有「第一次刷牙」（你的決定）。另一個做法是「當天下一個要做的階段」：一天開始時是第一次刷牙，做完之後換成下一個階段的「开始刷」。建議改成後者——第一次刷牙之後首頁還有 hero，而且「开始刷」會從清單尾端移到 hero（見 22）。
21. **區段標題的文字**：目前沿用原本就有的「刷牙」和「甜饮和甜食」。「刷牙」和下面的「早上刷牙」有兩個字重複；要不要換成別的標題由你定（不改階段名稱）。
22. **清單尾端的「开始刷」按鈕**：MD3 lists guidelines 說清單尾端要放動作時用圖示按鈕，文字按鈕不在清單尾端允許的元素裡。目前保留（文案不變）。建議跟著 20 移到 hero；不移的話可以改成圖示按鈕（文字只給讀屏）。
23. **卡冊的前置圖示**：卡冊的卡如果再放前置圖示，會和右下角的類別圖示一樣講主題，所以只留類別圖示。每張卡的圖示在 `data/Content.kt` 的 `Cards.badge`，形狀跟著分類；請看一遍是否貼切（例如 T3 牙線＝`gesture`）。
24. **換區文字**：環下方的「换到右上」和象限高亮講同一件事。目前保留文字（文案不改）。也可以改成只給讀屏朗讀，畫面只留高亮。建議先保留，實際用過再決定。
25. **計時頁和卡冊的水波**：小程式第四輪這兩頁有水，這一輪照「層級不同就不放」一起拿掉了。要恢復哪一頁，告訴我。
26. **波浪的振幅**：0.25、一圈 9 個波。如果還覺得不夠平順，可以再降到 0.15，或改成平的（MD3 的 flat 版本）。
27. **hero 的裝飾**：hero 目前只靠容器色、字級和大按鈕。要不要也照「類別圖示」在右下角加一組（例如 Cookie9Sided＋`dentistry`）？這一輪沒加（不新增任務以外的裝飾）。
28. **深色主題下的類別圖示和灰卡**：類別圖示跟著卡片的內容色（10%／36%），深色時會自動換；做全 App 的深色主題（待確認 4）時再看一次。
29. **睡前可以提前多久**：目前 30 分鐘（你說確認前用最短的）。選項 30／60／90 分鐘。建議維持 30：早睡的人改「我的 → 作息」，開放時間就跟著提前。
30. **App 裡的震動開關**：目前只照系統的通知震動和靜音設定，App 裡沒有開關。建議先不加，等有人反映再加在「我的」。
31. **只有一句的「你知道吗」**：例如「牙刷可以和家人共用吗？」第一輪只有「不建议。」，照規則只在刷滿時和勾一起出現，刷的時候下面是空的。建議維持（答案留到最後是揭曉）；也可以改成在 1:30 出現。
32. **桌面圖示旅程的文案和圖**：「连续记录，桌面图标会变」「现在」「7 天」「14 天」「30 天」是新加的字，請你定。四格用的是 05-Alternate-Icons 的現有圖示；如果天空和太空版還不是定稿，告訴我先拿掉哪幾格（不會自己補畫）。
33. **開場 B 版的圖**：A 版文字上方換成品牌圖（預設桌面圖示）；B 版（5.9 萬年前）原本就有線稿，照舊。要不要 B 版也用品牌圖？建議維持線稿（和那段文字有關）。
34. **「你的第一件事」對應哪一列**：甜的三題 → 第三列；睡前、熬夜、继续保持 → 第二列；怎麼刷牙 → 第一列。牙线（C2）、含氟牙膏（C3）四列都沒講到，目前不標亮。建議維持（不硬湊）。
35. **「你的第一件事」和結果頁同一句**：N5 頂部用的是結果頁「最值得先做的一件事」那一句，前後兩頁出現兩次。建議先保留（這是接上剛按的按鈕），或你另外寫每件事的短版（例如「少一杯甜饮」）。
36. **其他沒自稱「我」的地方**（沒有改）：`q_n1_tip`「我们从今晚开始」、`snack_n1_know`「我们把它变成每天的习惯」、`card_h1_tip`「我们不用再靠石器了」、`opening_b_body`「我们有更好的工具」、
    `q_c1_tip`「用齿守的两分钟」、`q_keep_going`「齿守帮你记着」（這句在 N5 的「你的第一件事」裡會和「我会这样陪你」出現在同一頁）、`me_data_note`「卸载齿守」、`me_footer`「齿守 Phase 02」。
    建議：前四句的「我们」＝我和你一起，可以留；`q_c1_tip`、`q_keep_going` 改成「我」；最後兩句是指 App 本身，留著。

## 驗收清單

| 步驟 | 預期結果 |
|---|---|
| 1. 安裝後第一次打開 | 開場 N0（A 或 B 版隨機），中性灰，沒有導覽列；A 版文字上方是預設桌面圖示；金句先出「你可能是盘子，」、停一下、再出後半句，最後才出正文和按鈕 |
| 1b. 回到 N0（或重開 App） | 金句直接完整出現，不再逐字 |
| 2. 开始 → 知道／不太清楚 | 「知道」有 snackbar；「不太清楚」先看三件事 |
| 3. N2 不勾「已满 14 岁」 | 「好的，开始」是停用的；勾了才能按 |
| 4. 小測任選答案 | 右下角的形狀每一類不一樣（甜的、睡前、清潔、作息、年齡段）；選了答案變成「下一步」；再點一次同一個答案，按鈕變回形狀；答完一題顏色跟著評估變 |
| 5. 作息題 | 起床、入睡、不想回答是同一組分段清單，文字對齊；選「不想回答」時起床、入睡兩列停用 |
| 6. 結果頁 | 最後一題按「下一步」：按鈕縮小、飛進「最值得先做的一件事」的右下角；兩張卡右下角各有一組傾斜、半透明的類別圖示，背景沒有大形狀；「看看其他建议」展開／收起 |
| 6b. 結果頁 → 好，就从这件事开始 | 舊頁連同卡片裡的圖示一起淡出（沒有第一幀就消失的形狀），再換色；「我会这样陪你」，下面一句「你的第一件事：…」，對應的那一列標亮；四列是圖示徽章、依序出現；下半頁四格桌面圖示，第一格的牙冠從上面掉下來落在大地上；沒有撒花 |
| 7. 開場結束 | 現在是刷牙時段＝N6；不是＝直接到「今天」，最上面是「第一次刷牙」的大卡片（hero），下面是「刷牙」「甜饮和甜食」兩個區段 |
| 8. 開始計時 | 中間是膠囊裡的倒數；環內四個象限，輪到的那塊用深色（primary）慢慢呼吸，一眼看得出是哪塊（右上→右下→左下→左上，每 30 秒換）；第一區寫「先刷右上」，之後「换到…」；每次換區震兩下，刷滿震一下長的；你知道吗一句一句出來，最後一句和勾一起 |
| 8b. 睡前或熬夜後護理的計時 | 整頁是同色系的深色版，系統列圖示變淺色；早上、午間是淺色 |
| 8c. 手機靜音、或關掉通知震動 | 計時不震 |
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
| 23b. 補記面板：勾「这次刷满两分钟了」 | 勾了以後核取方塊不貼邊，和沒勾時在同一個位置 |
| 24. 我的 → 2 周回顾 | 沒有水波；须知卡左上 info、右下一組傾斜半透明的類別圖示（Flower＋比較）；兩週的三個數字前面有圖示 |
| 25. 我的 → 卡冊 | 沒有水波；每張卡右下有一組傾斜半透明的類別圖示，形狀跟著分類（四個分頁各一種） |
| 26. 開場 N2 | 「我已年满 14 岁」勾了以後，核取方塊和上面的文字左緣對齊、不貼邊；點整列都能勾 |
| 27. 下午 4:54（預設作息 07:30／23:30） | 睡前那一列停用、沒有「开始刷」；17:30 起可以提前開始，18:00 起正式開放 |
| 28. 我的 → 作息改成 06:00 起床、22:00 入睡 | 午間 09:30 起、睡前 16:30 起（16:00 起可以提前） |
