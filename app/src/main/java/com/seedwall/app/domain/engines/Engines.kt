package com.seedwall.app.domain.engines

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.seedwall.app.domain.astro.AstroMath
import com.seedwall.app.domain.model.DynamicMode
import com.seedwall.app.domain.model.WallpaperRecipe
import com.seedwall.app.domain.seed.DeterministicRandom
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

fun parseColorSafe(hex: String, fallback: Int = Color.DKGRAY): Int =
    runCatching { Color.parseColor(hex.trim()) }.getOrDefault(fallback)

fun lerpColor(a: Int, b: Int, t: Float): Int {
    val f = t.coerceIn(0f, 1f)
    val r = (Color.red(a) + (Color.red(b) - Color.red(a)) * f).toInt().coerceIn(0, 255)
    val g = (Color.green(a) + (Color.green(b) - Color.green(a)) * f).toInt().coerceIn(0, 255)
    val bl = (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * f).toInt().coerceIn(0, 255)
    return Color.argb(255, r, g, bl)
}

fun adjustLuminance(color: Int, factor: Float): Int {
    val r = (Color.red(color) * factor).toInt().coerceIn(0, 255)
    val g = (Color.green(color) * factor).toInt().coerceIn(0, 255)
    val b = (Color.blue(color) * factor).toInt().coerceIn(0, 255)
    return Color.argb(Color.alpha(color), r, g, b)
}

private fun resolvedColors(recipe: WallpaperRecipe): IntArray {
    val list = recipe.palette.map { parseColorSafe(it) }.toMutableList()
    while (list.size < 5) list.add(list.lastOrNull() ?: Color.GRAY)
    if (recipe.amoledBlack) list[0] = Color.BLACK
    return list.toIntArray()
}

/**
 * Splits rendering into background + optional foreground occlusion layer so
 * Depth-Layer Typography sits naturally behind crests/shapes.
 */
interface ProceduralEngine {
    fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe)
    fun drawForegroundOcclusion(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {}
}

/**
 * 1. TOPO — Marching-squares topographic contour map lines with elevation feel.
 */
object TopoEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val colors = resolvedColors(recipe)
        val p = recipe.params
        val noise = ValueNoise2D(recipe.seed)

        // Base subtle gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        bgPaint.shader = LinearGradient(
            0f, 0f, width.toFloat(), height.toFloat(),
            colors[0], if (recipe.amoledBlack) Color.BLACK else lerpColor(colors[0], colors[1], 0.8f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val aspect = height.toFloat() / max(1, width).toFloat()
        val cols = when {
            width >= 1600 -> 112
            width >= 520 -> 60
            width >= 300 -> 40
            else -> 28
        }
        val rows = (cols * aspect).toInt().coerceIn(32, 168)
        val cellW = width.toFloat() / cols
        val cellH = height.toFloat() / rows

        val scale = (2.1f / p.scale.coerceIn(0.4f, 3.0f)) * p.zoom
        val octaves = (2 + (p.complexity * 3f).toInt()).coerceIn(2, 5)
        val angleRad = Math.toRadians(p.angle.toDouble())
        val ca = cos(angleRad).toFloat()
        val sa = sin(angleRad).toFloat()

        val field = Array(rows + 1) { FloatArray(cols + 1) }
        for (y in 0..rows) {
            val ny = (y.toFloat() / rows - 0.5f) * aspect
            for (x in 0..cols) {
                val nx = (x.toFloat() / cols - 0.5f)
                val rx = (nx * ca - ny * sa) * scale + 2.4f + p.panX
                val ry = (nx * sa + ny * ca) * scale + 1.9f + p.panY
                field[y][x] = noise.fbm(rx, ry, octaves)
            }
        }

        val levels = p.density.coerceIn(6, 30)
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        val indexEvery = (11 - p.layers.coerceIn(4, 10)).coerceIn(2, 6)
        for (lvl in 1 until levels) {
            val iso = lvl.toFloat() / levels.toFloat()
            val t = iso
            val isIndexLine = lvl % indexEvery == 0
            val cIdx = (t * (colors.size - 1)).toInt().coerceIn(1, colors.size - 1)
            linePaint.color = lerpColor(colors[cIdx - 1], colors[cIdx], (t * (colors.size - 1)) % 1f)
            linePaint.alpha = if (isIndexLine) 225 else 140
            linePaint.strokeWidth = max(1.1f, (width / 1080f) * if (isIndexLine) 3.1f else 1.55f)

            val path = Path()
            for (y in 0 until rows) {
                for (x in 0 until cols) {
                    val v0 = field[y][x]
                    val v1 = field[y][x + 1]
                    val v2 = field[y + 1][x + 1]
                    val v3 = field[y + 1][x]

                    var mask = 0
                    if (v0 >= iso) mask = mask or 8
                    if (v1 >= iso) mask = mask or 4
                    if (v2 >= iso) mask = mask or 2
                    if (v3 >= iso) mask = mask or 1
                    if (mask == 0 || mask == 15) continue

                    val x0 = x * cellW
                    val y0 = y * cellH
                    fun interp(a: Float, b: Float): Float {
                        val d = b - a
                        return if (abs(d) < 1e-5f) 0.5f else ((iso - a) / d).coerceIn(0f, 1f)
                    }
                    val topX = x0 + interp(v0, v1) * cellW
                    val rightY = y0 + interp(v1, v2) * cellH
                    val botX = x0 + interp(v3, v2) * cellW
                    val leftY = y0 + interp(v0, v3) * cellH

                    fun seg(ax: Float, ay: Float, bx: Float, by: Float) {
                        path.moveTo(ax, ay)
                        path.lineTo(bx, by)
                    }

                    when (mask) {
                        1, 14 -> seg(x0, leftY, botX, y0 + cellH)
                        2, 13 -> seg(botX, y0 + cellH, x0 + cellW, rightY)
                        3, 12 -> seg(x0, leftY, x0 + cellW, rightY)
                        4, 11 -> seg(topX, y0, x0 + cellW, rightY)
                        5 -> {
                            seg(x0, leftY, topX, y0)
                            seg(botX, y0 + cellH, x0 + cellW, rightY)
                        }
                        6, 9 -> seg(topX, y0, botX, y0 + cellH)
                        7, 8 -> seg(x0, leftY, topX, y0)
                        10 -> {
                            seg(x0, leftY, botX, y0 + cellH)
                            seg(topX, y0, x0 + cellW, rightY)
                        }
                    }
                }
            }
            canvas.drawPath(path, linePaint)
        }
    }
}

/**
 * 2. WAVES — Layered matte paper-cut dunes with realistic directional shadows.
 * Supports true Depth-Layer occlusion by splitting rear layers and front crest layers!
 */
object WavesEngine : ProceduralEngine {
    private fun buildWavePath(
        layerIndex: Int,
        totalLayers: Int,
        width: Int,
        height: Int,
        recipe: WallpaperRecipe
    ): Path {
        val rng = DeterministicRandom(recipe.seed * 131L + layerIndex * 977L)
        val p = recipe.params
        val phase1 = rng.nextFloat(0f, (2.0 * PI).toFloat())
        val phase2 = rng.nextFloat(0f, (2.0 * PI).toFloat())
        val freq1 = rng.nextFloat(0.8f, 1.65f) * p.scale * (0.75f + p.density / 32f)
        val freq2 = freq1 * rng.nextFloat(1.9f, 2.8f)
        val baseFraction = if (recipe.clockSafe) 0.42f else 0.30f
        val spanFraction = 0.56f
        val baseY = height * (baseFraction + (layerIndex.toFloat() / max(1, totalLayers)) * spanFraction + p.panY * 0.25f)
        val amp = height * (0.045f + p.complexity * 0.042f) * (0.75f + 0.35f * (layerIndex % 2))
        val tilt = (p.angle / 90f) * height * 0.14f

        val path = Path()
        val steps = 90
        path.moveTo(-20f, height + 40f)
        for (i in 0..steps) {
            val u = i.toFloat() / steps
            val x = u * (width + 40f) - 20f
            val y = baseY +
                tilt * (u - 0.5f) +
                sin(u * 2f * PI.toFloat() * freq1 + phase1) * amp +
                sin(u * 2f * PI.toFloat() * freq2 + phase2) * (amp * 0.36f)
            if (i == 0) path.lineTo(x, y) else path.lineTo(x, y)
        }
        path.lineTo(width + 20f, height + 40f)
        path.close()
        return path
    }

