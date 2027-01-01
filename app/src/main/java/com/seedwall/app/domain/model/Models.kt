package com.seedwall.app.domain.model

enum class EngineCategory(val label: String) {
    ALL("All"),
    NATURE("Nature"),
    SPACE("Space"),
    ART("Art"),
    ABSTRACT("Abstract"),
    MINIMAL("Minimal")
}

enum class EngineType(
    val prefix: String,
    val label: String,
    val category: EngineCategory = EngineCategory.ABSTRACT
) {
    // --- Existing 22 Engines (preserved for saved seed compatibility) ---
    AURORA("AURO", "Aurora", EngineCategory.SPACE),
    MARBLE("MRBL", "Marble", EngineCategory.ABSTRACT),
    ARCH("ARCH", "Arch", EngineCategory.MINIMAL),
    ORIGAMI("ORIG", "Origami", EngineCategory.ART),
    VORONOI("CRYS", "Crystal", EngineCategory.ART),
    MOUNTAIN("PEAK", "Peaks", EngineCategory.NATURE),
    MESH("MESH", "Mesh", EngineCategory.ABSTRACT),
    LEAVES("LEAF", "Leaves", EngineCategory.NATURE),
    BOKEH("BOKH", "Bokeh", EngineCategory.ABSTRACT),
    HORIZON("HRZN", "Horizon", EngineCategory.NATURE),
    MANDALA("MAND", "Mandala", EngineCategory.ART),
    AMOLED_BEAM("BEAM", "Beam", EngineCategory.MINIMAL),
    TOPO("TOPO", "Topo", EngineCategory.MINIMAL),
    WAVES("WAVE", "Waves", EngineCategory.NATURE),
    FLOW("FLOW", "Flow", EngineCategory.ABSTRACT),
    GEO("GEO0", "Geo", EngineCategory.ART),
    NOISE("NOIS", "Grain", EngineCategory.MINIMAL),
    COSMO("COSM", "Cosmo", EngineCategory.SPACE),
    RIPPLE("RIPL", "Ripple", EngineCategory.MINIMAL),
    PRISM("PRSM", "Prism", EngineCategory.ABSTRACT),
    BOTANIC("BOTN", "Botanic", EngineCategory.NATURE),
    TERRAIN("TERR", "Terrain", EngineCategory.NATURE),

    // --- 12 Scenic / Nature Engines ---
    PINE_FOREST("PINE", "Pine Mist", EngineCategory.NATURE),
    ALPINE_VALLEY("ALPN", "Snow Valley", EngineCategory.NATURE),
    DESERT_DUNES("DUNE", "Sand Dunes", EngineCategory.NATURE),
    LIGHTHOUSE("LTHS", "Lighthouse", EngineCategory.NATURE),
    WATERFALL("FALL", "Waterfall", EngineCategory.NATURE),
    SAKURA("SAKR", "Blossom", EngineCategory.NATURE),
    BAMBOO("BMB0", "Bamboo", EngineCategory.NATURE),
    CANYON("CANY", "Canyon", EngineCategory.NATURE),
    ISLAND_SUN("ISLD", "Island Sun", EngineCategory.NATURE),
    VOLCANO("VOLC", "Volcano", EngineCategory.NATURE),
    MIST_BRIDGE("BRDG", "Mist Bridge", EngineCategory.NATURE),
    AUTUMN_HILLS("ATMN", "Autumn Hills", EngineCategory.NATURE),

    // --- 10 Space / Cosmos Engines ---
    SATURN("STRN", "Saturn", EngineCategory.SPACE),
    GALAXY("GLXY", "Galaxy", EngineCategory.SPACE),
    METEOR("MTOR", "Meteors", EngineCategory.SPACE),
    ECLIPSE("ECLP", "Eclipse", EngineCategory.SPACE),
    STAR_TRAILS("TRLS", "Star Trails", EngineCategory.SPACE),
    MILKY_WAY("MLKY", "Milky Way", EngineCategory.SPACE),
    TWIN_MOONS("TWMN", "Twin Moons", EngineCategory.SPACE),
    NEBULA("NEBL", "Nebula", EngineCategory.SPACE),
    CRESCENT_HALO("CRSN", "Moon Halo", EngineCategory.SPACE),
    AURORA_PILLARS("PLLR", "Sky Pillars", EngineCategory.SPACE),

    // --- 11 Graphic / Art Engines ---
    BAUHAUS("BAUH", "Bauhaus", EngineCategory.ART),
    ART_DECO("DECO", "Art Deco", EngineCategory.ART),
    ISOMETRIC("ISOM", "Iso Cubes", EngineCategory.ART),
    HONEYCOMB("HEXY", "Honeycomb", EngineCategory.ART),
    STAINED_GLASS("GLAS", "Lead Glass", EngineCategory.ART),
    KINETIC_RINGS("KNET", "Kinetic", EngineCategory.ART),
    MOIRE("MOIR", "Moire", EngineCategory.ART),
    SUMI_INK("SUMI", "Ink Wash", EngineCategory.ART),
    QUILLING("QUIL", "Quilling", EngineCategory.ART),
    WOVEN("WOVN", "Weave", EngineCategory.ART),
    TERRAZZO("TRZO", "Terrazzo", EngineCategory.ART),

    // --- 10 Futuristic / Abstract / Minimal Engines ---
    SYNTHWAVE("SYNT", "Synthwave", EngineCategory.ABSTRACT),
    LIGHT_SHAFTS("SHFT", "Light Rays", EngineCategory.MINIMAL),
    MONOLITH("MNLT", "Monolith", EngineCategory.MINIMAL),
    GLASS_RIPPLES("GLRP", "Glassy", EngineCategory.ABSTRACT),
    CONCENTRIC("CNCT", "Pulse", EngineCategory.MINIMAL),
    CHROME_RIBBON("CHRM", "Chrome", EngineCategory.ABSTRACT),
    PIXEL_HORIZON("PIXL", "Pixel Dusk", EngineCategory.ART),
    SOUNDWAVE("SNDW", "Soundwave", EngineCategory.MINIMAL),
    PRISM_TUNNEL("TNNL", "Tunnel", EngineCategory.ABSTRACT),
    SILK_CAUSTICS("CAUS", "Caustics", EngineCategory.ABSTRACT);

    val isV2Showcase: Boolean get() = ordinal < 12 || ordinal >= 22

    companion object {
        val v2Entries: List<EngineType> = entries.filter { it.isV2Showcase }

        fun fromPrefix(prefix: String): EngineType? = entries.firstOrNull {
            it.prefix.equals(prefix, ignoreCase = true) ||
                it.name.equals(prefix, ignoreCase = true)
        }
    }
}

