# Publier sur le Play Store

Guide destiné aux personnes qui publient l'appli (propriétaire du dépôt, mainteneurs). Il n'est pas utile pour
compiler ou contribuer : voir le [README](../README.md).

Le Play Store reçoit un AAB signé par une clé d'envoi ; Google garde la clé de l'appli (Play App Signing).
**La clé d'envoi et le compte de service restent sur la machine du mainteneur** : GitHub vérifie, la machine
locale signe et envoie.

## Mise en place (une seule fois)

1. **Clé d'envoi** : la créer sur sa machine (commande dans `keystore.properties.example`), copier ce fichier en
   `keystore.properties` à la racine du dépôt et le remplir. Sauvegarder le `.jks` et ses mots de passe hors du PC
   (NAS, gestionnaire de mots de passe). Sans `keystore.properties`, la version reste non signée, ce qu'attend F-Droid.
2. **Compte de service** pour l'API Google Play :
   - Google Cloud Console : créer un projet (ou en reprendre un), activer l'API « Google Play Android Developer API »,
     créer un compte de service sans rôle, puis une clé JSON. L'enregistrer hors du dépôt, par exemple
     `~/cles/play-service-account.json`.
   - Play Console > Utilisateurs et autorisations > Inviter : l'adresse du compte de service, avec, pour Sonorama
     seulement, « Publier des versions dans les canaux de test » (et « en production » plus tard).
   - Ajouter `playServiceAccount=<chemin du JSON>` dans `keystore.properties`.
3. Outils locaux : JDK 21 et SDK Android, [`gh`](https://cli.github.com/) connecté au dépôt, Python 3 avec
   `pip install google-auth requests`.
4. Le premier AAB s'envoie à la main dans la Console (fait) : l'API refuse une appli qui n'a encore aucune version.

## À chaque version

1. Augmenter `versionCode` et `versionName` dans `app/build.gradle.kts` (seule source de vérité, lue aussi par
   F-Droid).
2. Écrire `fastlane/metadata/android/{fr-FR,en-US}/changelogs/<versionCode × 10>.txt` (500 caractères au plus) :
   le code effectif de l'AAB est multiplié par 10 pour départager les APK par processeur (`20.txt` pour la version 2).
3. Fusionner dans `main`, puis taguer : `git tag v0.2.0 && git push origin v0.2.0`.
4. Le workflow **Release** vérifie que le tag est sur `main`, la fiche fastlane, le lint, les tests, l'AAB, la
   concordance tag = `versionName` et la présence des changelogs, puis crée une Release GitHub en brouillon.
5. Une fois le workflow vert, en local sur le tag :
   `git checkout v0.2.0 && tools/release.sh v0.2.0`. La piste par défaut est le **test fermé** (`alpha` dans l'API) ;
   `tools/release.sh v0.2.0 internal` vise le test interne. Une piste de test fermé créée à part dans la Console se
   vise par son nom. Les versions en test fermé passent par l'examen de Google avant d'atteindre les testeurs. Le script fabrique l'AAB signé, le vérifie, le joint à la Release avec `mapping.txt`, puis
   l'envoie sur la piste avec les notes de version tirées des changelogs. `PLAY_STATUS=draft` crée la version
   sans la déployer.
6. Publier la Release GitHub une fois la version validée.

Aucun APK signé n'est joint à la Release : avec Play App Signing, il entrerait en conflit avec la version du Store.

## Fiche et déclarations

La fiche réutilise `fastlane/metadata/android`, contrôlée par `tools/check_fastlane.sh` (aussi lancé par la CI).
La bannière se refabrique avec `python3 tools/feature_graphic.py`. Il manque encore des captures en anglais.
Les réponses aux déclarations de la Console sont dans [play-console.md](play-console.md) : politique de
confidentialité = [PRIVACY.md](../PRIVACY.md) ; sécurité des données = aucune donnée collectée ; services de premier
plan à déclarer : lecture média et micro. Un compte personnel récent doit d'abord faire tourner un test fermé :
12 testeurs pendant 14 jours d'affilée.
