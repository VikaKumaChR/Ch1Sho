<p align="center">
  <img src="docs/ChiSho-Banner.png" alt="齿守 Ch!Sho" width="100%">
</p>

<h1 align="center">
  <span>齿守 Ch!Sho</span>
</h1>
<p align="center">
  <span>护牙习惯陪伴 App：刷牙的时候，齿守在旁边陪着你，一起让牙齿用得久一点。</span>
</p>
<h3 align="center">
  <a href="#功能">功能</a>
  <span> · </span>
  <a href="#安装">安装</a>
  <span> · </span>
  <a href="#更新内容">更新内容</a>
  <span> · </span>
  <a href="#路线图">路线图</a>
  <span> · </span>
  <a href="docs/DEVELOPMENT.md">开发文档</a>
</h3>

> [!NOTE]
> **Phase 02 开发中**（第 4 轮，2026-12-14）：Android 版还没有上架应用商店。齿守给的是习惯提示和口腔科普，不做诊断。

<p align="center"><strong>你可能是盘子，但牙齿不是……</strong></p>

人和蛀牙打交道的历史很长：约 5.9 万年前，就有尼安德特人用石器处理过一颗蛀牙（[Zubova 等，*PLOS One*，2026](https://doi.org/10.1371/journal.pone.0347662)）。今天我们有了更好的工具——一把牙刷，两分钟——难的是把它变成每天的习惯。

齿守的灵感来自我们两个人自己的牙齿：牙齿其实不太耐用，需要每天花力气维护。它面向中国大陆 16～40 岁的用户，先做了微信小程序（[Ch1Sho-MiniVer](https://github.com/VikaKumaChR/Ch1Sho-MiniVer)），这里是 Android 版。

## 功能

一天里，你会在这几个时候打开齿守：

<table>
  <tr>
    <td width="33%" valign="top">
      <img src="docs/readme/01-quiz-result.png" alt="小测结果：你的护牙习惯" width="100%"><br>
      <strong>护牙习惯小测</strong><br>
      第一次打开时回答 10 道题：一天喝几杯奶茶、一杯要喝多久、刷完牙还吃不吃东西、牙缝怎么清理……答完只给一件最值得先做的事，比如“甜饮不用一下子戒掉。先试试少一杯”。不打分，也不贴标签。
    </td>
    <td width="33%" valign="top">
      <img src="docs/readme/02-timer.png" alt="早上刷牙的两分钟计时" width="100%"><br>
      <strong>两分钟刷牙计时</strong><br>
      早上 7:40 点“开始刷”。圆环里分成右上、右下、左下、左上四块，每 30 秒换一块，换的时候手机震两下，刷牙时不用一直看屏幕。下面一句一句出现一段“你知道吗”，刷满两分钟正好读完。
    </td>
    <td width="33%" valign="top">
      <img src="docs/readme/03-bedtime.png" alt="睡前刷完：到睡着前，只喝白开水？" width="100%"><br>
      <strong>睡前那一次</strong><br>
      晚上 10 点半刷睡前那一次，计时页换成深色。刷满两分钟，圆环收成一个勾，接着问“到睡着前，只喝白开水？”和“今晚会熬夜吗？”。刷完又吃了东西，睡前那一栏会变成“再刷一次”。
    </td>
  </tr>
  <tr>
    <td width="33%" valign="top">
      <img src="docs/readme/04-sugar.png" alt="今天：记下了一杯甜饮" width="100%"><br>
      <strong>甜饮和甜食</strong><br>
      下午喝了一杯奶茶，在“今天”点“记一杯甜饮”就记下了，点错了可以撤销。甜饮按杯记，甜食按次记；第一次记之前，会先说明为什么要记甜的。
    </td>
    <td width="33%" valign="top">
      <img src="docs/readme/05-calendar.png" alt="日历和牙齿星球" width="100%"><br>
      <strong>日历和牙齿星球</strong><br>
      每天的颜色对应那天刷完了几次；点开一天，能看到那天每一次刷牙、睡前有没有只喝白开水、记了几次甜的。这一周的水位过半，日历下方会出现一颗手绘的牙齿星球。
    </td>
    <td width="33%" valign="top">
      <img src="docs/readme/06-cards.png" alt="卡册：早晚两次，哪一次更重要？" width="100%"><br>
      <strong>卡册</strong><br>
      早上、午间、睡前三次都刷完，当天那张“你知道吗”就收进卡册。卡片分牙齿知识、牙科历史、牙医在想什么、护理工具四类，一共 17 张，每张都标了出处，比如国家卫生健康委 2026 年全国爱牙日的核心信息。
    </td>
  </tr>
</table>

还有这些：

- **补记**：刷过了只是忘了点，点那一栏就能补上，这次会标注为“补记”。
- **熬夜后护理**：睡前回答了“会熬夜”，刷完一小时后还开着齿守，“今天”会多一栏“熬夜后护理”，提醒你真正睡前再刷一次。
- **时段跟着作息走**：早上、午间、睡前从几点开始，按开场填的起床和入睡时间算。习惯 22 点睡的人，睡前那一次也会跟着提前。
- **一周的水位**：“今天”的背景是这一周的水位，这一周记录得越完整，水越高。
- **主题色**：界面的颜色跟着今天刷了几次变化，一次没刷是茶棕色，三次都刷完是绿色。
- **2 周回顾**：用满两周，在“我的”里对照第 1 周和第 2 周：每天刷几次牙、记了几次甜的、几晚刷完只喝白开水。

## 安装

Android 版还没有上架应用商店，也还没有发布安装包，目前需要从源代码构建。支持 Android 7.0 及以上的手机。

<details open>
<summary><strong>用 Android Studio 构建</strong></summary>
<br/>

1. 下载或克隆这个仓库，用 Android Studio 打开仓库文件夹。
2. 等 Gradle 同步完成，连接手机（或打开模拟器），点 Run。

</details>

<details>
<summary><strong>用命令行构建</strong></summary>
<br/>

需要 JDK 17 或更新版本（Android Studio 自带的即可）和 Android SDK。在仓库根目录运行：

```powershell
.\gradlew.bat assembleDebug
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

macOS 和 Linux 用 `./gradlew assembleDebug`。安装包在 `app/build/outputs/apk/debug/`。

</details>

## 更新内容

**Phase 02 第 4 轮（2026-12-14）**

- 开场的金句一个字一个字出现时，桌面图标里的山脊和牙冠跟着从大地里升起来。
- “你知道怎么刷牙、怎么护牙吗？”这一页，牙冠缩一下再探出头，冒出两个问号。
- “我会这样陪你”改成以牙齿为主角：“睡前刷完，让牙齿只和白开水一起过夜”“每杯甜饮、每次甜食，都替牙齿记下来”“刷牙时，牙齿会悄悄告诉你一个小秘密”。
- 连续记录那一栏只露出“现在”这一格，后面三格是问号。

<details>
<summary><strong>往期更新</strong></summary>
<br/>

| 轮次 | 日期 | 重点 |
| --- | --- | --- |
| 第 3 轮 | 2026-12-14 | 早上、午间、睡前的开放时间跟着作息走，睡前最多提前 30 分钟；计时圆环里正在刷的那一块更容易认出来，换位置时手机会震；睡前和熬夜后的计时页用深色；小测和卡片的右下角有对应主题的图形 |
| 第 2 轮 | 2026-12-13 | 勾选框对齐；“今天”分成“刷牙”和“甜饮和甜食”两部分；水波只留在“今天”和日历；计时圆环的波浪变得平缓 |
| 桌面图标 | 2026-12-13 | 桌面图标跟着连续记录变化 |
| 迁移 | 2026-12-12 | 从微信小程序搬到 Android：开场与小测、刷牙计时、三个时段、甜饮甜食、日历、卡册、2 周回顾；文案和规则与小程序一致 |

</details>

## 路线图

**Phase 01：微信小程序**（开发中，还没上线）：[Ch1Sho-MiniVer](https://github.com/VikaKumaChR/Ch1Sho-MiniVer)

**Phase 02：Android（进行中）**

- [x] 从小程序搬过来：开场与小测、刷牙计时、三个时段、甜饮甜食、日历、卡册、2 周回顾
- [x] 换位置时的震动、睡前的深色计时页
- [x] 桌面图标跟着连续记录变化
- [ ] 真机测试（目前在模拟器上验证）
- [ ] 刷牙提醒（做法还在讨论）
- [ ] 隐私政策，上架应用商店
- [ ] 请执业牙医审阅健康相关的内容
- [ ] 第一批用户试用与反馈

**之后（展望，尚未排期）**

- 饮食习惯与作息时段的分析
- 根据自己的记录给出建议

## 设计理念

- **诚实而温和**：不吓人、不羞辱、不打分；需要注意的事平和地直说。
- **健康内容有出处**：和健康有关的句子只来自白名单（国家卫生健康委 2026 年全国爱牙日核心信息等），措辞不比原文更强；出处统一放在卡册。
- **一个信息只呈现一次**：同一件事只放在一个地方，只用一种方式强调。
- **遵循 Material Design 3**：按钮、列表、颜色、动效都以 Material Design 3 的官方规范为准。
- **少打扰**：一次计时最多震 4 次；开场的动画只播一次；手机设置里关掉动画，齿守的动画也会停下。

## 隐私

- 齿守没有联网权限，只申请了震动权限。
- 刷牙和饮食记录、小测答案只存在这台手机里；系统备份和换机迁移都不会带走。
- 回答小测和记录甜的之前，开场会先征得你的同意，并确认已满 14 岁。
- “我的 → 初始化并删除所有数据”一次清空所有记录，回到开场。

## 开发与致谢

- 开发文档：[docs/DEVELOPMENT.md](docs/DEVELOPMENT.md)（界面规则、动效、提示的时间和频率、数据字段、依赖、待确认的问题、验收清单；繁体中文）。
- 用 Kotlin 和 Jetpack Compose 编写，界面组件来自 Material 3。
- 字体：[霞鹜文楷](https://github.com/lxgw/LxgwWenKai)（SIL OFL 1.1）；图标：[Material Symbols](https://github.com/google/material-design-icons)（Apache 2.0）；手绘线条：[perfect-freehand](https://github.com/steveruizok/perfect-freehand)（MIT）。授权文本在 [`tools/licenses/`](tools/licenses)。
