package com.krish.canopy

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.krish.canopy.ui.AppViewModel
import com.krish.canopy.ui.CanopyApp
import com.krish.canopy.ui.theme.CanopyTheme

/**
 * Single activity. Widget / Quick Settings tile deep-link here with intent
 * extra "route" = "sos" (see CONTRACT.md); [deepLink] carries a nonce so
 * repeated taps re-trigger navigation even while the app is already open.
 */
class MainActivity : ComponentActivity() {

    private val viewModel: AppViewModel by viewModels()

    private var deepLink by mutableStateOf<Pair<String, Int>?>(null)
    private var deepLinkNonce = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIntent(intent)
        setContent {
            val themeChoice by viewModel.themeChoice.collectAsState()
            val privacyBlur by viewModel.privacyBlurEnabled.collectAsState()
            LaunchedEffect(privacyBlur) {
                if (privacyBlur) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }
            CanopyTheme(choice = themeChoice) {
                CanopyApp(vm = viewModel, deepLink = deepLink)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val route = intent?.getStringExtra(EXTRA_ROUTE) ?: return
        deepLinkNonce += 1
        deepLink = route to deepLinkNonce
    }

    companion object {
        const val EXTRA_ROUTE = "route"
    }
}
