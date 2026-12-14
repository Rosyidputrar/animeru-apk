package dev.animeruu.ui.player

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import android.os.Looper
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.test.onRoot
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import androidx.media3.exoplayer.ExoPlayer
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import dev.animeruu.data.repo.IntroMode
import dev.animeruu.data.repo.Settings
import dev.animeruu.domain.Anime
import dev.animeruu.domain.AnimeKind
import dev.animeruu.domain.Episode
import dev.animeruu.domain.StreamInfo
import dev.animeruu.domain.StreamSource
import dev.animeruu.ui.theme.AnimeruuTheme
import io.mockk.every
import io.mockk.mockk
import io.mockk.unmockkAll
import kotlinx.coroutines.flow.flowOf
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Render Compose asli lewat Roborazzi/Robolectric.
 *
 * Ini bukan mockup gambar: seluruh layout PlayerScreen, token tema, modifier, dan
 * komponen Compose yang sama dipakai. PlayerViewModel di-mock karena membuat
 * ExoPlayer + MediaSession + cache unduhan tidak diperlukan untuk screenshot UI.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class PlayerComposeScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @After
    fun tearDown() = unmockkAll()

    @Test
    fun playerPortrait() {
        compose.setContent {
            PreviewHost()
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/player-portrait.png")
    }

    @Test
    @Config(sdk = [35], qualifiers = "w891dp-h411dp-land-xxhdpi")
    fun playerFullscreen() {
        compose.setContent {
            PreviewHost()
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/player-fullscreen.png")
    }

    @Test
    @Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
    fun playerPortrait360() {
        compose.setContent {
            PreviewHost()
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/player-portrait-360.png")
    }

    @Test
    @Config(sdk = [35], qualifiers = "w360dp-h800dp-xxhdpi")
    fun playerPortrait360Font200() {
        compose.setContent {
            val d = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(d.density, 2f)) {
                PreviewHost()
            }
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/player-portrait-360-font200.png")
    }

    @Test
    @Config(sdk = [35], qualifiers = "w891dp-h411dp-land-xxhdpi")
    fun playerFullscreenFont200() {
        compose.setContent {
            val d = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(d.density, 2f)) {
                PreviewHost()
            }
        }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("build/outputs/roborazzi/player-fullscreen-font200.png")
    }

    @Composable
    private fun PreviewHost() {
        val vm = remember { rememberPreviewVm() }
        CompositionLocalProvider(
            LocalPlayerPreviewSettings provides flowOf(
                Settings(autoPip = false, backgroundAudio = false),
            ),
        ) {
            AnimeruuTheme {
                PlayerScreen(vm, onBack = {})
            }
        }
    }

    private fun rememberPreviewVm(): PlayerViewModel {
        val episode = Episode(
            id = "ep-1",
            animeId = "62",
            number = 1.0,
            numberLabel = "1",
            title = "Episode 1",
            views = 126_500,
            releasedAt = "2 Agu 2026",
            thumbUrl = null,
            isNew = false,
        )
        val prev = episode.copy(id = "ep-0", number = 0.0, numberLabel = "0", title = "Episode 0")
        val next = episode.copy(id = "ep-2", number = 2.0, numberLabel = "2", title = "Episode 2")
        val sources = listOf(
            StreamSource("1", "Nanime", "720p", 720, "https://example.invalid/720.mp4", 128.0, true),
            StreamSource("2", "Nanime", "480p", 480, "https://example.invalid/480.mp4", 74.0, true),
            StreamSource("3", "Nanime", "360p", 360, "https://example.invalid/360.mp4", 48.0, true),
        )
        val anime = Anime(
            id = "62",
            title = "Ojisan wa Kawaii Mono ga Osuki.",
            synopsis = null,
            posterUrl = null,
            coverUrl = null,
            kind = AnimeKind.SERIES,
            typeLabel = "TV",
            year = "2026",
            genres = listOf("Comedy"),
            views = 126_500,
        )
        val stream = StreamInfo(episode, next, sources, prev = prev)

        val vm = mockk<PlayerViewModel>(relaxed = true)
        val player = mockk<ExoPlayer>(relaxed = true)
        every { vm.player } returns player
        every { player.applicationLooper } returns Looper.getMainLooper()
        every { player.isPlaying } returns true
        every { player.playbackState } returns Player.STATE_READY
        every { player.currentPosition } returns 32_000L
        every { player.duration } returns 1_440_000L
        every { player.bufferedPosition } returns 120_000L
        every { player.currentMediaItem } returns null
        every { player.availableCommands } returns Player.Commands.Builder().build()
        every { player.currentTracks } returns Tracks.EMPTY

        every { vm.anime } returns anime
        every { vm.stream } returns stream
        every { vm.chain } returns sources
        every { vm.current } returns sources.first()
        every { vm.phase } returns PlayerPhase.Playing
        every { vm.speed } returns 1f
        every { vm.boosting } returns false
        every { vm.autoplay } returns true
        every { vm.offline } returns false
        every { vm.introMode } returns IntroMode.BUTTON
        every { vm.intro } returns null
        every { vm.introSkipped } returns false
        every { vm.introPrompt } returns null
        every { vm.toast } returns null
        every { vm.episodeQuery } returns ""
        every { vm.episodeResults } returns emptyList()
        every { vm.episodeSearching } returns false
        every { vm.episodeSearchHasMore } returns false
        return vm
    }
}
