package com.bitstream.app.data

import android.content.Context
import org.json.JSONObject

/** A button's center and scale, normalized to the player's safe drawing area. */
data class PlayerControlPlacement(
    val x: Float,
    val y: Float,
    val scale: Float = 1f
)

/** Every movable player button. Positions are stored per orientation. */
enum class PlayerControlId(val key: String) {
    BACK("back"),
    LOCK("lock"),
    SETTINGS("settings"),
    REWIND("rewind"),
    PLAY("play"),
    FORWARD("forward"),
    SMOOTH("smooth"),
    SUBTITLES("subtitles"),
    AUDIO("audio"),
    SPEED("speed"),
    ASPECT("aspect"),
    QUALITY("quality"),
    SOURCE("source"),
    NEXT("next"),
    EPISODES("episodes");

    companion object {
        fun fromKey(key: String): PlayerControlId? = values().firstOrNull { it.key == key }
    }
}

/**
 * Persists the user's movable player button layout as a small JSON map, with a
 * separate layout for landscape and portrait. Only buttons the user changed are
 * stored; an empty map means the normal band layout is used for that orientation.
 */
object PlayerLayoutPrefs {
    private const val PREFS = "bitstream_player_layout"
    private const val KEY_LANDSCAPE = "controls_landscape"
    private const val KEY_PORTRAIT = "controls_portrait"
    private const val KEY_OLD = "controls"
    private const val MIN_SCALE = 0.75f
    private const val MAX_SCALE = 1.35f

    fun load(ctx: Context, landscape: Boolean): Map<String, PlayerControlPlacement> {
        val prefs = prefs(ctx)
        val key = if (landscape) KEY_LANDSCAPE else KEY_PORTRAIT
        val migrated = if (landscape) prefs.getString(KEY_OLD, null) else null
        val raw = prefs.getString(key, null) ?: migrated ?: return emptyMap()
        return decode(raw)
    }

    fun save(ctx: Context, landscape: Boolean, placements: Map<String, PlayerControlPlacement>) {
        val prefs = prefs(ctx)
        val key = if (landscape) KEY_LANDSCAPE else KEY_PORTRAIT
        val clean = placements
            .filterKeys { PlayerControlId.fromKey(it) != null }
            .mapValues { sanitize(it.value) }
        if (clean.isEmpty()) {
            prefs.edit().remove(key).apply()
        } else {
            val root = JSONObject()
            clean.forEach { (name, placement) ->
                root.put(
                    name,
                    JSONObject()
                        .put("x", placement.x.toDouble())
                        .put("y", placement.y.toDouble())
                        .put("scale", placement.scale.toDouble())
                )
            }
            prefs.edit().putString(key, root.toString()).apply()
        }
        if (landscape) prefs.edit().remove(KEY_OLD).apply()
    }

    fun sanitize(placement: PlayerControlPlacement): PlayerControlPlacement {
        return PlayerControlPlacement(
            x = placement.x.coerceIn(0.02f, 0.98f),
            y = placement.y.coerceIn(0.04f, 0.96f),
            scale = placement.scale.coerceIn(MIN_SCALE, MAX_SCALE)
        )
    }

    private fun decode(raw: String): Map<String, PlayerControlPlacement> {
        return runCatching {
            val root = JSONObject(raw)
            buildMap {
                root.keys().forEach { key ->
                    if (PlayerControlId.fromKey(key) != null) {
                        val item = root.optJSONObject(key) ?: return@forEach
                        put(
                            key,
                            sanitize(
                                PlayerControlPlacement(
                                    x = item.optDouble("x", 0.5).toFloat(),
                                    y = item.optDouble("y", 0.5).toFloat(),
                                    scale = item.optDouble("scale", 1.0).toFloat()
                                )
                            )
                        )
                    }
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
