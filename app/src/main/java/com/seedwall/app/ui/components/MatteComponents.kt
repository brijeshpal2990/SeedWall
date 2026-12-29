package com.seedwall.app.ui.components

import android.graphics.Bitmap
import android.os.Build
import android.util.LruCache
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.seedwall.app.ToastMessage
import com.seedwall.app.domain.model.WallpaperRecipe
import com.seedwall.app.domain.render.ProceduralRenderer
import com.seedwall.app.domain.seed.SeedCodec
import com.seedwall.app.i18n.AppStrings
import com.seedwall.app.motion.LocalMotionSettings
import com.seedwall.app.ui.theme.LocalMattePalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Byte-bounded LRU bitmap cache (capped at 20 MB or 1/8th heap) so scrolling 64+ cards
 * never causes OutOfMemoryError on real Android devices.
 */
object ThumbnailCache {
    private val maxKb: Int = ((Runtime.getRuntime().maxMemory() / 1024L) / 8L)
        .toInt()
        .coerceIn(4 * 1024, 20 * 1024)

    private val cache = object : LruCache<String, Bitmap>(maxKb) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            (value.allocationByteCount / 1024).coerceAtLeast(1)
    }

    fun get(key: String): Bitmap? {
        val b = cache.get(key)
        return if (b != null && !b.isRecycled) b else null
    }

    fun put(key: String, bmp: Bitmap) {
        if (!bmp.isRecycled && bmp.allocationByteCount / 1024 < maxKb / 2) {
            cache.put(key, bmp)
        }
    }
}

@Composable
fun Modifier.globalModalBlur(isOverlayOpen: Boolean): Modifier {
    val motion = LocalMotionSettings.current
    val targetBlur by animateDpAsState(
        targetValue = if (isOverlayOpen && motion.blurEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            motion.activeModalBlurRadius
        } else 0.dp,
        animationSpec = motion.sheetSpring(),
        label = "globalBlur"
    )
    return if (targetBlur > 0.dp && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        this.blur(targetBlur)
    } else this
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
private object RenderDispatchers {
    val thumb = Dispatchers.Default.limitedParallelism(2)
    val studio = Dispatchers.Default.limitedParallelism(1)
}

/**
 * Solid opaque matte card with crisp 1.dp hairline border.
 * Zero frosted glass / translucency and zero expensive per-frame shadow node rebuilds during fast flings.
 */
@Composable
fun MatteCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = LocalMattePalette.current
    val shape = RoundedCornerShape(cornerRadius)
    val base = modifier
        .clip(shape)
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }
    Surface(
        modifier = base,
        shape = shape,
        color = p.surfaceCard,
        border = BorderStroke(1.dp, p.borderHairline),
        shadowElevation = 0.dp
    ) {
        Column(content = content)
    }
}

@Composable
fun MatteChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    val p = LocalMattePalette.current
    val motion = LocalMotionSettings.current
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.02f else 1f,
        animationSpec = motion.quickTickSpring(),
        label = "chipScale"
    )
    Surface(
        modifier = modifier
            .scale(scale)
            .heightIn(min = 42.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = if (selected) p.accentPrimary else p.surfaceCard,
        border = BorderStroke(1.dp, if (selected) p.accentPrimary else p.borderHairline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = if (selected) p.onAccentPrimary else p.inkSecondary
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 13.sp,
                    fontFeatureSettings = "tnum"
                ),
                color = if (selected) p.onAccentPrimary else p.inkPrimary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    val p = LocalMattePalette.current
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = color.copy(alpha = if (p.isDark) 0.18f else 0.11f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = color,
                maxLines = 1
            )
        }
    }
}

/**
 * Renders a WallpaperRecipe asynchronously into a cached Bitmap.
 * IMPORTANT: Retains the previous rendered frame while computing a new one so there is
 * ZERO blank/black flicker on updates!
 */
