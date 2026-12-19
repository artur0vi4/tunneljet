package com.amurcanov.tgwsproxy

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.security.SecureRandom

/**
 * Запуск и остановка прокси с фиксированными настройками «из коробки»:
 * 127.0.0.1:1443, авто-выбор DC, CF-proxy включён, пул 4. Никаких экранов
 * настроек больше нет — всё, что нужно пользователю, это старт и прокси в Telegram.
 */
object ProxyController {
    const val BIND_IP = "127.0.0.1"
    const val PORT = 1443
    const val POOL_SIZE = 4

    // Защита от гонки при первом запуске: TunneljetApp и кнопка «Старт» могут
    // одновременно попытаться сгенерировать секрет. Без мьютекса они сохраняли
    // разные ключи, и ссылка в Telegram не совпадала с секретом в ядре.
    private val secretMutex = Mutex()

    suspend fun start(context: Context): Boolean {
        val settingsStore = SettingsStore(context)
        val secretKey = ensureSecretKey(settingsStore)
        val intent = Intent(context, ProxyService::class.java).apply {
            action = ProxyService.ACTION_START
            putExtra(ProxyService.EXTRA_BIND_IP, BIND_IP)
            putExtra(ProxyService.EXTRA_PORT, PORT)
            putExtra(ProxyService.EXTRA_IPS, "")
            putExtra(ProxyService.EXTRA_POOL_SIZE, POOL_SIZE)
            putExtra(ProxyService.EXTRA_CFPROXY_ENABLED, true)
            putExtra(ProxyService.EXTRA_CFPROXY_PRIORITY, true)
            putExtra(ProxyService.EXTRA_CFPROXY_DOMAIN, "")
            putExtra(ProxyService.EXTRA_SECRET_KEY, secretKey)
        }
        return try {
            ContextCompat.startForegroundService(context, intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun stop(context: Context) {
        try {
            context.startService(Intent(context, ProxyService::class.java).apply {
                action = ProxyService.ACTION_STOP
            })
        } catch (_: Exception) {
        }
    }

    suspend fun ensureSecretKey(settingsStore: SettingsStore): String = secretMutex.withLock {
        val current = settingsStore.secretKey.first().trim()
        if (isValidSecret(current)) {
            return@withLock current
        }
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        val generated = bytes.joinToString("") { "%02x".format(it) }
        settingsStore.saveSecretKey(generated)
        generated
    }

    fun isValidSecret(value: String): Boolean {
        return value.length == 32 && value.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }
    }
}
