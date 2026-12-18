[Français](README.md) · **Deutsch** · [Italiano](README.it.md)

# SRF Downloader

Android-App, die **öffentliche Videos ohne DRM** der **Medien des Schweizer Service public (SRG SSR: Play SRF, Play RTS, Play RSI, RTR, SWI swissinfo.ch)** herunterlädt und in der Galerie des Geräts speichert.

> **Unabhängiges** Open-Source-Projekt, **nicht verbunden mit der SRG SSR** (SRF, RTS, RSI, RTR, SWI).

Der Dateiname enthält keine Leerzeichen: Leerzeichen werden zu `_`, zum Beispiel `10_vor_10_vom_03.12.2026.mp4`. Vor dem Download legt **Album vidéo** (Videoalbum; die Oberfläche der App ist derzeit auf Französisch) den Speicherort fest: Récents (Movies), ein bereits auf dem Gerät vorhandenes Album oder ein neues Album. Das Teilen über Android (`ACTION_SEND`, `text/plain`) füllt den Link aus, ohne den Download zu starten. **Mettre à jour yt-dlp** (yt-dlp aktualisieren) aktualisiert die integrierte Engine, ohne die App neu zu installieren.

Android 7.0 oder neuer.

## DRM-geschützte Videos

DRM-geschützte Streams werden **nicht** unterstützt. Die App entschlüsselt sie nicht und umgeht den Schutz nicht. Ein geschütztes Video wird abgelehnt.

## Installation

### GitHub Releases

1. Öffnen Sie die [Veröffentlichungen](https://github.com/pratiqueinfo/srf-downloader/releases).
2. Laden Sie `SRF-Downloader-vX.Y.Z.apk` und `SHA256SUMS.txt` herunter.
3. Prüfen Sie die Prüfsumme und installieren Sie dann die APK.

```bash
sha256sum -c SHA256SUMS.txt
```

### Obtainium

[Obtainium](https://github.com/ImranR98/Obtainium) bietet die in GitHub Releases veröffentlichten Updates an. Fügen Sie diese Adresse hinzu:

`https://github.com/pratiqueinfo/srf-downloader`

## Transparenz

Die APKs der GitHub Releases werden vom GitHub-Actions-Workflow [Release](.github/workflows/release.yml) direkt aus dem öffentlichen Code dieses Repositorys erstellt. Jede Veröffentlichung enthält `SHA256SUMS.txt`, die SHA-256-Prüfsumme der APK.

## Lokaler Build

Voraussetzungen: JDK 17, Android SDK 35, build-tools 35.0.0 und `ANDROID_HOME`, das auf das SDK zeigt.

```bash
./gradlew test
./gradlew :app:assembleRelease
```

Die signierte Release-APK ist `app/build/outputs/apk/release/app-release.apk`. Die Signatur wird nur angewendet, wenn alle vier folgenden Werte gesetzt sind, als Umgebungsvariablen oder als Gradle-Properties:

- `SIGNING_KEYSTORE_PATH`
- `SIGNING_KEYSTORE_PASSWORD`
- `SIGNING_KEY_ALIAS`
- `SIGNING_KEY_PASSWORD`

## Dauerhafte Signatur

Damit spätere Veröffentlichungen die bereits installierte App ersetzen können, hinterlegen die Maintainer diese Secrets im GitHub-Repository:

| Secret | Inhalt |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | Base64-codierte Keystore-Datei |
| `ANDROID_KEYSTORE_PASSWORD` | Passwort des Keystores |
| `ANDROID_KEY_ALIAS` | Alias des Schlüssels |
| `ANDROID_KEY_PASSWORD` | Passwort des Schlüssels |

```bash
base64 -w 0 mein-schluessel.jks
```

Ist `ANDROID_KEYSTORE_BASE64` leer, erzeugt der Workflow für die Dauer der Veröffentlichung einen Schlüssel (`CN=pratiqueinfo`, `O=pratiqueinfo`, `C=CH`). Die Veröffentlichung ist also signiert, doch dieser Schlüssel ändert sich bei jedem Lauf. Der Text der Veröffentlichung weist dann darauf hin, dass die Secrets `ANDROID_KEYSTORE_*` für Updates über die bestehende Installation nötig sind.

## Lizenz

Der Code dieser App steht unter der [MIT-Lizenz](LICENSE), Copyright (c) 2026 pratiqueinfo.

Die veröffentlichte APK enthält über [youtubedl-android](https://github.com/JunkFood02/youtubedl-android) auch yt-dlp und FFmpeg. Diese Komponenten bleiben unter ihren eigenen Lizenzen (GNU GPL).
