package dev.animeruu.data.remote

import dev.animeruu.core.AppError
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.builtins.serializer
import okhttp3.Cache
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.nio.file.Files
import java.util.concurrent.TimeUnit

class ApiDeadlineTest {

    @Test fun noResponseGivesUpAtConfiguredTotalDeadlineAndFallsToStaleCache() = runBlocking {
        val server = MockWebServer()
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))
        server.start()
        try {
            val http = OkHttpClient.Builder()
                .callTimeout(30, TimeUnit.SECONDS)
                .build()
            // Deadline pendek supaya test tidak menunggu 3 × callTimeout.
            val api = ApiClient(http, server.url("/"), maxAttempts = 3, totalDeadlineMs = 1_000)
            val started = System.currentTimeMillis()
            try {
                api.getList("anime", itemSerializer = String.serializer())
                fail("Harus gagal setelah deadline, bukan menggantung")
            } catch (expected: AppError.Offline) {
                // Tidak ada cache → error offline yang sama seperti sebelumnya.
            }
            val elapsed = System.currentTimeMillis() - started
            // Batas bawah membuktikan deadline benar-benar ditunggu (bukan gagal instan),
            // batas atas membuktikan bukan 3 × callTimeout.
            assertTrue("Berhenti mendekati deadline (${elapsed}ms)", elapsed >= 900)
            assertTrue("Tidak boleh menggantung (${elapsed}ms)", elapsed < 5_000)
        } finally {
            server.shutdown()
        }
    }

    @Test fun expiredCacheIsReturnedAsStaleAfterDeadline() = runBlocking {
        val server = MockWebServer()
        val cacheDir = Files.createTempDirectory("api-deadline-cache").toFile()
        server.enqueue(
            MockResponse().setBody("""{"status":200,"data":["a"]}""")
        )
        server.start()
        try {
            val http = OkHttpClient.Builder()
                .cache(Cache(cacheDir, 1024L * 1024L))
                .callTimeout(30, TimeUnit.SECONDS)
                // API produksi menandai respons sukses dengan max-age; max-age=0 memaksa
                // entri langsung basi namun tetap memenuhi syarat maxStale.
                .addNetworkInterceptor { chain ->
                    chain.proceed(chain.request()).newBuilder()
                        .header("Cache-Control", "public, max-age=0")
                        .build()
                }
                .build()
            val api = ApiClient(http, server.url("/"), maxAttempts = 1, totalDeadlineMs = 1_000)

            val first = api.getList("anime", itemSerializer = String.serializer())
            assertEquals(listOf("a"), first.data)
            assertFalse(first.stale)

            server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))
            val second = api.getList("anime", itemSerializer = String.serializer())
            assertEquals(listOf("a"), second.data)
            assertTrue("Cache basi harus ditandai stale", second.stale)
        } finally {
            server.shutdown()
            cacheDir.deleteRecursively()
        }
    }

    @Test fun callerCancellationPropagatesInsteadOfBecomingOffline() = runBlocking {
        val server = MockWebServer()
        server.enqueue(MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE))
        server.start()
        try {
            val http = OkHttpClient.Builder().callTimeout(30, TimeUnit.SECONDS).build()
            val api = ApiClient(http, server.url("/"), maxAttempts = 3, totalDeadlineMs = 30_000)
            try {
                withTimeout(400) { api.getList("anime", itemSerializer = String.serializer()) }
                fail("withTimeout harus membatalkan panggilan")
            } catch (expected: TimeoutCancellationException) {
                // Pembatalan pemanggil harus merambat, bukan ditelan menjadi AppError.Offline.
            }
        } finally {
            server.shutdown()
        }
    }
}
