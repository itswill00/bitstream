package com.bitstream.app.data

import android.content.Context
import org.json.JSONObject
import kotlin.math.abs

/** A button's center and scale, normalized to the player's safe drawing area. */
data class PlayerControlPlacement(
    val x: Float,
    val y: Float,
    val scale: Float = 1f
)

/**
 * Every movable player button. The default positions form a readable grid in
 * both orientations, so the first visit to the layout editor does not start with
 * overlapping controls. Positions are stored normalized, so they follow the
 * window when its size changes.
 */
enum class PlayerControlId(val key: String, val defaultX: Float, val defaultY: Float) {
    BACK("back", 0.08f, 0.12f),
    LOCK("lock", 0.79f, 0.12f),
    SETTINGS("settings", 0.94f, 0.12f),
    REWIND("rewind", 0.30f, 0.42f),
    PLAY("play", 0.50f, 0.42f),
    FORWARD("forward", 0.70f, 0.42f),
    SMOOTH("smooth", 0.10f, 0.76f),
    SUBTITLES("subtitles", 0.30f, 0.76f),
    AUDIO("audio", 0.50f, 0.76f),
    SPEED("speed", 0.70f, 0.76f),
    ASPECT("aspect", 0.90f, 0.76f),
    QUALITY("quality", 0.10f, 0.64f),
    SOURCE("source", 0.30f, 0.64f),
    NEXT("next", 0.50f, 0.64f),
    EPISODES("episodes", 0.70f, 0.64f);

    val defaultPlacement: PlayerControlPlacement
        get() = PlayerControlPlacement(defaultX, defaultY, 1f)

    companion object {
        fun fromKey(key: String): PlayerControlId? = values().firstOrNull { it.key == key }
    }
}

/**
 * Persists the user's movable player button layout as a small JSON map. Only
 * buttons that differ from the default layout are stored; an empty map means the
 * normal band layout is used.
 */
object PlayerLayoutPrefs {
    private const val PREFS = "bitstream_player_layout"
    private const val KEY_LAYOUT = "controls"
    private const val MIN_SCALE = 0.75f
    private const val MAX_SCALE = 1.35f

    private val chipOrder = listOf(
        PlayerControlId.SMOOTH,
        PlayerControlId.SUBTITLES,
        PlayerControlId.AUDIO,
        PlayerControlId.SPEED,
        PlayerControlId.ASPECT,
        PlayerControlId.QUALITY,
        PlayerControlId.SOURCE,
        PlayerControlId.NEXT,
        PlayerControlId.EPISODES
    )

    fun defaultPlacement(id: PlayerControlId, landscape: Boolean): PlayerControlPlacement {
        return when (id) {
            PlayerControlId.BACK, PlayerControlId.LOCK, PlayerControlId.SETTINGS ->
                id.defaultPlacement.copy(y = if (landscape) 0.24f else 0.14f)
            PlayerControlId.REWIND, PlayerControlId.PLAY, PlayerControlId.FORWARD ->
                id.defaultPlacement.copy(y = if (landscape) 0.36f else 0.40f)
            else -> {
                val index = chipOrder.indexOf(id)
                if (index < 0) {
                    id.defaultPlacement
                } else if (landscape) {
                    PlayerControlPlacement(
                        x = 0.10f + (index % 5) * 0.20f,
                        y = if (index < 5) 0.67f else 0.55f,
                        scale = 1f
                    )
                } else {
                    PlayerControlPlacement(
                        x = 0.12f + (index % 3) * 0.38f,
                        y = 0.76f - (index / 3) * 0.12f,
                        scale = 1f
                    )
                }
            }
        }
    }

    fun resolve(
        placements: Map<String, PlayerControlPlacement>,
        id: PlayerControlId,
        landscape: Boolean
    ): PlayerControlPlacement = placements[id.key] ?: defaultPlacement(id, landscape)

    fun isDefault(id: PlayerControlId, placement: PlayerControlPlacement, landscape: Boolean): Boolean {
        val base = defaultPlacement(id, landscape)
        return abs(placement.x - base.x) < 0.004f &&
            abs(placement.y - base.y) < 0.004f &&
            abs(placement.scale - base.scale) < 0.01f
    }

    fun load(ctx: Context): Map<String, PlayerControlPlacement> {
        val raw = prefs(ctx).getString(KEY_LAYOUT, null) ?: return emptyMap()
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

    fun save(ctx: Context, placements: Map<String, PlayerControlPlacement>) {
        val clean = placements
            .filterKeys { PlayerControlId.fromKey(it) != null }
            .mapValues { sanitize(it.value) }
        if (clean.isEmpty()) {
            prefs(ctx).edit().remove(KEY_LAYOUT).apply()
            return
        }
        val root = JSONObject()
        clean.forEach { (key, placement) ->
            root.put(
                key,
                JSONObject()
                    .put("x", placement.x.toDouble())
                    .put("y", placement.y.toDouble())
                    .put("scale", placement.scale.toDouble())
            )
        }
        prefs(ctx).edit().putString(KEY_LAYOUT, root.toString()).apply()
    }

    private fun sanitize(placement: PlayerControlPlacement): PlayerControlPlacement {
        return PlayerControlPlacement(
            x = placement.x.coerceIn(0.02f, 0.98f),
            y = placement.y.coerceIn(0.04f, 0.96f),
            scale = placement.scale.coerceIn(MIN_SCALE, MAX_SCALE)
        )
    }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
