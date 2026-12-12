"""
App 圖示：把分層 SVG 轉成 Android 自適應圖示（adaptive icon），只轉格式、不改造型和配色。

  python -I tools/gen_icon.py [分層 SVG] [扁平 PNG]

預設來源（都只讀）：
- 分層 SVG：../IconResource/ChiSho-Icon-Default.svg（1024×1024；圖層 00-background、01-ridge、02-crown-fill、03-crown-ink、04-earth；
  路徑只用 M／L／Q／Z，沒有 transform、fill-rule，VectorDrawable 能直接吃）
- 扁平 PNG：../../Widget/ChiSho-Icon-Default-rounded-1024.png（設計稿輸出的圓角版，顏色和 SVG 一致）

輸出（app/src/main/res）：
- drawable/ic_launcher_background.xml：00-background＋01-ridge
- drawable/ic_launcher_foreground.xml：02-crown-fill＋03-crown-ink＋04-earth（大地壓在牙根上，所以和牙冠同一層）
- drawable/ic_launcher_monochrome.xml：03-crown-ink＋04-earth（Android 13 主題圖示用；系統只看 alpha）
- mipmap-anydpi-v26/ic_launcher.xml、ic_launcher_round.xml：自適應圖示（背景、前景、單色三層）
- mipmap-{mdpi…xxxhdpi}/ic_launcher.png、ic_launcher_round.png：Android 7.x（API 24、25）用的點陣圖，從扁平 PNG 縮小；
  圓形版是扁平 PNG 內切圓（圓角版的圓角比內切圓小，切出來沒有透明缺角）

對位：自適應圖示每層 108dp，遮罩最大只露出中間 72dp。整張 1024 的原圖對到中間 72dp（＝原圖就是使用者看到的那一塊），
所以 VectorDrawable 的 viewport 是 1536（1024 × 108 ⁄ 72），原圖的路徑原封不動放在 translate(256, 256) 的 group 裡。
牙冠在原圖 x 164–865、y 318–731，換算後離中心最遠約 28.4dp，在 66dp 安全區（半徑 33dp）內。
外圍 18dp（只有桌面做視差、縮放動畫時才會露出）只把背景色鋪滿；遠山和大地不往外延伸（不改造型，見 README 圖示轉換表）。
"""
import json
import os
import re
import sys

import numpy as np
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
RES = os.path.join(ROOT, "app", "src", "main", "res")
SVG = sys.argv[1] if len(sys.argv) > 1 else os.path.join(ROOT, "..", "IconResource", "ChiSho-Icon-Default.svg")
PNG = sys.argv[2] if len(sys.argv) > 2 else os.path.join(ROOT, "..", "..", "Widget", "ChiSho-Icon-Default-rounded-1024.png")

ART = 1024
VIEW = ART * 108 // 72  # 1536
OFF = (VIEW - ART) // 2  # 256
DENSITIES = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
LAYERS = ["00-background", "01-ridge", "02-crown-fill", "03-crown-ink", "04-earth"]


def read_layers(path):
    s = open(path, encoding="utf-8").read()
    if re.search(r"transform=|fill-rule|stroke=", s):
        sys.exit("SVG 有 transform／fill-rule／stroke：這支轉換程式沒處理，請先確認")
    out = {}
    for m in re.finditer(r'<g id="([^"]+)">(.*?)</g>', s, re.S):
        items = []
        for tag, attrs in re.findall(r"<(path|rect)([^>]*)/>", m.group(2)):
            fill = re.search(r'fill="(#[0-9A-Fa-f]{6})"', attrs).group(1).upper()
            if tag == "rect":
                w = float(re.search(r'width="([\d.]+)"', attrs).group(1))
                h = float(re.search(r'height="([\d.]+)"', attrs).group(1))
                items.append({"rect": (w, h), "fill": fill})
            else:
                d = re.search(r' d="([^"]+)"', attrs).group(1)
                if set(re.findall(r"[A-Za-z]", d)) - set("MLQZ"):
                    sys.exit("路徑用到 M／L／Q／Z 以外的指令")
                items.append({"d": d, "fill": fill})
        out[m.group(1)] = items
    missing = [k for k in LAYERS if k not in out]
    if missing:
        sys.exit("SVG 少了圖層：" + ", ".join(missing))
    return out


