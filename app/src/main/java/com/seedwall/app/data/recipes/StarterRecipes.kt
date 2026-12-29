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
 * 120 curated lightweight offline starter recipes spanning ALL 10 distinct engines
 * and 20 rich matte palettes (~60 KB JSON total — zero APK bloat!).
 */
object StarterRecipes {
    fun buildAll(): List<WallpaperRecipe> {
        val list = mutableListOf<WallpaperRecipe>()

        // Hero curated 10 (one showcase card from each of the 10 distinct engines!)
        list += WallpaperRecipe(
            id = "starter_001",
            title = "Warm Dunes",
            seed = 42188L,
            code = "WAVE-4A2C",
            engine = EngineType.WAVES,
            palette = listOf("#F2EAE0", "#E4D3BE", "#D2B697", "#BC9976", "#8A6D50"),
            params = RenderParams(scale = 1.25f, density = 12, layers = 6, angle = 6f, complexity = 0.55f, grain = 0.16f, paperTexture = 0.18f, shadowDepth = 0.42f),
            isStarter = true
        )
        list += WallpaperRecipe(
            id = "starter_002",
            title = "Obsidian Contour",
            seed = 84210L,
            code = "TOPO-84F2",
            engine = EngineType.TOPO,
            palette = listOf("#111110", "#191918", "#2E2E2B", "#4C4A44", "#847F77"),
            amoledBlack = true,
            params = RenderParams(scale = 1.45f, density = 18, layers = 7, angle = 14f, complexity = 0.65f, grain = 0.2f, paperTexture = 0.1f, shadowDepth = 0.25f),
            isStarter = true
        )
        list += WallpaperRecipe(
            id = "starter_003",
            title = "Nordic Peaks",
            seed = 31902L,
            code = "TERR-31N9",
            engine = EngineType.TERRAIN,
            palette = listOf("#DCE3E8", "#B2C2CE", "#7B93A7", "#486175", "#1D2C3A"),
            params = RenderParams(scale = 1.1f, density = 14, layers = 6, angle = 0f, complexity = 0.55f, grain = 0.14f, paperTexture = 0.12f, shadowDepth = 0.3f),
            isStarter = true
        )
        list += WallpaperRecipe(
            id = "starter_004",
            title = "Gallery Botanical",
            seed = 50741L,
            code = "BOTN-50B4",
            engine = EngineType.BOTANIC,
            palette = listOf("#F4F3EB", "#DCE0C8", "#A5B083", "#606E4B", "#23291E"),
            params = RenderParams(scale = 1.0f, density = 18, layers = 4, angle = 0f, complexity = 0.55f, grain = 0.14f, paperTexture = 0.22f, shadowDepth = 0.15f),
            isStarter = true
        )
        list += WallpaperRecipe(
            id = "starter_005",
            title = "Sunlit Prism",
            seed = 66120L,
            code = "PRSM-66P1",
            engine = EngineType.PRISM,
            palette = listOf("#F7ECE0", "#E8C39E", "#D68252", "#9A422B", "#2F1B1A"),
            params = RenderParams(scale = 1.05f, density = 15, layers = 6, angle = 14f, complexity = 0.6f, grain = 0.16f, paperTexture = 0.15f, shadowDepth = 0.28f),
            isStarter = true
        )
        list += WallpaperRecipe(
            id = "starter_006",
            title = "Zen Ripple",
            seed = 72804L,
            code = "RIPL-72Z8",
            engine = EngineType.RIPPLE,
            palette = listOf("#0E1216", "#1A222B", "#314252", "#6A8296", "#CBD6DF"),
            amoledBlack = true,
            params = RenderParams(scale = 1.15f, density = 18, layers = 3, angle = 0f, complexity = 0.68f, grain = 0.12f, paperTexture = 0.05f, shadowDepth = 0.2f),
            isStarter = true
        )
        list += WallpaperRecipe(
            id = "starter_007",
            title = "Slate Current",
            seed = 19402L,
            code = "FLOW-19D0",
            engine = EngineType.FLOW,
            palette = listOf("#ECE6DA", "#C9D4DC", "#6D8AA1", "#415F78", "#203344"),
            params = RenderParams(scale = 1.3f, density = 18, layers = 5, angle = 22f, complexity = 0.62f, grain = 0.14f, paperTexture = 0.16f, shadowDepth = 0.26f),
            isStarter = true
        )
        list += WallpaperRecipe(
            id = "starter_008",
            title = "Bauhaus Arch",
            seed = 77315L,
            code = "GEO0-7C51",
            engine = EngineType.GEO,
            palette = listOf("#F1E9DF", "#D9A98C", "#B85C43", "#383430", "#1D1B19"),
            params = RenderParams(scale = 1.1f, density = 10, layers = 5, angle = 0f, complexity = 0.45f, grain = 0.18f, paperTexture = 0.22f, shadowDepth = 0.18f),
            isStarter = true
        )
        list += WallpaperRecipe(
            id = "starter_009",
            title = "Lunar Phase",
            seed = 3981L,
            code = "COSM-03E9",
            engine = EngineType.COSMO,
            palette = listOf("#000000", "#0C0D10", "#22252D", "#8A91A0", "#F0F2F5"),
            amoledBlack = true,
            dynamicMode = DynamicMode.MOON_PHASE,
            params = RenderParams(scale = 1.2f, density = 16, layers = 5, angle = 0f, complexity = 0.52f, grain = 0.12f, paperTexture = 0.04f, shadowDepth = 0.2f),
            isStarter = true
        )
        list += WallpaperRecipe(
            id = "starter_010",
            title = "Sage Grain",
            seed = 55188L,
            code = "NOIS-55B8",
            engine = EngineType.NOISE,
            palette = listOf("#E5E8E0", "#C8D0C1", "#A3B09B", "#73826D", "#3A4437"),
            params = RenderParams(scale = 1.5f, density = 12, layers = 5, angle = -12f, complexity = 0.48f, grain = 0.28f, halftone = 0.0f, paperTexture = 0.24f, shadowDepth = 0.22f),
            isStarter = true
        )

        // Hero Depth-Layer Text & Dynamic Showcase Recipes
        list += WallpaperRecipe(
            id = "starter_011",
            title = "Still Dunes",
            seed = 90241L,
            code = "WAVE-9K2M",
            engine = EngineType.WAVES,
            palette = listOf("#F0E6DA", "#DFC6AD", "#C78E67", "#8B4E35", "#241E1B"),
            params = RenderParams(scale = 1.3f, density = 11, layers = 6, angle = 8f, complexity = 0.58f, grain = 0.18f, paperTexture = 0.15f, shadowDepth = 0.42f),
            text = TextOverlayConfig(enabled = true, content = "STILL", fontId = "playfair_display", fontSizeSp = 84f, letterSpacing = 0.08f, align = TextAlignMode.CENTER, yOffset = 0.38f, colorHex = "#1D1916", depthBehind = true),
            isStarter = true
        )
        list += WallpaperRecipe(
            id = "starter_012",
            title = "शांति पर्वत",
            seed = 64012L,
            code = "TERR-6H1N",
            engine = EngineType.TERRAIN,
            palette = listOf("#15171A", "#222C36", "#375570", "#6B8AA3", "#E3E9EF"),
            params = RenderParams(scale = 1.1f, density = 12, layers = 6, angle = 0f, complexity = 0.6f, grain = 0.18f, paperTexture = 0.12f, shadowDepth = 0.38f),
            text = TextOverlayConfig(enabled = true, content = "शांति", fontId = "rozha_one", fontSizeSp = 96f, letterSpacing = 0.04f, align = TextAlignMode.CENTER, yOffset = 0.40f, colorHex = "#F2EFEA", depthBehind = true),
            isStarter = true
        )
        list += WallpaperRecipe(
            id = "starter_013",
            title = "Year 365 Dots",
            seed = 36500L,
            code = "COSM-Y365",
            engine = EngineType.COSMO,
            palette = listOf("#000000", "#111214", "#2B2D32", "#6A707A", "#F2EFEA"),
            amoledBlack = true,
            dynamicMode = DynamicMode.YEAR_PROGRESS,
            params = RenderParams(scale = 1.0f, density = 15, layers = 4, angle = 0f, complexity = 0.5f, grain = 0.08f, paperTexture = 0.04f, shadowDepth = 0.15f),
            isStarter = true
        )
        list += WallpaperRecipe(
            id = "starter_014",
            title = "Day Cycle Horizon",
            seed = 12024L,
            code = "COSM-DAY1",
            engine = EngineType.COSMO,
            palette = listOf("#11131A", "#243142", "#5D7590", "#C7A688", "#F1E3CE"),
            dynamicMode = DynamicMode.TIME_OF_DAY,
            params = RenderParams(scale = 1.15f, density = 14, layers = 5, angle = 0f, complexity = 0.55f, grain = 0.16f, paperTexture = 0.12f, shadowDepth = 0.25f),
            isStarter = true
        )
        list += WallpaperRecipe(
            id = "starter_015",
            title = "सुकून (Hindi)",
            seed = 51092L,
            code = "GEO0-H1ND",
            engine = EngineType.GEO,
            palette = listOf("#EFE7D6", "#D9B97E", "#B6823F", "#4B3A2A", "#1E1915"),
            params = RenderParams(scale = 1.05f, density = 10, layers = 5, angle = 0f, complexity = 0.48f, grain = 0.18f, paperTexture = 0.2f, shadowDepth = 0.2f),
            text = TextOverlayConfig(enabled = true, content = "सुकून", fontId = "eczar", fontSizeSp = 82f, letterSpacing = 0.04f, align = TextAlignMode.CENTER, yOffset = 0.31f, colorHex = "#1E1915", depthBehind = false),
            isStarter = true
        )
        list += WallpaperRecipe(
            id = "starter_016",
            title = "Halftone Dot Study",
            seed = 88412L,
            code = "NOIS-H4LF",
            engine = EngineType.NOISE,
            palette = listOf("#161513", "#252420", "#4A4741", "#9C968B", "#F2EFEA"),
            amoledBlack = true,
            params = RenderParams(scale = 1.4f, density = 20, layers = 5, angle = 15f, complexity = 0.65f, grain = 0.2f, halftone = 0.65f, paperTexture = 0.15f, shadowDepth = 0.25f),
            isStarter = true
        )

        // Generate 104 more richly varied recipes across ALL 10 engines & 20 palettes (total 120!)
        val engines = EngineType.entries
        val quotes = listOf(
            "FOCUS" to "bebas_neue",
            "CALM" to "cinzel",
            "लक्ष्य" to "teko",
            "धैर्य" to "tiro_devanagari_hindi",
            "BREATHE" to "space_grotesk",
            "सफ़र" to "yatra_one",
            "HORIZON" to "outfit",
            "मौन" to "gotu"
        )
        for (i in 17..120) {
            val engine = engines[(i - 1) % engines.size]
            val pal = SeedCatalog.palettes[(i * 7 + engine.ordinal * 3) % SeedCatalog.palettes.size]
            val seed = (i * 7919L + engine.ordinal * 4999L + 313L)
            val useAmoled = pal.isDark && i % 3 == 0
            val base = SeedCodec.recipeFromSeed(
                engine = engine,
                seed = seed,
                keepPalette = if (useAmoled) listOf("#000000") + pal.colors.drop(1) else pal.colors,
                keepAmoled = useAmoled
            )
            val withText = if (i % 10 == 0) {
                val (txt, font) = quotes[(i / 10) % quotes.size]
                val ink = if (pal.isDark || useAmoled) "#F2EFEA" else "#161513"
                base.text.copy(
                    enabled = true,
                    content = txt,
                    fontId = font,
                    fontSizeSp = 78f,
                    colorHex = ink,
                    depthBehind = engine == EngineType.WAVES || engine == EngineType.TERRAIN || engine == EngineType.PRISM
                )
            } else base.text
            val dynamic = when {
                engine == EngineType.COSMO && i % 3 == 0 -> DynamicMode.MOON_PHASE
                engine == EngineType.COSMO && i % 3 == 1 -> DynamicMode.YEAR_PROGRESS
                engine == EngineType.COSMO && i % 3 == 2 -> DynamicMode.TIME_OF_DAY
                else -> DynamicMode.NONE
            }
            val halftoneBoost = if (i % 14 == 0) 0.45f else base.params.halftone
            list += base.copy(
                id = "starter_${i.toString().padStart(3, '0')}",
                title = "${pal.name} ${engine.label}",
                params = base.params.copy(halftone = halftoneBoost),
                text = withText,
                dynamicMode = dynamic,
                isStarter = true
            )
        }
        return list
    }
}
