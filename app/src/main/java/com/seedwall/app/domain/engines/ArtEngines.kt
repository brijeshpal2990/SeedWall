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
import kotlin.math.sqrt

/** 23. BAUHAUS BLOCKS — bold Swiss geometric composition of quarter arcs, circles & blocks */
object BauhausEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val rng = DeterministicRandom(recipe.seed * 179L + 7L)
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(c[0])

        val cols = (p.density / 5).coerceIn(2, 6)
        val cell = w / cols
        val rows = (h / cell).toInt() + 1
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (ry in 0 until rows) {
            for (rx in 0 until cols) {
                val x = rx * cell
                val y = ry * cell
                val rect = RectF(x, y, x + cell + 0.8f, y + cell + 0.8f)
                paint.color = c[rng.nextInt(0, c.size)]
                canvas.drawRect(rect, paint)

                if (rng.nextFloat() < 0.25f + p.complexity * 0.7f) {
                    val fg = c[rng.nextInt(1, c.size)]
                    paint.color = if (fg == paint.color) c[4] else fg
                    when (rng.nextInt(4)) {
                        0 -> canvas.drawCircle(x + cell * 0.5f, y + cell * 0.5f, cell * 0.36f * p.scale.coerceIn(0.6f, 1.25f), paint)
                        1 -> canvas.drawArc(RectF(x - cell, y - cell, x + cell, y + cell), 0f, 90f, true, paint)
                        2 -> canvas.drawArc(RectF(x, y, x + cell * 2f, y + cell * 2f), 180f, 90f, true, paint)
                        else -> {
                            val tri = Path().apply {
                                moveTo(x, y + cell); lineTo(x + cell, y); lineTo(x + cell, y + cell); close()
                            }
                            canvas.drawPath(tri, paint)
                        }
                    }
                }
            }
        }
        // Layer framing lines controlled by angle/layers
        val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = alphaCol(c[4], 180); strokeWidth = max(2f, w / 240f) }
        val bars = (p.layers / 3).coerceIn(0, 4)
        for (i in 1..bars) {
            val y = h * i / (bars + 1f)
            canvas.drawLine(0f, y, w, y + sin(Math.toRadians(p.angle.toDouble())).toFloat() * w * 0.12f, bar)
        }
    }
}

/** 24. ART DECO ARCHES — symmetrical gilded stepped arches and radiating sunburst lines */
object ArtDecoEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val w = width.toFloat()
        val h = height.toFloat()
        drawVerticalGradient(canvas, w, h, c[0], lerpColor(c[0], c[1], 0.85f), c[1])

        val cx = w * 0.5f
        val cy = h * (0.48f + p.panY * 0.12f)
        val rays = (p.density * 2).coerceIn(8, 56)
        val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = alphaCol(c[3], 85)
            strokeWidth = max(1.5f, w / 360f)
        }
        val maxR = sqrt(w * w + h * h)
        for (i in 0 until rays) {
            val a = (i * 2.0 * PI / rays).toFloat() + Math.toRadians(p.angle.toDouble()).toFloat()
            canvas.drawLine(cx, cy, cx + cos(a) * maxR, cy + sin(a) * maxR, rayPaint)
        }

        val arches = p.layers.coerceIn(2, 12)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        for (i in arches downTo 1) {
            val t = i.toFloat() / arches
            val aw = w * (0.18f + t * 0.72f) * p.scale.coerceIn(0.65f, 1.35f)
            val ah = h * (0.18f + t * 0.62f)
            val r = aw * 0.5f
            stroke.color = lerpColor(c[2], c[4], t)
            stroke.strokeWidth = max(2f, (w / 260f) * (1.2f - t * 0.35f))
            val path = Path().apply {
                moveTo(cx - r, h)
                lineTo(cx - r, cy - ah * 0.45f + r)
                arcTo(RectF(cx - r, cy - ah * 0.45f, cx + r, cy - ah * 0.45f + aw), 180f, 180f, false)
                lineTo(cx + r, h)
            }
            canvas.drawPath(path, stroke)
            if (p.complexity > 0.35f && i % 2 == 0) {
                canvas.drawCircle(cx, cy - ah * 0.45f + r, r * 0.14f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c[4] })
            }
        }
    }
}

