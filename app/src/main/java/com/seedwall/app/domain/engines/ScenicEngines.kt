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
import kotlin.math.sqrt

internal fun v3Colors(recipe: WallpaperRecipe): IntArray {
    val list = recipe.palette.map { parseColorSafe(it) }.toMutableList()
    while (list.size < 5) list.add(list.lastOrNull() ?: Color.GRAY)
    if (recipe.amoledBlack) {
        list[0] = Color.BLACK
        list[1] = lerpColor(Color.BLACK, list[1], 0.55f)
    }
    return list.toIntArray()
}

internal fun alphaCol(color: Int, alpha: Int): Int =
    Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

internal fun drawVerticalGradient(canvas: Canvas, w: Float, h: Float, top: Int, mid: Int, bottom: Int) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(top, mid, bottom),
            floatArrayOf(0f, 0.52f, 1f),
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, w, h, paint)
}

internal fun drawSunGlow(
    canvas: Canvas,
    cx: Float,
    cy: Float,
    radius: Float,
    coreColor: Int,
    glowColor: Int
) {
    val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            cx, cy, max(4f, radius * 3.1f),
            intArrayOf(alphaCol(glowColor, 170), alphaCol(glowColor, 65), alphaCol(glowColor, 0)),
            floatArrayOf(0f, 0.42f, 1f),
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawCircle(cx, cy, radius * 3.1f, halo)
    val core = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(cx, cy - radius, cx, cy + radius, coreColor, glowColor, Shader.TileMode.CLAMP)
    }
    canvas.drawCircle(cx, cy, radius, core)
}

internal fun drawPinpointStars(canvas: Canvas, w: Float, h: Float, maxYRatio: Float, count: Int, rng: DeterministicRandom) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val s = w / 1080f
    for (i in 0 until count) {
        val sx = rng.nextFloat() * w
        val sy = rng.nextFloat() * h * maxYRatio
        val r = s * rng.nextFloat(0.9f, 3.0f)
        val a = rng.nextInt(65, 240)
        paint.color = Color.argb(a, 255, 252, 245)
        canvas.drawCircle(sx, sy, r, paint)
        if (r > 2.2f * s && i % 5 == 0) {
            paint.color = Color.argb((a * 0.35f).toInt(), 255, 255, 255)
            paint.strokeWidth = max(1f, s * 0.9f)
            canvas.drawLine(sx - r * 3.2f, sy, sx + r * 3.2f, sy, paint)
            canvas.drawLine(sx, sy - r * 3.2f, sx, sy + r * 3.2f, paint)
        }
    }
}

internal fun drawStylizedPine(canvas: Canvas, cx: Float, baseY: Float, treeH: Float, halfW: Float, color: Int) {
    val path = Path()
    val tiers = 4
    path.moveTo(cx, baseY - treeH)
    for (t in 0 until tiers) {
        val frac = (t + 1f) / tiers
        val y = baseY - treeH * (1f - frac * 0.88f)
        val w = halfW * (0.34f + frac * 0.66f)
        path.lineTo(cx + w, y)
        if (t < tiers - 1) path.lineTo(cx + w * 0.44f, y - treeH * 0.04f)
    }
    path.lineTo(cx + halfW * 0.14f, baseY)
    path.lineTo(cx - halfW * 0.14f, baseY)
    for (t in tiers - 1 downTo 0) {
        val frac = (t + 1f) / tiers
        val y = baseY - treeH * (1f - frac * 0.88f)
        val w = halfW * (0.34f + frac * 0.66f)
        if (t < tiers - 1) path.lineTo(cx - w * 0.44f, y - treeH * 0.04f)
        path.lineTo(cx - w, y)
    }
    path.close()
    canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
}

