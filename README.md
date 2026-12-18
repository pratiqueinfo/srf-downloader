**Français** · [Deutsch](README.de.md) · [Italiano](README.it.md)

# SRF Downloader

Application Android qui télécharge les vidéos **publiques et sans DRM** des **médias du service public suisse (SSR / SRG SSR : Play SRF, Play RTS, Play RSI, RTR, SWI swissinfo.ch)**, puis les enregistre dans la galerie.

> Projet open source **indépendant**, **non affilié à la SSR / SRG SSR** (SRF, RTS, RSI, RTR, SWI).

Le nom de fichier ne contient pas d’espace : les blancs deviennent des `_`, par exemple `10_vor_10_vom_03.12.2026.mp4`. Avant le téléchargement, **Album vidéo** choisit la destination : Récents (Movies), un album déjà présent sur l’appareil, ou un nouvel album. Un partage (`ACTION_SEND`, `text/plain`) remplit le lien sans lancer le téléchargement. **Mettre à jour yt-dlp** met à jour le moteur intégré sans réinstaller l’application.

Android 7.0 ou plus récent.

## Vidéos protégées par DRM

Les flux protégés par DRM ne sont **pas** pris en charge. L’application ne les déchiffre pas et ne contourne pas la protection. Une vidéo protégée est refusée.

## Installation

### GitHub Releases

1. Ouvrez les [publications](https://github.com/pratiqueinfo/srf-downloader/releases).
2. Téléchargez `SRF-Downloader-vX.Y.Z.apk` et `SHA256SUMS.txt`.
3. Contrôlez l’empreinte, puis installez l’APK.

```bash
sha256sum -c SHA256SUMS.txt
```

### Obtainium

[Obtainium](https://github.com/ImranR98/Obtainium) propose les mises à jour publiées dans GitHub Releases. Ajoutez cette adresse :

`https://github.com/pratiqueinfo/srf-downloader`

## Transparence

Les APK des GitHub Releases sont compilés directement à partir du code public de ce dépôt, par le workflow GitHub Actions [Release](.github/workflows/release.yml). Chaque publication contient `SHA256SUMS.txt`, l’empreinte SHA-256 de l’APK.

## Compilation locale

Prérequis : JDK 17, Android SDK 35, build-tools 35.0.0, et `ANDROID_HOME` pointant vers le SDK.

```bash
./gradlew test
./gradlew :app:assembleRelease
```

L’APK release signé est `app/build/outputs/apk/release/app-release.apk`. La signature n’est appliquée que si les quatre valeurs suivantes sont toutes définies, comme variables d’environnement ou comme propriétés Gradle :

- `SIGNING_KEYSTORE_PATH`
- `SIGNING_KEYSTORE_PASSWORD`
- `SIGNING_KEY_ALIAS`
- `SIGNING_KEY_PASSWORD`

## Signature persistante

Pour que les publications suivantes puissent remplacer l’application déjà installée, les mainteneurs ajoutent ces secrets au dépôt GitHub :

| Secret | Contenu |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | Fichier keystore encodé en Base64 |
| `ANDROID_KEYSTORE_PASSWORD` | Mot de passe du keystore |
| `ANDROID_KEY_ALIAS` | Alias de la clé |
| `ANDROID_KEY_PASSWORD` | Mot de passe de la clé |

```bash
base64 -w 0 ma-cle.jks
```

Si `ANDROID_KEYSTORE_BASE64` est vide, le workflow crée une clé le temps de la publication (`CN=pratiqueinfo`, `O=pratiqueinfo`, `C=CH`). La première publication est donc signée, mais cette clé change à chaque exécution. Le texte de la publication indique alors que les secrets `ANDROID_KEYSTORE_*` sont nécessaires pour les mises à jour sur place.

## Licence

Le code de cette application est sous [licence MIT](LICENSE), Copyright (c) 2026 pratiqueinfo.

L’APK publié inclut aussi yt-dlp et FFmpeg, par l’intermédiaire de [youtubedl-android](https://github.com/JunkFood02/youtubedl-android). Ces composants restent sous leurs propres licences (GNU GPL).
