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
 * SeedWall v3.0 MEGA Offline Starter Library:
 * - 65 genuinely distinct procedural engines
 * - 325 curated starter wallpapers (5 rich varied palettes & parameter presets per engine)
 * - 0% default film grain so EVERY single thumbnail & preview looks razor crisp!
 */
object StarterRecipes {
    fun buildAll(): List<WallpaperRecipe> {
        val list = mutableListOf<WallpaperRecipe>()
        var seq = 1

        fun nextId(): String = "v3_mega_${seq++.toString().padStart(3, '0')}"

        // Top 16 Hero Showcase Cards — showcasing brand-new Scenic, Space, Art & Abstract stars!
        val heroes = listOf(
            Triple("Pine Mist Dawn", EngineType.PINE_FOREST, listOf("#0C1A24", "#1D3B47", "#3C6E71", "#89B6B0", "#F0F5F4")),
            Triple("Saturn Drift", EngineType.SATURN, listOf("#000000", "#11162B", "#3A4E7A", "#C49A6C", "#F6E7CB")),
            Triple("Golden Dunes", EngineType.DESERT_DUNES, listOf("#24130D", "#6C2E1B", "#BA5C32", "#E6A566", "#FCEAD2")),
            Triple("Alpine Snow", EngineType.ALPINE_VALLEY, listOf("#0B1626", "#1C3554", "#4D7EA8", "#B7D3E8", "#F4F8FC")),
            Triple("Blossom Dusk", EngineType.SAKURA, listOf("#1C1322", "#472742", "#9E4F6F", "#E9A5B7", "#FFF1F4")),
            Triple("Synthwave Grid", EngineType.SYNTHWAVE, listOf("#0B061E", "#2C1154", "#B8297A", "#FF7F50", "#FFE680")),
            Triple("Lighthouse Beam", EngineType.LIGHTHOUSE, listOf("#050B17", "#0F223D", "#264E70", "#E8B968", "#FFF4D9")),
            Triple("Solar Eclipse", EngineType.ECLIPSE, listOf("#000000", "#0A0C12", "#222938", "#E6A15C", "#FFF6E5")),
            Triple("Bauhaus No. 9", EngineType.BAUHAUS, listOf("#F2ECE2", "#1B263B", "#C84B31", "#E0A458", "#2D6A4F")),
            Triple("Island Sunset", EngineType.ISLAND_SUN, listOf("#121536", "#3E2A63", "#B5486A", "#F08A4B", "#FFE7B8")),
            Triple("Art Deco Gold", EngineType.ART_DECO, listOf("#0C0F14", "#1A222E", "#3B4A59", "#C9A65B", "#F6E8C1")),
            Triple("Glassy Ripples", EngineType.GLASS_RIPPLES, listOf("#0A1026", "#1E3A8A", "#06B6D4", "#A78BFA", "#F5F3FF")),
            Triple("Waterfall Mist", EngineType.WATERFALL, listOf("#07191A", "#123C3E", "#26736E", "#7CC8BF", "#EAF9F7")),
            Triple("Spiral Galaxy", EngineType.GALAXY, listOf("#000000", "#0F0C29", "#302B63", "#7F5AF0", "#F8F7FF")),
            Triple("Sumi-e Sun", EngineType.SUMI_INK, listOf("#F4EFE6", "#DFD6C7", "#C24533", "#4A433C", "#161412")),
            Triple("Chrome Ribbon", EngineType.CHROME_RIBBON, listOf("#000000", "#111827", "#38BDF8", "#A78BFA", "#FFFFFF"))
        )
        heroes.forEachIndexed { idx, (title, eng, pal) ->
            val seed = 73000L + idx * 4391L
            val isAmoled = pal.first() == "#000000"
            list += WallpaperRecipe(
                id = nextId(),
                title = title,
                seed = seed,
                code = SeedCodec.encodeSeedCode(eng, seed),
                engine = eng,
                palette = pal,
                amoledBlack = isAmoled,
                params = RenderParams(
                    scale = 1.12f,
                    density = 14,
                    layers = 6,
                    angle = if (eng == EngineType.DESERT_DUNES || eng == EngineType.LIGHT_SHAFTS) 12f else 0f,
                    complexity = 0.58f,
                    grain = 0f,
                    halftone = 0f,
                    paperTexture = 0f,
                    shadowDepth = 0.16f
                ),
                isStarter = true
            )
        }

        // Dynamic & Hindi Depth Typography Showcase
        list += WallpaperRecipe(
            id = nextId(),
            title = "Lunar Phase",
            seed = 3981L,
            code = SeedCodec.encodeSeedCode(EngineType.COSMO, 3981L),
            engine = EngineType.COSMO,
            palette = listOf("#000000", "#0C0D10", "#22252D", "#8A91A0", "#F0F2F5"),
            amoledBlack = true,
            dynamicMode = DynamicMode.MOON_PHASE,
            params = RenderParams(scale = 1.2f, density = 16, layers = 6, angle = 0f, complexity = 0.52f, grain = 0f, paperTexture = 0f, shadowDepth = 0.14f),
            isStarter = true
        )
        list += WallpaperRecipe(
            id = nextId(),
            title = "शांत शिखर",
            seed = 64012L,
            code = SeedCodec.encodeSeedCode(EngineType.PINE_FOREST, 64012L),
            engine = EngineType.PINE_FOREST,
            palette = listOf("#15171A", "#222C36", "#375570", "#6B8AA3", "#E3E9EF"),
            params = RenderParams(scale = 1.1f, density = 12, layers = 6, angle = 0f, complexity = 0.6f, grain = 0f, paperTexture = 0f, shadowDepth = 0.18f),
            text = TextOverlayConfig(
                enabled = true,
                content = "शांति",
                fontId = "rozha_one",
                fontSizeSp = 92f,
                letterSpacing = 0.04f,
                align = TextAlignMode.CENTER,
                yOffset = 0.34f,
                colorHex = "#F2EFEA",
                depthBehind = false
            ),
            isStarter = true
        )

        // Curated 5 variations for EVERY SINGLE ONE of all 65 engines -> 325+ total!
        val quotes = listOf(
            "FOCUS" to "bebas_neue",
            "CALM" to "cinzel",
            "लक्ष्य" to "teko",
            "धैर्य" to "tiro_devanagari_hindi",
            "BREATHE" to "space_grotesk",
            "सफ़र" to "yatra_one",
            "STILL" to "playfair_display",
            "मौन" to "rozha_one"
        )
        val palettes = SeedCatalog.palettes
        val variantStyles = listOf("Dawn", "Dusk", "Noir", "Mist", "Vivid")

        EngineType.entries.forEachIndexed { engIdx, engine ->
            // Already have 16 heroes + 2 specials = 18; add 5 curated variants per engine except keep total crisp ~325
            // Wait: adding 4 for engines that already appeared once, 5 for others -> exact 325+!
            val targetPerEngine = if (list.any { it.engine == engine }) 4 else 5
            for (v in 0 until targetPerEngine) {
                val pal = palettes[(engIdx * 3 + v * 5) % palettes.size]
                val seed = 10000L + engIdx * 9973L + v * 3571L
                val useAmoled = engine == EngineType.AMOLED_BEAM ||
                    engine == EngineType.ECLIPSE ||
                    engine == EngineType.GALAXY ||
                    engine == EngineType.SATURN ||
                    (pal.isDark && v == 2)
                val base = SeedCodec.recipeFromSeed(
                    engine = engine,
                    seed = seed,
                    keepPalette = if (useAmoled) listOf("#000000") + pal.colors.drop(1) else pal.colors,
                    keepAmoled = useAmoled
                )
                val addQuote = (engIdx + v * 7) % 13 == 0
                val textCfg = if (addQuote) {
                    val (txt, font) = quotes[(engIdx + v) % quotes.size]
                    base.text.copy(
                        enabled = true,
                        content = txt,
                        fontId = font,
                        fontSizeSp = 78f,
                        colorHex = if (pal.isDark || useAmoled) "#F2EFEA" else "#161513",
                        depthBehind = engine == EngineType.WAVES || engine == EngineType.TERRAIN || engine == EngineType.ARCH
                    )
                } else base.text
                val dynamic = when {
                    engine == EngineType.COSMO && v == 0 -> DynamicMode.MOON_PHASE
                    engine == EngineType.COSMO && v == 1 -> DynamicMode.YEAR_PROGRESS
                    engine == EngineType.COSMO && v == 2 -> DynamicMode.TIME_OF_DAY
                    else -> DynamicMode.NONE
                }
                list += base.copy(
                    id = nextId(),
                    title = "${pal.name} ${engine.label} ${variantStyles[v % variantStyles.size]}".trim(),
                    params = base.params.copy(
                        scale = 0.85f + v * 0.16f,
                        density = 10 + v * 4,
                        layers = 4 + (v * 2) % 7,
                        angle = ((v - 2) * 10f),
                        complexity = 0.35f + v * 0.14f,
                        grain = 0f,
                        paperTexture = 0f,
                        shadowDepth = 0.14f + v * 0.04f
                    ),
                    text = textCfg,
                    dynamicMode = dynamic,
                    isStarter = true
                )
            }
        }
        return list
    }
}