/** 1. PINE MIST FOREST — layered misty evergreen ridges with atmospheric depth bands */
object PineForestEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val rng = DeterministicRandom(recipe.seed * 31L + 7L)
        val w = width.toFloat()
        val h = height.toFloat()
        drawVerticalGradient(canvas, w, h, c[0], lerpColor(c[1], c[3], 0.35f), c[4])

        val sunX = w * (0.5f + sin(Math.toRadians(p.angle.toDouble())).toFloat() * 0.28f)
        val sunY = h * (0.28f + p.panY * 0.15f)
        drawSunGlow(canvas, sunX, sunY, w * 0.11f * p.scale.coerceIn(0.6f, 1.8f), c[4], c[3])

        val layerCount = p.layers.coerceIn(2, 12)
        val treeDensity = p.density.coerceIn(4, 28)
        for (l in 0 until layerCount) {
            val t = l.toFloat() / max(1, layerCount - 1)
            val baseY = h * (0.38f + t * 0.56f)
            val ridgeCol = lerpColor(c[3], c[0], 0.18f + t * 0.82f)
            val mistCol = alphaCol(c[4], ((1f - t) * 70f + 16f).toInt())

            val path = Path().apply { moveTo(0f, h) }
            val steps = 18
            val amp = h * (0.025f + p.complexity * 0.045f) * (1f - t * 0.25f)
            val phase = rng.nextFloat() * 6.28f
            val freq = 1.4f + rng.nextFloat() * 1.4f + (p.scale - 1f) * 0.5f
            fun ridgeY(xFrac: Float): Float =
                baseY + sin(xFrac * PI * freq + phase).toFloat() * amp +
                    cos(xFrac * PI * freq * 2.1f + l).toFloat() * amp * 0.32f

            for (i in 0..steps) {
                val fx = i.toFloat() / steps
                path.lineTo(fx * w, ridgeY(fx))
            }
            path.lineTo(w, h)
            path.close()
            canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ridgeCol })

            val treesHere = (treeDensity * (0.65f + t * 0.55f)).toInt().coerceAtLeast(3)
            for (k in 0 until treesHere) {
                val fx = (k + rng.nextFloat() * 0.85f) / treesHere
                val tx = fx * w
                val ty = ridgeY(fx) + h * 0.015f
                val th = h * (0.045f + t * 0.075f) * (0.7f + rng.nextFloat() * 0.65f) * p.scale.coerceIn(0.65f, 1.5f)
                drawStylizedPine(canvas, tx, ty, th, th * 0.34f, ridgeCol)
            }

            if (l < layerCount - 1) {
                val fog = Paint().apply {
                    shader = LinearGradient(
                        0f, baseY - h * 0.06f, 0f, baseY + h * 0.10f,
                        intArrayOf(Color.TRANSPARENT, mistCol, Color.TRANSPARENT),
                        floatArrayOf(0f, 0.5f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(0f, baseY - h * 0.06f, w, baseY + h * 0.10f, fog)
            }
        }
    }
}

/** 2. ALPINE SNOW VALLEY — crisp faceted sunlit & shadowed snow peaks with valley haze */
object AlpineValleyEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val rng = DeterministicRandom(recipe.seed * 41L + 3L)
        val w = width.toFloat()
        val h = height.toFloat()
        drawVerticalGradient(canvas, w, h, c[0], lerpColor(c[1], c[2], 0.6f), c[4])
        drawPinpointStars(canvas, w, h, 0.36f, (p.density * 2).coerceIn(10, 60), rng)

        val lightLeft = p.angle <= 0f
        val layers = p.layers.coerceIn(2, 12)
        for (l in 0 until layers) {
            val t = l.toFloat() / max(1, layers - 1)
            val baseY = h * (0.42f + t * 0.48f)
            val peakCount = (2 + (p.density / 7) + (l % 2)).coerceIn(2, 7)
            val darkSide = lerpColor(c[2], c[0], 0.25f + t * 0.72f)
            val litSide = lerpColor(c[4], c[2], t * 0.38f)

            for (k in 0 until peakCount) {
                val px = w * ((k + 0.5f + (rng.nextFloat() - 0.5f) * 0.42f) / peakCount)
                val ph = h * (0.14f + rng.nextFloat() * (0.12f + p.complexity * 0.16f)) * p.scale.coerceIn(0.6f, 1.6f) * (1f - t * 0.25f)
                val pw = w * (0.28f + rng.nextFloat() * 0.26f)
                val ridgeOffset = (rng.nextFloat() - 0.5f) * pw * 0.22f + sin(Math.toRadians(p.angle.toDouble())).toFloat() * pw * 0.18f

                val leftPath = Path().apply {
                    moveTo(px, baseY - ph)
                    lineTo(px - pw, baseY + h * 0.16f)
                    lineTo(px + ridgeOffset, baseY + h * 0.16f)
                    close()
                }
                val rightPath = Path().apply {
                    moveTo(px, baseY - ph)
                    lineTo(px + ridgeOffset, baseY + h * 0.16f)
                    lineTo(px + pw, baseY + h * 0.16f)
                    close()
                }
                canvas.drawPath(leftPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (lightLeft) litSide else darkSide })
                canvas.drawPath(rightPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = if (lightLeft) darkSide else litSide })
            }
            // Valley mist wash between ranges
            val haze = Paint().apply {
                shader = LinearGradient(
                    0f, baseY - h * 0.02f, 0f, baseY + h * 0.13f,
                    intArrayOf(Color.TRANSPARENT, alphaCol(c[4], (55 * (1f - t * 0.5f)).toInt())),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(0f, baseY - h * 0.02f, w, baseY + h * 0.13f, haze)
        }
    }
}

