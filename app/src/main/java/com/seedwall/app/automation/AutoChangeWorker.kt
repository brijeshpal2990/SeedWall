package com.seedwall.app.automation

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.seedwall.app.data.db.SeedHistoryEntity
import com.seedwall.app.data.db.SeedWallDatabase
import com.seedwall.app.data.prefs.PreferencesManager
import com.seedwall.app.data.prefs.UserPreferences
import com.seedwall.app.domain.model.AutoPool
import com.seedwall.app.domain.model.DynamicMode
import com.seedwall.app.domain.model.EngineType
import com.seedwall.app.domain.model.HistorySource
import com.seedwall.app.domain.model.WallpaperRecipe
import com.seedwall.app.domain.seed.SeedCodec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

/**
 * Pure helper for idempotent time-diff catch-up checks (unit-testable).
 */
object AutoCatchUpLogic {
    fun isOverdue(
        enabled: Boolean,
        lastRunAtMillis: Long,
        intervalHours: Int,
        nowMillis: Long
    ): Boolean {
        if (!enabled || intervalHours <= 0) return false
        if (lastRunAtMillis <= 0L) return true
        val intervalMs = intervalHours.toLong() * 3_600_000L
        return (nowMillis - lastRunAtMillis) >= intervalMs
    }

    fun computeNextRun(nowMillis: Long, intervalHours: Int): Long =
        nowMillis + intervalHours.coerceIn(1, 24).toLong() * 3_600_000L
}

object AutoScheduler {
    private const val WORK_NAME = "seedwall_auto_change"

    fun schedule(context: Context, intervalHours: Int, enabled: Boolean) {
        val wm = WorkManager.getInstance(context)
        if (!enabled) {
            wm.cancelUniqueWork(WORK_NAME)
            return
        }
        val clamped = intervalHours.coerceIn(1, 24).toLong()
        val request = PeriodicWorkRequestBuilder<AutoChangeWorker>(clamped, TimeUnit.HOURS)
            .setInitialDelay(clamped, TimeUnit.HOURS)
            .build()
        wm.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    suspend fun pickNextRecipe(context: Context, prefs: UserPreferences, nowMillis: Long): WallpaperRecipe {
        val dao = SeedWallDatabase.get(context).dao()
        return when (prefs.autoPool) {
            AutoPool.FAVORITES -> {
                val favs = dao.getFavoritesOnce()
                val chosen = favs.randomOrNull()
                chosen?.let { SeedCodec.fromJson(it.recipeJson) }
                    ?: SeedCodec.recipeFromSeed(EngineType.entries[(nowMillis / 1000L % EngineType.entries.size).toInt()], nowMillis)
            }
            AutoPool.COLLECTION -> {
                val cid = prefs.autoCollectionId
                val items = if (cid != null) dao.getRecipesInCollectionOnce(cid) else emptyList()
                items.randomOrNull()?.let { SeedCodec.fromJson(it.recipeJson) }
                    ?: SeedCodec.recipeFromSeed(EngineType.entries[(nowMillis / 1000L % EngineType.entries.size).toInt()], nowMillis)
            }
            AutoPool.DYNAMIC -> {
                val modes = listOf(DynamicMode.TIME_OF_DAY, DynamicMode.MOON_PHASE, DynamicMode.YEAR_PROGRESS)
                val mode = modes[((nowMillis / 3_600_000L) % modes.size).toInt()]
                SeedCodec.recipeFromSeed(EngineType.COSMO, nowMillis % 99999L).copy(
                    dynamicMode = mode,
                    amoledBlack = mode != DynamicMode.TIME_OF_DAY
                )
            }
            AutoPool.RANDOM -> {
                val engines = EngineType.entries
                val eng = engines[((nowMillis / 37L) % engines.size).toInt().coerceAtLeast(0)]
                SeedCodec.recipeFromSeed(eng, nowMillis % 999_999L + 17L)
            }
        }
    }

    suspend fun runChangeNow(context: Context, force: Boolean = false): ApplyResult? {
        val prefsMgr = PreferencesManager(context)
        val prefs = prefsMgr.getSnapshot()
        val now = System.currentTimeMillis()
        if (!force && !AutoCatchUpLogic.isOverdue(prefs.autoEnabled, prefs.autoLastRunAt, prefs.autoIntervalHours, now)) {
            return null
        }

        val next = pickNextRecipe(context, prefs, now)
        val nextJson = SeedCodec.toJson(next)
        val result = WallpaperApplier.applyRecipe(context, next, prefs.autoTarget)
        if (result.oemLockBlocked) {
            prefsMgr.setOemLockBlocked(true)
        }
        val nextRunAt = AutoCatchUpLogic.computeNextRun(now, prefs.autoIntervalHours)
        prefsMgr.recordAutoRun(
            now = now,
            nextRunAt = nextRunAt,
            previousRecipeJson = prefs.activeRecipeJson,
            newRecipeJson = nextJson
        )
        val dao = SeedWallDatabase.get(context).dao()
        dao.insertHistory(
            SeedHistoryEntity(
                seedCode = next.code,
                engine = next.engine.name,
                recipeJson = nextJson,
                source = HistorySource.AUTO_CHANGE.name,
                appliedTarget = prefs.autoTarget.name,
                timestamp = now
            )
        )
        dao.pruneHistory()
        return result
    }
}

class AutoChangeWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        return runCatching {
            AutoScheduler.runChangeNow(applicationContext, force = true)
            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = PreferencesManager(context).getSnapshot()
                if (prefs.autoEnabled) {
                    AutoScheduler.schedule(context, prefs.autoIntervalHours, true)
                    AutoScheduler.runChangeNow(context, force = false)
                }
            } finally {
                pending.finish()
            }
        }
    }
}
