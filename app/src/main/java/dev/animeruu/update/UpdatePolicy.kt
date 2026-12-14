package dev.animeruu.update

/** Keputusan tunggal untuk penawaran pembaruan. */
enum class UpdateDecision {
    /** Tampilkan/unduh rilis. */
    OFFER,
    /** Versi terpasang sama atau lebih baru. */
    UP_TO_DATE,
    /** Rilis punya versionCode yang tidak lebih baru dari yang terpasang. */
    NOT_NEWER,
    /** versionCode lebih tinggi tetapi versionName (semver) lebih rendah; jangan ditawarkan. */
    DOWNGRADE,
}

/**
 * Kebijakan versi untuk updater. Dibuat murni (tanpa Android) agar build CI/ rilis normal
 * tidak memakai dua aturan berbeda: `check()` (semver) dan `verify()` (versionCode).
 */
object UpdatePolicy {
    const val CI_NOTE = "Build CI — pembaruan dalam aplikasi dinonaktifkan. Pasang rilis dari GitHub secara manual."

    fun isCiBuild(version: String): Boolean =
        version.contains("-ci.", ignoreCase = true) || Version.parse(version)?.pre != null

    /**
     * Prioritas:
     * 1. Build CI → selalu [UpdateDecision.UP_TO_DATE] (auto maupun manual).
     * 2. Remote punya versionCode dan <= installed → [UpdateDecision.NOT_NEWER].
     * 3. Remote punya versionCode > installed tetapi semver lebih rendah → [UpdateDecision.DOWNGRADE].
     * 4. Remote punya versionCode > installed dan semver tidak lebih rendah → [UpdateDecision.OFFER].
     * 5. Tanpa code: semver remote > current → [UpdateDecision.OFFER], selain itu UP_TO_DATE.
     *
     * Code yang lebih tinggi tanpa semver yang lebih tinggi tidak pernah ditawarkan sebagai
     * pembaruan biasa; UI harus menjelaskannya sebagai downgrade atau tidak sama sekali.
     */
    fun decide(
        currentVersion: String,
        currentCode: Long,
        remoteVersion: String?,
        remoteCode: Long?,
        manual: Boolean,
    ): UpdateDecision {
        // Build CI tidak memakai updater dalam aplikasi, termasuk saat pemeriksaan manual.
        if (isCiBuild(currentVersion)) return UpdateDecision.UP_TO_DATE

        val current = Version.parse(currentVersion)
        val remote = Version.parse(remoteVersion)
        if (remoteCode != null) {
            if (remoteCode <= currentCode) return UpdateDecision.NOT_NEWER
            // code lebih tinggi: hanya OFFER bila semver juga lebih tinggi (atau tidak terbaca).
            if (current != null && remote != null && remote < current) return UpdateDecision.DOWNGRADE
            return UpdateDecision.OFFER
        }
        if (remote == null) return UpdateDecision.UP_TO_DATE
        return if (current == null || remote > current) UpdateDecision.OFFER else UpdateDecision.UP_TO_DATE
    }

    fun notNewerNote(currentCode: Long, remoteVersion: String?, remoteCode: Long?): String =
        "Versi terpasang (build $currentCode) lebih baru dari rilis ${remoteVersion ?: "?"}" +
            (remoteCode?.let { " (build $it)" } ?: "") + "."

    /** Keputusan saat APK sudah dibaca (versionName + versionCode diketahui). */
    fun verifyDecision(currentVersion: String, currentCode: Long, remoteVersion: String?, remoteCode: Long?): UpdateDecision =
        decide(currentVersion, currentCode, remoteVersion, remoteCode, manual = true)

    fun downgradeNote(currentVersion: String, remoteVersion: String?, remoteCode: Long?): String =
        "Rilis ${remoteVersion ?: "?"}${remoteCode?.let { " (build $it)" } ?: ""} lebih lama dari versi " +
            "terpasang $currentVersion; tidak ditawarkan."
}
