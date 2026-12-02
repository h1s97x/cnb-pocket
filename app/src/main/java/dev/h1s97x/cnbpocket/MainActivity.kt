package dev.h1s97x.cnbpocket

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.h1s97x.cnbpocket.ui.nav.AppNavHost
import dev.h1s97x.cnbpocket.ui.theme.CnbPocketTheme

class MainActivity : ComponentActivity() {

    private val container: AppContainer
        get() = (application as CnbApp).container

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CnbPocketTheme {
                AppNavHost(container)
            }
        }
    }
}
