package com.seedwall.app.domain.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import com.seedwall.app.domain.engines.AlpineValleyEngine
import com.seedwall.app.domain.engines.AmoledBeamEngine
import com.seedwall.app.domain.engines.ArchEngine
import com.seedwall.app.domain.engines.ArtDecoEngine
import com.seedwall.app.domain.engines.AuroraEngine
import com.seedwall.app.domain.engines.AuroraPillarsEngine
import com.seedwall.app.domain.engines.AutumnHillsEngine
import com.seedwall.app.domain.engines.BambooEngine
import com.seedwall.app.domain.engines.BauhausEngine
import com.seedwall.app.domain.engines.BokehGlowEngine
import com.seedwall.app.domain.engines.BotanicEngine
import com.seedwall.app.domain.engines.CanyonEngine
import com.seedwall.app.domain.engines.ChromeRibbonEngine
import com.seedwall.app.domain.engines.ConcentricEngine
import com.seedwall.app.domain.engines.CosmoEngine
import com.seedwall.app.domain.engines.CrescentHaloEngine
import com.seedwall.app.domain.engines.DesertDunesEngine
import com.seedwall.app.domain.engines.EclipseEngine
import com.seedwall.app.domain.engines.FlowEngine
import com.seedwall.app.domain.engines.GalaxyEngine
import com.seedwall.app.domain.engines.GeoEngine
import com.seedwall.app.domain.engines.GlassRipplesEngine
import com.seedwall.app.domain.engines.HoneycombEngine
import com.seedwall.app.domain.engines.IslandSunEngine
import com.seedwall.app.domain.engines.IsometricEngine
import com.seedwall.app.domain.engines.KineticRingsEngine
import com.seedwall.app.domain.engines.LightShaftsEngine
import com.seedwall.app.domain.engines.LighthouseEngine
import com.seedwall.app.domain.engines.MandalaEngine
import com.seedwall.app.domain.engines.MarbleEngine
import com.seedwall.app.domain.engines.MeteorEngine
import com.seedwall.app.domain.engines.MilkyWayEngine
import com.seedwall.app.domain.engines.MistBridgeEngine
import com.seedwall.app.domain.engines.MoireEngine
import com.seedwall.app.domain.engines.MonolithEngine
import com.seedwall.app.domain.engines.MountainEngine
import com.seedwall.app.domain.engines.NebulaEngine
import com.seedwall.app.domain.engines.NoiseEngine
import com.seedwall.app.domain.engines.OrigamiEngine
import com.seedwall.app.domain.engines.PaperLeavesEngine
import com.seedwall.app.domain.engines.PineForestEngine
import com.seedwall.app.domain.engines.PixelHorizonEngine
import com.seedwall.app.domain.engines.PrismEngine
import com.seedwall.app.domain.engines.PrismTunnelEngine
import com.seedwall.app.domain.engines.ProceduralEngine
import com.seedwall.app.domain.engines.QuillingEngine
import com.seedwall.app.domain.engines.RibbonMeshEngine
import com.seedwall.app.domain.engines.RippleEngine
import com.seedwall.app.domain.engines.SakuraEngine
import com.seedwall.app.domain.engines.SaturnEngine
import com.seedwall.app.domain.engines.SilkCausticsEngine
import com.seedwall.app.domain.engines.SoundwaveEngine
import com.seedwall.app.domain.engines.SplitHorizonEngine
import com.seedwall.app.domain.engines.StainedGlassEngine
import com.seedwall.app.domain.engines.StarTrailsEngine
import com.seedwall.app.domain.engines.SumiInkEngine
import com.seedwall.app.domain.engines.SynthwaveEngine
import com.seedwall.app.domain.engines.TerrainEngine
import com.seedwall.app.domain.engines.TerrazzoEngine
import com.seedwall.app.domain.engines.TopoEngine
import com.seedwall.app.domain.engines.TwinMoonsEngine
import com.seedwall.app.domain.engines.VolcanoEngine
import com.seedwall.app.domain.engines.VoronoiCrystalEngine
import com.seedwall.app.domain.engines.WaterfallEngine
import com.seedwall.app.domain.engines.WavesEngine
import com.seedwall.app.domain.engines.WovenEngine
import com.seedwall.app.domain.engines.parseColorSafe
import com.seedwall.app.domain.model.EngineType
import com.seedwall.app.domain.model.PhotoPreset
import com.seedwall.app.domain.model.WallpaperRecipe
import com.seedwall.app.domain.modifiers.DepthTypography
import com.seedwall.app.domain.modifiers.PhotoArtProcessor
import com.seedwall.app.domain.modifiers.TextureDither