enum class NavBarStyle(val label: String, val subtitle: String) {
    EDGE_CUTOUT("A. Cutout Circle", "Symmetric circular cradle"),
    RAISED_HILL("B. Raised Hill", "Inverted dome wave"),
    SQUIRCLE_RAIL("C. Squircle Rail", "Tilting diamond badge"),
    SPLIT_ORB("H. Split + Orb", "3-tab pill + Auto orb");

    companion object {
        fun fromStored(raw: String?): NavBarStyle = when (raw) {
            "EDGE_CUTOUT" -> EDGE_CUTOUT
            "RAISED_HILL" -> RAISED_HILL
            "SQUIRCLE_RAIL" -> SQUIRCLE_RAIL
            "SPLIT_ORB" -> SPLIT_ORB
            else -> EDGE_CUTOUT
        }
    }
}

enum class M3ePaletteTheme(val label: String) {
    DYNAMIC("Dynamic"),
    CLAY("Clay"),
    SAGE("Sage"),
    INDIGO("Indigo"),
    PLUM("Plum"),
    OCEAN("Ocean")
}

enum class DynamicMode(val label: String) {
    NONE("Static"),
    MOON_PHASE("Moon Phase"),
    YEAR_PROGRESS("Year Grid"),
    TIME_OF_DAY("Day Cycle")
}

