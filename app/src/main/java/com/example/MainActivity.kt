package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ThemePreference
import com.example.data.remote.firebase.DawoodMessagingService
import com.example.domain.model.NotificationType
import com.example.presentation.navigation.AppNavigation
import com.example.ui.theme.DawoodDesignersTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val pendingNotificationDeepLink = mutableStateOf<Pair<NotificationType, String?>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { splashView -> splashView.remove() }
        }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        parseNotificationIntent(intent)

        val prefsStore = (application as DawoodApplication).container.localPreferencesStore

        setContent {
            val scope = rememberCoroutineScope()
            val themePreference by prefsStore.themePreference.collectAsStateWithLifecycle(
                initialValue = ThemePreference.LIGHT
            )
            val isDarkTheme = when (themePreference) {
                ThemePreference.SYSTEM -> isSystemInDarkTheme()
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
            }

            DisposableEffect(isDarkTheme) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDarkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                    navigationBarStyle = if (isDarkTheme) {
                        SystemBarStyle.dark(Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                    },
                )
                onDispose {}
            }

            DawoodDesignersTheme(darkTheme = isDarkTheme) {
                AppNavigation(
                    themePreference = themePreference,
                    isDarkTheme = isDarkTheme,
                    onChangeTheme = { next ->
                        scope.launch { prefsStore.setThemePreference(next) }
                    },
                    pendingNotificationDeepLink = pendingNotificationDeepLink.value,
                    onConsumeNotificationDeepLink = {
                        pendingNotificationDeepLink.value = null
                    },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseNotificationIntent(intent)
    }

    private fun parseNotificationIntent(intent: Intent?) {
        val typeRaw = intent?.getStringExtra(DawoodMessagingService.EXTRA_NOTIF_TYPE) ?: return
        val type = NotificationType.entries.firstOrNull {
            it.name.equals(typeRaw, ignoreCase = true)
        } ?: return
        val targetId = intent.getStringExtra(DawoodMessagingService.EXTRA_NOTIF_TARGET_ID)
        pendingNotificationDeepLink.value = type to targetId
    }
}
