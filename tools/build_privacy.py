#!/usr/bin/env python3
"""Publie PRIVACY.md sur le site : _site/privacy/ (français) et _site/en/privacy/ (anglais).

PRIVACY.md reste la seule source : ses deux moitiés sont séparées par une ligne « --- ».
Usage : python3 tools/build_privacy.py _site   (demande le paquet Python markdown)
"""
import re
import sys
from pathlib import Path

import markdown

ROOT = Path(__file__).resolve().parent.parent

PAGE = """<!doctype html>
<html lang="{lang}">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>{title}</title>
  <meta name="color-scheme" content="light dark">
  <meta name="theme-color" content="#003366">
  <link rel="icon" type="image/png" href="{root}images/icon.png">
  <link rel="alternate" hreflang="{other_lang}" href="{other}">
  <link rel="stylesheet" href="{root}style.css">
</head>
<body>
  <header class="hero">
    <div class="wrap">
      <nav class="topbar" aria-label="{nav}">
        <a class="brand" href="{home}"><img src="{root}images/icon.png" alt="" width="40" height="40">Sonorama</a>
        <a class="lang" href="{other}" hreflang="{other_lang}" lang="{other_lang}">{other_name}</a>
      </nav>
    </div>
  </header>
  <main class="wrap legal">
    <section>
{body}
    </section>
  </main>
</body>
</html>
"""


def page(text: str, lang: str) -> str:
    fr = lang == "fr"
    # Le lien interne vers la moitié anglaise devient un lien vers la page anglaise.
    text = re.sub(r"\[English version below\]\(#[^)]*\)", "[English version](../en/privacy/)", text)
    title = text.strip().splitlines()[0].lstrip("# ").strip()
    return PAGE.format(
        lang=lang,
        title=title,
        root="../" if fr else "../../",
        home="../" if fr else "../",
        nav="Langue" if fr else "Language",
        other="../en/privacy/" if fr else "../../privacy/",
        other_lang="en" if fr else "fr",
        other_name="English" if fr else "Français",
        body=markdown.markdown(text),
    )


def main() -> None:
    out = Path(sys.argv[1] if len(sys.argv) > 1 else "_site")
    halves = re.split(r"^---\s*$", (ROOT / "PRIVACY.md").read_text(encoding="utf-8"), maxsplit=1, flags=re.M)
    if len(halves) != 2:
        sys.exit("PRIVACY.md : séparateur --- entre le français et l'anglais introuvable")
    for text, lang, target in ((halves[0], "fr", out / "privacy"), (halves[1], "en", out / "en/privacy")):
        target.mkdir(parents=True, exist_ok=True)
        (target / "index.html").write_text(page(text, lang), encoding="utf-8")
        print(target / "index.html")


if __name__ == "__main__":
    main()
