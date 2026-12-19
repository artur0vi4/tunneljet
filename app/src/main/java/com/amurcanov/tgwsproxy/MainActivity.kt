package com.amurcanov.tgwsproxy

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import com.amurcanov.tgwsproxy.ui.TunneljetApp
import com.amurcanov.tgwsproxy.ui.TunneljetTheme

/**
 * Один экран: запуск прокси, «Применить в Telegram», краткая справка и «Спасибо».
 * Никаких вкладок, логов и экранов настроек — всё остальное зафиксировано в коде.
 */
class MainActivity : ComponentActivity() {

    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        WindowCompat.setDecorFitsSystemWindows(window, false)

        setContent {
            val context = LocalContext.current
            val settingsStore = remember { SettingsStore(context) }
            TunneljetTheme {
                TunneljetApp(settingsStore)
            }
        }
    }
}
