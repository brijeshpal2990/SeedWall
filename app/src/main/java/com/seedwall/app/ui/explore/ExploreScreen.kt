package com.seedwall.app.ui.explore

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.seedwall.app.domain.model.DynamicMode
import com.seedwall.app.domain.model.EngineType
import com.seedwall.app.domain.model.ExportFormat
import com.seedwall.app.domain.model.ExportSizePreset
import com.seedwall.app.domain.model.WallpaperRecipe
import com.seedwall.app.domain.model.WallpaperTarget
import com.seedwall.app.i18n.AppStrings
import com.seedwall.app.motion.LocalMotionSettings
import com.seedwall.app.ui.components.MatteCard
import com.seedwall.app.ui.components.MatteChip
import com.seedwall.app.ui.components.WallpaperThumbnail
import com.seedwall.app.ui.theme.LocalMattePalette

private enum class ExploreFilter(val key: String) {
    ALL("ALL"),
    TERRAIN("TERRAIN"),
    BOTANIC("BOTANIC"),
    PRISM("PRISM"),
    RIPPLE("RIPPLE"),
    TOPO("TOPO"),
    WAVES("WAVES"),
    FLOW("FLOW"),
    GEO("GEO"),
    NOISE("NOISE"),
    COSMO("COSMO"),
    AMOLED("AMOLED"),
    TEXT("TEXT"),
    DYNAMIC("DYNAMIC")
}

