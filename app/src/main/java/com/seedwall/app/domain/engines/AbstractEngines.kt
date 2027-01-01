package com.seedwall.app.domain.engines

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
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

/** 34. SYNTHWAVE GRID — retro-modern sliced sunset orb above perspective neon horizon grid */
object SynthwaveEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val w = width.toFloat()
        val h = height.toFloat()
        val horizonY = h * (0.58f + p.panY * 0.08f)
        drawVerticalGradient(canvas, w, horizonY, c[0], c[1], c[2])

        // Sliced sunset orb
        val sunR = w * 0.25f * p.scale.coerceIn(0.65f, 1.4f)
        val sunCx = w * 0.5f
        val sunCy = horizonY - sunR * 0.35f
        drawSunGlow(canvas, sunCx, sunCy, sunR, c[4], c[3])
        val sliceP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lerpColor(c[1], c[2], 0.65f) }
        val slices = p.layers.coerceIn(2, 9)
        for (i in 0 until slices) {
            val t = i.toFloat() / slices
            val sy = sunCy + t * sunR * 0.92f
            canvas.drawRect(sunCx - sunR * 1.1f, sy, sunCx + sunR * 1.1f, sy + sunR * (0.025f + t * 0.07f), sliceP)
        }

        // Ground & perspective neon grid
        canvas.drawRect(0f, horizonY, w, h, Paint().apply {
            shader = LinearGradient(0f, horizonY, 0f, h, lerpColor(c[2], c[0], 0.65f), Color.BLACK, Shader.TileMode.CLAMP)
        })
        val gp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = alphaCol(c[3], 210); strokeWidth = max(1.6f, w / 420f) }
        val lines = p.density.coerceIn(6, 28)
        for (i in 1..lines) {
            val t = i.toFloat() / lines
            val y = horizonY + (h - horizonY) * (t * t)
            canvas.drawLine(0f, y, w, y, gp)
        }
        val vanishX = w * (0.5f + sin(Math.toRadians(p.angle.toDouble())).toFloat() * 0.22f)
        val cols = (lines / 2).coerceIn(4, 16)
        for (k in -cols..cols) {
            val bx = vanishX + k * (w / cols) * 1.8f
            canvas.drawLine(vanishX, horizonY, bx, h, gp)
        }
    }
}

/** 35. LIGHT SHAFTS — crisp angled volumetric god rays streaming across minimalist dark depth */
object LightShaftsEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val rng = DeterministicRandom(recipe.seed * 239L + 7L)
        val w = width.toFloat()
        val h = height.toFloat()
        drawVerticalGradient(canvas, w, h, c[0], lerpColor(c[0], c[1], 0.72f), Color.BLACK)

        val originX = w * (0.18f + (p.angle + 45f) / 90f * 0.64f)
        val rays = p.layers.coerceIn(3, 12)
        for (i in 0 until rays) {
            val bx1 = w * rng.nextFloat(-0.15f, 1.15f)
            val bw = w * rng.nextFloat(0.06f, 0.22f) * p.scale.coerceIn(0.65f, 1.5f)
            val ray = Path().apply {
                moveTo(originX - bw * 0.2f, -h * 0.05f)
                lineTo(originX + bw * 0.2f, -h * 0.05f)
                lineTo(bx1 + bw, h * 1.05f)
                lineTo(bx1 - bw, h * 1.05f)
                close()
            }
            val rp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    originX, 0f, bx1, h,
                    intArrayOf(alphaCol(c[4], (55 + p.complexity * 125).toInt()), alphaCol(c[3], 45), Color.TRANSPARENT),
                    floatArrayOf(0f, 0.45f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawPath(ray, rp)
        }
    }
}

/** 36. FLOATING MONOLITH — stark architectural slab with luminous rim light and misty horizon */
object MonolithEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val w = width.toFloat()
        val h = height.toFloat()
        drawVerticalGradient(canvas, w, h, c[0], c[1], lerpColor(c[2], c[3], 0.45f))
        drawSunGlow(canvas, w * 0.5f, h * 0.44f, w * 0.28f * p.scale.coerceIn(0.65f, 1.5f), c[4], c[3])

        val mw = w * 0.24f * p.scale.coerceIn(0.65f, 1.45f)
        val mh = h * 0.48f
        val mx = w * 0.5f
        val my = h * 0.46f

        canvas.save()
        canvas.rotate(p.angle * 0.35f, mx, my)
        val rect = RectF(mx - mw * 0.5f, my - mh * 0.5f, mx + mw * 0.5f, my + mh * 0.5f)
        // Bright rim glow
        canvas.drawRoundRect(
            RectF(rect.left - 8f, rect.top - 8f, rect.right + 8f, rect.bottom + 8f),
            8f, 8f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = alphaCol(c[4], 190) }
        )
        // Dark obsidian monolith body
        canvas.drawRect(rect, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(rect.left, rect.top, rect.right, rect.bottom, c[1], Color.BLACK, Shader.TileMode.CLAMP)
        })
        // Optional subtle internal horizontal bands
        val bands = (p.layers / 2).coerceIn(0, 6)
        val bp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = alphaCol(c[3], 70); strokeWidth = max(1.5f, w / 480f) }
        for (i in 1..bands) {
            val y = rect.top + rect.height() * i / (bands + 1f)
            canvas.drawLine(rect.left + 8f, y, rect.right - 8f, y, bp)
        }
        canvas.restore()
    }
}

