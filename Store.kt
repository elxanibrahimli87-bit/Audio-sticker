package com.sesli.sticker

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import java.io.File

object Store {
    const val MAX_STICKERS = 30

    fun root(c: Context) = File(c.filesDir, "packs").also { it.mkdirs() }

    fun packs(c: Context): List<File> =
        root(c).listFiles { f -> f.isDirectory }?.sortedBy { it.name.lowercase() } ?: emptyList()

    fun create(c: Context, name: String): File? {
        val clean = name.trim().replace(Regex("[^\\p{L}\\p{N} _-]"), "")
        if (clean.isEmpty()) return null
        return File(root(c), clean).also { it.mkdirs() }
    }

    fun stickers(pack: File): List<File> =
        pack.listFiles { f -> f.extension == "mp4" }?.sortedBy { it.name } ?: emptyList()

    fun saveToGallery(c: Context, file: File, folder: String): Uri? {
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, "${folder}_${file.name}")
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            put(MediaStore.Video.Media.RELATIVE_PATH, "Movies/SesliSticker/$folder")
        }
        val uri = c.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return null
        c.contentResolver.openOutputStream(uri)?.use { o -> file.inputStream().use { it.copyTo(o) } }
        return uri
    }
}
