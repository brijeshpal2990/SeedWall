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

/** 13. SATURN RINGS — shaded gas giant sphere with angled translucent front/back ring bands */
object SaturnEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val rng = DeterministicRandom(recipe.seed * 113L + 11L)
        val w = width.toFloat()
        val h = height.toFloat()
        drawVerticalGradient(canvas, w, h, c[0], lerpColor(c[0], c[1], 0.8f), Color.BLACK)
        drawPinpointStars(canvas, w, h, 1f, (p.density * 4).coerceIn(24, 120), rng)

        val cx = w * (0.5f + p.panX * 0.25f)
        val cy = h * (0.48f + p.panY * 0.2f)
        val r = w * 0.22f * p.scale.coerceIn(0.6f, 1.6f)
        val tilt = -22f + p.angle * 0.85f
        val ringCount = p.layers.coerceIn(2, 12)

        canvas.save()
        canvas.rotate(tilt, cx, cy)
        // Back half of rings
        val rp = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        for (i in 0 until ringCount) {
            val t = i.toFloat() / max(1, ringCount - 1)
            val rx = r * (1.42f + t * 1.15f)
            val ry = rx * (0.20f + p.complexity * 0.14f)
            rp.color = alphaCol(lerpColor(c[2], c[4], t), rng.nextInt(95, 220))
            rp.strokeWidth = max(2f, r * (0.14f / ringCount.coerceAtLeast(3)))
            canvas.drawArc(RectF(cx - rx, cy - ry, cx + rx, cy + ry), 180f, 180f, false, rp)
        }
        canvas.restore()

        // Gas giant sphere with atmospheric bands
        val planet = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx - r * 0.35f, cy - r * 0.35f, r * 1.45f,
                intArrayOf(c[4], c[3], c[2], c[0]),
                floatArrayOf(0f, 0.35f, 0.72f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, r, planet)

        canvas.save()
        canvas.rotate(tilt, cx, cy)
        // Front half of rings
        for (i in 0 until ringCount) {
            val t = i.toFloat() / max(1, ringCount - 1)
            val rx = r * (1.42f + t * 1.15f)
            val ry = rx * (0.20f + p.complexity * 0.14f)
            rp.color = alphaCol(lerpColor(c[2], c[4], t), rng.nextInt(135, 240))
            rp.strokeWidth = max(2f, r * (0.14f / ringCount.coerceAtLeast(3)))
            canvas.drawArc(RectF(cx - rx, cy - ry, cx + rx, cy + ry), 0f, 180f, false, rp)
        }
        canvas.restore()
    }
}

/** 14. SPIRAL GALAXY — multi-arm logarithmic star spiral with luminous core */
object GalaxyEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val rng = DeterministicRandom(recipe.seed * 127L + 17L)
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(if (recipe.amoledBlack) Color.BLACK else c[0])
        drawPinpointStars(canvas, w, h, 1f, (p.density * 3).coerceIn(20, 90), rng)

        val cx = w * 0.5f
        val cy = h * 0.48f
        val maxR = w * 0.62f * p.scale.coerceIn(0.6f, 1.5f)
        val arms = p.layers.coerceIn(2, 10)
        val twist = 2.4f + p.complexity * 4.2f
        val rotRad = Math.toRadians(p.angle.toDouble()).toFloat()

        // Luminous galactic core
        drawSunGlow(canvas, cx, cy, w * 0.14f, c[4], c[3])

        val pt = Paint(Paint.ANTI_ALIAS_FLAG)
        val dotsPerArm = (p.density * 8).coerceIn(32, 220)
        for (a in 0 until arms) {
            val baseA = (a * 2.0 * PI / arms).toFloat() + rotRad
            for (k in 0 until dotsPerArm) {
                val t = k.toFloat() / dotsPerArm
                val r = maxR * t * t.coerceAtLeast(0.12f)
                val scatter = (rng.nextFloat() - 0.5f) * (0.28f + t * 0.55f)
                val theta = baseA + t * twist + scatter
                val x = cx + cos(theta) * r
                val y = cy + sin(theta) * r * 0.68f
                val size = (w / 1080f) * rng.nextFloat(1.4f, 6.5f) * (1.2f - t * 0.55f)
                pt.color = alphaCol(lerpColor(c[4], c[2 + (k % 2)], t), ((1f - t * 0.72f) * 235).toInt())
                canvas.drawCircle(x, y, size, pt)
            }
        }
    }
}