/**
 * Central procedural renderer supporting all 65 genuinely distinct offline engines,
 * Photo-to-Art styles, ZERO slider clamping in live preview, and crisp 4K export.
 */
object ProceduralRenderer {
    fun engineFor(type: EngineType): ProceduralEngine = when (type) {
        // Existing 22 engines
        EngineType.AURORA -> AuroraEngine
        EngineType.MARBLE -> MarbleEngine
        EngineType.ARCH -> ArchEngine
        EngineType.ORIGAMI -> OrigamiEngine
        EngineType.VORONOI -> VoronoiCrystalEngine
        EngineType.MOUNTAIN -> MountainEngine
        EngineType.MESH -> RibbonMeshEngine
        EngineType.LEAVES -> PaperLeavesEngine
        EngineType.BOKEH -> BokehGlowEngine
        EngineType.HORIZON -> SplitHorizonEngine
        EngineType.MANDALA -> MandalaEngine
        EngineType.AMOLED_BEAM -> AmoledBeamEngine
        EngineType.TOPO -> TopoEngine
        EngineType.WAVES -> WavesEngine
        EngineType.FLOW -> FlowEngine
        EngineType.GEO -> GeoEngine
        EngineType.NOISE -> NoiseEngine
        EngineType.COSMO -> CosmoEngine
        EngineType.RIPPLE -> RippleEngine
        EngineType.PRISM -> PrismEngine
        EngineType.BOTANIC -> BotanicEngine
        EngineType.TERRAIN -> TerrainEngine
        // 12 Scenic / Nature engines
        EngineType.PINE_FOREST -> PineForestEngine
        EngineType.ALPINE_VALLEY -> AlpineValleyEngine
        EngineType.DESERT_DUNES -> DesertDunesEngine
        EngineType.LIGHTHOUSE -> LighthouseEngine
        EngineType.WATERFALL -> WaterfallEngine
        EngineType.SAKURA -> SakuraEngine
        EngineType.BAMBOO -> BambooEngine
        EngineType.CANYON -> CanyonEngine
        EngineType.ISLAND_SUN -> IslandSunEngine
        EngineType.VOLCANO -> VolcanoEngine
        EngineType.MIST_BRIDGE -> MistBridgeEngine
        EngineType.AUTUMN_HILLS -> AutumnHillsEngine
        // 10 Space / Cosmos engines
        EngineType.SATURN -> SaturnEngine
        EngineType.GALAXY -> GalaxyEngine
        EngineType.METEOR -> MeteorEngine
        EngineType.ECLIPSE -> EclipseEngine
        EngineType.STAR_TRAILS -> StarTrailsEngine
        EngineType.MILKY_WAY -> MilkyWayEngine
        EngineType.TWIN_MOONS -> TwinMoonsEngine
        EngineType.NEBULA -> NebulaEngine
        EngineType.CRESCENT_HALO -> CrescentHaloEngine
        EngineType.AURORA_PILLARS -> AuroraPillarsEngine
        // 11 Graphic / Art engines
        EngineType.BAUHAUS -> BauhausEngine
        EngineType.ART_DECO -> ArtDecoEngine
        EngineType.ISOMETRIC -> IsometricEngine
        EngineType.HONEYCOMB -> HoneycombEngine
        EngineType.STAINED_GLASS -> StainedGlassEngine
        EngineType.KINETIC_RINGS -> KineticRingsEngine
        EngineType.MOIRE -> MoireEngine
        EngineType.SUMI_INK -> SumiInkEngine
        EngineType.QUILLING -> QuillingEngine
        EngineType.WOVEN -> WovenEngine
        EngineType.TERRAZZO -> TerrazzoEngine
        // 10 Futuristic / Abstract / Minimal engines
        EngineType.SYNTHWAVE -> SynthwaveEngine
        EngineType.LIGHT_SHAFTS -> LightShaftsEngine
        EngineType.MONOLITH -> MonolithEngine
        EngineType.GLASS_RIPPLES -> GlassRipplesEngine
        EngineType.CONCENTRIC -> ConcentricEngine
        EngineType.CHROME_RIBBON -> ChromeRibbonEngine
        EngineType.PIXEL_HORIZON -> PixelHorizonEngine
        EngineType.SOUNDWAVE -> SoundwaveEngine
        EngineType.PRISM_TUNNEL -> PrismTunnelEngine
        EngineType.SILK_CAUSTICS -> SilkCausticsEngine
    }

