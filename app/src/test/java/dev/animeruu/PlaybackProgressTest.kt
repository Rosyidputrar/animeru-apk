package dev.animeruu

import dev.animeruu.domain.Playback
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackProgressTest {

    @Test fun completeOnlyAtOrAbove95Percent() {
        assertFalse(Playback.isComplete(94_999, 100_000))
        assertTrue(Playback.isComplete(95_000, 100_000))
        assertTrue(Playback.isComplete(100_000, 100_000))
        // Durasi belum diketahui → jangan anggap selesai.
        assertFalse(Playback.isComplete(500_000, 0))
    }

    @Test fun continueWatchingDropsFinishedSeriesAndMovies() {
        // Seri yang sudah tamat (100%) tidak boleh muncul lagi.
        assertFalse(Playback.shouldContinueWatching(100_000, 100_000))
        assertFalse(Playback.shouldContinueWatching(96_000, 100_000))
        // Seri di tengah jalan tetap muncul.
        assertTrue(Playback.shouldContinueWatching(50_000, 100_000))
        // Film tamat juga hilang.
        assertFalse(Playback.shouldContinueWatching(120_000, 120_000))
        // Durasi tidak diketahui → tetap tampil supaya bisa di-resume.
        assertTrue(Playback.shouldContinueWatching(42_000, 0))
    }

    @Test fun resumeNeverReplaysFinishedEpisodeFromNinetyFivePercent() {
        assertEquals(42_000, Playback.resumeFrom(42_000, 100_000))
        assertEquals(0, Playback.resumeFrom(96_000, 100_000))
        assertEquals(0, Playback.resumeFrom(2_000, 100_000))
        // Batas resume 10 dtk (baseline): tepat di ambang belum di-resume.
        assertEquals(0, Playback.resumeFrom(10_000, 100_000))
        assertEquals(10_001L, Playback.resumeFrom(10_001, 100_000))
        // Durasi belum diketahui → percaya posisi yang tersimpan.
        assertEquals(42_000, Playback.resumeFrom(42_000, 0))
    }

    @Test fun picksNextEpisodeBySmallestHigherNumber() {
        fun ep(n: Double?) = dev.animeruu.domain.Episode(
            id = "ep-${n ?: "x"}", animeId = "a", number = n, numberLabel = n?.toString() ?: "?",
            title = "ep", views = null, releasedAt = null, thumbUrl = null, isNew = false,
        )
        val eps = listOf(ep(1.0), ep(2.0), ep(3.5), ep(4.0))
        assertEquals("ep-2.0", Playback.nextEpisodeAfter(eps, 1.0)?.id)
        assertEquals("ep-3.5", Playback.nextEpisodeAfter(eps, 2.0)?.id)
        assertEquals("ep-4.0", Playback.nextEpisodeAfter(eps, 3.5)?.id)
        assertEquals(null, Playback.nextEpisodeAfter(eps, 4.0))
        assertEquals(null, Playback.nextEpisodeAfter(null, 1.0))
        assertEquals(null, Playback.nextEpisodeAfter(eps, null))
    }
}
