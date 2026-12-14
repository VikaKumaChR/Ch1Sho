"""Material Symbols Rounded：從 Google Fonts 下載 Android 格式（VectorDrawable XML），放進 app/src/main/res/drawable/。

用法（在 Ch1Sho/ 裡）：python -I tools/gen_symbols.py
- 來源：fonts.google.com/icons 的 Android 分頁下載的就是這些檔案（fonts.gstatic.com 的 materialsymbolsrounded）。
- 只在開發時下載一次、提交進 git；App 執行時不從網路載入圖示，也不用 material-icons-extended。
- 只做格式處理：拿掉 android:tint（顏色由 Compose 的 Icon 給），路徑原樣保留。
授權：Apache License 2.0（tools/licenses/LICENSE-material-symbols.txt）。
"""
import pathlib
import re
import sys
import urllib.request

ROOT = pathlib.Path(__file__).resolve().parent.parent
OUT = ROOT / "app" / "src" / "main" / "res" / "drawable"
URL = "https://fonts.gstatic.com/s/i/short-term/release/materialsymbolsrounded/{name}/{style}/24px.xml"
LICENSE_URL = "https://raw.githubusercontent.com/google/material-design-icons/master/LICENSE"

# (名稱, 樣式)：default＝描邊 400；fill1＝填色；wght600＝semibold（導覽列選中，和小程式一樣不用填色表示選中）
ICONS = [
    ("dentistry", "default"), ("dentistry", "fill1"), ("dentistry", "wght600"), ("dentistry", "wght600fill1"),
    ("calendar_month", "default"), ("calendar_month", "fill1"),
    ("person", "default"), ("person", "fill1"),
    ("arrow_back", "default"), ("chevron_left", "default"), ("chevron_right", "default"),
    ("check", "default"), ("check_circle", "fill1"), ("circle", "default"),
    ("local_cafe", "default"), ("cake", "default"), ("content_copy", "default"),
    # 開場小測的類別圖示（data/assessment.js CATEGORIES）
    ("cake", "fill1"), ("bedtime", "fill1"), ("schedule", "fill1"), ("accessibility_new", "default"),
    # 評估結果的圖示（植物的三個階段，RESULT_ICONS）
    ("psychiatry", "fill1"), ("potted_plant", "fill1"), ("local_florist", "fill1"),
    # 卡片裝飾規格（docs/DEVELOPMENT.md「卡片裝飾」）：須知的前置圖示、2 週回顧的徽章和數字列
    ("info", "default"), ("compare_arrows", "default"), ("water_drop", "default"),
    # 開場作息：起床、入睡兩列的前置圖示（入睡用下面的 bedtime；和「不想回答」的單選按鈕對齊）
    ("wb_sunny", "default"),
    # 卡冊每張卡的徽章圖示（data/Content.kt 的 Cards.badge）
    ("history_edu", "default"), ("nature_people", "default"), ("routine", "default"), ("search", "default"),
    ("cookie", "default"), ("nutrition", "default"), ("science", "default"), ("event_repeat", "default"),
    ("gesture", "default"), ("local_drink", "default"), ("stethoscope", "default"), ("face", "default"),
    ("medical_services", "default"), ("bedtime", "default"),
    # 開場 N1 牙齒山冒出的問號、N5 旅程賣關子的問號格（docs/DEVELOPMENT.md「品牌圖跟著文字動」「桌面圖示旅程」）
    ("question_mark", "default"),
    # N5 第四列（牙齿会悄悄告诉你一个小秘密）的徽章
    ("chat_bubble", "default"),
]


def res_name(name, style):
    return "ms_" + name + ("" if style == "default" else "_" + style)


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    OUT.mkdir(parents=True, exist_ok=True)
    for name, style in ICONS:
        xml = urllib.request.urlopen(URL.format(name=name, style=style), timeout=30).read().decode("utf-8")
        xml = re.sub(r'\s*android:tint="[^"]*"', "", xml)
        head = f"<!-- Material Symbols Rounded「{name}」{style}（Apache License 2.0；tools/gen_symbols.py 下載） -->\n"
        (OUT / (res_name(name, style) + ".xml")).write_text(head + xml, encoding="utf-8")
        print("ok", res_name(name, style))
    lic = ROOT / "tools" / "licenses" / "LICENSE-material-symbols.txt"
    lic.parent.mkdir(parents=True, exist_ok=True)
    lic.write_bytes(urllib.request.urlopen(LICENSE_URL, timeout=30).read())


if __name__ == "__main__":
    main()
