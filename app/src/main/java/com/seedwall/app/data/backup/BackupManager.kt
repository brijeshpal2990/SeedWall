package com.seedwall.app.data.backup

import com.seedwall.app.data.db.CollectionEntity
import com.seedwall.app.data.db.CollectionItemEntity
import com.seedwall.app.data.db.RecipeEntity
import com.seedwall.app.data.db.SeedHistoryEntity
import com.seedwall.app.data.prefs.UserPreferences
import com.seedwall.app.domain.model.AutoMode
import com.seedwall.app.domain.model.AutoPool
import com.seedwall.app.domain.model.ExportFormat
import com.seedwall.app.domain.model.ThemeMode
import com.seedwall.app.domain.model.WallpaperTarget
import com.seedwall.app.domain.seed.SeedCodec
import org.json.JSONArray
import org.json.JSONObject

data class BackupBundle(
    val recipes: List<RecipeEntity>,
    val collections: List<CollectionEntity>,
    val collectionItems: List<CollectionItemEntity>,
    val history: List<SeedHistoryEntity>,
    val autoEnabled: Boolean,
    val autoIntervalHours: Int,
    val autoTarget: WallpaperTarget,
    val autoPool: AutoPool,
    val autoMode: AutoMode,
    val themeMode: ThemeMode,
    val languageCode: String,
    val exportFormat: ExportFormat
)

sealed class BackupParseResult {
    data class Success(val bundle: BackupBundle) : BackupParseResult()
    data class Error(val reason: String) : BackupParseResult()
}

/**
 * Pure JSON backup & strict validation engine (zero network, safe against corrupted imports).
 */
object BackupManager {
    private const val FORMAT_MARKER = "seedwall_backup"
    private const val SCHEMA_VERSION = 1

    fun serialize(
        recipes: List<RecipeEntity>,
        collections: List<CollectionEntity>,
        collectionItems: List<CollectionItemEntity>,
        history: List<SeedHistoryEntity>,
        prefs: UserPreferences,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val root = JSONObject()
        root.put("format", FORMAT_MARKER)
        root.put("schemaVersion", SCHEMA_VERSION)
        root.put("exportedAt", nowMillis)

        val settings = JSONObject()
        settings.put("themeMode", prefs.themeMode.name)
        settings.put("languageCode", prefs.languageCode)
        settings.put("exportFormat", prefs.exportFormat.name)
        settings.put("autoEnabled", prefs.autoEnabled)
        settings.put("autoIntervalHours", prefs.autoIntervalHours)
        settings.put("autoTarget", prefs.autoTarget.name)
        settings.put("autoPool", prefs.autoPool.name)
        settings.put("autoMode", prefs.autoMode.name)
        root.put("settings", settings)

        val recArr = JSONArray()
        recipes.forEach { r ->
            recArr.put(JSONObject().apply {
                put("id", r.id)
                put("seedCode", r.seedCode)
                put("engine", r.engine)
                put("title", r.title)
                put("recipeJson", r.recipeJson)
                put("isFavorite", r.isFavorite)
                put("isStarter", r.isStarter)
                put("createdAt", r.createdAt)
                put("lastUsedAt", r.lastUsedAt)
            })
        }
        root.put("recipes", recArr)

        val colArr = JSONArray()
        collections.forEach { c ->
            colArr.put(JSONObject().apply {
                put("id", c.id)
                put("name", c.name)
                put("createdAt", c.createdAt)
            })
        }
        root.put("collections", colArr)

        val itemArr = JSONArray()
        collectionItems.forEach { ci ->
            itemArr.put(JSONObject().apply {
                put("collectionId", ci.collectionId)
                put("recipeId", ci.recipeId)
            })
        }
        root.put("collectionItems", itemArr)

        val histArr = JSONArray()
        history.take(250).forEach { h ->
            histArr.put(JSONObject().apply {
                put("seedCode", h.seedCode)
                put("engine", h.engine)
                put("recipeJson", h.recipeJson)
                put("source", h.source)
                if (h.appliedTarget != null) put("appliedTarget", h.appliedTarget)
                put("timestamp", h.timestamp)
            })
        }
        root.put("history", histArr)

        return root.toString(2)
    }

