package dev.animeruu.update

/** Keputusan tunggal untuk penawaran pembaruan. */
enum class UpdateDecision {
    /** Tampilkan/unduh rilis. */
    OFFER,
    /** Versi terpasang sama atau lebih baru. */
    UP_TO_DATE,
    /** Rilis punya versionCode yang tidak lebih baru dari yang terpasang. */
    NOT_NEWER,
}

/**
 * Kebijakan versi untuk updater. Dibuat murni (tanpa Android) agar build CI/ rilis normal
 * tidak memakai dua aturan berbeda: `check()` (semver) dan `verify()` (versionCode).
 */
object UpdatePolicy {
    const val CI_NOTE = "Build CI — pembaruan otomatis dinonaktifkan; periksa manual."

    fun isCiBuild(version: String): Boolean =
        version.contains("-ci.", ignoreCase = true) || Version.parse(version)?.pre != null

    /**
     * Prioritas:
     * 1. Build CI + check otomatis → selalu [UpdateDecision.UP_TO_DATE].
     * 2. Remote punya versionCode dan <= installed → [UpdateDecision.NOT_NEWER].
     * 3. Remote punya versionCode > installed → [UpdateDecision.OFFER].
     * 4. Tanpa code: semver remote > current → [UpdateDecision.OFFER], selain itu UP_TO_DATE.
     */
    fun decide(
        currentVersion: String,
        currentCode: Long,
        remoteVersion: String?,
        remoteCode: Long?,
        manual: Boolean,
    ): UpdateDecision {
        if (isCiBuild(currentVersion) && !manual) return UpdateDecision.UP_TO_DATE
        val remote = Version.parse(remoteVersion) ?: return UpdateDecision.UP_TO_DATE
        if (remoteCode != null) {
            return if (remoteCode > currentCode) UpdateDecision.OFFER else UpdateDecision.NOT_NEWER
        }
        val current = Version.parse(currentVersion)
        return if (current == null || remote > current) UpdateDecision.OFFER else UpdateDecision.UP_TO_DATE
    }

    fun notNewerNote(currentCode: Long, remoteVersion: String?, remoteCode: Long?): String =
        "Versi terpasang (build $currentCode) lebih baru dari rilis ${remoteVersion ?: "?"}" +
            (remoteCode?.let { " (build $it)" } ?: "") + "."
}
