package com.edgemind.models

import android.app.ActivityManager
import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import com.edgemind.llm.Http
import java.io.File

/** Downloads, lists and deletes local GGUF models. Downloads use the system DownloadManager
 *  so they survive the app being closed and show progress in the notification shade. */
class ModelManager(private val context: Context) {
    private val dm = context.getSystemService(DownloadManager::class.java)
    private val prefs = context.getSharedPreferences("models", Context.MODE_PRIVATE)
    private val ollama = OllamaRegistry(Http.client)

    val dir: File get() = context.getExternalFilesDir("models")!!.apply { mkdirs() }

    data class Progress(val fileName: String, val downloaded: Long, val total: Long, val failed: Boolean)

    /** Models whose download has finished. */
    fun installed(): List<File> {
        val busy = activeDownloads().map { it.fileName }.toSet()
        return dir.listFiles { f -> f.extension == "gguf" && f.name !in busy && f.length() > 0 }
            ?.sortedBy { it.name }.orEmpty()
    }

    fun activeDownloads(): List<Progress> {
        val ids = prefs.getStringSet(KEY_IDS, emptySet())!!.mapNotNull { it.toLongOrNull() }
        if (ids.isEmpty()) return emptyList()
        val out = mutableListOf<Progress>()
        val done = mutableSetOf<Long>()
        dm.query(DownloadManager.Query().setFilterById(*ids.toLongArray()))?.use { c ->
            while (c.moveToNext()) {
                val id = c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_ID))
                val status = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))
                val name = Uri.parse(c.getString(c.getColumnIndexOrThrow(DownloadManager.COLUMN_LOCAL_URI)) ?: "").lastPathSegment
                    ?: c.getString(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TITLE))
                when (status) {
                    DownloadManager.STATUS_SUCCESSFUL -> done += id
                    DownloadManager.STATUS_FAILED -> {
                        done += id
                        File(dir, name).delete()
                        out += Progress(name, 0, 0, failed = true)
                    }
                    else -> out += Progress(
                        name,
                        c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)),
                        c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)),
                        failed = false,
                    )
                }
            }
        }
        if (done.isNotEmpty()) prefs.edit().putStringSet(KEY_IDS, (ids - done).map { it.toString() }.toSet()).apply()
        return out
    }

    fun download(entry: ModelEntry) = enqueue(entry.source, entry.fileName, entry.name)

    /** Accepts an https URL to a .gguf file, or an Ollama name such as "qwen3:1.7b". */
    suspend fun downloadCustom(source: String) {
        val s = source.trim()
        if (s.startsWith("http://") || s.startsWith("https://")) {
            val name = Uri.parse(s).lastPathSegment?.takeIf { it.endsWith(".gguf") }
                ?: error("URL must point to a .gguf file")
            enqueue(s, name, name)
        } else {
            val blob = ollama.resolve(s)
            enqueue(blob.url, OllamaRegistry.fileNameFor(s), "Ollama $s")
        }
    }

    private fun enqueue(url: String, fileName: String, title: String) {
        File(dir, fileName).delete()
        val req = DownloadManager.Request(Uri.parse(url))
            .setTitle(fileName)
            .setDescription(title)
            .setDestinationInExternalFilesDir(context, "models", fileName)
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
        val id = dm.enqueue(req)
        val ids = prefs.getStringSet(KEY_IDS, emptySet())!! + id.toString()
        prefs.edit().putStringSet(KEY_IDS, ids).apply()
    }

    fun delete(file: File) = file.delete()

    fun deviceRamGb(): Double {
        val mi = ActivityManager.MemoryInfo()
        context.getSystemService(ActivityManager::class.java).getMemoryInfo(mi)
        return mi.totalMem / 1e9
    }

    private companion object { const val KEY_IDS = "download_ids" }
}
