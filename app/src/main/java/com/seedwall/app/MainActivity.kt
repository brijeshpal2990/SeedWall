package com.seedwall.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.seedwall.app.domain.model.ThemeMode
import com.seedwall.app.domain.model.WallpaperTarget
import com.seedwall.app.i18n.Strings
import com.seedwall.app.motion.LocalMotionSettings
import com.seedwall.app.motion.TactileEvent
import com.seedwall.app.ui.auto.AutoScreen
import com.seedwall.app.ui.components.CapsuleBottomNav
import com.seedwall.app.ui.components.MainTab
import com.seedwall.app.ui.components.MatteChip
import com.seedwall.app.ui.components.SeedWallLogoMark
import com.seedwall.app.ui.components.UndoToastHost
import com.seedwall.app.ui.components.globalModalBlur
import com.seedwall.app.ui.explore.ExploreScreen
import com.seedwall.app.ui.launch.LaunchGlideOverlay
import com.seedwall.app.ui.library.LibraryScreen
import com.seedwall.app.ui.library.SettingsFullDialog
import com.seedwall.app.ui.studio.StudioScreen
import com.seedwall.app.ui.theme.LocalMattePalette
import com.seedwall.app.ui.theme.SeedWallTheme

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // OS screenshots intentionally NOT blocked (no FLAG_SECURE).

        setContent {
            val prefs by viewModel.prefs.collectAsState()
            val motion by viewModel.motionSettings.collectAsState()
            val strings = remember(prefs.languageCode) { Strings.forCode(prefs.languageCode) }

            SeedWallTheme(
                themeMode = prefs.themeMode,
                paletteTheme = prefs.paletteTheme
            ) {
                CompositionLocalProvider(LocalMotionSettings provides motion) {
                    SeedWallRoot(viewModel = viewModel, strings = strings)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshBatteryHealth()
    }
}

@Composable
private fun SeedWallRoot(
    viewModel: MainViewModel,
    strings: com.seedwall.app.i18n.AppStrings
) {
    val p = LocalMattePalette.current
    val motion = LocalMotionSettings.current

    val prefs by viewModel.prefs.collectAsState()
    val recipes by viewModel.recipes.collectAsState()
    val studioRecipe by viewModel.studioRecipe.collectAsState()
    val lockState by viewModel.lockState.collectAsState()
    val canUndo by viewModel.canUndoStudio.collectAsState()
    val canRedo by viewModel.canRedoStudio.collectAsState()
    val collections by viewModel.collections.collectAsState()
    val history by viewModel.history.collectAsState()
    val autoLogs by viewModel.autoLogs.collectAsState()
    val savedExports by viewModel.savedExports.collectAsState()
    val battery by viewModel.batteryStatus.collectAsState()
    val toast by viewModel.toast.collectAsState()

    var activeTab by remember { mutableStateOf(MainTab.EXPLORE) }
    var showLaunch by remember { mutableStateOf(prefs.launchAnimEnabled) }
    var overlayOpen by remember { mutableStateOf(false) }
    var showGlobalSettings by remember { mutableStateOf(false) }
    var qrSignal by remember { mutableIntStateOf(0) }

    val anyBlurOverlay = !prefs.onboardingDone || showGlobalSettings

    Box(modifier = Modifier.fillMaxSize().background(p.bgCanvas)) {
        AnimatedVisibility(
            visible = !showLaunch,
            enter = fadeIn(androidx.compose.animation.core.tween(260))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .globalModalBlur(anyBlurOverlay)
            ) {
                AnimatedContent(
                    targetState = activeTab,
                    transitionSpec = {
                        (fadeIn(motion.bouncySpring()) + scaleIn(motion.bouncySpring(), initialScale = 0.98f))
                            .togetherWith(fadeOut(motion.quickTickSpring()))
                    },
                    label = "tabTransition",
                    modifier = Modifier.fillMaxSize()
                ) { tab ->
                    when (tab) {
                        MainTab.EXPLORE -> ExploreScreen(
                            recipes = recipes,
                            strings = strings,
                            exportFormat = prefs.exportFormat,
                            compactGrid = prefs.compactGrid,
                            edgeBlurEnabled = prefs.edgeBlurEnabled,
                            onOpenSettings = { showGlobalSettings = true },
                            onToggleCompactGrid = { viewModel.setCompactGrid(!prefs.compactGrid) },
                            onOpenQrImport = {
                                activeTab = MainTab.LIBRARY
                                qrSignal++
                            },
                            onPickPhotoToArt = { uri ->
                                viewModel.importPhotoForStudio(uri)
                                activeTab = MainTab.STUDIO
                            },
                            onGenerateFiveFresh = { viewModel.generateMoreDesigns(5) },
                            onMarkSeen = { viewModel.markRecipeSeen(it) },
                            onMarkAllSeen = { viewModel.markAllSeen() },
                            onToggleTheme = {
                                val next = when (prefs.themeMode) {
                                    ThemeMode.LIGHT -> ThemeMode.DARK
                                    ThemeMode.DARK -> ThemeMode.SYSTEM
                                    ThemeMode.SYSTEM -> ThemeMode.LIGHT
                                }
                                viewModel.setTheme(next)
                            },
                            onToggleFavorite = { viewModel.toggleFavorite(it, strings.deletedItem, strings.undo) },
                            onEditInStudio = {
                                viewModel.openInStudio(it)
                                activeTab = MainTab.STUDIO
                            },
                            onShuffleInstant = {
                                viewModel.shuffleStudio()
                                activeTab = MainTab.STUDIO
                            },
                            onApply = { r, target, pair ->
                                val msg = when (target) {
                                    WallpaperTarget.HOME -> strings.appliedHome
                                    WallpaperTarget.LOCK -> strings.appliedLock
                                    WallpaperTarget.BOTH -> strings.appliedBoth
                                }
                                viewModel.applyWallpaper(r, target, pair, msg, strings.oemLockBlockedMsg)
                            },
                            onSave4k = { r, preset, fmt ->
                                viewModel.saveExport(r, preset, fmt, false, strings.savedToGallery)
                            },
                            onOverlayChanged = { overlayOpen = it }
                        )

                        MainTab.STUDIO -> StudioScreen(
                            recipe = studioRecipe,
                            lockState = lockState,
                            canUndo = canUndo,
                            canRedo = canRedo,
                            exportFormat = prefs.exportFormat,
                            strings = strings,
                            onUpdateRecipe = { viewModel.updateStudioRecipe(true, it) },
                            onUpdateRecipeLive = { viewModel.updateStudioRecipe(false, it) },
                            onUndo = { viewModel.undoStudio() },
                            onRedo = { viewModel.redoStudio() },
                            onShuffle = { viewModel.shuffleStudio() },
                            onToggleLockPattern = { viewModel.toggleLockPattern() },
                            onToggleLockPalette = { viewModel.toggleLockPalette() },
                            onToggleFavorite = { viewModel.toggleFavorite(studioRecipe, strings.deletedItem, strings.undo) },
                            onSeedCopied = {
                                viewModel.haptics.trigger(TactileEvent.CONFIRM_TICK)
                                viewModel.showToast("${strings.copiedSeed}: ${studioRecipe.code}")
                            },
                            onPickPhoto = { viewModel.importPhotoForStudio(it) },
                            onApply = { target, pair ->
                                val msg = when (target) {
                                    WallpaperTarget.HOME -> strings.appliedHome
                                    WallpaperTarget.LOCK -> strings.appliedLock
                                    WallpaperTarget.BOTH -> strings.appliedBoth
                                }
                                viewModel.applyWallpaper(studioRecipe, target, pair, msg, strings.oemLockBlockedMsg)
                            },
                            onSaveExport = { preset, fmt, pair ->
                                viewModel.saveExport(studioRecipe, preset, fmt, pair, strings.savedToGallery)
                            },
                            onShareImage = { fmt -> viewModel.shareImage(studioRecipe, fmt) },
                            onOverlayChanged = { overlayOpen = it }
                        )

                        MainTab.AUTO -> AutoScreen(
                            prefs = prefs,
                            battery = battery,
                            collections = collections,
                            autoLogs = autoLogs,
                            strings = strings,
                            onSetInterval = { en, hrs -> viewModel.updateAutoEnabled(en, hrs) },
                            onSetTarget = { viewModel.updateAutoTarget(it) },
                            onSetPool = { pool, cid -> viewModel.updateAutoPool(pool, cid) },
                            onSetMode = { viewModel.updateAutoMode(it) },
                            onChangeNow = { viewModel.triggerAutoChangeNow(strings.appliedBoth, strings.undo) },
                            onUndoLast = { viewModel.undoLastWallpaperChange() },
                            onRestoreRecipe = { rec ->
                                viewModel.applyWallpaper(rec, prefs.autoTarget, false, "Restored ${rec.code}", strings.oemLockBlockedMsg)
                            }
                        )

                        MainTab.LIBRARY -> LibraryScreen(
                            recipes = recipes,
                            collections = collections,
                            history = history,
                            savedExports = savedExports,
                            prefs = prefs,
                            motionSettings = motion,
                            capabilities = viewModel.capabilities,
                            strings = strings,
                            openQrSignal = qrSignal,
                            onOpenInStudio = {
                                viewModel.openInStudio(it)
                                activeTab = MainTab.STUDIO
                            },
                            onToggleFavorite = { viewModel.toggleFavorite(it, strings.deletedItem, strings.undo) },
                            onCreateCollection = { viewModel.createCollection(it) },
                            onDeleteCollection = { viewModel.deleteCollection(it, strings.undo, strings.deletedItem) },
                            onClearHistory = { viewModel.clearHistory(strings.deletedItem, strings.undo) },
                            onSaveBatchPack = { cnt -> viewModel.saveBatchPack(cnt, prefs.exportFormat, strings.savedToGallery) },
                            onImportSeedText = { code ->
                                val ok = viewModel.importSeedCodeText(code)
                                if (ok) activeTab = MainTab.STUDIO
                                ok
                            },
                            onDecodeQrUri = {
                                viewModel.decodeQrFromUri(it)
                                activeTab = MainTab.STUDIO
                            },
                            onDecodeQrCameraBitmap = {
                                viewModel.decodeQrFromBitmap(it)
                                activeTab = MainTab.STUDIO
                            },
                            onSetTheme = { viewModel.setTheme(it) },
                            onSetPaletteTheme = { viewModel.setPaletteTheme(it) },
                            onSetNavBarStyle = { viewModel.setNavBarStyle(it) },
                            onSetLanguage = { viewModel.setLanguage(it) },
                            onSetBlurOverride = { en, accepted -> viewModel.setBlurOverride(en, accepted) },
                            onSetLaunchAnim = { viewModel.setLaunchAnim(it) },
                            onSetHaptics = { viewModel.setHaptics(it) },
                            onSetSounds = { viewModel.setSounds(it) },
                            onSetExportFormat = { viewModel.setExportFormat(it) },
                            onExportBackup = { viewModel.exportBackupJson() },
                            onRestoreBackupUri = { viewModel.restoreBackupFromUri(it, strings.backupSuccess, strings.backupInvalid) },
                            onOverlayChanged = { overlayOpen = it },
                            onSetEdgeBlur = { viewModel.setEdgeBlur(it) },
                            onOpenSettings = { showGlobalSettings = true }
                        )
                    }
                }

                // Floating A / B / C / H Bottom Navigation Bar
                if (!overlayOpen && !showGlobalSettings) {
                    CapsuleBottomNav(
                        activeTab = activeTab,
                        strings = strings,
                        style = prefs.navBarStyle,
                        onSelect = {
                            activeTab = it
                            overlayOpen = false
                            viewModel.haptics.trigger(TactileEvent.CONFIRM_TICK)
                        },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
            }
        }

        // Global Undo Toast positioned neatly above the bottom nav bar & system bar
        UndoToastHost(
            message = toast,
            onDismiss = { viewModel.dismissToast() },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 92.dp)
        )

        // Global Settings Dialog — accessible from Explore header Gear OR Library tab!
        if (showGlobalSettings) {
            SettingsFullDialog(
                prefs = prefs,
                motionSettings = motion,
                capabilities = viewModel.capabilities,
                strings = strings,
                onSetTheme = { viewModel.setTheme(it) },
                onSetPaletteTheme = { viewModel.setPaletteTheme(it) },
                onSetNavBarStyle = { viewModel.setNavBarStyle(it) },
                onSetLanguage = { viewModel.setLanguage(it) },
                onSetBlurOverride = { en, accepted -> viewModel.setBlurOverride(en, accepted) },
                onSetLaunchAnim = { viewModel.setLaunchAnim(it) },
                onSetHaptics = { viewModel.setHaptics(it) },
                onSetSounds = { viewModel.setSounds(it) },
                onSetExportFormat = { viewModel.setExportFormat(it) },
                onExportBackup = { viewModel.exportBackupJson() },
                onRestoreBackupUri = { viewModel.restoreBackupFromUri(it, strings.backupSuccess, strings.backupInvalid) },
                onSetEdgeBlur = { viewModel.setEdgeBlur(it) },
                onDismiss = { showGlobalSettings = false }
            )
        }

        // First-launch instant-value matte welcome modal
        if (!prefs.onboardingDone && !showLaunch) {
            Dialog(onDismissRequest = { viewModel.completeOnboarding() }) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = p.surfaceCard,
                    border = BorderStroke(1.dp, p.borderHairline),
                    shadowElevation = 8.dp,
                    modifier = Modifier.navigationBarsPadding()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SeedWallLogoMark(modifier = Modifier.size(68.dp))
                        Text(strings.welcomeTitle, style = MaterialTheme.typography.titleLarge, color = p.inkPrimary, textAlign = TextAlign.Center)
                        Text(strings.welcomeSubtitle, style = MaterialTheme.typography.bodyMedium, color = p.inkSecondary, textAlign = TextAlign.Center)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            MatteChip(label = "English", selected = prefs.languageCode == "en", onClick = { viewModel.setLanguage("en") }, modifier = Modifier.weight(1f))
                            MatteChip(label = "हिन्दी", selected = prefs.languageCode == "hi", onClick = { viewModel.setLanguage("hi") }, modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(2.dp))
                        Button(
                            onClick = { viewModel.completeOnboarding() },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = p.accentPrimary, contentColor = p.onAccentPrimary)
                        ) {
                            Text(strings.getStarted, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Cold-open Launch Glide / Flow animation
        AnimatedVisibility(visible = showLaunch, enter = fadeIn(), exit = fadeOut()) {
            LaunchGlideOverlay(strings = strings, onFinished = { showLaunch = false })
        }
    }
}
