# Journal des modifications

Ce fichier suit le format [Keep a Changelog](https://keepachangelog.com/fr/1.1.0/) ;
le projet applique le [versionnage sémantique](https://semver.org/lang/fr/).

## [Non publié]

### Corrigé

- La bibliothèque ne montre plus d'état à moitié à jour pendant l'import d'un pack ou l'enregistrement d'une
  page : un appui sur une carte n'est plus perdu, et une carte en lecture n'est plus coupée.
- Tests d'écran stables : chaque test repart de réglages vierges (le dernier mix d'un test revenait dans le suivant).

## [0.2.0] - 2026-12-08

### Ajouté

- Écran de chargement au lancement : animation du logo en plein écran (la lune se couche, le soleil se lève),
  conseil d'utilisation tiré au hasard, bouton « Passer » qui affiche un cercle de chargement et ouvre l'appli
  dès qu'elle est prête.

### Modifié

- Publication : le workflow Release vérifie la version taguée et prépare sa Release GitHub en brouillon ;
  `tools/release.sh` signe l'AAB et l'envoie sur le Play Store depuis la machine du mainteneur.

## [0.1.0] - 2026-12-03

Première version, en test sur le Play Store.

### Ajouté

- Réglage « Taille des cartes » (Normale, Compacte, Très compacte) : les deux dernières mettent quatre cartes par ligne
  au lieu de trois, pour en voir davantage à l'écran sur un téléphone.
- Mode vocal : bouton micro dans la barre du bas ; les cartes de la page affichée dont un mot-clé est
  entendu jouent pendant une durée réglable (3 à 30 s), en plus du mix. Reconnaissance hors ligne par Vosk,
  écoute écran éteint, micro coupé en pause, arrêt automatique après 5 minutes sans mot-clé.
- Mots-clés par carte et par langue, déclarés par les packs (champ `keywords`) et modifiables en
  touchant une carte en mode paramétrage, ou depuis l'onglet d'une page ; mots inconnus du modèle signalés. Mots-clés fournis pour tous les sons du pack de base.
- Modèle vocal français intégré ; modèle anglais officiel importable. Langue de l'histoire réglable.
- Version de débogage seulement : transcription du texte entendu, exportable en CSV (page, mots-clés reconnus,
  confiances, niveau du micro), et second reconnaisseur à l'essai pour les voix d'enfant.
- Filtre des mots-clés par confiance ou stabilité ; phrases moins découpées (fin après 1 s de silence).
- Un APK par type de processeur.
- Publication sur le Play Store : AAB (`bundleRelease`) signé par une clé d'envoi lue dans `keystore.properties`,
  non versionné ; politique de confidentialité (`PRIVACY.md`) ; marche à suivre dans le README.
- Visite guidée de l'écran principal en 9 étapes, au premier lancement et depuis le menu ⋮ : cartes, volume,
  lecture/pause, panneau « En cours », pages, mode Plan, mode vocal, mots-clés. Le mix en cours est mis de côté
  pendant la visite, puis rendu tel quel.
- Un appui sur une carte lancée à la voix la garde en lecture, comme une carte lancée à la main ; un
  second appui l'arrête.
- Outils de pack : `tools/prepare_loop.py` (boucle sans raccord, niveau et Ogg du pack de base, contrôle),
  `tools/check_pack.py` (règles de l'appli, durée et format audio, symboles, vocabulaire Vosk, ZIP),
  `tools/generate_ambience.py` (Stable Audio Open en local).
- Skills Claude Code `constituer-pack` et `generer-sons-ia`.

- Signature des packs (ECDSA P-256) : mention « officiel », « signé » ou « non signé », clé mémorisée au
  premier import, outil `tools/sign_pack.py`. Format de pack 2, le format 1 reste lisible.
- Confirmation avant toute mise à jour d'un pack, avec l'empreinte du fichier affichée à la demande.

- Écran principal : pages à onglets, grille de cartes, barre de commande, panneau « En cours ».
- Moteur de mixage : jusqu'à 12 sons en boucle, fondus d'entrée et de sortie, pause et reprise du mix.
- Mode plan : changements préparés sur plusieurs pages, appliqués ensemble en fondu croisé.
- Volume par carte, par appui long puis glissement vertical, mémorisé entre les sessions.
- Lecture en arrière-plan avec notification média, écran verrouillé et casque Bluetooth.
- Pack de base de 36 boucles sous CC0 (Nature et météo, Ville et machines, Féerique) : 22 enregistrements
  de Freesound, 3 sons générés par Stable Audio Open (chouette, vache, chat) et 11 sons synthétisés, au niveau
  visé de −17 LUFS (la grotte reste plus basse).
- Pages personnalisées : création, édition, réordonnancement, duplication, export et import.
- Cartes composées et scènes (enregistrement du mix en cours).
- Import de packs ZIP depuis le téléphone, avec vérifications et bilan ; écran des licences des sons.
- Réglages : durées de fondu, thème clair ou sombre, langue (français, anglais).

### Corrigé

- Mode vocal : un mot-clé redit après une phrase abandonnée par le reconnaisseur déclenche de nouveau sa carte.
- Barre de commande et noms de cartes lisibles sur écran étroit et jusqu'à 200 % de taille de police.
- Les messages (limites atteintes, refus) s'affichent sur l'écran où ils se produisent.
- La pré-écoute s'arrête en quittant l'appli, sur un appel et au débranchement du casque.
- Relancer la lecture pendant un appel ne joue plus par-dessus l'appel.
- Un son illisible arrête sa carte au lieu de la laisser affichée active en silence.
- La limite de 12 sons est revérifiée à l'application d'un plan.
- En pause, les lecteurs sont rendus au système.
- L'export d'une page survit à une rotation de l'écran.
- La confirmation et le bilan d'import s'affichent quel que soit l'écran.
- Un son qui change de page dans une mise à jour de pack quitte l'ancienne page.
- Les icônes de la barre d'état suivent le thème choisi dans l'appli.

### Sécurité

- Un pack dont deux pages portent le même nom ne fait plus planter le sélecteur de cartes.
- Liste fermée de licences : les variantes « NonCommercial » et « NoDerivs » ne passent plus.
- Remplacement d'un pack : l'ancien contenu n'est supprimé qu'une fois le nouveau en place.
- Longueur maximale pour les champs libres du manifeste.
- Somme de contrôle de la distribution Gradle dans le wrapper.