/** 3. DESERT SAND DUNES — sweeping golden S-curves with sharp shadow crests and warm sun */
object DesertDunesEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val rng = DeterministicRandom(recipe.seed * 53L + 13L)
        val w = width.toFloat()
        val h = height.toFloat()
        drawVerticalGradient(canvas, w, h, c[0], lerpColor(c[2], c[3], 0.5f), c[4])

        val sunX = w * (0.5f + sin(Math.toRadians(p.angle.toDouble())).toFloat() * 0.34f)
        val sunY = h * 0.27f
        drawSunGlow(canvas, sunX, sunY, w * 0.13f * p.scale.coerceIn(0.6f, 1.8f), c[4], c[3])

        val count = p.layers.coerceIn(2, 12)
        val curveFreq = 0.8f + p.density / 22f
        for (i in 0 until count) {
            val t = i.toFloat() / max(1, count - 1)
            val y0 = h * (0.40f + t * 0.50f)
            val amp = h * (0.04f + p.complexity * 0.07f) * p.scale.coerceIn(0.6f, 1.7f)
            val ph = rng.nextFloat() * 6.28f
            val litCol = lerpColor(c[4], c[2], 0.12f + t * 0.45f)
            val shadowCol = lerpColor(c[1], c[0], t * 0.72f)
            val crest = Path().apply {
                moveTo(0f, h)
                val steps = 32
                for (s in 0..steps) {
                    val fx = s.toFloat() / steps
                    val y = y0 + sin(fx * PI * curveFreq + ph).toFloat() * amp +
                        sin(fx * PI * curveFreq * 2f + i).toFloat() * amp * 0.22f
                    lineTo(fx * w, y)
                }
                lineTo(w, h)
                close()
            }
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, y0 - amp, w * (0.5f + sin(Math.toRadians(p.angle.toDouble())).toFloat() * 0.4f), y0 + h * 0.18f,
                    litCol, shadowCol, Shader.TileMode.CLAMP
                )
            }
            canvas.drawPath(crest, paint)
            // Crisp sunlit ridge edge highlight
            val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = max(1.4f, w / 520f)
                color = alphaCol(c[4], (120 + t * 70).toInt())
            }
            val topLine = Path()
            for (s in 0..32) {
                val fx = s.toFloat() / 32f
                val y = y0 + sin(fx * PI * curveFreq + ph).toFloat() * amp +
                    sin(fx * PI * curveFreq * 2f + i).toFloat() * amp * 0.22f
                if (s == 0) topLine.moveTo(fx * w, y) else topLine.lineTo(fx * w, y)
            }
            canvas.drawPath(topLine, rim)
        }
    }
}

/** 4. OCEAN LIGHTHOUSE — rocky cliff, striped tower, sweeping volumetric beam & water sparkles */
object LighthouseEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val rng = DeterministicRandom(recipe.seed * 61L + 19L)
        val w = width.toFloat()
        val h = height.toFloat()
        val horizonY = h * (0.64f + p.panY * 0.08f)
        drawVerticalGradient(canvas, w, horizonY, c[0], c[1], lerpColor(c[2], c[3], 0.55f))
        drawPinpointStars(canvas, w, horizonY, 0.72f, (p.density * 3).coerceIn(12, 85), rng)

        // Ocean
        val sea = Paint().apply {
            shader = LinearGradient(0f, horizonY, 0f, h, lerpColor(c[1], c[2], 0.4f), c[0], Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, horizonY, w, h, sea)

        // Layered shimmer ripples on sea
        val rippleRows = (p.layers * 3).coerceIn(6, 36)
        val rp = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until rippleRows) {
            val t = i.toFloat() / rippleRows
            val y = horizonY + (h - horizonY) * (0.04f + t * 0.88f)
            val rw = w * (0.12f + t * 0.34f) * (0.6f + rng.nextFloat() * 0.6f)
            val rx = w * (0.5f + (rng.nextFloat() - 0.5f) * 0.6f)
            rp.color = alphaCol(c[4], (30 + (1f - t) * 75).toInt())
            canvas.drawRoundRect(RectF(rx - rw * 0.5f, y, rx + rw * 0.5f, y + max(2f, h * 0.004f)), 4f, 4f, rp)
        }

        // Volumetric sweeping lighthouse beam
        val towerX = w * 0.62f
        val towerBaseY = horizonY + h * 0.03f
        val towerH = h * (0.16f + p.scale.coerceIn(0.6f, 1.8f) * 0.05f)
        val lampY = towerBaseY - towerH + towerH * 0.08f
        val beamRad = Math.toRadians((p.angle - 12f).toDouble())
        val beamLen = w * (1.0f + p.complexity * 0.5f)
        val spread = 0.14f + p.complexity * 0.10f
        val beamPath = Path().apply {
            moveTo(towerX, lampY)
            lineTo(towerX - cos(beamRad - spread).toFloat() * beamLen, lampY + sin(beamRad - spread).toFloat() * beamLen)
            lineTo(towerX - cos(beamRad + spread).toFloat() * beamLen, lampY + sin(beamRad + spread).toFloat() * beamLen)
            close()
        }
        val beamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                towerX, lampY, beamLen * 0.9f,
                intArrayOf(alphaCol(c[4], 185), alphaCol(c[3], 85), Color.TRANSPARENT),
                floatArrayOf(0f, 0.35f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(beamPath, beamPaint)

        // Headland cliff
        val cliff = Path().apply {
            moveTo(w * 0.30f, h)
            lineTo(w * 0.44f, horizonY + h * 0.08f)
            lineTo(w * 0.54f, towerBaseY + h * 0.01f)
            lineTo(w * 0.72f, towerBaseY)
            lineTo(w, horizonY + h * 0.05f)
            lineTo(w, h)
            close()
        }
        canvas.drawPath(cliff, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c[0] })

        // Striped lighthouse tower
        val botW = w * 0.052f
        val topW = w * 0.031f
        val towerPath = Path().apply {
            moveTo(towerX - botW, towerBaseY)
            lineTo(towerX - topW, lampY)
            lineTo(towerX + topW, lampY)
            lineTo(towerX + botW, towerBaseY)
            close()
        }
        canvas.drawPath(towerPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c[4] })
        val stripePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lerpColor(c[2], c[0], 0.35f) }
        for (s in listOf(0.28f, 0.62f)) {
            val sy1 = towerBaseY - towerH * s
            val sy2 = sy1 - towerH * 0.14f
            val w1 = botW + (topW - botW) * s
            val w2 = botW + (topW - botW) * (s + 0.14f)
            val sp = Path().apply {
                moveTo(towerX - w1, sy1); lineTo(towerX - w2, sy2)
                lineTo(towerX + w2, sy2); lineTo(towerX + w1, sy1); close()
            }
            canvas.drawPath(sp, stripePaint)
        }
        // Lantern room & glow
        canvas.drawCircle(towerX, lampY, topW * 1.15f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c[4] })
        drawSunGlow(canvas, towerX, lampY, topW * 0.65f, Color.WHITE, c[3])
    }
}