    private fun drawLayerRange(
        canvas: Canvas,
        width: Int,
        height: Int,
        recipe: WallpaperRecipe,
        startIdx: Int,
        endExclusive: Int
    ) {
        val colors = resolvedColors(recipe)
        val total = recipe.params.layers.coerceIn(2, 12)
        val shadowAlpha = (recipe.params.shadowDepth * 95f).toInt().coerceIn(0, 120)
        val scale = width / 1080f

        for (i in startIdx until endExclusive) {
            val path = buildWavePath(i, total, width, height, recipe)
            val t = (i + 1).toFloat() / total.toFloat()
            val colorIdx = (t * (colors.size - 1)).coerceIn(0f, (colors.size - 1).toFloat())
            val lo = colorIdx.toInt()
            val hi = min(colors.size - 1, lo + 1)
            val fill = lerpColor(colors[lo], colors[hi], colorIdx - lo)

            // Soft layered paper-cut shadow upward
            if (shadowAlpha > 0) {
                val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.FILL
                    color = Color.argb((shadowAlpha * 0.55f).toInt(), 0, 0, 0)
                }
                canvas.save()
                canvas.translate(0f, -12f * scale)
                canvas.drawPath(path, shadowPaint)
                canvas.restore()
            }

            val layerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                shader = LinearGradient(
                    0f, height * 0.35f, 0f, height.toFloat(),
                    adjustLuminance(fill, 1.06f),
                    adjustLuminance(fill, 0.88f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawPath(path, layerPaint)

            // Crisp matte rim highlight
            val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = max(1f, 2f * scale)
                color = Color.argb(45, 255, 255, 255)
            }
            canvas.drawPath(path, rimPaint)
        }
    }

    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val colors = resolvedColors(recipe)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, height.toFloat(),
                colors[0], lerpColor(colors[0], colors[1], 0.55f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val total = recipe.params.layers.coerceIn(2, 12)
        val split = if (recipe.text.enabled && recipe.text.depthBehind) max(1, total / 2 - 1) else total
        drawLayerRange(canvas, width, height, recipe, 0, split)
    }

    override fun drawForegroundOcclusion(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        if (!recipe.text.enabled || !recipe.text.depthBehind) return
        val total = recipe.params.layers.coerceIn(2, 12)
        val split = max(1, total / 2 - 1)
        drawLayerRange(canvas, width, height, recipe, split, total)
    }
}

/**
 * 3. FLOW — Magnetic flow-field streamlines & silky organic ribbons.
 */
object FlowEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val colors = resolvedColors(recipe)
        val p = recipe.params
        val noise = ValueNoise2D(recipe.seed * 19L + 7L)
        val rng = DeterministicRandom(recipe.seed * 43L + 5L)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                colors[0], if (recipe.amoledBlack) Color.BLACK else lerpColor(colors[0], colors[1], 0.65f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val isSmall = width < 420
        val numLines = if (isSmall) (p.density * 3).coerceIn(28, 65) else (p.density * 7).coerceIn(45, 200)
        val stepLen = max(6f, width / (if (isSmall) 48f else 110f))
        val maxSteps = if (isSmall) (24 + p.complexity * 28).toInt() else (55 + p.complexity * 90).toInt()
        val fieldScale = (1.6f / p.scale.coerceIn(0.4f, 3f)) * p.zoom
        val baseAngle = Math.toRadians(p.angle.toDouble()).toFloat()

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }

        // Broad matte ribbons behind fine flow lines
        for (r in 0 until min(5, p.layers)) {
            val ribbon = Path()
            val startX = rng.nextFloat(-width * 0.1f, width * 1.1f)
            val startY = rng.nextFloat(-height * 0.1f, height * 1.1f)
            var cx = startX
            var cy = startY
            ribbon.moveTo(cx, cy)
            for (s in 0 until maxSteps) {
                val n = noise.fbm((cx / width) * fieldScale + p.panX, (cy / height) * fieldScale + p.panY, 3)
                val theta = (n * 4f * PI.toFloat()) + baseAngle
                cx += cos(theta) * stepLen * 1.8f
                cy += sin(theta) * stepLen * 1.8f
                ribbon.lineTo(cx, cy)
            }
            strokePaint.color = colors[1 + (r % (colors.size - 1))]
            strokePaint.alpha = 85
            strokePaint.strokeWidth = max(18f, width * 0.09f) * (1f - r * 0.12f)
            canvas.drawPath(ribbon, strokePaint)
        }

        // Fine precision streamlines
        for (i in 0 until numLines) {
            val path = Path()
            var x = rng.nextFloat(-width * 0.08f, width * 1.08f)
            var y = rng.nextFloat(-height * 0.08f, height * 1.08f)
            path.moveTo(x, y)
            for (s in 0 until maxSteps) {
                val n = noise.fbm((x / width) * fieldScale + p.panX, (y / height) * fieldScale + p.panY, 3)
                val theta = n * 4f * PI.toFloat() + baseAngle
                x += cos(theta) * stepLen
                y += sin(theta) * stepLen
                path.lineTo(x, y)
                if (x < -width * 0.25f || x > width * 1.25f || y < -height * 0.25f || y > height * 1.25f) break
            }
            val color = colors[1 + (i % (colors.size - 1))]
            strokePaint.color = color
            strokePaint.alpha = rng.nextInt(125, 235)
            strokePaint.strokeWidth = max(1.1f, (width / 1080f) * rng.nextFloat(1.4f, 4.2f))
            canvas.drawPath(path, strokePaint)
        }
    }
}

/**
 * 4. GEO — Bauhaus / Swiss geometric poster compositions & faceted low-poly triangles.
 */
object GeoEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val colors = resolvedColors(recipe)
        val rng = DeterministicRandom(recipe.seed * 61L + 13L)
        val useLowPoly = recipe.params.complexity > 0.72f

        canvas.drawColor(colors[0])
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        if (useLowPoly) {
            val cols = (4 + recipe.params.density / 4).coerceIn(4, 9)
            val rows = (cols * height / max(1, width)).coerceIn(6, 16)
            val cw = width.toFloat() / cols
            val ch = height.toFloat() / rows
            val pts = Array(rows + 1) { r ->
                Array(cols + 1) { c ->
                    val jx = if (c == 0 || c == cols) 0f else rng.nextFloat(-cw * 0.36f, cw * 0.36f)
                    val jy = if (r == 0 || r == rows) 0f else rng.nextFloat(-ch * 0.36f, ch * 0.36f)
                    Pair(c * cw + jx, r * ch + jy)
                }
            }
            for (r in 0 until rows) {
                for (c in 0 until cols) {
                    val p00 = pts[r][c]
                    val p10 = pts[r][c + 1]
                    val p11 = pts[r + 1][c + 1]
                    val p01 = pts[r + 1][c]
                    val shade1 = 0.86f + ((r.toFloat() / rows) * 0.24f) + rng.nextFloat(-0.08f, 0.08f)
                    val shade2 = 0.84f + ((c.toFloat() / cols) * 0.24f) + rng.nextFloat(-0.08f, 0.08f)
                    val base1 = colors[rng.nextInt(1, colors.size)]
                    val base2 = colors[rng.nextInt(1, colors.size)]

                    val t1 = Path().apply {
                        moveTo(p00.first, p00.second); lineTo(p10.first, p10.second); lineTo(p11.first, p11.second); close()
                    }
                    paint.color = adjustLuminance(base1, shade1)
                    canvas.drawPath(t1, paint)

                    val t2 = Path().apply {
                        moveTo(p00.first, p00.second); lineTo(p11.first, p11.second); lineTo(p01.first, p01.second); close()
                    }
                    paint.color = adjustLuminance(base2, shade2)
                    canvas.drawPath(t2, paint)
                }
            }
            return
        }

        // Bauhaus / Swiss minimalist geometric poster
        canvas.save()
        canvas.rotate(recipe.params.angle * 0.45f, width * 0.5f, height * 0.5f)
        val gridCols = (2 + (recipe.params.layers - 4) / 3).coerceIn(2, 4)
        val gridRows = (3 + recipe.params.density / 8).coerceIn(3, 6)
        val tileW = (width.toFloat() * recipe.params.scale.coerceIn(0.8f, 1.4f)) / gridCols
        val tileH = (height.toFloat() * recipe.params.scale.coerceIn(0.8f, 1.4f)) / gridRows
        val startRow = if (recipe.clockSafe) 1 else 0

        for (r in startRow until gridRows) {
            for (c in 0 until gridCols) {
                val left = c * tileW
                val top = r * tileH
                val rect = RectF(left, top, left + tileW, top + tileH)
                val bg = colors[rng.nextInt(colors.size)]
                paint.color = bg
                canvas.drawRect(rect, paint)

                val fg = colors[(colors.indexOf(bg) + rng.nextInt(1, colors.size)) % colors.size]
                paint.color = fg
                when (rng.nextInt(5)) {
                    0 -> canvas.drawArc(
                        RectF(left - tileW, top, left + tileW, top + tileH * 2f),
                        -90f, 90f, true, paint
                    )
                    1 -> canvas.drawArc(
                        RectF(left, top, left + tileW * 2f, top + tileH * 2f),
                        180f, 90f, true, paint
                    )
                    2 -> {
                        val rad = min(tileW, tileH) * rng.nextFloat(0.26f, 0.42f)
                        canvas.drawCircle(rect.centerX(), rect.centerY(), rad, paint)
                    }
                    3 -> {
                        // Clean vertical arch pill
                        val inset = min(tileW, tileH) * 0.14f
                        val arch = RectF(left + inset, top + inset, left + tileW - inset, top + tileH * 1.4f)
                        canvas.drawRoundRect(arch, tileW * 0.5f, tileW * 0.5f, paint)
                    }
                    else -> {
                        // Diagonal split triangle
                        val tri = Path().apply {
                            moveTo(left, top + tileH)
                            lineTo(left + tileW, top)
                            lineTo(left + tileW, top + tileH)
                            close()
                        }
                        canvas.drawPath(tri, paint)
                    }
                }
            }
        }

        // Crisp hairline Swiss grid overlay
        val gridPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = max(1f, width / 900f)
            color = Color.argb(38, 0, 0, 0)
        }
        canvas.drawLine(width / 2f, 0f, width / 2f, height.toFloat(), gridPaint)
        canvas.restore()
    }

    override fun drawForegroundOcclusion(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        if (!recipe.text.enabled || !recipe.text.depthBehind) return
        val colors = resolvedColors(recipe)
        val archPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = colors.last()
            alpha = 230
        }
        val archW = width * 0.42f
        canvas.drawArc(
            RectF(width * 0.5f - archW, height * 0.42f, width * 0.5f + archW, height * 1.05f),
            180f, 180f, true, archPaint
        )
    }
}

/**
 * 5. NOISE — Organic matte mesh blobs & halftone dot-matrix study.
 */
object NoiseEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val colors = resolvedColors(recipe)
        val rng = DeterministicRandom(recipe.seed * 89L + 29L)
        val p = recipe.params

        canvas.drawColor(colors[0])
        val blobPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        canvas.save()
        canvas.rotate(p.angle, width * 0.5f, height * 0.5f)
        val blobCount = (3 + p.layers + p.density / 8).coerceIn(4, 15)
        for (i in 0 until blobCount) {
            val cx = rng.nextFloat(-width * 0.1f, width * 1.1f)
            val cy = rng.nextFloat(-height * 0.05f, height * 1.05f)
            val rad = max(width, height) * rng.nextFloat(0.24f, 0.54f) * p.scale.coerceIn(0.6f, 1.8f)
            val col = colors[1 + (i % (colors.size - 1))]
            blobPaint.shader = RadialGradient(
                cx, cy, rad,
                intArrayOf(
                    Color.argb((170 + p.complexity * 70).toInt().coerceIn(140, 240), Color.red(col), Color.green(col), Color.blue(col)),
                    Color.argb(0, Color.red(col), Color.green(col), Color.blue(col))
                ),
                floatArrayOf(0f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, rad, blobPaint)
        }
        canvas.restore()
    }
}

