package com.seedwall.app.domain.seed

import com.seedwall.app.domain.model.CuratedPalette
import com.seedwall.app.domain.model.DynamicMode
import com.seedwall.app.domain.model.EngineType
import com.seedwall.app.domain.model.PhotoPreset
import com.seedwall.app.domain.model.RenderParams
import com.seedwall.app.domain.model.SeedWallFont
import com.seedwall.app.domain.model.TextAlignMode
import com.seedwall.app.domain.model.TextOverlayConfig
import com.seedwall.app.domain.model.WallpaperRecipe
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs

/**
 * Deterministic XorShift64* PRNG so any seed produces the exact same 4K wallpaper
 * across devices and restarts.
 */
class DeterministicRandom(seed: Long) {
    private var state: Long = if (seed == 0L) 0x9E3779B97F4A7C15UL.toLong() else seed

    fun nextLong(): Long {
        var x = state
        x = x xor (x shl 13)
        x = x xor (x ushr 7)
        x = x xor (x shl 17)
        state = x
        return x
    }

    fun nextFloat(): Float = ((nextLong() ushr 40) and 0xFFFFFFL).toFloat() / 0x1000000L.toFloat()

    fun nextFloat(min: Float, max: Float): Float = min + nextFloat() * (max - min)

    fun nextInt(bound: Int): Int {
        if (bound <= 0) return 0
        return abs(nextLong() % bound.toLong()).toInt()
    }

    fun nextInt(min: Int, maxInclusive: Int): Int {
        if (maxInclusive <= min) return min
        return min + nextInt(maxInclusive - min + 1)
    }

    fun nextBoolean(probability: Float = 0.5f): Boolean = nextFloat() < probability
}

object SeedCatalog {
    val palettes: List<CuratedPalette> = listOf(
        CuratedPalette("sand_matte", "Warm Sand", listOf("#F2EAE0", "#DFCDB8", "#C8AB8B", "#A28263", "#5F4938"), false),
        CuratedPalette("obsidian_topo", "Obsidian Topo", listOf("#111110", "#1C1C1A", "#2F2E2B", "#52504A", "#9E9990"), true),
        CuratedPalette("slate_drift", "Slate Drift", listOf("#DCE3E8", "#AEBECB", "#6D8AA1", "#3D5E79", "#1E3242"), false),
        CuratedPalette("terracotta", "Terracotta", listOf("#F1E9DF", "#D9A98C", "#B85C43", "#734234", "#24211F"), false),
        CuratedPalette("amoled_moon", "AMOLED Moon", listOf("#000000", "#0C0D10", "#22252D", "#7A8291", "#ECEFF4"), true),
        CuratedPalette("sage_bone", "Sage & Bone", listOf("#E8EBE4", "#C8D1C0", "#95A68E", "#5A6B57", "#2A332A"), false),
        CuratedPalette("graphite_blue", "Graphite Blue", listOf("#14171A", "#202830", "#2D5E8C", "#7194B3", "#E6ECF2"), true),
        CuratedPalette("dusk_plum", "Dusk Plum", listOf("#1B171D", "#332736", "#5D455C", "#9E7A8D", "#EBDCD6"), true),
        CuratedPalette("forest_mist", "Forest Mist", listOf("#101714", "#1F2E27", "#3A5448", "#749282", "#DCE4DC"), true),
        CuratedPalette("paper_ink", "Paper & Ink", listOf("#F4F2EE", "#E2DDD4", "#B9B1A3", "#6A655D", "#161513"), false),
        CuratedPalette("ochre_clay", "Ochre Clay", listOf("#EFE7D6", "#D9B97E", "#B6823F", "#704D27", "#2B2219"), false),
        CuratedPalette("nordic_night", "Nordic Night", listOf("#0E1216", "#1A222B", "#314252", "#6A8296", "#CBD6DF"), true),
        CuratedPalette("crimson_dusk", "Crimson Dusk", listOf("#191213", "#361D22", "#6F2C33", "#BA5A52", "#F1DED5"), true),
        CuratedPalette("desert_rose", "Desert Rose", listOf("#F4EAE6", "#E6C7BE", "#C98C82", "#8E5A58", "#3B2829"), false),
        CuratedPalette("cobalt_chalk", "Cobalt Chalk", listOf("#F0F2F5", "#C4D0E0", "#5F7FA8", "#2B4C7E", "#121E33"), false),
        CuratedPalette("emerald_ink", "Emerald Ink", listOf("#0A120F", "#152B24", "#245446", "#5E9A84", "#DDF0E7"), true),
        CuratedPalette("sunset_sienna", "Sunset Sienna", listOf("#F7ECE0", "#E8C39E", "#D68252", "#9A422B", "#2F1B1A"), false),
        CuratedPalette("matcha_cream", "Matcha Cream", listOf("#F4F3EB", "#DCE0C8", "#A5B083", "#606E4B", "#23291E"), false),
        CuratedPalette("midnight_gold", "Midnight Gold", listOf("#09090B", "#18181D", "#3B372B", "#B59352", "#F2E2BE"), true),
        CuratedPalette("lavender_ash", "Lavender Ash", listOf("#ECEAF0", "#CEC6DA", "#8F82A6", "#514764", "#1F1C26"), false)
    )

