#!/usr/bin/env bash
# Vérifie la fiche fastlane contre les limites de la Play Console : textes, icône, bannière, captures.
# Sans dépendance (ni Ruby, ni fastlane, ni Pillow) : les dimensions viennent de la commande `file`.
set -euo pipefail
export LC_ALL=C.UTF-8
fail=0
err() { echo "::error file=$1::$2"; fail=1; }

check_text() { # fichier limite
  [ -f "$1" ] || { err "$1" "fichier manquant"; return; }
  local n
  n=$(printf %s "$(cat "$1")" | wc -m)
  [ "$n" -le "$2" ] || err "$1" "$n caractères (max $2)"
}

# Affiche « largeur hauteur alpha » d'un PNG, alpha valant 1 s'il a une couche de transparence.
png_info() {
  file -b "$1" | sed -nE 's/^PNG image data, ([0-9]+) x ([0-9]+), [0-9]+-bit\/color (RGBA|RGB|.*),.*/\1 \2 \3/p' |
    awk '{ print $1, $2, ($3 == "RGBA" ? 1 : 0) }'
}

for dir in fastlane/metadata/android/*/; do
  check_text "${dir}title.txt" 30
  check_text "${dir}short_description.txt" 80
  check_text "${dir}full_description.txt" 4000
  for c in "${dir}"changelogs/*.txt; do [ -e "$c" ] && check_text "$c" 500; done

  icon="${dir}images/icon.png"
  if [ -f "$icon" ]; then
    read -r w h _ <<< "$(png_info "$icon")"
    [ "$w" = 512 ] && [ "$h" = 512 ] || err "$icon" "${w}×${h} (attendu 512×512)"
  fi

  banner="${dir}images/featureGraphic.png"
  if [ -f "$banner" ]; then
    read -r w h a <<< "$(png_info "$banner")"
    [ "$w" = 1024 ] && [ "$h" = 500 ] || err "$banner" "${w}×${h} (attendu 1024×500)"
    [ "$a" = 0 ] || err "$banner" "transparence interdite"
  fi

  shots=("${dir}"images/phoneScreenshots/*.png)
  if [ -e "${shots[0]}" ]; then
    [ "${#shots[@]}" -ge 2 ] && [ "${#shots[@]}" -le 8 ] || err "${dir}images/phoneScreenshots" "${#shots[@]} captures (2 à 8)"
    for s in "${shots[@]}"; do
      read -r w h _ <<< "$(png_info "$s")"
      small=$(( w < h ? w : h )); big=$(( w < h ? h : w ))
      [ "$small" -ge 320 ] && [ "$big" -le 3840 ] || err "$s" "${w}×${h} (320 à 3840 px)"
      [ "$big" -le $(( 2 * small )) ] || err "$s" "${w}×${h} : rapport supérieur à 2:1"
    done
  fi
done
exit "$fail"