/** 15. METEOR SHOWER — luminous diagonal streaking meteors above twilight ridge */
object MeteorEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val rng = DeterministicRandom(recipe.seed * 131L + 7L)
        val w = width.toFloat()
        val h = height.toFloat()
        drawVerticalGradient(canvas, w, h, c[0], lerpColor(c[0], c[1], 0.85f), c[2])
        drawPinpointStars(canvas, w, h, 0.78f, (p.density * 4).coerceIn(24, 120), rng)

        val angleRad = Math.toRadians((38f + p.angle * 0.8f).toDouble())
        val dx = cos(angleRad).toFloat()
        val dy = sin(angleRad).toFloat()
        val meteors = p.layers.coerceIn(2, 12) + (p.density / 6)

        for (i in 0 until meteors) {
            val hx = rng.nextFloat(0.15f, 0.95f) * w
            val hy = rng.nextFloat(0.12f, 0.68f) * h
            val len = w * rng.nextFloat(0.18f, 0.48f) * p.scale.coerceIn(0.65f, 1.55f)
            val tx = hx - dx * len
            val ty = hy - dy * len
            val trail = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                strokeCap = Paint.Cap.ROUND
                strokeWidth = max(2f, (w / 1080f) * rng.nextFloat(2.5f, 7.5f))
                shader = LinearGradient(tx, ty, hx, hy, Color.TRANSPARENT, c[4], Shader.TileMode.CLAMP)
            }
            canvas.drawLine(tx, ty, hx, hy, trail)
            drawSunGlow(canvas, hx, hy, (w / 1080f) * 6f, Color.WHITE, c[3])
        }

        // Low horizon silhouette
        val hill = Path().apply {
            moveTo(0f, h)
            for (s in 0..20) {
                val fx = s / 20f
                val y = h * 0.80f + sin(fx * PI * (1.2f + p.complexity)).toFloat() * h * 0.055f
                lineTo(fx * w, y)
            }
            lineTo(w, h); close()
        }
        canvas.drawPath(hill, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c[0] })
    }
}

/** 16. SOLAR ECLIPSE — blazing corona rays, diamond ring flare & concentric dark moon */
object EclipseEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val rng = DeterministicRandom(recipe.seed * 139L + 23L)
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(if (recipe.amoledBlack) Color.BLACK else c[0])
        drawPinpointStars(canvas, w, h, 1f, (p.density * 3).coerceIn(18, 95), rng)

        val cx = w * 0.5f
        val cy = h * 0.44f
        val r = w * 0.23f * p.scale.coerceIn(0.6f, 1.55f)

        // Concentric atmospheric corona halos
        val rings = p.layers.coerceIn(2, 12)
        for (i in rings downTo 1) {
            val t = i.toFloat() / rings
            val hr = r * (1.06f + t * (1.05f + p.complexity * 0.85f))
            val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(cx, cy, max(4f, hr), intArrayOf(alphaCol(c[3], (110 * (1f - t * 0.65f)).toInt()), Color.TRANSPARENT), floatArrayOf(0.5f, 1f), Shader.TileMode.CLAMP)
            }
            canvas.drawCircle(cx, cy, hr, halo)
        }

        // Corona spike rays
        val rays = (p.density * 2).coerceIn(8, 56)
        val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
        for (i in 0 until rays) {
            val a = (i * 2.0 * PI / rays).toFloat() + Math.toRadians(p.angle.toDouble()).toFloat()
            val rl = r * (1.28f + rng.nextFloat() * (0.45f + p.complexity * 0.9f))
            rayPaint.color = alphaCol(c[4], rng.nextInt(45, 165))
            rayPaint.strokeWidth = max(1.5f, (w / 1080f) * rng.nextFloat(1.8f, 6.0f))
            canvas.drawLine(cx + cos(a) * r * 0.98f, cy + sin(a) * r * 0.98f, cx + cos(a) * rl, cy + sin(a) * rl, rayPaint)
        }

        // Bright rim + dark moon disk
        canvas.drawCircle(cx, cy, r * 1.035f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c[4] })
        canvas.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK })

        // Diamond ring sparkle
        val diaA = Math.toRadians((p.angle - 38f).toDouble()).toFloat()
        drawSunGlow(canvas, cx + cos(diaA) * r, cy + sin(diaA) * r, r * 0.14f, Color.WHITE, c[4])
    }
}

