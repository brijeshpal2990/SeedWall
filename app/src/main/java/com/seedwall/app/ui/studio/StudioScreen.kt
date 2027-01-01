package com.seedwall.app.ui.studio

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.TextFields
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.seedwall.app.domain.engines.parseColorSafe
import com.seedwall.app.domain.model.DynamicMode
import com.seedwall.app.domain.model.EngineCategory
import com.seedwall.app.domain.model.EngineType
import com.seedwall.app.domain.model.ExportFormat
import com.seedwall.app.domain.model.ExportSizePreset
import com.seedwall.app.domain.model.LockState
import com.seedwall.app.domain.model.PhotoPreset
import com.seedwall.app.domain.model.RenderParams
import com.seedwall.app.domain.model.SeedWallFont
import com.seedwall.app.domain.model.TextAlignMode
import com.seedwall.app.domain.model.WallpaperRecipe
import com.seedwall.app.domain.model.WallpaperTarget
import com.seedwall.app.domain.seed.SeedCatalog
import com.seedwall.app.domain.seed.SeedCodec
import com.seedwall.app.export.GalleryExporter
import com.seedwall.app.export.QrCodec
import com.seedwall.app.i18n.AppStrings
import com.seedwall.app.ui.components.LiveStudioPreview
import com.seedwall.app.ui.components.MatteCard
import com.seedwall.app.ui.components.MatteChip
import com.seedwall.app.ui.components.MatteSliderRow
import com.seedwall.app.ui.theme.LocalMattePalette

private enum class StudioPanelTab { ENGINE, COLORS, TEXTURE, TEXT, SIZE }

