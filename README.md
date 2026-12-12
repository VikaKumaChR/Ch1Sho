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
| 四區呼吸計時環（手刻） | `CircularWavyProgressIndicator`＋「换到…」文字 | 官方元件；區域改用文字提示（待確認） |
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

`python -I tools/gen_icon.py`（來源只讀：`../IconResource/ChiSho-Icon-Default.svg`、`../../Widget/ChiSho-Icon-Default-rounded-1024.png`）。

| 來源 | Android 資源 | 圖層／密度 | 轉換方式 | 和原圖的差異 |
|---|---|---|---|---|
| SVG `00-background` | `drawable/ic_launcher_background.xml` | 背景層 | 路徑原樣轉 VectorDrawable；矩形鋪滿 108dp | 外圍 18dp（桌面做視差、縮放時才露出）只有背景色 |
| SVG `01-ridge` | 同上 | 背景層 | 原樣 | 遠山停在原圖邊界，不往外延伸 |
| SVG `02-crown-fill`、`03-crown-ink`、`04-earth` | `drawable/ic_launcher_foreground.xml` | 前景層 | 原樣（大地壓在牙根上，所以和牙冠同層） | 大地停在原圖邊界，不往外延伸 |
| SVG `03-crown-ink`、`04-earth` | `drawable/ic_launcher_monochrome.xml` | 單色層（Android 13 主題圖示） | 原樣、填黑（系統只看 alpha） | 單色版沒有牙冠內部的米色（選哪幾層待確認） |
| 上面三層 | `mipmap-anydpi-v26/ic_launcher(_round).xml` | Android 8 起 | adaptive-icon | 遮罩形狀由桌面決定（圓、方圓、水滴…），原圖四角會被切掉 |
| 扁平 PNG（1024 圓角版） | `mipmap-{m,h,xh,xxh,xxx}hdpi/ic_launcher.png` | 48／72／96／144／192px | 縮小（LANCZOS） | 無（顏色抽查和 SVG 一致） |
| 同上 | `…/ic_launcher_round.png` | 同上 | 內切圓遮罩 | 四角切成圓形 |

對位：1024 的原圖對到 108dp 中間 72dp（每邊留 18dp）。官方文件說「the inner 66x66 dp of the icon appears within the masked viewport」、
外圍 18dp 留給遮罩和視差。牙冠離中心最遠約 28.4dp，在 66dp 安全區內；但遮罩只露 66dp 的桌面，原圖最外圈約 3dp（遠山和大地的邊）會被切掉（待確認）。
來源：<https://developer.android.com/develop/ui/views/launch/icon_design_adaptive>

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
8. **四區呼吸環**：改成官方波浪進度＋「换到…」文字。要不要在環上分四段？
9. **我的 → 作息小字**：原句後半提到提醒，Android 不成立。建議改成「起床时间用来分开早上和午间。」或拿掉（目前拿掉）。
10. **單色圖示**：目前是牙冠輪廓＋大地；也可以只用牙冠輪廓。
11. **圖示對位**：原圖對 72dp（目前）或 66dp（所有桌面都看得到整張，但 72dp 遮罩的桌面四周會露出背景色）。
12. **時區**：和小程式一樣用手機目前的時區算「哪一天」；換時區不搬舊紀錄。
13. **App 語言**：手機語言不是中文時，Material 內建字串（例如時間選擇器標題）會是英文。要不要固定 App 語言為簡體中文？
14. **計時中被系統殺掉**：計時狀態用 `rememberSaveable`＋開機時鐘（elapsedRealtime）保存；程序在背景被系統殺掉再回來的行為沒有測過。建議驗收時試一次（開發人員選項「不保留活動」）。

## 驗收清單

| 步驟 | 預期結果 |
|---|---|
| 1. 安裝後第一次打開 | 開場 N0（A 或 B 版隨機），中性灰，沒有導覽列 |
| 2. 开始 → 知道／不太清楚 | 「知道」有 snackbar；「不太清楚」先看三件事 |
| 3. N2 不勾「已满 14 岁」 | 「好的，开始」是停用的；勾了才能按 |
| 4. 小測任選答案 | 右下角圖示變成「下一步」；再點一次同一個答案，按鈕變回圖示；答完一題顏色跟著評估變 |
| 5. 作息題選「不想回答」 | 兩個時間欄位停用 |
| 6. 結果頁 | 不錯的地方、最值得先做的一件事；「看看其他建议」展開／收起 |
| 7. 開場結束 | 現在是刷牙時段＝N6；不是＝直接到「今天」，最上面有「第一次刷牙」 |
| 8. 開始計時 | 波浪圓環倒數兩分鐘，「换到…」四次，你知道吗一個字一個字出來；滿兩分鐘圓環收成勾 |
| 9. 睡前刷完 | 1 秒後問「只喝白开水？」→「会熬夜吗？」 |
| 10. 記一杯甜飲（第一次） | 先說明為什麼要記；記下後 snackbar 可撤銷；睡前刷完之後記＝睡前卡變「再刷一次」 |
| 11. 日曆 | 今天用今天的狀態色填滿；點今天看到各階段、白開水（可改）、甜的和一句建議；水裡有三顆游泳的牙齒，水到一半星球才出現 |
| 12. 主題色 | 今天完成 0 輪茶棕、2 輪黃綠、3 輪綠（1 輪在茶棕和黃綠之間）；3 輪而且這晚出現熬夜後護理：薄荷綠 |
| 13. 我的 → 卡冊 | 只有完整解鎖的卡；點開看出處、复制链接 |
| 14. 我的 → 作息 | 時間選擇器（24 小時制），存檔後一天的起點跟著變 |
| 15. 我的 → 调整牙齿卫生状况 | 從小測開始，看完結果回到「我的」，打卡紀錄不變 |
| 16. 我的 → 初始化并删除所有数据 | 確認後回到開場，所有紀錄都不見 |
| 17. 系統設定 → 開發人員選項 → 動畫時長縮放＝關 | 星球、水波、變形都不動，直接切換 |
| 18. 桌面圖示 | 牙冠在中間；長按桌面 → 主題圖示（Android 13+）有單色版 |
| 19. 返回手勢 | 卡冊／回顧／計時往回滑有預覽動畫 |
