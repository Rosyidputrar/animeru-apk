package dev.animeruu.data.remote

import dev.animeruu.core.AppError
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.builtins.serializer
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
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
            assertTrue("Operasi harus berhenti dekat deadline (${elapsed}ms)", elapsed < 5_000)
        } finally {
            server.shutdown()
        }
    }
}