@Composable
fun StudioScreen(
    recipe: WallpaperRecipe,
    lockState: LockState,
    canUndo: Boolean,
    canRedo: Boolean,
    exportFormat: ExportFormat,
    strings: AppStrings,
    onUpdateRecipe: ((WallpaperRecipe) -> WallpaperRecipe) -> Unit,
    onUpdateRecipeLive: ((WallpaperRecipe) -> WallpaperRecipe) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onShuffle: () -> Unit,
    onToggleLockPattern: () -> Unit,
    onToggleLockPalette: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSeedCopied: () -> Unit,
    onPickPhoto: (Uri) -> Unit,
    onApply: (WallpaperTarget, Boolean) -> Unit,
    onSaveExport: (ExportSizePreset, ExportFormat, Boolean) -> Unit,
    onShareImage: (ExportFormat) -> Unit,
    onOverlayChanged: (Boolean) -> Unit
) {
    val p = LocalMattePalette.current
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var panelTab by remember { mutableStateOf(StudioPanelTab.ENGINE) }
    var engineCategory by remember { mutableStateOf(EngineCategory.ALL) }
    var showClock by remember { mutableStateOf(false) }
    var previewHomeVariant by remember { mutableStateOf(false) }
    var showFontPicker by remember { mutableStateOf(false) }
    var showExportSheet by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) onPickPhoto(uri)
    }

    val anySheetOpen = showFontPicker || showExportSheet
    androidx.compose.runtime.LaunchedEffect(anySheetOpen) { onOverlayChanged(anySheetOpen) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(p.bgCanvas)
            .statusBarsPadding()
            .imePadding()
    ) {
        // Compact Studio Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onUndo, enabled = canUndo) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", tint = if (canUndo) p.inkPrimary else p.inkSecondary.copy(0.35f))
                }
                IconButton(onClick = onRedo, enabled = canRedo) {
                    Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo", tint = if (canRedo) p.inkPrimary else p.inkSecondary.copy(0.35f))
                }
            }

            // Tap-to-copy Seed Code pill
            Surface(
                shape = CircleShape,
                color = p.surfaceCard,
                border = BorderStroke(1.dp, p.borderHairline),
                modifier = Modifier.clickable {
                    clipboard.setText(AnnotatedString(recipe.code))
                    onSeedCopied()
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = recipe.code,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum"
                        ),
                        color = p.inkPrimary
                    )
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = p.inkSecondary, modifier = Modifier.size(14.dp))
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { showClock = !showClock }) {
                    Icon(
                        Icons.Rounded.Schedule,
                        contentDescription = strings.clockSafe,
                        tint = if (showClock) p.statusInfo else p.inkSecondary
                    )
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        if (recipe.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "Favorite",
                        tint = p.inkPrimary
                    )
                }
            }
        }

        // Upper Live Interactive Wallpaper Canvas (Real device aspect ratio ~9:20 — ZERO black flicker!)
        val cfg = androidx.compose.ui.platform.LocalConfiguration.current
        val studioAspect = remember(cfg.screenWidthDp, cfg.screenHeightDp) {
            (cfg.screenWidthDp.toFloat() / cfg.screenHeightDp.coerceAtLeast(1).toFloat()).coerceIn(0.44f, 0.56f)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.48f)
                .padding(horizontal = 16.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .heightIn(min = 210.dp)
                    .aspectRatio(studioAspect, matchHeightConstraintsFirst = true)
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.5.dp, p.borderHairline, RoundedCornerShape(22.dp))
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            if (zoom != 1f || kotlin.math.abs(pan.x) > 1.5f || kotlin.math.abs(pan.y) > 1.5f) {
                                onUpdateRecipeLive { cur ->
                                    cur.copy(
                                        params = cur.params.copy(
                                            zoom = (cur.params.zoom * zoom).coerceIn(0.75f, 2.2f),
                                            panX = (cur.params.panX - pan.x / 500f).coerceIn(-0.8f, 0.8f),
                                            panY = (cur.params.panY - pan.y / 500f).coerceIn(-0.8f, 0.8f)
                                        )
                                    )
                                }
                            }
                        }
                    }
            ) {
                LiveStudioPreview(
                    recipe = recipe,
                    includeClockSafeOverlay = showClock,
                    homeVariantSoften = previewHomeVariant,
                    modifier = Modifier.fillMaxSize()
                )
                // Small solid matte Lock / Home pair switch pill
                Surface(
                    shape = CircleShape,
                    color = p.surfaceCard,
                    border = BorderStroke(1.dp, p.borderHairline),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(10.dp)
                        .clickable { previewHomeVariant = !previewHomeVariant }
                ) {
                    Text(
                        text = if (previewHomeVariant) strings.homeScreen else strings.lockScreen,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = p.inkPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // One-handed Primary Action Row (Shuffle / Apply / Export)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onShuffle,
                modifier = Modifier
                    .weight(1.3f)
                    .heightIn(min = 48.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = p.accentPrimary,
                    contentColor = p.onAccentPrimary
                )
            ) {
                Icon(Icons.Rounded.Shuffle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.shuffle, fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
                onClick = { showExportSheet = true },
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp),
                shape = CircleShape,
                border = BorderStroke(1.dp, p.borderHairline)
            ) {
                Text(strings.apply, color = p.inkPrimary, fontWeight = FontWeight.SemiBold)
            }
            Surface(
                shape = CircleShape,
                color = p.surfaceCard,
                border = BorderStroke(1.dp, p.borderHairline),
                modifier = Modifier
                    .size(48.dp)
                    .clickable { showExportSheet = true }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.IosShare, contentDescription = strings.export, tint = p.inkPrimary, modifier = Modifier.size(20.dp))
                }
            }
        }

        // Docked Solid Opaque Matte Control Sheet (ZERO frosted glass!)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.53f),
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            color = p.surfaceCard,
            border = BorderStroke(1.dp, p.borderHairline)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Segmented panel tabs
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val tabs = listOf(
                        StudioPanelTab.ENGINE to strings.studioEngine,
                        StudioPanelTab.COLORS to strings.studioColors,
                        StudioPanelTab.TEXTURE to strings.studioTexture,
                        StudioPanelTab.TEXT to strings.studioText,
                        StudioPanelTab.SIZE to strings.studioSize
                    )
                    items(tabs) { (t, label) ->
                        MatteChip(label = label, selected = panelTab == t, onClick = { panelTab = t })
                    }
                }
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(p.borderHairline))

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    when (panelTab) {
                        StudioPanelTab.ENGINE -> {
                            if (recipe.photoPath != null) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(com.seedwall.app.domain.model.PhotoPreset.entries.filter { it != com.seedwall.app.domain.model.PhotoPreset.NONE }) { pp ->
                                        MatteChip(
                                            label = pp.label,
                                            selected = recipe.photoPreset == pp,
                                            onClick = { onUpdateRecipe { it.copy(photoPreset = pp) } }
                                        )
                                    }
                                }
                            }
                            // Category filter so browsing all 65 engines is effortless!
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(EngineCategory.entries) { cat ->
                                    MatteChip(
                                        label = if (cat == EngineCategory.ALL) "All (${EngineType.entries.size})" else cat.label,
                                        selected = engineCategory == cat,
                                        onClick = { engineCategory = cat }
                                    )
                                }
                            }
                            val visibleEngines = remember(engineCategory) {
                                if (engineCategory == EngineCategory.ALL) EngineType.entries
                                else EngineType.entries.filter { it.category == engineCategory }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(visibleEngines) { eng ->
                                    MatteChip(
                                        label = eng.label,
                                        selected = recipe.engine == eng,
                                        onClick = {
                                            onUpdateRecipe {
                                                val nextCode = SeedCodec.encodeSeedCode(eng, it.seed)
                                                it.copy(engine = eng, code = nextCode, photoPreset = PhotoPreset.NONE)
                                            }
                                        }
                                    )
                                }
                            }
                            if (recipe.engine == EngineType.COSMO) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(DynamicMode.entries) { dm ->
                                        MatteChip(
                                            label = dm.label,
                                            selected = recipe.dynamicMode == dm,
                                            onClick = { onUpdateRecipe { it.copy(dynamicMode = dm) } }
                                        )
                                    }
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                item {
                                    MatteChip(
                                        label = strings.lockPattern,
                                        selected = lockState.lockPattern,
                                        leadingIcon = if (lockState.lockPattern) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                        onClick = onToggleLockPattern
                                    )
                                }
                                item {
                                    MatteChip(
                                        label = strings.lockPalette,
                                        selected = lockState.lockPalette,
                                        leadingIcon = if (lockState.lockPalette) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                        onClick = onToggleLockPalette
                                    )
                                }
                                item {
                                    MatteChip(
                                        label = "Reset",
                                        selected = false,
                                        leadingIcon = Icons.Rounded.RestartAlt,
                                        onClick = { onUpdateRecipe { it.copy(params = RenderParams()) } }
                                    )
                                }
                            }
                            MatteSliderRow(
                                label = strings.scale,
                                value = recipe.params.scale,
                                valueRange = 0.5f..2.6f,
                                formattedValue = "%.2f×".format(recipe.params.scale),
                                onValueChange = { v -> onUpdateRecipeLive { it.copy(params = it.params.copy(scale = v)) } }
                            )
                            MatteSliderRow(
                                label = strings.layers,
                                value = recipe.params.layers.toFloat(),
                                valueRange = 2f..12f,
                                formattedValue = "${recipe.params.layers}",
                                onValueChange = { v -> onUpdateRecipeLive { it.copy(params = it.params.copy(layers = v.toInt())) } }
                            )
                            MatteSliderRow(
                                label = strings.density,
                                value = recipe.params.density.toFloat(),
                                valueRange = 4f..28f,
                                formattedValue = "${recipe.params.density}",
                                onValueChange = { v -> onUpdateRecipeLive { it.copy(params = it.params.copy(density = v.toInt())) } }
                            )
                            MatteSliderRow(
                                label = strings.angle,
                                value = recipe.params.angle,
                                valueRange = -45f..45f,
                                formattedValue = "${recipe.params.angle.toInt()}°",
                                onValueChange = { v -> onUpdateRecipeLive { it.copy(params = it.params.copy(angle = v)) } }
                            )
                            MatteSliderRow(
                                label = strings.complexity,
                                value = recipe.params.complexity,
                                valueRange = 0.15f..1.0f,
                                formattedValue = "${(recipe.params.complexity * 100).toInt()}%",
                                onValueChange = { v -> onUpdateRecipeLive { it.copy(params = it.params.copy(complexity = v)) } }
                            )
                            MatteSliderRow(
                                label = "Zoom",
                                value = recipe.params.zoom,
                                valueRange = 0.85f..2.2f,
                                formattedValue = "%.2f×".format(recipe.params.zoom),
                                onValueChange = { v -> onUpdateRecipeLive { it.copy(params = it.params.copy(zoom = v)) } }
                            )
                        }

                        StudioPanelTab.COLORS -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(strings.amoledBlack, style = MaterialTheme.typography.titleMedium, color = p.inkPrimary)
                                Switch(
                                    checked = recipe.amoledBlack,
                                    onCheckedChange = { checked ->
                                        onUpdateRecipe {
                                            val pal = if (checked) listOf("#000000") + it.palette.drop(1) else it.palette
                                            it.copy(amoledBlack = checked, palette = pal)
                                        }
                                    },
                                    colors = SwitchDefaults.colors(checkedTrackColor = p.accentPrimary)
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, p.borderHairline)
                            ) {
                                Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = p.inkPrimary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(strings.extractFromPhoto, color = p.inkPrimary)
                            }
                            // Curated matte palettes
                            SeedCatalog.palettes.chunked(2).forEach { rowPals ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowPals.forEach { pal ->
                                        MatteCard(
                                            modifier = Modifier.weight(1f),
                                            cornerRadius = 12.dp,
                                            onClick = {
                                                onUpdateRecipe {
                                                    val newInk = if (pal.isDark) "#F2EFEA" else "#161513"
                                                    it.copy(
                                                        palette = if (it.amoledBlack) listOf("#000000") + pal.colors.drop(1) else pal.colors,
                                                        text = it.text.copy(colorHex = newInk)
                                                    )
                                                }
                                            }
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(22.dp)
                                                        .clip(RoundedCornerShape(6.dp))
                                                ) {
                                                    pal.colors.forEach { hex ->
                                                        Box(
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .height(22.dp)
                                                                .background(Color(parseColorSafe(hex)))
                                                        )
                                                    }
                                                }
                                                Text(pal.name, style = MaterialTheme.typography.labelSmall, color = p.inkPrimary, maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        StudioPanelTab.TEXTURE -> {
                            MatteSliderRow(
                                label = strings.grain,
                                value = recipe.params.grain,
                                valueRange = 0f..0.7f,
                                formattedValue = "${(recipe.params.grain * 100).toInt()}%",
                                onValueChange = { v -> onUpdateRecipeLive { it.copy(params = it.params.copy(grain = v)) } }
                            )
                            MatteSliderRow(
                                label = strings.paperTexture,
                                value = recipe.params.paperTexture,
                                valueRange = 0f..0.6f,
                                formattedValue = "${(recipe.params.paperTexture * 100).toInt()}%",
                                onValueChange = { v -> onUpdateRecipeLive { it.copy(params = it.params.copy(paperTexture = v)) } }
                            )
                            MatteSliderRow(
                                label = strings.halftone,
                                value = recipe.params.halftone,
                                valueRange = 0f..1f,
                                formattedValue = "${(recipe.params.halftone * 100).toInt()}%",
                                onValueChange = { v -> onUpdateRecipeLive { it.copy(params = it.params.copy(halftone = v)) } }
                            )
                            MatteSliderRow(
                                label = strings.shadowDepth,
                                value = recipe.params.shadowDepth,
                                valueRange = 0f..1f,
                                formattedValue = "${(recipe.params.shadowDepth * 100).toInt()}%",
                                onValueChange = { v -> onUpdateRecipeLive { it.copy(params = it.params.copy(shadowDepth = v)) } }
                            )
                        }

                        StudioPanelTab.TEXT -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(strings.customTextLabel, style = MaterialTheme.typography.titleMedium, color = p.inkPrimary)
                                Switch(
                                    checked = recipe.text.enabled,
                                    onCheckedChange = { enabled ->
                                        onUpdateRecipe {
                                            it.copy(
                                                text = it.text.copy(
                                                    enabled = enabled,
                                                    content = if (enabled && it.text.content.isBlank()) "STILL" else it.text.content
                                                )
                                            )
                                        }
                                    },
                                    colors = SwitchDefaults.colors(checkedTrackColor = p.accentPrimary)
                                )
                            }
                            if (recipe.text.enabled) {
                                OutlinedTextField(
                                    value = recipe.text.content,
                                    onValueChange = { txt -> onUpdateRecipeLive { it.copy(text = it.text.copy(content = txt)) } },
                                    placeholder = { Text(strings.customTextHint) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                // Quick text color swatches
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    listOf("#FFFFFF", "#F2EFEA", "#161513", "#B85C43", "#2D5E8C", "#D9B97E").forEach { hex ->
                                        val isSel = recipe.text.colorHex.equals(hex, ignoreCase = true)
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .clip(CircleShape)
                                                .background(Color(parseColorSafe(hex)))
                                                .border(if (isSel) 2.5.dp else 1.dp, if (isSel) p.accentPrimary else p.borderHairline, CircleShape)
                                                .clickable { onUpdateRecipe { it.copy(text = it.text.copy(colorHex = hex)) } }
                                        )
                                    }
                                }
                                // Preset English & Hindi quick words (no keyboard forced!)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(SeedCatalog.presetTextsEn + SeedCatalog.presetTextsHi) { word ->
                                        MatteChip(
                                            label = word,
                                            selected = recipe.text.content == word,
                                            onClick = { onUpdateRecipe { it.copy(text = it.text.copy(content = word)) } }
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = { showFontPicker = true },
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, p.borderHairline)
                                ) {
                                    Icon(Icons.Rounded.TextFields, contentDescription = null, tint = p.inkPrimary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("${strings.chooseFont}: ${SeedCatalog.fontById(recipe.text.fontId).displayName}", color = p.inkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    MatteChip(
                                        label = strings.depthBehind,
                                        selected = recipe.text.depthBehind,
                                        onClick = { onUpdateRecipe { it.copy(text = it.text.copy(depthBehind = true)) } }
                                    )
                                    MatteChip(
                                        label = strings.textInFront,
                                        selected = !recipe.text.depthBehind,
                                        onClick = { onUpdateRecipe { it.copy(text = it.text.copy(depthBehind = false)) } }
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    TextAlignMode.entries.forEach { al ->
                                        MatteChip(
                                            label = al.name,
                                            selected = recipe.text.align == al,
                                            onClick = { onUpdateRecipe { it.copy(text = it.text.copy(align = al)) } }
                                        )
                                    }
                                }
                                MatteSliderRow(
                                    label = strings.fontSize,
                                    value = recipe.text.fontSizeSp,
                                    valueRange = 28f..140f,
                                    formattedValue = "${recipe.text.fontSizeSp.toInt()} sp",
                                    onValueChange = { v -> onUpdateRecipeLive { it.copy(text = it.text.copy(fontSizeSp = v)) } }
                                )
                                MatteSliderRow(
                                    label = strings.tracking,
                                    value = recipe.text.letterSpacing,
                                    valueRange = -0.02f..0.3f,
                                    formattedValue = "%.2f".format(recipe.text.letterSpacing),
                                    onValueChange = { v -> onUpdateRecipeLive { it.copy(text = it.text.copy(letterSpacing = v)) } }
                                )
                                MatteSliderRow(
                                    label = strings.verticalPos,
                                    value = recipe.text.yOffset,
                                    valueRange = 0.16f..0.82f,
                                    formattedValue = "${(recipe.text.yOffset * 100).toInt()}%",
                                    onValueChange = { v -> onUpdateRecipeLive { it.copy(text = it.text.copy(yOffset = v)) } }
                                )
                            }
                        }

                        StudioPanelTab.SIZE -> {
                            Text(strings.photoToArt, style = MaterialTheme.typography.titleMedium, color = p.inkPrimary)
                            Text(
                                text = "Turn any photo into offline Silkscreen, Mosaic, Ink Sketch, Halftone, Topo Lines, or Dual-Tone wallpaper.",
                                style = MaterialTheme.typography.bodySmall,
                                color = p.inkSecondary
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, p.borderHairline)
                                ) {
                                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = p.inkPrimary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(if (recipe.photoPath != null) "Change Photo" else "Pick Photo", color = p.inkPrimary, maxLines = 1)
                                }
                                if (recipe.photoPath != null) {
                                    OutlinedButton(
                                        onClick = { onUpdateRecipe { it.copy(photoPath = null, photoPreset = PhotoPreset.NONE) } },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, p.borderHairline)
                                    ) {
                                        Text("Clear", color = p.statusError)
                                    }
                                }
                            }
                            if (recipe.photoPath != null) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(PhotoPreset.entries.filter { it != PhotoPreset.NONE }) { pp ->
                                        MatteChip(
                                            label = pp.label,
                                            selected = recipe.photoPreset == pp,
                                            onClick = { onUpdateRecipe { it.copy(photoPreset = pp) } }
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Button(
                                onClick = { showExportSheet = true },
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = p.accentPrimary, contentColor = p.onAccentPrimary)
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("${strings.export} · 4K / Desktop / Watch / QR")
                            }
                        }
                    }
                    Spacer(Modifier.height(104.dp))
                    Spacer(Modifier.navigationBarsPadding())
                }
            }
        }
    }

    if (showFontPicker) {
        FontPickerDialog(
            selectedFontId = recipe.text.fontId,
            strings = strings,
            onSelect = { fontId ->
                onUpdateRecipe { it.copy(text = it.text.copy(fontId = fontId)) }
                showFontPicker = false
            },
            onDismiss = { showFontPicker = false }
        )
    }

    if (showExportSheet) {
        ExportAndShareDialog(
            recipe = recipe,
            defaultFormat = exportFormat,
            strings = strings,
            onApply = { target, pair ->
                onApply(target, pair)
                showExportSheet = false
            },
            onSave = { preset, fmt, pair ->
                onSaveExport(preset, fmt, pair)
                showExportSheet = false
            },
            onShareImage = { fmt ->
                onShareImage(fmt)
                showExportSheet = false
            },
            onShareCode = { GalleryExporter.shareSeedCodeText(context, recipe.code) },
            onDismiss = { showExportSheet = false }
        )
    }
}

