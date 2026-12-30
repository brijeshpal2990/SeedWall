package com.seedwall.app.data.recipes

import com.seedwall.app.domain.model.DynamicMode
import com.seedwall.app.domain.model.EngineType
import com.seedwall.app.domain.model.RenderParams
import com.seedwall.app.domain.model.TextAlignMode
import com.seedwall.app.domain.model.TextOverlayConfig
import com.seedwall.app.domain.model.WallpaperRecipe
import com.seedwall.app.domain.seed.SeedCatalog
import com.seedwall.app.domain.seed.SeedCodec

/**
 * Curated SeedWall v2.0 offline starter library spanning ALL 22 engines
 * (12 brand-new v2.0 showcase designs at the top + 10 classic engines),
 * with 0% default film grain so every preview looks crystal sharp.
 */
object StarterRecipes {
    fun buildAll(): List<WallpaperRecipe> {
        val list = mutableListOf<WallpaperRecipe>()

        // Top 12 Hero Showcase Cards — one from EVERY brand-new v2.0 engine!
        val v2Heroes = listOf(
            Triple("v2_starter_001", "Aurora Silk", EngineType.AURORA) to listOf("#0B1020", "#1B3B6F", "#2EC4B6", "#A8F9FF", "#EEF8FF"),
            Triple("v2_starter_002", "Arch Sunlight", EngineType.ARCH) to listOf("#2D1D14", "#6C3D28", "#C96F4B", "#E7C5A8", "#F8ECE0"),
            Triple("v2_starter_003", "Fluid Marble", EngineType.MARBLE) to listOf("#1A0F1F", "#5E2B57", "#E06C75", "#F7C59F", "#FFF4EC"),
            Triple("v2_starter_004", "AMOLED Beam", EngineType.AMOLED_BEAM) to listOf("#000000", "#0A0C12", "#38BDF8", "#7DD3FC", "#E0F2FE"),
            Triple("v2_starter_005", "Misty Peaks", EngineType.MOUNTAIN) to listOf("#1B262C", "#0F4C75", "#3282B8", "#BBE1FA", "#F2F8FC"),
            Triple("v2_starter_006", "Split Horizon Sun", EngineType.HORIZON) to listOf("#101935", "#334E9B", "#E76F51", "#F4A261", "#FFE8C8"),
            Triple("v2_starter_007", "Origami Facets", EngineType.ORIGAMI) to listOf("#0E1C17", "#1E513F", "#52B788", "#95D5B2", "#D8F3DC"),
            Triple("v2_starter_008", "Ribbon Mesh", EngineType.MESH) to listOf("#06080F", "#121A2E", "#7EA3FF", "#C084FC", "#F3E8FF"),
            Triple("v2_starter_009", "Crystal Cells", EngineType.VORONOI) to listOf("#090C14", "#1C2541", "#5BC0BE", "#8BE9FD", "#F0E68C"),
            Triple("v2_starter_010", "Paper Leaves", EngineType.LEAVES) to listOf("#F5F9F4", "#C8DCC2", "#6A9E74", "#346B41", "#183620"),
            Triple("v2_starter_011", "Night Bokeh", EngineType.BOKEH) to listOf("#0A0814", "#24163D", "#E28BE0", "#FFB38A", "#FFF0E5"),
            Triple("v2_starter_012", "Mandala Star", EngineType.MANDALA) to listOf("#191213", "#361D22", "#BA5A52", "#E29578", "#F9EAE1")
        )
        v2Heroes.forEachIndexed { idx, (meta, pal) ->
            val (id, title, eng) = meta
            val seed = 41000L + idx * 3571L
            list += WallpaperRecipe(
                id = id,
                title = title,
                seed = seed,
                code = SeedCodec.encodeSeedCode(eng, seed),
                engine = eng,
                palette = pal,
                amoledBlack = eng == EngineType.AMOLED_BEAM,
                params = RenderParams(
                    scale = 1.15f,
                    density = 14,
                    layers = 5,
                    angle = 0f,
                    complexity = 0.56f,
                    grain = 0f,
                    halftone = 0f,
                    paperTexture = 0f,
                    shadowDepth = 0.16f
                ),
                isStarter = true
            )
        }

        // Dynamic & Hindi Depth Text Showcase
        list += WallpaperRecipe(
            id = "v2_starter_013",
            title = "Lunar Phase",
            seed = 3981L,
            code = "COSM-03E9",
            engine = EngineType.COSMO,
            palette = listOf("#000000", "#0C0D10", "#22252D", "#8A91A0", "#F0F2F5"),
            amoledBlack = true,
            dynamicMode = DynamicMode.MOON_PHASE,
            params = RenderParams(scale = 1.2f, density = 16, layers = 5, angle = 0f, complexity = 0.52f, grain = 0f, paperTexture = 0f, shadowDepth = 0.14f),
            isStarter = true
        )
        list += WallpaperRecipe(
            id = "v2_starter_014",
            title = "शांत शिखर",
            seed = 64012L,
            code = "PEAK-6H1N",
            engine = EngineType.MOUNTAIN,
            palette = listOf("#15171A", "#222C36", "#375570", "#6B8AA3", "#E3E9EF"),
            params = RenderParams(scale = 1.1f, density = 12, layers = 6, angle = 0f, complexity = 0.6f, grain = 0f, paperTexture = 0f, shadowDepth = 0.18f),
            text = TextOverlayConfig(enabled = true, content = "शांति", fontId = "rozha_one", fontSizeSp = 92f, letterSpacing = 0.04f, align = TextAlignMode.CENTER, yOffset = 0.36f, colorHex = "#F2EFEA", depthBehind = false),
            isStarter = true
        )

        // Curated variety across all 22 engines (total 88 crisp starter wallpapers!)
        val engines = EngineType.entries
        val quotes = listOf(
            "FOCUS" to "bebas_neue",
            "CALM" to "cinzel",
            "लक्ष्य" to "teko",
            "धैर्य" to "tiro_devanagari_hindi",
            "BREATHE" to "space_grotesk",
            "सफ़र" to "yatra_one"
        )
        for (i in 15..88) {
            val engine = engines[(i - 15) % engines.size]
            val pal = SeedCatalog.palettes[(i * 7 + engine.ordinal * 3) % SeedCatalog.palettes.size]
            val seed = (i * 7919L + engine.ordinal * 4999L + 713L)
            val useAmoled = engine == EngineType.AMOLED_BEAM || (pal.isDark && i % 4 == 0)
            val base = SeedCodec.recipeFromSeed(
                engine = engine,
                seed = seed,
                keepPalette = if (useAmoled) listOf("#000000") + pal.colors.drop(1) else pal.colors,
                keepAmoled = useAmoled
            )
            val withText = if (i % 12 == 0) {
                val (txt, font) = quotes[(i / 12) % quotes.size]
                val ink = if (pal.isDark || useAmoled) "#F2EFEA" else "#161513"
                base.text.copy(
                    enabled = true,
                    content = txt,
                    fontId = font,
                    fontSizeSp = 76f,
                    colorHex = ink,
                    depthBehind = engine == EngineType.WAVES || engine == EngineType.TERRAIN || engine == EngineType.ARCH
                )
            } else base.text
            val dynamic = when {
                engine == EngineType.COSMO && i % 3 == 0 -> DynamicMode.MOON_PHASE
                engine == EngineType.COSMO && i % 3 == 1 -> DynamicMode.YEAR_PROGRESS
                engine == EngineType.COSMO && i % 3 == 2 -> DynamicMode.TIME_OF_DAY
                else -> DynamicMode.NONE
            }
            list += base.copy(
                id = "v2_starter_${i.toString().padStart(3, '0')}",
                title = "${pal.name} ${engine.label}",
                params = base.params.copy(grain = 0f, paperTexture = 0f),
                text = withText,
                dynamicMode = dynamic,
                isStarter = true
            )
        }
        return list
    }
}
