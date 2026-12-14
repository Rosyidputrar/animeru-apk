package dev.animeruu.download

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadIndexGraceTest {

    @Test fun newRequestWithoutIndexIsPendingNotMissing() {
        assertTrue(downloadPendingIndex(inIndex = false, createdAt = 10_000, now = 10_500))
        assertTrue(downloadPendingIndex(inIndex = false, createdAt = 10_000, now = 13_000))
    }

    @Test fun oldOrphanIsMissingAndIndexedIsNeverPending() {
        assertFalse(downloadPendingIndex(inIndex = false, createdAt = 10_000, now = 14_000))
        assertFalse(downloadPendingIndex(inIndex = true, createdAt = 10_000, now = 10_500))
    }

    @Test fun stoppedDownloadCountsOnlyWithoutExplicitStopReason() {
        assertTrue(isUnfinishedDownload(androidx.media3.exoplayer.offline.Download.STATE_STOPPED, androidx.media3.exoplayer.offline.Download.STOP_REASON_NONE))
        assertFalse(isUnfinishedDownload(androidx.media3.exoplayer.offline.Download.STATE_STOPPED, 1))
        assertTrue(isUnfinishedDownload(androidx.media3.exoplayer.offline.Download.STATE_QUEUED, 0))
        assertFalse(isUnfinishedDownload(androidx.media3.exoplayer.offline.Download.STATE_COMPLETED, 0))
    }
}
