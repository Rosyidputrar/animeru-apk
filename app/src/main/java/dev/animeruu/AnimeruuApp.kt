package dev.animeruu

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.exoplayer.offline.DefaultDownloadIndex
import androidx.work.Configuration
import androidx.work.WorkManager
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import dev.animeruu.data.local.AppDatabase
import dev.animeruu.data.remote.ApiClient
import dev.animeruu.data.repo.AnimeRepository
import dev.animeruu.data.repo.LibraryRepository
import dev.animeruu.data.repo.PosterRepository
import dev.animeruu.data.repo.SettingsRepository
import dev.animeruu.download.DownloadRepository
import dev.animeruu.download.SchedulerJobIds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import okhttp3.Cache
import okhttp3.OkHttpClient
import java.io.File
import java.util.concurrent.TimeUnit

class AnimeruuApp : Application(), ImageLoaderFactory, Configuration.Provider {
    lateinit var container: AppContainer
        private set

    /**
     * JobScheduler memakai namespace id per-UID. WorkManager 2.10 mewajibkan
     * `max - min >= 1000`; `0..1000` valid (1000 id). Id job unduhan
     * ([SchedulerJobIds.DOWNLOAD_JOB_ID] = 1001) berada di luar range.
     */
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setJobSchedulerJobIdRange(SchedulerJobIds.WORK_MIN, SchedulerJobIds.WORK_MAX)
            .build()

    override fun onCreate() {
        super.onCreate()
        // WorkManagerInitializer dihapus dari manifest; inisialisasi sekali di sini dengan
        // range job id yang valid. Guard mencegah double-init bila initializer lain hadir.
        if (!WorkManager.isInitialized()) {
            WorkManager.initialize(this, workManagerConfiguration)
        }
        container = AppContainer(this)
        container.start()
    }

    override fun newImageLoader(): ImageLoader = container.imageLoader
}

/** DI manual: satu tempat merakit dependensi; tidak perlu framework untuk graf sekecil ini. */
class AppContainer(private val app: Application) {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val userAgent = "Animeruu/${BuildConfig.VERSION_NAME} (Android)"

    /** Klien dasar: dibagi antara API, gambar, dan video (pool koneksi & HTTP/2 bersama). */
    private val baseHttp: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .addInterceptor { chain ->
            chain.proceed(chain.request().newBuilder().header("User-Agent", userAgent).build())
        }
        .build()

    /**
     * Klien API: cache HTTP di disk. API tidak mengirim Cache-Control yang berguna, jadi
     * respons sukses ditandai segar 60 dtk (stream 5 menit) — cukup untuk menahan
     * permintaan ganda, dan entri tetap ada untuk mode offline (stale-if-error di ApiClient).
     */
    val apiHttp: OkHttpClient = baseHttp.newBuilder()
        .cache(Cache(File(app.cacheDir, "http-api"), 30L * 1024 * 1024))
        .callTimeout(30, TimeUnit.SECONDS)
        .addNetworkInterceptor { chain ->
            val req = chain.request()
            val resp = chain.proceed(req)
            if (!resp.isSuccessful) return@addNetworkInterceptor resp
            val maxAge = when {
                req.url.encodedPath.startsWith("/episode/") -> 300
                else -> 60
            }
            resp.newBuilder().removeHeader("Pragma").header("Cache-Control", "public, max-age=$maxAge").build()
        }
        .build()

    val api = ApiClient(apiHttp)
    val db = AppDatabase.create(app)
    val anime = AnimeRepository(api)
    val posters = PosterRepository(db.posters())
    val library = LibraryRepository(db)
    val settings = SettingsRepository(app)

    val mediaHttp: OkHttpClient = baseHttp.newBuilder()
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    val mediaDataSource = OkHttpDataSource.Factory(mediaHttp)
    /** Setelan Wi‑Fi terakhir yang diketahui; dipakai saat DownloadManager dibuat belakangan. */
    @Volatile private var wifiOnlyDownloads = true
    @android.annotation.SuppressLint("UnsafeOptInUsageError")
    private fun createDownloadDbProvider(): StandaloneDatabaseProvider = StandaloneDatabaseProvider(app)
    private val downloadDbProvider by lazy { createDownloadDbProvider() }
    private val downloadsLazy = lazy {
        DownloadRepository(app, db.downloads(), mediaDataSource, downloadDbProvider)
            .also { it.setWifiOnly(wifiOnlyDownloads) }
    }
    /** DownloadManager diinisialisasi hanya saat benar-benar dibutuhkan. */
    val downloads: DownloadRepository get() = downloadsLazy.value
    private fun downloadsIfReady(): DownloadRepository? = if (downloadsLazy.isInitialized()) downloadsLazy.value else null

