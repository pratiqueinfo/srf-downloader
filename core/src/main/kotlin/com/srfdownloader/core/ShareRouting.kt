package com.srfdownloader.core

enum class AppSection {
    SRG,
    INSTAGRAM,
}

object ShareRouting {
    fun sectionFor(shared: String?): AppSection? {
        val trimmed = shared?.trim().orEmpty()
        if (trimmed.isEmpty()) return null
        val target = InputTargets.primaryTarget(trimmed)
        if (target != null && InstagramUrls.isInstagramHost(target)) return AppSection.INSTAGRAM
        if (target != null && InputTargets.isSrgHost(target)) return AppSection.SRG
        if (SrgUrn.parse(trimmed) != null || (target != null && SrgUrn.parse(target) != null)) {
            return AppSection.SRG
        }
        return null
    }
}
