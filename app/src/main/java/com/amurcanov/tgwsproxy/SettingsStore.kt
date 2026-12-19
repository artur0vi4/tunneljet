package com.amurcanov.tgwsproxy

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Имя хранилища не меняем — секрет прокси из прошлых версий подхватывается как есть.
private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "proxy_settings")

/**
 * Минимум сохраняемых данных: секрет прокси и состояние проверки обновлений.
 * Все настройки маршрута теперь фиксированные (см. ProxyController).
 */
class SettingsStore(private val context: Context) {

    private object Keys {
        val SECRET_KEY = stringPreferencesKey("secret_key")
        val UPDATE_LAST_CHECK_AT = longPreferencesKey("update_last_check_at")
        val UPDATE_POSTPONE_UNTIL = longPreferencesKey("update_postpone_until")
        val UPDATE_POSTPONE_VERSION = stringPreferencesKey("update_postpone_version")
    }

    val secretKey: Flow<String> = context.dataStore.data.map { it[Keys.SECRET_KEY] ?: "" }
    val updateLastCheckAt: Flow<Long> = context.dataStore.data.map { it[Keys.UPDATE_LAST_CHECK_AT] ?: 0L }
    val updatePostponeUntil: Flow<Long> = context.dataStore.data.map { it[Keys.UPDATE_POSTPONE_UNTIL] ?: 0L }
    val updatePostponeVersion: Flow<String> = context.dataStore.data.map { it[Keys.UPDATE_POSTPONE_VERSION] ?: "" }

    suspend fun saveSecretKey(key: String) {
        context.dataStore.edit { it[Keys.SECRET_KEY] = key }
    }

    suspend fun saveUpdateLastCheckAt(at: Long) {
        context.dataStore.edit { it[Keys.UPDATE_LAST_CHECK_AT] = at }
    }

    suspend fun saveUpdatePostpone(version: String, until: Long) {
        context.dataStore.edit {
            it[Keys.UPDATE_POSTPONE_VERSION] = version
            it[Keys.UPDATE_POSTPONE_UNTIL] = until
        }
    }
}
