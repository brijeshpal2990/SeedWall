package com.seedwall.app.automation

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.util.DisplayMetrics
import android.view.WindowManager
import com.seedwall.app.domain.model.WallpaperRecipe
import com.seedwall.app.domain.model.WallpaperTarget
import com.seedwall.app.domain.render.ProceduralRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ApplyResult(
    val homeApplied: Boolean,
    val lockApplied: Boolean,
    val oemLockBlocked: Boolean = false,
    val errorMessage: String? = null
)

object WallpaperApplier {
    fun getDeviceResolution(context: Context): Pair<Int, Int> {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val dm = DisplayMetrics()
        @Suppress("DEPRECATION")
        wm.defaultDisplay.getRealMetrics(dm)
        val w = dm.widthPixels.coerceIn(720, 2160)
        val h = dm.heightPixels.coerceIn(1280, 3840)
        return w to h
    }

    suspend fun applyRecipe(
        context: Context,
        recipe: WallpaperRecipe,
        target: WallpaperTarget,
        pairMode: Boolean = false
    ): ApplyResult = withContext(Dispatchers.Default) {
        val mgr = WallpaperManager.getInstance(context)
        val (w, h) = getDeviceResolution(context)

        var homeOk = false
        var lockOk = false
        var lockBlocked = false
        var lastError: String? = null

        val (lockBmp, homeBmp) = try {
            if (pairMode && target == WallpaperTarget.BOTH) {
                ProceduralRenderer.renderPair(context, recipe, w, h)
            } else {
                val single = ProceduralRenderer.renderBitmap(context, recipe, w, h)
                single to single
            }
        } catch (_: OutOfMemoryError) {
            val safe = ProceduralRenderer.renderBitmap(context, recipe, (w * 0.72f).toInt(), (h * 0.72f).toInt())
            safe to safe
        }

        try {
            if (target == WallpaperTarget.HOME || target == WallpaperTarget.BOTH) {
                runCatching {
                    mgr.setBitmap(homeBmp, null, true, WallpaperManager.FLAG_SYSTEM)
                    homeOk = true
                }.onFailure { lastError = it.message }
            }
            if (target == WallpaperTarget.LOCK || target == WallpaperTarget.BOTH) {
                runCatching {
                    mgr.setBitmap(lockBmp, null, true, WallpaperManager.FLAG_LOCK)
                    lockOk = true
                }.onFailure {
                    lockBlocked = true
                    if (lastError == null) lastError = it.message
                }
            }
        } finally {
            if (!lockBmp.isRecycled) lockBmp.recycle()
            if (homeBmp !== lockBmp && !homeBmp.isRecycled) homeBmp.recycle()
        }

        ApplyResult(
            homeApplied = homeOk,
            lockApplied = lockOk,
            oemLockBlocked = lockBlocked,
            errorMessage = lastError
        )
    }
}
