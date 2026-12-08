# Play Console — fiche de publication de Sonorama

Réponses à donner dans la Play Console, déduites du code au 2 décembre 2026 (manifeste, dépendances,
`PRIVACY.md`). **(à vérifier)** marque une réponse déduite qui n'a pas encore été relue ; retirer la marque une
fois la réponse confirmée. Si le code change (permission, dépendance, service), relire la section concernée.

| | |
| --- | --- |
| Nom | Sonorama |
| Identifiant | `io.github.mrlouix.sonorama` |
| Type | Appli, gratuite |
| Langue par défaut | Français (fr-FR), traduction anglaise (en-US) |
| Fiche Store | `fastlane/metadata/android/<langue>/` (textes, icône, bannière, captures) |
| Site | https://mrlouix.github.io/Sonorama/ |
| Politique de confidentialité | https://mrlouix.github.io/Sonorama/privacy/ (générée depuis `PRIVACY.md`) |
| Lien du test fermé | https://play.google.com/apps/testing/io.github.mrlouix.sonorama |

## 1. Checklist, dans l'ordre de la Console

- [ ] **Créer l'appli** : nom Sonorama, langue par défaut français, appli, gratuite, accepter les déclarations.
- [ ] **Contenu de l'appli** (menu Règles et programmes) : toutes les déclarations de la section 2.
- [ ] **Fiche Store principale** : copier titre, descriptions courte et longue depuis `fr-FR/`, envoyer
      l'icône, la bannière (`featureGraphic.png`) et les captures. Ajouter la traduction `en-US` (textes et
      bannière ; captures anglaises à venir, sinon les françaises sont reprises).
