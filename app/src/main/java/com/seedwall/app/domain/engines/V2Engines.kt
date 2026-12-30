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
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private fun v2Colors(recipe: WallpaperRecipe): IntArray {
    val list = recipe.palette.map { parseColorSafe(it) }.toMutableList()
    while (list.size < 5) list.add(list.lastOrNull() ?: Color.GRAY)
    if (recipe.amoledBlack) {
        list[0] = Color.BLACK
        list[1] = Color.rgb(6, 7, 10)
    }
    return list.toIntArray()
}

private fun withAlpha(color: Int, alpha: Int): Int =
    Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

private fun fillBgGradient(canvas: Canvas, w: Float, h: Float, top: Int, bottom: Int) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(0f, 0f, w * 0.35f, h, top, bottom, Shader.TileMode.CLAMP)
    }
    canvas.drawRect(0f, 0f, w, h, paint)
}

/** 1. AURORA SILK — luminous layered northern-lights ribbons with subtle crisp starfield */
object AuroraEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v2Colors(recipe)
        val rng = DeterministicRandom(recipe.seed * 17L + 11L)
        val w = width.toFloat()
        val h = height.toFloat()
        fillBgGradient(canvas, w, h, c[0], if (recipe.amoledBlack) Color.BLACK else lerpColor(c[0], c[1], 0.9f))

        val bands = recipe.params.layers.coerceIn(3, 7)
        for (b in 0 until bands) {
            val baseY = h * (0.20f + b * (0.58f / bands) + (rng.nextFloat() - 0.5f) * 0.06f)
            val amp = h * (0.055f + 0.045f * recipe.params.complexity)
            val phase = rng.nextFloat() * 6.28f
            val freq = (1.6f + rng.nextFloat() * 1.4f) / max(1f, recipe.params.scale)
            val accent = if (b % 2 == 0) c[2] else c[3]
            val bandH = h * (0.20f + rng.nextFloat() * 0.14f)

            val path = Path().apply {
                moveTo(0f, baseY)
                val steps = 28
                for (i in 0..steps) {
                    val x = w * i / steps
                    val t = i.toFloat() / steps
                    val y = baseY + sin(t * PI * freq + phase).toFloat() * amp +
                        cos(t * PI * freq * 0.6f + b).toFloat() * amp * 0.35f
                    lineTo(x, y)
                }
                lineTo(w, baseY + bandH)
                lineTo(0f, baseY + bandH * 0.92f)
                close()
            }
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, baseY - amp, w, baseY + bandH,
                    intArrayOf(withAlpha(accent, 18), withAlpha(accent, 155), withAlpha(c[4], 105), withAlpha(c[1], 0)),
                    floatArrayOf(0f, 0.38f, 0.68f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawPath(path, paint)
        }

        // Clean pinpoint stars in upper half
        val starPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val starCount = if (width < 500) 32 else 68
        for (i in 0 until starCount) {
            starPaint.color = Color.argb(rng.nextInt(70, 220), 255, 255, 255)
            val r = (w / 1080f) * rng.nextFloat(1.1f, 3.1f)
            canvas.drawCircle(rng.nextFloat() * w, rng.nextFloat() * h * 0.56f, r, starPaint)
        }
    }
}

/** 2. FLUID MARBLE — velvety organic radial pools interlaced with delicate mineral veins */
object MarbleEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v2Colors(recipe)
        val rng = DeterministicRandom(recipe.seed * 23L + 5L)
        val w = width.toFloat()
        val h = height.toFloat()
        fillBgGradient(canvas, w, h, c[0], c[1])

        val pools = (recipe.params.density.coerceIn(8, 22) * 0.85f).toInt().coerceAtLeast(8)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until pools) {
            val cx = rng.nextFloat() * w
            val cy = rng.nextFloat() * h
            val rad = w * rng.nextFloat(0.32f, 0.85f)
            val col = c[2 + (i % 3)]
            paint.shader = RadialGradient(
                cx, cy, max(4f, rad),
                intArrayOf(withAlpha(col, 175), withAlpha(col, 60), withAlpha(c[0], 0)),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.save()
            canvas.rotate(rng.nextFloat() * 180f, cx, cy)
            canvas.drawOval(RectF(cx - rad, cy - rad * 0.58f, cx + rad, cy + rad * 0.58f), paint)
            canvas.restore()
        }

        // Crisp flowing veins
        val veinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        val veins = recipe.params.layers.coerceIn(4, 8)
        for (k in 0 until veins) {
            val y0 = h * (0.12f + k * (0.76f / veins))
            val path = Path().apply {
                moveTo(-w * 0.05f, y0)
                cubicTo(
                    w * 0.30f, y0 + (rng.nextFloat() - 0.5f) * h * 0.34f,
                    w * 0.70f, y0 + (rng.nextFloat() - 0.5f) * h * 0.34f,
                    w * 1.05f, y0 + (rng.nextFloat() - 0.5f) * h * 0.22f
                )
            }
            veinPaint.color = withAlpha(if (k % 2 == 0) c[4] else c[3], 92)
            veinPaint.strokeWidth = max(1.2f, w * 0.0045f * (0.8f + (k % 3) * 0.35f))
            canvas.drawPath(path, veinPaint)
        }
    }
}