@Composable
fun ExploreScreen(
    recipes: List<WallpaperRecipe>,
    strings: AppStrings,
    exportFormat: ExportFormat,
    onOpenQrImport: () -> Unit,
    onPickPhotoToArt: (android.net.Uri) -> Unit,
    onGenerateMore: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleFavorite: (WallpaperRecipe) -> Unit,
    onEditInStudio: (WallpaperRecipe) -> Unit,
    onShuffleInstant: () -> Unit,
    onApply: (WallpaperRecipe, WallpaperTarget, Boolean) -> Unit,
    onSave4k: (WallpaperRecipe, ExportSizePreset, ExportFormat) -> Unit,
    onOverlayChanged: (Boolean) -> Unit
) {
    val p = LocalMattePalette.current
    val motion = LocalMotionSettings.current
    var activeFilter by remember { mutableStateOf(ExploreFilter.ALL) }
    var previewIndex by remember { mutableStateOf<Int?>(null) }
    val gridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    val photoPicker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onPickPhotoToArt(uri) }

    val filtered = remember(recipes, activeFilter) {
        when (activeFilter) {
            ExploreFilter.ALL -> recipes
            ExploreFilter.TERRAIN -> recipes.filter { it.engine == EngineType.TERRAIN }
            ExploreFilter.BOTANIC -> recipes.filter { it.engine == EngineType.BOTANIC }
            ExploreFilter.PRISM -> recipes.filter { it.engine == EngineType.PRISM }
            ExploreFilter.RIPPLE -> recipes.filter { it.engine == EngineType.RIPPLE }
            ExploreFilter.TOPO -> recipes.filter { it.engine == EngineType.TOPO }
            ExploreFilter.WAVES -> recipes.filter { it.engine == EngineType.WAVES }
            ExploreFilter.FLOW -> recipes.filter { it.engine == EngineType.FLOW }
            ExploreFilter.GEO -> recipes.filter { it.engine == EngineType.GEO }
            ExploreFilter.NOISE -> recipes.filter { it.engine == EngineType.NOISE }
            ExploreFilter.COSMO -> recipes.filter { it.engine == EngineType.COSMO }
            ExploreFilter.AMOLED -> recipes.filter { it.amoledBlack }
            ExploreFilter.TEXT -> recipes.filter { it.text.enabled }
            ExploreFilter.DYNAMIC -> recipes.filter { it.dynamicMode != DynamicMode.NONE }
        }
    }

    androidx.compose.runtime.LaunchedEffect(activeFilter) {
        gridState.scrollToItem(0)
    }

    val isPreviewOpen = previewIndex != null
    androidx.compose.runtime.LaunchedEffect(isPreviewOpen) { onOverlayChanged(isPreviewOpen) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(p.bgCanvas)
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Compact Matte Header with Photo-to-Art shortcut
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 6.dp, top = 10.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = strings.appName,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.5).sp
                        ),
                        color = p.inkPrimary
                    )
                    Text(
                        text = "${recipes.size} designs · 10 engines",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = p.inkSecondary
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        photoPicker.launch(
                            androidx.activity.result.PickVisualMediaRequest(
                                androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly
                            )
                        )
                    }) {
                        Icon(
                            androidx.compose.material.icons.Icons.Rounded.AddPhotoAlternate,
                            contentDescription = strings.photoToArt,
                            tint = p.inkPrimary
                        )
                    }
                    IconButton(onClick = onOpenQrImport) {
                        Icon(Icons.Rounded.QrCodeScanner, contentDescription = strings.importSeedQr, tint = p.inkPrimary)
                    }
                    IconButton(onClick = onToggleTheme) {
                        Icon(Icons.Rounded.Brightness4, contentDescription = strings.themeLabel, tint = p.inkPrimary)
                    }
                }
            }

            // Horizontal filter chips (ALL 10 engines!)
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val filterLabels = listOf(
                    ExploreFilter.ALL to strings.filterAll,
                    ExploreFilter.TERRAIN to "Terrain",
                    ExploreFilter.BOTANIC to "Botanic",
                    ExploreFilter.PRISM to "Prism",
                    ExploreFilter.RIPPLE to "Ripple",
                    ExploreFilter.TOPO to "Topo",
                    ExploreFilter.WAVES to "Waves",
                    ExploreFilter.FLOW to "Flow",
                    ExploreFilter.GEO to "Geo",
                    ExploreFilter.AMOLED to strings.filterAmoled,
                    ExploreFilter.NOISE to "Grain",
                    ExploreFilter.COSMO to "Cosmo",
                    ExploreFilter.TEXT to strings.filterText,
                    ExploreFilter.DYNAMIC to strings.filterDynamic
                )
                items(filterLabels, key = { it.first.key }) { (filter, label) ->
                    MatteChip(
                        label = label,
                        selected = activeFilter == filter,
                        onClick = { activeFilter = filter }
                    )
                }
            }

            // Butter-smooth 2-Column Matte Portrait Grid
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                state = gridState,
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(
                    items = filtered,
                    key = { it.id.ifBlank { "${it.code}_${it.seed}" } },
                    contentType = { "wallpaper_card" }
                ) { recipe ->
                    MatteCard(
                        cornerRadius = 16.dp,
                        onClick = {
                            val idx = filtered.indexOfFirst { it.id == recipe.id && it.seed == recipe.seed }
                            previewIndex = idx.coerceAtLeast(0)
                        }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(0.64f)
                        ) {
                            WallpaperThumbnail(
                                recipe = recipe,
                                widthPx = 220,
                                heightPx = 344,
                                draftMode = true,
                                modifier = Modifier.fillMaxSize()
                            )
                            if (recipe.dynamicMode != DynamicMode.NONE) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFF161513),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(8.dp)
                                ) {
                                    Text(
                                        text = recipe.dynamicMode.label,
                                        color = Color(0xFFF4F2EE),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        // Solid opaque matte footer strip (NO translucency!)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(p.borderHairline)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(p.surfaceCard)
                                .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = recipe.code,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = p.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { onToggleFavorite(recipe) },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = if (recipe.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = "Favorite",
                                    tint = if (recipe.isFavorite) p.inkPrimary else p.inkSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
                item(
                    span = { androidx.compose.foundation.lazy.grid.GridItemSpan(2) },
                    key = "generate_more_footer",
                    contentType = "footer"
                ) {
                    OutlinedButton(
                        onClick = onGenerateMore,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .heightIn(min = 50.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, p.borderHairline)
                    ) {
                        Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = p.inkPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Generate 20 More Offline Designs", color = p.inkPrimary, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Solid dark matte floating Shuffle capsule pill (bottom-right with clean clearance)
        Surface(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 14.dp)
                .heightIn(min = 48.dp)
                .clip(CircleShape)
                .clickable { onShuffleInstant() },
            shape = CircleShape,
            color = p.accentPrimary,
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = p.onAccentPrimary, modifier = Modifier.size(18.dp))
                Text(
                    text = strings.shuffle,
                    style = MaterialTheme.typography.labelLarge,
                    color = p.onAccentPrimary
                )
            }
        }
    }

    // Full-screen swipeable preview dialog
    AnimatedVisibility(
        visible = previewIndex != null && filtered.isNotEmpty(),
        enter = fadeIn() + scaleIn(motion.bouncySpring(), initialScale = 0.94f),
        exit = fadeOut() + scaleOut(motion.quickTickSpring(), targetScale = 0.94f)
    ) {
        val start = (previewIndex ?: 0).coerceIn(0, (filtered.size - 1).coerceAtLeast(0))
        WallpaperPreviewModal(
            recipes = filtered,
            initialIndex = start,
            strings = strings,
            exportFormat = exportFormat,
            onDismiss = { previewIndex = null },
            onToggleFavorite = onToggleFavorite,
            onEditInStudio = {
                previewIndex = null
                onEditInStudio(it)
            },
            onApply = { r, target -> onApply(r, target, false) },
            onSave = { r -> onSave4k(r, ExportSizePreset.PORTRAIT_4K, exportFormat) }
        )
    }
}

