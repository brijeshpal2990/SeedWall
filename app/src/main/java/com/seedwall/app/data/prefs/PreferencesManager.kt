package com.seedwall.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.seedwall.app.domain.model.AutoMode
import com.seedwall.app.domain.model.AutoPool
import com.seedwall.app.domain.model.ExportFormat
import com.seedwall.app.domain.model.M3ePaletteTheme
import com.seedwall.app.domain.model.NavBarStyle
import com.seedwall.app.domain.model.ThemeMode
import com.seedwall.app.domain.model.WallpaperTarget
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.seedWallPrefs: DataStore<Preferences> by preferencesDataStore(name = "seedwall_prefs")

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val paletteTheme: M3ePaletteTheme = M3ePaletteTheme.CLAY,
    val navBarStyle: NavBarStyle = NavBarStyle.EDGE_CUTOUT,
    val compactGrid: Boolean = false,
    val languageCode: String = "en",
    val onboardingDone: Boolean = false,
    val launchAnimEnabled: Boolean = true,
    /** null = follow auto-detected hardware tier; true/false = explicit user override */
    val blurUserOverride: Boolean? = null,
    val blurWarningAccepted: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val soundsEnabled: Boolean = false,
    val exportFormat: ExportFormat = ExportFormat.PNG,
    val autoEnabled: Boolean = false,
    val autoIntervalHours: Int = 2,
    val autoTarget: WallpaperTarget = WallpaperTarget.BOTH,
    val autoPool: AutoPool = AutoPool.RANDOM,
    val autoCollectionId: String? = null,
    val autoMode: AutoMode = AutoMode.STATIC,
    val autoLastRunAt: Long = 0L,
    val autoNextRunAt: Long = 0L,
    val autoPreviousRecipeJson: String? = null,
    val activeRecipeJson: String? = null,
    val oemLockBlockedDetected: Boolean = false,
    val edgeBlurEnabled: Boolean = true
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val THEME = stringPreferencesKey("theme_mode")
        val PALETTE_THEME = stringPreferencesKey("palette_theme")
        val NAV_BAR_STYLE = stringPreferencesKey("nav_bar_style")
        val COMPACT_GRID = booleanPreferencesKey("compact_grid")
        val LANG = stringPreferencesKey("language_code")
        val ONBOARDING = booleanPreferencesKey("onboarding_done")
        val LAUNCH_ANIM = booleanPreferencesKey("launch_anim_enabled")
        val BLUR_OVERRIDE_SET = booleanPreferencesKey("blur_user_override_set")
        val BLUR_OVERRIDE_VALUE = booleanPreferencesKey("blur_user_override_value")
        val BLUR_WARNING_ACCEPTED = booleanPreferencesKey("blur_warning_accepted")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val SOUNDS = booleanPreferencesKey("sounds_enabled")
        val EXPORT_FORMAT = stringPreferencesKey("export_format")
        val AUTO_ENABLED = booleanPreferencesKey("auto_enabled")
        val AUTO_INTERVAL_H = intPreferencesKey("auto_interval_hours")
        val AUTO_TARGET = stringPreferencesKey("auto_target")
        val AUTO_POOL = stringPreferencesKey("auto_pool")
        val AUTO_COLLECTION_ID = stringPreferencesKey("auto_collection_id")
        val AUTO_MODE = stringPreferencesKey("auto_mode")
        val AUTO_LAST_RUN = longPreferencesKey("auto_last_run_at")
        val AUTO_NEXT_RUN = longPreferencesKey("auto_next_run_at")
        val AUTO_PREV_RECIPE = stringPreferencesKey("auto_previous_recipe_json")
        val ACTIVE_RECIPE = stringPreferencesKey("active_recipe_json")
        val OEM_LOCK_BLOCKED = booleanPreferencesKey("oem_lock_blocked_detected")
        val EDGE_BLUR = booleanPreferencesKey("edge_blur_enabled")
    }

    val prefsFlow: Flow<UserPreferences> = context.seedWallPrefs.data.map { p ->
        UserPreferences(
            themeMode = runCatching { ThemeMode.valueOf(p[Keys.THEME] ?: "SYSTEM") }.getOrDefault(ThemeMode.SYSTEM),
            paletteTheme = runCatching { M3ePaletteTheme.valueOf(p[Keys.PALETTE_THEME] ?: "CLAY") }.getOrDefault(M3ePaletteTheme.CLAY),
            navBarStyle = NavBarStyle.fromStored(p[Keys.NAV_BAR_STYLE]),
            compactGrid = p[Keys.COMPACT_GRID] ?: false,
            languageCode = p[Keys.LANG] ?: "en",
            onboardingDone = p[Keys.ONBOARDING] ?: false,
            launchAnimEnabled = p[Keys.LAUNCH_ANIM] ?: true,
            blurUserOverride = if (p[Keys.BLUR_OVERRIDE_SET] == true) (p[Keys.BLUR_OVERRIDE_VALUE] ?: false) else null,
            blurWarningAccepted = p[Keys.BLUR_WARNING_ACCEPTED] ?: false,
            hapticsEnabled = p[Keys.HAPTICS] ?: true,
            soundsEnabled = p[Keys.SOUNDS] ?: false,
            exportFormat = runCatching { ExportFormat.valueOf(p[Keys.EXPORT_FORMAT] ?: "PNG") }.getOrDefault(ExportFormat.PNG),
            autoEnabled = p[Keys.AUTO_ENABLED] ?: false,
            autoIntervalHours = (p[Keys.AUTO_INTERVAL_H] ?: 2).coerceIn(1, 24),
            autoTarget = runCatching { WallpaperTarget.valueOf(p[Keys.AUTO_TARGET] ?: "BOTH") }.getOrDefault(WallpaperTarget.BOTH),
            autoPool = runCatching { AutoPool.valueOf(p[Keys.AUTO_POOL] ?: "RANDOM") }.getOrDefault(AutoPool.RANDOM),
            autoCollectionId = p[Keys.AUTO_COLLECTION_ID]?.takeIf { it.isNotBlank() },
            autoMode = runCatching { AutoMode.valueOf(p[Keys.AUTO_MODE] ?: "STATIC") }.getOrDefault(AutoMode.STATIC),
            autoLastRunAt = p[Keys.AUTO_LAST_RUN] ?: 0L,
            autoNextRunAt = p[Keys.AUTO_NEXT_RUN] ?: 0L,
            autoPreviousRecipeJson = p[Keys.AUTO_PREV_RECIPE]?.takeIf { it.isNotBlank() },
            activeRecipeJson = p[Keys.ACTIVE_RECIPE]?.takeIf { it.isNotBlank() },
            oemLockBlockedDetected = p[Keys.OEM_LOCK_BLOCKED] ?: false,
            edgeBlurEnabled = p[Keys.EDGE_BLUR] ?: true
        )
    }

    suspend fun getSnapshot(): UserPreferences = prefsFlow.first()

    suspend fun setTheme(mode: ThemeMode) = context.seedWallPrefs.edit { it[Keys.THEME] = mode.name }
    suspend fun setPaletteTheme(palette: M3ePaletteTheme) = context.seedWallPrefs.edit { it[Keys.PALETTE_THEME] = palette.name }
    suspend fun setNavBarStyle(style: NavBarStyle) = context.seedWallPrefs.edit { it[Keys.NAV_BAR_STYLE] = style.name }
    suspend fun setCompactGrid(compact: Boolean) = context.seedWallPrefs.edit { it[Keys.COMPACT_GRID] = compact }
    suspend fun setLanguage(code: String) = context.seedWallPrefs.edit { it[Keys.LANG] = code }
    suspend fun setOnboardingDone(done: Boolean) = context.seedWallPrefs.edit { it[Keys.ONBOARDING] = done }
    suspend fun setLaunchAnim(enabled: Boolean) = context.seedWallPrefs.edit { it[Keys.LAUNCH_ANIM] = enabled }
    suspend fun setHaptics(enabled: Boolean) = context.seedWallPrefs.edit { it[Keys.HAPTICS] = enabled }
    suspend fun setSounds(enabled: Boolean) = context.seedWallPrefs.edit { it[Keys.SOUNDS] = enabled }
    suspend fun setExportFormat(fmt: ExportFormat) = context.seedWallPrefs.edit { it[Keys.EXPORT_FORMAT] = fmt.name }
    suspend fun setEdgeBlur(enabled: Boolean) = context.seedWallPrefs.edit { it[Keys.EDGE_BLUR] = enabled }

    suspend fun setBlurOverride(enabled: Boolean, warningAccepted: Boolean = false) = context.seedWallPrefs.edit {
        it[Keys.BLUR_OVERRIDE_SET] = true
        it[Keys.BLUR_OVERRIDE_VALUE] = enabled
        if (warningAccepted) it[Keys.BLUR_WARNING_ACCEPTED] = true
    }

    suspend fun updateAutoConfig(
        enabled: Boolean? = null,
        intervalHours: Int? = null,
        target: WallpaperTarget? = null,
        pool: AutoPool? = null,
        collectionId: String? = null,
        mode: AutoMode? = null,
        clearCollectionId: Boolean = false
    ) = context.seedWallPrefs.edit {
        enabled?.let { v -> it[Keys.AUTO_ENABLED] = v }
        intervalHours?.let { v -> it[Keys.AUTO_INTERVAL_H] = v.coerceIn(1, 24) }
        target?.let { v -> it[Keys.AUTO_TARGET] = v.name }
        pool?.let { v -> it[Keys.AUTO_POOL] = v.name }
        if (clearCollectionId) {
            it.remove(Keys.AUTO_COLLECTION_ID)
        } else if (collectionId != null) {
            it[Keys.AUTO_COLLECTION_ID] = collectionId
        }
        mode?.let { v -> it[Keys.AUTO_MODE] = v.name }
    }

    suspend fun recordAutoRun(
        now: Long,
        nextRunAt: Long,
        previousRecipeJson: String?,
        newRecipeJson: String
    ) = context.seedWallPrefs.edit {
        it[Keys.AUTO_LAST_RUN] = now
        it[Keys.AUTO_NEXT_RUN] = nextRunAt
        if (!previousRecipeJson.isNullOrBlank()) {
            it[Keys.AUTO_PREV_RECIPE] = previousRecipeJson
        }
        it[Keys.ACTIVE_RECIPE] = newRecipeJson
    }

    suspend fun setActiveRecipe(recipeJson: String, savePrevious: Boolean = true) = context.seedWallPrefs.edit {
        val current = it[Keys.ACTIVE_RECIPE]
        if (savePrevious && !current.isNullOrBlank() && current != recipeJson) {
            it[Keys.AUTO_PREV_RECIPE] = current
        }
        it[Keys.ACTIVE_RECIPE] = recipeJson
    }

    suspend fun setNextRunAt(nextRunAt: Long) = context.seedWallPrefs.edit {
        it[Keys.AUTO_NEXT_RUN] = nextRunAt
    }

    suspend fun setOemLockBlocked(blocked: Boolean) = context.seedWallPrefs.edit {
        it[Keys.OEM_LOCK_BLOCKED] = blocked
    }
}