/** 3. ARCH SUNLIGHT — minimalist architectural nested arches bathed in soft warm light */
object ArchEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v2Colors(recipe)
        val rng = DeterministicRandom(recipe.seed * 31L + 7L)
        val w = width.toFloat()
        val h = height.toFloat()
        val skyTop = if (recipe.amoledBlack) Color.BLACK else c[4]
        val skyBot = if (recipe.amoledBlack) c[1] else lerpColor(c[3], c[4], 0.55f)
        fillBgGradient(canvas, w, h, skyTop, skyBot)

        val layers = recipe.params.layers.coerceIn(3, 6)
        val cx = w * (0.5f + recipe.params.panX * 0.14f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Subtle diagonal sunbeam
        val beamPath = Path().apply {
            moveTo(0f, h * 0.08f)
            lineTo(w * 0.65f, 0f)
            lineTo(w, h * 0.42f)
            lineTo(0f, h * 0.64f)
            close()
        }
        paint.shader = LinearGradient(
            0f, 0f, w, h * 0.6f,
            withAlpha(Color.WHITE, if (recipe.amoledBlack) 28 else 75),
            Color.TRANSPARENT,
            Shader.TileMode.CLAMP
        )
        canvas.drawPath(beamPath, paint)
        paint.shader = null

        for (i in 0 until layers) {
            val frac = i.toFloat() / max(1, layers - 1)
            val archW = w * (0.86f - frac * 0.52f)
            val topY = h * (0.20f + frac * 0.24f + (rng.nextFloat() - 0.5f) * 0.03f)
            val col = when {
                recipe.amoledBlack && i == layers - 1 -> Color.BLACK
                i == 0 -> c[1]
                i == layers - 1 -> c[0]
                else -> lerpColor(c[2], c[0], frac * 0.72f)
            }
            val arch = Path().apply {
                addArc(RectF(cx - archW / 2f, topY, cx + archW / 2f, topY + archW), 180f, 180f)
                lineTo(cx + archW / 2f, h + 10f)
                lineTo(cx - archW / 2f, h + 10f)
                close()
            }
            paint.color = col
            canvas.drawPath(arch, paint)
        }
    }

    override fun drawForegroundOcclusion(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v2Colors(recipe)
        val w = width.toFloat()
        val h = height.toFloat()
        val archW = w * 0.34f
        val topY = h * 0.46f
        val cx = w * 0.5f
        val arch = Path().apply {
            addArc(RectF(cx - archW / 2f, topY, cx + archW / 2f, topY + archW), 180f, 180f)
            lineTo(cx + archW / 2f, h + 10f)
            lineTo(cx - archW / 2f, h + 10f)
            close()
        }
        canvas.drawPath(arch, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (recipe.amoledBlack) Color.BLACK else c[0]
        })
    }
}

