package dev.animeruu.playback

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionPolicyTest {

    @Test fun allowsOnlyWhenPlayerSurfacePipOrBackgroundAudioIsActive() {
        assertTrue(SessionPolicy.controlsAllowed(screenVisible = true, screenResumed = true, pipActive = false, backgroundAudioActive = false))
        assertTrue(SessionPolicy.controlsAllowed(screenVisible = true, screenResumed = false, pipActive = true, backgroundAudioActive = false))
        assertTrue(SessionPolicy.controlsAllowed(screenVisible = false, screenResumed = false, pipActive = false, backgroundAudioActive = true))
    }

    @Test fun rejectsTransportWhenAppIsBackgroundedWithoutPiPOrBackgroundAudio() {
        // Player masih terkomposisi (screenVisible=true) tetapi activity ON_STOP.
        assertFalse(SessionPolicy.controlsAllowed(screenVisible = true, screenResumed = false, pipActive = false, backgroundAudioActive = false))
        // Player sudah keluar komposisi.
        assertFalse(SessionPolicy.controlsAllowed(screenVisible = false, screenResumed = true, pipActive = false, backgroundAudioActive = false))
    }
}
