package dev.animeruu.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.animeruu.AppContainer
import dev.animeruu.core.Day
import dev.animeruu.core.Load
import dev.animeruu.data.local.HistoryEntity
import dev.animeruu.domain.HomeFeed
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(private val c: AppContainer) : ViewModel() {
    private val _feed = MutableStateFlow<Load<HomeFeed>>(Load.Loading)
    val feed: StateFlow<Load<HomeFeed>> = _feed.asStateFlow()

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    /** Hari yang benar-benar dimuat di [_feed]; dipakai untuk menyembunyikan rail hari lama. */
    var feedDay by mutableStateOf<Day?>(null)
        private set
    /** true bila reload untuk hari baru gagal; UI menampilkan status jujur + tombol coba lagi. */
    var dayLoadFailed by mutableStateOf(false)
        private set

    val continueWatching: StateFlow<List<HistoryEntity>> =
        c.library.continueWatching.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favorites = c.library.favorites.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var job: Job? = null

    init { load() }

    fun load(pull: Boolean = false) {
        job?.cancel()
        val targetDay = Day.today()
        job = viewModelScope.launch {
            dayLoadFailed = false
            if (pull) _refreshing.value = true
            else if (_feed.value !is Load.Ready) _feed.value = Load.Loading
            try {
                val (feed, stale) = c.anime.home(targetDay)
                // Sukses: label hari dan daftar menjadi sinkron, walau HomeFeed equal.
                feedDay = targetDay
                dayLoadFailed = false
                _feed.value = Load.Ready(feed, stale)
            } catch (t: Throwable) {
                if (t is kotlinx.coroutines.CancellationException) throw t
                // Saat pull-to-refresh gagal, pertahankan data lama; tandai basi.
                val cur = _feed.value
                _feed.value = if (cur is Load.Ready) cur.copy(stale = true) else Load.Failed(t)
                // Hari baru yang gagal dimuat tidak boleh menampilkan daftar hari lama.
                if (feedDay != targetDay) dayLoadFailed = true
            } finally {
                _refreshing.value = false
            }
        }
    }

    fun toggleFavorite(anime: dev.animeruu.domain.Anime, fav: Boolean) {
        viewModelScope.launch { c.library.setFavorite(anime, fav) }
    }
}