/** 37. GLASSY RIPPLES — sleek fluted vertical glass bars refracting lush gradient color behind */
object GlassRipplesEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val w = width.toFloat()
        val h = height.toFloat()
        drawVerticalGradient(canvas, w, h, c[0], c[2], c[4])
        drawSunGlow(canvas, w * 0.5f, h * 0.38f, w * 0.38f * p.scale.coerceIn(0.6f, 1.5f), c[4], c[3])

        val bars = p.density.coerceIn(6, 28)
        val bw = w / bars
        canvas.save()
        canvas.rotate(p.angle * 0.35f, w * 0.5f, h * 0.5f)
        for (i in -3..bars + 3) {
            val x = i * bw
            val bp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    x, 0f, x + bw, 0f,
                    intArrayOf(alphaCol(c[0], 115), alphaCol(c[4], (70 + p.complexity * 110).toInt()), alphaCol(c[0], 95)),
                    floatArrayOf(0f, 0.28f, 1f),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(x, -h * 0.2f, x + bw + 0.5f, h * 1.2f, bp)
        }
        canvas.restore()
    }
}

/** 38. CONCENTRIC PULSE — nested rounded squircle frames pulsing into a glowing center */
object ConcentricEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(c[0])

        val frames = p.density.coerceIn(4, 26)
        val cx = w * 0.5f
        val cy = h * 0.5f
        val fp = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until frames) {
            val t = i.toFloat() / max(1, frames - 1)
            val fw = w * (1.06f - t * 0.90f) * p.scale.coerceIn(0.65f, 1.35f)
            val fh = h * (1.04f - t * 0.86f)
            val rad = min(fw, fh) * (0.12f + p.complexity * 0.35f)
            fp.color = lerpColor(c[1 + (i % 3)], c[4], t * 0.65f)
            canvas.save()
            canvas.rotate(p.angle * t, cx, cy)
            canvas.drawRoundRect(RectF(cx - fw * 0.5f, cy - fh * 0.5f, cx + fw * 0.5f, cy + fh * 0.5f), rad, rad, fp)
            canvas.restore()
        }
    }
}

/** 39. CHROME RIBBON — sleek metallic twisting S-curve ribbons with glossy specular bands */
object ChromeRibbonEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(if (recipe.amoledBlack) Color.BLACK else c[0])

        val ribbons = p.layers.coerceIn(2, 10)
        val rp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        val amp = w * (0.16f + p.complexity * 0.22f)
        for (r in 0 until ribbons) {
            val t = r.toFloat() / max(1, ribbons - 1)
            val baseX = w * (0.28f + t * 0.44f)
            val path = Path()
            val steps = 48
            for (s in 0..steps) {
                val fy = s.toFloat() / steps
                val x = baseX + sin(fy * PI * (1.8f + p.scale * 0.9f) + r * 0.7f).toFloat() * amp
                val y = fy * h
                if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            rp.strokeWidth = max(14f, w * 0.085f * p.scale.coerceIn(0.6f, 1.35f))
            rp.shader = LinearGradient(0f, 0f, w, h, intArrayOf(c[1], c[4], c[2], c[3], c[1]), null, Shader.TileMode.CLAMP)
            canvas.drawPath(path, rp)
            // Specular thin chrome core line
            rp.shader = null
            rp.color = alphaCol(Color.WHITE, 145)
            rp.strokeWidth = max(2f, w * 0.008f)
            canvas.drawPath(path, rp)
        }
    }
}