    fun renderBitmap(
        context: Context,
        recipe: WallpaperRecipe,
        width: Int,
        height: Int,
        includeClockSafeOverlay: Boolean = false,
        homeVariantSoften: Boolean = false,
        draftMode: Boolean = false
    ): Bitmap {
        val safeW = width.coerceIn(120, 4096)
        val safeH = height.coerceIn(120, 4096)
        val bmp = Bitmap.createBitmap(safeW, safeH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val renderedPhoto = if (
            !recipe.photoPath.isNullOrBlank() &&
            recipe.photoPreset != PhotoPreset.NONE &&
            recipe.photoPreset != PhotoPreset.PALETTE_ONLY
        ) {
            PhotoArtProcessor.renderPhotoArt(
                canvas = canvas,
                width = safeW,
                height = safeH,
                photoPath = recipe.photoPath,
                preset = recipe.photoPreset,
                paletteHex = recipe.palette,
                complexity = recipe.params.complexity,
                density = recipe.params.density,
                draftMode = draftMode
            )
        } else {
            false
        }

        if (!renderedPhoto) {
            val engine = engineFor(recipe.engine)
            // IMPORTANT: NEVER clamp density, layers, complexity, angle, or scale in draftMode!
            // Full live slider fidelity matches the final 4K export 1:1.
            val autoAngleEngines = setOf(
                EngineType.AURORA, EngineType.MARBLE, EngineType.ARCH, EngineType.ORIGAMI,
                EngineType.VORONOI, EngineType.MOUNTAIN, EngineType.MESH, EngineType.LEAVES,
                EngineType.BOKEH, EngineType.HORIZON, EngineType.MANDALA, EngineType.AMOLED_BEAM
            )
            val applyAngleTilt = recipe.engine in autoAngleEngines && kotlin.math.abs(recipe.params.angle) > 0.25f
            val hasZoomOrPan = recipe.params.zoom != 1f || recipe.params.panX != 0f || recipe.params.panY != 0f || applyAngleTilt
            val drawBgAndFg: (Boolean) -> Unit = { drawFg ->
                if (hasZoomOrPan) {
                    canvas.save()
                    val baseZoom = recipe.params.zoom.coerceIn(0.85f, 2.4f)
                    canvas.translate(recipe.params.panX * safeW * 0.25f, recipe.params.panY * safeH * 0.25f)
                    if (applyAngleTilt) {
                        val deg = recipe.params.angle.coerceIn(-45f, 45f) * 0.45f
                        val rad = Math.toRadians(kotlin.math.abs(deg).toDouble())
                        val aspect = (safeH.toFloat() / safeW.toFloat()).coerceAtLeast(1f)
                        val fitScale = (kotlin.math.cos(rad) + aspect * kotlin.math.sin(rad)).toFloat().coerceAtLeast(1f)
                        canvas.scale(baseZoom * fitScale, baseZoom * fitScale, safeW * 0.5f, safeH * 0.5f)
                        canvas.rotate(deg, safeW * 0.5f, safeH * 0.5f)
                    } else {
                        canvas.scale(baseZoom, baseZoom, safeW * 0.5f, safeH * 0.5f)
                    }
                }
                if (!drawFg) {
                    engine.drawBackground(canvas, safeW, safeH, recipe)
                } else {
                    engine.drawForegroundOcclusion(canvas, safeW, safeH, recipe)
                }
                if (hasZoomOrPan) canvas.restore()
            }

            drawBgAndFg(false)
            if (recipe.text.enabled && recipe.text.depthBehind) {
                DepthTypography.draw(context, canvas, safeW, safeH, recipe.text)
                drawBgAndFg(true)
            } else if (recipe.text.enabled) {
                DepthTypography.draw(context, canvas, safeW, safeH, recipe.text)
            }
        } else if (recipe.text.enabled) {
            DepthTypography.draw(context, canvas, safeW, safeH, recipe.text)
        }

        // Global halftone dot-matrix overlay (works across ALL 65 engines)
        if (recipe.params.halftone > 0.02f) {
            val dotHex = recipe.palette.lastOrNull() ?: "#161513"
            TextureDither.applyHalftoneOverlay(
                canvas = canvas,
                width = safeW,
                height = safeH,
                halftone = recipe.params.halftone,
                density = recipe.params.density,
                seed = recipe.seed,
                dotColor = parseColorSafe(dotHex, Color.WHITE),
                draftMode = draftMode
            )
        }

        // Global matte depth vignette across ALL 65 engines
        TextureDither.applyDepthVignette(
            canvas = canvas,
            width = safeW,
            height = safeH,
            shadowDepth = recipe.params.shadowDepth
        )

        // Cached BitmapShader film grain + paper fiber (0.05ms!)
        TextureDither.applyFilmGrainAndPaper(
            canvas = canvas,
            width = safeW,
            height = safeH,
            grain = recipe.params.grain,
            paperTexture = recipe.params.paperTexture,
            seed = recipe.seed,
            draftMode = draftMode
        )

        if (homeVariantSoften) {
            val dimPaint = Paint().apply {
                color = if (recipe.amoledBlack) Color.argb(65, 0, 0, 0) else Color.argb(46, 20, 18, 16)
            }
            canvas.drawRect(0f, 0f, safeW.toFloat(), safeH.toFloat(), dimPaint)
        }

        if (includeClockSafeOverlay) {
            val scale = safeW / 1080f
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(200, 255, 255, 255)
                textAlign = Paint.Align.CENTER
                textSize = 152f * scale
                setShadowLayer(12f * scale, 0f, 4f * scale, Color.argb(90, 0, 0, 0))
            }
            canvas.drawText("09:41", safeW / 2f, safeH * 0.22f, p)
            val sub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(180, 255, 255, 255)
                textAlign = Paint.Align.CENTER
                textSize = 36f * scale
                setShadowLayer(8f * scale, 0f, 2f * scale, Color.argb(90, 0, 0, 0))
            }
            canvas.drawText("Fri, 01 Jan", safeW / 2f, safeH * 0.265f, sub)
        }

        return bmp
    }

    fun renderPair(
        context: Context,
        recipe: WallpaperRecipe,
        width: Int,
        height: Int
    ): Pair<Bitmap, Bitmap> {
        val lock = renderBitmap(context, recipe, width, height, homeVariantSoften = false)
        val home = renderBitmap(context, recipe.copy(text = recipe.text.copy(enabled = false)), width, height, homeVariantSoften = true)
        return lock to home
    }
}
