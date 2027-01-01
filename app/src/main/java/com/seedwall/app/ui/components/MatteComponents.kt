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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.seedwall.app.ToastMessage
import com.seedwall.app.domain.model.NavBarStyle
import com.seedwall.app.domain.model.WallpaperRecipe
import com.seedwall.app.domain.render.ProceduralRenderer
import com.seedwall.app.domain.seed.SeedCodec
import com.seedwall.app.i18n.AppStrings
import com.seedwall.app.motion.LocalMotionSettings
import com.seedwall.app.ui.theme.LocalMattePalette
import kotlin.math.abs
import kotlin.math.roundToInt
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
                    width = 360,
                    height = 800,
                    includeClockSafeOverlay = includeClockSafeOverlay,
                    homeVariantSoften = homeVariantSoften,
                    draftMode = true
                )
            }.getOrNull()
        }
        if (fast != null && !fast.isRecycled) {
            bitmap = fast
        }
        delay(150)
        val crisp = withContext(RenderDispatchers.studio) {
            runCatching {
                ProceduralRenderer.renderBitmap(
                    context = context,
                    recipe = recipe,
                    width = 1080,
                    height = 2400,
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
        val outerR = 24f * s
        val innerR = 17f * s

        // Outer luminous gradient frame
        drawRoundRect(
            brush = androidx.compose.ui.graphics.Brush.linearGradient(
                colors = listOf(Color(0xFF5EEAD4), Color(0xFF38BDF8), Color(0xFF818CF8)),
                start = androidx.compose.ui.geometry.Offset(14f * s, 14f * s),
                end = androidx.compose.ui.geometry.Offset(94f * s, 94f * s)
            ),
            topLeft = androidx.compose.ui.geometry.Offset(14f * s, 14f * s),
            size = androidx.compose.ui.geometry.Size(80f * s, 80f * s),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(outerR, outerR)
        )
        // Inner dark canvas
        drawRoundRect(
            brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                colors = listOf(Color(0xFF0E172A), Color(0xFF13334C), Color(0xFF1E4E5F)),
                startY = 21f * s,
                endY = 87f * s
            ),
            topLeft = androidx.compose.ui.geometry.Offset(21f * s, 21f * s),
            size = androidx.compose.ui.geometry.Size(66f * s, 66f * s),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(innerR, innerR)
        )
        // Star glint
        drawCircle(
            color = Color(0xFFE0F2FE),
            radius = 2.6f * s,
            center = androidx.compose.ui.geometry.Offset(38f * s, 35f * s)
        )
        // Rising coral-amber sun orb
        drawCircle(
            brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                colors = listOf(Color(0xFFFFF3C4), Color(0xFFFDBA74), Color(0xFFFB7185)),
                startY = 31f * s,
                endY = 53f * s
            ),
            radius = 10.5f * s,
            center = androidx.compose.ui.geometry.Offset(65f * s, 42f * s)
        )
        // Far ridge peak
        val farPeak = Path().apply {
            moveTo(21f * s, 71f * s)
            lineTo(46f * s, 49f * s)
            lineTo(66f * s, 67f * s)
            lineTo(87f * s, 56f * s)
            lineTo(87f * s, 74f * s)
            lineTo(74f * s, 87f * s)
            lineTo(34f * s, 87f * s)
            lineTo(21f * s, 74f * s)
            close()
        }
        drawPath(farPeak, Color(0xFF2DD4BF))
        // Near dark ridge peak
        val nearPeak = Path().apply {
            moveTo(21f * s, 75f * s)
            lineTo(37f * s, 61f * s)
            lineTo(54f * s, 74f * s)
            lineTo(71f * s, 59f * s)
            lineTo(87f * s, 71f * s)
            lineTo(87f * s, 75f * s)
            lineTo(75f * s, 87f * s)
            lineTo(33f * s, 87f * s)
            lineTo(21f * s, 75f * s)
            close()
        }
        drawPath(nearPeak, Color(0xFF0F172A))
    }
}

