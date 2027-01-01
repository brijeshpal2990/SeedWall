package com.seedwall.app.domain.engines

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.seedwall.app.domain.model.WallpaperRecipe
import com.seedwall.app.domain.seed.DeterministicRandom
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private fun paletteOf(recipe: WallpaperRecipe): IntArray {
    val list = recipe.palette.map { parseColorSafe(it) }.toMutableList()
    while (list.size < 5) list.add(list.lastOrNull() ?: Color.GRAY)
    if (recipe.amoledBlack) list[0] = Color.BLACK
    return list.toIntArray()
}

/**
 * 7. RIPPLE — Concentric optical interference / zen water-drop ripples & Moiré arcs.
 */
object RippleEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val colors = paletteOf(recipe)
        val p = recipe.params
        val rng = DeterministicRandom(recipe.seed * 73L + 19L)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                colors[0], if (recipe.amoledBlack) Color.BLACK else lerpColor(colors[0], colors[1], 0.72f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        val centers = p.layers.coerceIn(1, 10)
        val ringCount = (p.density * 1.4f).toInt().coerceIn(8, 36)
        val strokeScale = max(1f, width / 1080f)
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
        }

        canvas.save()
        canvas.rotate(p.angle * 0.4f, width * 0.5f, height * 0.5f)
        for (c in 0 until centers) {
            val cx = width * rng.nextFloat(0.2f, 0.8f) + p.panX * width * 0.35f
            val cy = height * rng.nextFloat(0.25f, 0.82f) + p.panY * height * 0.3f
            val maxR = max(width, height) * rng.nextFloat(0.45f, 0.92f) * p.scale.coerceIn(0.6f, 1.8f)
            val baseCol = colors[1 + (c % (colors.size - 1))]
            val step = maxR / ringCount
            for (i in 1..ringCount) {
                val r = i * step
                val t = i.toFloat() / ringCount
                ringPaint.color = lerpColor(baseCol, colors.last(), t * 0.55f)
                ringPaint.alpha = ((1f - t * 0.65f) * (150 + p.complexity * 90)).toInt().coerceIn(30, 235)
                ringPaint.strokeWidth = strokeScale * (if (i % 5 == 0) 3.4f else 1.55f)
                canvas.drawCircle(cx, cy, r, ringPaint)
            }
            // Crisp center drop dot
            val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = colors.last()
                alpha = 210
            }
            canvas.drawCircle(cx, cy, max(4f, strokeScale * 7f), dotPaint)
        }
        canvas.restore()
    }
}

/**
 * 8. PRISM — Architectural matte light beams, angled shadow planes & sunlit minimalism.
 */
object PrismEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val colors = paletteOf(recipe)
        val p = recipe.params
        val rng = DeterministicRandom(recipe.seed * 107L + 41L)

        // Base atmospheric gradient wall
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                colors[0], colors[1],
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bg)

        // Sweeping diagonal light shafts
        val beamCount = p.layers.coerceIn(2, 12)
        val tiltRad = Math.toRadians((p.angle + rng.nextFloat(-20f, 20f)).toDouble())
        val dx = (sin(tiltRad) * height * 0.9f).toFloat()
        val beamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        for (i in 0 until beamCount) {
            val topX = (width * (i.toFloat() / beamCount)) + rng.nextFloat(-width * 0.1f, width * 0.1f) + p.panX * width * 0.4f
            val beamW = (width / beamCount) * rng.nextFloat(0.45f, 1.35f) * p.scale.coerceIn(0.65f, 1.6f)
            val col = colors[2 + (i % (colors.size - 2))]
            val alpha = (65 + p.complexity * 115).toInt().coerceIn(50, 185)
            beamPaint.shader = LinearGradient(
                topX, 0f, topX + dx, height.toFloat(),
                Color.argb(alpha, Color.red(col), Color.green(col), Color.blue(col)),
                Color.argb(12, Color.red(col), Color.green(col), Color.blue(col)),
                Shader.TileMode.CLAMP
            )
            val poly = Path().apply {
                moveTo(topX, -20f)
                lineTo(topX + beamW, -20f)
                lineTo(topX + beamW + dx, height + 20f)
                lineTo(topX + dx * 0.8f, height + 20f)
                close()
            }
            canvas.drawPath(poly, beamPaint)
        }

        // Crisp architectural window-slat shadows
        val slatCount = (p.density / 3).coerceIn(2, 9)
        val slatPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = adjustLuminance(colors.last(), 0.25f)
            alpha = (42 + p.shadowDepth * 80).toInt().coerceIn(25, 115)
        }
        canvas.save()
        canvas.rotate(p.angle * 0.65f - 18f, width * 0.5f, height * 0.5f)
        val startY = height * 0.18f + p.panY * height * 0.2f
        val gap = (height * 0.72f) / slatCount
        for (s in 0 until slatCount) {
            val y = startY + s * gap
            canvas.drawRect(-width * 0.4f, y, width * 1.4f, y + gap * 0.34f, slatPaint)
        }
        canvas.restore()

        // Geometric focal monolith bar
        val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.last()
            alpha = 215
        }
        val boxW = width * 0.34f * p.scale.coerceIn(0.7f, 1.3f)
        val boxH = height * 0.42f
        val bx = width * rng.nextFloat(0.22f, 0.55f) - boxW * 0.25f
        val by = height * 0.34f
        canvas.drawRoundRect(RectF(bx, by, bx + boxW, by + boxH), 18f, 18f, monoPaint)
    }

    override fun drawForegroundOcclusion(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        if (!recipe.text.enabled || !recipe.text.depthBehind) return
        val colors = paletteOf(recipe)
        val fg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors[1]
            alpha = 215
        }
        val poly = Path().apply {
            moveTo(0f, height * 0.62f)
            lineTo(width.toFloat(), height * 0.44f)
            lineTo(width.toFloat(), height.toFloat())
            lineTo(0f, height.toFloat())
            close()
        }
        canvas.drawPath(poly, fg)
    }
}

