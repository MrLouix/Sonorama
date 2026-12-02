# Publier sur le Play Store

Guide destiné aux personnes qui publient l'appli (propriétaire du dépôt, mainteneurs). Il n'est pas utile pour
compiler ou contribuer : voir le [README](../README.md).

Le Play Store reçoit un AAB signé par une clé d'envoi ; Google garde la clé de l'appli (Play App Signing).

1. Créer la clé d'envoi sur sa machine (commande dans `keystore.properties.example`), puis copier ce fichier en
   `keystore.properties` et le remplir. La clé, ses mots de passe et ce fichier restent hors du dépôt.
2. Pour chaque version : augmenter `versionCode` et `versionName` dans `app/build.gradle.kts`, écrire
   `fastlane/metadata/android/*/changelogs/<versionCode × 10>.txt`, fusionner, puis taguer et pousser :
   `git tag v0.2.0 && git push origin v0.2.0`.
3. Le workflow Release (`.github/workflows/release.yml`) refait lint et tests, construit l'AAB non signé, vérifie
   que le tag correspond à `versionName` et que les changelogs existent, puis crée une Release en brouillon.
4. Sur sa machine, au tag : `tools/release.sh v0.2.0`. Le script fabrique l'AAB signé (`bundleRelease`), vérifie
   la signature, puis joint l'AAB, son SHA-256 et `mapping.txt` au brouillon. La clé ne quitte jamais la machine.
   Sans `keystore.properties`, `bundleRelease` reste non signé, ce qu'attend F-Droid. Aucun APK signé n'est
   publié : avec Play App Signing, il entrerait en conflit avec la version du Store.
5. Envoyer l'AAB dans la Play Console (le premier envoi se fait toujours à la main), puis publier la Release.
6. Dans la Play Console : politique de confidentialité = https://mrlouix.github.io/Sonorama/privacy/ (générée
   depuis [PRIVACY.md](../PRIVACY.md) par `tools/build_privacy.py`) ; sécurité des données = aucune donnée
   collectée ; services de premier plan à déclarer : lecture média et micro.

La fiche réutilise `fastlane/metadata/android`, contrôlée par `tools/check_fastlane.sh` (aussi lancé par la CI).
Le changelog d'une version porte le `versionCode` de l'AAB, soit `versionCode × 10` (`changelogs/10.txt` pour la
version 1), car le code effectif est multiplié par 10 pour départager les APK par processeur. La bannière se
refabrique avec `python3 tools/feature_graphic.py`. Il manque encore des captures en anglais. Un
compte personnel récent doit d'abord faire tourner un test fermé : 12 testeurs pendant 14 jours d'affilée.