/** 5. WATERFALL CLIFF — framing canyon walls with luminous cascading ribbons and mist basin */
object WaterfallEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val rng = DeterministicRandom(recipe.seed * 67L + 29L)
        val w = width.toFloat()
        val h = height.toFloat()
        drawVerticalGradient(canvas, w, h, c[0], lerpColor(c[1], c[2], 0.5f), c[3])

        val fallsTop = h * 0.24f
        val poolY = h * 0.78f
        val gapW = w * (0.28f / p.scale.coerceIn(0.65f, 1.8f))
        val center = w * (0.5f + sin(Math.toRadians(p.angle.toDouble())).toFloat() * 0.14f)

        // Distant cliff wall
        val bgCliff = Path().apply {
            moveTo(0f, fallsTop)
            lineTo(w, fallsTop)
            lineTo(w, poolY)
            lineTo(0f, poolY)
            close()
        }
        canvas.drawPath(bgCliff, Paint().apply {
            shader = LinearGradient(0f, fallsTop, 0f, poolY, c[1], lerpColor(c[0], c[1], 0.6f), Shader.TileMode.CLAMP)
        })

        // Water ribbons
        val strands = p.density.coerceIn(4, 28)
        for (i in 0 until strands) {
            val fx = (i + 0.5f) / strands - 0.5f
            val sx = center + fx * gapW * 1.15f
            val sw = max(2f, (gapW / strands) * rng.nextFloat(0.42f, 0.96f))
            val alpha = rng.nextInt(90, 225)
            val streamPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    sx, fallsTop, sx, poolY,
                    intArrayOf(alphaCol(c[4], alpha), alphaCol(c[3], (alpha * 0.8f).toInt()), alphaCol(c[4], alpha)),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(sx - sw * 0.5f, fallsTop - h * 0.02f, sx + sw * 0.5f, poolY + h * 0.02f, streamPaint)
        }

        // Layered framing cliffs left & right
        val cliffLayers = (p.layers / 2).coerceIn(2, 6)
        for (l in 0 until cliffLayers) {
            val t = l.toFloat() / max(1, cliffLayers - 1)
            val col = lerpColor(c[2], c[0], 0.3f + t * 0.7f)
            val inset = gapW * (0.62f + (1f - t) * 0.25f)
            val leftWall = Path().apply {
                moveTo(0f, fallsTop - h * (0.12f - t * 0.05f))
                lineTo(center - inset + rng.nextFloat(-18f, 18f), fallsTop + h * 0.04f)
                lineTo(center - inset * 0.88f, h)
                lineTo(0f, h)
                close()
            }
            val rightWall = Path().apply {
                moveTo(w, fallsTop - h * (0.10f - t * 0.04f))
                lineTo(center + inset + rng.nextFloat(-18f, 18f), fallsTop + h * 0.06f)
                lineTo(center + inset * 0.9f, h)
                lineTo(w, h)
                close()
            }
            canvas.drawPath(leftWall, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col })
            canvas.drawPath(rightWall, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col })
        }

        // Glowing mist cloud & basin pool
        drawSunGlow(canvas, center, poolY, w * 0.14f * (0.7f + p.complexity * 0.5f), alphaCol(c[4], 210), alphaCol(c[3], 110))
        val pool = Paint().apply {
            shader = LinearGradient(0f, poolY, 0f, h, lerpColor(c[2], c[3], 0.55f), c[0], Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, poolY, w, h, pool)
    }
}

