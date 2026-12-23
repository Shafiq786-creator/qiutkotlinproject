package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.TrustBrandingConfig
import com.example.ui.components.ProvideAwiemsStrings
import com.example.ui.navigation.MainAppShell
import com.example.ui.screens.AuthScreen
import com.example.ui.theme.AwiemsTheme
import com.example.ui.viewmodel.MainViewModel
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as AwiemsApplication).container

        setContent {
            val languageCode by container.preferencesManager.languageFlow.collectAsStateWithLifecycle(initialValue = "en")
            val darkModeOverride by container.preferencesManager.darkModeFlow.collectAsStateWithLifecycle(initialValue = null)
            val trustBranding by container.preferencesManager.trustBrandingFlow.collectAsStateWithLifecycle(initialValue = TrustBrandingConfig())
            // Observe FirebaseAuth directly so Room & Firestore never initialize during AuthScreen's first frame.
            var currentUser by remember { mutableStateOf(container.auth.currentUser) }
            DisposableEffect(container.auth) {
                val listener = FirebaseAuth.AuthStateListener { auth ->
                    currentUser = auth.currentUser
                }
                container.auth.addAuthStateListener(listener)
                onDispose { container.auth.removeAuthStateListener(listener) }
            }
            val scope = rememberCoroutineScope()

            AwiemsTheme(
                darkThemeOverride = darkModeOverride,
                languageCode = languageCode
            ) {
                ProvideAwiemsStrings(languageCode = languageCode) {
                    val user = currentUser
                    if (user == null) {
                        AuthScreen(
                            languageCode = languageCode,
                            trustBranding = trustBranding,
                            onToggleLanguage = { next ->
                                scope.launch { container.preferencesManager.setLanguage(next) }
                            },
                            onAuthSuccess = { currentUser = container.auth.currentUser }
                        )
                    } else {
                        // Keyed by UID so switching accounts tears down & rebuilds ViewModel & listeners cleanly
                        key(user.uid) {
                            val app = LocalContext.current.applicationContext as AwiemsApplication
                            val mainViewModel: MainViewModel = viewModel(
                                key = user.uid,
                                factory = viewModelFactory {
                                    initializer {
                                        MainViewModel(
                                            currentUser = user,
                                            authRepository = app.container.authRepository,
                                            repository = app.container.awiemsRepository,
                                            adminRepository = app.container.adminRepository,
                                            announcementRepository = app.container.announcementRepository,
                                            appSettingsRepository = app.container.appSettingsRepository,
                                            syncManager = app.container.syncManager,
                                            connectivityObserver = app.container.connectivityObserver,
                                            preferencesManager = app.container.preferencesManager
                                        )
                                    }
                                }
                            )
                            MainAppShell(
                                viewModel = mainViewModel,
                                languageCode = languageCode,
                                darkModeOverride = darkModeOverride,
                                onSignedOut = { currentUser = null }
                            )
                        }
                    }
                }
            }
        }
    }
}
