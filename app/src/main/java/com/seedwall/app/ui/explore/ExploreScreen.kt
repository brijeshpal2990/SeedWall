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
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.itemsIndexed
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brightness4
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.seedwall.app.domain.model.DynamicMode
import com.seedwall.app.domain.model.EngineCategory
import com.seedwall.app.domain.model.EngineType
import com.seedwall.app.domain.model.ExportFormat
import com.seedwall.app.domain.model.ExportSizePreset
import com.seedwall.app.domain.model.WallpaperRecipe
import com.seedwall.app.domain.model.WallpaperTarget
import com.seedwall.app.i18n.AppStrings
import com.seedwall.app.motion.LocalMotionSettings
import com.seedwall.app.ui.components.MatteChip
import com.seedwall.app.ui.components.WallpaperThumbnail
import com.seedwall.app.ui.components.globalModalBlur
import com.seedwall.app.ui.theme.LocalMattePalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class ExploreChip(val label: String, val category: EngineCategory? = null) {
    ALL("All"),
    NATURE("Nature", EngineCategory.NATURE),
    SPACE("Space", EngineCategory.SPACE),
    ART("Art", EngineCategory.ART),
    ABSTRACT("Abstract", EngineCategory.ABSTRACT),
    MINIMAL("Minimal", EngineCategory.MINIMAL),
    AMOLED("AMOLED"),
    TEXT("Text"),
    DYNAMIC("Dynamic")
}

