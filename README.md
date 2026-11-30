# Sonorama

[![Licence : GPL-3.0](https://img.shields.io/badge/licence-GPL--3.0-blue.svg)](LICENSE)

Sonorama est une appli Android qui joue des sons d'ambiance en boucle, mixés en direct depuis des pages de
cartes tactiles. Elle sert à lire des histoires aux enfants et à mener des parties de jeu de rôle : une grille
de cartes, un bouton play/pause, aucun compte, aucune publicité, aucun accès réseau.

<p>
  <img src="fastlane/metadata/android/fr-FR/images/phoneScreenshots/2.png" width="24%" alt="Deux cartes actives sur la page Nature">
  <img src="fastlane/metadata/android/fr-FR/images/phoneScreenshots/3.png" width="24%" alt="Mode plan : deux cartes en attente d'activation">
  <img src="fastlane/metadata/android/fr-FR/images/phoneScreenshots/4.png" width="24%" alt="Panneau En cours avec un curseur de volume par carte">
  <img src="fastlane/metadata/android/fr-FR/images/phoneScreenshots/6.png" width="24%" alt="Thème sombre">
</p>

## Ce que fait l'appli

- **Cartes** : un appui lance ou arrête un son, toujours en fondu. Jusqu'à 12 sons en même temps.
- **Mode plan** : les appuis préparent des changements sur plusieurs pages ; « Appliquer » les déclenche
  ensemble, en fondu croisé.
- **Volume par carte** : appui long, puis glissement vertical ; le niveau est mémorisé.
- **Play/pause général** : le mix s'éteint et reprend en fondu ; il est restauré en pause à la réouverture.
- **Arrière-plan** : lecture écran éteint, commandes dans la notification, sur l'écran verrouillé et au casque.
- **Pages personnalisées** : vos cartes favorites sur une page à vous, exportable en fichier.
- **Cartes composées et scènes** : plusieurs sons sous une seule carte, ou le mix en cours enregistré tel quel.
- **Mode vocal** : l'appli écoute la personne qui lit et lance pendant quelques secondes les cartes dont elle
  entend un mot-clé, en plus du mix en cours. Reconnaissance hors ligne (Vosk), micro coupé en pause.
- **Packs de sons** : 36 boucles fournies, d'autres par fichiers ZIP importés depuis le téléphone ; les
  packs peuvent être signés, et toute mise à jour demande confirmation.
- **Accessibilité** : TalkBack, grandes cibles tactiles, thèmes clair et sombre, français et anglais.
- **Visite guidée** : au premier lancement, neuf étapes montrent sur l'écran réel les cartes, le volume, les
  modes Direct, Plan et vocal, et les mots-clés ; elle se revoit depuis le menu.

## État du projet

Le code couvre les lots 0 à 3 de la [spécification](docs/specification.md) et le mode vocal (section 14). Il
compile, passe le lint et 87 tests automatisés, dont des tests d'écran qui pilotent l'appli réelle sur JVM.

**Il n'a pas encore tourné sur un téléphone.** Restent donc à valider sur appareil, avant toute publication :

- le raccord des boucles et la charge de 12 lecteurs sur un téléphone d'entrée de gamme (risque du lot 0) ;
- la lecture écran éteint pendant 2 h, la notification média et les commandes Bluetooth ;
- le geste de volume et le parcours TalkBack ;
- la reconnaissance vocale réelle : précision sur une vraie voix, délai, écoute écran éteint, sons de l'appli
  captés par le micro ;
- la qualité des 11 sons du pack de base encore **synthétisés**, qui n'ont pas été comparés à des
  enregistrements ; les 22 sons enregistrés et les 3 sons générés ont été écoutés en boucle sur ordinateur,
  pas dans l'appli.

Les points ouverts de la spécification (marque « Sonorama », fin du pack de base enregistré) restent à traiter.

## Compiler

Prérequis : JDK 21 et SDK Android (plateforme 37). Avec Android Studio, ouvrez simplement le dossier.

```bash
./gradlew assembleDebug        # app/build/outputs/apk/debug/app-<processeur>-debug.apk
./gradlew testDebugUnitTest    # tests ; captures d'écran dans app/build/screens/
./gradlew lintDebug
./gradlew assembleRelease      # APK optimisés (environ 64 Mo, dont 42 de modèle vocal), non signés
```

Un APK est produit par type de processeur : `arm64-v8a` convient à presque tous les téléphones récents.
La première compilation télécharge le modèle vocal français officiel de Vosk (42 Mo, depuis alphacephei.com),
vérifie son empreinte et le garde en cache dans le dossier Gradle de l'utilisateur.

Le pack de base se régénère avec `python3 tools/generate_base_pack.py` (Python 3.10+, numpy, ffmpeg) ; ses sons
enregistrés ou générés, avec `python3 tools/prepare_recordings.py`, à partir des sources déposées dans `pack-sources/`.

## Publier sur le Play Store

Le Play Store reçoit un AAB signé par une clé d'envoi ; Google garde la clé de l'appli (Play App Signing).

1. Créer la clé d'envoi sur sa machine (commande dans `keystore.properties.example`), puis copier ce fichier en
   `keystore.properties` et le remplir. La clé, ses mots de passe et ce fichier restent hors du dépôt.
2. En local, `versionCode` et `versionName` viennent de `app/build.gradle.kts` (à augmenter à la main). Sur la CI, ils
   sont calculés (voir ci-dessous).
3. `./gradlew bundleRelease` → `app/build/outputs/bundle/release/app-release.aab`, signé si
   `keystore.properties` existe. Sans lui, la version reste non signée, ce qu'attend F-Droid.
4. Dans la Play Console : politique de confidentialité = l'adresse de [PRIVACY.md](PRIVACY.md) sur GitHub ;
   sécurité des données = aucune donnée collectée ; services de premier plan à déclarer : lecture média et micro.

### Publication automatique (GitHub Actions)

Le workflow `.github/workflows/release.yml` envoie l'AAB sur la piste **internal** du Play Store à chaque tag `v*`.

**Comment ça marche**

1. `git tag v0.1.1 && git push origin v0.1.1` lance le workflow, sur un commit de `main` : un tag posé ailleurs est refusé.
   Le job attend ensuite l'approbation d'un relecteur de l'environnement GitHub `play-store`.
2. Il reconstitue `keystore.properties` et le fichier `.jks` dans le dossier temporaire du runner, depuis les secrets
   du dépôt. Les deux sont supprimés à la fin du job.
3. Il lance `./gradlew testDebugUnitTest bundleRelease -PversionCode=<numéro d'exécution> -PversionName=<tag sans le v>`.
   `versionCode` est le numéro d'exécution du workflow : il augmente à chaque tag, comme l'exige Google. `versionName`
   vient du tag (`v0.1.1` donne `0.1.1`).
4. Il envoie l'AAB et le `mapping.txt` (désobfuscation des plantages) avec `r0adkll/upload-google-play`, sur la piste
   `internal`, statut `completed`.
5. Aucun artefact n'est gardé sur GitHub : l'AAB part directement sur Play, ce qui ménage le quota de stockage Actions.

Le build multiplie `versionCode` par 10 pour distinguer les processeurs : le numéro d'exécution 1 donne donc 10.
Un `versionCode` déjà envoyé ne peut jamais être réutilisé. Relancer le workflow crée un nouveau numéro, donc c'est sans risque.

**Paramétrage, à faire une fois**

1. **Premier envoi à la main.** Envoyer un premier AAB dans la Play Console (voir plus haut). L'API de Google refuse
   les envois tant que l'appli n'a jamais reçu de version. Si cet envoi a utilisé un `versionCode` de 10 ou plus,
   attendre que le numéro d'exécution le dépasse (`versionCode` envoyé = numéro × 10).
2. **Compte de service Google.** Dans Google Cloud : activer l'API *Google Play Android Developer*, créer un compte
   de service, puis une clé JSON. Dans la Play Console (Utilisateurs et autorisations) : inviter l'adresse du compte
   de service et lui donner, sur cette appli, le droit de publier des versions sur les pistes de test.
3. **Environnement `play-store`** (Settings → Environments → New environment) : ajouter soi-même comme *Required
   reviewer* (le job attend alors un clic « Approve » avant tout envoi), et limiter *Deployment branches and tags* aux tags `v*`.
4. **Secrets de l'environnement** (dans `play-store` → Environment secrets, de préférence ; les secrets du dépôt marchent aussi) :

   | Secret | Contenu |
   |---|---|
   | `UPLOAD_KEYSTORE_BASE64` | le `.jks` encodé : `base64 -w0 sonorama-upload.jks` |
   | `UPLOAD_KEYSTORE_PASSWORD` | `storePassword` de `keystore.properties` |
   | `UPLOAD_KEY_ALIAS` | `keyAlias` (`upload` dans le modèle) |
   | `UPLOAD_KEY_PASSWORD` | `keyPassword` |
   | `PLAY_SERVICE_ACCOUNT_JSON` | le contenu complet du JSON du compte de service |

5. **Publier.** Pousser un tag `v*` ; la version apparaît sur la piste internal, à installer par les testeurs internes.
   Pour passer en production, promouvoir la version depuis la Play Console (ou changer `track` dans le workflow).

L'action d'envoi est épinglée sur un SHA de commit (Dependabot la met à jour). La clé d'envoi et le JSON du compte de service ne se commitent jamais.

La fiche réutilise `fastlane/metadata/android`. Il lui manque encore l'icône (`images/icon.png`, 512 × 512) et la
bannière (`images/featureGraphic.png`, 1024 × 500, sans transparence), ainsi que des captures en anglais. Un
compte personnel récent doit d'abord faire tourner un test fermé : 12 testeurs pendant 14 jours d'affilée.

## Organisation du dépôt

| Chemin | Contenu |
| --- | --- |
| `app/src/main/kotlin/…/audio` | Moteur de mixage (`MixEngine`), lecteurs Media3, service de lecture |
| `app/src/main/kotlin/…/data` | Base Room, dépôt, réglages, import de packs, export de pages |
| `app/src/main/kotlin/…/ui` | Écrans Jetpack Compose et `MainViewModel` |
| `app/src/main/kotlin/…/voice` | Mode vocal : reconnaissance Vosk, mots-clés, service micro |
| `app/src/debug` | Transcription du texte entendu, présente seulement dans l'APK de débogage |
| `app/src/main/assets/basepack` | Pack de base : manifeste, 36 boucles Ogg, licences |
| `app/src/test` | Tests du moteur, des packs et des écrans |
| `tools/generate_base_pack.py` | Synthèse des boucles du pack de base, manifeste et licences |
| `tools/prepare_recordings.py`, `tools/recordings.json` | Boucles enregistrées ou générées du pack de base : script et recette |
| `tools/sign_pack.py` | Signature d'un pack de sons |
| `tools/prepare_loop.py` | Fichier audio → boucle Ogg prête pour un pack (raccord, niveau, compression) |
| `tools/check_pack.py` | Vérification d'un dossier de pack avant publication, et fabrication du ZIP |
| `tools/generate_ambience.py` | Génération d'extraits d'ambiance par IA (Stable Audio Open, en local) |
| `.claude/skills/` | Skills Claude Code : constituer un pack, générer des sons par IA |
| `docs/` | [Spécification](docs/specification.md), [plan de codage](docs/plan-de-codage.md), [format des packs](docs/format-pack.md) |
| `fastlane/metadata` | Fiche de l'appli pour F-Droid et le Play Store |

## Fabriquer un pack de sons

Un pack est une archive ZIP contenant un `manifest.json`, des boucles Ogg Vorbis et un `LICENSES.md`.
Le format est décrit dans [docs/format-pack.md](docs/format-pack.md), avec la signature des packs ; c'est
aussi la voie pour ajouter ses propres sons.

```bash
python3 tools/prepare_loop.py source.wav mon-pack/audio/pluie.ogg   # boucle de 60 s, niveau et Ogg du pack de base
python3 tools/check_pack.py mon-pack/ --zip                         # mêmes règles que l'appli, puis mon-pack.zip
```

Avec Claude Code, les skills `constituer-pack` et `generer-sons-ia` guident toute la démarche. Les sons
générés par ElevenLabs ne peuvent pas entrer dans un pack : ses conditions interdisent de les distribuer
seuls ou en collection.

## Vie privée

Sonorama ne demande ni accès réseau ni accès au stockage. Ses permissions sont le service de premier plan
(lecture média et micro), les notifications, le maintien du processeur éveillé pendant la lecture et le micro.
Le micro n'est demandé qu'au premier usage du mode vocal et n'est ouvert que pendant l'écoute ; la
reconnaissance se fait sur le téléphone et aucun son n'est enregistré. Rien n'est collecté, rien n'est envoyé.
Détail : [politique de confidentialité](PRIVACY.md).

## Contribuer

Voir [CONTRIBUTING.md](CONTRIBUTING.md) et le [code de conduite](CODE_OF_CONDUCT.md).
Les failles de sécurité se signalent en privé : [SECURITY.md](SECURITY.md).

## Licences

- Code : [GNU GPL 3.0](LICENSE).
- Sons du pack de base : [CC0 1.0](app/src/main/assets/basepack/LICENSES.md), 11 créations synthétisées,
  22 enregistrements de Freesound, dont les auteurs sont cités, et 3 sons générés par Stable Audio Open.
- Pictogrammes : Material Icons de Google, licence Apache 2.0.
- Reconnaissance vocale : [Vosk](https://alphacephei.com/vosk/) et son modèle français
  `vosk-model-small-fr-0.22`, licence Apache 2.0 ; JNA, licence Apache 2.0.

---

**English summary.** Sonorama is an Android app that plays looping ambient sounds, mixed live from pages of
touch cards, for story time and tabletop role-playing games. An offline voice mode starts cards when it hears
their keywords while the story is read. No account, no ads, no network access. It is
written in Kotlin with Jetpack Compose and Media3, licensed under GPL-3.0, and available in French and English.
The code builds and its automated tests pass, but it has not yet been run on a physical device.
