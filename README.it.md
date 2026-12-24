[Français](README.md) · [Deutsch](README.de.md) · **Italiano**

# SRF Downloader

App Android (7.0+) per scaricare i video **pubblici e senza DRM** dei **media del servizio pubblico svizzero (SSR / SRG SSR: Play SRF, Play RTS, Play RSI, RTR, SWI swissinfo.ch)** e salvarli nella galleria.

> Progetto open source **indipendente**, **non affiliato alla SSR / SRG SSR**. Interfaccia in francese, tedesco e italiano (FR · DE · IT).

- **Galleria e album**: scegli la destinazione prima del download tramite **Album video** (Recenti, album esistente o nuovo album).
- **Instagram**: sezione per reel e video pubblici, con scelta della cartella sul telefono.
- **Nomi di file puliti**: gli spazi vengono sostituiti con `_`.
- **Estratto esatto**: opzione **Taglia un estratto** (`h:m:s`, con yt-dlp e FFmpeg) prima del download.
- **Condivisione Android**: condividi un link verso l’app per inserirlo automaticamente.
- **Motore aggiornato**: pulsante **Aggiorna yt-dlp** integrato, senza reinstallare l’app.

I video protetti da **DRM** non sono supportati e non vengono aggirati.

## Installazione

- **GitHub Releases**: scarica l’ultimo file `SRF-Downloader-vX.Y.Z.apk` dalle [pubblicazioni](https://github.com/pratiqueinfo/srf-downloader/releases) e installalo.
- **Obtainium**: aggiungi `https://github.com/pratiqueinfo/srf-downloader` in [Obtainium](https://github.com/ImranR98/Obtainium) per ricevere gli aggiornamenti.

## Trasparenza e licenza

Gli APK pubblicati sono compilati automaticamente da GitHub Actions ([Release](.github/workflows/release.yml)) a partire da questo codice pubblico, con impronta in `SHA256SUMS.txt`.

Codice sotto [licenza MIT](LICENSE) (Copyright © 2026 pratiqueinfo). L’APK include `yt-dlp` e `FFmpeg` tramite [youtubedl-android](https://github.com/JunkFood02/youtubedl-android) sotto le rispettive licenze (GNU GPL).

<details>
<summary>Per sviluppatori (verifica e compilazione locale)</summary>

### Verificare l’impronta SHA-256

```bash
sha256sum -c SHA256SUMS.txt
```

### Compilazione locale

Requisiti: JDK 17, Android SDK 35 (`ANDROID_HOME` configurato).

```bash
./gradlew test
./gradlew :app:assembleRelease
```

</details>