private enum class PreviewMockup(val label: String) {
    CLEAN("Clean"),
    LOCK("Lock"),
    HOME("Home")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ExploreScreen(
    recipes: List<WallpaperRecipe>,
    strings: AppStrings,
    exportFormat: ExportFormat,
    compactGrid: Boolean,
    edgeBlurEnabled: Boolean = true,
    onOpenSettings: () -> Unit = {},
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
    val clipboard = LocalClipboardManager.current
    val config = LocalConfiguration.current
    val deviceAspect = remember(config.screenWidthDp, config.screenHeightDp) {
        (config.screenWidthDp.toFloat() / config.screenHeightDp.coerceAtLeast(1).toFloat()).coerceIn(0.44f, 0.56f)
    }
    val thumbWidth = if (compactGrid) 340 else 480
    val thumbHeight = (thumbWidth / deviceAspect).toInt().coerceIn(600, 1120)

    var activeChip by remember { mutableStateOf(ExploreChip.ALL) }
    var activeEngine by remember { mutableStateOf<EngineType?>(null) }
    var showEngineBar by remember { mutableStateOf(false) }
    var previewIndex by remember { mutableStateOf<Int?>(null) }
    var quickMenuRecipe by remember { mutableStateOf<WallpaperRecipe?>(null) }

    val gridState = rememberLazyStaggeredGridState()
    var headerVisible by remember { mutableStateOf(true) }
    var scrollAccum by remember { mutableFloatStateOf(0f) }
    val showScrollTop by remember { derivedStateOf { gridState.firstVisibleItemIndex >= 4 } }

    val nestedScroll = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val dy = available.y
                scrollAccum = (scrollAccum + dy).coerceIn(-120f, 120f)
                if (scrollAccum < -36f && gridState.firstVisibleItemIndex > 0) {
                    headerVisible = false
                    scrollAccum = 0f
                } else if (scrollAccum > 24f || gridState.firstVisibleItemIndex == 0) {
                    headerVisible = true
                    scrollAccum = 0f
                }
                return Offset.Zero
            }
        }
    }

    val photoPicker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) onPickPhotoToArt(uri) }

    val unseenCount = remember(recipes) { recipes.count { it.isUnseenNew } }
    val enginesForChip = remember(activeChip) {
        if (activeChip.category != null) EngineType.entries.filter { it.category == activeChip.category }
        else EngineType.entries
    }
    val filtered = remember(recipes, activeChip, activeEngine) {
        if (activeEngine != null) {
            recipes.filter { it.engine == activeEngine }
        } else when (activeChip) {
            ExploreChip.ALL -> recipes
            ExploreChip.AMOLED -> recipes.filter { it.amoledBlack }
            ExploreChip.TEXT -> recipes.filter { it.text.enabled }
            ExploreChip.DYNAMIC -> recipes.filter { it.dynamicMode != DynamicMode.NONE }
            else -> recipes.filter { it.engine.category == activeChip.category }
        }
    }

    LaunchedEffect(activeChip, activeEngine) {
        gridState.scrollToItem(0)
        headerVisible = true
    }
    val anyOverlay = previewIndex != null || quickMenuRecipe != null
    LaunchedEffect(anyOverlay) { onOverlayChanged(anyOverlay) }

    // Shared shimmer for NEW unseen generated cards
    val shimmerShift by rememberInfiniteTransition(label = "newShimmer").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "newShift"
    )

    val topHeaderPadding = if (showEngineBar) 186.dp else 138.dp

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(p.bgCanvas)
            .nestedScroll(nestedScroll)
            .globalModalBlur(anyOverlay)
    ) {
        // Editorial Staggered 2-Column Masonry Grid
        LazyVerticalStaggeredGrid(
            state = gridState,
            columns = StaggeredGridCells.Fixed(if (compactGrid) 3 else 2),
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 12.dp,
                end = 12.dp,
                top = topHeaderPadding,
                bottom = 120.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalItemSpacing = 12.dp
        ) {
            itemsIndexed(
                items = filtered,
                key = { _, item -> item.id }
            ) { idx, recipe ->
                val aspect = when {
                    compactGrid -> deviceAspect
                    idx % 4 == 0 || idx % 4 == 3 -> 0.56f
                    else -> 0.68f
                }
                EditorialWallpaperCard(
                    recipe = recipe,
                    aspectRatio = aspect,
                    thumbWidth = thumbWidth,
                    thumbHeight = thumbHeight,
                    shimmerShift = shimmerShift,
                    onClick = { previewIndex = idx },
                    onLongClick = { quickMenuRecipe = recipe },
                    onDoubleTapFavorite = {
                        if (!recipe.isFavorite) onToggleFavorite(recipe)
                    },
                    onToggleFavorite = { onToggleFavorite(recipe) }
                )
            }
        }

        // Sticky Auto-Hiding Header — ZERO black strip across wallpapers!
        AnimatedVisibility(
            visible = headerVisible || gridState.firstVisibleItemIndex == 0,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = p.surfaceCard.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, p.borderHairline),
                        shadowElevation = 2.dp
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp)) {
                            Text(
                                text = strings.appName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = p.inkPrimary,
                                maxLines = 1
                            )
                            Text(
                                text = "${EngineType.entries.size} engines · ${recipes.size} offline",
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = p.inkSecondary,
                                maxLines = 1
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Permanent +5 Fresh button — always visible at the top!
                        Surface(
                            shape = CircleShape,
                            color = p.accentPrimary,
                            shadowElevation = 3.dp,
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .clip(CircleShape)
                                .clickable {
                                    onGenerateFiveFresh()
                                    scope.launch { gridState.animateScrollToItem(0) }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = p.onAccentPrimary, modifier = Modifier.size(15.dp))
                                Text(
                                    "+5",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = p.onAccentPrimary
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = p.surfaceCard.copy(alpha = 0.90f),
                            border = BorderStroke(1.dp, p.borderHairline),
                            modifier = Modifier.size(38.dp).clip(CircleShape).clickable { onToggleCompactGrid() }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    if (compactGrid) Icons.Rounded.ViewAgenda else Icons.Rounded.GridView,
                                    contentDescription = "Grid Density",
                                    tint = p.inkPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        // Visible GLOBAL SETTINGS GEAR right on Explore header!
                        Surface(
                            shape = CircleShape,
                            color = p.surfaceCard.copy(alpha = 0.90f),
                            border = BorderStroke(1.dp, p.borderHairline),
                            modifier = Modifier.size(38.dp).clip(CircleShape).clickable { onOpenSettings() }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.Settings, contentDescription = strings.settingsTitle, tint = p.inkPrimary, modifier = Modifier.size(19.dp))
                            }
                        }
                    }
                }

                // Category Chips + Quick Actions
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (unseenCount > 0) {
                        item {
                            MatteChip(
                                label = "Clear $unseenCount New",
                                selected = true,
                                leadingIcon = Icons.Rounded.Check,
                                onClick = onMarkAllSeen
                            )
                        }
                    }
                    items(ExploreChip.entries) { chip ->
                        MatteChip(
                            label = chip.label,
                            selected = activeEngine == null && activeChip == chip,
                            onClick = {
                                activeEngine = null
                                activeChip = chip
                            }
                        )
                    }
                    item {
                        MatteChip(
                            label = if (activeEngine != null) activeEngine!!.label else "Engines",
                            selected = showEngineBar || activeEngine != null,
                            leadingIcon = Icons.Rounded.Tune,
                            onClick = { showEngineBar = !showEngineBar }
                        )
                    }
                    item {
                        MatteChip(
                            label = "Shuffle",
                            selected = false,
                            leadingIcon = Icons.Rounded.Shuffle,
                            onClick = onShuffleInstant
                        )
                    }
                    item {
                        MatteChip(
                            label = "Photo",
                            selected = false,
                            leadingIcon = Icons.Rounded.AddPhotoAlternate,
                            onClick = {
                                photoPicker.launch(
                                    androidx.activity.result.PickVisualMediaRequest(
                                        androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly
                                    )
                                )
                            }
                        )
                    }
                    item {
                        MatteChip(
                            label = "QR",
                            selected = false,
                            leadingIcon = Icons.Rounded.QrCodeScanner,
                            onClick = onOpenQrImport
                        )
                    }
                    item {
                        MatteChip(
                            label = "Theme",
                            selected = false,
                            leadingIcon = Icons.Rounded.Brightness4,
                            onClick = onToggleTheme
                        )
                    }
                }

                // Expandable 65-Engine direct chip picker
                AnimatedVisibility(visible = showEngineBar) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item {
                            MatteChip(
                                label = "All (${enginesForChip.size})",
                                selected = activeEngine == null,
                                onClick = { activeEngine = null }
                            )
                        }
                        items(enginesForChip) { eng ->
                            MatteChip(
                                label = eng.label,
                                selected = activeEngine == eng,
                                onClick = { activeEngine = if (activeEngine == eng) null else eng }
                            )
                        }
                    }
                }
            }
        }

        // Floating Scroll-to-Top pill (positioned above bottom nav!)
        AnimatedVisibility(
            visible = showScrollTop && !anyOverlay,
            enter = scaleIn() + fadeIn(),
            exit = scaleOut() + fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(end = 16.dp, bottom = 96.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = p.surfaceCard,
                border = BorderStroke(1.dp, p.borderHairline),
                shadowElevation = 5.dp,
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable {
                        scope.launch {
                            gridState.animateScrollToItem(0)
                            headerVisible = true
                        }
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Top", tint = p.inkPrimary, modifier = Modifier.size(20.dp))
                }
            }
        }
    }

    // Long-press quick menu sheet
    quickMenuRecipe?.let { rec ->
        QuickActionSheet(
            recipe = rec,
            onDismiss = { quickMenuRecipe = null },
            onApply = { target ->
                onApply(rec, target, target == WallpaperTarget.BOTH)
                quickMenuRecipe = null
            },
            onSave = {
                onSave4k(rec, ExportSizePreset.PORTRAIT_4K, exportFormat)
                quickMenuRecipe = null
            },
            onEdit = {
                onEditInStudio(rec)
                quickMenuRecipe = null
            },
            onCopyCode = {
                clipboard.setText(AnnotatedString(rec.code))
                quickMenuRecipe = null
            }
        )
    }

    // Full-screen swipeable preview with safe navigationBarsPadding & Mockup Toggle!
    previewIndex?.let { startIdx ->
        if (filtered.isNotEmpty()) {
            ExploreFullPreviewDialog(
                recipes = filtered,
                initialIndex = startIdx.coerceIn(0, filtered.lastIndex),
                deviceAspect = deviceAspect,
                exportFormat = exportFormat,
                onDismiss = { previewIndex = null },
                onMarkSeen = onMarkSeen,
                onToggleFavorite = onToggleFavorite,
                onEditInStudio = {
                    previewIndex = null
                    onEditInStudio(it)
                },
                onSave = { onSave4k(it, ExportSizePreset.PORTRAIT_4K, exportFormat) },
                onApply = { r, t -> onApply(r, t, t == WallpaperTarget.BOTH) }
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun EditorialWallpaperCard(
    recipe: WallpaperRecipe,
    aspectRatio: Float,
    thumbWidth: Int,
    thumbHeight: Int,
    shimmerShift: Float,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onDoubleTapFavorite: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val p = LocalMattePalette.current
    var heartPop by remember { mutableStateOf(false) }

    LaunchedEffect(heartPop) {
        if (heartPop) {
            delay(560)
            heartPop = false
        }
    }

    val borderBrush = if (recipe.isUnseenNew) {
        Brush.linearGradient(
            colors = listOf(p.accentPrimary, Color(0xFFFFD166), p.accentPrimary),
            start = Offset(0f, shimmerShift * 300f),
            end = Offset(300f, (1f - shimmerShift) * 300f)
        )
    } else null

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .clip(RoundedCornerShape(18.dp))
            .then(
                if (borderBrush != null) Modifier.border(2.dp, borderBrush, RoundedCornerShape(18.dp))
                else Modifier.border(1.dp, Color.White.copy(alpha = if (p.isDark) 0.12f else 0.18f), RoundedCornerShape(18.dp))
            )
            .pointerInput(recipe.id) {
                detectTapGestures(
                    onTap = { onClick() },
                    onLongPress = { onLongClick() },
                    onDoubleTap = {
                        heartPop = true
                        onDoubleTapFavorite()
                    }
                )
            }
    ) {
        WallpaperThumbnail(
            recipe = recipe,
            widthPx = thumbWidth,
            heightPx = thumbHeight,
            useCache = true,
            draftMode = true,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle bottom scrim solely for crisp white title readability
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(68.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.62f))
                    )
                )
        )

        // Glowing NEW badge on freshly generated designs
        if (recipe.isUnseenNew) {
            Surface(
                shape = CircleShape,
                color = p.accentPrimary,
                modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
            ) {
                Text(
                    "NEW",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 9.sp),
                    color = p.onAccentPrimary,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                )
            }
        }

        // Pure editorial footer: Title + Heart only!
        Row(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = recipe.title.ifBlank { recipe.engine.label },
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.34f))
                    .clickable { onToggleFavorite() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (recipe.isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (recipe.isFavorite) Color(0xFFFF6B6B) else Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // Double-tap heart pop overlay
        AnimatedVisibility(
            visible = heartPop,
            enter = scaleIn(initialScale = 0.4f) + fadeIn(),
            exit = scaleOut(targetScale = 1.35f) + fadeOut(),
            modifier = Modifier.align(Alignment.Center)
        ) {
            Icon(
                imageVector = Icons.Rounded.Favorite,
                contentDescription = null,
                tint = Color(0xFFFF6B6B),
                modifier = Modifier.size(58.dp)
            )
        }
    }
}

