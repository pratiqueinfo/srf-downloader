package com.srfdownloader.core

object Messages {
    const val DRM = "Cette vidéo est protégée par DRM et n'est pas prise en charge."
    const val NO_STREAM = "Aucun flux public non protégé n'est disponible pour cette vidéo."
    const val BLOCKED = "Cette vidéo n'est pas disponible (restriction géographique ou blocage)."
    const val INVALID = "Lien ou URN invalide. Collez une adresse Play SRF, RTS, RSI ou une URN SRG."
    const val BAD_RESPONSE = "La réponse du service SRG est illisible."
    const val NOT_FOUND = "Cette vidéo est introuvable."
    const val GALLERY = "Impossible d'enregistrer la vidéo dans la galerie."
    const val NETWORK = "Pas de connexion. Vérifiez le réseau et réessayez."
    const val UPDATE_FAIL = "Échec de la mise à jour de yt-dlp."
    const val UPDATE_OK = "yt-dlp a été mis à jour."
    const val UPDATE_CURRENT = "yt-dlp est déjà à jour."
    const val DONE = "Terminé. La vidéo est dans Récents."
    const val SAVING = "Enregistrement dans la galerie…"
    const val DOWNLOADING = "Téléchargement en cours…"
    const val TRIMMING = "Coupe exacte en cours… Le réencodage peut prendre un peu plus de temps."
    const val ANALYZING = "Analyse du lien…"
    const val PREPARING_ENGINE = "Préparation du moteur yt-dlp…"
    const val UPDATING = "Mise à jour de yt-dlp…"
    const val MERGING = "Assemblage de la vidéo…"
    const val BUSY = "Un téléchargement est déjà en cours."
    const val EMPTY_CLIPBOARD = "Le presse-papiers est vide."
    const val STORAGE_DENIED = "L'autorisation de stockage est nécessaire pour enregistrer la vidéo dans la galerie."
    const val NO_MP4 = "Le flux public n'a pas pu être enregistré en MP4."
    const val INTERRUPTED = "Téléchargement interrompu."
    const val IDLE = "Collez un lien public, puis touchez Télécharger."
    const val START_FAILED = "Impossible de démarrer le téléchargement."
}

object DrmSignals {
    private val token = Regex("(?<![a-z0-9])(drm|widevine|playready|fairplay)(?![a-z0-9])")

    fun isDrm(text: String?): Boolean {
        if (text.isNullOrBlank()) return false
        return token.containsMatchIn(text.lowercase())
    }
}
