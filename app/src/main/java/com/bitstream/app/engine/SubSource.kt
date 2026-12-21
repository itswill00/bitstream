package com.bitstream.app.engine

import android.content.Context
import com.lagradost.cloudstream3.app
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.util.Locale

/**
 * SubSource client (subsource.net), ported from CloudStream's provider.
 *
 * Keyless: the public API needs no account or key. It only searches by IMDb id,
 * so titles without one fall back to the other providers. The API also does not
 * filter by language or episode, so results are narrowed locally.
 */
object SubSource {
    private const val API = "https://api.subsource.net/v1"

    data class Result(
        val link: String,
        val language: String,
        val name: String,
        val hearingImpaired: Boolean = false
    )

    suspend fun search(
        language: String? = null,
        imdbId: Int? = null,
        season: Int? = null,
        episode: Int? = null,
        isTv: Boolean = false
    ): List<Result> = withContext(Dispatchers.IO) {
        catchingCancellation {
            if ((imdbId ?: 0) <= 0) return@catchingCancellation emptyList()
            val requested = SubtitleLanguages.englishName(language)

            val searchText = app.post(
                url = "$API/movie/search",
                json = mapOf(
                    "includeSeasons" to false,
                    "limit" to 15,
                    "query" to String.format(Locale.US, "tt%07d", imdbId),
                    "signal" to "{}"
                )
            ).text
            val results = JSONObject(searchText).optJSONArray("results")
                ?: return@catchingCancellation emptyList()
            val first = results.optJSONObject(0) ?: return@catchingCancellation emptyList()
            val link = first.optString("link").takeIf { it.isNotBlank() }
                ?: return@catchingCancellation emptyList()

            val listText = app.get(url = "$API${link.replace("series", "subtitles")}").text
            val subtitles = JSONObject(listText).optJSONArray("subtitles")
                ?: return@catchingCancellation emptyList()

            val out = mutableListOf<Result>()
            for (i in 0 until subtitles.length()) {
                val sub = subtitles.optJSONObject(i) ?: continue
                if (sub.optString("release_type").equals("trailer", ignoreCase = true)) continue
                val fullName = sub.optString("language")
                if (requested != null && !fullName.equals(requested, ignoreCase = true)) continue
                val releaseInfo = sub.optString("release_info").takeIf { it.isNotBlank() } ?: continue
                if (isTv && ((season ?: 0) > 0 || (episode ?: 0) > 0)) {
                    val (parsedSeason, parsedEpisode) = parseSeasonEpisode(releaseInfo)
                    if ((season ?: 0) > 0 && parsedSeason != season) continue
                    if ((episode ?: 0) > 0 && parsedEpisode != episode) continue
                }
                val subLink = sub.optString("link").takeIf { it.isNotBlank() } ?: continue
                out.add(
                    Result(
                        link = subLink,
                        language = SubtitleLanguages.codeFromName(fullName) ?: "xx",
                        name = releaseInfo,
                        hearingImpaired = sub.optInt("hearing_impaired", 0) == 1
                    )
                )
                if (out.size >= 60) break
            }
            out
        }.getOrDefault(emptyList())
    }

    /** Parses SxxEyy, 1x05 or bare E05 forms; all case-insensitive. */
    internal fun parseSeasonEpisode(name: String): Pair<Int?, Int?> {
        val match = Regex(
            "(?i)(?:s(\\d{1,2})\\s*[._ -]?e(\\d{1,3})|(\\d{1,2})x(\\d{1,3})|(?<!\\d)e(\\d{1,3}))"
        ).find(name) ?: return null to null
        val season = match.groupValues[1].ifBlank { match.groupValues[3] }.toIntOrNull()
        val episode = match.groupValues[2].ifBlank { match.groupValues[4] }
            .ifBlank { match.groupValues[5] }.toIntOrNull()
        return season to episode
    }

    /** Resolves a result's download token and extracts the zip into the cache. */
    suspend fun download(context: Context, link: String, language: String): File? =
        withContext(Dispatchers.IO) {
            catchingCancellation {
                if (link.isBlank()) return@catchingCancellation null
                val detail = JSONObject(app.get("$API/subtitle/$link").text)
                val token = detail.optJSONObject("subtitle")?.optString("download_token")
                    ?.takeIf { it.isNotBlank() }
                    ?: return@catchingCancellation null
                val bytes = SubtitleFiles.readLimited(
                    app.get("$API/subtitle/download/$token").okhttpResponse.body
                ) ?: return@catchingCancellation null
                val file = SubtitleFiles.savePayload(context, "subsrc", language, bytes)
                if (file == null) AppLog.w("SubSource", "download did not return a subtitle")
                file
            }.getOrNull()
        }
}