@Composable
fun WallpaperThumbnail(
    recipe: WallpaperRecipe,
    modifier: Modifier = Modifier,
    widthPx: Int = 220,
    heightPx: Int = 344,
    includeClockSafeOverlay: Boolean = false,
    homeVariantSoften: Boolean = false,
    useCache: Boolean = true,
    draftMode: Boolean = true
) {
    val context = LocalContext.current
    val cacheKey = remember(recipe.id, recipe.seed, recipe.engine, recipe.photoPreset, recipe.palette, recipe.text.content, widthPx, heightPx, includeClockSafeOverlay, homeVariantSoften) {
        "${recipe.id}_${recipe.hashCode()}_${widthPx}x${heightPx}_${includeClockSafeOverlay}_$homeVariantSoften"
    }
    var bitmap by remember { mutableStateOf(if (useCache) ThumbnailCache.get(cacheKey) else null) }

    LaunchedEffect(cacheKey) {
        val cached = if (useCache) ThumbnailCache.get(cacheKey) else null
        if (cached != null) {
            bitmap = cached
            return@LaunchedEffect
        }
        val rendered = withContext(RenderDispatchers.thumb) {
            runCatching {
                ProceduralRenderer.renderBitmap(
                    context = context,
                    recipe = recipe,
                    width = widthPx,
                    height = heightPx,
                    includeClockSafeOverlay = includeClockSafeOverlay,
                    homeVariantSoften = homeVariantSoften,
                    draftMode = draftMode
                )
            }.getOrNull()
        }
        if (rendered != null && !rendered.isRecycled) {
            if (useCache) ThumbnailCache.put(cacheKey, rendered)
            bitmap = rendered
        }
    }

    val p = LocalMattePalette.current
    Box(
        modifier = modifier.background(p.surfaceElevated),
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmap
        if (bmp != null && !bmp.isRecycled) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = recipe.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * Instant 60fps Studio live preview across ALL 10 engines & 6 Photo-to-Art styles:
 * - Keeps previous frame ALWAYS visible (ZERO black flash!).
 * - Renders ultra-fast draft (220×350, draftMode=true) in ~5–12ms on every slider tick.
 * - Refines automatically to crisp preview (680×1080, draftMode=false) 160ms after release.
 */
@Composable
fun LiveStudioPreview(
    recipe: WallpaperRecipe,
    includeClockSafeOverlay: Boolean,
    homeVariantSoften: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var rendering by remember { mutableStateOf(false) }

    LaunchedEffect(recipe, includeClockSafeOverlay, homeVariantSoften) {
        rendering = true
        val fast = withContext(RenderDispatchers.studio) {
            runCatching {
                ProceduralRenderer.renderBitmap(
                    context = context,
                    recipe = recipe,
                    width = 220,
                    height = 350,
                    includeClockSafeOverlay = includeClockSafeOverlay,
                    homeVariantSoften = homeVariantSoften,
                    draftMode = true
                )
            }.getOrNull()
        }
        if (fast != null && !fast.isRecycled) {
            bitmap = fast
        }
        delay(160)
        val crisp = withContext(RenderDispatchers.studio) {
            runCatching {
                ProceduralRenderer.renderBitmap(
                    context = context,
                    recipe = recipe,
                    width = 680,
                    height = 1080,
                    includeClockSafeOverlay = includeClockSafeOverlay,
                    homeVariantSoften = homeVariantSoften,
                    draftMode = false
                )
            }.getOrNull()
        }
        if (crisp != null && !crisp.isRecycled) {
            bitmap = crisp
        }
        rendering = false
    }

    val p = LocalMattePalette.current
    Box(
        modifier = modifier.background(p.surfaceElevated),
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmap
        if (bmp != null && !bmp.isRecycled) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = recipe.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (rendering && bmp != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(p.accentPrimary.copy(alpha = 0.4f))
            )
        }
    }
}

/**
 * Flat minimalist layered vector logo matching the approved Phase 3 SeedWall icon.
 */
@Composable
fun SeedWallLogoMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val s = size.minDimension / 108f
        fun scaledDrop(topY: Float, halfW: Float, botY: Float, cx: Float = 54f): Path = Path().apply {
            moveTo(cx * s, topY * s)
            cubicTo((cx + halfW * 0.44f) * s, (topY + 10f) * s, (cx + halfW) * s, (botY - 36f) * s, (cx + halfW) * s, (botY - 22f) * s)
            cubicTo((cx + halfW) * s, (botY - 9.5f) * s, (cx + halfW * 0.55f) * s, botY * s, cx * s, botY * s)
            cubicTo((cx - halfW * 0.55f) * s, botY * s, (cx - halfW) * s, (botY - 9.5f) * s, (cx - halfW) * s, (botY - 22f) * s)
            cubicTo((cx - halfW) * s, (botY - 36f) * s, (cx - halfW * 0.44f) * s, (topY + 10f) * s, cx * s, topY * s)
            close()
        }

        drawPath(scaledDrop(12f, 34f, 96f), Color(0xFF161513))
        drawPath(scaledDrop(20f, 27.5f, 89f), Color(0xFFF4F2EE))
        drawPath(scaledDrop(28f, 21.5f, 82f), Color(0xFFD8D3C8))
        drawPath(scaledDrop(35f, 16.5f, 76f), Color(0xFFF4F2EE))
        drawPath(scaledDrop(42f, 11.5f, 70f), Color(0xFF6A655D))
        drawPath(scaledDrop(49f, 7.2f, 65f), Color(0xFFF4F2EE))
        drawCircle(
            color = Color(0xFF2D5E8C),
            radius = 4.6f * s,
            center = androidx.compose.ui.geometry.Offset(54f * s, 57f * s)
        )
    }
}

enum class MainTab { EXPLORE, STUDIO, AUTO, LIBRARY }

/**
 * Solid opaque bottom navigation bar with spring-animated sliding capsule active indicator.
 * ZERO frosted glass.
 */
