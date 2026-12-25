package com.nebulatech.lumi.core

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

/**
 * Lightweight SharedPreferences-backed store for UI preferences (theme mode, preferred BBT unit).
 */
object AppPreferences {
    private const val PREFS_NAME = "lumi_app_prefs"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_TEMP_UNIT = "preferred_temp_unit"

    private val _themeModeFlow = MutableStateFlow(ThemeMode.SYSTEM)
    val themeModeFlow: StateFlow<ThemeMode> = _themeModeFlow.asStateFlow()

    private val _temperatureUnitFlow = MutableStateFlow("F")
    val temperatureUnitFlow: StateFlow<String> = _temperatureUnitFlow.asStateFlow()

    fun init(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val rawTheme = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        _themeModeFlow.value = runCatching { ThemeMode.valueOf(rawTheme ?: ThemeMode.SYSTEM.name) }
            .getOrDefault(ThemeMode.SYSTEM)
        val rawUnit = prefs.getString(KEY_TEMP_UNIT, "F")
        _temperatureUnitFlow.value = if (rawUnit.equals("C", ignoreCase = true)) "C" else "F"
    }

    fun setThemeMode(context: Context, mode: ThemeMode) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
        _themeModeFlow.value = mode
    }

    fun setTemperatureUnit(context: Context, unit: String) {
        val normalized = if (unit.equals("C", ignoreCase = true)) "C" else "F"
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_TEMP_UNIT, normalized).apply()
        _temperatureUnitFlow.value = normalized
    }
}
