#!/usr/bin/env bash
# Fabrique l'AAB signé d'une version taguée, le joint à sa Release GitHub en brouillon, puis l'envoie sur le Play Store.
# Se lance en local, après le passage du workflow Release : la clé d'envoi et le compte de service restent ici.
# Usage : tools/release.sh vX.Y.Z [piste]   (piste : alpha par défaut = test fermé ; internal, beta, production,
#         ou le nom d'une piste de test fermé personnalisée)
#         PLAY_STATUS=draft tools/release.sh vX.Y.Z   pour créer la version sans la déployer
set -euo pipefail
tag="${1:?usage : tools/release.sh vX.Y.Z [piste]}"
track="${2:-alpha}"
cd "$(git rev-parse --show-toplevel)"

[ -f keystore.properties ] || { echo "keystore.properties manquant (voir keystore.properties.example)"; exit 1; }
[ -z "$(git status --porcelain)" ] || { echo "modifications non commitées"; exit 1; }
[ "$(git rev-parse HEAD)" = "$(git rev-parse "$tag^{commit}")" ] || { echo "HEAD n'est pas $tag"; exit 1; }
[ "$(gh release view "$tag" --json isDraft -q .isDraft)" = true ] \
  || { echo "pas de Release brouillon pour $tag : le workflow Release est-il passé ?"; exit 1; }

./gradlew clean bundleRelease writeReleaseVersion
read -r name code < app/build/release-version.txt
[ "$tag" = "v$name" ] || { echo "tag $tag ≠ versionName $name"; exit 1; }

aab=app/build/outputs/bundle/release/app-release.aab
alias=$(sed -n 's/^keyAlias=//p' keystore.properties)
jarsigner -verify "$aab" | grep -q "jar verified" || { echo "AAB non signé"; exit 1; }
unzip -l "$aab" | grep -qiE "META-INF/${alias:0:8}\.(RSA|EC|DSA)" || { echo "AAB non signé avec l'alias $alias"; exit 1; }

out=$(mktemp -d)
cp "$aab" "$out/sonorama-$tag.aab"
cp app/build/outputs/mapping/release/mapping.txt "$out/sonorama-$tag-mapping.txt"
(cd "$out" && sha256sum "sonorama-$tag.aab" > "sonorama-$tag.aab.sha256")
gh release upload "$tag" "$out"/* --clobber

python3 tools/play_upload.py --aab "$out/sonorama-$tag.aab" --mapping "$out/sonorama-$tag-mapping.txt" \
  --version-code "$code" --name "$tag" --track "$track" --status "${PLAY_STATUS:-completed}"

echo "Fait : $tag ($code) sur la piste $track. La Release GitHub reste en brouillon : la publier une fois la version validée."