/** 40. PIXEL DUSK — crisp blocky retro sunset horizon stepping cleanly into calm water bands */
object PixelHorizonEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val w = width.toFloat()
        val h = height.toFloat()
        val cols = (p.density).coerceIn(8, 28)
        val cell = w / cols
        val rows = (h / cell).toInt() + 1
        val fp = Paint()
        val horizonRow = (rows * 0.58f).toInt()
        for (r in 0 until rows) {
            val t = if (r < horizonRow) r.toFloat() / max(1, horizonRow) else (r - horizonRow).toFloat() / max(1, rows - horizonRow)
            for (q in 0 until cols) {
                val dx = (q - cols * 0.5f) / (cols * 0.5f)
                val dy = (r - horizonRow * 0.75f) / (cols * 0.25f)
                val inSun = dx * dx + dy * dy < p.scale.coerceIn(0.7f, 1.5f) * 1.15f && r < horizonRow
                val col = when {
                    inSun -> lerpColor(c[4], c[3], (r.toFloat() / horizonRow))
                    r < horizonRow -> lerpColor(c[0], c[2], t)
                    else -> lerpColor(c[2], c[0], t * 0.85f)
                }
                fp.color = col
                canvas.drawRect(q * cell, r * cell, (q + 1) * cell + 0.5f, (r + 1) * cell + 0.5f, fp)
            }
        }
    }
}

/** 41. SOUNDWAVE — symmetric vertical audio equalizer bars sweeping cleanly across canvas */
object SoundwaveEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val rng = DeterministicRandom(recipe.seed * 241L + 3L)
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(if (recipe.amoledBlack) Color.BLACK else c[0])

        val bars = p.density.coerceIn(8, 28)
        val slot = w / (bars + 2f)
        val bw = slot * 0.56f
        val cy = h * 0.5f
        val bp = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until bars) {
            val fx = (i + 1.5f) / (bars + 2f)
            val env = sin(fx * PI).toFloat()
            val bh = h * (0.06f + env * (0.34f + p.complexity * 0.34f) * rng.nextFloat(0.42f, 1.0f)) * p.scale.coerceIn(0.6f, 1.4f)
            val x = (i + 1.2f) * slot
            bp.shader = LinearGradient(x, cy - bh * 0.5f, x, cy + bh * 0.5f, c[4], c[2], Shader.TileMode.CLAMP)
            canvas.drawRoundRect(RectF(x, cy - bh * 0.5f, x + bw, cy + bh * 0.5f), bw * 0.5f, bw * 0.5f, bp)
        }
    }
}

/** 42. PRISM TUNNEL — perspective rotating nested polygons rushing toward a bright vanishing core */
object PrismTunnelEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(c[0])

        val cx = w * 0.5f
        val cy = h * 0.48f
        val sides = (p.layers).coerceIn(3, 10)
        val rings = p.density.coerceIn(6, 28)
        val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        for (i in 1..rings) {
            val t = i.toFloat() / rings
            val r = w * (0.08f + t * t * 1.15f) * p.scale.coerceIn(0.7f, 1.35f)
            val rot = Math.toRadians((t * p.angle * 3.5f).toDouble()).toFloat()
            val poly = Path()
            for (v in 0 until sides) {
                val a = (v * 2.0 * PI / sides).toFloat() + rot
                val vx = cx + cos(a) * r
                val vy = cy + sin(a) * r
                if (v == 0) poly.moveTo(vx, vy) else poly.lineTo(vx, vy)
            }
            poly.close()
            sp.color = lerpColor(c[4], c[2], t)
            sp.strokeWidth = max(1.6f, (w / 1080f) * (2.5f + t * 8f * p.complexity))
            canvas.drawPath(poly, sp)
        }
        drawSunGlow(canvas, cx, cy, w * 0.11f, Color.WHITE, c[3])
    }
}

/** 43. SILK CAUSTICS — luminous underwater intersecting light ribbon curves */
object SilkCausticsEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val rng = DeterministicRandom(recipe.seed * 251L + 19L)
        val w = width.toFloat()
        val h = height.toFloat()
        drawVerticalGradient(canvas, w, h, c[0], lerpColor(c[1], c[2], 0.55f), c[1])

        val strands = p.density.coerceIn(6, 28)
        val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        val amp = w * (0.14f + p.complexity * 0.25f)
        for (i in 0 until strands) {
            val baseX = w * rng.nextFloat()
            val ph = rng.nextFloat() * 6.28f
            val freq = 1.4f + rng.nextFloat() * 1.8f * p.scale.coerceIn(0.65f, 1.5f)
            val path = Path()
            val steps = 36
            for (s in 0..steps) {
                val fy = s.toFloat() / steps
                val x = baseX + sin(fy * PI * freq + ph).toFloat() * amp
                val y = fy * h
                if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            sp.color = alphaCol(lerpColor(c[3], c[4], rng.nextFloat()), rng.nextInt(55, 165))
            sp.strokeWidth = max(2f, (w / 1080f) * rng.nextFloat(2.4f, 11f))
            canvas.drawPath(path, sp)
        }
    }
}
