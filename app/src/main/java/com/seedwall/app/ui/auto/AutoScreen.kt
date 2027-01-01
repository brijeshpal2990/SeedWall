package com.seedwall.app.ui.auto

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seedwall.app.automation.BatteryHealthChecker
import com.seedwall.app.automation.BatteryHealthStatus
import com.seedwall.app.automation.SeedWallLiveService
import com.seedwall.app.data.db.CollectionEntity
import com.seedwall.app.data.db.SeedHistoryEntity
import com.seedwall.app.data.prefs.UserPreferences
import com.seedwall.app.data.recipes.StarterRecipes
import com.seedwall.app.domain.model.AutoMode
import com.seedwall.app.domain.model.AutoPool
import com.seedwall.app.domain.model.WallpaperRecipe
import com.seedwall.app.domain.model.WallpaperTarget
import com.seedwall.app.domain.seed.SeedCodec
import com.seedwall.app.i18n.AppStrings
import com.seedwall.app.ui.components.MatteCard
import com.seedwall.app.ui.components.MatteChip
import com.seedwall.app.ui.components.StatusPill
import com.seedwall.app.ui.components.WallpaperThumbnail
import com.seedwall.app.ui.theme.LocalMattePalette
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AutoScreen(
    prefs: UserPreferences,
    battery: BatteryHealthStatus,
    collections: List<CollectionEntity>,
    autoLogs: List<SeedHistoryEntity>,
    strings: AppStrings,
    onSetInterval: (enabled: Boolean, hours: Int) -> Unit,
    onSetTarget: (WallpaperTarget) -> Unit,
    onSetPool: (AutoPool, String?) -> Unit,
    onSetMode: (AutoMode) -> Unit,
    onChangeNow: () -> Unit,
    onUndoLast: () -> Unit,
    onRestoreRecipe: (WallpaperRecipe) -> Unit
) {
    val p = LocalMattePalette.current
    val context = LocalContext.current
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(prefs.autoEnabled, prefs.autoNextRunAt) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val remainingMs = (prefs.autoNextRunAt - nowMillis).coerceAtLeast(0L)
    val hh = (remainingMs / 3_600_000L)
    val mm = (remainingMs % 3_600_000L) / 60_000L
    val ss = (remainingMs % 60_000L) / 1000L
    val countdownText = if (prefs.autoEnabled) String.format(Locale.US, "%02d:%02d:%02d", hh, mm, ss) else "--:--:--"

    val activeRecipe = remember(prefs.activeRecipeJson) {
        prefs.activeRecipeJson?.let { SeedCodec.fromJson(it) } ?: StarterRecipes.buildAll().first()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(p.bgCanvas)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = strings.autoTitle,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = p.inkPrimary,
            modifier = Modifier.padding(top = 4.dp)
        )

        // Hero Status Card with rolling tabular countdown
        MatteCard(cornerRadius = 20.dp) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                        when {
                            !prefs.autoEnabled -> StatusPill(strings.statusPaused, Icons.Rounded.PauseCircle, p.inkSecondary)
                            !battery.isHealthyForHourly -> StatusPill(strings.statusBatteryLimited, Icons.Rounded.BatteryAlert, p.statusWarning)
                            else -> StatusPill(strings.statusActive, Icons.Rounded.CheckCircle, p.statusActive)
                        }
                        Text(strings.nextChange, style = MaterialTheme.typography.bodySmall, color = p.inkSecondary)
                        Text(
                            text = countdownText,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontSize = 32.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = p.inkPrimary
                        )
                    }
                    WallpaperThumbnail(
                        recipe = activeRecipe,
                        widthPx = 200,
                        heightPx = 320,
                        modifier = Modifier
                            .width(74.dp)
                            .height(118.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onChangeNow,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.accentPrimary, contentColor = p.onAccentPrimary)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.changeNow, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onUndoLast,
                        enabled = !prefs.autoPreviousRecipeJson.isNullOrBlank(),
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, p.borderHairline)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = null, tint = p.inkPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.undoLastChange, color = p.inkPrimary, maxLines = 1)
                    }
                }
            }
        }

        // OEM Lock-screen honest fallback warning (only when detected!)
        if (prefs.oemLockBlockedDetected) {
            MatteCard(cornerRadius = 16.dp) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = p.statusWarning)
                    Text(strings.oemLockBlockedMsg, style = MaterialTheme.typography.bodySmall, color = p.inkPrimary)
                }
            }
        }

        // Interval Selector (Off, 1h, 2h, 3h, 4h, 6h, 12h, Daily)
        MatteCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.intervalLabel, style = MaterialTheme.typography.titleMedium, color = p.inkPrimary)
                val intervals = listOf(0, 1, 2, 3, 4, 6, 12, 24)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(intervals) { h ->
                        val selected = if (h == 0) !prefs.autoEnabled else (prefs.autoEnabled && prefs.autoIntervalHours == h)
                        val lbl = when (h) {
                            0 -> strings.off
                            24 -> strings.daily
                            else -> "${h}h"
                        }
                        MatteChip(
                            label = lbl,
                            selected = selected,
                            onClick = { onSetInterval(h > 0, if (h == 0) prefs.autoIntervalHours else h) }
                        )
                    }
                }
            }
        }

        // Target Screen
        MatteCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.targetLabel, style = MaterialTheme.typography.titleMedium, color = p.inkPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WallpaperTarget.entries.forEach { t ->
                        val lbl = when (t) {
                            WallpaperTarget.HOME -> strings.homeScreen
                            WallpaperTarget.LOCK -> strings.lockScreen
                            WallpaperTarget.BOTH -> strings.bothScreens
                        }
                        MatteChip(label = lbl, selected = prefs.autoTarget == t, onClick = { onSetTarget(t) }, modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // Source Pool
        MatteCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.sourcePoolLabel, style = MaterialTheme.typography.titleMedium, color = p.inkPrimary)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AutoPool.entries) { pool ->
                        MatteChip(
                            label = pool.label,
                            selected = prefs.autoPool == pool,
                            onClick = { onSetPool(pool, collections.firstOrNull()?.id) }
                        )
                    }
                }
                if (prefs.autoPool == AutoPool.COLLECTION && collections.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(collections) { col ->
                            MatteChip(
                                label = col.name,
                                selected = prefs.autoCollectionId == col.id,
                                onClick = { onSetPool(AutoPool.COLLECTION, col.id) }
                            )
                        }
                    }
                }
            }
        }

        // Engine Mode (Static 4K recommended vs optional Live Wallpaper Service)
        MatteCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.engineModeLabel, style = MaterialTheme.typography.titleMedium, color = p.inkPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AutoMode.entries.forEach { m ->
                        MatteChip(
                            label = m.label,
                            selected = prefs.autoMode == m,
                            onClick = { onSetMode(m) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Text(
                    text = if (prefs.autoMode == AutoMode.STATIC) strings.staticModeNote else strings.liveModeNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = p.inkSecondary
                )
                if (prefs.autoMode == AutoMode.LIVE) {
                    OutlinedButton(
                        onClick = { SeedWallLiveService.launchLiveWallpaperPicker(context) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, p.borderHairline)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = p.inkPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.setLiveWallpaper, color = p.inkPrimary)
                    }
                }
            }
        }

        // Honest Background Battery Health Card
        MatteCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.batteryHealthTitle, style = MaterialTheme.typography.titleMedium, color = p.inkPrimary)
                    StatusPill(
                        text = if (battery.isHealthyForHourly) strings.statusActive else strings.statusBatteryLimited,
                        icon = if (battery.isHealthyForHourly) Icons.Rounded.CheckCircle else Icons.Rounded.BatteryAlert,
                        color = if (battery.isHealthyForHourly) p.statusActive else p.statusWarning
                    )
                }
                Text(
                    text = if (battery.isHealthyForHourly) strings.batteryHealthy else strings.batteryRestricted,
                    style = MaterialTheme.typography.bodySmall,
                    color = p.inkSecondary
                )
                if (!battery.isHealthyForHourly) {
                    OutlinedButton(
                        onClick = { BatteryHealthChecker.openBatteryOptimizationSettings(context) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, p.borderHairline)
                    ) {
                        Text(strings.fixSettings, color = p.inkPrimary)
                    }
                }
            }
        }

        // Recent Auto Log
        MatteCard {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.History, contentDescription = null, tint = p.inkPrimary, modifier = Modifier.size(18.dp))
                    Text(strings.recentAutoLog, style = MaterialTheme.typography.titleMedium, color = p.inkPrimary)
                }
                if (autoLogs.isEmpty()) {
                    Text(strings.emptyHistory, style = MaterialTheme.typography.bodySmall, color = p.inkSecondary)
                } else {
                    val fmt = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()) }
                    autoLogs.forEach { log ->
                        val rec = remember(log.recipeJson) { SeedCodec.fromJson(log.recipeJson) }
                        if (rec != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    WallpaperThumbnail(
                                        recipe = rec,
                                        widthPx = 90,
                                        heightPx = 140,
                                        modifier = Modifier.size(width = 34.dp, height = 50.dp).clip(RoundedCornerShape(8.dp))
                                    )
                                    Column {
                                        Text(
                                            log.seedCode,
                                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace),
                                            color = p.inkPrimary
                                        )
                                        Text(
                                            fmt.format(Date(log.timestamp)),
                                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                            color = p.inkSecondary
                                        )
                                    }
                                }
                                MatteChip(label = "Restore", selected = false, onClick = { onRestoreRecipe(rec) })
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(104.dp))
        Spacer(Modifier.navigationBarsPadding())
    }
}