    val fonts: List<SeedWallFont> = listOf(
        // 12 English (Latin)
        SeedWallFont("plus_jakarta_sans", "Plus Jakarta Sans", false, "STILLNESS", "Sans"),
        SeedWallFont("space_grotesk", "Space Grotesk", false, "HORIZON", "Geometric"),
        SeedWallFont("outfit", "Outfit", false, "QUIET 04", "Clean"),
        SeedWallFont("playfair_display", "Playfair Display", false, "Solitude", "Serif"),
        SeedWallFont("fraunces", "Fraunces", false, "Morning", "Editorial"),
        SeedWallFont("cinzel", "Cinzel", false, "AURA", "Classic"),
        SeedWallFont("jetbrains_mono", "JetBrains Mono", false, "SEED-84F2", "Mono"),
        SeedWallFont("space_mono", "Space Mono", false, "2026.12", "Mono"),
        SeedWallFont("bebas_neue", "Bebas Neue", false, "BREATHE", "Poster"),
        SeedWallFont("oswald", "Oswald", false, "FOCUS", "Display"),
        SeedWallFont("syne", "Syne", false, "DRIFT", "Modern"),
        SeedWallFont("caveat", "Caveat", false, "Stay calm", "Script"),
        // 12 Hindi (Devanagari)
        SeedWallFont("noto_sans_devanagari", "Noto Sans Devanagari", true, "शांति", "क्लीन"),
        SeedWallFont("hind", "Hind", true, "सुकून", "मॉडर्न"),
        SeedWallFont("mukta", "Mukta", true, "धैर्य", "संतुलित"),
        SeedWallFont("poppins", "Poppins", true, "नया सवेरा", "ज्योमेट्रिक"),
        SeedWallFont("tiro_devanagari_hindi", "Tiro Devanagari", true, "साधना", "किताबी"),
        SeedWallFont("eczar", "Eczar", true, "काव्य", "सेरिफ़"),
        SeedWallFont("gotu", "Gotu", true, "विश्वास", "क्लासिक"),
        SeedWallFont("rozha_one", "Rozha One", true, "मौन", "बोल्ड"),
        SeedWallFont("teko", "Teko", true, "लक्ष्य", "पोस्टर"),
        SeedWallFont("yatra_one", "Yatra One", true, "सफ़र", "कलात्मक"),
        SeedWallFont("kalam", "Kalam", true, "खुश रहो", "हस्तलिखित"),
        SeedWallFont("baloo_2", "Baloo 2", true, "मुस्कान", "राउंडेड")
    )

    val presetTextsEn = listOf(
        "STILL", "BREATHE", "FOCUS", "CALM", "DRIFT", "QUIET", "BEGIN", "2026"
    )
    val presetTextsHi = listOf(
        "शांति", "सुकून", "लक्ष्य", "धैर्य", "सफ़र", "मौन", "नया दिन", "आज"
    )

    fun fontById(id: String): SeedWallFont = fonts.firstOrNull { it.id == id } ?: fonts.first()
}

object SeedCodec {
    private const val BASE32 = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"

    /**
     * Generates a compact human-shareable 8-char seed code like TOPO-84F2.
     */
    fun encodeSeedCode(engine: EngineType, seed: Long): String {
        val masked = abs(seed) % (32L * 32L * 32L * 32L)
        var v = masked
        val chars = CharArray(4)
        for (i in 3 downTo 0) {
            chars[i] = BASE32[(v % 32L).toInt()]
            v /= 32L
        }
        return "${engine.prefix}-${String(chars)}"
    }

    /**
     * Decodes a short seed code (e.g. TOPO-84F2 or WAVE-9K2M) deterministically
     * into a full WallpaperRecipe offline.
     */
    fun decodeSeedCode(raw: String): WallpaperRecipe? {
        val cleaned = raw.trim().uppercase().replace(" ", "")
        val parts = cleaned.split("-")
        if (parts.size != 2 || parts[1].length != 4) return null
        val engine = EngineType.fromPrefix(parts[0]) ?: return null
        var value = 0L
        for (ch in parts[1]) {
            val idx = BASE32.indexOf(ch)
            if (idx < 0) return null
            value = value * 32L + idx.toLong()
        }
        return recipeFromSeed(engine, value)
    }

