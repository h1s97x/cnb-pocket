package dev.h1s97x.cnbpocket

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.h1s97x.cnbpocket.ui.nav.AppNavHost
import dev.h1s97x.cnbpocket.ui.theme.CnbPocketTheme

class MainActivity : ComponentActivity() {

    private val container: AppContainer
        get() = (application as CnbApp).container

    private var oauthCallback by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        oauthCallback = savedInstanceState?.getString(STATE_OAUTH_CALLBACK)
        if (oauthCallback == null) captureOAuthCallback(intent)
        setContent {
            CnbPocketTheme {
                AppNavHost(
                    container = container,
                    oauthCallback = oauthCallback,
                    onOAuthCallbackHandled = { oauthCallback = null },
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString(STATE_OAUTH_CALLBACK, oauthCallback)
        super.onSaveInstanceState(outState)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        captureOAuthCallback(intent)
    }

    private fun captureOAuthCallback(intent: Intent) {
        oauthCallback = intent.data?.toString()
        intent.data = null
    }

    private companion object {
        const val STATE_OAUTH_CALLBACK = "oauth_callback"
    }
}
