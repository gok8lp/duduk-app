package com.flugel.duduk

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okhttp3.Request
import org.jsoup.Jsoup
import org.junit.Assert.assertEquals
import org.junit.Test

/** Araç zinciri duman testi: test bağımlılıkları ve derleyici eklentileri gerçekten çalışıyor mu? */
class ToolchainSmokeTest {

    @Serializable
    private data class Ornek(val ad: String, val sayi: Int)

    @Test
    fun `serialization eklentisi JSON gidis-donus yapar`() {
        val kaynak = Ornek(ad = "Düdük", sayi = 3)
        val json = Json.encodeToString(Ornek.serializer(), kaynak)
        assertEquals(kaynak, Json.decodeFromString(Ornek.serializer(), json))
    }

    @Test
    @OptIn(ExperimentalCoroutinesApi::class)
    fun `coroutines-test sanal zamanla calisir`() = runTest {
        delay(60_000)
        assertEquals(60_000, testScheduler.currentTime)
    }

    @Test
    fun `okhttp MockWebServer yanitini okur ve jsoup ayristirir`() {
        MockWebServer().use { server ->
            server.enqueue(MockResponse.Builder().body("<html><body><h1>Maç</h1></body></html>").build())
            server.start()
            val request = Request.Builder().url(server.url("/")).build()
            val govde = OkHttpClient().newCall(request).execute().use { it.body.string() }
            assertEquals("Maç", Jsoup.parse(govde).selectFirst("h1")?.text())
        }
    }
}
