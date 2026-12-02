#!/usr/bin/env bash
# Fabrique l'AAB signé d'une version taguée et le joint à sa Release en brouillon.
# À lancer sur la machine qui détient la clé d'envoi, une fois le workflow Release passé sur le tag.
# Prérequis : bash, JDK 21 (jarsigner), SDK Android, gh connecté au compte GitHub, keystore.properties rempli.
# Usage : tools/release.sh vX.Y.Z
set -euo pipefail
cd "$(git rev-parse --show-toplevel)"

tag="${1:?usage : tools/release.sh vX.Y.Z}"
die() { echo "release.sh : $*" >&2; exit 1; }

[ -f keystore.properties ] || die "keystore.properties manquant (voir keystore.properties.example)"
[ -z "$(git status --porcelain)" ] || die "modifications non commitées : l'AAB doit correspondre exactement au tag"
git rev-parse -q --verify "refs/tags/$tag" >/dev/null || die "tag $tag inconnu ici (git fetch --tags ?)"
[ "$(git rev-parse HEAD)" = "$(git rev-parse "$tag^{commit}")" ] || die "HEAD n'est pas $tag (git checkout $tag)"
[ "$(gh release view "$tag" --json isDraft -q .isDraft 2>/dev/null)" = true ] ||
  die "pas de Release en brouillon pour $tag : le workflow Release est-il passé ?"

./gradlew clean bundleRelease writeReleaseVersion
read -r name code < app/build/release-version.txt
[ "$tag" = "v$name" ] || die "le tag $tag ne correspond pas à versionName $name"

aab=app/build/outputs/bundle/release/app-release.aab
alias=$(sed -n 's/^keyAlias=//p' keystore.properties)
jarsigner -verify "$aab" | grep -q "jar verified" || die "AAB non signé"
unzip -l "$aab" | grep -qiE "META-INF/${alias:0:8}\.(RSA|EC|DSA)" || die "AAB non signé avec l'alias $alias"

out=$(mktemp -d)
base="sonorama-$tag"
cp "$aab" "$out/$base.aab"
# Le mapping R8 voyage déjà dans l'AAB pour la Console ; cette copie sert d'archive pour désobfusquer à la main.
cp app/build/outputs/mapping/release/mapping.txt "$out/$base-mapping.txt"
(cd "$out" && sha256sum "$base.aab" > "$base.aab.sha256")
gh release upload "$tag" "$out"/* --clobber

echo
echo "AAB versionCode $code joint à la Release $tag (toujours en brouillon)."
echo "1. Play Console > Tester et publier : envoyer $out/$base.aab dans la piste voulue."
echo "2. Publier la Release GitHub une fois la version acceptée par la Console."