enum class PhotoPreset(val label: String) {
    NONE("None"),
    PALETTE_ONLY("Palette"),
    DUAL_TONE("Dual-Tone"),
    HALFTONE("Halftone"),
    TOPO_PHOTO("Topo Lines"),
    LOW_POLY_PHOTO("Mosaic"),
    CONTOUR_INK("Ink Sketch"),
    POSTER_STACK("Silkscreen")
}

enum class TextAlignMode { LEFT, CENTER, RIGHT }

enum class WallpaperTarget(val label: String) {
    HOME("Home"),
    LOCK("Lock"),
    BOTH("Both")
}

enum class AutoPool(val label: String) {
    RANDOM("Random Infinite"),
    FAVORITES("Favorites"),
    COLLECTION("Collection"),
    DYNAMIC("Dynamic Time/Moon")
}

enum class AutoMode(val label: String) {
    STATIC("Static 4K"),
    LIVE("Live Service")
}

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class ExportFormat(val ext: String, val mime: String, val label: String) {
    PNG("png", "image/png", "PNG Lossless"),
    WEBP("webp", "image/webp", "WebP Crisp")
}

enum class ExportSizePreset(val label: String, val width: Int, val height: Int) {
    PHONE_NATIVE("Phone Native", 1080, 2400),
    PORTRAIT_4K("4K Portrait", 2160, 3840),
    DESKTOP_4K("Desktop 4K", 3840, 2160),
    TABLET("Tablet", 2048, 2732),
    WATCH_ROUND("Watch", 1000, 1000)
}

enum class DeviceTier {
    FLAGSHIP,
    STANDARD_LOW
}

enum class HistorySource {
    STUDIO_SHUFFLE,
    EXPLORE_VIEW,
    AUTO_CHANGE,
    MANUAL_APPLY,
    IMPORT
}

data class RenderParams(
    val scale: Float = 1.35f,
    val density: Int = 14,
    val layers: Int = 6,
    val angle: Float = 18f,
    val complexity: Float = 0.58f,
    val grain: Float = 0.0f,
    val halftone: Float = 0.0f,
    val paperTexture: Float = 0.0f,
    val shadowDepth: Float = 0.24f,
    val panX: Float = 0f,
    val panY: Float = 0f,
    val zoom: Float = 1f
)

data class TextOverlayConfig(
    val enabled: Boolean = false,
    val content: String = "",
    val fontId: String = "playfair_display",
    val fontSizeSp: Float = 72f,
    val letterSpacing: Float = 0.06f,
    val align: TextAlignMode = TextAlignMode.CENTER,
    val yOffset: Float = 0.34f,
    val colorHex: String = "#F2EFEA",
    val depthBehind: Boolean = true,
    val shadowAlpha: Float = 0.18f
)

data class WallpaperRecipe(
    val version: Int = 2,
    val id: String = "",
    val title: String = "",
    val seed: Long = 223045L,
    val code: String = "AURO-84F2",
    val engine: EngineType = EngineType.AURORA,
    val palette: List<String> = listOf("#0B1020", "#1B3B6F", "#2EC4B6", "#A8F9FF", "#EEF8FF"),
    val amoledBlack: Boolean = false,
    val params: RenderParams = RenderParams(),
    val text: TextOverlayConfig = TextOverlayConfig(),
    val dynamicMode: DynamicMode = DynamicMode.NONE,
    val photoPreset: PhotoPreset = PhotoPreset.NONE,
    val photoPath: String? = null,
    val clockSafe: Boolean = true,
    val isFavorite: Boolean = false,
    val isStarter: Boolean = false,
    val isUnseenNew: Boolean = false
)

data class LockState(
    val lockPattern: Boolean = false,
    val lockPalette: Boolean = false,
    val lockText: Boolean = true
)

data class SeedWallFont(
    val id: String,
    val displayName: String,
    val isHindi: Boolean,
    val sampleText: String,
    val category: String
)

data class CuratedPalette(
    val id: String,
    val name: String,
    val colors: List<String>,
    val isDark: Boolean
)
