package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.SortMode
import com.example.data.model.VaultPreferences
import com.example.data.model.ViewMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.vaultDataStore by preferencesDataStore(name = "shadow_vault_prefs")

class VaultPreferencesStore(private val context: Context) {
    private object Keys {
        val IS_MUTED = booleanPreferencesKey("is_muted")
        val SFX_VOLUME = floatPreferencesKey("sfx_volume")
        val CUSTOM_SFX_NAME = stringPreferencesKey("custom_sfx_name")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val SCANLINES = booleanPreferencesKey("scanlines_enabled")
        val LIGHTNING_FX = booleanPreferencesKey("lightning_fx_enabled")
        val PREVIEW_MODE = booleanPreferencesKey("preview_mode_enabled")
        val SORT_MODE = stringPreferencesKey("sort_mode")
        val VIEW_MODE = stringPreferencesKey("view_mode")
        val SAVED_FOLDERS = stringSetPreferencesKey("saved_folder_uris")
        val AUTO_WATCH = booleanPreferencesKey("auto_watch_enabled")
    }

    val preferences: Flow<VaultPreferences> = context.vaultDataStore.data.map { prefs ->
        VaultPreferences(
            isMuted = prefs[Keys.IS_MUTED] ?: false,
            sfxVolume = (prefs[Keys.SFX_VOLUME] ?: 0.85f).coerceIn(0f, 1f),
            customSfxFileName = prefs[Keys.CUSTOM_SFX_NAME],
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            scanlinesEnabled = prefs[Keys.SCANLINES] ?: true,
            lightningFxEnabled = prefs[Keys.LIGHTNING_FX] ?: true,
            previewModeEnabled = prefs[Keys.PREVIEW_MODE] ?: true,
            sortMode = prefs[Keys.SORT_MODE]?.let { runCatching { SortMode.valueOf(it) }.getOrNull() }
                ?: SortMode.DATE_DESC,
            viewMode = prefs[Keys.VIEW_MODE]?.let { runCatching { ViewMode.valueOf(it) }.getOrNull() }
                ?: ViewMode.LIST,
            savedFolderUris = prefs[Keys.SAVED_FOLDERS] ?: emptySet(),
            autoWatchEnabled = prefs[Keys.AUTO_WATCH] ?: true,
        )
    }

    suspend fun setMuted(muted: Boolean) {
        context.vaultDataStore.edit { it[Keys.IS_MUTED] = muted }
    }

    suspend fun setSfxVolume(volume: Float) {
        context.vaultDataStore.edit { it[Keys.SFX_VOLUME] = volume.coerceIn(0f, 1f) }
    }

    suspend fun setCustomSfxName(name: String?) {
        context.vaultDataStore.edit {
            if (name == null) it.remove(Keys.CUSTOM_SFX_NAME) else it[Keys.CUSTOM_SFX_NAME] = name
        }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.vaultDataStore.edit { it[Keys.HAPTICS] = enabled }
    }

    suspend fun setScanlinesEnabled(enabled: Boolean) {
        context.vaultDataStore.edit { it[Keys.SCANLINES] = enabled }
    }

    suspend fun setLightningFxEnabled(enabled: Boolean) {
        context.vaultDataStore.edit { it[Keys.LIGHTNING_FX] = enabled }
    }

    suspend fun setPreviewModeEnabled(enabled: Boolean) {
        context.vaultDataStore.edit { it[Keys.PREVIEW_MODE] = enabled }
    }

    suspend fun setSortMode(mode: SortMode) {
        context.vaultDataStore.edit { it[Keys.SORT_MODE] = mode.name }
    }

    suspend fun setViewMode(mode: ViewMode) {
        context.vaultDataStore.edit { it[Keys.VIEW_MODE] = mode.name }
    }

    suspend fun addSavedFolderUri(uriString: String) {
        context.vaultDataStore.edit { prefs ->
            val current = prefs[Keys.SAVED_FOLDERS] ?: emptySet()
            prefs[Keys.SAVED_FOLDERS] = current + uriString
        }
    }

    suspend fun removeSavedFolderUri(uriString: String) {
        context.vaultDataStore.edit { prefs ->
            val current = prefs[Keys.SAVED_FOLDERS] ?: emptySet()
            prefs[Keys.SAVED_FOLDERS] = current - uriString
        }
    }

    suspend fun setAutoWatchEnabled(enabled: Boolean) {
        context.vaultDataStore.edit { it[Keys.AUTO_WATCH] = enabled }
    }
}
