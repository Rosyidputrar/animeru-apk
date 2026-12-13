package dev.animeruu.ui.home

import dev.animeruu.core.Day
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeDayViewTest {

    @Test fun railsVisibleOnlyWhenFeedMatchesToday() {
        val view = homeDayView(Day.SENIN, Day.SENIN, loadFailed = false)
        assertTrue(view.railsVisible)
        assertFalse(view.needsReload)
        assertFalse(view.errorVisible)
    }

    @Test fun staleFeedIsHiddenAndReloadRequested() {
        val view = homeDayView(Day.SELASA, Day.SENIN, loadFailed = false)
        assertFalse(view.railsVisible)
        assertTrue(view.needsReload)
        assertFalse(view.errorVisible)
    }

    @Test fun failedReloadShowsErrorButDoesNotRestoreOldRail() {
        val view = homeDayView(Day.SELASA, Day.SENIN, loadFailed = true)
        assertFalse(view.railsVisible)
        assertTrue(view.needsReload)
        assertTrue(view.errorVisible)
    }

    @Test fun nullFeedDayRequestsInitialLoad() {
        val view = homeDayView(Day.RABU, null, loadFailed = false)
        assertFalse(view.railsVisible)
        assertTrue(view.needsReload)
    }
}