/** 25. ISOMETRIC CUBES — crisp 3D lit stacked isometric cubes with depth height variation */
object IsometricEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val rng = DeterministicRandom(recipe.seed * 191L + 5L)
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(c[0])

        val cols = (p.density / 3).coerceIn(3, 10)
        val cubeW = (w / cols) * p.scale.coerceIn(0.75f, 1.45f)
        val rx = cubeW * 0.5f
        val ry = rx * 0.58f
        val rows = ((h / (ry * 1.6f)).toInt() + 4).coerceAtMost(32)
        val topP = Paint(Paint.ANTI_ALIAS_FLAG)
        val leftP = Paint(Paint.ANTI_ALIAS_FLAG)
        val rightP = Paint(Paint.ANTI_ALIAS_FLAG)

        for (r in -1..rows) {
            for (q in -1..cols + 1) {
                val cx = q * cubeW + (if (r % 2 == 0) 0f else rx)
                val rise = rng.nextFloat(0.4f, 1.15f + p.complexity * 0.9f) * ry * (1f + p.layers * 0.08f)
                val cy = r * ry * 1.5f - rise * 0.45f
                val base = c[1 + ((q + r + 100) % 3)]
                topP.color = lerpColor(base, c[4], 0.52f)
                leftP.color = lerpColor(base, c[0], 0.18f)
                rightP.color = lerpColor(base, Color.BLACK, 0.35f)

                val top = Path().apply {
                    moveTo(cx, cy - ry); lineTo(cx + rx, cy); lineTo(cx, cy + ry); lineTo(cx - rx, cy); close()
                }
                val left = Path().apply {
                    moveTo(cx - rx, cy); lineTo(cx, cy + ry); lineTo(cx, cy + ry + rise); lineTo(cx - rx, cy + rise); close()
                }
                val right = Path().apply {
                    moveTo(cx + rx, cy); lineTo(cx, cy + ry); lineTo(cx, cy + ry + rise); lineTo(cx + rx, cy + rise); close()
                }
                canvas.drawPath(left, leftP)
                canvas.drawPath(right, rightP)
                canvas.drawPath(top, topP)
            }
        }
    }
}

/** 26. HONEYCOMB — crisp beveled hexagonal matrix with selective glowing inner cells */
object HoneycombEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val rng = DeterministicRandom(recipe.seed * 197L + 13L)
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(c[0])

        val cols = (p.density / 2).coerceIn(4, 14)
        val r = (w / cols) * 0.62f * p.scale.coerceIn(0.7f, 1.4f)
        val dx = r * 1.5f
        val dy = r * sqrt(3f)
        val rows = ((h / dy).toInt() + 2).coerceAtMost(36)

        val fillP = Paint(Paint.ANTI_ALIAS_FLAG)
        val rimP = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = max(1.5f, w / 360f) }

        canvas.save()
        canvas.rotate(p.angle * 0.4f, w * 0.5f, h * 0.5f)
        for (q in -2..cols + 4) {
            for (row in -2..rows + 2) {
                val cx = q * dx
                val cy = row * dy + (if (q % 2 == 0) 0f else dy * 0.5f)
                val lit = rng.nextFloat() < 0.22f + p.complexity * 0.42f
                val hex = Path()
                val hr = r * 0.90f
                for (i in 0 until 6) {
                    val a = Math.toRadians((i * 60.0)).toFloat()
                    val vx = cx + cos(a) * hr
                    val vy = cy + sin(a) * hr
                    if (i == 0) hex.moveTo(vx, vy) else hex.lineTo(vx, vy)
                }
                hex.close()
                fillP.color = if (lit) lerpColor(c[2], c[4], rng.nextFloat(0.15f, 0.72f)) else lerpColor(c[0], c[1], 0.55f)
                canvas.drawPath(hex, fillP)
                rimP.color = if (lit) alphaCol(c[4], 185) else alphaCol(c[2], 65)
                canvas.drawPath(hex, rimP)
            }
        }
        canvas.restore()
    }
}

/** 27. STAINED GLASS — backlit polygonal shards framed with crisp dark lead seams */
object StainedGlassEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val rng = DeterministicRandom(recipe.seed * 211L + 7L)
        val w = width.toFloat()
        val h = height.toFloat()
        val cols = (p.density / 4).coerceIn(3, 8)
        val rows = ((cols * (h / w)).toInt() + 1).coerceIn(5, 16)

        val pts = Array(rows + 1) { r ->
            Array(cols + 1) { q ->
                val jx = if (q == 0 || q == cols) 0f else (rng.nextFloat() - 0.5f) * (w / cols) * 0.58f
                val jy = if (r == 0 || r == rows) 0f else (rng.nextFloat() - 0.5f) * (h / rows) * 0.58f
                (q * w / cols + jx) to (r * h / rows + jy)
            }
        }
        val fp = Paint(Paint.ANTI_ALIAS_FLAG)
        val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.BLACK
            strokeWidth = max(2.2f, (w / 1080f) * (3f + p.layers * 0.9f))
        }
        for (r in 0 until rows) {
            for (q in 0 until cols) {
                val p00 = pts[r][q]; val p10 = pts[r][q + 1]
                val p01 = pts[r + 1][q]; val p11 = pts[r + 1][q + 1]
                val t1 = Path().apply { moveTo(p00.first, p00.second); lineTo(p10.first, p10.second); lineTo(p11.first, p11.second); close() }
                val t2 = Path().apply { moveTo(p00.first, p00.second); lineTo(p11.first, p11.second); lineTo(p01.first, p01.second); close() }
                fp.color = lerpColor(c[1 + rng.nextInt(c.size - 1)], c[4], rng.nextFloat(0f, p.complexity * 0.45f))
                canvas.drawPath(t1, fp); canvas.drawPath(t1, sp)
                fp.color = lerpColor(c[1 + rng.nextInt(c.size - 1)], c[0], rng.nextFloat(0f, 0.35f))
                canvas.drawPath(t2, fp); canvas.drawPath(t2, sp)
            }
        }
    }
}