@Composable
private fun FontPickerDialog(
    selectedFontId: String,
    strings: AppStrings,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalMattePalette.current
    val context = LocalContext.current
    var showHindi by remember { mutableStateOf(SeedCatalog.fontById(selectedFontId).isHindi) }
    val list = remember(showHindi) { SeedCatalog.fonts.filter { it.isHindi == showHindi } }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().height(540.dp),
            shape = RoundedCornerShape(24.dp),
            color = p.surfaceCard,
            border = BorderStroke(1.dp, p.borderHairline)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.chooseFont, style = MaterialTheme.typography.titleMedium, color = p.inkPrimary)
                    IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Close", tint = p.inkPrimary) }
                }
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MatteChip(label = strings.englishFonts, selected = !showHindi, onClick = { showHindi = false }, modifier = Modifier.weight(1f))
                    MatteChip(label = strings.hindiFonts, selected = showHindi, onClick = { showHindi = true }, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(6.dp))
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(p.borderHairline))
                LazyColumn(
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(list, key = { it.id }) { f: SeedWallFont ->
                        val resId = remember(f.id) { context.resources.getIdentifier(f.id, "font", context.packageName) }
                        val family = remember(resId) {
                            if (resId != 0) runCatching { FontFamily(Font(resId)) }.getOrDefault(FontFamily.Default)
                            else FontFamily.Default
                        }
                        val isSel = f.id == selectedFontId
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelect(f.id) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSel) p.surfaceElevated else p.surfaceCard,
                            border = BorderStroke(if (isSel) 1.5.dp else 1.dp, if (isSel) p.accentPrimary else p.borderHairline)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = f.sampleText,
                                        fontFamily = family,
                                        fontSize = 22.sp,
                                        color = p.inkPrimary,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "${f.displayName} · ${f.category}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = p.inkSecondary
                                    )
                                }
                                if (isSel) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = p.accentPrimary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExportAndShareDialog(
    recipe: WallpaperRecipe,
    defaultFormat: ExportFormat,
    strings: AppStrings,
    onApply: (WallpaperTarget, Boolean) -> Unit,
    onSave: (ExportSizePreset, ExportFormat, Boolean) -> Unit,
    onShareImage: (ExportFormat) -> Unit,
    onShareCode: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = LocalMattePalette.current
    var preset by remember { mutableStateOf(ExportSizePreset.PORTRAIT_4K) }
    var format by remember { mutableStateOf(defaultFormat) }
    var target by remember { mutableStateOf(WallpaperTarget.BOTH) }
    val qrBitmap = remember(recipe) { QrCodec.encodeQr(SeedCodec.toQrPayload(recipe), 280) }
    val estMb = GalleryExporter.estimateSizeMb(preset.width, preset.height, format)

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
            shape = RoundedCornerShape(24.dp),
            color = p.surfaceCard,
            border = BorderStroke(1.dp, p.borderHairline)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("${strings.apply} & ${strings.export}", style = MaterialTheme.typography.titleMedium, color = p.inkPrimary)
                    IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Close", tint = p.inkPrimary) }
                }

                // Apply target
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WallpaperTarget.entries.forEach { t ->
                        val lbl = when (t) {
                            WallpaperTarget.HOME -> strings.homeScreen
                            WallpaperTarget.LOCK -> strings.lockScreen
                            WallpaperTarget.BOTH -> strings.bothScreens
                        }
                        MatteChip(label = lbl, selected = target == t, onClick = { target = t }, modifier = Modifier.weight(1f))
                    }
                }
                Button(
                    onClick = { onApply(target, target == WallpaperTarget.BOTH) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = p.accentPrimary, contentColor = p.onAccentPrimary)
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.apply, fontWeight = FontWeight.Bold)
                }

                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(p.borderHairline))

                // Export size presets
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ExportSizePreset.entries) { pr ->
                        MatteChip(label = pr.label, selected = preset == pr, onClick = { preset = pr })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExportFormat.entries.forEach { fmt ->
                        MatteChip(label = fmt.label, selected = format == fmt, onClick = { format = fmt }, modifier = Modifier.weight(1f))
                    }
                }
                Text(
                    text = "${preset.width}×${preset.height} px  ·  ~${"%.1f".format(estMb)} MB",
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = p.inkSecondary
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onSave(preset, format, false) },
                        modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, p.borderHairline)
                    ) { Text(strings.save4k, color = p.inkPrimary, maxLines = 1) }
                    OutlinedButton(
                        onClick = { onSave(preset, format, true) },
                        modifier = Modifier.weight(1f).heightIn(min = 46.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, p.borderHairline)
                    ) { Text("Pair", color = p.inkPrimary, maxLines = 1) }
                }

                // Offline QR Seed Sharing
                if (qrBitmap != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(p.surfaceElevated)
                            .border(1.dp, p.borderHairline, RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            bitmap = qrBitmap.asImageBitmap(),
                            contentDescription = "Seed QR",
                            modifier = Modifier.size(72.dp).clip(RoundedCornerShape(8.dp))
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(recipe.code, style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace), color = p.inkPrimary)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                MatteChip(label = "Code", selected = false, leadingIcon = Icons.Rounded.Share, onClick = onShareCode)
                                MatteChip(label = "Img", selected = false, leadingIcon = Icons.Rounded.IosShare, onClick = { onShareImage(format) })
                            }
                        }
                    }
                }
            }
        }
    }
}
