package com.seedwall.app.ui.explore

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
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
import kotlinx.coroutines.launch

private enum class ExploreFilter(val label: String, val engine: EngineType? = null) {
    ALL("All"),
    AURORA("Aurora", EngineType.AURORA),
    ARCH("Arch", EngineType.ARCH),
    MARBLE("Marble", EngineType.MARBLE),
    BEAM("Beam", EngineType.AMOLED_BEAM),
    PEAKS("Peaks", EngineType.MOUNTAIN),
    HORIZON("Horizon", EngineType.HORIZON),
    ORIGAMI("Origami", EngineType.ORIGAMI),
    MESH("Mesh", EngineType.MESH),
    CRYSTAL("Crystal", EngineType.VORONOI),
    LEAVES("Leaves", EngineType.LEAVES),
    BOKEH("Bokeh", EngineType.BOKEH),
    MANDALA("Mandala", EngineType.MANDALA),
    AMOLED("AMOLED"),
    TEXT("Text"),
    DYNAMIC("Dynamic"),
    TOPO("Topo", EngineType.TOPO),
    WAVES("Waves", EngineType.WAVES),
    FLOW("Flow", EngineType.FLOW),
    GEO("Geo", EngineType.GEO),
    TERRAIN("Terrain", EngineType.TERRAIN),
    BOTANIC("Botanic", EngineType.BOTANIC),
    PRISM("Prism", EngineType.PRISM),
    RIPPLE("Ripple", EngineType.RIPPLE),
    COSMO("Cosmo", EngineType.COSMO),
    NOISE("Grain", EngineType.NOISE)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ExploreScreen(
    recipes: List<WallpaperRecipe>,
    strings: AppStrings,
    exportFormat: ExportFormat,
    compactGrid: Boolean,
    onToggleCompactGrid: () -> Unit,
    onOpenQrImport: () -> Unit,
    onPickPhotoToArt: (android.net.Uri) -> Unit,
    onGenerateFiveFresh: () -> Unit,
    onMarkSeen: (WallpaperRecipe) -> Unit,
    onMarkAllSeen: () -> Unit,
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
    val scope = rememberCoroutineScope()
    val config = LocalConfiguration.current
    val deviceAspect = remember(config.screenWidthDp, config.screenHeightDp) {
        (config.screenWidthDp.toFloat() / config.screenHeightDp.coerceAtLeast(1).toFloat()).coerceIn(0.44f, 0.56f)
    }
    val thumbWidth = if (compactGrid) 360 else 540
    val thumbHeight = (thumbWidth / deviceAspect).toInt().coerceIn(640, 1280)

    var activeFilter by remember { mutableStateOf(ExploreFilter.ALL) }
    var previewIndex by remember { mutableStateOf<Int?>(null) }
    val gridState = rememberLazyGridState()
    val photoPicker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onPickPhotoToArt(uri) }

    val unseenCount = remember(recipes) { recipes.count { it.isUnseenNew } }
    val filtered = remember(recipes, activeFilter) {
        when (activeFilter) {
            ExploreFilter.ALL -> recipes
            ExploreFilter.AMOLED -> recipes.filter { it.amoledBlack }
            ExploreFilter.TEXT -> recipes.filter { it.text.enabled }
            ExploreFilter.DYNAMIC -> recipes.filter { it.dynamicMode != DynamicMode.NONE }
            else -> recipes.filter { it.engine == activeFilter.engine }
        }
    }

    LaunchedEffect(activeFilter) { gridState.scrollToItem(0) }
    LaunchedEffect(previewIndex != null) { onOverlayChanged(previewIndex != null) }