/** 17. STAR TRAILS — long-exposure concentric star arcs around a tilted celestial pole */
object StarTrailsEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val rng = DeterministicRandom(recipe.seed * 149L + 13L)
        val w = width.toFloat()
        val h = height.toFloat()
        drawVerticalGradient(canvas, w, h, c[0], lerpColor(c[0], c[1], 0.85f), c[2])

        val px = w * (0.5f + sin(Math.toRadians(p.angle.toDouble())).toFloat() * 0.36f)
        val py = h * (0.30f + p.panY * 0.14f)
        val count = p.density.coerceIn(6, 28) * 3
        val ap = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        val maxArc = 42f + p.complexity * 155f
        for (i in 0 until count) {
            val r = w * rng.nextFloat(0.06f, 1.18f) * p.scale.coerceIn(0.65f, 1.45f)
            val start = rng.nextFloat() * 360f
            val sweep = maxArc * rng.nextFloat(0.45f, 1.25f)
            ap.strokeWidth = max(1.1f, (w / 1080f) * rng.nextFloat(1.4f, 4.4f))
            ap.color = alphaCol(lerpColor(c[4], c[2 + (i % 3)], rng.nextFloat(0f, 0.7f)), rng.nextInt(80, 235))
            canvas.drawArc(RectF(px - r, py - r, px + r, py + r), start, sweep, false, ap)
        }

        // Foreground tree/ridge silhouette
        val layers = min(3, p.layers.coerceIn(1, 3))
        for (l in 0 until layers) {
            val y0 = h * (0.76f + l * 0.08f)
            val ridge = Path().apply { moveTo(0f, h) }
            for (s in 0..18) {
                val fx = s / 18f
                ridge.lineTo(fx * w, y0 + sin(fx * PI * 2.2f + l).toFloat() * h * 0.045f)
            }
            ridge.lineTo(w, h); ridge.close()
            canvas.drawPath(ridge, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lerpColor(c[1], Color.BLACK, 0.45f + l * 0.25f) })
        }
    }
}

/** 18. MILKY WAY RIDGE — luminous diagonal galactic nebula band over dark alpine silhouette */
object MilkyWayEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val rng = DeterministicRandom(recipe.seed * 151L + 3L)
        val w = width.toFloat()
        val h = height.toFloat()
        drawVerticalGradient(canvas, w, h, c[0], lerpColor(c[0], c[1], 0.9f), c[1])
        drawPinpointStars(canvas, w, h, 0.85f, (p.density * 4).coerceIn(28, 130), rng)

        canvas.save()
        canvas.rotate(-28f + p.angle * 0.8f, w * 0.5f, h * 0.42f)
        val puffs = p.layers.coerceIn(3, 12) * 2
        val gp = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until puffs) {
            val t = i.toFloat() / puffs
            val bx = w * 0.5f + (rng.nextFloat() - 0.5f) * w * 0.22f
            val by = h * (-0.1f + t * 1.1f)
            val r = w * (0.20f + rng.nextFloat() * 0.24f) * p.scale.coerceIn(0.65f, 1.45f)
            val col = c[2 + (i % 3)]
            gp.shader = RadialGradient(bx, by, max(4f, r), intArrayOf(alphaCol(col, 135), alphaCol(c[1], 32), Color.TRANSPARENT), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
            canvas.drawCircle(bx, by, r, gp)
        }
        canvas.restore()

        val peaks = Path().apply { moveTo(0f, h) }
        val steps = 16
        for (s in 0..steps) {
            val fx = s / steps.toFloat()
            val py = h * 0.72f - abs(sin(fx * PI * (1.8f + p.complexity * 2f))).toFloat() * h * 0.14f + rng.nextFloat(-h * 0.015f, h * 0.015f)
            peaks.lineTo(fx * w, py)
        }
        peaks.lineTo(w, h); peaks.close()
        canvas.drawPath(peaks, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK })
    }
}

