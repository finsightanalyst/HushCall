package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.data.local.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class ShieldSettings(
    val masterShieldEnabled: Boolean = true,
    val dismissOverlaysEnabled: Boolean = true,
    val silenceNotificationsEnabled: Boolean = true,
    val autoBackFallbackEnabled: Boolean = true,
    val respectAllowlist: Boolean = true,
    val hapticFeedbackOnIntercept: Boolean = false,
    val preRingBlock140Enabled: Boolean = false,
    val preRingBlock160Enabled: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accessibilityDisclosureAccepted: Boolean = false
)

class PreferencesManager(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<ShieldSettings> = _settings.asStateFlow()

    private fun load(): ShieldSettings {
        val theme = if (prefs.getBoolean(KEY_THEME_EXPLICIT, false)) {
            val themeStr = prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name
            runCatching { ThemeMode.valueOf(themeStr) }.getOrDefault(ThemeMode.SYSTEM)
        } else {
            ThemeMode.SYSTEM
        }
        return ShieldSettings(
            masterShieldEnabled = prefs.getBoolean(KEY_MASTER, true),
            dismissOverlaysEnabled = prefs.getBoolean(KEY_OVERLAYS, true),
            silenceNotificationsEnabled = prefs.getBoolean(KEY_NOTIFICATIONS, true),
            autoBackFallbackEnabled = prefs.getBoolean(KEY_BACK_FALLBACK, true),
            respectAllowlist = prefs.getBoolean(KEY_ALLOWLIST, true),
            hapticFeedbackOnIntercept = prefs.getBoolean(KEY_HAPTIC, false),
            preRingBlock140Enabled = prefs.getBoolean(KEY_BLOCK_140, false),
            preRingBlock160Enabled = prefs.getBoolean(KEY_BLOCK_160, false),
            themeMode = theme,
            accessibilityDisclosureAccepted = prefs.getBoolean(KEY_DISCLOSURE, false)
        )
    }

    fun update(explicitThemeChange: Boolean = false, transform: (ShieldSettings) -> ShieldSettings) {
        val next = transform(_settings.value)
        prefs.edit()
            .putBoolean(KEY_MASTER, next.masterShieldEnabled)
            .putBoolean(KEY_OVERLAYS, next.dismissOverlaysEnabled)
            .putBoolean(KEY_NOTIFICATIONS, next.silenceNotificationsEnabled)
            .putBoolean(KEY_BACK_FALLBACK, next.autoBackFallbackEnabled)
            .putBoolean(KEY_ALLOWLIST, next.respectAllowlist)
            .putBoolean(KEY_HAPTIC, next.hapticFeedbackOnIntercept)
            .putBoolean(KEY_BLOCK_140, next.preRingBlock140Enabled)
            .putBoolean(KEY_BLOCK_160, next.preRingBlock160Enabled)
            .putString(KEY_THEME, next.themeMode.name)
            .apply {
                if (explicitThemeChange) {
                    putBoolean(KEY_THEME_EXPLICIT, true)
                }
            }
            .putBoolean(KEY_DISCLOSURE, next.accessibilityDisclosureAccepted)
            .apply()
        _settings.update { next }
    }

    companion object {
        private const val PREFS_NAME = "hushcall_settings"
        private const val KEY_MASTER = "master_shield"
        private const val KEY_OVERLAYS = "dismiss_overlays"
        private const val KEY_NOTIFICATIONS = "silence_notifications"
        private const val KEY_BACK_FALLBACK = "back_fallback"
        private const val KEY_ALLOWLIST = "respect_allowlist"
        private const val KEY_HAPTIC = "haptic_feedback"
        private const val KEY_BLOCK_140 = "pre_ring_140"
        private const val KEY_BLOCK_160 = "pre_ring_160"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_THEME_EXPLICIT = "theme_mode_explicit"
        private const val KEY_DISCLOSURE = "accessibility_disclosure"
    }
}