/** 6. CHERRY BLOSSOM (SAKURA) — sweeping dark ink branches with layered blossom clusters & petals */
object SakuraEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val rng = DeterministicRandom(recipe.seed * 73L + 11L)
        val w = width.toFloat()
        val h = height.toFloat()
        drawVerticalGradient(canvas, w, h, lerpColor(c[0], c[1], 0.35f), lerpColor(c[1], c[3], 0.4f), c[4])

        drawSunGlow(canvas, w * 0.5f, h * 0.52f, w * 0.22f * p.scale.coerceIn(0.6f, 1.5f), c[4], c[3])

        val branches = p.layers.coerceIn(2, 12)
        val branchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = c[0]
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        val anchors = mutableListOf<Pair<Float, Float>>()
        for (b in 0 until branches) {
            val fromLeft = b % 2 == 0
            val sx = if (fromLeft) -w * 0.05f else w * 1.05f
            val sy = h * (0.08f + b * (0.58f / max(1, branches)))
            val angleOff = sin(Math.toRadians(p.angle.toDouble())).toFloat() * h * 0.14f
            val ex = if (fromLeft) w * rng.nextFloat(0.45f, 0.88f) else w * rng.nextFloat(0.12f, 0.55f)
            val ey = sy + (rng.nextFloat() - 0.32f) * h * 0.18f + angleOff
            val cx = (sx + ex) * 0.5f
            val cy = (sy + ey) * 0.5f - h * 0.06f
            val bp = Path().apply { moveTo(sx, sy); quadTo(cx, cy, ex, ey) }
            branchPaint.strokeWidth = max(3f, (w / 1080f) * (20f - b * 1.2f).coerceAtLeast(5f))
            canvas.drawPath(bp, branchPaint)
            for (k in 1..4) {
                val t = k / 4.5f
                val bx = (1 - t) * (1 - t) * sx + 2 * (1 - t) * t * cx + t * t * ex
                val by = (1 - t) * (1 - t) * sy + 2 * (1 - t) * t * cy + t * t * ey
                anchors += bx to by
            }
        }

        // Layered blossom tufts
        val petalPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val blossomsPerAnchor = (p.density / 2).coerceIn(3, 14)
        anchors.forEach { (ax, ay) ->
            for (k in 0 until blossomsPerAnchor) {
                val ox = (rng.nextFloat() - 0.5f) * w * 0.15f * p.scale.coerceIn(0.6f, 1.5f)
                val oy = (rng.nextFloat() - 0.5f) * w * 0.11f
                val r = w * rng.nextFloat(0.014f, 0.044f) * (0.7f + p.complexity * 0.55f)
                petalPaint.color = alphaCol(if (k % 3 == 0) c[4] else c[3], rng.nextInt(155, 240))
                canvas.drawCircle(ax + ox, ay + oy, r, petalPaint)
            }
        }

        // Floating drifting petals across lower viewport
        val drift = (p.density * 2).coerceIn(10, 56)
        for (i in 0 until drift) {
            val px = rng.nextFloat() * w
            val py = rng.nextFloat() * h
            val rw = w * rng.nextFloat(0.010f, 0.024f)
            canvas.save()
            canvas.translate(px, py)
            canvas.rotate(rng.nextFloat() * 180f + p.angle)
            petalPaint.color = alphaCol(if (i % 2 == 0) c[4] else c[2], rng.nextInt(120, 225))
            canvas.drawOval(RectF(-rw, -rw * 0.45f, rw, rw * 0.45f), petalPaint)
            canvas.restore()
        }
    }
}

/** 7. BAMBOO RAIN FOREST — segmented misty bamboo stalks with diagonal sun shafts */
object BambooEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val rng = DeterministicRandom(recipe.seed * 79L + 5L)
        val w = width.toFloat()
        val h = height.toFloat()
        drawVerticalGradient(canvas, w, h, c[4], lerpColor(c[3], c[2], 0.5f), c[0])

        val layers = p.layers.coerceIn(2, 12)
        val totalDensity = p.density.coerceIn(4, 28)
        for (l in 0 until layers) {
            val t = l.toFloat() / max(1, layers - 1)
            val col = lerpColor(c[3], c[0], 0.16f + t * 0.84f)
            val stalkCount = max(2, (totalDensity * (0.28f + t * 0.24f)).toInt())
            val stalkW = w * (0.014f + t * 0.028f) * p.scale.coerceIn(0.6f, 1.5f)
            for (k in 0 until stalkCount) {
                val baseX = rng.nextFloat() * w
                val tilt = (rng.nextFloat() - 0.5f) * 6f + p.angle * 0.28f
                canvas.save()
                canvas.rotate(tilt, baseX, h)
                val body = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        baseX - stalkW * 0.5f, 0f, baseX + stalkW * 0.5f, 0f,
                        lerpColor(col, c[4], 0.22f), col, Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(baseX - stalkW * 0.5f, -h * 0.1f, baseX + stalkW * 0.5f, h * 1.1f, body)
                // Bamboo nodes
                val segH = h * (0.11f + rng.nextFloat() * 0.06f)
                val nodePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lerpColor(col, c[4], 0.35f) }
                var ny = rng.nextFloat() * segH
                while (ny < h * 1.05f) {
                    canvas.drawRoundRect(
                        RectF(baseX - stalkW * 0.68f, ny - 3f, baseX + stalkW * 0.68f, ny + 3f),
                        3f, 3f, nodePaint
                    )
                    if (rng.nextFloat() < 0.38f + p.complexity * 0.35f) {
                        val side = if (rng.nextBoolean()) 1f else -1f
                        val leafLen = stalkW * rng.nextFloat(2.5f, 4.8f)
                        val lp = Path().apply {
                            moveTo(baseX, ny)
                            quadTo(baseX + side * leafLen * 0.6f, ny - leafLen * 0.35f, baseX + side * leafLen, ny + leafLen * 0.18f)
                            quadTo(baseX + side * leafLen * 0.45f, ny + leafLen * 0.05f, baseX, ny)
                            close()
                        }
                        canvas.drawPath(lp, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = alphaCol(col, 210) })
                    }
                    ny += segH
                }
                canvas.restore()
            }
            if (l < layers - 1) {
                canvas.drawColor(alphaCol(c[4], (26 * (1f - t * 0.5f)).toInt()))
            }
        }
    }
}

