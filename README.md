# Ondes : radio & podcasts pour Android

Une application Android moderne (Kotlin, Jetpack Compose, Material 3) pour écouter la radio en direct et des podcasts.

## Fonctionnalités

**Radio**
- Plus de 50 000 stations du monde entier grâce à l'annuaire libre **[Radio Browser](https://www.radio-browser.info)** (API ouverte, sans clé, données sous licence libre).
- Classement des stations les plus écoutées, par pays (France, Belgique, Suisse, Canada, etc.) ou dans le monde entier.
- Recherche par nom et filtrage par genre (Pop, Info, Jazz, Électro, Classique…).
- Titre en cours de diffusion (métadonnées ICY) quand la station le fournit.
- Favoris et historique d'écoute.

**Podcasts**
- Classement des meilleurs podcasts et recherche via l'API publique **iTunes Search** (sans clé).
- Lecture directe des **flux RSS** ouverts des podcasts.
- Abonnements, reprise là où vous vous étiez arrêté, épisodes marqués comme écoutés.
- Vitesse de lecture (0,75× à 2×), recul de 10 s et avance de 30 s.

**Lecteur**
- Lecture en arrière-plan avec Media3/ExoPlayer : notification, écran de verrouillage, casque Bluetooth, gestion du focus audio, pause quand le casque est débranché.
- Lecteur plein écran teinté selon la couleur dominante de la pochette, mini-lecteur persistant.
- Minuteur de mise en veille.

## Récupérer l'APK

Chaque envoi de code sur GitHub déclenche la compilation via GitHub Actions (`.github/workflows/android.yml`).
Le plus simple : sur la page du dépôt, cliquez sur **Releases** (colonne de droite, ou en bas de page sur mobile), puis sur **Ondes.apk**.
Elle est aussi disponible dans l'onglet **Actions**, artefact **ondes-apk**. Autorisez ensuite l'installation depuis des sources inconnues sur le téléphone.

## Compiler soi-même

Ouvrez le projet dans Android Studio, ou en ligne de commande avec un SDK Android installé :

```bash
./gradlew assembleDebug
```

L'APK se trouve alors dans `app/build/outputs/apk/debug/`.

## Architecture

```
app/src/main/java/com/tetoutou/ondes/
├── data/        API Radio Browser, iTunes, analyse RSS, bibliothèque locale
├── playback/    PlaybackService (MediaSessionService) + PlayerController
└── ui/          Écrans Compose : radio, podcasts, bibliothèque, lecteur
```

Android 8.0 (API 26) minimum.