@Composable
fun CapsuleBottomNav(
    activeTab: MainTab,
    strings: AppStrings,
    onSelect: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalMattePalette.current
    val motion = LocalMotionSettings.current
    val items = listOf(
        Triple(MainTab.EXPLORE, strings.tabExplore, Icons.Rounded.Explore),
        Triple(MainTab.STUDIO, strings.tabStudio, Icons.Rounded.Palette),
        Triple(MainTab.AUTO, strings.tabAuto, Icons.Rounded.AutoAwesome),
        Triple(MainTab.LIBRARY, strings.tabLibrary, Icons.Rounded.Folder)
    )
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = p.surfaceCard,
        tonalElevation = 0.dp,
        shadowElevation = if (p.isDark) 0.dp else 4.dp
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(p.borderHairline)
            )
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                val tabW = maxWidth / 4f
                val activeIndex = items.indexOfFirst { it.first == activeTab }.coerceAtLeast(0)
                val pillOffset by animateDpAsState(
                    targetValue = tabW * activeIndex,
                    animationSpec = motion.bouncySpring(),
                    label = "capsuleOffset"
                )
                // Sliding solid dark matte capsule behind active tab icon
                Box(
                    modifier = Modifier
                        .offset(x = pillOffset + (tabW - 60.dp) / 2f, y = 2.dp)
                        .width(60.dp)
                        .height(32.dp)
                        .clip(CircleShape)
                        .background(p.accentPrimary)
                )
                Row(modifier = Modifier.fillMaxWidth()) {
                    items.forEach { (tab, label, icon) ->
                        val selected = tab == activeTab
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelect(tab) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier.height(36.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = if (selected) p.onAccentPrimary else p.inkSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) p.inkPrimary else p.inkSecondary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MatteSliderRow(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    formattedValue: String,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: (() -> Unit)? = null
) {
    val p = LocalMattePalette.current
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = p.inkSecondary)
            Text(
                text = formattedValue,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum"
                ),
                color = p.inkPrimary
            )
        }
        Slider(
            value = value.coerceIn(valueRange.start, valueRange.endInclusive),
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = p.accentPrimary,
                activeTrackColor = p.accentPrimary,
                inactiveTrackColor = p.borderHairline
            ),
            modifier = Modifier.height(34.dp)
        )
    }
}

/**
 * Undo toast with 4.5s shrinking matte countdown bar.
 */
@Composable
fun UndoToastHost(
    message: ToastMessage?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalMattePalette.current
    val progress = remember(message?.id) { Animatable(1f) }

    LaunchedEffect(message?.id) {
        if (message != null) {
            progress.snapTo(1f)
            val duration = if (message.onUndo != null) 4500 else 2800
            progress.animateTo(0f, tween(duration, easing = LinearEasing))
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn(tween(180)) + slideInVertically { it / 2 },
        exit = fadeOut(tween(160)) + slideOutVertically { it / 2 },
        modifier = modifier
    ) {
        val msg = message ?: return@AnimatedVisibility
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(14.dp),
            color = if (p.isDark) Color(0xFF282724) else Color(0xFF1A1917),
            border = BorderStroke(1.dp, if (p.isDark) Color(0xFF3E3C37) else Color(0xFF2B2A26)),
            shadowElevation = 6.dp
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = msg.text,
                        color = Color(0xFFF4F2EE),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (msg.undoLabel != null && msg.onUndo != null) {
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = msg.undoLabel.uppercase(),
                            color = Color(0xFF7CB4E8),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    msg.onUndo.invoke()
                                    onDismiss()
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.value.coerceIn(0f, 1f))
                        .height(3.dp)
                        .background(Color(0xFF7CB4E8))
                )
            }
        }
    }
}

/**
 * Solid matte Manual Override Warning Modal triggered when enabling Blur Transitions
 * on a Standard / Budget / Low-end device.
 */
@Composable
fun BlurWarningModal(
    strings: AppStrings,
    onCancel: () -> Unit,
    onEnableAnyway: () -> Unit
) {
    val p = LocalMattePalette.current
    Dialog(onDismissRequest = onCancel) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = p.surfaceCard,
            border = BorderStroke(1.dp, p.borderHairline),
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(p.statusWarning.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = p.statusWarning
                        )
                    }
                    Text(
                        text = strings.blurWarningTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = p.inkPrimary
                    )
                }
                Text(
                    text = strings.blurWarningBody,
                    style = MaterialTheme.typography.bodyMedium,
                    color = p.inkSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onCancel,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, p.borderHairline)
                    ) {
                        Text(strings.cancel, color = p.inkPrimary, maxLines = 1)
                    }
                    Button(
                        onClick = onEnableAnyway,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = p.accentPrimary,
                            contentColor = p.onAccentPrimary
                        )
                    ) {
                        Text(strings.enableAnyway, maxLines = 1)
                    }
                }
            }
        }
    }
}