/** 8. CANYON SLOT — terraced sandstone walls narrowing toward a luminous sky corridor */
object CanyonEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val rng = DeterministicRandom(recipe.seed * 83L + 3L)
        val w = width.toFloat()
        val h = height.toFloat()
        drawVerticalGradient(canvas, w, h, c[4], c[3], c[2])

        val layers = p.layers.coerceIn(2, 12)
        val sway = sin(Math.toRadians(p.angle.toDouble())).toFloat() * w * 0.18f
        for (l in 0 until layers) {
            val t = l.toFloat() / max(1, layers - 1)
            val col = lerpColor(c[3], c[0], 0.14f + t * 0.86f)
            val gap = w * (0.58f - t * 0.38f) / p.scale.coerceIn(0.65f, 1.6f)
            val steps = (6 + (p.density / 3)).coerceIn(6, 18)

            val left = Path().apply { moveTo(0f, 0f) }
            val right = Path().apply { moveTo(w, 0f) }
            for (s in 0..steps) {
                val fy = s.toFloat() / steps
                val curve = sin(fy * PI * (1.2f + p.complexity) + l * 0.6f).toFloat() * w * 0.08f
                val cx = w * 0.5f + sway * (0.4f + t * 0.6f) + curve
                left.lineTo(cx - gap * (0.5f + (1f - fy) * 0.35f) + rng.nextFloat(-12f, 12f), fy * h)
                right.lineTo(cx + gap * (0.5f + (1f - fy) * 0.35f) + rng.nextFloat(-12f, 12f), fy * h)
            }
            left.lineTo(0f, h); left.close()
            right.lineTo(w, h); right.close()
            val wp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col }
            canvas.drawPath(left, wp)
            canvas.drawPath(right, wp)
        }
    }
}

/** 9. ISLAND SUNSET — giant sunset orb, silhouette island, curved palms & shimmering sea */
object IslandSunEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val rng = DeterministicRandom(recipe.seed * 89L + 17L)
        val w = width.toFloat()
        val h = height.toFloat()
        val waterY = h * (0.62f + p.panY * 0.06f)
        drawVerticalGradient(canvas, w, waterY, c[0], lerpColor(c[2], c[3], 0.65f), c[4])

        val sunX = w * (0.5f + sin(Math.toRadians(p.angle.toDouble())).toFloat() * 0.25f)
        val sunR = w * 0.22f * p.scale.coerceIn(0.65f, 1.45f)
        drawSunGlow(canvas, sunX, waterY - sunR * 0.2f, sunR, c[4], c[3])

        // Water base
        canvas.drawRect(0f, waterY, w, h, Paint().apply {
            shader = LinearGradient(0f, waterY, 0f, h, lerpColor(c[2], c[3], 0.45f), c[0], Shader.TileMode.CLAMP)
        })
        // Sun reflection bars
        val bars = (p.density + 4).coerceIn(8, 32)
        val bp = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until bars) {
            val t = i.toFloat() / bars
            val y = waterY + (h - waterY) * t * 0.85f
            val bw = sunR * 1.9f * (1f - t * 0.62f) * (0.72f + rng.nextFloat() * 0.5f)
            val bh = max(2.5f, (h - waterY) / (bars * 2.1f))
            bp.color = alphaCol(c[4], (210 * (1f - t * 0.6f)).toInt())
            canvas.drawRoundRect(RectF(sunX - bw * 0.5f, y, sunX + bw * 0.5f, y + bh), bh, bh, bp)
        }

        // Island silhouette mound
        val isl = Path().apply {
            moveTo(-w * 0.05f, waterY + h * 0.04f)
            quadTo(w * 0.22f, waterY - h * 0.06f, w * 0.42f, waterY + h * 0.04f)
            lineTo(w * 0.42f, waterY + h * 0.08f)
            lineTo(-w * 0.05f, waterY + h * 0.08f)
            close()
        }
        canvas.drawPath(isl, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c[0] })

        // Stylized palm trees
        val palms = (p.layers / 2).coerceIn(1, 5)
        for (k in 0 until palms) {
            val px = w * (0.12f + k * 0.08f)
            val py = waterY - h * 0.01f
            val th = h * rng.nextFloat(0.16f, 0.27f) * p.scale.coerceIn(0.7f, 1.35f)
            val topX = px + w * (0.04f + k * 0.02f)
            val topY = py - th
            val trunk = Path().apply {
                moveTo(px - w * 0.012f, py)
                quadTo(px + w * 0.01f, py - th * 0.55f, topX - 3f, topY)
                lineTo(topX + 4f, topY)
                quadTo(px + w * 0.026f, py - th * 0.55f, px + w * 0.012f, py)
                close()
            }
            val dark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c[0] }
            canvas.drawPath(trunk, dark)
            val fronds = 5 + (p.complexity * 3).toInt()
            for (f in 0 until fronds) {
                val a = (-2.6f + f * (5.2f / max(1, fronds - 1))) * 0.62f
                val fl = w * (0.11f + rng.nextFloat() * 0.05f)
                val fx = topX + cos(a).toFloat() * fl
                val fy = topY + sin(a).toFloat() * fl * 0.55f + fl * 0.25f
                val fp = Path().apply {
                    moveTo(topX, topY)
                    quadTo((topX + fx) * 0.5f, min(topY, fy) - fl * 0.22f, fx, fy)
                    quadTo((topX + fx) * 0.5f, min(topY, fy) - fl * 0.04f, topX, topY)
                    close()
                }
                canvas.drawPath(fp, dark)
            }
        }
    }
}

