package dev.animeruu.data.repo

import dev.animeruu.data.local.AppDatabase
import dev.animeruu.data.local.EpisodeProgressEntity
import dev.animeruu.data.local.FavoriteEntity
import dev.animeruu.data.local.HistoryEntity
import dev.animeruu.domain.Anime
import dev.animeruu.domain.AnimeKind
import dev.animeruu.domain.Episode
import dev.animeruu.domain.Playback
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Favorit, riwayat, dan posisi resume — sepenuhnya lokal perangkat. */
class LibraryRepository(private val db: AppDatabase) {

    val favorites: Flow<List<FavoriteEntity>> = db.favorites().observeAll()
    val history: Flow<List<HistoryEntity>> = db.history().observeAll()

    /** "Lanjutkan menonton": hanya yang belum selesai (satu ambang, lihat [Playback]). */
    val continueWatching: Flow<List<HistoryEntity>> = history.map { list ->
        list.filter { Playback.shouldContinueWatching(it.positionMs, it.durationMs) }.take(15)
    }

    fun isFavorite(id: String): Flow<Boolean> = db.favorites().observeIsFavorite(id)

    suspend fun setFavorite(anime: Anime, fav: Boolean) {
        if (fav) db.favorites().upsert(
            FavoriteEntity(
                animeId = anime.id, title = anime.title, posterUrl = anime.posterUrl, coverUrl = anime.coverUrl,
                kind = anime.kind.name, genres = anime.genres.joinToString(","), year = anime.year,
                addedAt = System.currentTimeMillis(),
            )
        ) else db.favorites().delete(anime.id)
    }

    fun historyFor(animeId: String): Flow<HistoryEntity?> = db.history().observe(animeId)

    fun progressFor(animeId: String): Flow<Map<String, EpisodeProgressEntity>> =
        db.history().observeProgressFor(animeId).map { l -> l.associateBy { it.episodeId } }

    suspend fun progress(episodeId: String) = db.history().progress(episodeId)

    suspend fun record(anime: Anime, episode: Episode, positionMs: Long, durationMs: Long) {
        val thumb = episode.thumbUrl
            ?: db.history().get(anime.id)?.takeIf { it.episodeId == episode.id }?.episodeThumb
        writeHistory(
            animeId = anime.id, episode = episode, positionMs = positionMs, durationMs = durationMs,
            animeTitle = anime.title, posterUrl = anime.posterUrl, coverUrl = anime.coverUrl,
            isMovie = anime.kind == AnimeKind.MOVIE, episodeThumb = thumb,
        )
    }

    /**
     * Progres tanpa objek [Anime] (cold start offline: detail belum ter-cache).
     * Judul/poster dipertahankan dari riwayat atau metadata unduhan yang sudah ada;
     * progres per episode tetap tersimpan lewat [episodeId].
     */
    suspend fun recordProgress(animeId: String, episode: Episode, positionMs: Long, durationMs: Long) {
        val existing = db.history().get(animeId)
        val download = db.downloads().get(episode.id)
        writeHistory(
            animeId = animeId, episode = episode, positionMs = positionMs, durationMs = durationMs,
            animeTitle = existing?.animeTitle ?: download?.animeTitle ?: episode.title,
            posterUrl = existing?.posterUrl ?: download?.posterUrl,
            coverUrl = existing?.coverUrl,
            isMovie = existing?.isMovie ?: download?.isMovie ?: false,
            // Thumb lama hanya dipakai bila masih episode yang sama (bukan episode sebelumnya).
            episodeThumb = episode.thumbUrl ?: download?.posterUrl
                ?: existing?.takeIf { it.episodeId == episode.id }?.episodeThumb,
        )
    }

    private suspend fun writeHistory(
        animeId: String,
        episode: Episode,
        positionMs: Long,
        durationMs: Long,
        animeTitle: String,
        posterUrl: String?,
        coverUrl: String?,
        isMovie: Boolean,
        episodeThumb: String? = null,
    ) {
        val now = System.currentTimeMillis()
        db.history().upsertProgress(EpisodeProgressEntity(episode.id, animeId, positionMs, durationMs, now))
        db.history().upsert(
            HistoryEntity(
                animeId = animeId, animeTitle = animeTitle, posterUrl = posterUrl, coverUrl = coverUrl,
                episodeId = episode.id, episodeLabel = episode.numberLabel, episodeTitle = episode.title,
                episodeThumb = episodeThumb, positionMs = positionMs, durationMs = durationMs,
                updatedAt = now, isMovie = isMovie,
            )
        )
    }

    suspend fun removeHistory(animeId: String) = db.history().delete(animeId)

    /** "Urungkan" setelah menghapus satu baris riwayat (posisi episode tidak ikut terhapus). */
    suspend fun restoreHistory(h: HistoryEntity) = db.history().upsert(h)

    suspend fun clearHistory() {
        db.history().clear()
        db.history().clearProgress()
    }
}