    /**
     * Cek antrean langsung dari DownloadIndex Media3 tanpa membangun DownloadManager/SimpleCache.
     * Pengguna yang hanya punya unduhan COMPLETED tidak perlu menginisialisasi subsistem unduhan.
     */
    @android.annotation.SuppressLint("UnsafeOptInUsageError")
    private fun hasUnfinishedInDownloadIndex(): Boolean = runCatching {
        DefaultDownloadIndex(downloadDbProvider).getDownloads().use { c ->
            while (c.moveToNext()) {
                if (dev.animeruu.download.isUnfinishedDownload(c.download.state, c.download.stopReason)) return@use true
            }
            false
        }
    }.getOrDefault(false)
    val updates by lazy { dev.animeruu.update.UpdateManager(app, baseHttp, appScope) }
    val episodeWatch by lazy { dev.animeruu.feature.EpisodeWatch(app) }
    val introStore by lazy { dev.animeruu.feature.IntroStore(app) }

    /** Tautan dalam dari notifikasi episode baru → id anime yang harus dibuka. */
    val openAnimeRequest = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)

    val imageLoader: ImageLoader by lazy {
        ImageLoader.Builder(app)
            .okHttpClient(baseHttp.newBuilder().callTimeout(20, TimeUnit.SECONDS).build())
            .memoryCache { MemoryCache.Builder(app).maxSizePercent(0.25).build() }
            .diskCache { DiskCache.Builder().directory(File(app.cacheDir, "images")).maxSizeBytes(300L * 1024 * 1024).build() }
            // Header cache CDN tidak bisa diandalkan → simpan agresif tanpa peduli header.
            .respectCacheHeaders(false)
            .crossfade(220)
            .build()
    }

    fun start() {
        updates.restore()
        appScope.launch {
            val s = settings.settings.first()
            if (s.autoCheckUpdates && updates.shouldAutoCheck()) updates.check(manual = false)
        }
        appScope.launch {
            settings.settings.map { it.newEpisodeAlerts }.distinctUntilChanged().collect {
                dev.animeruu.feature.NewEpisodeWorker.schedule(app, it)
            }
        }
        appScope.launch {
            settings.settings.map { it.wifiOnlyDownloads }.distinctUntilChanged().collect { wifi ->
                wifiOnlyDownloads = wifi
                // Jangan inisialisasi DownloadManager hanya karena setelan berubah.
                downloadsIfReady()?.setWifiOnly(wifi)
            }
        }
        // Unduhan yang mengantre sebelum proses mati/reboot tidak boleh "Menunggu…" selamanya.
        // Urutan wajib: baca setelan → setWifiOnly → cek antrean belum selesai → resume.
        // Tanpa urutan ini, resume() bisa memakai Requirements.NETWORK (seluler) beberapa saat.
        appScope.launch {
            val s = runCatching { settings.settings.first() }.getOrNull() ?: return@launch
            wifiOnlyDownloads = s.wifiOnlyDownloads
            val hasRows = runCatching { db.downloads().count() }.getOrDefault(0) > 0
            if (!hasRows) return@launch
            // Cek index dulu (tanpa SimpleCache/DownloadManager). Completed-only tidak init.
            if (!runCatching { hasUnfinishedInDownloadIndex() }.getOrDefault(false)) return@launch
            // Konstruksi DownloadRepository bisa gagal (cache/DB terkunci) — jangan crash start.
            val repo = runCatching { downloads }.getOrNull() ?: return@launch
            runCatching {
                repo.setWifiOnly(s.wifiOnlyDownloads)
                if (repo.hasUnfinished()) repo.resume()
            }
        }
    }

    fun isUnmetered(): Boolean {
        val cm = app.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }
}

val Context.container: AppContainer get() = (applicationContext as AnimeruuApp).container
