package com.financetrack

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.financetrack.ui.AppNav
import com.financetrack.ui.AppViewModel
import com.financetrack.ui.LoginScreen
import com.financetrack.ui.theme.FinanceTrackTheme

class MainActivity : ComponentActivity() {

    private val vm: AppViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                AppViewModel(applicationContext) as T
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            val theme by vm.session.theme.collectAsStateWithLifecycle()
            val dark = when (theme) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }

            FinanceTrackTheme(darkTheme = dark) {
                val signedIn by vm.session.signedIn.collectAsStateWithLifecycle()
                val state by vm.state.collectAsStateWithLifecycle()
                val loginBusy by vm.loginBusy.collectAsStateWithLifecycle()
                val loginError by vm.loginError.collectAsStateWithLifecycle()
                val snackbar = remember { SnackbarHostState() }

                // System bar icons must stay legible on our own background.
                LaunchedEffect(dark) {
                    androidx.core.view.WindowCompat.getInsetsController(window, window.decorView).apply {
                        isAppearanceLightStatusBars = !dark
                        isAppearanceLightNavigationBars = !dark
                    }
                }

                LaunchedEffect(Unit) {
                    vm.messages.collect { message ->
                        snackbar.currentSnackbarData?.dismiss()
                        snackbar.showSnackbar(message, duration = SnackbarDuration.Short)
                    }
                }

                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    Box(Modifier.fillMaxSize()) {
                        if (signedIn) {
                            AppNav(vm = vm, state = state)
                        } else {
                            LoginScreen(
                                busy = loginBusy,
                                error = loginError,
                                onLogin = { email, password -> vm.login(email, password) },
                            )
                        }
                        // Bottom of the screen, above the navigation bar and the
                        // app's own bottom tab bar (80dp) when signed in.
                        SnackbarHost(
                            snackbar,
                            Modifier
                                .align(Alignment.BottomCenter)
                                .windowInsetsPadding(WindowInsets.navigationBars)
                                .padding(
                                    start = 16.dp,
                                    end = 16.dp,
                                    bottom = if (signedIn) 92.dp else 16.dp,
                                ),
                        )
                    }
                }
            }
        }
    }
}