/** 28. KINETIC RINGS — eccentric nested offset rings creating rhythmic optical motion */
object KineticRingsEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(c[0])

        val rings = p.density.coerceIn(6, 28)
        val angleRad = Math.toRadians(p.angle.toDouble()).toFloat()
        val driftX = cos(angleRad) * w * 0.18f * p.complexity
        val driftY = sin(angleRad) * h * 0.16f * p.complexity
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until rings) {
            val t = i.toFloat() / max(1, rings - 1)
            val r = w * (0.98f - t * 0.88f) * p.scale.coerceIn(0.65f, 1.35f)
            val cx = w * 0.5f + driftX * (t - 0.5f) * 2f
            val cy = h * 0.48f + driftY * (t - 0.5f) * 2f
            paint.color = lerpColor(c[1 + (i % (c.size - 1))], c[4], t * 0.45f)
            canvas.drawCircle(cx, cy, max(4f, r), paint)
        }
    }
}

/** 29. MOIRE — dual overlapping rotated arc grids producing crisp optical interference waves */
object MoireEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val w = width.toFloat()
        val h = height.toFloat()
        drawVerticalGradient(canvas, w, h, c[0], c[1], c[0])

        val count = (p.density * 2).coerceIn(12, 56)
        val sep = w * (0.06f + p.complexity * 0.22f)
        val aRad = Math.toRadians(p.angle.toDouble()).toFloat()
        val cx1 = w * 0.5f - cos(aRad) * sep * 0.5f
        val cy1 = h * 0.48f - sin(aRad) * sep * 0.5f
        val cx2 = w * 0.5f + cos(aRad) * sep * 0.5f
        val cy2 = h * 0.48f + sin(aRad) * sep * 0.5f
        val step = w * (0.038f / p.scale.coerceIn(0.65f, 1.7f))
        val lp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = max(1.2f, (w / 1080f) * (1.8f + p.layers * 0.28f))
        }
        for (i in 1..count) {
            val r = i * step
            lp.color = alphaCol(c[3], 185)
            canvas.drawCircle(cx1, cy1, r, lp)
            lp.color = alphaCol(c[4], 155)
            canvas.drawCircle(cx2, cy2, r, lp)
        }
    }
}

/** 30. SUMI-E INK WASH — Japanese minimalist ink brush arcs, soft mist & bold red/accent sun disc */
object SumiInkEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val rng = DeterministicRandom(recipe.seed * 223L + 11L)
        val w = width.toFloat()
        val h = height.toFloat()
        drawVerticalGradient(canvas, w, h, c[4], lerpColor(c[4], c[3], 0.25f), c[3])

        // Bold accent sun disc
        val sunX = w * (0.5f + sin(Math.toRadians(p.angle.toDouble())).toFloat() * 0.24f)
        val sunY = h * 0.30f
        canvas.drawCircle(sunX, sunY, w * 0.14f * p.scale.coerceIn(0.6f, 1.55f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c[2] })

        // Layered ink wash ridges
        val layers = p.layers.coerceIn(2, 10)
        for (l in 0 until layers) {
            val t = l.toFloat() / max(1, layers - 1)
            val y0 = h * (0.48f + t * 0.44f)
            val path = Path().apply { moveTo(0f, h) }
            val steps = 20
            val ph = rng.nextFloat() * 6.28f
            for (s in 0..steps) {
                val fx = s / steps.toFloat()
                val y = y0 + sin(fx * PI * (1.2f + p.complexity * 1.4f) + ph).toFloat() * h * 0.06f
                path.lineTo(fx * w, y)
            }
            path.lineTo(w, h); path.close()
            canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = alphaCol(c[0], (70 + t * 185).toInt()) })
        }

        // Bold brush enso arc
        val ep = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            color = alphaCol(c[0], 210)
            strokeWidth = max(6f, w * 0.035f)
        }
        val er = w * 0.28f
        canvas.drawArc(RectF(w * 0.5f - er, h * 0.30f - er, w * 0.5f + er, h * 0.30f + er), p.angle - 140f, 265f, false, ep)
    }
}

