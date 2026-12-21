package com.bitstream.app.data

import android.content.Context
import androidx.compose.runtime.mutableIntStateOf
import org.json.JSONArray
import org.json.JSONObject

/** One installed Stremio addon. Its manifest URL is encrypted at rest. */
data class StremioAddon(
    val id: String,
    val manifestUrl: String,
    val manifestJson: String,
    val name: String,
    val version: String?,
    val enabled: Boolean = true,
    val addedAt: Long = 0L
)

/**
 * Local Stremio addon list, backed by SharedPreferences (JSON). The manifest URL
 * can contain a configuration token or debrid key, so it is stored through
 * [SecureSecrets] instead of as plain text.
 */
object StremioStore {
    private const val PREFS = "bitstream_stremio"
    private const val KEY = "addons"
    private const val MAX = 50

    private val revisionState = mutableIntStateOf(0)
    private val lock = Any()

    /** Read this in Compose to recompose when the addon list changes. */
    val revision: Int get() = revisionState.intValue

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun all(ctx: Context): List<StremioAddon> = synchronized(lock) { allLocked(ctx) }

    private fun allLocked(ctx: Context): List<StremioAddon> {
        val raw = prefs(ctx).getString(KEY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                val id = o.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val manifestUrl = SecureSecrets.decode(ctx, o.optString("url"))
                    .takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val manifestJson = o.optString("manifest")
                    .takeIf { it.isNotBlank() } ?: return@mapNotNull null
                StremioAddon(
                    id = id,
                    manifestUrl = manifestUrl,
                    manifestJson = manifestJson,
                    name = o.optString("name").ifBlank { id },
                    version = o.optString("version").takeIf { it.isNotBlank() },
                    enabled = o.optBoolean("enabled", true),
                    addedAt = o.optLong("addedAt", 0L)
                )
            }.sortedByDescending { it.addedAt }
        }.getOrDefault(emptyList())
    }

    fun save(ctx: Context, addon: StremioAddon) {
        runCatching {
            synchronized(lock) {
                val next = (allLocked(ctx).filterNot { it.id == addon.id } + addon)
                    .sortedByDescending { it.addedAt }
                    .take(MAX)
                persist(ctx, next)
            }
        }
    }

    fun setEnabled(ctx: Context, id: String, enabled: Boolean) {
        runCatching {
            synchronized(lock) {
                val current = allLocked(ctx)
                val next = current.map {
                    if (it.id == id) it.copy(enabled = enabled) else it
                }
                if (next != current) persist(ctx, next)
            }
        }
    }

    fun remove(ctx: Context, id: String) {
        runCatching {
            synchronized(lock) {
                val current = allLocked(ctx)
                val next = current.filterNot { it.id == id }
                if (next.size != current.size) persist(ctx, next)
            }
        }
    }

    fun clear(ctx: Context) {
        synchronized(lock) {
            prefs(ctx).edit().remove(KEY).apply()
            revisionState.intValue++
        }
    }

    private fun persist(ctx: Context, list: List<StremioAddon>) {
        val arr = JSONArray()
        list.forEach { addon ->
            arr.put(
                JSONObject().apply {
                    put("id", addon.id)
                    put("url", SecureSecrets.encode(ctx, addon.manifestUrl))
                    put("manifest", addon.manifestJson)
                    put("name", addon.name)
                    put("version", addon.version ?: "")
                    put("enabled", addon.enabled)
                    put("addedAt", addon.addedAt)
                }
            )
        }
        prefs(ctx).edit().putString(KEY, arr.toString()).apply()
        revisionState.intValue++
    }
}
