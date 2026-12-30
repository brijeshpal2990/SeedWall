package com.seedwall.app.ui.library

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.seedwall.app.data.db.CollectionEntity
import com.seedwall.app.data.db.SavedExportEntity
import com.seedwall.app.data.db.SeedHistoryEntity
import com.seedwall.app.data.prefs.UserPreferences
import com.seedwall.app.domain.model.DeviceTier
import com.seedwall.app.domain.model.ExportFormat
import com.seedwall.app.domain.model.M3ePaletteTheme
import com.seedwall.app.domain.model.NavBarStyle
import com.seedwall.app.domain.model.ThemeMode
import com.seedwall.app.domain.model.WallpaperRecipe
import com.seedwall.app.domain.seed.SeedCatalog
import com.seedwall.app.domain.seed.SeedCodec
import com.seedwall.app.i18n.AppStrings
import com.seedwall.app.motion.DeviceCapabilities
import com.seedwall.app.motion.MotionSettings
import com.seedwall.app.ui.components.BlurWarningModal
import com.seedwall.app.ui.components.MatteCard
import com.seedwall.app.ui.components.MatteChip
import com.seedwall.app.ui.components.StatusPill
import com.seedwall.app.ui.components.WallpaperThumbnail
import com.seedwall.app.ui.theme.LocalMattePalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class LibraryTab { FAVORITES, COLLECTIONS, HISTORY, SAVED }

