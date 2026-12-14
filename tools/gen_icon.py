"""
App 圖示：把分層 SVG 轉成 Android 自適應圖示（adaptive icon），只轉格式、不改造型和配色。
四個階段（預設＋連續記錄 7／14／30 天的替代圖示，見 app/.../LauncherIcon.kt）各產生一組。

  python -I tools/gen_icon.py

來源（都只讀）：
- 分層 SVG：../IconResource/ChiSho-Icon-*.svg（1024×1024；路徑只有填色，沒有 transform、fill-rule、stroke；
  第 3 階段的背景是直向線性漸層）。和 Affinity 輸出資料夾 05-Alternate-Icons 裡的 SVG 逐位元組相同。
- 圓角 PNG（Android 7.x 用的點陣圖）：預設用 ../../Widget/ChiSho-Icon-Default-rounded-1024.png；
  替代圖示用 Affinity 輸出資料夾的 05-Alternate-Icons/<階段>/Masked/*-rounded-1024.png（環境變數 CH1SHO_AFFINITY 可改位置）。

每個階段的輸出（app/src/main/res；預設的 key 是空字串，檔名沒有後綴）：
- drawable/ic_launcher[_key]_background.xml、_foreground.xml、_monochrome.xml
- mipmap-anydpi-v26/ic_launcher[_key].xml、ic_launcher[_key]_round.xml：自適應圖示（背景、前景、單色三層）
- mipmap-{mdpi…xxxhdpi}/ic_launcher[_key].png、ic_launcher[_key]_round.png：Android 7.x（API 24、25）用的點陣圖，
  從圓角 PNG 縮小；圓形版是內切圓（圓角版的圓角比內切圓小，切出來沒有透明缺角）

圖層分配：
- 背景／前景：照設計稿 Icon Composer 的分組（1-Backdrop＝背景，其餘＝前景）。例外：第 4 階段的 02-ring-back 設計稿
  放在 Backdrop，這裡放前景，光環前後兩半才會在同一層（桌面做視差時不會錯開）。
- 單色層（Android 13 主題圖示，系統只看 alpha）：照設計稿 04-Checks/alt/*/stage.json 的 silhouette
  （第 2 階段 crown＋ink＋earth＋crack、第 3 階段 crown＋ink、第 4 階段 crown＋ink＋ring）；
  預設圖示沒有 stage.json，照同一個規則用 crown＋ink＋earth。

對位：自適應圖示每層 108dp，遮罩最大只露出中間 72dp。整張 1024 的原圖對到中間 72dp（＝原圖就是使用者看到的那一塊），
所以 VectorDrawable 的 viewport 是 1536（1024 × 108 ⁄ 72），原圖的路徑原封不動放在 translate(256, 256) 的 group 裡。
外圍 18dp（只有桌面做視差、縮放動畫時才會露出）只把背景色（或漸層兩端的顏色）鋪滿；其他圖層不往外延伸（不改造型）。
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
ICONS = os.path.join(ROOT, "..", "IconResource")
AFFINITY = os.environ.get("CH1SHO_AFFINITY", "E:/Affinity Creation Files/Affinity/Products/Ch!Sho")

ART = 1024
VIEW = ART * 108 // 72  # 1536
OFF = (VIEW - ART) // 2  # 256
DENSITIES = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}


def alt_png(folder):
    return os.path.join(AFFINITY, "05-Alternate-Icons", folder, "Masked", f"ChiSho-Icon-{folder}-rounded-1024.png")


STAGES = [
    {
        "key": "", "days": 0, "title": "預設：根植於大地",
        "svg": os.path.join(ICONS, "ChiSho-Icon-Default.svg"),
        "png": os.path.join(ROOT, "..", "..", "Widget", "ChiSho-Icon-Default-rounded-1024.png"),
        "background": ["01-ridge"],
        "foreground": ["02-crown-fill", "03-crown-ink", "04-earth"],
        "monochrome": ["02-crown-fill", "03-crown-ink", "04-earth"],
    },
    {
        "key": "sky", "days": 7, "title": "連續 7 天：升天（牙齒扯裂大地掙脫）",
        "svg": os.path.join(ICONS, "ChiSho-Icon-Stage2-Sky.svg"),
        "png": alt_png("Stage2-Sky"),
        "background": ["01-cloud", "02-ridge"],
        "foreground": ["03-tooth-fill", "04-tooth-ink", "05-earth", "06-crack"],
        "monochrome": ["03-tooth-fill", "04-tooth-ink", "05-earth", "06-crack"],
    },
    {
        "key": "space", "days": 14, "title": "連續 14 天：升入宇宙（衝破大氣層）",
        "svg": os.path.join(ICONS, "ChiSho-Icon-Stage3-Breakthrough.svg"),
        "png": alt_png("Stage3-Breakthrough"),
        "background": ["01-star", "02-sparkle", "03-speed", "04-cloud"],
        "foreground": ["05-tooth-fill", "06-tooth-ink"],
        "monochrome": ["05-tooth-fill", "06-tooth-ink"],
    },
    {
        "key": "planet", "days": 30, "title": "連續 30 天：牙齒星球＋牙齒衛星",
        "svg": os.path.join(ICONS, "ChiSho-Icon-Stage4-Planet.svg"),
        "png": alt_png("Stage4-Planet"),
        "background": ["01-star"],
        "foreground": ["02-ring-back", "03-tooth-fill", "04-tooth-ink", "05-ring-front", "06-satellite-fill", "07-satellite-ink"],
        "monochrome": ["02-ring-back", "03-tooth-fill", "04-tooth-ink", "05-ring-front"],
    },
]


def read_svg(path):
    s = open(path, encoding="utf-8").read()
    if re.search(r"transform=|fill-rule|stroke=|opacity=", s):
        sys.exit(f"{os.path.basename(path)} 有 transform／fill-rule／stroke／opacity：這支轉換程式沒處理，請先確認")
    gradients = {}
    for m in re.finditer(r'<linearGradient id="([^"]+)"([^>]*)>(.*?)</linearGradient>', s, re.S):
        a = dict(re.findall(r'(\w+)="([^"]*)"', m.group(2)))
        if (a.get("x1"), a.get("x2"), a.get("y1"), a.get("y2")) != ("0", "0", "0", "1") or "gradientUnits" in a:
            sys.exit("只處理物件範圍（objectBoundingBox）裡由上往下的線性漸層")
        stops = [(float(o), c.upper()) for o, c in re.findall(r'<stop offset="([\d.]+)" stop-color="(#[0-9A-Fa-f]{6})"', m.group(3))]
        gradients[m.group(1)] = stops
    layers = {}
    for m in re.finditer(r'<g id="([^"]+)">(.*?)</g>', s, re.S):
        items = []
        for tag, attrs in re.findall(r"<(path|rect)([^>]*)/>", m.group(2)):
            fill = re.search(r'fill="([^"]+)"', attrs).group(1)
            g = re.fullmatch(r"url\(#([^)]+)\)", fill)
            fill = {"gradient": gradients[g.group(1)]} if g else fill.upper()
            if tag == "rect":
                w = float(re.search(r'width="([\d.]+)"', attrs).group(1))
                h = float(re.search(r'height="([\d.]+)"', attrs).group(1))
                items.append({"rect": (w, h), "fill": fill})
            else:
                d = re.search(r' d="([^"]+)"', attrs).group(1)
                if set(re.findall(r"[A-Za-z]", d)) - set("MLQCZmlqcz"):
                    sys.exit("路徑用到 M／L／Q／C／Z 以外的指令")
                items.append({"d": d, "fill": fill})
        layers[m.group(1)] = items
    return layers


def color(c):
    return "#FF" + c[1:]


def gradient_fill(stops):
    """漸層換成 VectorDrawable 的 aapt:attr。座標是 viewport 的：原圖 y 0～1024 對到 256～1280，外面 clamp 成兩端的顏色。"""
    items = "".join(f'                <item android:offset="{o:g}" android:color="{color(c)}" />\n' for o, c in stops)
    return (
        '        <aapt:attr name="android:fillColor">\n'
        f'            <gradient android:type="linear" android:startX="0" android:startY="{OFF}" android:endX="0" android:endY="{OFF + ART}">\n'
        + items
        + "            </gradient>\n        </aapt:attr>\n"
    )


def vector(svg, paths_xml, comment, bleed=None):
    head = ""
    if bleed is not None:
        if isinstance(bleed, dict):
            head = f'    <path android:pathData="M0,0H{VIEW}V{VIEW}H0Z">\n' + gradient_fill(bleed["gradient"]) + "    </path>\n"
        else:
            head = f'    <path android:fillColor="{bleed}" android:pathData="M0,0H{VIEW}V{VIEW}H0Z" />\n'
    aapt = '\n    xmlns:aapt="http://schemas.android.com/aapt"' if "aapt:" in head else ""
    return (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        f"<!-- {comment}\n     由 tools/gen_icon.py 從 {os.path.basename(svg)} 產生，不要手改。 -->\n"
        f'<vector xmlns:android="http://schemas.android.com/apk/res/android"{aapt}\n'
        '    android:width="108dp"\n    android:height="108dp"\n'
        f'    android:viewportWidth="{VIEW}"\n    android:viewportHeight="{VIEW}">\n'
        + head
        + f'    <group android:translateX="{OFF}" android:translateY="{OFF}">\n'
        + paths_xml
        + "    </group>\n</vector>\n"
    )


def paths(layers, names, mono=False):
    xml = ""
    for n in names:
        if n not in layers:
            sys.exit(f"SVG 少了圖層 {n}")
        for it in layers[n]:
            if "d" not in it:
                continue
            if isinstance(it["fill"], dict):
                sys.exit(f"{n} 的路徑用了漸層：只有背景的 rect 可以用")
            xml += f'        <!-- {n} -->\n        <path android:fillColor="{"#FF000000" if mono else it["fill"]}" android:pathData="{it["d"]}" />\n'
    return xml


def write(rel, text):
    p = os.path.join(RES, rel)
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w", encoding="utf-8", newline="\n") as f:
        f.write(text)
    return rel


def stage(st):
    name = "ic_launcher" + (f"_{st['key']}" if st["key"] else "")
    layers = read_svg(st["svg"])
    covered = set(st["background"] + st["foreground"]) | {"00-background"}
    if set(layers) != covered:
        sys.exit(f"{os.path.basename(st['svg'])}：圖層沒有剛好分完（多了 {set(layers) - covered}，少了 {covered - set(layers)}）")
    bg = layers["00-background"][0]
    assert "rect" in bg and bg["rect"] == (ART, ART), "背景應該是鋪滿的 rect"
    files = [
        write(f"drawable/{name}_background.xml", vector(st["svg"], paths(layers, st["background"]),
              f"{st['title']}｜自適應圖示：背景層（00-background 鋪滿 108dp＋{'、'.join(st['background'])}）", bleed=bg["fill"])),
        write(f"drawable/{name}_foreground.xml", vector(st["svg"], paths(layers, st["foreground"]),
              f"{st['title']}｜自適應圖示：前景層（{'、'.join(st['foreground'])}）")),
        write(f"drawable/{name}_monochrome.xml", vector(st["svg"], paths(layers, st["monochrome"], mono=True),
              f"{st['title']}｜自適應圖示：單色層（Android 13 主題圖示；{'、'.join(st['monochrome'])}，系統只看 alpha）")),
    ]
    adaptive = (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        f"<!-- {st['title']}｜由 tools/gen_icon.py 產生 -->\n"
        '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n'
        f'    <background android:drawable="@drawable/{name}_background" />\n'
        f'    <foreground android:drawable="@drawable/{name}_foreground" />\n'
        f'    <monochrome android:drawable="@drawable/{name}_monochrome" />\n'
        "</adaptive-icon>\n"
    )
    files.append(write(f"mipmap-anydpi-v26/{name}.xml", adaptive))
    files.append(write(f"mipmap-anydpi-v26/{name}_round.xml", adaptive))

    # Android 7.x 的點陣圖：圓角 PNG 縮小（4 倍超取樣的內切圓遮罩做圓形版）
    src = Image.open(st["png"]).convert("RGBA")
    assert src.size == (ART, ART)
    big = ART * 4
    mask = Image.new("L", (big, big), 0)
    ImageDraw.Draw(mask).ellipse((0, 0, big - 1, big - 1), fill=255)
    mask = mask.resize((ART, ART), Image.LANCZOS)
    alpha = Image.fromarray(np.minimum(np.array(src.getchannel("A")), np.array(mask)))
    round_src = src.copy()
    round_src.putalpha(alpha)
    for dens, px in DENSITIES.items():
        for n, img in ((name, src), (f"{name}_round", round_src)):
            rel = f"mipmap-{dens}/{n}.png"
            p = os.path.join(RES, rel)
            os.makedirs(os.path.dirname(p), exist_ok=True)
            img.resize((px, px), Image.LANCZOS).save(p, optimize=True)
            files.append(rel)
    return {
        "name": name,
        "days": st["days"],
        "title": st["title"],
        "svg": os.path.relpath(st["svg"], ROOT).replace("\\", "/"),
        "png": st["png"].replace("\\", "/") if not st["png"].startswith(ROOT) else os.path.relpath(st["png"], ROOT).replace("\\", "/"),
        "layers": {
            "background": ["00-background（鋪滿 108dp）"] + st["background"],
            "foreground": st["foreground"],
            "monochrome": st["monochrome"],
        },
        "files": files,
    }


def brand_layers():
    """開場和 N5 用的品牌圖分層（docs/DEVELOPMENT.md「文字動效與自稱」、動效 M3）：預設圖示的前景拆成牙冠、大地兩個檔，
    給「牙齒山從天上掉下來、扎根在大地」用。只是把同一個 SVG 的圖層分開轉，路徑和顏色原樣，座標和前景層一樣。"""
    st = STAGES[0]
    layers = read_svg(st["svg"])
    bg = layers["00-background"][0]["fill"]
    return [
        # 開場 N0、N1 的品牌圖動效（docs/DEVELOPMENT.md「品牌圖跟著文字動」）：天空、山脊也拆開，山脊和牙冠才能各自從大地裡升起
        write("drawable/brand_sky.xml", vector(st["svg"], "",
              "品牌圖：預設圖示的天空（00-background 鋪滿 108dp）；座標和 ic_launcher_background 一樣", bleed=bg)),
        write("drawable/brand_ridge.xml", vector(st["svg"], paths(layers, ["01-ridge"]),
              "品牌圖：預設圖示的山脊（01-ridge）；座標和 ic_launcher_background 一樣")),
        write("drawable/brand_crown.xml", vector(st["svg"], paths(layers, ["02-crown-fill", "03-crown-ink"]),
              "品牌圖：預設圖示的牙冠（02-crown-fill、03-crown-ink）；座標和 ic_launcher_foreground 一樣")),
        write("drawable/brand_earth.xml", vector(st["svg"], paths(layers, ["04-earth"]),
              "品牌圖：預設圖示的大地（04-earth）；座標和 ic_launcher_foreground 一樣")),
    ]


def main():
    report = {"viewport": VIEW, "artOffset": OFF, "legacyPx": DENSITIES, "stages": [stage(st) for st in STAGES], "brand": brand_layers()}
    with open(os.path.join(HERE, "icon-report.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump(report, f, ensure_ascii=False, indent=2)
    for s in report["stages"]:
        print(s["name"], len(s["files"]), "files")


if __name__ == "__main__":
    main()
