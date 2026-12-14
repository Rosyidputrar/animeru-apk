package dev.animeruu.domain

/**
 * Satu sumber kebenaran untuk arti "sudah selesai ditonton". Sebelumnya ambang berbeda
 * di repository (0,92), daftar episode (0,90), dan resume (0,95) — akibatnya seri yang
 * sudah tamat tetap muncul di "Lanjutkan Menonton" lalu diputar ulang dari 0.
 */
object Playback {
    /** Posisi dianggap selesai saat mencapai 95% durasi. */
    const val COMPLETE_FRACTION = 0.95

    /** Jangan tawarkan resume bila posisi ≤ 10 detik (terlalu dekat awal). */
    const val RESUME_MIN_MS = 10_000L

    fun isComplete(positionMs: Long, durationMs: Long): Boolean =
        durationMs > 0 && positionMs >= durationMs * COMPLETE_FRACTION

    /** Item tetap di rail "Lanjutkan Menonton" hanya bila belum selesai. */
    fun shouldContinueWatching(positionMs: Long, durationMs: Long): Boolean =
        durationMs <= 0 || !isComplete(positionMs, durationMs)

    /**
     * Posisi awal saat episode dibuka. Episode yang sudah selesai dikembalikan ke 0
     * (pemutaran ulang eksplisit), bukan ke 95% yang membuat video langsung berakhir.
     */
    fun resumeFrom(positionMs: Long, durationMs: Long): Long =
        if (positionMs > RESUME_MIN_MS && !isComplete(positionMs, durationMs)) positionMs else 0L

    /** Episode bernomor terkecil yang lebih besar dari [current] — murni & bisa diuji JVM. */
    fun nextEpisodeAfter(episodes: List<Episode>?, current: Double?): Episode? {
        val n = current ?: return null
        return episodes
            ?.filter { (it.number ?: Double.MIN_VALUE) > n }
            ?.minByOrNull { it.number ?: Double.MAX_VALUE }
    }
}