@Composable
private fun WallpaperPreviewModal(
    recipes: List<WallpaperRecipe>,
    initialIndex: Int,
    strings: AppStrings,
    exportFormat: ExportFormat,
    onDismiss: () -> Unit,
    onToggleFavorite: (WallpaperRecipe) -> Unit,
    onEditInStudio: (WallpaperRecipe) -> Unit,
    onApply: (WallpaperRecipe, WallpaperTarget) -> Unit,
    onSave: (WallpaperRecipe) -> Unit
) {
    val p = LocalMattePalette.current
    val pagerState = rememberPagerState(initialPage = initialIndex) { recipes.size }
    var showClock by remember { mutableStateOf(true) }
    var selectedTarget by remember { mutableStateOf(WallpaperTarget.BOTH) }
    val current = recipes.getOrElse(pagerState.currentPage) { recipes.first() }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(p.bgCanvas)
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                WallpaperThumbnail(
                    recipe = recipes[page],
                    widthPx = 540,
                    heightPx = 1080,
                    includeClockSafeOverlay = showClock,
                    useCache = false,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Solid matte top bar (zero frosted glass!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = p.surfaceCard,
                    border = BorderStroke(1.dp, p.borderHairline),
                    modifier = Modifier.size(44.dp).clickable { onDismiss() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = p.inkPrimary)
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = p.surfaceCard,
                    border = BorderStroke(1.dp, p.borderHairline),
                    modifier = Modifier.clickable { showClock = !showClock }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = if (showClock) p.statusInfo else p.inkSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${strings.clockSafe} · ${current.code}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                            color = p.inkPrimary
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = p.surfaceCard,
                    border = BorderStroke(1.dp, p.borderHairline),
                    modifier = Modifier.size(44.dp).clickable { onToggleFavorite(current) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            if (current.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = p.inkPrimary
                        )
                    }
                }
            }

            // Solid opaque matte bottom action sheet
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = p.surfaceCard,
                border = BorderStroke(1.dp, p.borderHairline),
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        WallpaperTarget.entries.forEach { t ->
                            val lbl = when (t) {
                                WallpaperTarget.HOME -> strings.homeScreen
                                WallpaperTarget.LOCK -> strings.lockScreen
                                WallpaperTarget.BOTH -> strings.bothScreens
                            }
                            MatteChip(
                                label = lbl,
                                selected = selectedTarget == t,
                                onClick = { selectedTarget = t },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onEditInStudio(current) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, p.borderHairline)
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = p.inkPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.editInStudio, color = p.inkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = { onSave(current) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, p.borderHairline)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = strings.save4k, tint = p.inkPrimary, modifier = Modifier.size(18.dp))
                        }
                    }
                    Button(
                        onClick = { onApply(current, selectedTarget) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = p.accentPrimary,
                            contentColor = p.onAccentPrimary
                        )
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("${strings.apply} · ${exportFormat.name}", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
