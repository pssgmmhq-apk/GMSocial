package com.example.core.common

import android.content.Context
import com.example.core.data.PssgmmRepository
import com.example.core.database.PssgmmDatabase
import com.example.core.firebase.FirebaseRemoteConfigManager
import com.example.core.firebase.FirebaseTelemetryManager
import com.example.core.media.AudiobookPlaybackManager
import com.example.core.network.FirebaseInfraAdapter
import com.example.core.network.SupabaseClient
import com.example.core.network.SupabaseRealtimeClient
import com.example.core.rtc.WebRtcSignalingManager
import com.example.core.security.KeystoreSessionVault
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    private val _foregroundNotifications = MutableSharedFlow<AppNotification>(extraBufferCapacity = 16)
    val foregroundNotifications: SharedFlow<AppNotification> = _foregroundNotifications.asSharedFlow()

    fun emitForegroundNotification(notification: AppNotification) {
        _foregroundNotifications.tryEmit(notification)
    }

    val database: PssgmmDatabase by lazy { PssgmmDatabase.getInstance(appContext) }
    val sessionVault: KeystoreSessionVault by lazy { KeystoreSessionVault(appContext) }
    val userPreferencesStore: UserPreferencesStore by lazy { UserPreferencesStore(appContext) }
    val firebaseInfraAdapter: FirebaseInfraAdapter by lazy { FirebaseInfraAdapter(appContext) }
    val telemetryManager: FirebaseTelemetryManager by lazy { FirebaseTelemetryManager(appContext) }
    val remoteConfigManager: FirebaseRemoteConfigManager by lazy { FirebaseRemoteConfigManager(appContext) }

    val supabaseClient: SupabaseClient by lazy {
        SupabaseClient(
            appCheckTokenProvider = { firebaseInfraAdapter.getAppCheckTokenOrNull(forceRefresh = false) },
            telemetryManager = telemetryManager
        )
    }
    val realtimeClient: SupabaseRealtimeClient by lazy {
        SupabaseRealtimeClient(supabaseClient.getOkHttpClient())
    }
    val audiobookPlaybackManager: AudiobookPlaybackManager by lazy {
        AudiobookPlaybackManager(appContext)
    }
    val webRtcSignalingManager: WebRtcSignalingManager by lazy {
        WebRtcSignalingManager(supabaseClient, realtimeClient)
    }

    val repository: PssgmmRepository by lazy {
        PssgmmRepository(
            context = appContext,
            dao = database.pssgmmDao(),
            sessionVault = sessionVault,
            prefsStore = userPreferencesStore,
            supabaseClient = supabaseClient,
            realtimeClient = realtimeClient,
            firebaseInfra = firebaseInfraAdapter,
            telemetryManager = telemetryManager,
            remoteConfigManager = remoteConfigManager,
            foregroundNotifications = foregroundNotifications
        )
    }
}
