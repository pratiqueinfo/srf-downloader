**Français** · [Deutsch](README.de.md) · [Italiano](README.it.md)

# SRF Downloader

Application Android (7.0+) pour télécharger les vidéos **publiques et sans DRM** des **médias du service public suisse (SSR / SRG SSR : Play SRF, Play RTS, Play RSI, RTR, SWI swissinfo.ch)** et les enregistrer dans la galerie.

> Projet open source **indépendant**, **non affilié à la SSR / SRG SSR**. Interface en français, allemand et italien (FR · DE · IT).

- **Galerie & albums** : choisissez la destination avant le téléchargement via **Album vidéo** (Récents, album existant ou nouvel album).
- **Instagram** : onglet pour les Reels et vidéos publiques, avec choix du dossier sur le mobile.
- **Noms de fichiers propres** : les espaces sont remplacés par des `_`.
- **Extrait exact** : option « Couper un extrait » (`h:m:s`, yt-dlp et FFmpeg) avant le téléchargement.
- **Partage Android** : partagez un lien vers l’application pour le pré-remplir.
- **Moteur à jour** : bouton **Mettre à jour yt-dlp** intégré, sans réinstaller l’application.

Les vidéos protégées par **DRM** ne sont pas prises en charge et ne sont pas contournées.

## Installation

- **GitHub Releases** : téléchargez le dernier fichier `SRF-Downloader-vX.Y.Z.apk` depuis les [publications](https://github.com/pratiqueinfo/srf-downloader/releases) et installez-le.
- **Obtainium** : ajoutez `https://github.com/pratiqueinfo/srf-downloader` dans [Obtainium](https://github.com/ImranR98/Obtainium) pour suivre les mises à jour.

## Transparence & licence

Les APK publiés sont compilés automatiquement par GitHub Actions ([Release](.github/workflows/release.yml)) à partir de ce code public, avec leur empreinte dans `SHA256SUMS.txt`.

Code sous [licence MIT](LICENSE) (Copyright © 2026 pratiqueinfo). L’APK inclut `yt-dlp` et `FFmpeg` via [youtubedl-android](https://github.com/JunkFood02/youtubedl-android) sous leurs propres licences (GNU GPL).

<details>
<summary>Pour les développeurs (vérification & compilation locale)</summary>

### Vérifier l’empreinte SHA-256

```bash
sha256sum -c SHA256SUMS.txt
```

### Compilation locale

Prérequis : JDK 17, Android SDK 35 (`ANDROID_HOME` configuré).

```bash
./gradlew test
./gradlew :app:assembleRelease
```

</details>