@Composable
private fun QuickActionSheet(
    recipe: WallpaperRecipe,
    onDismiss: () -> Unit,
    onApply: (WallpaperTarget) -> Unit,
    onSave: () -> Unit,
    onEdit: () -> Unit,
    onCopyCode: () -> Unit
) {
    val p = LocalMattePalette.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = p.surfaceCard,
            border = BorderStroke(1.dp, p.borderHairline),
            modifier = Modifier.fillMaxWidth().navigationBarsPadding()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(recipe.title.ifBlank { recipe.engine.label }, style = MaterialTheme.typography.titleMedium, color = p.inkPrimary, maxLines = 1)
                        Text("${recipe.engine.label} · ${recipe.code}", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace), color = p.inkSecondary)
                    }
                    IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, contentDescription = "Close", tint = p.inkPrimary) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WallpaperTarget.entries.forEach { t ->
                        MatteChip(label = "Set ${t.label}", selected = false, onClick = { onApply(t) }, modifier = Modifier.weight(1f))
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onEdit, modifier = Modifier.weight(1f).heightIn(min = 46.dp), shape = RoundedCornerShape(14.dp)) {
                        Icon(Icons.Rounded.Edit, null, Modifier.size(16.dp), tint = p.inkPrimary)
                        Spacer(Modifier.width(5.dp))
                        Text("Studio", color = p.inkPrimary)
                    }
                    OutlinedButton(onClick = onSave, modifier = Modifier.weight(1f).heightIn(min = 46.dp), shape = RoundedCornerShape(14.dp)) {
                        Icon(Icons.Rounded.Download, null, Modifier.size(16.dp), tint = p.inkPrimary)
                        Spacer(Modifier.width(5.dp))
                        Text("Save 4K", color = p.inkPrimary)
                    }
                    OutlinedButton(onClick = onCopyCode, modifier = Modifier.heightIn(min = 46.dp), shape = RoundedCornerShape(14.dp)) {
                        Icon(Icons.Rounded.ContentCopy, null, Modifier.size(16.dp), tint = p.inkPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun ExploreFullPreviewDialog(
    recipes: List<WallpaperRecipe>,
    initialIndex: Int,
    deviceAspect: Float,
    exportFormat: ExportFormat,
    onDismiss: () -> Unit,
    onMarkSeen: (WallpaperRecipe) -> Unit,
    onToggleFavorite: (WallpaperRecipe) -> Unit,
    onEditInStudio: (WallpaperRecipe) -> Unit,
    onSave: (WallpaperRecipe) -> Unit,
    onApply: (WallpaperRecipe, WallpaperTarget) -> Unit
) {
    val p = LocalMattePalette.current
    val pagerState = rememberPagerState(initialPage = initialIndex) { recipes.size }
    var mockup by remember { mutableStateOf(PreviewMockup.LOCK) }
    var dimIcons by remember { mutableStateOf(false) }
    var selectedTarget by remember { mutableStateOf(WallpaperTarget.BOTH) }
    val current = recipes.getOrElse(pagerState.currentPage) { recipes.first() }

    // Adaptive dominant accent pulled directly from wallpaper palette!
    val adaptiveAccent = remember(current.palette) {
        val hex = current.palette.getOrNull(2) ?: current.palette.lastOrNull()
        runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(p.accentPrimary)
    }
    val onAdaptiveAccent = if (adaptiveAccent.luminance() > 0.52f) Color(0xFF141414) else Color.White

    LaunchedEffect(pagerState.currentPage) {
        recipes.getOrNull(pagerState.currentPage)?.let { if (it.isUnseenNew) onMarkSeen(it) }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                val rw = 720
                val rh = (rw / deviceAspect).toInt().coerceIn(1280, 1700)
                Box(modifier = Modifier.fillMaxSize()) {
                    WallpaperThumbnail(
                        recipe = recipes[page],
                        widthPx = rw,
                        heightPx = rh,
                        includeClockSafeOverlay = mockup == PreviewMockup.LOCK,
                        useCache = false,
                        draftMode = false,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (dimIcons) {
                        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.28f)))
                    }
                    if (mockup == PreviewMockup.HOME) {
                        HomeIconMockupOverlay()
                    }
                }
            }

            // Matte top bar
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
                    color = p.surfaceCard.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, p.borderHairline),
                    modifier = Modifier.size(44.dp).clip(CircleShape).clickable { onDismiss() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = p.inkPrimary)
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = p.surfaceCard.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, p.borderHairline)
                ) {
                    Text(
                        text = current.code,
                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold),
                        color = p.inkPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = p.surfaceCard.copy(alpha = 0.92f),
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

            // SAFE Bottom Action Card — respects 3-button & gesture system nav bars via navigationBarsPadding()!
            Surface(
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = p.surfaceCard,
                border = BorderStroke(1.dp, p.borderHairline),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 18.dp),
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
                                text = "${current.engine.label} · ${current.engine.category.label} · ${exportFormat.label}",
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
                    // Mockup mode + Dim Icons row
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        items(PreviewMockup.entries) { m ->
                            MatteChip(label = m.label, selected = mockup == m, onClick = { mockup = m })
                        }
                        item {
                            MatteChip(
                                label = if (dimIcons) "Dimmed" else "Dim Icons",
                                selected = dimIcons,
                                onClick = { dimIcons = !dimIcons }
                            )
                        }
                    }
                    // Target selection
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
                    // Primary action buttons — 100% clear above system nav bar!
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
                            colors = ButtonDefaults.buttonColors(containerColor = adaptiveAccent, contentColor = onAdaptiveAccent)
                        ) {
                            Text("Set 4K", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeIconMockupOverlay() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 24.dp, vertical = 96.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Simulated search bar pill
        Surface(
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.22f),
            modifier = Modifier.fillMaxWidth().height(46.dp)
        ) {}
        // Simulated 2 rows of app icons
        Column(verticalArrangement = Arrangement.spacedBy(22.dp)) {
            repeat(2) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    repeat(4) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color.White.copy(alpha = 0.28f))
                        )
                    }
                }
            }
        }
    }
}