- [ ] **Paramètres de la fiche Store** : catégorie, tags, coordonnées (section 2.11).
- [ ] **Test interne** : créer une version, envoyer le premier AAB **à la main** (`tools/release.sh` le prépare),
      accepter Play App Signing (Google génère la clé de l'appli). S'ajouter comme testeur et installer depuis le
      Play Store pour vérifier.
- [ ] **Test fermé** : piste « Test fermé - Alpha », liste de testeurs par e-mail, même AAB. **Au moins 12
      testeurs inscrits pendant 14 jours d'affilée** (exigence des comptes personnels récents). Tenir le journal
      de la section 3.
- [ ] **Demande d'accès à la production** (Tableau de bord), une fois les 14 jours passés : questionnaire nourri par
      le journal du test.
- [ ] **Production** : promouvoir la version, choisir les pays, lancer. Remplacer ensuite le bouton « bêta » du site
      par le badge officiel Google Play.

## 2. Contenu de l'appli : réponses

### 2.1 Politique de confidentialité
URL : https://mrlouix.github.io/Sonorama/privacy/. Elle est obligatoire à cause de la permission `RECORD_AUDIO`.
Vérifier que la page répond avant de la saisir.

### 2.2 Accès à l'appli
**Toutes les fonctionnalités sont disponibles sans restriction d'accès.** Pas de compte ni de connexion. La visite
guidée du premier lancement se passe.

### 2.3 Annonces
**Non**, l'appli ne contient pas d'annonces. Aucun SDK publicitaire dans les dépendances.

### 2.4 Identifiant publicitaire
**Non**, l'appli n'utilise pas l'identifiant publicitaire. Aucune dépendance Google Play Services, donc pas de
permission `com.google.android.gms.permission.AD_ID` **(à vérifier)** dans le manifeste fusionné :
`./gradlew :app:processReleaseMainManifest`, puis
`grep AD_ID $(find app/build/intermediates -path '*release*' -name AndroidManifest.xml)` ne doit rien trouver.

### 2.5 Classification du contenu (questionnaire IARC)
- E-mail de contact du questionnaire : celui du compte développeur.
- Catégorie : **Toutes les autres applis** (utilitaire, productivité, communication ou autre) **(à vérifier)**.
  « Divertissement » se défend aussi.
- Violence, peur, sexualité, langage grossier, substances contrôlées, humour cru, jeux d'argent : **Non**.
- Les utilisateurs interagissent-ils ou échangent-ils du contenu ? **Non** : pas de réseau. L'import de packs se
  fait depuis un fichier choisi par l'utilisateur.
- Partage de la position avec d'autres utilisateurs : **Non**.
- Achats de biens numériques : **Non**.
- Accès libre à Internet (navigateur, moteur de recherche) : **Non**, pas de permission `INTERNET`.
- Classification attendue : PEGI 3 / Tous publics.

### 2.6 Public cible et contenu
- Tranches d'âge : **18 ans et plus** **(à vérifier)**. Sonorama s'adresse aux adultes qui lisent à voix haute ou
  mènent des parties ; la fiche a été réécrite dans ce sens (PR #16). Choisir une tranche de moins de 13 ans
  ferait entrer l'appli dans le programme Familles, avec ses exigences propres.
- « La fiche Store pourrait-elle attirer involontairement les enfants ? » **Non** : textes, captures et bannière
  visent l'adulte lecteur ou meneur de jeu. Si la Console insiste, expliquer que l'enfant écoute l'histoire mais
  n'utilise pas l'appli.

### 2.7 Sécurité des données
- « Votre appli collecte-t-elle ou partage-t-elle l'un des types de données utilisateur requis ? » **Non.**
  - **Micro** : le mode vocal traite le son sur l'appareil avec Vosk, hors ligne. Rien n'est enregistré, conservé
    ni transmis. Selon la définition de Google, une donnée traitée uniquement sur l'appareil n'est pas
    « collectée ».
  - **Fichiers** : les packs et les pages importés sont lus via le sélecteur de fichiers d'Android et restent dans
    le stockage privé de l'appli.
  - **Réseau** : aucune permission `INTERNET`, aucun service tiers (analyse, plantages, publicité).
- La section « chiffrement en transit » et la demande de suppression des données ne s'appliquent pas (pas de
  collecte, pas de compte).
- Résultat affiché sur la fiche : « Aucune donnée collectée », « Aucune donnée partagée avec des tiers ».

### 2.8 Services de premier plan
Deux types sont déclarés dans le manifeste. Pour chacun, la Console demande l'usage, l'impact si le service était
interrompu et souvent **un lien vers une vidéo** (YouTube non répertoriée par exemple) montrant la fonction.
- **`mediaPlayback`** (`PlaybackService`) : lecture continue des ambiances choisies par l'utilisateur,
  y compris écran éteint ou appli en arrière-plan, avec une notification média pour mettre en pause.
  Interrompu, le son se couperait au milieu d'une lecture ou d'une partie.
  Vidéo : lancer deux ambiances, éteindre l'écran, montrer que le son continue et la notification.
- **`microphone`** (`VoiceService`) : mode vocal, démarré par l'utilisateur depuis l'appli visible. Il écoute
  les mots-clés de l'histoire pour lancer le son correspondant, écran éteint pendant la lecture. Reconnaissance
  locale, rien n'est enregistré. Interrompu, le mode vocal s'arrêterait dès que l'écran s'éteint.
  Vidéo : activer le mode vocal, éteindre l'écran, prononcer un mot-clé (par exemple « pluie »), le son démarre.
- [ ] Vidéos tournées et mises en ligne **(à faire)**.

### 2.9 Applis d'actualités, applis gouvernementales, santé
**Non** à chacune.

### 2.10 Fonctionnalités financières
**Mon appli ne fournit aucune fonctionnalité financière.**

### 2.11 Paramètres de la fiche Store
- Catégorie : **Musique et audio** **(à vérifier)**.
- Tags : jusqu'à 5 parmi ceux que propose la Console, par exemple « Sons d'ambiance », « Lecture ».
- E-mail public : obligatoire et affiché sur la fiche. Un alias suffit (le site affiche déjà une adresse mozmail).
- Site web : https://mrlouix.github.io/Sonorama/.
- Téléphone : facultatif, à laisser vide.

## 3. Journal du test fermé

La demande d'accès à la production demande en substance : comment les testeurs ont été recrutés, s'ils ont
réellement utilisé l'appli, quels retours sont arrivés, ce qui a changé grâce à eux, à qui s'adresse l'appli et
pourquoi elle est prête. Noter au fil de l'eau :

| Date | Testeurs inscrits | Retour reçu | Suite donnée (issue, PR, version) |
| --- | --- | --- | --- |
| | | | |

- Recrutement : inscription par e-mail via le site, puis ajout à la liste de testeurs de la Console et envoi du
  lien du test fermé.
- Le compteur des 14 jours ne tourne que si au moins 12 testeurs restent inscrits ; en recruter quelques-uns
  de plus.

## 4. À chaque mise à jour

Le circuit complet est dans [publication.md](publication.md) :
`versionCode` et `versionName`, changelog `changelogs/<versionCode × 10>.txt` en fr et en, fusion, tag `vX.Y.Z`,
workflow Release, puis `tools/release.sh vX.Y.Z [piste]`, qui signe l'AAB et l'envoie sur la piste.
Relire la section 2 si une permission, une dépendance ou un service a changé : la Console exige de
mettre à jour les déclarations avant d'accepter la version.