def vector(paths_xml, comment, bleed_fill=None):
    bleed = ""
    if bleed_fill:
        bleed = f'    <path android:fillColor="{bleed_fill}" android:pathData="M0,0H{VIEW}V{VIEW}H0Z" />\n'
    return (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        f"<!-- {comment}\n     由 tools/gen_icon.py 從 {os.path.basename(SVG)} 產生，不要手改。 -->\n"
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
        '    android:width="108dp"\n    android:height="108dp"\n'
        f'    android:viewportWidth="{VIEW}"\n    android:viewportHeight="{VIEW}">\n'
        + bleed
        + f'    <group android:translateX="{OFF}" android:translateY="{OFF}">\n'
        + paths_xml
        + "    </group>\n</vector>\n"
    )


def paths(layers, names, color=None):
    xml = ""
    for n in names:
        for it in layers[n]:
            if "d" in it:
                xml += f'        <!-- {n} -->\n        <path android:fillColor="{color or it["fill"]}" android:pathData="{it["d"]}" />\n'
    return xml


def write(rel, text):
    p = os.path.join(RES, rel)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w", encoding="utf-8", newline="\n") as f:
        f.write(text)
    return rel


def main():
    layers = read_layers(SVG)
    bg = layers["00-background"][0]
    assert "rect" in bg and bg["rect"] == (ART, ART), "背景應該是鋪滿的 rect"
    files = []
    files.append(write("drawable/ic_launcher_background.xml", vector(
        paths(layers, ["01-ridge"]), "自適應圖示：背景層（00-background 鋪滿 108dp＋01-ridge 遠山）", bleed_fill=bg["fill"])))
    files.append(write("drawable/ic_launcher_foreground.xml", vector(
        paths(layers, ["02-crown-fill", "03-crown-ink", "04-earth"]), "自適應圖示：前景層（02-crown-fill、03-crown-ink、04-earth）")))
    files.append(write("drawable/ic_launcher_monochrome.xml", vector(
        paths(layers, ["03-crown-ink", "04-earth"], color="#FF000000"), "自適應圖示：單色層（Android 13 主題圖示；03-crown-ink＋04-earth，系統只看 alpha）")))
    adaptive = (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        "<!-- 由 tools/gen_icon.py 產生 -->\n"
        '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
        '    <background android:drawable="@drawable/ic_launcher_background" />\n'
        '    <foreground android:drawable="@drawable/ic_launcher_foreground" />\n'
        '    <monochrome android:drawable="@drawable/ic_launcher_monochrome" />\n'
        "</adaptive-icon>\n"
    )
    files.append(write("mipmap-anydpi-v26/ic_launcher.xml", adaptive))
    files.append(write("mipmap-anydpi-v26/ic_launcher_round.xml", adaptive))

    # Android 7.x 的點陣圖：扁平 PNG 縮小（4 倍超取樣的內切圓遮罩做圓形版）
    src = Image.open(PNG).convert("RGBA")
    assert src.size == (ART, ART)
    big = ART * 4
    mask = Image.new("L", (big, big), 0)
    ImageDraw.Draw(mask).ellipse((0, 0, big - 1, big - 1), fill=255)
    mask = mask.resize((ART, ART), Image.LANCZOS)
    alpha = Image.fromarray(np.minimum(np.array(src.getchannel("A")), np.array(mask)))
    round_src = src.copy()
    round_src.putalpha(alpha)
    for dens, px in DENSITIES.items():
        for name, img in (("ic_launcher", src), ("ic_launcher_round", round_src)):
            rel = f"mipmap-{dens}/{name}.png"
            p = os.path.join(RES, rel)
            os.makedirs(os.path.dirname(p), exist_ok=True)
            img.resize((px, px), Image.LANCZOS).save(p, optimize=True)
            files.append(rel)

    report = {
        "svg": os.path.relpath(SVG, ROOT).replace("\\", "/"),
        "png": os.path.relpath(PNG, ROOT).replace("\\", "/"),
        "viewport": VIEW,
        "artOffset": OFF,
        "layers": {
            "background": ["00-background（鋪滿 108dp）", "01-ridge"],
            "foreground": ["02-crown-fill", "03-crown-ink", "04-earth"],
            "monochrome": ["03-crown-ink", "04-earth"],
        },
        "legacyPx": DENSITIES,
        "files": files,
    }
    with open(os.path.join(HERE, "icon-report.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump(report, f, ensure_ascii=False, indent=2)
    print("\n".join(files))


if __name__ == "__main__":
    main()