/**
 * 9. BOTANIC — Minimalist mid-century gallery botanical stems, leaves & arched frames.
 */
object BotanicEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val colors = paletteOf(recipe)
        val p = recipe.params
        val rng = DeterministicRandom(recipe.seed * 149L + 23L)

        canvas.drawColor(colors[0])

        // Soft gallery arch backdrop
        val archPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colors[1] }
        val archMarginX = width * 0.12f
        val archTop = height * (if (recipe.clockSafe) 0.28f else 0.18f)
        canvas.drawRoundRect(
            RectF(archMarginX, archTop, width - archMarginX, height * 0.94f),
            width * 0.42f, width * 0.42f, archPaint
        )

        // Minimal sun/backdrop disc
        val discPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors[2]
            alpha = 185
        }
        val discR = min(width, height) * 0.18f * p.scale.coerceIn(0.65f, 1.35f)
        canvas.drawCircle(width * rng.nextFloat(0.32f, 0.68f), archTop + discR * 1.1f, discR, discPaint)

        // Graceful botanical stems & symmetrical leaves
        val stemCount = p.layers.coerceIn(2, 12)
        val stemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = max(2.2f, (width / 1080f) * 5.2f)
            color = colors.last()
        }
        val leafPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        canvas.save()
        canvas.rotate(p.angle * 0.25f, width * 0.5f, height * 0.85f)
        for (s in 0 until stemCount) {
            val baseX = width * (0.26f + (s.toFloat() / max(1, stemCount - 1)) * 0.48f) + rng.nextFloat(-width * 0.04f, width * 0.04f)
            val topX = baseX + rng.nextFloat(-width * 0.14f, width * 0.14f)
            val topY = height * rng.nextFloat(0.32f, 0.56f)
            val ctrlX = (baseX + topX) * 0.5f + rng.nextFloat(-width * 0.11f, width * 0.11f)
            val ctrlY = (height + topY) * 0.5f

            val stemPath = Path().apply {
                moveTo(baseX, height + 20f)
                quadTo(ctrlX, ctrlY, topX, topY)
            }
            stemPaint.alpha = 200
            canvas.drawPath(stemPath, stemPaint)

            val leafPairs = (p.density / 4).coerceIn(3, 8)
            for (l in 1..leafPairs) {
                val t = l.toFloat() / (leafPairs + 1)
                val lx = (1 - t) * (1 - t) * baseX + 2 * (1 - t) * t * ctrlX + t * t * topX
                val ly = (1 - t) * (1 - t) * (height + 20f) + 2 * (1 - t) * t * ctrlY + t * t * topY
                val leafLen = width * (0.055f + (1f - t * 0.5f) * 0.075f) * p.scale.coerceIn(0.65f, 1.35f)
                val leafW = leafLen * (0.34f + p.complexity * 0.18f)

                leafPaint.color = if ((l + s) % 2 == 0) colors[3] else colors.last()
                leafPaint.alpha = 225
                for (side in listOf(-1f, 1f)) {
                    canvas.save()
                    canvas.translate(lx, ly)
                    canvas.rotate(side * (34f + t * 18f))
                    val leaf = Path().apply {
                        moveTo(0f, 0f)
                        quadTo(side * leafW, -leafLen * 0.45f, side * leafLen * 0.25f, -leafLen)
                        quadTo(-side * leafW * 0.45f, -leafLen * 0.45f, 0f, 0f)
                        close()
                    }
                    canvas.drawPath(leaf, leafPaint)
                    canvas.restore()
                }
            }
        }
        canvas.restore()
    }
}

