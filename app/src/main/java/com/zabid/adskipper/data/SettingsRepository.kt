package com.zabid.adskipper.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.zabid.adskipper.model.AppSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.adSkipperDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "ad_skipper_preferences"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val MASTER_ENABLED = booleanPreferencesKey("master_enabled")
        val MUTE_ADS_ENABLED = booleanPreferencesKey("mute_ads_enabled")
        val AUTO_SKIP_ENABLED = booleanPreferencesKey("auto_skip_enabled")
        val NO_SHORTS_ENABLED = booleanPreferencesKey("no_shorts_enabled")
        val SHORTS_AUTO_SWIPE_ENABLED = booleanPreferencesKey("shorts_auto_swipe_enabled")
        val SKIP_DELAY_MS = longPreferencesKey("skip_delay_ms")
        val ADS_SKIPPED_COUNT = intPreferencesKey("ads_skipped_count")
        val ADS_MUTED_COUNT = intPreferencesKey("ads_muted_count")
        val SHORTS_BLOCKED_COUNT = intPreferencesKey("shorts_blocked_count")
        val ESTIMATED_SECONDS_SAVED = longPreferencesKey("estimated_seconds_saved")
    }

    val settingsFlow: Flow<AppSettings> = context.adSkipperDataStore.data.map { prefs ->
        AppSettings(
            masterEnabled = prefs[Keys.MASTER_ENABLED] ?: true,
            muteAdsEnabled = prefs[Keys.MUTE_ADS_ENABLED] ?: true,
            autoSkipEnabled = prefs[Keys.AUTO_SKIP_ENABLED] ?: true,
            noShortsEnabled = prefs[Keys.NO_SHORTS_ENABLED] ?: false,
            shortsAutoSwipeEnabled = prefs[Keys.SHORTS_AUTO_SWIPE_ENABLED] ?: false,
            skipDelayMs = (prefs[Keys.SKIP_DELAY_MS] ?: 200L).coerceIn(0L, 2000L),
            adsSkippedCount = prefs[Keys.ADS_SKIPPED_COUNT] ?: 0,
            adsMutedCount = prefs[Keys.ADS_MUTED_COUNT] ?: 0,
            shortsBlockedCount = prefs[Keys.SHORTS_BLOCKED_COUNT] ?: 0,
            estimatedSecondsSaved = prefs[Keys.ESTIMATED_SECONDS_SAVED] ?: 0L
        )
    }

    suspend fun setMasterEnabled(enabled: Boolean) {
        context.adSkipperDataStore.edit { it[Keys.MASTER_ENABLED] = enabled }
    }

    suspend fun setMuteAdsEnabled(enabled: Boolean) {
        context.adSkipperDataStore.edit { it[Keys.MUTE_ADS_ENABLED] = enabled }
    }

    suspend fun setAutoSkipEnabled(enabled: Boolean) {
        context.adSkipperDataStore.edit { it[Keys.AUTO_SKIP_ENABLED] = enabled }
    }

    suspend fun setNoShortsEnabled(enabled: Boolean) {
        context.adSkipperDataStore.edit { it[Keys.NO_SHORTS_ENABLED] = enabled }
    }

    suspend fun setShortsAutoSwipeEnabled(enabled: Boolean) {
        context.adSkipperDataStore.edit { it[Keys.SHORTS_AUTO_SWIPE_ENABLED] = enabled }
    }

    suspend fun setSkipDelayMs(delayMs: Long) {
        context.adSkipperDataStore.edit {
            it[Keys.SKIP_DELAY_MS] = delayMs.coerceIn(0L, 2000L)
        }
    }

    suspend fun incrementAdsSkipped(estimatedSeconds: Int) {
        context.adSkipperDataStore.edit { prefs ->
            prefs[Keys.ADS_SKIPPED_COUNT] = (prefs[Keys.ADS_SKIPPED_COUNT] ?: 0) + 1
            prefs[Keys.ESTIMATED_SECONDS_SAVED] =
                (prefs[Keys.ESTIMATED_SECONDS_SAVED] ?: 0L) + estimatedSeconds.toLong()
        }
    }

    suspend fun incrementAdsMuted() {
        context.adSkipperDataStore.edit { prefs ->
            prefs[Keys.ADS_MUTED_COUNT] = (prefs[Keys.ADS_MUTED_COUNT] ?: 0) + 1
        }
    }

    suspend fun incrementShortsBlocked() {
        context.adSkipperDataStore.edit { prefs ->
            prefs[Keys.SHORTS_BLOCKED_COUNT] = (prefs[Keys.SHORTS_BLOCKED_COUNT] ?: 0) + 1
        }
    }

    suspend fun resetStats() {
        context.adSkipperDataStore.edit { prefs ->
            prefs[Keys.ADS_SKIPPED_COUNT] = 0
            prefs[Keys.ADS_MUTED_COUNT] = 0
            prefs[Keys.SHORTS_BLOCKED_COUNT] = 0
            prefs[Keys.ESTIMATED_SECONDS_SAVED] = 0L
        }
    }
}