/** 19. TWIN MOONS — giant companion worlds hovering above serene planetary horizon haze */
object TwinMoonsEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val rng = DeterministicRandom(recipe.seed * 157L + 9L)
        val w = width.toFloat()
        val h = height.toFloat()
        drawVerticalGradient(canvas, w, h, c[0], c[1], lerpColor(c[2], c[3], 0.45f))
        drawPinpointStars(canvas, w, h, 0.78f, (p.density * 3).coerceIn(16, 95), rng)

        val mainR = w * 0.25f * p.scale.coerceIn(0.6f, 1.5f)
        val m1x = w * 0.44f
        val m1y = h * 0.36f
        val m2x = w * 0.76f + sin(Math.toRadians(p.angle.toDouble())).toFloat() * w * 0.08f
        val m2y = h * 0.26f
        val m2r = mainR * 0.38f

        // Halo + Main moon
        drawSunGlow(canvas, m1x, m1y, mainR * 0.85f, c[3], c[2])
        canvas.drawCircle(m1x, m1y, mainR, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(m1x - mainR * 0.4f, m1y - mainR * 0.4f, mainR * 1.45f, intArrayOf(c[4], c[3], c[1], c[0]), floatArrayOf(0f, 0.38f, 0.78f, 1f), Shader.TileMode.CLAMP)
        })
        // Companion moon
        canvas.drawCircle(m2x, m2y, m2r, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(m2x - m2r * 0.35f, m2y - m2r * 0.35f, m2r * 1.4f, intArrayOf(c[4], c[2], c[0]), floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP)
        })

        // Horizon layers
        val layers = p.layers.coerceIn(2, 12)
        for (l in 0 until layers) {
            val t = l.toFloat() / max(1, layers - 1)
            val y = h * (0.68f + t * 0.28f)
            val hill = Path().apply { moveTo(0f, h) }
            for (s in 0..20) {
                val fx = s / 20f
                hill.lineTo(fx * w, y + sin(fx * PI * (1.2f + p.complexity) + l).toFloat() * h * 0.035f)
            }
            hill.lineTo(w, h); hill.close()
            canvas.drawPath(hill, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lerpColor(c[2], Color.BLACK, 0.3f + t * 0.68f) })
        }
    }
}

/** 20. NEBULA CLOUDS — multi-lobed deep-space ionized gas blooms with bright diffraction stars */
object NebulaEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val rng = DeterministicRandom(recipe.seed * 163L + 5L)
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(if (recipe.amoledBlack) Color.BLACK else c[0])

        val lobes = p.layers.coerceIn(2, 12) * 2
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until lobes) {
            val cx = w * rng.nextFloat(0.10f, 0.90f)
            val cy = h * rng.nextFloat(0.14f, 0.86f)
            val r = w * rng.nextFloat(0.28f, 0.68f) * p.scale.coerceIn(0.65f, 1.45f)
            val col = c[1 + (i % 4)]
            paint.shader = RadialGradient(
                cx, cy, max(4f, r),
                intArrayOf(alphaCol(col, (95 + p.complexity * 95).toInt()), alphaCol(col, 42), Color.TRANSPARENT),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.save()
            canvas.rotate(p.angle + rng.nextFloat() * 180f, cx, cy)
            canvas.drawOval(RectF(cx - r, cy - r * 0.56f, cx + r, cy + r * 0.56f), paint)
            canvas.restore()
        }
        drawPinpointStars(canvas, w, h, 1f, (p.density * 4).coerceIn(28, 120), rng)
    }
}

