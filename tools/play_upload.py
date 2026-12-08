#!/usr/bin/env python3
"""Envoie un AAB signé sur une piste du Play Store (API Google Play Developer v3).

Lancé par tools/release.sh, sur la machine du mainteneur. Le compte de service est un fichier JSON local, dont le
chemin est lu dans keystore.properties (clé playServiceAccount) : il ne va jamais dans le dépôt ni dans GitHub.

Dépendances : pip install google-auth requests

Usage :
  python3 tools/play_upload.py --aab app.aab --mapping mapping.txt --version-code 20 --name v0.2.0
  options : --track (défaut alpha, la piste de test fermé ; internal, beta, production ou une piste personnalisée),
            --status completed|draft (défaut completed)
"""

import argparse
import sys
from pathlib import Path

from google.auth.transport.requests import AuthorizedSession
from google.oauth2 import service_account

PACKAGE = "io.github.mrlouix.sonorama"
API = f"https://androidpublisher.googleapis.com/androidpublisher/v3/applications/{PACKAGE}/edits"
UPLOAD = f"https://androidpublisher.googleapis.com/upload/androidpublisher/v3/applications/{PACKAGE}/edits"
ROOT = Path(__file__).resolve().parent.parent
CHANGELOGS = ROOT / "fastlane" / "metadata" / "android"
NOTES_MAX = 500


def read_properties(path: Path) -> dict[str, str]:
    props = {}
    for line in path.read_text(encoding="utf-8").splitlines():
        line = line.strip()
        if line and not line.startswith("#") and "=" in line:
            key, value = line.split("=", 1)
            props[key.strip()] = value.strip()
    return props


def release_notes(version_code: int) -> list[dict[str, str]]:
    notes = []
    for lang_dir in sorted(CHANGELOGS.iterdir()):
        f = lang_dir / "changelogs" / f"{version_code}.txt"
        if f.is_file():
            text = f.read_text(encoding="utf-8").strip()
            if len(text) > NOTES_MAX:
                sys.exit(f"{f} : {len(text)} caractères (max {NOTES_MAX})")
            notes.append({"language": lang_dir.name, "text": text})
    if not notes:
        sys.exit(f"aucun changelog {version_code}.txt dans {CHANGELOGS}")
    return notes


def check(response, step: str):
    if not response.ok:
        sys.exit(f"{step} : HTTP {response.status_code}\n{response.text}")
    return response.json() if response.content else {}


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--aab", required=True, type=Path)
    parser.add_argument("--mapping", type=Path)
    parser.add_argument("--version-code", required=True, type=int)
    parser.add_argument("--name", required=True, help="nom de la version dans la Console, par exemple v0.2.0")
    # « alpha » est le nom, dans l'API, de la piste de test fermé créée par défaut par la Console.
    parser.add_argument("--track", default="alpha")
    parser.add_argument("--status", default="completed", choices=["completed", "draft"])
    args = parser.parse_args()

    props = read_properties(ROOT / "keystore.properties")
    account = props.get("playServiceAccount")
    if not account or not Path(account).expanduser().is_file():
        sys.exit("playServiceAccount absent de keystore.properties, ou fichier introuvable")
    credentials = service_account.Credentials.from_service_account_file(
        str(Path(account).expanduser()), scopes=["https://www.googleapis.com/auth/androidpublisher"]
    )
    session = AuthorizedSession(credentials)
    notes = release_notes(args.version_code)

    edit = check(session.post(API, json={}), "ouverture de la modification")["id"]
    try:
        with args.aab.open("rb") as f:
            bundle = check(
                session.post(
                    f"{UPLOAD}/{edit}/bundles",
                    params={"uploadType": "media"},
                    headers={"Content-Type": "application/octet-stream"},
                    data=f,
                    timeout=900,
                ),
                "envoi de l'AAB",
            )
        if bundle.get("versionCode") != args.version_code:
            sys.exit(f"le Play Store lit le versionCode {bundle.get('versionCode')}, attendu {args.version_code}")
        print(f"AAB reçu : versionCode {bundle['versionCode']}")

        if args.mapping and args.mapping.is_file():
            with args.mapping.open("rb") as f:
                check(
                    session.post(
                        f"{UPLOAD}/{edit}/apks/{args.version_code}/deobfuscationFiles/proguard",
                        params={"uploadType": "media"},
                        headers={"Content-Type": "application/octet-stream"},
                        data=f,
                        timeout=300,
                    ),
                    "envoi du mapping",
                )
            print("mapping.txt reçu")

        release = {
            "name": args.name,
            "versionCodes": [str(args.version_code)],
            "status": args.status,
            "releaseNotes": notes,
        }
        check(
            session.put(f"{API}/{edit}/tracks/{args.track}", json={"track": args.track, "releases": [release]}),
            f"mise à jour de la piste {args.track}",
        )
        check(session.post(f"{API}/{edit}:commit"), "validation de la modification")
    except SystemExit:
        session.delete(f"{API}/{edit}")
        raise
    print(f"Publié : {args.name} ({args.version_code}) sur la piste {args.track}, statut {args.status}.")


if __name__ == "__main__":
    main()
