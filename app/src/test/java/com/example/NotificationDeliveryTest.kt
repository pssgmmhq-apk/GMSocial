package com.example

import com.example.core.common.UserPreferences
import com.example.core.network.NetworkResult
import com.example.core.network.SupabaseClient
import com.example.core.notifications.NotificationPayloadMapper
import com.example.core.notifications.PssgmmNotificationCategory
import com.example.core.notifications.PssgmmNotificationChannels
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationDeliveryTest {

    @Test
    fun `all 19 notification categories map to valid channels and deep links`() {
        assertEquals(19, PssgmmNotificationCategory.entries.size)
        val prefs = UserPreferences(
            notifyCalls = true,
            notifyMessages = true,
            notifyMembership = true,
            notifyAnnouncements = true,
            notifyEvents = true,
            notifyOrdersAndPayments = true,
            notifyPromotions = true,
            hideNotificationPreviewsOnLockScreen = false
        )

        val expectedChannels = setOf(
            PssgmmNotificationChannels.CALLS,
            PssgmmNotificationChannels.MESSAGES,
            PssgmmNotificationChannels.MEMBERSHIP,
            PssgmmNotificationChannels.ANNOUNCEMENTS,
            PssgmmNotificationChannels.EVENTS,
            PssgmmNotificationChannels.ORDERS,
            PssgmmNotificationChannels.PROMOTIONS
        )

        val observedChannels = mutableSetOf<String>()
        PssgmmNotificationCategory.entries.forEach { cat ->
            val resolved = NotificationPayloadMapper.resolve(
                data = mapOf(
                    "category" to cat.wireKey,
                    "title" to "Tajuk ${cat.wireKey}",
                    "body" to "Mesej ujian kategori ${cat.wireKey}",
                    "target_id" to "item_42",
                    "conversation_id" to "conv_99"
                ),
                fallbackTitle = null,
                fallbackBody = null,
                prefs = prefs,
                messageId = "msg_${cat.wireKey}"
            )
            assertEquals(cat, resolved.category)
            assertTrue(resolved.shouldDisplaySystemAlert)
            assertTrue(resolved.deepLinkUri.startsWith("pssgmm://"))
            observedChannels.add(resolved.channelId)
        }
        assertEquals(expectedChannels, observedChannels)
    }

    @Test
    fun `notification mapper respects granular category opt outs and lockscreen masking`() {
        val mutedPrefs = UserPreferences(
            notifyPromotions = false,
            notifyMessages = true,
            hideNotificationPreviewsOnLockScreen = true
        )
        val promo = NotificationPayloadMapper.resolve(
            data = mapOf("category" to "merch_promotion", "body" to "Diskaun Tanjak"),
            fallbackTitle = null,
            fallbackBody = null,
            prefs = mutedPrefs
        )
        assertFalse(promo.shouldDisplaySystemAlert)

        val privateMsg = NotificationPayloadMapper.resolve(
            data = mapOf("category" to "private_message", "body" to "Kandungan rahsia ahli"),
            fallbackTitle = null,
            fallbackBody = null,
            prefs = mutedPrefs
        )
        assertTrue(privateMsg.shouldDisplaySystemAlert)
        assertTrue(privateMsg.isPrivateSensitive)
        assertFalse(privateMsg.lockScreenSafeBody.contains("Kandungan rahsia ahli"))
        assertEquals("Kandungan rahsia ahli", privateMsg.fullBody)
    }

    @Test
    fun `real http client token registration rotation preference sync and logout deactivation`() = runTest {
        data class RecordedReq(
            val method: String,
            val path: String,
            val appCheckHeader: String?,
            val body: String
        )

        val recorded = CopyOnWriteArrayList<RecordedReq>()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/") { exchange ->
            val reqBody = exchange.requestBody.bufferedReader().readText()
            val appCheck = exchange.requestHeaders.getFirst("X-Firebase-AppCheck")
            recorded.add(
                RecordedReq(
                    method = exchange.requestMethod,
                    path = exchange.requestURI.path,
                    appCheckHeader = appCheck,
                    body = reqBody
                )
            )
            val resp = """{"ok":true}""".toByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, resp.size.toLong())
            exchange.responseBody.use { it.write(resp) }
        }
        server.start()

        try {
            val baseUrl = "http://127.0.0.1:${server.address.port}"
            val rawTestOkHttp = okhttp3.OkHttpClient()
            val client = SupabaseClient(
                baseUrlOverride = baseUrl,
                anonKeyOverride = "test-anon-key-valid-length",
                appCheckTokenProvider = { "mock.appcheck.jwt" },
                callExecutor = { req -> rawTestOkHttp.newCall(req).execute() }
            )

            // 1. Register initial FCM device token
            val r1 = client.registerFcmDeviceToken(
                accessToken = "user-jwt-1",
                fcmToken = "fcm_token_device_1_initial_value",
                previousToken = null,
                installationId = "inst_test_01"
            )
            assertTrue(r1 is NetworkResult.Success)

            // 2. Rotate token
            val r2 = client.registerFcmDeviceToken(
                accessToken = "user-jwt-1",
                fcmToken = "fcm_token_device_1_rotated_value",
                previousToken = "fcm_token_device_1_initial_value",
                installationId = "inst_test_01"
            )
            assertTrue(r2 is NetworkResult.Success)

            // 3. Sync notification preferences
            val r3 = client.syncNotificationPreferences(
                userId = "user-123",
                accessToken = "user-jwt-1",
                prefs = UserPreferences(notifyPromotions = true, notifyCalls = false)
            )
            assertTrue(r3 is NetworkResult.Success)

            // 4. Deactivate token on logout
            val r4 = client.deactivateFcmDeviceToken(
                accessToken = "user-jwt-1",
                fcmToken = "fcm_token_device_1_rotated_value"
            )
            assertTrue(r4 is NetworkResult.Success)

            assertEquals(4, recorded.size)
            assertEquals("POST", recorded[0].method)
            assertEquals("/functions/v1/register-fcm-token", recorded[0].path)
            assertEquals("mock.appcheck.jwt", recorded[0].appCheckHeader)
            assertTrue(recorded[0].body.contains("my.pssgmm.app"))
            assertTrue(recorded[0].body.contains("GMSocial"))
            assertTrue(recorded[0].body.contains("pssgmm"))

            assertTrue(recorded[1].body.contains("fcm_token_device_1_initial_value"))
            assertTrue(recorded[1].body.contains("fcm_token_device_1_rotated_value"))

            assertEquals("/rest/v1/notification_preferences", recorded[2].path)
            assertTrue(recorded[2].body.contains("\"promotions_enabled\":true"))
            assertTrue(recorded[2].body.contains("\"calls_enabled\":false"))

            assertEquals("DELETE", recorded[3].method)
            assertEquals("/functions/v1/register-fcm-token", recorded[3].path)
            assertEquals("mock.appcheck.jwt", recorded[3].appCheckHeader)
        } finally {
            server.stop(0)
        }
    }
}
