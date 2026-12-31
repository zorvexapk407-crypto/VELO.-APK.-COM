package com.example

import com.example.data.BackendMode
import com.example.data.BackendStatus
import com.example.data.DEFAULT_LOCAL_API_URL
import com.example.data.VeloApiClient
import com.example.data.VeloBackendConfig
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class VeloApiClientTest {

    @Test
    fun configDefaultsToCloudWhenEnvUnset() {
        val cfg = VeloBackendConfig(context = null, buildMode = "", buildBaseUrl = "")
        assertEquals(BackendMode.CLOUD, cfg.current.mode)
        assertNull(cfg.resolveBaseUrl())
        assertFalse(cfg.isLocalEnabled())
    }

    @Test
    fun configDefaultsToLocalhost4000WhenBackendModeLocal() {
        val cfg = VeloBackendConfig(context = null, buildMode = "local", buildBaseUrl = "")
        assertEquals(BackendMode.LOCAL, cfg.current.mode)
        assertEquals(DEFAULT_LOCAL_API_URL, cfg.resolveBaseUrl())
        assertTrue(cfg.isLocalEnabled())
    }

    @Test
    fun configUsesNormalizedCustomApiBaseUrl() {
        val cfg = VeloBackendConfig(context = null, buildMode = "local", buildBaseUrl = "https://api.myvelo.dev///")
        assertEquals(BackendMode.LOCAL, cfg.current.mode)
        assertEquals("https://api.myvelo.dev", cfg.resolveBaseUrl())
    }

    @Test
    fun configNormalizesBareHostWithHttpScheme() {
        assertEquals("http://10.0.2.2:4000", VeloBackendConfig.normalizeBaseUrl("10.0.2.2:4000/"))
    }

    @Test
    fun parsesFeedCommentsAndSettingsJson() {
        val feedJson = """
            {"posts":[{"id":"p1","author_id":"u1","author_username":"zain","post_type":"spark","caption":"Night ride","media_url":"https://cdn/1.mp4","likes_count":12,"comments_count":3}]}
        """.trimIndent()
        val posts = VeloApiClient.parsePostsResponse(feedJson)
        assertEquals(1, posts.size)
        assertEquals("p1", posts[0].id)
        assertEquals("spark", posts[0].postType)
        assertEquals(12L, posts[0].likesCount)

        val commentsJson = """
            {"comments":[{"id":"c1","author_id":"u2","author_username":"maya","text":"Fire!","fireCount":2}]}
        """.trimIndent()
        val comments = VeloApiClient.parseCommentsResponse("p1", commentsJson)
        assertEquals(1, comments.size)
        assertEquals("p1", comments[0].postId)
        assertEquals("Fire!", comments[0].text)

        val settingsJson = """
            {"settings":{"userId":"u1","data_saver":true,"hd_upload":false,"who_can_dm":"friends","themeMode":"dark","languageCode":"ur"}}
        """.trimIndent()
        val settings = VeloApiClient.parseSettingsResponse("u1", settingsJson)
        assertEquals(true, settings?.dataSaver)
        assertEquals(false, settings?.hdUpload)
        assertEquals("friends", settings?.whoCanDm)
        assertEquals("dark", settings?.themeMode)
        assertEquals("ur", settings?.languageCode)
    }

    @Test
    fun unreachableLocalBackendTransitionsToFallbackStatus() = runTest {
        val cfg = VeloBackendConfig(context = null, buildMode = "local", buildBaseUrl = "http://127.0.0.1:1")
        val client = VeloApiClient(config = cfg)
        val res = client.fetchFeed()
        assertTrue(res.isFailure)
        assertTrue(client.status.value is BackendStatus.FallbackActive)
    }

    @Test
    fun healthCheckAndSettingsPutU1WorkAgainstLocalServer() = runTest {
        val server = com.sun.net.httpserver.HttpServer.create(java.net.InetSocketAddress("127.0.0.1", 0), 0)
        val port = server.address.port
        var recordedMethod = ""
        var recordedPath = ""
        var recordedBody = ""

        server.createContext("/health") { ex ->
            val bytes = """{"ok":true}""".toByteArray()
            ex.sendResponseHeaders(200, bytes.size.toLong())
            ex.responseBody.use { it.write(bytes) }
        }
        server.createContext("/api/settings/u1") { ex ->
            recordedMethod = ex.requestMethod
            recordedPath = ex.requestURI.path
            recordedBody = ex.requestBody.bufferedReader().readText()
            val bytes = """{"ok":true}""".toByteArray()
            ex.sendResponseHeaders(200, bytes.size.toLong())
            ex.responseBody.use { it.write(bytes) }
        }
        server.start()
        try {
            val cfg = VeloBackendConfig(context = null, buildMode = "local", buildBaseUrl = "http://127.0.0.1:$port")
            val client = VeloApiClient(config = cfg)

            val healthStatus = client.testConnection()
            assertTrue(healthStatus is BackendStatus.LocalConnected)

            val putRes = client.updateSettings(com.example.data.LOCAL_SETTINGS_USER_ID, mapOf("dataSaver" to true))
            assertTrue(putRes.isSuccess)
            assertEquals("PUT", recordedMethod)
            assertEquals("/api/settings/u1", recordedPath)
            assertTrue(recordedBody.contains("\"dataSaver\":true"))
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun settingsPutU1SurfacesExactHttpError() = runTest {
        val server = com.sun.net.httpserver.HttpServer.create(java.net.InetSocketAddress("127.0.0.1", 0), 0)
        val port = server.address.port
        server.createContext("/api/settings/u1") { ex ->
            val bytes = """{"error":"boom"}""".toByteArray()
            ex.sendResponseHeaders(503, bytes.size.toLong())
            ex.responseBody.use { it.write(bytes) }
        }
        server.start()
        try {
            val cfg = VeloBackendConfig(context = null, buildMode = "local", buildBaseUrl = "http://127.0.0.1:$port")
            val client = VeloApiClient(config = cfg)
            val putRes = client.updateSettings(com.example.data.LOCAL_SETTINGS_USER_ID, mapOf("themeMode" to "dark"))
            assertTrue(putRes.isFailure)
            assertEquals("HTTP 503", putRes.exceptionOrNull()?.message)
            assertTrue(client.status.value is BackendStatus.FallbackActive)
        } finally {
            server.stop(0)
        }
    }
}
