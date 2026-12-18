[Français](README.md) · [Deutsch](README.de.md) · **Italiano**

# SRF Downloader

App Android che scarica i video **pubblici e senza DRM** dei **media del servizio pubblico svizzero (SSR / SRG SSR: Play SRF, Play RTS, Play RSI, RTR, SWI swissinfo.ch)** e li salva nella galleria del dispositivo.

> Progetto open source **indipendente**, **non affiliato alla SSR / SRG SSR** (SRF, RTS, RSI, RTR, SWI).

Il nome del file non contiene spazi: gli spazi diventano `_`, per esempio `10_vor_10_vom_03.12.2026.mp4`. Prima del download, **Album vidéo** (album video; l’interfaccia dell’app è attualmente in francese) sceglie la destinazione: Récents (Movies), un album già presente sul dispositivo o un nuovo album. La condivisione Android (`ACTION_SEND`, `text/plain`) inserisce il link senza avviare il download. **Mettre à jour yt-dlp** (aggiorna yt-dlp) aggiorna il motore integrato senza reinstallare l’app.

Android 7.0 o successivo.

## Video protetti da DRM

I flussi protetti da DRM **non** sono supportati. L’app non li decifra e non aggira la protezione. Un video protetto viene rifiutato.

## Installazione

### GitHub Releases

1. Apri le [pubblicazioni](https://github.com/pratiqueinfo/srf-downloader/releases).
2. Scarica `SRF-Downloader-vX.Y.Z.apk` e `SHA256SUMS.txt`.
3. Verifica l’impronta, poi installa l’APK.

```bash
sha256sum -c SHA256SUMS.txt
```

### Obtainium

[Obtainium](https://github.com/ImranR98/Obtainium) propone gli aggiornamenti pubblicati in GitHub Releases. Aggiungi questo indirizzo:

`https://github.com/pratiqueinfo/srf-downloader`

## Trasparenza

Gli APK delle GitHub Releases sono compilati direttamente dal codice pubblico di questo repository, dal workflow GitHub Actions [Release](.github/workflows/release.yml). Ogni pubblicazione contiene `SHA256SUMS.txt`, l’impronta SHA-256 dell’APK.

## Compilazione locale

Requisiti: JDK 17, Android SDK 35, build-tools 35.0.0 e `ANDROID_HOME` che punta all’SDK.

```bash
./gradlew test
./gradlew :app:assembleRelease
```

L’APK release firmato è `app/build/outputs/apk/release/app-release.apk`. La firma viene applicata solo se tutti e quattro i valori seguenti sono definiti, come variabili d’ambiente o come proprietà Gradle:

- `SIGNING_KEYSTORE_PATH`
- `SIGNING_KEYSTORE_PASSWORD`
- `SIGNING_KEY_ALIAS`
- `SIGNING_KEY_PASSWORD`

## Firma persistente

Affinché le pubblicazioni successive possano sostituire l’app già installata, i manutentori aggiungono questi segreti al repository GitHub:

| Segreto | Contenuto |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | File keystore codificato in Base64 |
| `ANDROID_KEYSTORE_PASSWORD` | Password del keystore |
| `ANDROID_KEY_ALIAS` | Alias della chiave |
| `ANDROID_KEY_PASSWORD` | Password della chiave |

```bash
base64 -w 0 mia-chiave.jks
```

Se `ANDROID_KEYSTORE_BASE64` è vuoto, il workflow crea una chiave per la durata della pubblicazione (`CN=pratiqueinfo`, `O=pratiqueinfo`, `C=CH`). La pubblicazione è quindi firmata, ma questa chiave cambia a ogni esecuzione. Il testo della pubblicazione indica allora che i segreti `ANDROID_KEYSTORE_*` sono necessari per gli aggiornamenti sull’app già installata.

## Licenza

Il codice di questa app è sotto [licenza MIT](LICENSE), Copyright (c) 2026 pratiqueinfo.

L’APK pubblicato include anche yt-dlp e FFmpeg, tramite [youtubedl-android](https://github.com/JunkFood02/youtubedl-android). Questi componenti restano sotto le proprie licenze (GNU GPL).
