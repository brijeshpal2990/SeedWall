package com.seedwall.app

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.seedwall.app.automation.AutoCatchUpLogic
import com.seedwall.app.automation.AutoScheduler
import com.seedwall.app.automation.BatteryHealthChecker
import com.seedwall.app.automation.BatteryHealthStatus
import com.seedwall.app.automation.WallpaperApplier
import com.seedwall.app.data.backup.BackupManager
import com.seedwall.app.data.backup.BackupParseResult
import com.seedwall.app.data.db.CollectionEntity
import com.seedwall.app.data.db.CollectionItemEntity
import com.seedwall.app.data.db.RecipeEntity
import com.seedwall.app.data.db.SavedExportEntity
import com.seedwall.app.data.db.SeedHistoryEntity
import com.seedwall.app.data.db.SeedWallDatabase
import com.seedwall.app.data.prefs.PreferencesManager
import com.seedwall.app.data.prefs.UserPreferences
import com.seedwall.app.data.recipes.StarterRecipes
import com.seedwall.app.domain.model.AutoMode
import com.seedwall.app.domain.model.AutoPool
import com.seedwall.app.domain.model.DeviceTier
import com.seedwall.app.domain.model.EngineType
import com.seedwall.app.domain.model.ExportFormat
import com.seedwall.app.domain.model.ExportSizePreset
import com.seedwall.app.domain.model.HistorySource
import com.seedwall.app.domain.model.LockState
import com.seedwall.app.domain.model.M3ePaletteTheme
import com.seedwall.app.domain.model.NavBarStyle
import com.seedwall.app.domain.model.PhotoPreset
import com.seedwall.app.domain.model.ThemeMode
import com.seedwall.app.domain.model.WallpaperRecipe
import com.seedwall.app.domain.model.WallpaperTarget
import com.seedwall.app.domain.modifiers.PhotoArtProcessor
import com.seedwall.app.domain.seed.SeedCodec
import com.seedwall.app.export.GalleryExporter
import com.seedwall.app.export.QrCodec
import com.seedwall.app.motion.DeviceCapabilities
import com.seedwall.app.motion.DeviceTierDetector
import com.seedwall.app.motion.HapticSoundManager
import com.seedwall.app.motion.MotionSettings
import com.seedwall.app.motion.TactileEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class ToastMessage(
    val id: Long = System.currentTimeMillis(),
    val text: String,
    val undoLabel: String? = null,
    val onUndo: (() -> Unit)? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application
    private val db = SeedWallDatabase.get(app)
    private val dao = db.dao()
    val prefsMgr = PreferencesManager(app)
    val haptics = HapticSoundManager(app)
    val capabilities: DeviceCapabilities = DeviceTierDetector.detect(app)

    val prefs: StateFlow<UserPreferences> = prefsMgr.prefsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())

    val motionSettings: StateFlow<MotionSettings> = prefs.map { p ->
        val blur = p.blurUserOverride ?: (capabilities.tier == DeviceTier.FLAGSHIP)
        val spring = blur || (capabilities.tier == DeviceTier.FLAGSHIP)
        MotionSettings(
            deviceTier = capabilities.tier,
            blurEnabled = blur,
            springMotionEnabled = spring,
            launchAnimEnabled = p.launchAnimEnabled
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        MotionSettings(
            deviceTier = capabilities.tier,
            blurEnabled = capabilities.tier == DeviceTier.FLAGSHIP,
            springMotionEnabled = capabilities.tier == DeviceTier.FLAGSHIP,
            launchAnimEnabled = true
        )
    )

    val recipes: StateFlow<List<WallpaperRecipe>> = dao.observeAllRecipes()
        .map { entities ->
            if (entities.isEmpty()) StarterRecipes.buildAll()
            else entities.mapNotNull { e ->
                SeedCodec.fromJson(e.recipeJson)?.copy(
                    id = e.id,
                    title = e.title,
                    isFavorite = e.isFavorite,
                    isStarter = e.isStarter,
                    isUnseenNew = e.isUnseenNew
                )
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StarterRecipes.buildAll())

    val collections: StateFlow<List<CollectionEntity>> = dao.observeCollections()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val collectionItems: StateFlow<List<CollectionItemEntity>> = dao.observeCollectionItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val history: StateFlow<List<SeedHistoryEntity>> = dao.observeHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val autoLogs: StateFlow<List<SeedHistoryEntity>> = dao.observeAutoLogs()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedExports: StateFlow<List<SavedExportEntity>> = dao.observeSavedExports()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _studioRecipe = MutableStateFlow(StarterRecipes.buildAll().first())
    val studioRecipe: StateFlow<WallpaperRecipe> = _studioRecipe.asStateFlow()

    private val _lockState = MutableStateFlow(LockState())
    val lockState: StateFlow<LockState> = _lockState.asStateFlow()

    private val undoStack = ArrayDeque<WallpaperRecipe>()
    private val redoStack = ArrayDeque<WallpaperRecipe>()

    private val _canUndoStudio = MutableStateFlow(false)
    val canUndoStudio: StateFlow<Boolean> = _canUndoStudio.asStateFlow()

    private val _canRedoStudio = MutableStateFlow(false)
    val canRedoStudio: StateFlow<Boolean> = _canRedoStudio.asStateFlow()

    private val _batteryStatus = MutableStateFlow(BatteryHealthChecker.check(app))
    val batteryStatus: StateFlow<BatteryHealthStatus> = _batteryStatus.asStateFlow()

    private val _toast = MutableStateFlow<ToastMessage?>(null)
    val toast: StateFlow<ToastMessage?> = _toast.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    init {
        viewModelScope.launch {
            prefs.collect { p ->
                haptics.hapticsEnabled = p.hapticsEnabled
                haptics.soundsEnabled = p.soundsEnabled
            }
        }
        // App-open idempotent catch-up for auto-wallpaper
        viewModelScope.launch {
            refreshBatteryHealth()
            val p = prefsMgr.getSnapshot()
            if (p.autoEnabled) {
                AutoScheduler.schedule(app, p.autoIntervalHours, true)
                if (AutoCatchUpLogic.isOverdue(true, p.autoLastRunAt, p.autoIntervalHours, System.currentTimeMillis())) {
                    AutoScheduler.runChangeNow(app, force = false)
                }
            }
        }
    }

    fun refreshBatteryHealth() {
        _batteryStatus.value = BatteryHealthChecker.check(app)
    }

    fun showToast(text: String, undoLabel: String? = null, onUndo: (() -> Unit)? = null) {
        _toast.value = ToastMessage(System.nanoTime(), text, undoLabel, onUndo)
    }

    fun dismissToast() {
        _toast.value = null
    }

    fun openInStudio(recipe: WallpaperRecipe) {
        pushUndo()
        _studioRecipe.value = recipe
        haptics.trigger(TactileEvent.CONFIRM_TICK)
    }

    private fun pushUndo() {
        undoStack.addLast(_studioRecipe.value)
        if (undoStack.size > 30) undoStack.removeFirst()
        redoStack.clear()
        _canUndoStudio.value = undoStack.isNotEmpty()
        _canRedoStudio.value = false
    }

    fun pushStudioUndoSnapshot() {
        pushUndo()
    }

    fun updateStudioRecipe(recordUndo: Boolean = true, transform: (WallpaperRecipe) -> WallpaperRecipe) {
        if (recordUndo) pushUndo()
        _studioRecipe.value = transform(_studioRecipe.value)
    }

    fun undoStudio() {
        if (undoStack.isEmpty()) return
        redoStack.addLast(_studioRecipe.value)
        _studioRecipe.value = undoStack.removeLast()
        _canUndoStudio.value = undoStack.isNotEmpty()
        _canRedoStudio.value = redoStack.isNotEmpty()
        haptics.trigger(TactileEvent.SLIDER_DETENT)
    }

    fun redoStudio() {
        if (redoStack.isEmpty()) return
        undoStack.addLast(_studioRecipe.value)
        _studioRecipe.value = redoStack.removeLast()
        _canUndoStudio.value = undoStack.isNotEmpty()
        _canRedoStudio.value = redoStack.isNotEmpty()
        haptics.trigger(TactileEvent.SLIDER_DETENT)
    }

    fun toggleLockPattern() {
        _lockState.value = _lockState.value.copy(lockPattern = !_lockState.value.lockPattern)
        haptics.trigger(TactileEvent.LOCK_LATCH)
    }

    fun toggleLockPalette() {
        _lockState.value = _lockState.value.copy(lockPalette = !_lockState.value.lockPalette)
        haptics.trigger(TactileEvent.LOCK_LATCH)
    }

    fun shuffleStudio() {
        pushUndo()
        val cur = _studioRecipe.value
        val lock = _lockState.value
        val nextSeed = (System.nanoTime() and 0x7FFFFFL) % 999_999L + 11L
        val nextEngine = if (lock.lockPattern) cur.engine else {
            val all = EngineType.entries
            all[(cur.engine.ordinal + 1 + (nextSeed % (all.size - 1)).toInt()) % all.size]
        }
        val generated = SeedCodec.recipeFromSeed(
            engine = nextEngine,
            seed = if (lock.lockPattern) cur.seed else nextSeed,
            keepPalette = if (lock.lockPalette) cur.palette else null,
            keepAmoled = if (lock.lockPalette) cur.amoledBlack else null,
            keepText = if (lock.lockText) cur.text else null
        )
        _studioRecipe.value = if (lock.lockPattern) {
            cur.copy(
                palette = generated.palette,
                amoledBlack = generated.amoledBlack
            )
        } else {
            generated.copy(
                photoPath = null,
                photoPreset = PhotoPreset.NONE
            )
        }
        haptics.trigger(TactileEvent.CONFIRM_TICK)
        logHistory(_studioRecipe.value, HistorySource.STUDIO_SHUFFLE)
    }

    fun toggleFavorite(recipe: WallpaperRecipe, removedMsg: String, undoLabel: String) {
        viewModelScope.launch {
            val entityId = recipe.id.ifBlank { "custom_${recipe.code}_${recipe.seed}" }
            val newFav = !recipe.isFavorite
            val existing = dao.getRecipeById(entityId)
            if (existing == null) {
                dao.upsertRecipe(
                    RecipeEntity(
                        id = entityId,
                        seedCode = recipe.code,
                        engine = recipe.engine.name,
                        title = recipe.title.ifBlank { "${recipe.engine.label} ${recipe.code.takeLast(4)}" },
                        recipeJson = SeedCodec.toJson(recipe.copy(id = entityId, isFavorite = newFav)),
                        isFavorite = newFav,
                        isStarter = recipe.isStarter
                    )
                )
            } else {
                dao.setFavorite(entityId, newFav)
            }
            if (_studioRecipe.value.id == recipe.id) {
                _studioRecipe.value = _studioRecipe.value.copy(isFavorite = newFav)
            }
            haptics.trigger(TactileEvent.LOCK_LATCH)
            if (!newFav) {
                showToast(removedMsg, undoLabel) {
                    viewModelScope.launch { dao.setFavorite(entityId, true) }
                }
            }
        }
    }

    fun logHistory(recipe: WallpaperRecipe, source: HistorySource, target: WallpaperTarget? = null) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.insertHistory(
                SeedHistoryEntity(
                    seedCode = recipe.code,
                    engine = recipe.engine.name,
                    recipeJson = SeedCodec.toJson(recipe),
                    source = source.name,
                    appliedTarget = target?.name
                )
            )
            dao.pruneHistory()
        }
    }

    fun applyWallpaper(
        recipe: WallpaperRecipe,
        target: WallpaperTarget,
        pairMode: Boolean,
        successMsg: String,
        oemBlockedMsg: String
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = WallpaperApplier.applyRecipe(app, recipe, target, pairMode)
            if (res.oemLockBlocked) {
                prefsMgr.setOemLockBlocked(true)
                haptics.trigger(TactileEvent.WARNING_BUZZ)
                showToast(oemBlockedMsg)
            } else {
                prefsMgr.setActiveRecipe(SeedCodec.toJson(recipe), savePrevious = true)
                haptics.trigger(TactileEvent.SETTLED_PULSE)
                showToast(successMsg)
            }
            logHistory(recipe, HistorySource.MANUAL_APPLY, target)
            _isBusy.value = false
        }
    }

    fun saveExport(
        recipe: WallpaperRecipe,
        preset: ExportSizePreset,
        format: ExportFormat,
        savePair: Boolean,
        savedMsg: String
    ) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val ok = if (savePair) {
                GalleryExporter.saveLockAndHomePair(app, recipe, preset, format).isNotEmpty()
            } else {
                GalleryExporter.saveWallpaper(app, recipe, preset, format) != null
            }
            if (ok) {
                haptics.trigger(TactileEvent.SETTLED_PULSE)
                showToast(savedMsg)
            } else {
                haptics.trigger(TactileEvent.WARNING_BUZZ)
                showToast("Export failed")
            }
            _isBusy.value = false
        }
    }

    fun saveBatchPack(count: Int, format: ExportFormat, donePrefix: String) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            var saved = 0
            val engines = EngineType.entries
            repeat(count) { i ->
                val seed = (System.nanoTime() + i * 9137L) and 0x7FFFFFL
                val rec = SeedCodec.recipeFromSeed(engines[i % engines.size], seed)
                if (GalleryExporter.saveWallpaper(app, rec, ExportSizePreset.PORTRAIT_4K, format) != null) {
                    saved++
                }
            }
            haptics.trigger(TactileEvent.SETTLED_PULSE)
            showToast("$donePrefix ($saved/$count)")
            _isBusy.value = false
        }
    }

    fun shareImage(recipe: WallpaperRecipe, format: ExportFormat) {
        viewModelScope.launch { GalleryExporter.shareWallpaperViaSheet(app, recipe, format) }
    }

    fun importPhotoForStudio(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val dir = File(app.filesDir, "picked_photos").apply { mkdirs() }
                val dest = File(dir, "studio_photo.jpg")
                app.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dest).use { out -> input.copyTo(out) }
                }
                val bmp = PhotoArtProcessor.decodeSafely(dest.absolutePath, 600) ?: return@runCatching
                val palette = PhotoArtProcessor.extractPalette(bmp, 5)
                bmp.recycle()
                withContext(Dispatchers.Main) {
                    updateStudioRecipe {
                        it.copy(
                            palette = palette,
                            amoledBlack = false,
                            photoPath = dest.absolutePath,
                            photoPreset = PhotoPreset.POSTER_STACK
                        )
                    }
                    haptics.trigger(TactileEvent.SETTLED_PULSE)
                    showToast("Photo art generated offline!")
                }
            }.onFailure {
                withContext(Dispatchers.Main) {
                    haptics.trigger(TactileEvent.WARNING_BUZZ)
                    showToast("Could not read photo")
                }
            }
        }
    }

    private var freshBatchOffset = 0

    fun generateMoreDesigns(count: Int = 5) {
        viewModelScope.launch(Dispatchers.IO) {
            val baseTime = System.currentTimeMillis()
            val pool = EngineType.entries
            val start = freshBatchOffset
            freshBatchOffset = (freshBatchOffset + count * 13) % pool.size
            val newEntities = (0 until count).map { i ->
                // Coprime stride guarantees 5 completely distinct engines across all 65 per batch
                val eng = pool[(start + i * 13) % pool.size]
                val seed = ((baseTime + i * 7919L + eng.ordinal * 1301L) and 0x7FFFFFL) + 1200L
                val rec = SeedCodec.recipeFromSeed(eng, seed).copy(
                    id = "fresh_${baseTime}_$i",
                    isStarter = false,
                    isUnseenNew = true
                )
                RecipeEntity(
                    id = rec.id,
                    seedCode = rec.code,
                    engine = rec.engine.name,
                    title = rec.title,
                    recipeJson = SeedCodec.toJson(rec),
                    isFavorite = false,
                    isStarter = false,
                    isUnseenNew = true,
                    createdAt = baseTime + i,
                    lastUsedAt = baseTime + i
                )
            }
            dao.insertRecipesIgnore(newEntities)
            withContext(Dispatchers.Main) {
                haptics.trigger(TactileEvent.SETTLED_PULSE)
                showToast("$count fresh designs added at top!")
            }
        }
    }

    fun markRecipeSeen(recipe: WallpaperRecipe) {
        if (!recipe.isUnseenNew || recipe.id.isBlank()) return
        viewModelScope.launch(Dispatchers.IO) {
            dao.markRecipeSeen(recipe.id)
        }
    }

    fun markAllSeen() {
        viewModelScope.launch(Dispatchers.IO) {
            dao.markAllSeen()
            withContext(Dispatchers.Main) {
                haptics.trigger(TactileEvent.CONFIRM_TICK)
                showToast("All marked as seen")
            }
        }
    }

    fun decodeQrFromUri(uri: Uri): Boolean {
        viewModelScope.launch(Dispatchers.IO) {
            val bmp = runCatching {
                app.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
            val payload = bmp?.let { QrCodec.decodeQr(it).also { _ -> bmp.recycle() } }
            val recipe = payload?.let { SeedCodec.fromQrPayload(it) }
            withContext(Dispatchers.Main) {
                if (recipe != null) {
                    openInStudio(recipe)
                    logHistory(recipe, HistorySource.IMPORT)
                    showToast("Imported ${recipe.code}")
                } else {
                    haptics.trigger(TactileEvent.WARNING_BUZZ)
                    showToast("No valid SeedWall QR found")
                }
            }
        }
        return true
    }

    fun decodeQrFromBitmap(bitmap: Bitmap) {
        viewModelScope.launch(Dispatchers.IO) {
            val payload = QrCodec.decodeQr(bitmap)
            val recipe = payload?.let { SeedCodec.fromQrPayload(it) }
            withContext(Dispatchers.Main) {
                if (recipe != null) {
                    openInStudio(recipe)
                    logHistory(recipe, HistorySource.IMPORT)
                    showToast("Imported ${recipe.code}")
                } else {
                    haptics.trigger(TactileEvent.WARNING_BUZZ)
                    showToast("No valid SeedWall QR found")
                }
            }
        }
    }

    fun importSeedCodeText(code: String): Boolean {
        val recipe = SeedCodec.fromQrPayload(code)
        return if (recipe != null) {
            openInStudio(recipe)
            logHistory(recipe, HistorySource.IMPORT)
            true
        } else {
            haptics.trigger(TactileEvent.WARNING_BUZZ)
            false
        }
    }

    // Auto-scheduler actions
    fun updateAutoEnabled(enabled: Boolean, intervalHours: Int) {
        viewModelScope.launch {
            prefsMgr.updateAutoConfig(enabled = enabled, intervalHours = intervalHours)
            if (enabled) {
                prefsMgr.setNextRunAt(AutoCatchUpLogic.computeNextRun(System.currentTimeMillis(), intervalHours))
            }
            AutoScheduler.schedule(app, intervalHours, enabled)
            haptics.trigger(TactileEvent.CONFIRM_TICK)
        }
    }

    fun updateAutoTarget(target: WallpaperTarget) {
        viewModelScope.launch {
            prefsMgr.updateAutoConfig(target = target)
            haptics.trigger(TactileEvent.SLIDER_DETENT)
        }
    }

    fun updateAutoPool(pool: AutoPool, collectionId: String? = null) {
        viewModelScope.launch {
            prefsMgr.updateAutoConfig(
                pool = pool,
                collectionId = collectionId,
                clearCollectionId = pool != AutoPool.COLLECTION
            )
            haptics.trigger(TactileEvent.SLIDER_DETENT)
        }
    }

    fun updateAutoMode(mode: AutoMode) {
        viewModelScope.launch {
            prefsMgr.updateAutoConfig(mode = mode)
            haptics.trigger(TactileEvent.SLIDER_DETENT)
        }
    }

    fun triggerAutoChangeNow(appliedMsg: String, undoLabel: String) {
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = AutoScheduler.runChangeNow(app, force = true)
            if (res?.oemLockBlocked == true) {
                haptics.trigger(TactileEvent.WARNING_BUZZ)
            } else {
                haptics.trigger(TactileEvent.SETTLED_PULSE)
            }
            showToast(appliedMsg, undoLabel) { undoLastWallpaperChange() }
            _isBusy.value = false
        }
    }

    fun undoLastWallpaperChange() {
        viewModelScope.launch {
            val prevJson = prefsMgr.getSnapshot().autoPreviousRecipeJson ?: return@launch
            val prev = SeedCodec.fromJson(prevJson) ?: return@launch
            WallpaperApplier.applyRecipe(app, prev, prefsMgr.getSnapshot().autoTarget)
            prefsMgr.setActiveRecipe(prevJson, savePrevious = false)
            haptics.trigger(TactileEvent.CONFIRM_TICK)
            showToast("Restored ${prev.code}")
        }
    }

    // Collections & history
    fun createCollection(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            dao.upsertCollection(CollectionEntity(id = "col_${UUID.randomUUID()}", name = clean))
            haptics.trigger(TactileEvent.CONFIRM_TICK)
        }
    }

    fun deleteCollection(entity: CollectionEntity, undoLabel: String, removedMsg: String) {
        viewModelScope.launch {
            dao.deleteCollection(entity.id)
            haptics.trigger(TactileEvent.WARNING_BUZZ)
            showToast(removedMsg, undoLabel) {
                viewModelScope.launch { dao.upsertCollection(entity) }
            }
        }
    }

    fun addRecipeToCollection(collectionId: String, recipe: WallpaperRecipe) {
        viewModelScope.launch {
            val rid = recipe.id.ifBlank { "custom_${recipe.code}_${recipe.seed}" }
            if (dao.getRecipeById(rid) == null) {
                dao.upsertRecipe(
                    RecipeEntity(
                        id = rid,
                        seedCode = recipe.code,
                        engine = recipe.engine.name,
                        title = recipe.title.ifBlank { recipe.code },
                        recipeJson = SeedCodec.toJson(recipe.copy(id = rid)),
                        isFavorite = recipe.isFavorite,
                        isStarter = recipe.isStarter
                    )
                )
            }
            dao.addItemToCollection(CollectionItemEntity(collectionId, rid))
            haptics.trigger(TactileEvent.CONFIRM_TICK)
            showToast("Added to collection")
        }
    }

    fun clearHistory(removedMsg: String, undoLabel: String) {
        viewModelScope.launch {
            val backup = dao.getHistoryOnce()
            dao.clearHistory()
            haptics.trigger(TactileEvent.WARNING_BUZZ)
            showToast(removedMsg, undoLabel) {
                viewModelScope.launch {
                    backup.forEach { dao.insertHistory(it.copy(id = 0)) }
                }
            }
        }
    }

    // Settings
    fun setTheme(mode: ThemeMode) = viewModelScope.launch { prefsMgr.setTheme(mode); haptics.trigger(TactileEvent.CONFIRM_TICK) }
    fun setPaletteTheme(palette: M3ePaletteTheme) = viewModelScope.launch { prefsMgr.setPaletteTheme(palette); haptics.trigger(TactileEvent.CONFIRM_TICK) }
    fun setNavBarStyle(style: NavBarStyle) = viewModelScope.launch { prefsMgr.setNavBarStyle(style); haptics.trigger(TactileEvent.SETTLED_PULSE) }
    fun setCompactGrid(compact: Boolean) = viewModelScope.launch { prefsMgr.setCompactGrid(compact); haptics.trigger(TactileEvent.SLIDER_DETENT) }
    fun setLanguage(code: String) = viewModelScope.launch { prefsMgr.setLanguage(code); haptics.trigger(TactileEvent.CONFIRM_TICK) }
    fun completeOnboarding() = viewModelScope.launch { prefsMgr.setOnboardingDone(true); haptics.trigger(TactileEvent.SETTLED_PULSE) }
    fun setLaunchAnim(enabled: Boolean) = viewModelScope.launch { prefsMgr.setLaunchAnim(enabled); haptics.trigger(TactileEvent.CONFIRM_TICK) }
    fun setHaptics(enabled: Boolean) = viewModelScope.launch { prefsMgr.setHaptics(enabled); if (enabled) haptics.trigger(TactileEvent.CONFIRM_TICK) }
    fun setSounds(enabled: Boolean) = viewModelScope.launch { prefsMgr.setSounds(enabled); haptics.soundsEnabled = enabled; if (enabled) haptics.trigger(TactileEvent.CONFIRM_TICK) }
    fun setExportFormat(fmt: ExportFormat) = viewModelScope.launch { prefsMgr.setExportFormat(fmt); haptics.trigger(TactileEvent.CONFIRM_TICK) }
    fun setBlurOverride(enabled: Boolean, warningAccepted: Boolean = false) = viewModelScope.launch {
        prefsMgr.setBlurOverride(enabled, warningAccepted)
        haptics.trigger(if (enabled) TactileEvent.SETTLED_PULSE else TactileEvent.CONFIRM_TICK)
    }

    // Backup & Restore
    fun exportBackupJson() {
        viewModelScope.launch(Dispatchers.IO) {
            val json = BackupManager.serialize(
                recipes = dao.getAllRecipesOnce(),
                collections = dao.getCollectionsOnce(),
                collectionItems = dao.getAllCollectionItemsOnce(),
                history = dao.getHistoryOnce(),
                prefs = prefsMgr.getSnapshot()
            )
            GalleryExporter.shareBackupJson(app, json)
        }
    }

    fun restoreBackupFromUri(uri: Uri, successMsg: String, errorMsg: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val raw = runCatching {
                app.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull().orEmpty()
            when (val res = BackupManager.parseAndValidate(raw)) {
                is BackupParseResult.Success -> {
                    val b = res.bundle
                    b.recipes.forEach { dao.upsertRecipe(it) }
                    b.collections.forEach { dao.upsertCollection(it) }
                    b.collectionItems.forEach { dao.addItemToCollection(it) }
                    b.history.forEach { dao.insertHistory(it) }
                    dao.pruneHistory()
                    prefsMgr.setTheme(b.themeMode)
                    prefsMgr.setLanguage(b.languageCode)
                    prefsMgr.setExportFormat(b.exportFormat)
                    prefsMgr.updateAutoConfig(
                        enabled = b.autoEnabled,
                        intervalHours = b.autoIntervalHours,
                        target = b.autoTarget,
                        pool = b.autoPool,
                        mode = b.autoMode
                    )
                    AutoScheduler.schedule(app, b.autoIntervalHours, b.autoEnabled)
                    withContext(Dispatchers.Main) {
                        haptics.trigger(TactileEvent.SETTLED_PULSE)
                        showToast(successMsg)
                    }
                }
                is BackupParseResult.Error -> {
                    withContext(Dispatchers.Main) {
                        haptics.trigger(TactileEvent.WARNING_BUZZ)
                        showToast("$errorMsg: ${res.reason}")
                    }
                }
            }
        }
    }


    fun setEdgeBlur(enabled: Boolean) = viewModelScope.launch {
        prefsMgr.setEdgeBlur(enabled)
        haptics.trigger(TactileEvent.CONFIRM_TICK)
    }
}
