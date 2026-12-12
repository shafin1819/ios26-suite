package com.ios26.suite.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.IOException

data class SuiteSettings(
    val theme: String = "dark",
    val tintColor: Int = 0xFF0A84FF.toInt(),
    val glassBlur: Float = 0.6f,
    val wallpaperIndex: Int = 0,
    val wallpaperVersion: Int = 0,
    val lockEnabled: Boolean = true,
    val aodEnabled: Boolean = true,
    val aodNotifications: Boolean = true,
    val aodTimeoutMin: Int = 10,
    val clockFont: String = "default",
    val clockWeight: Int = 700,
    val clockGradient: Boolean = true,
    val clockColorStart: Int = 0xFFFFFFFF.toInt(),
    val clockColorEnd: Int = 0xFF9EC8FF.toInt(),
    val clockDepth: Boolean = true,
    val passcodeLength: Int = 4,
    val useBiometric: Boolean = true,
    val fpVariant: String = "ripple",
    val fpX: Float = 0.5f,
    val fpY: Float = 0.86f,
    val fpSizeDp: Float = 64f,
    val islandEnabled: Boolean = true,
    val islandXDp: Float = 0f,
    val islandYDp: Float = 10f,
    val islandWidthDp: Float = 120f,
    val islandHeightDp: Float = 34f,
    val islandRadiusDp: Float = 17f,
    val swipeUpLock: Boolean = true,
    val lockZoneMode: String = "empty",
    val lockZoneHeightDp: Float = 120f,
    val edgeTriggers: Boolean = true,
    val panelSensitivity: Float = 1f,
    val navGestures: Boolean = true,
    val gridCols: Int = 4,
    val gridRows: Int = 6,
    val iconSizeDp: Float = 60f,
    val showLabels: Boolean = true,
    val iconShape: String = "squircle",
    val tintedIcons: Boolean = false,
)

private val Context.suiteDataStore: DataStore<Preferences> by preferencesDataStore(name = "suite")

object K {
    val THEME = stringPreferencesKey("theme")
    val TINT_COLOR = intPreferencesKey("tint_color")
    val GLASS_BLUR = floatPreferencesKey("glass_blur")
    val WALLPAPER_INDEX = intPreferencesKey("wallpaper_index")
    val WALLPAPER_VERSION = intPreferencesKey("wallpaper_version")
    val LOCK_ENABLED = booleanPreferencesKey("lock_enabled")
    val AOD_ENABLED = booleanPreferencesKey("aod_enabled")
    val AOD_NOTIFICATIONS = booleanPreferencesKey("aod_notifications")
    val AOD_TIMEOUT_MIN = intPreferencesKey("aod_timeout_min")
    val CLOCK_FONT = stringPreferencesKey("clock_font")
    val CLOCK_WEIGHT = intPreferencesKey("clock_weight")
    val CLOCK_GRADIENT = booleanPreferencesKey("clock_gradient")
    val CLOCK_COLOR_START = intPreferencesKey("clock_color_start")
    val CLOCK_COLOR_END = intPreferencesKey("clock_color_end")
    val CLOCK_DEPTH = booleanPreferencesKey("clock_depth")
    val PASSCODE_LENGTH = intPreferencesKey("passcode_length")
    val USE_BIOMETRIC = booleanPreferencesKey("use_biometric")
    val FP_VARIANT = stringPreferencesKey("fp_variant")
    val FP_X = floatPreferencesKey("fp_x")
    val FP_Y = floatPreferencesKey("fp_y")
    val FP_SIZE = floatPreferencesKey("fp_size")
    val ISLAND_ENABLED = booleanPreferencesKey("island_enabled")
    val ISLAND_X = floatPreferencesKey("island_x")
    val ISLAND_Y = floatPreferencesKey("island_y")
    val ISLAND_W = floatPreferencesKey("island_w")
    val ISLAND_H = floatPreferencesKey("island_h")
    val ISLAND_R = floatPreferencesKey("island_r")
    val SWIPE_UP_LOCK = booleanPreferencesKey("swipe_up_lock")
    val LOCK_ZONE_MODE = stringPreferencesKey("lock_zone_mode")
    val LOCK_ZONE_HEIGHT = floatPreferencesKey("lock_zone_height")
    val EDGE_TRIGGERS = booleanPreferencesKey("edge_triggers")
    val PANEL_SENSITIVITY = floatPreferencesKey("panel_sensitivity")
    val NAV_GESTURES = booleanPreferencesKey("nav_gestures")
    val GRID_COLS = intPreferencesKey("grid_cols")
    val GRID_ROWS = intPreferencesKey("grid_rows")
    val ICON_SIZE = floatPreferencesKey("icon_size")
    val SHOW_LABELS = booleanPreferencesKey("show_labels")
    val ICON_SHAPE = stringPreferencesKey("icon_shape")
    val TINTED_ICONS = booleanPreferencesKey("tinted_icons")
}