/** 4. ORIGAMI LOW-POLY — crisp faceted triangulated mesh with directional shading */
object OrigamiEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v2Colors(recipe)
        val rng = DeterministicRandom(recipe.seed * 37L + 13L)
        val w = width.toFloat()
        val h = height.toFloat()
        val cols = (3 + (recipe.params.density / 6)).coerceIn(3, 6)
        val rows = (cols * 2).coerceIn(6, 12)
        val cellW = w / cols
        val cellH = h / rows

        val pts = Array(rows + 1) { y ->
            Array(cols + 1) { x ->
                val jx = if (x == 0 || x == cols) 0f else (rng.nextFloat() - 0.5f) * cellW * 0.62f
                val jy = if (y == 0 || y == rows) 0f else (rng.nextFloat() - 0.5f) * cellH * 0.62f
                floatArrayOf(x * cellW + jx, y * cellH + jy)
            }
        }

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = max(0.8f, w / 900f)
            color = withAlpha(Color.WHITE, 26)
        }
        val path = Path()
        for (y in 0 until rows) {
            for (x in 0 until cols) {
                val a = pts[y][x]
                val b = pts[y][x + 1]
                val d = pts[y + 1][x + 1]
                val e = pts[y + 1][x]
                val baseGrad = y.toFloat() / max(1, rows - 1)
                val tris = if ((x + y) % 2 == 0) {
                    arrayOf(arrayOf(a, b, d), arrayOf(a, d, e))
                } else {
                    arrayOf(arrayOf(a, b, e), arrayOf(b, d, e))
                }
                tris.forEachIndexed { ti, tri ->
                    val palettePick = lerpColor(c[0], c[min(4, 2 + (rng.nextInt(3)))], (0.28f + baseGrad * 0.65f))
                    val lit = adjustLuminance(palettePick, if (ti == 0) rng.nextFloat(0.88f, 1.06f) else rng.nextFloat(0.76f, 0.96f))
                    paint.color = lit
                    path.reset()
                    path.moveTo(tri[0][0], tri[0][1])
                    path.lineTo(tri[1][0], tri[1][1])
                    path.lineTo(tri[2][0], tri[2][1])
                    path.close()
                    canvas.drawPath(path, paint)
                    canvas.drawPath(path, stroke)
                }
            }
        }
    }
}

/** 5. VORONOI CRYSTAL — luminous faceted jewel polygons with crisp specular borders */
object VoronoiCrystalEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v2Colors(recipe)
        val rng = DeterministicRandom(recipe.seed * 41L + 19L)
        val w = width.toFloat()
        val h = height.toFloat()
        fillBgGradient(canvas, w, h, c[0], c[1])

        val facets = recipe.params.density.coerceIn(10, 22)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val edgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = max(1f, w / 480f)
            color = withAlpha(Color.WHITE, 64)
        }
        val path = Path()
        for (i in 0 until facets) {
            val sx = rng.nextFloat() * w
            val sy = rng.nextFloat() * h
            val rad = w * rng.nextFloat(0.20f, 0.44f)
            val sides = rng.nextInt(5, 7)
            val rot = rng.nextFloat() * 6.28f
            val col = c[1 + rng.nextInt(4)]

            path.reset()
            for (s in 0 until sides) {
                val ang = rot + (s.toFloat() / sides) * (2f * PI.toFloat()) + (rng.nextFloat() - 0.5f) * 0.28f
                val rr = rad * rng.nextFloat(0.72f, 1.15f)
                val px = sx + cos(ang) * rr
                val py = sy + sin(ang) * rr
                if (s == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
            fillPaint.shader = LinearGradient(
                sx - rad, sy - rad, sx + rad, sy + rad,
                withAlpha(col, 205), withAlpha(c[0], 78),
                Shader.TileMode.CLAMP
            )
            canvas.drawPath(path, fillPaint)
            canvas.drawPath(path, edgePaint)
        }
    }
}

/** 6. MISTY PEAKS — serene layered alpine silhouettes under glowing low sun */
object MountainEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v2Colors(recipe)
        val rng = DeterministicRandom(recipe.seed * 43L + 3L)
        val w = width.toFloat()
        val h = height.toFloat()
        fillBgGradient(canvas, w, h, c[0], lerpColor(c[1], c[3], 0.52f))

        val sunX = w * rng.nextFloat(0.28f, 0.72f)
        val sunY = h * rng.nextFloat(0.20f, 0.34f)
        val sunR = w * 0.115f
        val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                sunX, sunY, w * 0.48f,
                intArrayOf(withAlpha(c[4], 220), withAlpha(c[3], 130), withAlpha(c[2], 0)),
                floatArrayOf(0f, 0.28f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, halo)
        canvas.drawCircle(sunX, sunY, sunR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c[4] })

        val layers = recipe.params.layers.coerceIn(4, 7)
        val path = Path()
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (layer in 0 until layers) {
            val f = layer.toFloat() / max(1, layers - 1)
            val baseY = h * (0.40f + f * 0.42f)
            val peakX = w * rng.nextFloat(0.14f, 0.86f)
            val amp = h * (0.10f + (1f - f) * 0.05f)
            path.reset()
            path.moveTo(0f, h + 10f)
            path.lineTo(0f, baseY)
            val steps = 26
            for (i in 0..steps) {
                val x = w * i / steps
                val dist = 1f - (abs(x - peakX) / w).coerceIn(0f, 1f)
                val ridge = sin(x * 0.025f * (1080f / max(1f, w)) + layer * 2.1f).toFloat() * h * 0.02f
                val y = baseY - dist * amp - ridge
                path.lineTo(x, y)
            }
            path.lineTo(w, h + 10f)
            path.close()
            paint.color = if (recipe.amoledBlack && layer == layers - 1) {
                Color.BLACK
            } else {
                lerpColor(c[2], c[0], 0.25f + f * 0.72f)
            }
            canvas.drawPath(path, paint)
        }
    }
}

