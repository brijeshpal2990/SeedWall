package com.seedwall.app.automation

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Paint
import android.os.Handler
import android.os.Looper
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import com.seedwall.app.data.prefs.PreferencesManager
import com.seedwall.app.data.recipes.StarterRecipes
import com.seedwall.app.domain.render.ProceduralRenderer
import com.seedwall.app.domain.seed.SeedCodec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Optional lightweight WallpaperService live engine for users who prefer OS-hosted
 * scheduled rotation / dynamic time-of-day updates without periodic wakeups.
 */
class SeedWallLiveService : WallpaperService() {
    override fun onCreateEngine(): Engine = SeedWallEngine()

    inner class SeedWallEngine : Engine() {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        private val handler = Handler(Looper.getMainLooper())
        private var currentBitmap: Bitmap? = null
        private var visible = false

        private val refreshRunnable = object : Runnable {
            override fun run() {
                if (!visible) return
                renderLatest()
                handler.postDelayed(this, 60_000L * 15L) // calm 15-min battery-friendly refresh
            }
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.visible = visible
            handler.removeCallbacks(refreshRunnable)
            if (visible) {
                renderLatest()
                handler.postDelayed(refreshRunnable, 60_000L * 15L)
            }
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            renderLatest()
        }

        override fun onDestroy() {
            handler.removeCallbacks(refreshRunnable)
            scope.cancel()
            currentBitmap?.recycle()
            currentBitmap = null
            super.onDestroy()
        }

        private fun renderLatest() {
            val holder = surfaceHolder
            val frame = holder.surfaceFrame
            if (frame.width() <= 0 || frame.height() <= 0) return

            scope.launch {
                val prefs = PreferencesManager(applicationContext).getSnapshot()
                val now = System.currentTimeMillis()
                val recipe = if (prefs.autoEnabled && AutoCatchUpLogic.isOverdue(true, prefs.autoLastRunAt, prefs.autoIntervalHours, now)) {
                    val next = AutoScheduler.pickNextRecipe(applicationContext, prefs, now)
                    PreferencesManager(applicationContext).recordAutoRun(
                        now = now,
                        nextRunAt = AutoCatchUpLogic.computeNextRun(now, prefs.autoIntervalHours),
                        previousRecipeJson = prefs.activeRecipeJson,
                        newRecipeJson = SeedCodec.toJson(next)
                    )
                    next
                } else {
                    prefs.activeRecipeJson?.let { SeedCodec.fromJson(it) } ?: StarterRecipes.buildAll().first()
                }

                val bmp = ProceduralRenderer.renderBitmap(applicationContext, recipe, frame.width(), frame.height())
                val canvas = runCatching { holder.lockCanvas() }.getOrNull()
                if (canvas != null) {
                    try {
                        canvas.drawBitmap(bmp, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
                    } finally {
                        holder.unlockCanvasAndPost(canvas)
                    }
                }
                currentBitmap?.recycle()
                currentBitmap = bmp
            }
        }
    }

    companion object {
        fun launchLiveWallpaperPicker(context: Context) {
            val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
                putExtra(
                    WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                    ComponentName(context, SeedWallLiveService::class.java)
                )
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }
        }
    }
}
