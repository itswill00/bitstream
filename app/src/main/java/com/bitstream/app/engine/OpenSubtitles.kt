package com.bitstream.app.engine

import android.content.Context
import com.lagradost.cloudstream3.app
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.URLEncoder
import java.util.zip.ZipInputStream

/**
 * Minimal OpenSubtitles client (same API shape CloudStream uses).
 *
 * Search needs only the public API key; downloading a file requires a free
 * OpenSubtitles account (username + password → bearer token).
 */
object OpenSubtitles {
    private const val HOST = "https://api.opensubtitles.com/api/v1"
    private const val API_KEY = "REDACTED_API_KEY"
    private const val USER_AGENT = "Bitstream v1.0"

    private val baseHeaders = mapOf(
        "user-agent" to USER_AGENT,
        "Api-Key" to API_KEY,
        "Content-Type" to "application/json",
        "Accept" to "application/json"
    )

    data class Result(
        val fileId: Int,
        val language: String,
        val name: String,
        val downloads: Int
    )

    suspend fun search(
        query: String,
        language: String? = null,
        season: Int? = null,
        episode: Int? = null
    ): List<Result> = withContext(Dispatchers.IO) {
        runCatching {
            if (query.isBlank()) return@runCatching emptyList()
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = buildString {
                append("$HOST/subtitles?query=$encoded")
                if (!language.isNullOrBlank()) append("&languages=$language")
                season?.takeIf { it > 0 }?.let { append("&season_number=$it") }
                episode?.takeIf { it > 0 }?.let { append("&episode_number=$it") }
            }
            val text = app.get(url, headers = baseHeaders).text
            val data = JSONObject(text).optJSONArray("data") ?: return@runCatching emptyList()
            val out = mutableListOf<Result>()
            for (i in 0 until data.length()) {
                val attributes = data.optJSONObject(i)?.optJSONObject("attributes") ?: continue
                val file = attributes.optJSONArray("files")?.optJSONObject(0) ?: continue
                val id = file.optInt("file_id")
                if (id == 0) continue
                out.add(
                    Result(
                        fileId = id,
                        language = attributes.optString("language"),
                        name = file.optString("file_name")
                            .ifBlank { attributes.optString("release") },
                        downloads = attributes.optInt("download_count")
                    )
                )
                if (out.size >= 40) break
            }
            out.distinctBy { it.fileId }
        }.getOrDefault(emptyList())
    }

    /** Returns a bearer token, or null when the credentials are rejected. */
    suspend fun login(username: String, password: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val response = app.post(
                url = "$HOST/login",
                headers = baseHeaders,
                json = mapOf("username" to username, "password" to password)
            )
            JSONObject(response.text).optString("token").takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    /** Downloads and extracts a subtitle file into the app cache. */
    suspend fun download(
        context: Context,
        fileId: Int,
        token: String,
        language: String
    ): File? = withContext(Dispatchers.IO) {
        runCatching {
            val response = app.post(
                url = "$HOST/download",
                headers = baseHeaders + ("Authorization" to "Bearer $token"),
                json = mapOf("file_id" to fileId.toString())
            )
            val link = JSONObject(response.text).optString("link")
            if (link.isBlank()) return@runCatching null

            val bytes = app.get(link).okhttpResponse.body?.bytes() ?: return@runCatching null
            val text = if (bytes.size > 4 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()) {
                unzipFirstSubtitle(bytes)
            } else {
                bytes.toString(Charsets.UTF_8)
            } ?: return@runCatching null
            if (text.isBlank()) return@runCatching null

            val dir = File(context.cacheDir, "subs").apply { mkdirs() }
            dir.listFiles()?.forEach { it.delete() }
            val file = File(dir, "sub_${fileId}_${language.ifBlank { "xx" }}.srt")
            file.writeText(text)
            file
        }.getOrNull()
    }

    private fun unzipFirstSubtitle(bytes: ByteArray): String? {
        ZipInputStream(bytes.inputStream()).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                val name = entry.name.lowercase()
                if (name.endsWith(".srt") || name.endsWith(".vtt") ||
                    name.endsWith(".ass") || name.endsWith(".ssa")
                ) {
                    return zip.readBytes().toString(Charsets.UTF_8)
                }
                entry = zip.nextEntry
            }
        }
        return null
    }
}