/** 7. KINETIC RIBBON MESH — ultra-clean flowing parallel wave filaments on deep matte canvas */
object RibbonMeshEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v2Colors(recipe)
        val rng = DeterministicRandom(recipe.seed * 47L + 9L)
        val w = width.toFloat()
        val h = height.toFloat()
        fillBgGradient(canvas, w, h, if (recipe.amoledBlack) Color.BLACK else Color.rgb(7, 9, 15), c[0])

        val lineCount = (14 + recipe.params.density / 2).coerceIn(14, 28)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = max(1.3f, w / 420f)
        }
        val phase = rng.nextFloat() * 6.28f
        val path = Path()
        for (l in 0 until lineCount) {
            val f = l.toFloat() / max(1, lineCount - 1)
            val oy = h * (0.16f + f * 0.68f)
            val amp = h * (0.055f + 0.055f * recipe.params.complexity)
            path.reset()
            val steps = 36
            for (i in 0..steps) {
                val x = w * i / steps
                val t = i.toFloat() / steps
                val y = oy + sin(t * 2.2f * PI + l * 0.24f + phase).toFloat() * amp +
                    cos(t * 1.4f * PI + l * 0.14f).toFloat() * amp * 0.45f
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            paint.color = withAlpha(lerpColor(c[2], c[4], f), if (l % 2 == 0) 205 else 115)
            canvas.drawPath(path, paint)
        }
    }
}

/** 8. PAPER-CUT BOTANICAL LEAVES — sculptural matte leaves framing edges with crisp soft shadows */
object PaperLeavesEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v2Colors(recipe)
        val rng = DeterministicRandom(recipe.seed * 53L + 17L)
        val w = width.toFloat()
        val h = height.toFloat()
        fillBgGradient(canvas, w, h, c[0], c[1])

        val count = (6 + recipe.params.layers).coerceIn(8, 13)
        val leafPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val veinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = max(1f, w / 520f)
            color = withAlpha(Color.WHITE, 46)
        }
        val path = Path()
        for (i in 0 until count) {
            val fromLeft = i % 2 == 0
            val anchorX = if (fromLeft) -w * 0.06f else w * 1.06f
            val anchorY = h * (0.14f + i * (0.76f / count))
            val dir = if (fromLeft) 1f else -1f
            val len = w * rng.nextFloat(0.42f, 0.72f)
            val wid = w * rng.nextFloat(0.16f, 0.25f)
            val angle = dir * rng.nextFloat(12f, 44f)

            canvas.save()
            canvas.translate(anchorX, anchorY)
            canvas.rotate(angle)
            path.reset()
            path.moveTo(0f, 0f)
            path.quadTo(dir * len * 0.48f, -wid, dir * len, 0f)
            path.quadTo(dir * len * 0.48f, wid, 0f, 0f)
            path.close()

            leafPaint.color = c[1 + (i % 4)]
            leafPaint.setShadowLayer(w * 0.03f, 0f, w * 0.015f, Color.argb(85, 0, 0, 0))
            canvas.drawPath(path, leafPaint)
            canvas.drawLine(0f, 0f, dir * len * 0.88f, 0f, veinPaint)
            canvas.restore()
        }
    }
}

/** 9. NIGHT BOKEH GLOW — soft overlapping translucent light orbs on rich midnight canvas */
object BokehGlowEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v2Colors(recipe)
        val rng = DeterministicRandom(recipe.seed * 59L + 21L)
        val w = width.toFloat()
        val h = height.toFloat()
        fillBgGradient(canvas, w, h, if (recipe.amoledBlack) Color.BLACK else c[0], c[1])

        val orbs = (12 + recipe.params.density / 2).coerceIn(12, 26)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until orbs) {
            val x = rng.nextFloat() * w
            val y = rng.nextFloat() * h
            val rad = w * rng.nextFloat(0.08f, 0.24f)
            val col = c[2 + (i % 3)]
            paint.shader = RadialGradient(
                x, y, max(4f, rad),
                intArrayOf(withAlpha(col, 155), withAlpha(col, 72), withAlpha(col, 0)),
                floatArrayOf(0f, 0.70f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawCircle(x, y, rad, paint)
        }
    }
}

