package com.example.data

import android.content.Context
import com.example.i18n.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemePreference {
    SYSTEM,
    LIGHT,
    DARK;

    companion object {
        fun fromRaw(raw: String?): ThemePreference =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

data class AppPreferences(
    val language: AppLanguage = AppLanguage.TR,
    val theme: ThemePreference = ThemePreference.SYSTEM,
    val onboardingCompleted: Boolean = false,
    val guestMode: Boolean = false,
)

class AppPreferencesManager(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(readPrefs())
    val state: StateFlow<AppPreferences> = _state.asStateFlow()

    private fun readPrefs(): AppPreferences = AppPreferences(
        language = AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, AppLanguage.TR.code)),
        theme = ThemePreference.fromRaw(prefs.getString(KEY_THEME, ThemePreference.SYSTEM.name)),
        onboardingCompleted = prefs.getBoolean(KEY_ONBOARDING_DONE, false),
        guestMode = prefs.getBoolean(KEY_GUEST_MODE, false),
    )

    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.code).apply()
        _state.value = _state.value.copy(language = language)
    }

    fun setTheme(theme: ThemePreference) {
        prefs.edit().putString(KEY_THEME, theme.name).apply()
        _state.value = _state.value.copy(theme = theme)
    }

    fun enterGuestMode() {
        prefs.edit()
            .putBoolean(KEY_ONBOARDING_DONE, true)
            .putBoolean(KEY_GUEST_MODE, true)
            .apply()
        _state.value = _state.value.copy(onboardingCompleted = true, guestMode = true)
    }

    fun enterCloudMode() {
        prefs.edit()
            .putBoolean(KEY_ONBOARDING_DONE, true)
            .putBoolean(KEY_GUEST_MODE, false)
            .apply()
        _state.value = _state.value.copy(onboardingCompleted = true, guestMode = false)
    }

    fun reopenOnboarding() {
        prefs.edit()
            .putBoolean(KEY_ONBOARDING_DONE, false)
            .apply()
        _state.value = _state.value.copy(onboardingCompleted = false)
    }

    companion object {
        private const val PREFS_NAME = "abonem_app_prefs"
        private const val KEY_LANGUAGE = "app_language"
        private const val KEY_THEME = "app_theme"
        private const val KEY_ONBOARDING_DONE = "onboarding_completed"
        private const val KEY_GUEST_MODE = "guest_mode"

        fun readLanguage(context: Context): AppLanguage {
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, AppLanguage.TR.code))
        }
    }
}