/** 31. PAPER QUILLING — tightly coiled layered spiral paper ribbons */
object QuillingEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val rng = DeterministicRandom(recipe.seed * 229L + 17L)
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(c[0])

        val coils = (p.density / 2).coerceIn(4, 16)
        val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
        for (i in 0 until coils) {
            val cx = w * rng.nextFloat(0.12f, 0.88f)
            val cy = h * rng.nextFloat(0.14f, 0.86f)
            val maxR = w * rng.nextFloat(0.12f, 0.28f) * p.scale.coerceIn(0.65f, 1.4f)
            val turns = 2.5f + p.layers * 0.5f
            val path = Path()
            val steps = 80
            for (s in 0..steps) {
                val t = s.toFloat() / steps
                val a = t * turns * 2f * PI.toFloat() + Math.toRadians(p.angle.toDouble()).toFloat()
                val r = t * maxR
                val x = cx + cos(a) * r
                val y = cy + sin(a) * r
                if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            sp.color = c[1 + (i % (c.size - 1))]
            sp.strokeWidth = max(2f, (w / 1080f) * (5f + p.complexity * 5f))
            canvas.drawPath(path, sp)
        }
    }
}

/** 32. WOVEN WEAVE — crisp over-under interlacing ribbon strips with subtle shadows */
object WovenEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(c[0])

        val strips = p.density.coerceIn(4, 24)
        val step = w / strips * p.scale.coerceIn(0.75f, 1.35f)
        val thick = step * (0.58f + p.complexity * 0.26f)
        val rows = (h / step).toInt() + 2
        val fp = Paint(Paint.ANTI_ALIAS_FLAG)
        val sh = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(65, 0, 0, 0) }

        canvas.save()
        canvas.rotate(p.angle * 0.35f, w * 0.5f, h * 0.5f)
        for (i in -2..strips + 2) {
            fp.color = c[1 + (abs(i) % 2)]
            canvas.drawRect(i * step - thick * 0.5f, -h * 0.2f, i * step + thick * 0.5f, h * 1.2f, fp)
        }
        for (r in -2..rows + 2) {
            fp.color = c[3 + (abs(r) % 2)]
            val y = r * step
            canvas.drawRect(-w * 0.2f, y - thick * 0.5f, w * 1.2f, y + thick * 0.5f, fp)
            for (i in -2..strips + 2) {
                if ((i + r) % 2 == 0) {
                    val x = i * step
                    canvas.drawRect(x - thick * 0.54f, y - thick * 0.5f, x + thick * 0.54f, y + thick * 0.5f, sh)
                    fp.color = c[1 + (abs(i) % 2)]
                    canvas.drawRect(x - thick * 0.5f, y - thick * 0.52f, x + thick * 0.5f, y + thick * 0.52f, fp)
                }
            }
        }
        canvas.restore()
    }
}

/** 33. TERRAZZO — modern speckled architectural mineral chips on matte stone canvas */
object TerrazzoEngine : ProceduralEngine {
    override fun drawBackground(canvas: Canvas, width: Int, height: Int, recipe: WallpaperRecipe) {
        val c = v3Colors(recipe)
        val p = recipe.params
        val rng = DeterministicRandom(recipe.seed * 233L + 19L)
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawColor(if (recipe.amoledBlack) Color.BLACK else c[0])

        val chips = (p.density * 4).coerceIn(20, 120)
        val fp = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until chips) {
            val cx = rng.nextFloat() * w
            val cy = rng.nextFloat() * h
            val rad = w * rng.nextFloat(0.025f, 0.088f) * p.scale.coerceIn(0.6f, 1.4f)
            val verts = rng.nextInt(4, 7)
            val path = Path()
            for (v in 0 until verts) {
                val a = (v * 2.0 * PI / verts).toFloat() + Math.toRadians(p.angle.toDouble()).toFloat() + rng.nextFloat(-0.3f, 0.3f)
                val rv = rad * rng.nextFloat(0.55f, 1.15f)
                val x = cx + cos(a) * rv
                val y = cy + sin(a) * rv
                if (v == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            fp.color = c[1 + (i % (c.size - 1))]
            canvas.drawPath(path, fp)
        }
    }
}