/**
 * 6. COSMO — AMOLED starfield, orbital arcs, real offline Moon Phase, 365-dot Year Grid & Day Cycle.
 */
object CosmoEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val colors = resolvedColors(recipe)
        val rng = DeterministicRandom(recipe.seed * 53L + 3L)

        // Base canvas (deep AMOLED pitch black or solar-tinted sky for TIME_OF_DAY)
        val bgTop: Int
        val bgBot: Int
        if (recipe.dynamicMode == DynamicMode.TIME_OF_DAY) {
            val solar = AstroMath.timeOfDayFactor(LocalTime.now())
            val nightTop = Color.parseColor("#080A0F")
            val dayTop = colors.getOrElse(2) { Color.parseColor("#3D5E79") }
            val duskBot = colors.getOrElse(3) { Color.parseColor("#C7A688") }
            bgTop = lerpColor(nightTop, dayTop, solar * 0.85f)
            bgBot = lerpColor(Color.parseColor("#11131A"), duskBot, solar * 0.72f)
        } else {
            bgTop = if (recipe.amoledBlack) Color.BLACK else colors[0]
            bgBot = if (recipe.amoledBlack) Color.BLACK else lerpColor(colors[0], colors[1], 0.9f)
        }

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, height.toFloat(), bgTop, bgBot, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Subtle starfield
        val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = colors.last()
        }
        val starCount = (110 + recipe.params.density * 14).coerceIn(80, 420)
        for (i in 0 until starCount) {
            val sx = rng.nextFloat(0f, width.toFloat())
            val sy = rng.nextFloat(0f, height.toFloat())
            val sr = max(0.8f, (width / 1080f) * rng.nextFloat(0.7f, 2.7f))
            starPaint.alpha = rng.nextInt(38, 210)
            canvas.drawCircle(sx, sy, sr, starPaint)
        }

        // Delicate orbital rings responding to Layers, Scale & Angle
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = max(1f, (width / 1080f) * 1.4f)
            color = colors.getOrElse(3) { Color.GRAY }
            alpha = 78
        }
        val cx = width * 0.5f
        val cy = height * (0.52f + recipe.params.panY * 0.12f)
        val maxR = min(width, height) * 0.44f * recipe.params.scale.coerceIn(0.65f, 1.55f)
        val orbitCount = recipe.params.layers.coerceIn(1, 12)
        canvas.save()
        canvas.rotate(recipe.params.angle, cx, cy)
        for (i in 1..orbitCount) {
            val rx = maxR * (0.35f + i * 0.18f)
            val ry = rx * (0.92f + (i % 2) * 0.08f)
            canvas.drawOval(RectF(cx - rx, cy - ry, cx + rx, cy + ry), ringPaint)
        }
        canvas.restore()

        when (recipe.dynamicMode) {
            DynamicMode.YEAR_PROGRESS -> drawYearProgressGrid(canvas, width, height, colors)
            DynamicMode.TIME_OF_DAY -> drawSolarHorizon(canvas, width, height, colors)
            else -> drawMoonPhase(canvas, cx, cy, min(width, height) * 0.21f * recipe.params.scale.coerceIn(0.65f, 1.45f), colors)
        }
    }

    private fun drawMoonPhase(canvas: Canvas, cx: Float, cy: Float, radius: Float, colors: IntArray) {
        val info = AstroMath.moonPhase(LocalDate.now())
        val litColor = lerpColor(colors.last(), Color.WHITE, 0.45f)
        val shadowColor = Color.parseColor("#0B0C0E")

        // Subtle atmospheric rim glow
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, radius * 1.65f,
                intArrayOf(Color.argb(42, 235, 240, 250), Color.TRANSPARENT),
                floatArrayOf(0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, radius * 1.65f, glowPaint)

        // Base dark moon sphere
        val darkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = shadowColor }
        canvas.drawCircle(cx, cy, radius, darkPaint)

        // Illuminated disc clipped with exact synodic ellipse
        val clip = Path().apply { addCircle(cx, cy, radius, Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(clip)

        val litPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = litColor }
        val p = info.phase // 0=new, 0.25=first q, 0.5=full, 0.75=last q
        val waxing = p < 0.5
        val termWidth = abs(cos(2.0 * PI * p)).toFloat() * radius

        // Draw illuminated half
        val halfRect = if (waxing) {
            RectF(cx, cy - radius, cx + radius, cy + radius)
        } else {
            RectF(cx - radius, cy - radius, cx, cy + radius)
        }
        canvas.drawRect(halfRect, litPaint)

        // Draw terminator ellipse (lit for gibbous, shadow for crescent)
        val isGibbous = p > 0.25 && p < 0.75
        val ellipsePaint = if (isGibbous) litPaint else darkPaint
        canvas.drawOval(RectF(cx - termWidth, cy - radius, cx + termWidth, cy + radius), ellipsePaint)

        // Subtle crater texture dots inside moon
        val craterRng = DeterministicRandom(4099L)
        val craterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(26, 20, 24, 30) }
        for (i in 0 until 26) {
            val ang = craterRng.nextFloat(0f, (2.0 * PI).toFloat())
            val dist = sqrt(craterRng.nextFloat()) * radius * 0.85f
            canvas.drawCircle(
                cx + cos(ang) * dist,
                cy + sin(ang) * dist,
                radius * craterRng.nextFloat(0.03f, 0.14f),
                craterPaint
            )
        }
        canvas.restore()
    }

    private fun drawYearProgressGrid(canvas: Canvas, width: Int, height: Int, colors: IntArray) {
        val yp = AstroMath.yearProgress(LocalDate.now())
        val cols = 15
        val rows = (yp.totalDays + cols - 1) / cols
        val gridW = width * 0.68f
        val cell = gridW / cols
        val startX = (width - gridW) / 2f + cell / 2f
        val startY = height * 0.30f
        val dotR = cell * 0.28f

        val passedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colors.last() }
        val todayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#6FA6D6") }
        val futurePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.getOrElse(2) { Color.DKGRAY }
            alpha = 145
        }

        for (d in 1..yp.totalDays) {
            val idx = d - 1
            val r = idx / cols
            val c = idx % cols
            val x = startX + c * cell
            val y = startY + r * cell
            val paint = when {
                d < yp.dayOfYear -> passedPaint
                d == yp.dayOfYear -> todayPaint
                else -> futurePaint
            }
            val rActual = if (d == yp.dayOfYear) dotR * 1.35f else dotR
            canvas.drawCircle(x, y, rActual, paint)
        }

        // Crisp year summary micro-label
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.last()
            alpha = 180
            textAlign = Paint.Align.CENTER
            textSize = max(24f, width * 0.032f)
            letterSpacing = 0.14f
        }
        val bottomY = startY + rows * cell + cell * 1.8f
        canvas.drawText("${yp.year}  ·  ${yp.dayOfYear}/${yp.totalDays}  ·  ${"%.0f".format(yp.percent)}%", width / 2f, bottomY, labelPaint)
    }

    private fun drawSolarHorizon(canvas: Canvas, width: Int, height: Int, colors: IntArray) {
        val solar = AstroMath.timeOfDayFactor(LocalTime.now())
        val cx = width * 0.5f
        val sunY = height * (0.72f - solar * 0.36f)
        val sunR = min(width, height) * 0.16f

        val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, sunY, sunR * 2.2f,
                intArrayOf(
                    colors.last(),
                    Color.argb(110, Color.red(colors.last()), Color.green(colors.last()), Color.blue(colors.last())),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.42f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, sunY, sunR * 2.2f, sunPaint)

        // Matte horizon silhouette layer
        val horizon = Path().apply {
            moveTo(0f, height * 0.68f)
            quadTo(width * 0.35f, height * 0.61f, width * 0.65f, height * 0.69f)
            quadTo(width * 0.85f, height * 0.73f, width.toFloat(), height * 0.66f)
            lineTo(width.toFloat(), height.toFloat())
            lineTo(0f, height.toFloat())
            close()
        }
        val landPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#111110") }
        canvas.drawPath(horizon, landPaint)
    }
}