    fun parseAndValidate(rawJson: String): BackupParseResult {
        if (rawJson.isBlank() || rawJson.length > 5_000_000) {
            return BackupParseResult.Error("Backup file is empty or too large.")
        }
        return runCatching {
            val root = JSONObject(rawJson)
            if (root.optString("format") != FORMAT_MARKER) {
                return BackupParseResult.Error("Not a valid SeedWall backup file.")
            }
            val version = root.optInt("schemaVersion", -1)
            if (version != SCHEMA_VERSION) {
                return BackupParseResult.Error("Unsupported backup schema version: $version")
            }

            val recipes = mutableListOf<RecipeEntity>()
            val recArr = root.optJSONArray("recipes") ?: JSONArray()
            for (i in 0 until recArr.length()) {
                val o = recArr.getJSONObject(i)
                val rJson = o.getString("recipeJson")
                if (SeedCodec.fromJson(rJson) == null) continue // skip malformed entry safely
                recipes += RecipeEntity(
                    id = o.getString("id"),
                    seedCode = o.getString("seedCode"),
                    engine = o.getString("engine"),
                    title = o.optString("title", ""),
                    recipeJson = rJson,
                    isFavorite = o.optBoolean("isFavorite", false),
                    isStarter = o.optBoolean("isStarter", false),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    lastUsedAt = o.optLong("lastUsedAt", System.currentTimeMillis())
                )
            }

            val collections = mutableListOf<CollectionEntity>()
            val colArr = root.optJSONArray("collections") ?: JSONArray()
            for (i in 0 until colArr.length()) {
                val o = colArr.getJSONObject(i)
                collections += CollectionEntity(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            }

            val validColIds = collections.map { it.id }.toSet()
            val validRecIds = recipes.map { it.id }.toSet()
            val items = mutableListOf<CollectionItemEntity>()
            val itemArr = root.optJSONArray("collectionItems") ?: JSONArray()
            for (i in 0 until itemArr.length()) {
                val o = itemArr.getJSONObject(i)
                val cid = o.getString("collectionId")
                val rid = o.getString("recipeId")
                if (cid in validColIds && rid in validRecIds) {
                    items += CollectionItemEntity(cid, rid)
                }
            }

            val history = mutableListOf<SeedHistoryEntity>()
            val histArr = root.optJSONArray("history") ?: JSONArray()
            for (i in 0 until histArr.length()) {
                val o = histArr.getJSONObject(i)
                val rJson = o.getString("recipeJson")
                if (SeedCodec.fromJson(rJson) == null) continue
                history += SeedHistoryEntity(
                    seedCode = o.getString("seedCode"),
                    engine = o.getString("engine"),
                    recipeJson = rJson,
                    source = o.optString("source", "STUDIO_SHUFFLE"),
                    appliedTarget = o.optString("appliedTarget", "").takeIf { it.isNotBlank() },
                    timestamp = o.optLong("timestamp", System.currentTimeMillis())
                )
            }

            val s = root.optJSONObject("settings") ?: JSONObject()
            BackupParseResult.Success(
                BackupBundle(
                    recipes = recipes,
                    collections = collections,
                    collectionItems = items,
                    history = history,
                    autoEnabled = s.optBoolean("autoEnabled", false),
                    autoIntervalHours = s.optInt("autoIntervalHours", 2).coerceIn(1, 24),
                    autoTarget = runCatching { WallpaperTarget.valueOf(s.optString("autoTarget", "BOTH")) }.getOrDefault(WallpaperTarget.BOTH),
                    autoPool = runCatching { AutoPool.valueOf(s.optString("autoPool", "RANDOM")) }.getOrDefault(AutoPool.RANDOM),
                    autoMode = runCatching { AutoMode.valueOf(s.optString("autoMode", "STATIC")) }.getOrDefault(AutoMode.STATIC),
                    themeMode = runCatching { ThemeMode.valueOf(s.optString("themeMode", "SYSTEM")) }.getOrDefault(ThemeMode.SYSTEM),
                    languageCode = s.optString("languageCode", "en").let { if (it == "hi") "hi" else "en" },
                    exportFormat = runCatching { ExportFormat.valueOf(s.optString("exportFormat", "PNG")) }.getOrDefault(ExportFormat.PNG)
                )
            )
        }.getOrElse { e ->
            BackupParseResult.Error("Corrupted backup JSON: ${e.message ?: "parse error"}")
        }
    }
}
