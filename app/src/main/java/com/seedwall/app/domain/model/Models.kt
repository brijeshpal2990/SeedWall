package com.seedwall.app.domain.model

enum class EngineType(val prefix: String, val label: String) {
    AURORA("AURO", "Aurora"),
    MARBLE("MRBL", "Marble"),
    ARCH("ARCH", "Arch"),
    ORIGAMI("ORIG", "Origami"),
    VORONOI("CRYS", "Crystal"),
    MOUNTAIN("PEAK", "Peaks"),
    MESH("MESH", "Mesh"),
    LEAVES("LEAF", "Leaves"),
    BOKEH("BOKH", "Bokeh"),
    HORIZON("HRZN", "Horizon"),
    MANDALA("MAND", "Mandala"),
    AMOLED_BEAM("BEAM", "Beam"),
    TOPO("TOPO", "Topo"),
    WAVES("WAVE", "Waves"),
    FLOW("FLOW", "Flow"),
    GEO("GEO0", "Geo"),
    NOISE("NOIS", "Grain"),
    COSMO("COSM", "Cosmo"),
    RIPPLE("RIPL", "Ripple"),
    PRISM("PRSM", "Prism"),
    BOTANIC("BOTN", "Botanic"),
    TERRAIN("TERR", "Terrain");

    val isV2Showcase: Boolean get() = ordinal < 12

    companion object {
        val v2Entries: List<EngineType> = entries.filter { it.isV2Showcase }

        fun fromPrefix(prefix: String): EngineType? = entries.firstOrNull {
            it.prefix.equals(prefix, ignoreCase = true) ||
                it.name.equals(prefix, ignoreCase = true)
        }
    }
}

enum class NavBarStyle(val label: String, val subtitle: String) {
    EDGE_CUTOUT("Edge Cut-Out", "Full-width · 0 pinch"),
    FLOATING_CUTOUT("Floating Cut-Out", "Safe flat shoulders"),
    SLIDER_CAPSULE("Slider Capsule", "Hardware pill track"),
    ELASTIC_STRETCH("Elastic Stretch", "Morphs mid-slide")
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
