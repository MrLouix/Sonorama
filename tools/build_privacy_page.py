#!/usr/bin/env python3
"""Génère site/privacy/index.html (ou le dossier donné) depuis PRIVACY.md.

Utilisé par .github/workflows/pages.yml : l'adresse https://mrlouix.github.io/Sonorama/privacy/ est celle
déclarée dans la Play Console. Dépendance : le paquet Python « markdown ».

    python3 tools/build_privacy_page.py _site/privacy
"""
import html
import re
import sys
from pathlib import Path

import markdown

RACINE = Path(__file__).resolve().parent.parent


def ancre(valeur, separateur):
    """Même règle que GitHub, pour que les liens #privacy-policy--sonorama de PRIVACY.md fonctionnent."""
    texte = re.sub(r"[^\w\- ]", "", valeur.lower())
    return texte.replace(" ", "-")


def main():
    sortie = Path(sys.argv[1]) if len(sys.argv) > 1 else RACINE / "_site" / "privacy"
    source = (RACINE / "PRIVACY.md").read_text(encoding="utf-8")
    corps = markdown.markdown(
        source,
        extensions=["toc"],
        extension_configs={"toc": {"slugify": ancre}},
    )
    titre = html.escape(re.search(r"^# (.+)$", source, re.M).group(1))
    page = f"""<!doctype html>
<html lang="fr">
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <title>{titre}</title>
  <meta name="color-scheme" content="light dark">
  <link rel="icon" type="image/png" href="../images/icon.png">
  <link rel="stylesheet" href="../base.css">
  <link rel="stylesheet" href="../theme.css">
</head>
<body>
  <header class="hero hero-slim">
    <div class="wrap">
      <nav class="topbar">
        <a class="brand" href="../"><img src="../images/icon.png" alt="" width="40" height="40">Sonorama</a>
      </nav>
    </div>
  </header>
  <main class="doc">
{corps}
  </main>
</body>
</html>
"""
    sortie.mkdir(parents=True, exist_ok=True)
    (sortie / "index.html").write_text(page, encoding="utf-8")
    print(f"{sortie / 'index.html'} écrit")


if __name__ == "__main__":
    main()