/** 10. VOLCANIC GLOW — twilight volcanic cone, rising caldera plume, glowing magma cracks & embers */
object VolcanoEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val rng = DeterministicRandom(recipe.seed * 97L + 7L)
        val w = width.toFloat()
        val h = height.toFloat()
        drawVerticalGradient(canvas, w, h, c[0], lerpColor(c[1], c[2], 0.45f), c[3])
        drawPinpointStars(canvas, w, h, 0.45f, (p.density * 2).coerceIn(10, 65), rng)

        val cx = w * (0.5f + sin(Math.toRadians(p.angle.toDouble())).toFloat() * 0.14f)
        val topY = h * (0.50f - p.scale.coerceIn(0.6f, 1.6f) * 0.06f)

        // Glowing smoke plume layers
        val plumeLayers = p.layers.coerceIn(2, 12)
        for (i in 0 until plumeLayers) {
            val t = i.toFloat() / max(1, plumeLayers - 1)
            val py = topY - t * h * 0.38f
            val px = cx + sin(t * PI * 2.2f).toFloat() * w * 0.08f
            val r = w * (0.08f + t * 0.24f)
            val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    px, py, max(4f, r),
                    intArrayOf(alphaCol(lerpColor(c[3], c[1], t), (140 * (1f - t * 0.55f)).toInt()), Color.TRANSPARENT),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawCircle(px, py, r, glow)
        }

        // Caldera glow
        drawSunGlow(canvas, cx, topY, w * 0.09f, c[4], c[3])

        // Volcanic cone
        val cone = Path().apply {
            moveTo(-w * 0.05f, h)
            quadTo(cx - w * 0.20f, topY + h * 0.28f, cx - w * 0.06f, topY)
            lineTo(cx + w * 0.06f, topY)
            quadTo(cx + w * 0.20f, topY + h * 0.28f, w * 1.05f, h)
            close()
        }
        canvas.drawPath(cone, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c[0] })

        // Magma fissures
        val cracks = (2 + (p.complexity * 5).toInt()).coerceIn(2, 7)
        val mp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            color = alphaCol(c[3], 220)
            strokeWidth = max(2f, w / 280f)
        }
        for (k in 0 until cracks) {
            val sx = cx + (rng.nextFloat() - 0.5f) * w * 0.09f
            val path = Path().apply { moveTo(sx, topY + 2f) }
            var cy = topY
            var xx = sx
            val segs = 6
            for (s in 1..segs) {
                cy += (h - topY) * 0.13f
                xx += (xx - cx) * 0.45f + (rng.nextFloat() - 0.5f) * w * 0.05f
                path.lineTo(xx, cy)
            }
            canvas.drawPath(path, mp)
        }

        // Rising embers
        val embers = (p.density * 2).coerceIn(10, 60)
        val ep = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until embers) {
            val ex = cx + (rng.nextFloat() - 0.5f) * w * 0.65f
            val ey = rng.nextFloat() * topY * 1.08f
            ep.color = alphaCol(if (i % 2 == 0) c[4] else c[3], rng.nextInt(120, 255))
            canvas.drawCircle(ex, ey, (w / 1080f) * rng.nextFloat(1.6f, 4.8f), ep)
        }
    }
}

