package com.example.securediary

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.securediary.data.repository.AuthRepository
import com.example.securediary.data.security.BiometricAuthHelper
import com.example.securediary.data.security.SecurityStateHolder
import com.example.securediary.navigation.NavGraph
import com.example.securediary.ui.security.SecurityViewModel
import com.example.securediary.ui.settings.SettingsViewModel
import com.example.securediary.ui.theme.SecureDiaryTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject
    lateinit var securityStateHolder: SecurityStateHolder

    @Inject
    lateinit var authRepository: AuthRepository

    @Inject
    lateinit var biometricAuthHelper: BiometricAuthHelper

    private val securityViewModel: SecurityViewModel by viewModels()
    private val settingsViewModel: SettingsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        // Enforce FLAG_SECURE on window at all times to prevent screenshot and task snapshot leakage
        window.setFlags(
            WindowManager.LayoutParams.FLAG_SECURE,
            WindowManager.LayoutParams.FLAG_SECURE
        )

        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()
            val lifecycleOwner = LocalLifecycleOwner.current

            // Auto-lock on backgrounding lifecycle observer
            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_STOP -> {
                            securityStateHolder.onAppStopped()
                        }
                        Lifecycle.Event.ON_START -> {
                            val timeout = authRepository.getAutoLockTimeoutSeconds()
                            securityStateHolder.onAppStarted(timeout)
                            securityViewModel.refreshState()
                            settingsViewModel.loadSettings()
                        }
                        else -> {}
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            val isDarkTheme = when (settingsState.themeMode) {
                1 -> false // Light
                2 -> true  // Dark
                else -> isSystemInDarkTheme() // System default
            }

            SecureDiaryTheme(darkTheme = isDarkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    NavGraph(
                        securityViewModel = securityViewModel,
                        biometricAuthHelper = biometricAuthHelper
                    )
                }
            }
        }
    }
}