@Composable
fun LibraryScreen(
    recipes: List<WallpaperRecipe>,
    collections: List<CollectionEntity>,
    history: List<SeedHistoryEntity>,
    savedExports: List<SavedExportEntity>,
    prefs: UserPreferences,
    motionSettings: MotionSettings,
    capabilities: DeviceCapabilities,
    strings: AppStrings,
    openQrSignal: Int,
    onOpenInStudio: (WallpaperRecipe) -> Unit,
    onToggleFavorite: (WallpaperRecipe) -> Unit,
    onCreateCollection: (String) -> Unit,
    onDeleteCollection: (CollectionEntity) -> Unit,
    onClearHistory: () -> Unit,
    onSaveBatchPack: (Int) -> Unit,
    onImportSeedText: (String) -> Boolean,
    onDecodeQrUri: (Uri) -> Unit,
    onDecodeQrCameraBitmap: (android.graphics.Bitmap) -> Unit,
    onSetTheme: (ThemeMode) -> Unit,
    onSetPaletteTheme: (M3ePaletteTheme) -> Unit,
    onSetNavBarStyle: (NavBarStyle) -> Unit,
    onSetLanguage: (String) -> Unit,
    onSetBlurOverride: (Boolean, Boolean) -> Unit,
    onSetLaunchAnim: (Boolean) -> Unit,
    onSetHaptics: (Boolean) -> Unit,
    onSetSounds: (Boolean) -> Unit,
    onSetExportFormat: (ExportFormat) -> Unit,
    onExportBackup: () -> Unit,
    onRestoreBackupUri: (Uri) -> Unit,
    onOverlayChanged: (Boolean) -> Unit
) {
    val p = LocalMattePalette.current
    var activeTab by remember { mutableStateOf(LibraryTab.FAVORITES) }
    var showQrModal by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showNewCollection by remember { mutableStateOf(false) }
    var newCollectionName by remember { mutableStateOf("") }

    var lastSignal by remember { mutableStateOf(0) }
    if (openQrSignal != lastSignal) {
        lastSignal = openQrSignal
        showQrModal = true
    }

    val favorites = remember(recipes) { recipes.filter { it.isFavorite } }
    val seedKb = remember(history, favorites) { ((history.size * 340L + favorites.size * 340L) / 1024L).coerceAtLeast(1L) }
    val savedMb = remember(savedExports) { savedExports.sumOf { it.sizeBytes } / (1024f * 1024f) }

    val anyModalOpen = showQrModal || showSettings || showNewCollection
    androidx.compose.runtime.LaunchedEffect(anyModalOpen) { onOverlayChanged(anyModalOpen) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(p.bgCanvas)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.tabLibrary,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = p.inkPrimary
            )
            IconButton(onClick = { showSettings = true }) {
                Icon(Icons.Rounded.Settings, contentDescription = strings.settingsTitle, tint = p.inkPrimary)
            }
        }

        // Honest zero-bloat storage badge
        MatteCard {
            Row(
                modifier = Modifier.fillMaxWidth().padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "${history.size + favorites.size} Seeds · ~$seedKb KB",
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        color = p.inkPrimary
                    )
                    Text(
                        "${savedExports.size} Saved 4K · ${"%.1f".format(savedMb)} MB",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = p.inkSecondary
                    )
                }
                StatusPill(
                    text = "0 KB Cloud",
                    icon = Icons.Rounded.Shield,
                    color = p.statusActive
                )
            }
        }

        // Quick action cards: Import Seed/QR & Batch Pack
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MatteCard(modifier = Modifier.weight(1f), onClick = { showQrModal = true }) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.QrCodeScanner, contentDescription = null, tint = p.inkPrimary)
                    Text(strings.importSeedQr, style = MaterialTheme.typography.labelLarge, color = p.inkPrimary, maxLines = 1)
                }
            }
            MatteCard(modifier = Modifier.weight(1f), onClick = { onSaveBatchPack(5) }) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Download, contentDescription = null, tint = p.inkPrimary)
                    Text("${strings.batchPack} (5)", style = MaterialTheme.typography.labelLarge, color = p.inkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        // Segmented tabs
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val items = listOf(
                LibraryTab.FAVORITES to "${strings.libFavorites} (${favorites.size})",
                LibraryTab.COLLECTIONS to "${strings.libCollections} (${collections.size})",
                LibraryTab.HISTORY to "${strings.libHistory} (${history.size})",
                LibraryTab.SAVED to "${strings.libSaved} (${savedExports.size})"
            )
            items(items) { (t, lbl) ->
                MatteChip(label = lbl, selected = activeTab == t, onClick = { activeTab = t })
            }
        }

        when (activeTab) {
            LibraryTab.FAVORITES -> {
                if (favorites.isEmpty()) {
                    EmptyMatteCard(strings.emptyFavorites)
                } else {
                    favorites.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            pair.forEach { rec ->
                                MatteCard(modifier = Modifier.weight(1f), onClick = { onOpenInStudio(rec) }) {
                                    WallpaperThumbnail(rec, modifier = Modifier.fillMaxWidth().aspectRatio(0.68f))
                                    Row(
                                        modifier = Modifier.fillMaxWidth().background(p.surfaceCard).padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(rec.code, style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = p.inkPrimary)
                                        Icon(
                                            Icons.Rounded.Favorite,
                                            contentDescription = "Remove favorite",
                                            tint = p.inkPrimary,
                                            modifier = Modifier.size(18.dp).clickable { onToggleFavorite(rec) }
                                        )
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            LibraryTab.COLLECTIONS -> {
                OutlinedButton(
                    onClick = { showNewCollection = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, p.borderHairline)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = p.inkPrimary)
                    Spacer(Modifier.width(6.dp))
                    Text(strings.createCollection, color = p.inkPrimary)
                }
                if (collections.isEmpty()) {
                    EmptyMatteCard(strings.emptyCollections)
                } else {
                    collections.forEach { col ->
                        MatteCard {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(col.name, style = MaterialTheme.typography.titleMedium, color = p.inkPrimary)
                                IconButton(onClick = { onDeleteCollection(col) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = p.statusError)
                                }
                            }
                        }
                    }
                }
            }

            LibraryTab.HISTORY -> {
                if (history.isNotEmpty()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        MatteChip(label = strings.clearHistory, selected = false, onClick = onClearHistory)
                    }
                }
                if (history.isEmpty()) {
                    EmptyMatteCard(strings.emptyHistory)
                } else {
                    val fmt = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()) }
                    history.take(40).forEach { h ->
                        val rec = remember(h.recipeJson) { SeedCodec.fromJson(h.recipeJson) }
                        if (rec != null) {
                            MatteCard(onClick = { onOpenInStudio(rec) }) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    WallpaperThumbnail(rec, widthPx = 90, heightPx = 140, modifier = Modifier.size(width = 38.dp, height = 56.dp).clip(RoundedCornerShape(8.dp)))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(h.seedCode, style = MaterialTheme.typography.labelLarge.copy(fontFamily = FontFamily.Monospace), color = p.inkPrimary)
                                        Text("${h.source} · ${fmt.format(Date(h.timestamp))}", style = MaterialTheme.typography.labelSmall, color = p.inkSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            LibraryTab.SAVED -> {
                if (savedExports.isEmpty()) {
                    EmptyMatteCard(strings.emptySaved)
                } else {
                    savedExports.forEach { ex ->
                        MatteCard {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ex.displayName, style = MaterialTheme.typography.labelLarge, color = p.inkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${ex.widthPx}×${ex.heightPx} · ${"%.2f".format(ex.sizeBytes / (1024f * 1024f))} MB", style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"), color = p.inkSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }

    if (showQrModal) {
        SeedImportQrDialog(
            strings = strings,
            onImportCode = { code ->
                val ok = onImportSeedText(code)
                if (ok) showQrModal = false
                ok
            },
            onPickQrUri = {
                onDecodeQrUri(it)
                showQrModal = false
            },
            onCameraQrBitmap = {
                onDecodeQrCameraBitmap(it)
                showQrModal = false
            },
            onDismiss = { showQrModal = false }
        )
    }

    if (showNewCollection) {
        Dialog(onDismissRequest = { showNewCollection = false }) {
            Surface(shape = RoundedCornerShape(22.dp), color = p.surfaceCard, border = BorderStroke(1.dp, p.borderHairline)) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(strings.createCollection, style = MaterialTheme.typography.titleMedium, color = p.inkPrimary)
                    OutlinedTextField(
                        value = newCollectionName,
                        onValueChange = { newCollectionName = it },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = { showNewCollection = false }, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) {
                            Text(strings.cancel, color = p.inkPrimary)
                        }
                        Button(
                            onClick = {
                                onCreateCollection(newCollectionName)
                                newCollectionName = ""
                                showNewCollection = false
                            },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = p.accentPrimary, contentColor = p.onAccentPrimary)
                        ) { Text("Create") }
                    }
                }
            }
        }
    }

    if (showSettings) {
        SettingsFullDialog(
            prefs = prefs,
            motionSettings = motionSettings,
            capabilities = capabilities,
            strings = strings,
            onSetTheme = onSetTheme,
            onSetPaletteTheme = onSetPaletteTheme,
            onSetNavBarStyle = onSetNavBarStyle,
            onSetLanguage = onSetLanguage,
            onSetBlurOverride = onSetBlurOverride,
            onSetLaunchAnim = onSetLaunchAnim,
            onSetHaptics = onSetHaptics,
            onSetSounds = onSetSounds,
            onSetExportFormat = onSetExportFormat,
            onExportBackup = onExportBackup,
            onRestoreBackupUri = onRestoreBackupUri,
            onDismiss = { showSettings = false }
        )
    }
}

@Composable
private fun EmptyMatteCard(message: String) {
    val p = LocalMattePalette.current
    MatteCard {
        Box(modifier = Modifier.fillMaxWidth().padding(22.dp), contentAlignment = Alignment.Center) {
            Text(message, style = MaterialTheme.typography.bodyMedium, color = p.inkSecondary)
        }
    }
}

@Composable
private fun SeedImportQrDialog(
    strings: AppStrings,
    onImportCode: (String) -> Boolean,
    onPickQrUri: (Uri) -> Unit,
    onCameraQrBitmap: (android.graphics.Bitmap) -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalMattePalette.current
    val context = LocalContext.current
    var codeText by remember { mutableStateOf("") }
    var invalid by remember { mutableStateOf(false) }

    val galleryLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickQrUri(uri)
    }
    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp ->
        if (bmp != null) onCameraQrBitmap(bmp)
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) cameraLauncher.launch(null)
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = p.surfaceCard, border = BorderStroke(1.dp, p.borderHairline)) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(strings.importSeedQr, style = MaterialTheme.typography.titleMedium, color = p.inkPrimary)
                    IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Close", tint = p.inkPrimary) }
                }
                OutlinedTextField(
                    value = codeText,
                    onValueChange = { codeText = it; invalid = false },
                    placeholder = { Text(strings.pasteSeedHint) },
                    isError = invalid,
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (invalid) {
                    Text("Invalid seed code (try TOPO-84F2)", style = MaterialTheme.typography.labelSmall, color = p.statusError)
                }
                Button(
                    onClick = { if (!onImportCode(codeText)) invalid = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = p.accentPrimary, contentColor = p.onAccentPrimary)
                ) { Text(strings.importAction, fontWeight = FontWeight.Bold) }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, p.borderHairline)
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, tint = p.inkPrimary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("QR Img", color = p.inkPrimary, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
                            if (granted) cameraLauncher.launch(null) else permissionLauncher.launch(Manifest.permission.CAMERA)
                        },
                        modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, p.borderHairline)
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, tint = p.inkPrimary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Camera", color = p.inkPrimary, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsFullDialog(
    prefs: UserPreferences,
    motionSettings: MotionSettings,
    capabilities: DeviceCapabilities,
    strings: AppStrings,
    onSetTheme: (ThemeMode) -> Unit,
    onSetPaletteTheme: (M3ePaletteTheme) -> Unit,
    onSetNavBarStyle: (NavBarStyle) -> Unit,
    onSetLanguage: (String) -> Unit,
    onSetBlurOverride: (Boolean, Boolean) -> Unit,
    onSetLaunchAnim: (Boolean) -> Unit,
    onSetHaptics: (Boolean) -> Unit,
    onSetSounds: (Boolean) -> Unit,
    onSetExportFormat: (ExportFormat) -> Unit,
    onExportBackup: () -> Unit,
    onRestoreBackupUri: (Uri) -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalMattePalette.current
    var showBlurWarning by remember { mutableStateOf(false) }
    var showLicenses by remember { mutableStateOf(false) }

    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onRestoreBackupUri(uri)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(p.bgCanvas)
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(strings.settingsTitle, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold), color = p.inkPrimary, modifier = Modifier.padding(start = 6.dp))
                    Surface(shape = CircleShape, color = p.accentContainer) {
                        Text("v2.0", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = p.onAccentContainer, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                }
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Close", tint = p.inkPrimary) }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Bottom Navigation Bar Style (ALL 4 pill-shaped sliding docks!)
                MatteCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Bottom Navigation Style", style = MaterialTheme.typography.titleMedium, color = p.inkPrimary)
                        NavBarStyle.entries.chunked(2).forEach { pair ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                pair.forEach { style ->
                                    val active = prefs.navBarStyle == style
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (active) p.accentContainer else p.surfaceElevated,
                                        border = BorderStroke(if (active) 1.5.dp else 1.dp, if (active) p.accentPrimary else p.borderHairline),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { onSetNavBarStyle(style) }
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp)) {
                                            Text(
                                                text = style.label,
                                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                                color = if (active) p.onAccentContainer else p.inkPrimary,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = style.subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (active) p.onAccentContainer.copy(alpha = 0.78f) else p.inkSecondary,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Material You Color Theme
                MatteCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Material You Palette", style = MaterialTheme.typography.titleMedium, color = p.inkPrimary)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(M3ePaletteTheme.entries) { theme ->
                                MatteChip(
                                    label = theme.label,
                                    selected = prefs.paletteTheme == theme,
                                    onClick = { onSetPaletteTheme(theme) }
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                ThemeMode.SYSTEM to strings.themeSystem,
                                ThemeMode.LIGHT to strings.themeLight,
                                ThemeMode.DARK to strings.themeDark
                            ).forEach { (mode, lbl) ->
                                MatteChip(label = lbl, selected = prefs.themeMode == mode, onClick = { onSetTheme(mode) }, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Language
                MatteCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(strings.languageLabel, style = MaterialTheme.typography.titleMedium, color = p.inkPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MatteChip(label = "English", selected = prefs.languageCode == "en", onClick = { onSetLanguage("en") }, modifier = Modifier.weight(1f))
                            MatteChip(label = "हिन्दी (देवनागरी)", selected = prefs.languageCode == "hi", onClick = { onSetLanguage("hi") }, modifier = Modifier.weight(1f))
                        }
                    }
                }

                // Motion & Performance (with Hardware Tier detection + Manual Blur Override Warning Modal!)
                MatteCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(strings.motionPerfTitle, style = MaterialTheme.typography.titleMedium, color = p.inkPrimary)
                        Text(
                            text = (if (capabilities.tier == DeviceTier.FLAGSHIP) strings.tierFlagship else strings.tierBudget) +
                                " · ${"%.1f".format(capabilities.totalRamGb)}GB · ${capabilities.cpuCores}c · ${capabilities.refreshRateHz.toInt()}Hz",
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                            color = p.inkSecondary
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(strings.blurTransitions, style = MaterialTheme.typography.bodyMedium, color = p.inkPrimary)
                            Switch(
                                checked = motionSettings.blurEnabled,
                                onCheckedChange = { wantOn ->
                                    if (wantOn && capabilities.tier == DeviceTier.STANDARD_LOW) {
                                        showBlurWarning = true
                                    } else {
                                        onSetBlurOverride(wantOn, prefs.blurWarningAccepted)
                                    }
                                },
                                colors = SwitchDefaults.colors(checkedTrackColor = p.accentPrimary)
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(strings.launchAnimation, style = MaterialTheme.typography.bodyMedium, color = p.inkPrimary)
                            Switch(
                                checked = prefs.launchAnimEnabled,
                                onCheckedChange = onSetLaunchAnim,
                                colors = SwitchDefaults.colors(checkedTrackColor = p.accentPrimary)
                            )
                        }
                    }
                }

                // Haptics & Sounds (Independent toggles!)
                MatteCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(strings.hapticsLabel, style = MaterialTheme.typography.bodyMedium, color = p.inkPrimary)
                            Switch(checked = prefs.hapticsEnabled, onCheckedChange = onSetHaptics, colors = SwitchDefaults.colors(checkedTrackColor = p.accentPrimary))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(strings.soundsLabel, style = MaterialTheme.typography.bodyMedium, color = p.inkPrimary)
                            Switch(checked = prefs.soundsEnabled, onCheckedChange = onSetSounds, colors = SwitchDefaults.colors(checkedTrackColor = p.accentPrimary))
                        }
                    }
                }

                // Default Export Format
                MatteCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(strings.exportFormat, style = MaterialTheme.typography.titleMedium, color = p.inkPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ExportFormat.entries.forEach { fmt ->
                                MatteChip(label = fmt.label, selected = prefs.exportFormat == fmt, onClick = { onSetExportFormat(fmt) }, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Backup & Restore JSON
                MatteCard {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = onExportBackup,
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, p.borderHairline)
                            ) {
                                Icon(Icons.Rounded.Backup, contentDescription = null, tint = p.inkPrimary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Backup", color = p.inkPrimary)
                            }
                            OutlinedButton(
                                onClick = { restoreLauncher.launch(arrayOf("application/json", "*/*")) },
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, p.borderHairline)
                            ) {
                                Icon(Icons.Rounded.Restore, contentDescription = null, tint = p.inkPrimary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Restore", color = p.inkPrimary)
                            }
                        }
                    }
                }

                // Privacy Proof Card
                MatteCard {
                    Row(modifier = Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = p.statusActive)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(strings.privacyProofTitle, style = MaterialTheme.typography.titleMedium, color = p.inkPrimary)
                            Text(strings.privacyProofBody, style = MaterialTheme.typography.bodySmall, color = p.inkSecondary)
                        }
                    }
                }

                MatteCard(onClick = { showLicenses = true }) {
                    Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(strings.fontLicensesTitle, style = MaterialTheme.typography.bodyMedium, color = p.inkPrimary)
                        Text("24 OFL", style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"), color = p.inkSecondary)
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showBlurWarning) {
        BlurWarningModal(
            strings = strings,
            onCancel = { showBlurWarning = false },
            onEnableAnyway = {
                showBlurWarning = false
                onSetBlurOverride(true, true)
            }
        )
    }

    if (showLicenses) {
        Dialog(onDismissRequest = { showLicenses = false }) {
            Surface(shape = RoundedCornerShape(22.dp), color = p.surfaceCard, border = BorderStroke(1.dp, p.borderHairline)) {
                Column(modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(strings.fontLicensesTitle, style = MaterialTheme.typography.titleMedium, color = p.inkPrimary)
                    Text("All 24 bundled fonts are licensed under the SIL Open Font License (OFL 1.1) via Google Fonts:", style = MaterialTheme.typography.bodySmall, color = p.inkSecondary)
                    SeedCatalog.fonts.forEach { f ->
                        Text("• ${f.displayName} (${if (f.isHindi) "Devanagari" else "Latin"})", style = MaterialTheme.typography.labelSmall, color = p.inkPrimary)
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = { showLicenses = false },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = p.accentPrimary, contentColor = p.onAccentPrimary)
                    ) { Text("OK") }
                }
            }
        }
    }
}