    fun recipeFromSeed(
        engine: EngineType,
        seed: Long,
        keepPalette: List<String>? = null,
        keepAmoled: Boolean? = null,
        keepText: TextOverlayConfig? = null
    ): WallpaperRecipe {
        val normalizedSeed = abs(seed)
        val rng = DeterministicRandom(normalizedSeed * 31L + engine.ordinal * 997L + 17L)
        val paletteObj = SeedCatalog.palettes[rng.nextInt(SeedCatalog.palettes.size)]
        val palette = keepPalette ?: paletteObj.colors
        val amoled = keepAmoled ?: (engine == EngineType.COSMO || (paletteObj.isDark && rng.nextBoolean(0.28f)))
        val effectivePalette = if (amoled) {
            listOf("#000000") + palette.drop(1)
        } else {
            palette
        }
        val params = RenderParams(
            scale = rng.nextFloat(0.85f, 2.0f),
            density = rng.nextInt(8, 22),
            layers = rng.nextInt(4, 9),
            angle = rng.nextFloat(-35f, 35f),
            complexity = rng.nextFloat(0.35f, 0.85f),
            grain = rng.nextFloat(0.10f, 0.34f),
            halftone = if (engine == EngineType.NOISE && rng.nextBoolean(0.45f)) rng.nextFloat(0.25f, 0.7f) else 0f,
            paperTexture = rng.nextFloat(0.05f, 0.25f),
            shadowDepth = rng.nextFloat(0.25f, 0.65f)
        )
        val inkColor = if (amoled || paletteObj.isDark) "#F2EFEA" else "#161513"
        val textConfig = keepText ?: TextOverlayConfig(
            enabled = false,
            content = "",
            fontId = SeedCatalog.fonts[rng.nextInt(SeedCatalog.fonts.size)].id,
            colorHex = inkColor
        )
        val dynamic = if (engine == EngineType.COSMO) {
            val opts = listOf(DynamicMode.NONE, DynamicMode.MOON_PHASE, DynamicMode.YEAR_PROGRESS, DynamicMode.TIME_OF_DAY)
            opts[rng.nextInt(opts.size)]
        } else {
            DynamicMode.NONE
        }
        val code = encodeSeedCode(engine, normalizedSeed)
        return WallpaperRecipe(
            id = "seed_${code.lowercase()}_$normalizedSeed",
            title = "${engine.label} ${code.takeLast(4)}",
            seed = normalizedSeed,
            code = code,
            engine = engine,
            palette = effectivePalette,
            amoledBlack = amoled,
            params = params,
            text = textConfig,
            dynamicMode = dynamic,
            clockSafe = true
        )
    }

    fun toJson(recipe: WallpaperRecipe): String {
        val obj = JSONObject()
        obj.put("v", recipe.version)
        obj.put("id", recipe.id)
        obj.put("title", recipe.title)
        obj.put("seed", recipe.seed)
        obj.put("code", recipe.code)
        obj.put("engine", recipe.engine.name)
        obj.put("palette", JSONArray(recipe.palette))
        obj.put("amoledBlack", recipe.amoledBlack)
        obj.put("dynamicMode", recipe.dynamicMode.name)
        obj.put("photoPreset", recipe.photoPreset.name)
        if (!recipe.photoPath.isNullOrBlank()) obj.put("photoPath", recipe.photoPath)
        obj.put("clockSafe", recipe.clockSafe)
        obj.put("isFavorite", recipe.isFavorite)
        obj.put("isStarter", recipe.isStarter)

        val p = JSONObject()
        p.put("scale", recipe.params.scale.toDouble())
        p.put("density", recipe.params.density)
        p.put("layers", recipe.params.layers)
        p.put("angle", recipe.params.angle.toDouble())
        p.put("complexity", recipe.params.complexity.toDouble())
        p.put("grain", recipe.params.grain.toDouble())
        p.put("halftone", recipe.params.halftone.toDouble())
        p.put("paperTexture", recipe.params.paperTexture.toDouble())
        p.put("shadowDepth", recipe.params.shadowDepth.toDouble())
        p.put("panX", recipe.params.panX.toDouble())
        p.put("panY", recipe.params.panY.toDouble())
        p.put("zoom", recipe.params.zoom.toDouble())
        obj.put("params", p)

        val t = JSONObject()
        t.put("enabled", recipe.text.enabled)
        t.put("content", recipe.text.content)
        t.put("fontId", recipe.text.fontId)
        t.put("fontSizeSp", recipe.text.fontSizeSp.toDouble())
        t.put("letterSpacing", recipe.text.letterSpacing.toDouble())
        t.put("align", recipe.text.align.name)
        t.put("yOffset", recipe.text.yOffset.toDouble())
        t.put("colorHex", recipe.text.colorHex)
        t.put("depthBehind", recipe.text.depthBehind)
        t.put("shadowAlpha", recipe.text.shadowAlpha.toDouble())
        obj.put("text", t)
        return obj.toString()
    }

