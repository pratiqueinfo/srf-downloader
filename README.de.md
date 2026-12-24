[Français](README.md) · **Deutsch** · [Italiano](README.it.md)

# SRF Downloader

Android-App (7.0+) zum Herunterladen **öffentlicher Videos ohne DRM** der **Medien des Schweizer Service public (SRG SSR: Play SRF, Play RTS, Play RSI, RTR, SWI swissinfo.ch)** direkt in die Galerie.

> **Unabhängiges** Open-Source-Projekt, **nicht verbunden mit der SRG SSR**. Oberfläche auf Französisch, Deutsch und Italienisch (FR · DE · IT).

- **Galerie & Alben**: Zielordner vor dem Download über **Videoalbum** wählen (Neueste, bestehendes oder neues Album).
- **Instagram**: eigener Bereich für öffentliche Reels und Videos, mit Ordnerwahl auf dem Handy.
- **Saubere Dateinamen**: Leerzeichen werden durch `_` ersetzt.
- **Exakter Ausschnitt**: optionales **Ausschnitt schneiden** (`h:m:s`, über yt-dlp und FFmpeg) vor dem Download.
- **Android-Teilen**: Link an die App teilen, um ihn direkt einzufügen.
- **Aktuelle Engine**: integrierte Schaltfläche **yt-dlp aktualisieren**, ohne die App neu zu installieren.

**DRM**-geschützte Videos werden nicht unterstützt und nicht umgangen.

## Installation

- **GitHub Releases**: Laden Sie die neueste Datei `SRF-Downloader-vX.Y.Z.apk` unter [Veröffentlichungen](https://github.com/pratiqueinfo/srf-downloader/releases) herunter und installieren Sie sie.
- **Obtainium**: Fügen Sie `https://github.com/pratiqueinfo/srf-downloader` in [Obtainium](https://github.com/ImranR98/Obtainium) hinzu, um Updates zu erhalten.

## Transparenz & Lizenz

Die veröffentlichten APKs werden automatisch über GitHub Actions ([Release](.github/workflows/release.yml)) aus diesem öffentlichen Code erstellt, inklusive Prüfsumme in `SHA256SUMS.txt`.

Code unter [MIT-Lizenz](LICENSE) (Copyright © 2026 pratiqueinfo). Die APK enthält `yt-dlp` und `FFmpeg` über [youtubedl-android](https://github.com/JunkFood02/youtubedl-android) unter deren eigenen Lizenzen (GNU GPL).

<details>
<summary>Für Entwickler (Prüfsumme & lokaler Build)</summary>

### SHA-256-Prüfsumme kontrollieren

```bash
sha256sum -c SHA256SUMS.txt
```

### Lokaler Build

Voraussetzungen: JDK 17, Android SDK 35 (`ANDROID_HOME` gesetzt).

```bash
./gradlew test
./gradlew :app:assembleRelease
```

</details>