private fun Preferences.toSettings(): SuiteSettings {
    val d = SuiteSettings()
    return SuiteSettings(
        theme = this[K.THEME] ?: d.theme,
        tintColor = this[K.TINT_COLOR] ?: d.tintColor,
        glassBlur = this[K.GLASS_BLUR] ?: d.glassBlur,
        wallpaperIndex = this[K.WALLPAPER_INDEX] ?: d.wallpaperIndex,
        wallpaperVersion = this[K.WALLPAPER_VERSION] ?: d.wallpaperVersion,
        lockEnabled = this[K.LOCK_ENABLED] ?: d.lockEnabled,
        aodEnabled = this[K.AOD_ENABLED] ?: d.aodEnabled,
        aodNotifications = this[K.AOD_NOTIFICATIONS] ?: d.aodNotifications,
        aodTimeoutMin = this[K.AOD_TIMEOUT_MIN] ?: d.aodTimeoutMin,
        clockFont = this[K.CLOCK_FONT] ?: d.clockFont,
        clockWeight = this[K.CLOCK_WEIGHT] ?: d.clockWeight,
        clockGradient = this[K.CLOCK_GRADIENT] ?: d.clockGradient,
        clockColorStart = this[K.CLOCK_COLOR_START] ?: d.clockColorStart,
        clockColorEnd = this[K.CLOCK_COLOR_END] ?: d.clockColorEnd,
        clockDepth = this[K.CLOCK_DEPTH] ?: d.clockDepth,
        passcodeLength = this[K.PASSCODE_LENGTH] ?: d.passcodeLength,
        useBiometric = this[K.USE_BIOMETRIC] ?: d.useBiometric,
        fpVariant = this[K.FP_VARIANT] ?: d.fpVariant,
        fpX = this[K.FP_X] ?: d.fpX,
        fpY = this[K.FP_Y] ?: d.fpY,
        fpSizeDp = this[K.FP_SIZE] ?: d.fpSizeDp,
        islandEnabled = this[K.ISLAND_ENABLED] ?: d.islandEnabled,
        islandXDp = this[K.ISLAND_X] ?: d.islandXDp,
        islandYDp = this[K.ISLAND_Y] ?: d.islandYDp,
        islandWidthDp = this[K.ISLAND_W] ?: d.islandWidthDp,
        islandHeightDp = this[K.ISLAND_H] ?: d.islandHeightDp,
        islandRadiusDp = this[K.ISLAND_R] ?: d.islandRadiusDp,
        swipeUpLock = this[K.SWIPE_UP_LOCK] ?: d.swipeUpLock,
        lockZoneMode = this[K.LOCK_ZONE_MODE] ?: d.lockZoneMode,
        lockZoneHeightDp = this[K.LOCK_ZONE_HEIGHT] ?: d.lockZoneHeightDp,
        edgeTriggers = this[K.EDGE_TRIGGERS] ?: d.edgeTriggers,
        panelSensitivity = this[K.PANEL_SENSITIVITY] ?: d.panelSensitivity,
        navGestures = this[K.NAV_GESTURES] ?: d.navGestures,
        gridCols = this[K.GRID_COLS] ?: d.gridCols,
        gridRows = this[K.GRID_ROWS] ?: d.gridRows,
        iconSizeDp = this[K.ICON_SIZE] ?: d.iconSizeDp,
        showLabels = this[K.SHOW_LABELS] ?: d.showLabels,
        iconShape = this[K.ICON_SHAPE] ?: d.iconShape,
        tintedIcons = this[K.TINTED_ICONS] ?: d.tintedIcons,
    )
}

object SuiteStore {
    private lateinit var appContext: Context
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    lateinit var settings: StateFlow<SuiteSettings>
        private set

    fun init(context: Context) {
        if (::appContext.isInitialized) return
        appContext = context.applicationContext
        settings = appContext.suiteDataStore.data
            .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
            .map { it.toSettings() }
            .stateIn(scope, SharingStarted.Eagerly, SuiteSettings())
    }

    fun <T> set(key: Preferences.Key<T>, value: T) {
        scope.launch { appContext.suiteDataStore.edit { it[key] = value } }
    }

    fun resetIsland() {
        val d = SuiteSettings()
        scope.launch {
            appContext.suiteDataStore.edit {
                it[K.ISLAND_X] = d.islandXDp
                it[K.ISLAND_Y] = d.islandYDp
                it[K.ISLAND_W] = d.islandWidthDp
                it[K.ISLAND_H] = d.islandHeightDp
                it[K.ISLAND_R] = d.islandRadiusDp
            }
        }
    }
}