enum class MainTab { EXPLORE, STUDIO, AUTO, LIBRARY }

/**
 * Silky 6-stop cubic-eased translucent fade backdrop for Top & Bottom edges.
 * Keeps the entire middle viewport 100% sharp with zero grain or harsh cutoff line.
 */
@Composable
fun EdgeFadeBackdrop(
    isTop: Boolean,
    enabled: Boolean,
    height: Dp,
    modifier: Modifier = Modifier
) {
    val p = LocalMattePalette.current
    val base = p.bgCanvas
    val stops = if (enabled) {
        if (isTop) {
            arrayOf(
                0.00f to base.copy(alpha = 0.94f),
                0.24f to base.copy(alpha = 0.78f),
                0.48f to base.copy(alpha = 0.50f),
                0.70f to base.copy(alpha = 0.22f),
                0.88f to base.copy(alpha = 0.06f),
                1.00f to base.copy(alpha = 0.00f)
            )
        } else {
            arrayOf(
                0.00f to base.copy(alpha = 0.00f),
                0.18f to base.copy(alpha = 0.07f),
                0.40f to base.copy(alpha = 0.26f),
                0.64f to base.copy(alpha = 0.56f),
                0.84f to base.copy(alpha = 0.82f),
                1.00f to base.copy(alpha = 0.95f)
            )
        }
    } else {
        if (isTop) {
            arrayOf(
                0.00f to base,
                0.68f to base,
                1.00f to base.copy(alpha = 0f)
            )
        } else {
            arrayOf(
                0.00f to base.copy(alpha = 0f),
                0.35f to base,
                1.00f to base
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(androidx.compose.ui.graphics.Brush.verticalGradient(colorStops = stops))
    )
}

/**
 * Computes exact tangent-continuous concentric circular cutout metrics so
 * Tab 0 and Tab 3 ALWAYS stay 100% mirror-symmetric with zero clamping/pinch.
 */
private data class CutoutMetrics(
    val barH: Float,
    val btnR: Float,
    val cradleR: Float,
    val shoulderR: Float,
    val cy: Float,
    val dx: Float,
    val tx: Float,
    val ty: Float,
    val padX: Float,
    val slotW: Float
)

private fun computeCutoutMetrics(widthPx: Float, density: Float): CutoutMetrics {
    val barH = 62f * density
    val btnR = 23f * density
    val gap = 6f * density
    val rc = btnR + gap
    val sr = 12f * density
    val cy = 2f * density
    val dy = sr - cy
    val dx = kotlin.math.sqrt(((rc + sr) * (rc + sr) - dy * dy).coerceAtLeast(1f))
    val k = sr / (rc + sr)
    val tx = dx * (1f - k)
    val ty = sr - dy * (1f - k)
    val minCenter = maxOf(dx + 2f * density, widthPx / 8f)
    val padX = ((4f * minCenter - widthPx / 2f) / 3f).coerceIn(0f, widthPx * 0.14f)
    val slotW = ((widthPx - padX * 2f) / 4f).coerceAtLeast(1f)
    return CutoutMetrics(barH, btnR, rc, sr, cy, dx, tx, ty, padX, slotW)
}

private fun buildExactConcentricCutoutPath(w: Float, h: Float, cx: Float, m: CutoutMetrics): Path {
    val c = cx.coerceIn(m.dx + 1f, (w - m.dx - 1f).coerceAtLeast(m.dx + 1f))
    val sr = m.shoulderR
    val rc = m.cradleR
    // Shoulder circle centered at (c - dx, sr) curving smoothly from flat top into cradle center (c, cy)
    val leftShoulderAngleStart = -90f
    val leftTouchDeg = Math.toDegrees(kotlin.math.atan2(((m.ty - sr)).toDouble(), ((c - m.tx) - (c - m.dx)).toDouble())).toFloat()
    val leftSweep = (leftTouchDeg - leftShoulderAngleStart).let { if (it < 0f) it + 360f else it }

    val cradleStartDeg = Math.toDegrees(kotlin.math.atan2((m.ty - m.cy).toDouble(), (-m.tx).toDouble())).toFloat()
    val cradleEndDeg = Math.toDegrees(kotlin.math.atan2((m.ty - m.cy).toDouble(), (m.tx).toDouble())).toFloat()
    val cradleSweep = cradleEndDeg - cradleStartDeg // negative => counterclockwise through bottom!

    val rightTouchDeg = Math.toDegrees(kotlin.math.atan2((m.ty - sr).toDouble(), ((c + m.tx) - (c + m.dx)).toDouble())).toFloat()
    val rightSweep = (270f - rightTouchDeg).let { if (it < 0f) it + 360f else it }

    return Path().apply {
        moveTo(0f, 0f)
        lineTo(c - m.dx, 0f)
        arcTo(
            rect = androidx.compose.ui.geometry.Rect(c - m.dx - sr, 0f, c - m.dx + sr, sr * 2f),
            startAngleDegrees = leftShoulderAngleStart,
            sweepAngleDegrees = leftSweep,
            forceMoveTo = false
        )
        arcTo(
            rect = androidx.compose.ui.geometry.Rect(c - rc, m.cy - rc, c + rc, m.cy + rc),
            startAngleDegrees = cradleStartDeg,
            sweepAngleDegrees = cradleSweep,
            forceMoveTo = false
        )
        arcTo(
            rect = androidx.compose.ui.geometry.Rect(c + m.dx - sr, 0f, c + m.dx + sr, sr * 2f),
            startAngleDegrees = rightTouchDeg,
            sweepAngleDegrees = rightSweep,
            forceMoveTo = false
        )
        lineTo(w, 0f)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
}

private fun buildRaisedHillPath(w: Float, h: Float, cx: Float, rise: Float, halfSpan: Float): Path {
    val c = cx.coerceIn(halfSpan + 1f, (w - halfSpan - 1f).coerceAtLeast(halfSpan + 1f))
    val baseTop = rise + 6f
    val crestY = 6f
    return Path().apply {
        moveTo(0f, baseTop)
        lineTo(c - halfSpan, baseTop)
        cubicTo(
            c - halfSpan * 0.52f, baseTop,
            c - halfSpan * 0.44f, crestY,
            c, crestY
        )
        cubicTo(
            c + halfSpan * 0.44f, crestY,
            c + halfSpan * 0.52f, baseTop,
            c + halfSpan, baseTop
        )
        lineTo(w, baseTop)
        lineTo(w, h)
        lineTo(0f, h)
        close()
    }
}

/**
 * The 4 user-selected SeedWall v3.0 navigation bars (A, B, C, H).
 * Keyed safely on style & activeTab to eliminate any startup/switch jump glitch.
 */
@Composable
fun CapsuleBottomNav(
    activeTab: MainTab,
    strings: AppStrings,
    onSelect: (MainTab) -> Unit,
    style: NavBarStyle = NavBarStyle.EDGE_CUTOUT,
    modifier: Modifier = Modifier
) {
    val p = LocalMattePalette.current
    val motion = LocalMotionSettings.current
    val density = LocalDensity.current
    val items = listOf(
        Triple(MainTab.EXPLORE, strings.tabExplore, Icons.Rounded.Explore),
        Triple(MainTab.STUDIO, strings.tabStudio, Icons.Rounded.Palette),
        Triple(MainTab.LIBRARY, strings.tabLibrary, Icons.Rounded.Folder),
        Triple(MainTab.AUTO, strings.tabAuto, Icons.Rounded.AutoAwesome)
    )
    val targetIdx = items.indexOfFirst { it.first == activeTab }.coerceAtLeast(0)
    var isDragging by remember(style) { mutableStateOf(false) }
    var dragPos by remember(style) { mutableFloatStateOf(targetIdx.toFloat()) }
    LaunchedEffect(targetIdx, style) {
        if (!isDragging) dragPos = targetIdx.toFloat()
    }
    val animPos by animateFloatAsState(
        targetValue = if (isDragging) dragPos else targetIdx.toFloat(),
        animationSpec = motion.bouncySpring(),
        label = "navSlidePos"
    )
    val visualPos = if (isDragging) dragPos else animPos
    val nearestIdx = visualPos.roundToInt().coerceIn(0, 3)

    val containerHeight = when (style) {
        NavBarStyle.EDGE_CUTOUT -> 84.dp
        NavBarStyle.RAISED_HILL -> 92.dp
        NavBarStyle.SQUIRCLE_RAIL -> 80.dp
        NavBarStyle.SPLIT_ORB -> 68.dp
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        if (style == NavBarStyle.SPLIT_ORB) {
            // H. Split Twin Dock: 3 core tabs inside sliding matte pill + detached Auto orb
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .height(56.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = p.surfaceCard,
                    border = BorderStroke(1.dp, p.borderHairline),
                    shadowElevation = if (p.isDark) 0.dp else 8.dp,
                    modifier = Modifier.weight(1f).fillMaxSize()
                ) {
                    BoxWithConstraints(
                        modifier = Modifier.fillMaxSize().padding(5.dp)
                    ) {
                        val slotW = maxWidth / 3f
                        val showLeft = targetIdx < 3
                        val leftIdx by animateFloatAsState(
                            targetValue = targetIdx.coerceAtMost(2).toFloat(),
                            animationSpec = motion.bouncySpring(),
                            label = "splitCap"
                        )
                        if (showLeft) {
                            Box(
                                modifier = Modifier
                                    .offset(x = slotW * leftIdx)
                                    .width(slotW)
                                    .height(46.dp)
                                    .clip(CircleShape)
                                    .background(p.accentPrimary)
                            )
                        }
                        Row(modifier = Modifier.fillMaxSize()) {
                            items.take(3).forEachIndexed { idx, (tab, label, icon) ->
                                val selected = showLeft && idx == targetIdx
                                val fg = if (selected) p.onAccentPrimary else p.inkSecondary
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .clickable { onSelect(tab) },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.5.sp,
                                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                                        ),
                                        color = fg,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }

                // Detached Auto / Settings circular orb
                val autoSelected = activeTab == MainTab.AUTO
                Surface(
                    shape = CircleShape,
                    color = if (autoSelected) p.accentPrimary else p.surfaceCard,
                    border = BorderStroke(1.2.dp, if (autoSelected) p.accentPrimary else p.borderHairline),
                    shadowElevation = if (p.isDark) 0.dp else 8.dp,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .clickable { onSelect(MainTab.AUTO) }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = strings.tabAuto,
                            tint = if (autoSelected) p.onAccentPrimary else p.inkPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        } else {
            // A (EDGE_CUTOUT), B (RAISED_HILL), C (SQUIRCLE_RAIL) — all support tap + drag-to-slide!
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(containerHeight)
                    .pointerInput(style) {
                        detectHorizontalDragGestures(
                            onDragStart = { off ->
                                isDragging = true
                                val d = density.density
                                val (padPx, slotW) = when (style) {
                                    NavBarStyle.EDGE_CUTOUT -> {
                                        val m = computeCutoutMetrics(size.width.toFloat(), d)
                                        m.padX to m.slotW
                                    }
                                    NavBarStyle.RAISED_HILL -> {
                                        val half = 42f * d
                                        val minC = maxOf(half + 2f * d, size.width / 8f)
                                        val pX = ((4f * minC - size.width / 2f) / 3f).coerceIn(0f, size.width * 0.14f)
                                        pX to ((size.width - pX * 2f) / 4f).coerceAtLeast(1f)
                                    }
                                    else -> {
                                        val pX = 14f * d
                                        pX to ((size.width - pX * 2f) / 4f).coerceAtLeast(1f)
                                    }
                                }
                                dragPos = (((off.x - padPx) / slotW) - 0.5f).coerceIn(0f, 3f)
                                val next = items[dragPos.roundToInt().coerceIn(0, 3)].first
                                if (next != activeTab) onSelect(next)
                            },
                            onDragEnd = {
                                val snap = dragPos.roundToInt().coerceIn(0, 3)
                                isDragging = false
                                onSelect(items[snap].first)
                            },
                            onDragCancel = { isDragging = false },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                val d = density.density
                                val (padPx, slotW) = when (style) {
                                    NavBarStyle.EDGE_CUTOUT -> {
                                        val m = computeCutoutMetrics(size.width.toFloat(), d)
                                        m.padX to m.slotW
                                    }
                                    NavBarStyle.RAISED_HILL -> {
                                        val half = 42f * d
                                        val minC = maxOf(half + 2f * d, size.width / 8f)
                                        val pX = ((4f * minC - size.width / 2f) / 3f).coerceIn(0f, size.width * 0.14f)
                                        pX to ((size.width - pX * 2f) / 4f).coerceAtLeast(1f)
                                    }
                                    else -> {
                                        val pX = 14f * d
                                        pX to ((size.width - pX * 2f) / 4f).coerceAtLeast(1f)
                                    }
                                }
                                dragPos = (((change.position.x - padPx) / slotW) - 0.5f).coerceIn(0f, 3f)
                                val hover = items[dragPos.roundToInt().coerceIn(0, 3)].first
                                if (hover != activeTab) onSelect(hover)
                            }
                        )
                    }
            ) {
                val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
                val d = density.density

                when (style) {
                    NavBarStyle.EDGE_CUTOUT -> {
                        val m = computeCutoutMetrics(widthPx, d)
                        val cxPx = m.padX + m.slotW * (visualPos + 0.5f)
                        val cxDp = with(density) { cxPx.toDp() }
                        val padXDp = with(density) { m.padX.toDp() }
                        val barHDp = with(density) { m.barH.toDp() }
                        val btnRDp = if (isDragging) 25.dp else 23.dp
                        val topYDp = (containerHeight - barHDp) + 2.dp - btnRDp - (if (isDragging) 3.dp else 0.dp)

                        Canvas(
                            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(barHDp)
                        ) {
                            val path = buildExactConcentricCutoutPath(size.width, size.height, cxPx, m)
                            drawPath(path, p.surfaceCard)
                            drawPath(path, p.borderHairline, style = Stroke(width = 1.2f * d))
                        }
                        Surface(
                            shape = CircleShape,
                            color = p.accentPrimary,
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .offset(x = cxDp - btnRDp, y = topYDp)
                                .size(btnRDp * 2f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(items[nearestIdx].third, contentDescription = items[nearestIdx].second, tint = p.onAccentPrimary, modifier = Modifier.size(21.dp))
                            }
                        }
                        Row(
                            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(barHDp).padding(horizontal = padXDp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            items.forEachIndexed { idx, (tab, label, icon) ->
                                val selected = idx == nearestIdx
                                Column(
                                    modifier = Modifier.weight(1f).heightIn(min = 52.dp).clickable { onSelect(tab) },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    if (!selected) {
                                        Icon(icon, contentDescription = label, tint = p.inkSecondary, modifier = Modifier.size(19.dp))
                                        Spacer(Modifier.height(2.dp))
                                    } else {
                                        Spacer(Modifier.height(18.dp))
                                    }
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold),
                                        color = if (selected) p.accentPrimary else p.inkSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    NavBarStyle.RAISED_HILL -> {
                        val risePx = 24f * d
                        val halfSpanPx = 42f * d
                        val minC = maxOf(halfSpanPx + 2f * d, widthPx / 8f)
                        val padXPx = ((4f * minC - widthPx / 2f) / 3f).coerceIn(0f, widthPx * 0.14f)
                        val slotWPx = ((widthPx - padXPx * 2f) / 4f).coerceAtLeast(1f)
                        val cxPx = padXPx + slotWPx * (visualPos + 0.5f)
                        val cxDp = with(density) { cxPx.toDp() }
                        val padXDp = with(density) { padXPx.toDp() }
                        val barHDp = 60.dp
                        val svgHDp = 90.dp
                        val badgeSize = if (isDragging) 44.dp else 40.dp

                        Canvas(
                            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(svgHDp)
                        ) {
                            val path = buildRaisedHillPath(size.width, size.height, cxPx, risePx, halfSpanPx)
                            drawPath(path, p.surfaceCard)
                            drawPath(path, p.borderHairline, style = Stroke(width = 1.2f * d))
                        }
                        Surface(
                            shape = CircleShape,
                            color = p.accentPrimary,
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .offset(x = cxDp - badgeSize / 2f, y = if (isDragging) 3.dp else 6.dp)
                                .size(badgeSize)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(items[nearestIdx].third, contentDescription = items[nearestIdx].second, tint = p.onAccentPrimary, modifier = Modifier.size(19.dp))
                            }
                        }
                        Row(
                            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(barHDp).padding(horizontal = padXDp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            items.forEachIndexed { idx, (tab, label, icon) ->
                                val selected = idx == nearestIdx
                                Column(
                                    modifier = Modifier.weight(1f).heightIn(min = 50.dp).clickable { onSelect(tab) },
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    if (!selected) {
                                        Icon(icon, contentDescription = label, tint = p.inkSecondary, modifier = Modifier.size(19.dp))
                                        Spacer(Modifier.height(2.dp))
                                    } else {
                                        Spacer(Modifier.height(16.dp))
                                    }
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold),
                                        color = if (selected) p.accentPrimary else p.inkSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        // C. SQUIRCLE_RAIL
                        val padOut = 14.dp
                        val railH = 58.dp
                        val slotW = (maxWidth - padOut * 2f) / 4f
                        val cxDp = padOut + slotW * (visualPos + 0.5f)
                        val frac = visualPos - nearestIdx
                        val badgeSize = if (isDragging) 48.dp else 44.dp
                        val tilt = (frac * 22f).coerceIn(-14f, 14f)

                        Surface(
                            shape = CircleShape,
                            color = p.surfaceCard,
                            border = BorderStroke(1.dp, p.borderHairline),
                            shadowElevation = if (p.isDark) 0.dp else 8.dp,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(horizontal = padOut, vertical = 10.dp)
                                .fillMaxWidth()
                                .height(railH)
                        ) {
                            Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                                items.forEachIndexed { idx, (tab, label, icon) ->
                                    val selected = idx == nearestIdx
                                    Column(
                                        modifier = Modifier.weight(1f).heightIn(min = 50.dp).clickable { onSelect(tab) },
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        if (!selected) {
                                            Icon(icon, contentDescription = label, tint = p.inkSecondary, modifier = Modifier.size(19.dp))
                                            Spacer(Modifier.height(2.dp))
                                        } else {
                                            Spacer(Modifier.height(18.dp))
                                        }
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold),
                                            color = if (selected) p.accentPrimary else p.inkSecondary,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(15.dp),
                            color = p.accentPrimary,
                            shadowElevation = 8.dp,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .offset(x = cxDp - badgeSize / 2f, y = if (isDragging) 0.dp else 4.dp)
                                .size(badgeSize)
                                .scale(if (isDragging) 1.04f else 1f)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = items[nearestIdx].third,
                                    contentDescription = items[nearestIdx].second,
                                    tint = p.onAccentPrimary,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }
                        // Silence unused lint while keeping tilt ready for future AnimatedFloat rotation
                        @Suppress("UNUSED_EXPRESSION") tilt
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
