package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.notifications.PssgmmFcmService
import com.example.core.security.DeepLinkTarget
import com.example.core.security.DeepLinkValidator
import com.example.features.main.MainViewModel
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : FragmentActivity() {
    private val viewModel: MainViewModel by viewModels()
    private val pendingDeepLink = MutableStateFlow<DeepLinkTarget?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        viewModel.playbackManager.connectIfNeeded()
        pendingDeepLink.value = extractDeepLink(intent)
        setContent {
            val deepLinkState = pendingDeepLink.collectAsStateWithLifecycle()
            PssgmmAppRoot(
                viewModel = viewModel,
                initialDeepLink = deepLinkState.value,
                onDeepLinkConsumed = { pendingDeepLink.value = null },
                activity = this
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingDeepLink.value = extractDeepLink(intent)
    }

    private fun extractDeepLink(intent: Intent?): DeepLinkTarget? {
        if (intent == null) return null
        val uri = intent.data ?: intent.getStringExtra(PssgmmFcmService.EXTRA_DEEP_LINK)?.let {
            runCatching { Uri.parse(it) }.getOrNull()
        }
        return DeepLinkValidator.parse(uri)
    }
}