    fun fromJson(raw: String): WallpaperRecipe? = runCatching {
        val obj = JSONObject(raw)
        val engine = EngineType.valueOf(obj.optString("engine", EngineType.TOPO.name))
        val seed = obj.optLong("seed", 1L)
        val palArr = obj.optJSONArray("palette")
        val palette = if (palArr != null && palArr.length() >= 3) {
            (0 until palArr.length()).map { palArr.getString(it) }
        } else {
            SeedCatalog.palettes.first().colors
        }
        val p = obj.optJSONObject("params")
        val params = if (p != null) {
            RenderParams(
                scale = p.optDouble("scale", 1.35).toFloat().coerceIn(0.4f, 3.0f),
                density = p.optInt("density", 14).coerceIn(4, 36),
                layers = p.optInt("layers", 6).coerceIn(3, 12),
                angle = p.optDouble("angle", 18.0).toFloat().coerceIn(-90f, 90f),
                complexity = p.optDouble("complexity", 0.58).toFloat().coerceIn(0.1f, 1.0f),
                grain = p.optDouble("grain", 0.22).toFloat().coerceIn(0f, 0.8f),
                halftone = p.optDouble("halftone", 0.0).toFloat().coerceIn(0f, 1.0f),
                paperTexture = p.optDouble("paperTexture", 0.14).toFloat().coerceIn(0f, 0.7f),
                shadowDepth = p.optDouble("shadowDepth", 0.42).toFloat().coerceIn(0f, 1.0f),
                panX = p.optDouble("panX", 0.0).toFloat(),
                panY = p.optDouble("panY", 0.0).toFloat(),
                zoom = p.optDouble("zoom", 1.0).toFloat().coerceIn(0.7f, 2.5f)
            )
        } else RenderParams()

        val t = obj.optJSONObject("text")
        val text = if (t != null) {
            TextOverlayConfig(
                enabled = t.optBoolean("enabled", false),
                content = t.optString("content", ""),
                fontId = t.optString("fontId", "playfair_display"),
                fontSizeSp = t.optDouble("fontSizeSp", 72.0).toFloat().coerceIn(18f, 160f),
                letterSpacing = t.optDouble("letterSpacing", 0.06).toFloat().coerceIn(-0.05f, 0.4f),
                align = runCatching { TextAlignMode.valueOf(t.optString("align", "CENTER")) }.getOrDefault(TextAlignMode.CENTER),
                yOffset = t.optDouble("yOffset", 0.34).toFloat().coerceIn(0.12f, 0.86f),
                colorHex = t.optString("colorHex", "#F2EFEA"),
                depthBehind = t.optBoolean("depthBehind", true),
                shadowAlpha = t.optDouble("shadowAlpha", 0.18).toFloat().coerceIn(0f, 0.6f)
            )
        } else TextOverlayConfig()

        WallpaperRecipe(
            version = obj.optInt("v", 1),
            id = obj.optString("id", ""),
            title = obj.optString("title", ""),
            seed = seed,
            code = obj.optString("code", encodeSeedCode(engine, seed)),
            engine = engine,
            palette = palette,
            amoledBlack = obj.optBoolean("amoledBlack", false),
            params = params,
            text = text,
            dynamicMode = runCatching { DynamicMode.valueOf(obj.optString("dynamicMode", "NONE")) }.getOrDefault(DynamicMode.NONE),
            photoPreset = runCatching { PhotoPreset.valueOf(obj.optString("photoPreset", "NONE")) }.getOrDefault(PhotoPreset.NONE),
            photoPath = obj.optString("photoPath", "").takeIf { it.isNotBlank() },
            clockSafe = obj.optBoolean("clockSafe", true),
            isFavorite = obj.optBoolean("isFavorite", false),
            isStarter = obj.optBoolean("isStarter", false)
        )
    }.getOrNull()

    /**
     * Compact QR payload — accepts either full JSON or short SeedCode on decode.
     */
    fun toQrPayload(recipe: WallpaperRecipe): String = "SW1:${toJson(recipe)}"

    fun fromQrPayload(payload: String): WallpaperRecipe? {
        val trimmed = payload.trim()
        return when {
            trimmed.startsWith("SW1:") -> fromJson(trimmed.removePrefix("SW1:"))
            trimmed.startsWith("{") -> fromJson(trimmed)
            else -> decodeSeedCode(trimmed)
        }
    }
}