/** 21. CRESCENT HALO — glowing ice-crystal ring halo encircling a crisp crescent moon */
object CrescentHaloEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val rng = DeterministicRandom(recipe.seed * 167L + 11L)
        val w = width.toFloat()
        val h = height.toFloat()
        drawVerticalGradient(canvas, w, h, c[0], c[1], lerpColor(c[1], c[2], 0.5f))
        drawPinpointStars(canvas, w, h, 0.88f, (p.density * 3).coerceIn(18, 90), rng)

        val cx = w * 0.5f
        val cy = h * 0.40f
        val r = w * 0.14f * p.scale.coerceIn(0.65f, 1.5f)
        val rings = p.layers.coerceIn(2, 12)
        val rp = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        for (i in 1..rings) {
            val rr = r * (1.45f + i * (0.28f + p.complexity * 0.16f))
            rp.color = alphaCol(c[4], (145 - i * 10).coerceAtLeast(18))
            rp.strokeWidth = max(1.2f, (w / 1080f) * if (i == 1) 4.2f else 2f)
            canvas.drawCircle(cx, cy, rr, rp)
        }

        // Crescent moon
        canvas.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c[4] })
        val angleRad = Math.toRadians((p.angle - 35f).toDouble()).toFloat()
        canvas.drawCircle(
            cx + cos(angleRad) * r * 0.42f,
            cy + sin(angleRad) * r * 0.42f,
            r * 0.88f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lerpColor(c[0], c[1], 0.45f) }
        )
    }
}

/** 22. AURORA PILLARS — shimmering vertical northern-light curtains descending over icy ridges */
object AuroraPillarsEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val rng = DeterministicRandom(recipe.seed * 173L + 3L)
        val w = width.toFloat()
        val h = height.toFloat()
        drawVerticalGradient(canvas, w, h, c[0], lerpColor(c[0], c[1], 0.9f), c[1])
        drawPinpointStars(canvas, w, h, 0.7f, (p.density * 2).coerceIn(14, 72), rng)

        val pillars = p.density.coerceIn(6, 28)
        val tilt = p.angle * 0.35f
        canvas.save()
        canvas.rotate(tilt, w * 0.5f, h * 0.5f)
        for (i in 0 until pillars) {
            val fx = i.toFloat() / max(1, pillars - 1)
            val x = w * (-0.1f + fx * 1.2f)
            val pw = (w / pillars) * rng.nextFloat(0.75f, 1.85f) * p.scale.coerceIn(0.6f, 1.45f)
            val top = h * (0.06f + sin(fx * PI * (1.4f + p.complexity)).toFloat() * 0.22f)
            val bot = h * rng.nextFloat(0.56f, 0.84f)
            val col = c[2 + (i % 3)]
            val gp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    x, top, x, bot,
                    intArrayOf(Color.TRANSPARENT, alphaCol(col, 175), alphaCol(c[4], 120), Color.TRANSPARENT),
                    floatArrayOf(0f, 0.32f, 0.68f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(x - pw * 0.5f, top, x + pw * 0.5f, bot, gp)
        }
        canvas.restore()

        val layers = min(4, p.layers.coerceIn(1, 4))
        for (l in 0 until layers) {
            val y0 = h * (0.72f + l * 0.08f)
            val ridge = Path().apply { moveTo(0f, h) }
            for (s in 0..18) {
                val fx = s / 18f
                ridge.lineTo(fx * w, y0 + sin(fx * PI * 2.4f + l * 1.3f).toFloat() * h * 0.045f)
            }
            ridge.lineTo(w, h); ridge.close()
            canvas.drawPath(ridge, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lerpColor(c[1], Color.BLACK, 0.35f + l * 0.22f) })
        }
    }
}
