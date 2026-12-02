# Publier sur le Play Store

Guide destiné aux personnes qui publient l'appli (propriétaire du dépôt, mainteneurs). Il n'est pas utile pour
compiler ou contribuer : voir le [README](../README.md).

Le Play Store reçoit un AAB signé par une clé d'envoi ; Google garde la clé de l'appli (Play App Signing).

1. Créer la clé d'envoi sur sa machine (commande dans `keystore.properties.example`), puis copier ce fichier en
   `keystore.properties` et le remplir. La clé, ses mots de passe et ce fichier restent hors du dépôt.
2. Augmenter `versionCode` (et `versionName`) dans `app/build.gradle.kts` à chaque envoi.
3. `./gradlew bundleRelease` → `app/build/outputs/bundle/release/app-release.aab`, signé si
   `keystore.properties` existe. Sans lui, la version reste non signée, ce qu'attend F-Droid.
4. Dans la Play Console : politique de confidentialité = l'adresse de [PRIVACY.md](../PRIVACY.md) sur GitHub ;
   sécurité des données = aucune donnée collectée ; services de premier plan à déclarer : lecture média et micro.

La fiche réutilise `fastlane/metadata/android`, contrôlée par `tools/check_fastlane.sh` (aussi lancé par la CI).
Le changelog d'une version porte le `versionCode` de l'AAB, soit `versionCode × 10` (`changelogs/10.txt` pour la
version 1), car le code effectif est multiplié par 10 pour départager les APK par processeur. La bannière se
refabrique avec `python3 tools/feature_graphic.py`. Il manque encore des captures en anglais. Un
compte personnel récent doit d'abord faire tourner un test fermé : 12 testeurs pendant 14 jours d'affilée.
