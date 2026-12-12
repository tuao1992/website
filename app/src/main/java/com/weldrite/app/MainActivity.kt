package com.weldrite.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.util.Consumer
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.rememberNavController
import com.weldrite.app.core.AppContainer
import com.weldrite.app.data.preferences.AppSettings
import com.weldrite.app.data.preferences.ThemeMode
import com.weldrite.app.data.sync.CatalogSyncWorker
import com.weldrite.app.notifications.PushTopics
import com.weldrite.app.ui.WeldriteApp
import com.weldrite.app.ui.container
import com.weldrite.app.ui.theme.WeldriteTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels { MainViewModel.Factory }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Keep the brand splash until the catalogue is ready and the saved theme is known.
        splash.setKeepOnScreenCondition { !viewModel.seeded.value || viewModel.settings.value == null }
        val container = (application as WeldriteApplication).container

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val themeMode = settings?.themeMode ?: ThemeMode.SYSTEM
            val dark = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            // System bar icons follow the in-app theme, not only the system setting.
            DisposableEffect(dark) {
                enableEdgeToEdge(
                    statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
                    navigationBarStyle = SystemBarStyle.auto(LIGHT_SCRIM, DARK_SCRIM) { dark },
                )
                onDispose {}
            }
            WeldriteTheme(themeMode) {
                val navController = rememberNavController()
                // Notification taps arrive here while the app is already open (singleTop).
                DisposableEffect(navController) {
                    val listener = Consumer<Intent> { navController.handleDeepLink(it) }
                    addOnNewIntentListener(listener)
                    onDispose { removeOnNewIntentListener(listener) }
                }
                WeldriteApp(container, navController)
            }
        }
    }

    private companion object {
        val LIGHT_SCRIM = Color.argb(0xE6, 0xFF, 0xFF, 0xFF)
        val DARK_SCRIM = Color.argb(0x80, 0x1B, 0x1B, 0x1B)
    }
}

/** Start-up work: seed the catalogue, then refresh it and the dealer list in the background. */
class MainViewModel(private val app: WeldriteApplication, container: AppContainer) : ViewModel() {

    private val _seeded = MutableStateFlow(false)
    val seeded: StateFlow<Boolean> = _seeded.asStateFlow()

    val settings: StateFlow<AppSettings?> = container.preferences.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    init {
        viewModelScope.launch {
            container.catalog.ensureSeeded()
            _seeded.value = true
            // Off the launch path: WorkManager initialises here, after the first frame.
            CatalogSyncWorker.schedule(app)
            container.catalog.refresh()
            container.dealers.refresh()
        }
        // Keep the FCM topic subscription in line with the user's choice.
        container.preferences.settings
            .distinctUntilChangedBy { it.notificationsEnabled }
            .onEach { PushTopics.setSubscribed(app, it.notificationsEnabled) }
            .launchIn(viewModelScope)
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY]) as WeldriteApplication
                MainViewModel(app, container)
            }
        }
    }
}
