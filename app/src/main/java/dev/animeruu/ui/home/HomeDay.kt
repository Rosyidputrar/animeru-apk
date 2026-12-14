package dev.animeruu.ui.home

import dev.animeruu.core.Day

/**
 * Status tampilan rail yang bergantung pada hari. `feedDay` adalah hari yang benar-benar
 * dimuat di feed; selama tidak sama dengan hari ini, daftar lama TIDAK boleh tampil dengan
 * label hari baru. State ini murni agar bisa diuji JVM.
 */
internal data class HomeDayView(
    val railsVisible: Boolean,
    val needsReload: Boolean,
    val errorVisible: Boolean,
)

internal fun homeDayView(today: Day, feedDay: Day?, loadFailed: Boolean): HomeDayView =
    HomeDayView(
        railsVisible = feedDay == today,
        needsReload = feedDay != today,
        errorVisible = feedDay != today && loadFailed,
    )
