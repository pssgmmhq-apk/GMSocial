package com.example

import com.example.core.common.AppConfig
import com.example.core.data.PssgmmCatalogData
import com.example.core.firebase.FirebaseRemoteConfigManager
import com.example.core.firebase.FirebaseTelemetryManager
import com.example.core.firebase.ValidatedRemoteUiConfig
import com.example.core.network.SupabaseClient
import com.example.core.security.DeepLinkTarget
import com.example.core.security.DeepLinkValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SecurityAndConfigUnitTest {

    @Test
    fun `app config detects firebase gmsocial identity and unconfigured supabase anon key`() {
        val status = AppConfig.getEnvironmentStatus()
        assertFalse(status.isSupabaseConfigured)
        assertFalse(status.isCloudflareGatewayConfigured)
        assertTrue(status.isMfaTemporarilyDisabled)
        assertEquals("my.pssgmm.app", status.packageName)
        assertEquals("GMSocial", status.appNickname)
        assertEquals("pssgmm", status.fcmProjectId)
        assertEquals("888431380882", status.fcmProjectNumber)
        assertEquals("", AppConfig.cloudflareGatewayUrl)
        assertEquals("", AppConfig.turnApiBaseUrl)
    }

    @Test
    fun `turn response parser extracts cloudflare turn credentials when configured`() {
        val client = SupabaseClient()
        val parsed = client.parseTurnResponse(
            """
            {
              "iceServers": [
                {"urls": ["stun:stun.cloudflare.com:3478"]},
                {"urls": ["turn:turn.cloudflare.com:3478?transport=udp"], "username": "temp_user", "credential": "temp_cred"}
              ],
              "relayAvailable": true,
              "mode": "cloudflare_turn",
              "ttlSeconds": 3600
            }
            """.trimIndent()
        )
        assertTrue(parsed.relayAvailable)
        assertEquals("cloudflare_turn", parsed.mode)
        assertEquals(2, parsed.iceServers.size)
        assertEquals("temp_user", parsed.iceServers[1].username)
    }

    @Test
    fun `deep link validator accepts safe targets across all domains and rejects untrusted schemes`() {
        val valid = DeepLinkValidator.parseParts(
            scheme = "pssgmm",
            host = "verify",
            path = null,
            refParam = "abc_123456",
            idParam = null,
            cidParam = null
        )
        assertTrue(valid is DeepLinkTarget.VerifyMembership)
        assertEquals("abc_123456", (valid as DeepLinkTarget.VerifyMembership).opaqueRef)

        val videoCall = DeepLinkValidator.parseParts(
            scheme = "pssgmm",
            host = "call",
            path = null,
            refParam = null,
            idParam = null,
            cidParam = "conv-1",
            videoParam = "true"
        )
        assertTrue(videoCall is DeepLinkTarget.IncomingCall)
        assertTrue((videoCall as DeepLinkTarget.IncomingCall).isVideo)

        val membershipRegister = DeepLinkValidator.parseParts(
            scheme = "pssgmm",
            host = "membership",
            path = null,
            refParam = null,
            idParam = null,
            cidParam = null,
            tabParam = "register"
        )
        assertTrue(membershipRegister is DeepLinkTarget.MembershipSection)
        assertEquals("register", (membershipRegister as DeepLinkTarget.MembershipSection).tab)

        val orderTarget = DeepLinkValidator.parseParts(
            scheme = "pssgmm",
            host = "orders",
            path = null,
            refParam = null,
            idParam = "ord_01",
            cidParam = null
        )
        assertTrue(orderTarget is DeepLinkTarget.OrderSection)

        val maliciousScheme = DeepLinkValidator.parseParts(
            scheme = "javascript",
            host = "verify",
            path = null,
            refParam = "abc_123456",
            idParam = null,
            cidParam = null
        )
        assertNull(maliciousScheme)

        val untrustedHost = DeepLinkValidator.parseParts(
            scheme = "https",
            host = "evil.example.com",
            path = "/verify",
            refParam = "abc_123456",
            idParam = null,
            cidParam = null
        )
        assertNull(untrustedHost)

        val injectionAttempt = DeepLinkValidator.parseParts(
            scheme = "pssgmm",
            host = "verify",
            path = null,
            refParam = "../admin",
            idParam = null,
            cidParam = null
        )
        assertNull(injectionAttempt)
    }

    @Test
    fun `remote config sanitizer blocks script payloads and restores safe defaults`() {
        val validated = FirebaseRemoteConfigManager.validateValues(
            welcomeMs = "<script>alert(1)</script>",
            welcomeEn = "javascript:alert(2)",
            promoVisible = true,
            promoText = "<script>bad</script>",
            announcementHighlight = true,
            updateNotice = "Versi baharu tersedia di gedung rasmi.",
            minVersionCode = -5L,
            sourceLabel = "Test"
        )
        assertEquals(ValidatedRemoteUiConfig.DEFAULT_WELCOME_MS, validated.welcomeMessageMs)
        assertEquals(ValidatedRemoteUiConfig.DEFAULT_WELCOME_EN, validated.welcomeMessageEn)
        assertFalse(validated.promoBannerVisible)
        assertEquals(1L, validated.minRecommendedVersionCode)
    }

    @Test
    fun `telemetry scrubber removes jwt bearer tokens and emails`() {
        val raw = "Failed call for ahli.pssgmm@example.my with Bearer eyJhbGciOiJIUzI1NiJ9.payload.sig"
        val scrubbed = FirebaseTelemetryManager.scrubSensitiveText(raw)
        assertFalse(scrubbed.contains("ahli.pssgmm@example.my"))
        assertFalse(scrubbed.contains("eyJhbGciOiJIUzI1NiJ9"))
        assertTrue(scrubbed.contains("[REDACTED]"))
    }

    @Test
    fun `authoritative kitab content preserves jawi core motto`() {
        val firstChapter = PssgmmCatalogData.sampleChapters.first()
        assertTrue(firstChapter.arabicOrJawiExcerpt?.contains("براني") == true)
        assertTrue(firstChapter.arabicOrJawiExcerpt?.contains("امانه") == true)
        assertTrue(firstChapter.arabicOrJawiExcerpt?.contains("اخلاص") == true)
    }
}
