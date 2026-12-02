#!/usr/bin/env python3
"""Fabrique la bannière du Play Store (featureGraphic.png, 1024 × 500, sans transparence) pour chaque langue.

Reprend l'icône de la fiche, le nom et l'accroche du site, avec les couleurs du thème de l'appli.
Usage : python3 tools/feature_graphic.py   (demande playwright, son navigateur chromium, et Pillow)
"""
import base64
import html
from pathlib import Path

from PIL import Image
from playwright.sync_api import sync_playwright

ROOT = Path(__file__).resolve().parent.parent
METADATA = ROOT / "fastlane/metadata/android"
TAGLINES = {"fr-FR": "Vos histoires prennent du son", "en-US": "Your stories get a soundtrack"}

PAGE = """<!doctype html><html><head><meta charset="utf-8"><style>
html, body {{ margin: 0; width: 1024px; height: 500px; overflow: hidden; }}
body {{
  background: radial-gradient(circle at 78% 50%, #0b4a86 0, #003366 45%, #001c3b 100%);
  font-family: Roboto, system-ui, sans-serif; color: #fff;
  display: flex; align-items: center; gap: 56px; padding: 0 96px; box-sizing: border-box;
}}
.icon {{ width: 208px; height: 208px; border-radius: 48px; box-shadow: 0 18px 40px rgb(0 0 0 / 35%); }}
h1 {{ margin: 0; font-size: 92px; font-weight: 700; letter-spacing: -1px; }}
p {{ margin: 14px 0 0; font-size: 38px; color: #ffcc66; }}
svg {{ position: absolute; right: -60px; top: 0; opacity: .14; }}
</style></head><body>
<svg width="520" height="500" viewBox="0 0 520 500" fill="none" stroke="#ffcc66" stroke-width="10">
  <path d="M120 150 a140 140 0 0 1 0 200"/><path d="M190 90 a220 220 0 0 1 0 320"/>
  <path d="M260 30 a300 300 0 0 1 0 440"/>
</svg>
<img class="icon" src="data:image/png;base64,{icon}" alt="">
<div><h1>Sonorama</h1><p>{tagline}</p></div>
</body></html>"""


def main() -> None:
    with sync_playwright() as pw:
        browser = pw.chromium.launch()
        page = browser.new_page(viewport={"width": 1024, "height": 500})
        for lang, tagline in TAGLINES.items():
            images = METADATA / lang / "images"
            icon = base64.b64encode((images / "icon.png").read_bytes()).decode()
            page.set_content(PAGE.format(icon=icon, tagline=html.escape(tagline)))
            out = images / "featureGraphic.png"
            page.screenshot(path=str(out))
            # Le Play Store refuse la transparence : PNG 24 bits.
            Image.open(out).convert("RGB").save(out, optimize=True)
            print(out.relative_to(ROOT))
        browser.close()


if __name__ == "__main__":
    main()