/** 11. MIST BRIDGE — tranquil stone arch bridge spanning a foggy chasm with warm lanterns */
object MistBridgeEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val rng = DeterministicRandom(recipe.seed * 101L + 13L)
        val w = width.toFloat()
        val h = height.toFloat()
        drawVerticalGradient(canvas, w, h, c[0], lerpColor(c[1], c[3], 0.42f), c[4])
        drawSunGlow(canvas, w * 0.5f, h * 0.30f, w * 0.16f * p.scale.coerceIn(0.6f, 1.5f), c[4], c[3])

        val layers = p.layers.coerceIn(2, 12)
        for (l in 0 until min(layers, 5)) {
            val t = l / 4f
            val by = h * (0.44f + t * 0.24f)
            val hill = Path().apply {
                moveTo(0f, h)
                for (i in 0..16) {
                    val fx = i / 16f
                    val y = by + sin(fx * PI * (1.5f + p.complexity) + l * 1.7f).toFloat() * h * 0.055f
                    lineTo(fx * w, y)
                }
                lineTo(w, h); close()
            }
            canvas.drawPath(hill, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lerpColor(c[3], c[1], 0.25f + t * 0.72f) })
        }

        // Stone arch bridge
        val deckY = h * (0.64f + p.panY * 0.08f)
        val archCount = (p.density / 8).coerceIn(1, 4)
        val bridgeCol = c[0]
        val deckPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bridgeCol }
        val spanW = w / archCount
        for (a in 0 until archCount) {
            val sx = a * spanW
            val mx = sx + spanW * 0.5f
            val archH = h * 0.18f * p.scale.coerceIn(0.65f, 1.35f)
            val arch = Path().apply {
                moveTo(sx, deckY)
                lineTo(sx + spanW, deckY)
                lineTo(sx + spanW, deckY + archH)
                lineTo(sx + spanW * 0.86f, deckY + archH)
                quadTo(mx, deckY + h * 0.015f, sx + spanW * 0.14f, deckY + archH)
                lineTo(sx, deckY + archH)
                close()
            }
            canvas.drawPath(arch, deckPaint)
            // Lantern glow at arch midpoint
            drawSunGlow(canvas, mx, deckY - h * 0.018f, w * 0.016f, Color.WHITE, c[3])
        }
        canvas.drawRect(0f, deckY - h * 0.012f, w, deckY + h * 0.008f, deckPaint)

        // Valley mist obscuring piers
        val fog = Paint().apply {
            shader = LinearGradient(
                0f, deckY + h * 0.08f, 0f, h,
                intArrayOf(Color.TRANSPARENT, alphaCol(c[4], 150), alphaCol(c[0], 210)),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, deckY + h * 0.08f, w, h, fog)
    }
}

/** 12. AUTUMN HILLS — rolling layered hills dotted with rounded stylized tree canopies */
object AutumnHillsEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val rng = DeterministicRandom(recipe.seed * 107L + 19L)
        val w = width.toFloat()
        val h = height.toFloat()
        drawVerticalGradient(canvas, w, h, c[4], lerpColor(c[3], c[4], 0.5f), c[2])

        drawSunGlow(
            canvas,
            w * (0.5f + sin(Math.toRadians(p.angle.toDouble())).toFloat() * 0.3f),
            h * 0.25f,
            w * 0.11f * p.scale.coerceIn(0.6f, 1.5f),
            Color.WHITE, c[4]
        )

        val layers = p.layers.coerceIn(2, 12)
        val treesPerLayer = (p.density / 3).coerceIn(2, 10)
        for (l in 0 until layers) {
            val t = l.toFloat() / max(1, layers - 1)
            val y0 = h * (0.36f + t * 0.54f)
            val amp = h * (0.04f + p.complexity * 0.045f)
            val ph = rng.nextFloat() * 6.28f
            val hillCol = lerpColor(c[3], c[0], t * 0.85f)
            fun hy(fx: Float): Float = y0 + sin(fx * PI * (1.1f + (l % 2) * 0.6f) + ph).toFloat() * amp

            val path = Path().apply { moveTo(0f, h) }
            for (s in 0..24) {
                val fx = s / 24f
                path.lineTo(fx * w, hy(fx))
            }
            path.lineTo(w, h); path.close()
            canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = hillCol })

            // Rounded stylized trees
            val trunkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lerpColor(c[0], Color.BLACK, 0.3f) }
            for (k in 0 until treesPerLayer) {
                val fx = (k + rng.nextFloat(0.15f, 0.85f)) / treesPerLayer
                val tx = fx * w
                val ty = hy(fx) + h * 0.008f
                val tr = w * (0.022f + t * 0.032f) * p.scale.coerceIn(0.65f, 1.45f) * rng.nextFloat(0.75f, 1.25f)
                canvas.drawRect(tx - tr * 0.12f, ty - tr * 0.8f, tx + tr * 0.12f, ty + tr * 0.2f, trunkPaint)
                val canopyCol = lerpColor(c[2 + (k % 3)], c[0], t * 0.4f)
                canvas.drawCircle(tx, ty - tr * 1.15f, tr, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = canopyCol })
                canvas.drawCircle(tx - tr * 0.25f, ty - tr * 1.38f, tr * 0.48f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = alphaCol(c[4], 65) })
            }
        }
    }
}