    // Subtle shimmer animation shared smoothly across all NEW glowing cards
    val shimmerShift by rememberInfiniteTransition(label = "newShimmer").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "newShift"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(p.bgCanvas)
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Sticky Header with permanent +5 Fresh button (zero scroll needed!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 10.dp, top = 10.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = strings.appName,
                            style = MaterialTheme.typography.headlineSmall,
                            color = p.inkPrimary,
                            maxLines = 1
                        )
                        Surface(
                            shape = CircleShape,
                            color = p.accentContainer
                        ) {
                            Text(
                                text = "v2.0",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.ExtraBold),
                                color = p.onAccentContainer,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = "${recipes.size} designs · 22 engines",
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = p.inkSecondary
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = p.accentPrimary,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .clip(CircleShape)
                            .clickable {
                                activeFilter = ExploreFilter.ALL
                                onGenerateFiveFresh()
                                scope.launch { gridState.animateScrollToItem(0) }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = p.onAccentPrimary, modifier = Modifier.size(15.dp))
                            Text(
                                text = "+5 Fresh",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = p.onAccentPrimary,
                                maxLines = 1
                            )
                        }
                    }
                    IconButton(onClick = {
                        photoPicker.launch(
                            androidx.activity.result.PickVisualMediaRequest(
                                androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly
                            )
                        )
                    }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = strings.photoToArt, tint = p.inkPrimary, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onToggleTheme, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Rounded.Brightness4, contentDescription = strings.themeLabel, tint = p.inkPrimary, modifier = Modifier.size(20.dp))
                    }
                }
            }

            // Filter Chips + 2-Col / 3-Col Grid Density Switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 12.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LazyRow(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    items(ExploreFilter.entries, key = { it.name }) { filter ->
                        MatteChip(
                            label = if (filter == ExploreFilter.ALL) strings.filterAll else filter.label,
                            selected = activeFilter == filter,
                            onClick = { activeFilter = filter }
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = p.surfaceCard,
                    border = BorderStroke(1.dp, p.borderHairline),
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onToggleCompactGrid() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (compactGrid) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                            contentDescription = "Toggle grid size",
                            tint = p.inkPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // Cumulative NEW Unseen Banner (5 -> 10 -> 15)
            AnimatedVisibility(visible = unseenCount > 0) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = p.accentContainer,
                    border = BorderStroke(1.dp, p.accentPrimary.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = p.onAccentContainer, modifier = Modifier.size(15.dp))
                            Text(
                                text = "$unseenCount New Wallpaper${if (unseenCount == 1) "" else "s"} at top",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum"),
                                color = p.onAccentContainer
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = p.surfaceCard,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onMarkAllSeen() }
                        ) {
                            Text(
                                text = "Mark seen",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = p.accentPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Razor-sharp 9:20 Real Aspect Ratio Portrait Grid (starts cleanly at top index 0!)
            LazyVerticalGrid(
                columns = GridCells.Fixed(if (compactGrid) 3 else 2),
                state = gridState,
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 108.dp),
                horizontalArrangement = Arrangement.spacedBy(if (compactGrid) 8.dp else 11.dp),
                verticalArrangement = Arrangement.spacedBy(if (compactGrid) 8.dp else 11.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(
                    items = filtered,
                    key = { it.id.ifBlank { "${it.code}_${it.seed}" } },
                    contentType = { "wallpaper_card" }
                ) { recipe ->
                    val corner = if (compactGrid) 14.dp else 18.dp
                    val outerMod = if (recipe.isUnseenNew) {
                        val glowBrush = Brush.linearGradient(
                            colors = listOf(p.glowPrimary, p.glowSecondary, p.accentPrimary, p.glowPrimary),
                            start = Offset(0f, shimmerShift * 360f),
                            end = Offset(360f, (1f - shimmerShift) * 360f)
                        )
                        Modifier
                            .clip(RoundedCornerShape(corner + 3.dp))
                            .background(glowBrush)
                            .padding(3.dp)
                    } else {
                        Modifier
                    }

                    Box(modifier = outerMod) {
                        MatteCard(
                            cornerRadius = corner,
                            modifier = Modifier.combinedClickable(
                                onClick = {
                                    val idx = filtered.indexOfFirst { it.id == recipe.id && it.seed == recipe.seed }
                                    previewIndex = idx.coerceAtLeast(0)
                                    if (recipe.isUnseenNew) onMarkSeen(recipe)
                                },
                                onDoubleClick = { onToggleFavorite(recipe) }
                            )
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(deviceAspect)
                            ) {
                                WallpaperThumbnail(
                                    recipe = recipe,
                                    widthPx = thumbWidth,
                                    heightPx = thumbHeight,
                                    draftMode = false,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (recipe.isUnseenNew) {
                                    Surface(
                                        shape = CircleShape,
                                        color = p.accentPrimary,
                                        shadowElevation = 3.dp,
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(6.dp)
                                    ) {
                                        Text(
                                            text = "NEW",
                                            color = p.onAccentPrimary,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = if (compactGrid) 8.sp else 9.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                letterSpacing = 0.5.sp
                                            ),
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                } else if (recipe.dynamicMode != DynamicMode.NONE && !compactGrid) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color(0xFF161513),
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(7.dp)
                                    ) {
                                        Text(
                                            text = recipe.dynamicMode.label,
                                            color = Color(0xFFF4F2EE),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                if (!compactGrid) {
                                    IconButton(
                                        onClick = { onToggleFavorite(recipe) },
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .background(if (recipe.isFavorite) p.statusError else Color(0x88141210))
                                    ) {
                                        Icon(
                                            imageVector = if (recipe.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                            contentDescription = "Favorite",
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                            if (!compactGrid) {
                                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(p.borderHairline))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(p.surfaceCard)
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = recipe.title.ifBlank { recipe.engine.label },
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = p.inkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = recipe.code,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontSize = 9.5.sp,
                                                fontFamily = FontFamily.Monospace,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = p.inkSecondary,
                                            maxLines = 1
                                        )
                                    }
                                    if (recipe.palette.size >= 3) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                            recipe.palette.drop(1).take(3).forEach { hex ->
                                                val dotCol = runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(p.inkSecondary)
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(dotCol)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Solid tactile bottom-right quick Shuffle & QR pills
        Row(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 14.dp, bottom = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = p.surfaceCard,
                border = BorderStroke(1.dp, p.borderHairline),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .clickable { onOpenQrImport() }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.QrCodeScanner, contentDescription = strings.importSeedQr, tint = p.inkPrimary, modifier = Modifier.size(20.dp))
                }
            }
            Surface(
                modifier = Modifier
                    .heightIn(min = 46.dp)
                    .clip(CircleShape)
                    .clickable { onShuffleInstant() },
                shape = CircleShape,
                color = p.accentPrimary,
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Shuffle, contentDescription = null, tint = p.onAccentPrimary, modifier = Modifier.size(18.dp))
                    Text(text = strings.shuffle, style = MaterialTheme.typography.labelLarge, color = p.onAccentPrimary)
                }
            }
        }
    }

    // Full-screen swipeable real-aspect Lock-Screen preview
    AnimatedVisibility(
        visible = previewIndex != null && filtered.isNotEmpty(),
        enter = fadeIn() + scaleIn(motion.bouncySpring(), initialScale = 0.94f),
        exit = fadeOut() + scaleOut(motion.quickTickSpring(), targetScale = 0.94f)
    ) {
        val start = (previewIndex ?: 0).coerceIn(0, (filtered.size - 1).coerceAtLeast(0))
        WallpaperPreviewModal(
            recipes = filtered,
            initialIndex = start,
            deviceAspect = deviceAspect,
            strings = strings,
            exportFormat = exportFormat,
            onMarkSeen = onMarkSeen,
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
    deviceAspect: Float,
    strings: AppStrings,
    exportFormat: ExportFormat,
    onMarkSeen: (WallpaperRecipe) -> Unit,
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

    LaunchedEffect(pagerState.currentPage) {
        recipes.getOrNull(pagerState.currentPage)?.let { if (it.isUnseenNew) onMarkSeen(it) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val rw = 720
                val rh = (rw / deviceAspect).toInt().coerceIn(1280, 1700)
                WallpaperThumbnail(
                    recipe = recipes[page],
                    widthPx = rw,
                    heightPx = rh,
                    includeClockSafeOverlay = showClock,
                    useCache = false,
                    draftMode = false,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Solid matte top controls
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
                    modifier = Modifier.size(44.dp).clip(CircleShape).clickable { onDismiss() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = p.inkPrimary)
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = p.surfaceCard,
                    border = BorderStroke(1.dp, p.borderHairline)
                ) {
                    Text(
                        text = current.code,
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
                        color = p.inkPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = if (showClock) p.accentPrimary else p.surfaceCard,
                        border = BorderStroke(1.dp, if (showClock) p.accentPrimary else p.borderHairline),
                        modifier = Modifier.size(44.dp).clip(CircleShape).clickable { showClock = !showClock }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Schedule, contentDescription = "Clock", tint = if (showClock) p.onAccentPrimary else p.inkPrimary, modifier = Modifier.size(20.dp))
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = p.surfaceCard,
                        border = BorderStroke(1.dp, p.borderHairline),
                        modifier = Modifier.size(44.dp).clip(CircleShape).clickable { onToggleFavorite(current) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                if (current.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Favorite",
                                tint = if (current.isFavorite) p.statusError else p.inkPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // Solid matte bottom action card
            Surface(
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = p.surfaceCard,
                border = BorderStroke(1.dp, p.borderHairline),
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = current.title.ifBlank { current.engine.label },
                                style = MaterialTheme.typography.titleMedium,
                                color = p.inkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${current.engine.label} · ${exportFormat.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = p.inkSecondary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            current.palette.take(4).forEach { hex ->
                                val col = runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(p.inkSecondary)
                                Box(modifier = Modifier.size(16.dp).clip(CircleShape).background(col))
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WallpaperTarget.entries.forEach { t ->
                            MatteChip(
                                label = t.label,
                                selected = selectedTarget == t,
                                onClick = { selectedTarget = t },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onEditInStudio(current) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, p.borderHairline)
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = p.inkPrimary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Studio", color = p.inkPrimary, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onSave(current) },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, p.borderHairline)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, tint = p.inkPrimary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Save 4K", color = p.inkPrimary, maxLines = 1)
                        }
                        Button(
                            onClick = { onApply(current, selectedTarget) },
                            modifier = Modifier.weight(1.2f).heightIn(min = 48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = p.accentPrimary, contentColor = p.onAccentPrimary)
                        ) {
                            Text("Set 4K", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