/**
 * 10. TERRAIN — Atmospheric minimal Scandinavian mountain ranges with sun/moon disc & mist.
 */
object TerrainEngine : ProceduralEngine {
    private fun drawRidge(
        canvas: Canvas,
        width: Int,
        height: Int,
        yBase: Float,
        amp: Float,
        color: Int,
        seed: Long,
        roughness: Float
    ) {
        val noise = ValueNoise2D(seed)
        val path = Path()
        val steps = 68
        path.moveTo(-10f, height + 20f)
        for (i in 0..steps) {
            val u = i.toFloat() / steps
            val x = u * (width + 20f) - 10f
            val n = noise.fbm(u * (2.6f + roughness * 2.4f), 0.7f + (seed % 11) * 0.2f, 4)
            val ridge = yBase - (n * amp) - sin(u * PI.toFloat()).let { it * it * amp * 0.25f }
            path.lineTo(x, ridge)
        }
        path.lineTo(width + 10f, height + 20f)
        path.close()
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, yBase - amp, 0f, height.toFloat(),
                adjustLuminance(color, 1.05f),
                adjustLuminance(color, 0.78f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(path, fill)
    }

    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val colors = paletteOf(recipe)
        val p = recipe.params
        val rng = DeterministicRandom(recipe.seed * 163L + 5L)

        // Sky gradient
        val sky = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, height * 0.72f,
                colors[0], lerpColor(colors[0], colors[1], 0.9f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), sky)

        // Sun / Moon disc
        val sunX = width * rng.nextFloat(0.25f, 0.75f)
        val sunY = height * rng.nextFloat(0.28f, 0.44f) + p.panY * height * 0.1f
        val sunR = min(width, height) * rng.nextFloat(0.09f, 0.17f) * p.scale.coerceIn(0.65f, 1.4f)
        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                sunX, sunY, sunR * 2.1f,
                intArrayOf(
                    Color.argb(90, Color.red(colors.last()), Color.green(colors.last()), Color.blue(colors.last())),
                    Color.TRANSPARENT
                ),
                floatArrayOf(0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(sunX, sunY, sunR * 2.1f, glow)
        canvas.drawCircle(sunX, sunY, sunR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colors.last() })

        // Back mountain ridges
        val total = p.layers.coerceIn(2, 12)
        val split = if (recipe.text.enabled && recipe.text.depthBehind) max(2, total / 2) else total
        val startY = height * 0.50f
        val spanY = height * 0.42f
        for (i in 0 until split) {
            val t = i.toFloat() / max(1, total - 1)
            val colIdx = (1f + t * (colors.size - 2)).coerceIn(1f, (colors.size - 1).toFloat())
            val lo = colIdx.toInt()
            val hi = min(colors.size - 1, lo + 1)
            val col = lerpColor(colors[lo], colors[hi], colIdx - lo)
            val yBase = startY + t * spanY
            val amp = height * (0.14f - t * 0.045f) * p.scale.coerceIn(0.7f, 1.35f)
            drawRidge(canvas, width, height, yBase, amp, col, recipe.seed + i * 919L, p.complexity)
            // Soft atmospheric mist band between ranges
            val mist = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, yBase - amp * 0.25f, 0f, yBase + amp * 0.55f,
                    Color.TRANSPARENT,
                    Color.argb((38 * (1f - t * 0.5f)).toInt(), Color.red(colors[0]), Color.green(colors[0]), Color.blue(colors[0])),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, yBase - amp * 0.25f, width.toFloat(), yBase + amp * 0.55f, mist)
        }
    }

    override fun drawForegroundOcclusion(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        if (!recipe.text.enabled || !recipe.text.depthBehind) return
        val colors = paletteOf(recipe)
        val p = recipe.params
        val total = p.layers.coerceIn(2, 12)
        val split = max(2, total / 2)
        val startY = height * 0.50f
        val spanY = height * 0.42f
        for (i in split until total) {
            val t = i.toFloat() / max(1, total - 1)
            val colIdx = (1f + t * (colors.size - 2)).coerceIn(1f, (colors.size - 1).toFloat())
            val lo = colIdx.toInt()
            val hi = min(colors.size - 1, lo + 1)
            val col = lerpColor(colors[lo], colors[hi], colIdx - lo)
            val yBase = startY + t * spanY
            val amp = height * (0.14f - t * 0.045f) * p.scale.coerceIn(0.7f, 1.35f)
            drawRidge(canvas, width, height, yBase, amp, col, recipe.seed + i * 919L, p.complexity)
        }
    }
}
