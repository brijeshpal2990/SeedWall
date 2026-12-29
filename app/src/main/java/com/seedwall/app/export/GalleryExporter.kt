package com.seedwall.app.export

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.seedwall.app.data.db.SavedExportEntity
import com.seedwall.app.data.db.SeedWallDatabase
import com.seedwall.app.domain.model.ExportFormat
import com.seedwall.app.domain.model.ExportSizePreset
import com.seedwall.app.domain.model.WallpaperRecipe
import com.seedwall.app.domain.render.ProceduralRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class ExportOutcome(
    val uri: Uri,
    val displayName: String,
    val sizeBytes: Long,
    val widthPx: Int,
    val heightPx: Int
)

object GalleryExporter {
    fun estimateSizeMb(width: Int, height: Int, format: ExportFormat): Float {
        val pixels = (width.toLong() * height.toLong()).toFloat()
        return if (format == ExportFormat.PNG) {
            (pixels / 8_294_400f) * 3.8f
        } else {
            (pixels / 8_294_400f) * 1.1f
        }
    }

    suspend fun saveWallpaper(
        context: Context,
        recipe: WallpaperRecipe,
        preset: ExportSizePreset,
        format: ExportFormat,
        customSuffix: String = ""
    ): ExportOutcome? = withContext(Dispatchers.IO) {
        val bmp = ProceduralRenderer.renderBitmap(context, recipe, preset.width, preset.height)
        try {
            saveBitmapInternal(context, bmp, recipe.code, format, customSuffix)
        } finally {
            bmp.recycle()
        }
    }

    suspend fun saveLockAndHomePair(
        context: Context,
        recipe: WallpaperRecipe,
        preset: ExportSizePreset,
        format: ExportFormat
    ): List<ExportOutcome> = withContext(Dispatchers.IO) {
        val (lockBmp, homeBmp) = ProceduralRenderer.renderPair(context, recipe, preset.width, preset.height)
        try {
            val out = mutableListOf<ExportOutcome>()
            saveBitmapInternal(context, lockBmp, recipe.code, format, "_lock")?.let { out += it }
            saveBitmapInternal(context, homeBmp, recipe.code, format, "_home")?.let { out += it }
            out
        } finally {
            lockBmp.recycle()
            homeBmp.recycle()
        }
    }

    private suspend fun saveBitmapInternal(
        context: Context,
        bitmap: Bitmap,
        seedCode: String,
        format: ExportFormat,
        suffix: String
    ): ExportOutcome? {
        val ts = System.currentTimeMillis()
        val safeCode = seedCode.replace("-", "_")
        val fileName = "SeedWall_${safeCode}${suffix}_$ts.${format.ext}"
        val compressFmt = if (format == ExportFormat.PNG) {
            Bitmap.CompressFormat.PNG
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Bitmap.CompressFormat.WEBP_LOSSY
            else @Suppress("DEPRECATION") Bitmap.CompressFormat.WEBP
        }
        val quality = if (format == ExportFormat.PNG) 100 else 92

        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, format.mime)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/SeedWall")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        var sizeBytes = 0L
        runCatching {
            resolver.openOutputStream(uri)?.use { stream ->
                bitmap.compress(compressFmt, quality, stream)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            resolver.openAssetFileDescriptor(uri, "r")?.use { sizeBytes = it.length.coerceAtLeast(0L) }
        }.onFailure {
            resolver.delete(uri, null, null)
            return null
        }

        SeedWallDatabase.get(context).dao().insertSavedExport(
            SavedExportEntity(
                seedCode = seedCode,
                displayName = fileName,
                mediaUri = uri.toString(),
                mimeType = format.mime,
                widthPx = bitmap.width,
                heightPx = bitmap.height,
                sizeBytes = sizeBytes
            )
        )
        return ExportOutcome(uri, fileName, sizeBytes, bitmap.width, bitmap.height)
    }

    suspend fun shareWallpaperViaSheet(
        context: Context,
        recipe: WallpaperRecipe,
        format: ExportFormat = ExportFormat.PNG
    ) = withContext(Dispatchers.IO) {
        val bmp = ProceduralRenderer.renderBitmap(context, recipe, 1080, 1920)
        val dir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(dir, "SeedWall_${recipe.code}.${format.ext}")
        FileOutputStream(file).use { out ->
            val cf = if (format == ExportFormat.PNG) Bitmap.CompressFormat.PNG
            else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Bitmap.CompressFormat.WEBP_LOSSY
            else @Suppress("DEPRECATION") Bitmap.CompressFormat.WEBP
            bmp.compress(cf, 95, out)
        }
        bmp.recycle()
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = format.mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "SeedWall · ${recipe.code}")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, "Share Wallpaper").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    fun shareSeedCodeText(context: Context, seedCode: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, "SeedWall seed code: $seedCode")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Share Seed Code").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }

    fun shareBackupJson(context: Context, jsonContent: String) {
        val dir = File(context.cacheDir, "backups").apply { mkdirs() }
        val file = File(dir, "seedwall_backup_${System.currentTimeMillis()}.json")
        file.writeText(jsonContent)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Export SeedWall Backup").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        })
    }
}
