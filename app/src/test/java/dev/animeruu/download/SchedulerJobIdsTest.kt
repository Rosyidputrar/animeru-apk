package dev.animeruu.download

import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test

class SchedulerJobIdsTest {

    @Test fun workManagerRangeIsValid() {
        // WorkManager 2.10: max - min harus >= 1000, selain itu initialize() melempar.
        assertTrue(SchedulerJobIds.WORK_MIN >= 0)
        assertTrue(SchedulerJobIds.WORK_MAX - SchedulerJobIds.WORK_MIN >= 1000)
    }

    @Test fun downloadJobIdIsOutsideWorkManagerRange() {
        val workRange = SchedulerJobIds.WORK_MIN..SchedulerJobIds.WORK_MAX
        assertFalse(SchedulerJobIds.DOWNLOAD_JOB_ID in workRange)
        assertTrue(SchedulerJobIds.DOWNLOAD_JOB_ID > SchedulerJobIds.WORK_MAX)
    }
}
