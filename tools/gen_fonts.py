"""霞鹜文楷 GB（LXGW WenKai GB）子集化：只留下 App 畫面上用到的字，輸出 TTF 到 app/src/main/res/font/。

用法（在 Ch1Sho/ 裡）：python -I tools/gen_fonts.py [字體來源資料夾]
- 字體來源預設是小程式專案的 Widget/fonts/src（只讀；LXGWWenKaiGB-Regular.ttf、-Medium.ttf，v1.530）。
  也可以自己從 https://github.com/lxgw/LxgwWenkaiGB/releases/tag/v1.530 下載後指定資料夾。
- 字的來源：app/src/main/res/values*/ 裡全部字串資源（畫面文字都在字串資源裡）＋數字、標點。
  改了任何字串資源都要重跑；缺的字 Android 會自動用系統字型補上（不會顯示成方框），但字形會不一致。

授權：SIL Open Font License 1.1（tools/licenses/OFL-LXGW-WenKai.txt）。OFL 允許把字體打包進 App。
保留字體名是「霞鹜」「霞鶩」「霞鹜文楷」「霞鶩文楷」和「LXGW」；子集屬於修改版，所以字體內部名稱改成 TK WenKai，
版權和授權說明保留在 name 表（和小程式 Widget/tools/gen-fonts.py 的做法一樣）。
"""
import json
import pathlib
import re
import sys
import xml.etree.ElementTree as ET

from fontTools import subset
from fontTools.ttLib import TTFont

ROOT = pathlib.Path(__file__).resolve().parent.parent
RES = ROOT / "app" / "src" / "main" / "res"
OUT = RES / "font"
DEFAULT_SRC = ROOT.parent.parent / "Widget" / "fonts" / "src"

FAMILY = "TK WenKai"
PS_FAMILY = "TKWenKai"
WEIGHTS = {
    "400": ("LXGWWenKaiGB-Regular.ttf", "Regular", "tk_wenkai_regular.ttf"),
    "500": ("LXGWWenKaiGB-Medium.ttf", "Medium", "tk_wenkai_medium.ttf"),
}
# 動態內容（數字、日期、時間）和常用標點，就算現在的文字沒用到也先放進去
EXTRA = "".join(chr(c) for c in range(0x20, 0x7F)) + "、。，：；！？「」『』（）《》【】…—–·“”‘’～％＋－×÷°・年月日周一二三四五六七八九十〇"
# 畫面上會出現的 Compose Material 3 內建字串（zh-rCN）：時間選擇器對話框的標題
EXTRA += "选择时间"


def unescape(s):
    s = re.sub(r"\\u([0-9a-fA-F]{4})", lambda m: chr(int(m.group(1), 16)), s)
    return s.replace("\\n", "\n").replace("\\'", "'").replace('\\"', '"').replace("\\@", "@").replace("\\?", "?")


def app_chars():
    chars = set(EXTRA)
    for xml in RES.glob("values*/*.xml"):
        root = ET.parse(xml).getroot()
        for el in root.iter():
            if el.tag in ("string", "item") and el.text:
                chars |= set(unescape("".join(el.itertext())))
    return {c for c in chars if c >= " " and c != "\x7f"}


def rename(font, style):
    name = font["name"]
    for rec in list(name.names):
        if rec.nameID in (1, 16):
            name.setName(FAMILY, rec.nameID, rec.platformID, rec.platEncID, rec.langID)
        elif rec.nameID in (2, 17):
            name.setName(style, rec.nameID, rec.platformID, rec.platEncID, rec.langID)
        elif rec.nameID == 4:
            name.setName(FAMILY + " " + style, 4, rec.platformID, rec.platEncID, rec.langID)
        elif rec.nameID == 6:
            name.setName(PS_FAMILY + "-" + style, 6, rec.platformID, rec.platEncID, rec.langID)
        elif rec.nameID == 3:
            name.setName("Ch1Sho:" + PS_FAMILY + "-" + style, 3, rec.platformID, rec.platEncID, rec.langID)
    name.setName("Subset of LXGW WenKai GB 1.530 (SIL OFL 1.1) for Ch1Sho Android", 10, 3, 1, 0x409)


def main():
    sys.stdout.reconfigure(encoding="utf-8")
    src = pathlib.Path(sys.argv[1]) if len(sys.argv) > 1 else DEFAULT_SRC
    chars = app_chars()
    OUT.mkdir(parents=True, exist_ok=True)
    missing_all = set()
    report = {"source": "LXGW WenKai GB 1.530", "license": "SIL OFL 1.1", "family": FAMILY, "weights": {}}
    for weight, (file, style, out_name) in WEIGHTS.items():
        font = TTFont(src / file)
        cmap = font.getBestCmap()
        have = sorted(c for c in chars if ord(c) in cmap)
        missing_all |= {c for c in chars if ord(c) not in cmap}
        opts = subset.Options()
        opts.name_IDs = ["*"]
        opts.name_languages = ["*"]
        opts.name_legacy = True
        opts.notdef_outline = True
        opts.hinting = False
        opts.layout_features = ["*"]
        sub = subset.Subsetter(opts)
        sub.populate(unicodes=[ord(c) for c in have])
        sub.subset(font)
        rename(font, style)
        font["OS/2"].usWeightClass = int(weight)
        out = OUT / out_name
        font.save(out)
        report["weights"][weight] = {"file": out_name, "bytes": out.stat().st_size, "glyphs": font["maxp"].numGlyphs}
        print(f"{weight}: {len(have)} chars -> {out_name} {out.stat().st_size / 1024:.0f} KB")
    cjk_missing = sorted(c for c in missing_all if ord(c) > 0x2E7F)
    report["chars"] = len(chars)
    report["missing"] = "".join(cjk_missing)
    (ROOT / "tools" / "fonts-report.json").write_text(json.dumps(report, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
    lic = ROOT / "tools" / "licenses" / "OFL-LXGW-WenKai.txt"
    lic.parent.mkdir(parents=True, exist_ok=True)
    lic.write_bytes((src / "OFL.txt").read_bytes())
    print(f"app chars: {len(chars)}; not in the font: {len(cjk_missing)} {''.join(cjk_missing)}")


if __name__ == "__main__":
    main()
