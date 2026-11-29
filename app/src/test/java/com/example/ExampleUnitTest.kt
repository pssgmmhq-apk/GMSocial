package com.example

import com.example.core.common.AppConfig
import com.example.core.common.MembershipStatus
import com.example.core.data.PssgmmCatalogData
import com.example.core.network.NetworkResult
import com.example.core.network.SupabaseClient
import com.example.core.network.SupabaseRealtimeClient
import com.example.core.rtc.CallStage
import com.example.core.rtc.WebRtcSignalingManager
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun `app config supports supabase first with optional gateway and disabled mfa`() {
        val status = AppConfig.getEnvironmentStatus()
        assertFalse(status.isSupabaseConfigured)
        assertFalse(status.isCloudflareGatewayConfigured)
        assertFalse(status.isTurnServerConfigured)
        assertTrue(status.isMfaTemporarilyDisabled)
        assertTrue(AppConfig.IS_MFA_TEMPORARILY_DISABLED)
        assertEquals(AppConfig.supabaseUrl, AppConfig.resolveRestBaseUrl())
    }

    @Test
    fun `supabase client refuses simulated auth when environment a is unconfigured`() = runTest {
        val client = SupabaseClient()
        val otpResult = client.requestEmailOtp("ahli@pssgmm.my")
        assertTrue(otpResult is NetworkResult.ConfigurationRequired)

        val verifyResult = client.verifyMembershipReference("opaque_ref_001")
        assertTrue(verifyResult is NetworkResult.ConfigurationRequired)
    }

    @Test
    fun `turn credentials parser falls back to stun only when relay unconfigured`() {
        val client = SupabaseClient()
        val parsed = client.parseTurnResponse(
            """
            {
              "iceServers": [{"urls": ["stun:stun.l.google.com:19302"]}],
              "relayAvailable": false,
              "mode": "stun_fallback",
              "detail": "Cloudflare TURN unconfigured during development.",
              "ttlSeconds": 0
            }
            """.trimIndent()
        )
        assertFalse(parsed.relayAvailable)
        assertEquals("stun_fallback", parsed.mode)
        assertEquals(1, parsed.iceServers.size)
        assertTrue(parsed.iceServers.first().urls.contains("stun:stun.l.google.com:19302"))
    }

    @Test
    fun `webrtc manager never fabricates connected state when supabase unconfigured`() = runTest {
        val client = SupabaseClient()
        val realtime = SupabaseRealtimeClient(client.getOkHttpClient())
        val rtc = WebRtcSignalingManager(client, realtime)

        rtc.startCall(
            peerUserId = "peer-1",
            peerName = "Cikgu Ahmad",
            isVideo = false,
            accessToken = null
        )

        val state = rtc.callState.value
        assertEquals(CallStage.INFRASTRUCTURE_UNAVAILABLE, state.stage)
        assertFalse(state.relayAvailable)
    }

    @Test
    fun `authoritative kitab content preserves jawi core motto`() {
        val firstChapter = PssgmmCatalogData.sampleChapters.first()
        assertTrue(firstChapter.arabicOrJawiExcerpt?.contains("براني") == true)
        assertTrue(firstChapter.arabicOrJawiExcerpt?.contains("امانه") == true)
        assertTrue(firstChapter.arabicOrJawiExcerpt?.contains("اخلاص") == true)
    }

    @Test
    fun `membership statuses separate unregistered from approved`() {
        assertEquals(7, MembershipStatus.entries.size)
        assertTrue(MembershipStatus.UNREGISTERED != MembershipStatus.APPROVED)
    }
}
