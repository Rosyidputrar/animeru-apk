package dev.animeruu.download

/**
 * Pembagian namespace JobScheduler antara WorkManager dan unduhan Media3.
 *
 * WorkManager mensyaratkan `max - min >= 1000`; range `0..1000` (1000 id) valid.
 * [DOWNLOAD_JOB_ID] harus **di luar** range tersebut supaya job unduhan dan job
 * WorkManager tidak saling mengganti (JobScheduler memakai id per-UID).
 */
object SchedulerJobIds {
    const val WORK_MIN = 0
    const val WORK_MAX = 1000
    const val DOWNLOAD_JOB_ID = 1001
}
