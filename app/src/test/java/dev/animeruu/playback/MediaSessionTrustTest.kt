package dev.animeruu.playback

import androidx.media3.session.MediaSession
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaSessionTrustTest {
    private val legacy = MediaSession.ControllerInfo.LEGACY_CONTROLLER_PACKAGE_NAME

    @Test fun ownProcessAllowed() {
        assertTrue(MediaSessionTrust.allows(uid = 10001, trusted = false, packageName = "dev.animeruu.app", ownUid = 10001))
    }

    @Test fun systemControllerAllowed() {
        assertTrue(MediaSessionTrust.allows(uid = 1000, trusted = true, packageName = "com.android.systemui", ownUid = 10001))
    }

    @Test fun legacyControllerAllowed() {
        assertTrue(MediaSessionTrust.allows(uid = -1, trusted = false, packageName = legacy, ownUid = 10001))
    }

    @Test fun thirdPartyRejected() {
        assertFalse(MediaSessionTrust.allows(uid = 9999, trusted = false, packageName = "com.evil.app", ownUid = 10001))
    }

    @Test fun spoofedOwnPackageStillRejected() {
        // packageName bisa dikirim client; uid yang menentukan.
        assertFalse(MediaSessionTrust.allows(uid = 9999, trusted = false, packageName = "dev.animeruu.app", ownUid = 10001))
        assertFalse(MediaSessionTrust.allows(uid = 9999, trusted = false, packageName = "android", ownUid = 10001))
    }

    @Test fun unknownLegacyPackageRejected() {
        assertFalse(MediaSessionTrust.allows(uid = -1, trusted = false, packageName = "com.evil.app", ownUid = 10001))
    }
}
