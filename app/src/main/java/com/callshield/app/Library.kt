package com.callshield.app

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import org.json.JSONObject
import java.io.File

object Library {
    fun root(c: Context) = File(c.getExternalFilesDir(null), "recordings")
    fun all(c: Context) = root(c).walk().filter { it.extension == "m4a" || it.extension == "mp4" }.toList()
    private fun metaFile(f: File) = File(f.parentFile, f.nameWithoutExtension + ".json")
    fun meta(f: File): JSONObject =
        try { JSONObject(metaFile(f).readText()) } catch (_: Exception) { JSONObject() }
    fun put(f: File, key: String, value: Any) = metaFile(f).writeText(meta(f).put(key, value).toString())
    fun delete(f: File) { metaFile(f).delete(); f.delete() }

    fun isExcluded(c: Context, number: String): Boolean {
        val n = number.filter { it.isDigit() }.takeLast(10)
        if (n.isEmpty()) return false
        return PreferenceManager(c).excluded.split(",", "\n")
            .any { it.filter { d -> d.isDigit() }.takeLast(10) == n }
    }

    fun cleanOld(c: Context) {
        val days = PreferenceManager(c).keepDays
        if (days <= 0) return
        val limit = System.currentTimeMillis() - days * 86_400_000L
        all(c).filter { it.lastModified() < limit && !meta(it).optBoolean("fav") }.forEach { delete(it) }
    }

    fun share(c: Context, f: File) {
        val uri = FileProvider.getUriForFile(c, c.packageName + ".files", f)
        val send = Intent(Intent.ACTION_SEND).setType("audio/mp4")
            .putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        c.startActivity(Intent.createChooser(send, "Share recording"))
    }

    fun export(c: Context): String {
        if (Build.VERSION.SDK_INT < 29) return "Export needs Android 10 or newer."
        var count = 0
        all(c).forEach { f ->
            try {
                val v = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, f.name)
                    put(MediaStore.Downloads.MIME_TYPE, "audio/mp4")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/CallShield")
                }
                val uri = c.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v) ?: return@forEach
                c.contentResolver.openOutputStream(uri)?.use { out -> f.inputStream().use { it.copyTo(out) } }
                count++
            } catch (_: Exception) {}
        }
        return "Exported $count files to Downloads/CallShield"
    }
}
