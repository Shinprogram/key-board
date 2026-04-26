package com.shinprogram.keyboard.data

import android.content.Context
import android.graphics.Bitmap
import java.io.File
import java.io.FileOutputStream

/**
 * Stickers are stored as transparent PNGs in the app's internal storage:
 *   filesDir/stickers/<timestamp>.png
 *
 * The folder is exposed via FileProvider so we can share images out via
 * commitContent (when the receiving editor supports image input) or via
 * the standard share sheet as a fallback.
 */
object StickerRepository {

    private const val DIR_NAME = "stickers"

    fun stickersDir(context: Context): File {
        val dir = File(context.filesDir, DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun listStickers(context: Context): List<File> {
        return stickersDir(context).listFiles { f -> f.isFile && f.extension.equals("png", true) }
            ?.sortedByDescending { it.lastModified() }
            ?: emptyList()
    }

    fun saveSticker(context: Context, bitmap: Bitmap): File {
        val dir = stickersDir(context)
        val out = File(dir, "sticker_${System.currentTimeMillis()}.png")
        FileOutputStream(out).use { os ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, os)
            os.flush()
        }
        return out
    }

    fun delete(file: File): Boolean {
        return file.exists() && file.delete()
    }
}