/** 10. SPLIT HORIZON SUN — iconic synth-minimal striped sun reflecting cleanly over dark water */
object SplitHorizonEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v2Colors(recipe)
        val w = width.toFloat()
        val h = height.toFloat()
        val horizonY = h * 0.62f

        val sky = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, horizonY, c[0], c[2], Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w, horizonY, sky)

        val sunR = w * 0.29f
        val sunY = horizonY - h * 0.08f
        val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, sunY - sunR, 0f, horizonY, c[4], c[3], Shader.TileMode.CLAMP)
        }
        canvas.drawCircle(w / 2f, sunY, sunR, sunPaint)

        // Water base
        val waterColor = if (recipe.amoledBlack) Color.BLACK else c[0]
        val waterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = waterColor }
        canvas.drawRect(0f, horizonY, w, h, waterPaint)

        // Retro sliced stripes across lower sun
        for (s in 0 until 5) {
            val sy = horizonY - h * (0.11f - s * 0.023f)
            val sh = h * (0.006f + s * 0.0028f)
            canvas.drawRect(0f, sy, w, sy + sh, waterPaint)
        }

        // Clean horizon water reflections
        val refPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (s in 0 until 8) {
            val rw = w * (0.62f - s * 0.068f).coerceAtLeast(0.08f)
            val ry = horizonY + h * (0.025f + s * 0.042f)
            refPaint.color = withAlpha(lerpColor(c[3], c[4], 1f - s / 8f), (150 - s * 16).coerceAtLeast(25))
            canvas.drawRoundRect(
                RectF((w - rw) / 2f, ry, (w + rw) / 2f, ry + h * 0.007f),
                99f, 99f, refPaint
            )
        }
    }
}

/** 11. MANDALA SYMMETRY — crisp sacred geometric petal rings centered cleanly */
object MandalaEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v2Colors(recipe)
        val rng = DeterministicRandom(recipe.seed * 61L + 23L)
        val w = width.toFloat()
        val h = height.toFloat()
        fillBgGradient(canvas, w, h, c[0], c[1])

        val cx = w / 2f
        val cy = h * 0.54f
        val petals = (8 + rng.nextInt(4) * 2).coerceIn(8, 16)
        val rings = recipe.params.layers.coerceIn(3, 5)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = max(1.2f, w / 420f)
        }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        canvas.save()
        canvas.translate(cx, cy)
        for (ring in rings downTo 1) {
            val rad = w * (0.11f + ring * 0.088f)
            fill.color = withAlpha(c[if (ring % 2 == 0) 2 else 1], 108)
            stroke.color = withAlpha(c[if (ring % 2 == 0) 4 else 3], 210)
            for (i in 0 until petals) {
                canvas.save()
                canvas.rotate(i * (360f / petals) + ring * 12f)
                val rect = RectF(-rad * 0.22f, -rad, rad * 0.22f, -rad * 0.14f)
                canvas.drawOval(rect, fill)
                canvas.drawOval(rect, stroke)
                canvas.restore()
            }
        }
        canvas.drawCircle(0f, 0f, w * 0.055f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c[4] })
        canvas.restore()
    }
}

/** 12. AMOLED BEAM — pure #000000 OLED canvas with razor-sharp glowing orbital rings */
object AmoledBeamEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v2Colors(recipe)
        val rng = DeterministicRandom(recipe.seed * 67L + 29L)
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(Color.BLACK)

        val cx = w * rng.nextFloat(0.30f, 0.70f)
        val cy = h * rng.nextFloat(0.38f, 0.58f)
        val beam = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, w * 0.62f,
                intArrayOf(withAlpha(c[3], 210), withAlpha(c[2], 76), Color.TRANSPARENT),
                floatArrayOf(0f, 0.36f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w, h, beam)

        val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = max(2f, w / 280f)
        }
        for (i in 0 until 4) {
            val rr = w * (0.13f + i * 0.105f)
            val start = rng.nextFloat() * 360f
            val sweep = rng.nextFloat(120f, 250f)
            arcPaint.color = withAlpha(if (i % 2 == 0) c[4] else c[3], 220 - i * 32)
            canvas.drawArc(RectF(cx - rr, cy - rr, cx + rr, cy + rr), start, sweep, false, arcPaint)
        }
        canvas.drawCircle(cx, cy, w * 0.088f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK })
    }
}
