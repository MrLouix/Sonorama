# Publier sur le Play Store

Guide destiné aux personnes qui publient l'appli (propriétaire du dépôt, mainteneurs). Il n'est pas utile pour
compiler ou contribuer : voir le [README](../README.md).

Le Play Store reçoit un AAB signé par une clé d'envoi ; Google garde la clé de l'appli (Play App Signing).

1. Créer la clé d'envoi sur sa machine (commande dans `keystore.properties.example`), puis copier ce fichier en
   `keystore.properties` et le remplir. La clé, ses mots de passe et ce fichier restent hors du dépôt.
2. En local, `versionCode` et `versionName` viennent de `app/build.gradle.kts` (à augmenter à la main). Sur la CI, ils
   sont calculés (voir ci-dessous).
3. `./gradlew bundleRelease` → `app/build/outputs/bundle/release/app-release.aab`, signé si
   `keystore.properties` existe. Sans lui, la version reste non signée, ce qu'attend F-Droid.
4. Dans la Play Console : politique de confidentialité = l'adresse de [PRIVACY.md](../PRIVACY.md) sur GitHub ;
   sécurité des données = aucune donnée collectée ; services de premier plan à déclarer : lecture média et micro.

## Publication automatique (GitHub Actions)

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
