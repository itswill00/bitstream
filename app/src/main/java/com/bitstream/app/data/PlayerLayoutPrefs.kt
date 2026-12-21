package com.bitstream.app.data

import android.content.Context
import org.json.JSONObject

/** A button's center and scale, normalized to the player's safe drawing area. */
data class PlayerControlPlacement(
    val x: Float,
    val y: Float,
    val scale: Float = 1f
)

/** Fixed physical button slots that keep their positions across action changes. */
enum class PlayerControlSlot(val key: String) {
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
    EPISODES("episodes"),
    RESOLUTION("resolution");

    companion object {
        fun fromKey(key: String): PlayerControlSlot? = values().firstOrNull { it.key == key }
    }
}

/** Every action a player button can run. */
enum class PlayerControlAction(val key: String) {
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
    EPISODES("episodes"),
    SUBTITLE_STYLE("subtitle_style"),
    SYNC("sync"),
    VOLUME("volume"),
    DOWNLOAD("download"),
    SLEEP("sleep"),
    PIP("pip"),
    EXTERNAL("external"),
    RESOLUTION("resolution");

    companion object {
        fun fromKey(key: String): PlayerControlAction? = values().firstOrNull { it.key == key }
    }
}

/**
 * Persists the user's movable player button layout as a small JSON map, with a
 * separate layout for landscape and portrait, plus slot actions and per-slot
 * visibility. Versioned keys keep older experimental layouts out of the way.
 */
object PlayerLayoutPrefs {
    private const val PREFS = "bitstream_player_layout"
    private const val KEY_LANDSCAPE = "controls_landscape_v2"
    private const val KEY_PORTRAIT = "controls_portrait_v2"
    private const val KEY_ASSIGNMENTS = "assignments_v2"
    private const val KEY_HIDDEN = "hidden_v2"
    private const val MIN_SCALE = 0.75f
    private const val MAX_SCALE = 1.35f

    fun defaultAssignments(): Map<PlayerControlSlot, PlayerControlAction> {
        return PlayerControlSlot.values().associateWith { slot ->
            PlayerControlAction.fromKey(slot.key) ?: PlayerControlAction.PLAY
        }
    }

    /**
     * Puts [action] on [slot]. If another slot already has it, the two actions
     * swap; otherwise the old action becomes unassigned and can be picked later.
     */
    fun reassign(
        assignments: Map<PlayerControlSlot, PlayerControlAction>,
        slot: PlayerControlSlot,
        action: PlayerControlAction
    ): Map<PlayerControlSlot, PlayerControlAction> {
        val current = PlayerControlSlot.values().associateWith { candidate ->
            assignments[candidate] ?: defaultAssignments().getValue(candidate)
        }
        val oldAction = current.getValue(slot)
        if (oldAction == action) return current
        val otherSlot = current.entries.firstOrNull { it.key != slot && it.value == action }?.key
        val next = current.toMutableMap()
        next[slot] = action
        if (otherSlot != null) next[otherSlot] = oldAction
        return next
    }

    fun toggleHidden(hidden: Set<PlayerControlSlot>, slot: PlayerControlSlot): Set<PlayerControlSlot> {
        return if (slot in hidden) hidden - slot else hidden + slot
    }

    fun load(ctx: Context, landscape: Boolean): Map<String, PlayerControlPlacement> {
        val key = if (landscape) KEY_LANDSCAPE else KEY_PORTRAIT
        return decodePlacements(prefs(ctx).getString(key, null))
    }

    fun save(ctx: Context, landscape: Boolean, placements: Map<String, PlayerControlPlacement>) {
        val key = if (landscape) KEY_LANDSCAPE else KEY_PORTRAIT
        val encoded = encodePlacements(placements)
        prefs(ctx).edit().apply {
            if (encoded == null) remove(key) else putString(key, encoded)
        }.apply()
    }

    fun loadAssignments(ctx: Context): Map<PlayerControlSlot, PlayerControlAction> {
        return decodeAssignments(prefs(ctx).getString(KEY_ASSIGNMENTS, null))
    }

    fun saveAssignments(ctx: Context, assignments: Map<PlayerControlSlot, PlayerControlAction>) {
        val encoded = encodeAssignments(assignments)
        prefs(ctx).edit().apply {
            if (encoded == null) remove(KEY_ASSIGNMENTS) else putString(KEY_ASSIGNMENTS, encoded)
        }.apply()
    }

    fun loadHidden(ctx: Context): Set<PlayerControlSlot> {
        return decodeHidden(prefs(ctx).getString(KEY_HIDDEN, null))
    }

    fun saveHidden(ctx: Context, hidden: Set<PlayerControlSlot>) {
        val encoded = encodeHidden(hidden)
        prefs(ctx).edit().apply {
            if (encoded == null) remove(KEY_HIDDEN) else putString(KEY_HIDDEN, encoded)
        }.apply()
    }

    internal fun decodePlacements(raw: String?): Map<String, PlayerControlPlacement> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            buildMap {
                root.keys().forEach { key ->
                    if (PlayerControlSlot.fromKey(key) != null) {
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

    internal fun encodePlacements(placements: Map<String, PlayerControlPlacement>): String? {
        val clean = placements
            .filterKeys { PlayerControlSlot.fromKey(it) != null }
            .mapValues { sanitize(it.value) }
        if (clean.isEmpty()) return null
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
        return root.toString()
    }

    internal fun decodeAssignments(raw: String?): Map<PlayerControlSlot, PlayerControlAction> {
        if (raw.isNullOrBlank()) return defaultAssignments()
        return runCatching {
            val root = JSONObject(raw)
            // Start from defaults so maps saved before a new slot existed still
            // migrate cleanly instead of being rejected as incomplete.
            val parsed = defaultAssignments().toMutableMap()
            root.keys().forEach { slotKey ->
                val slot = PlayerControlSlot.fromKey(slotKey) ?: return@forEach
                val action = PlayerControlAction.fromKey(root.optString(slotKey)) ?: return@forEach
                parsed[slot] = action
            }
            if (parsed.values.toSet().size == parsed.size) parsed else defaultAssignments()
        }.getOrDefault(defaultAssignments())
    }

    internal fun encodeAssignments(assignments: Map<PlayerControlSlot, PlayerControlAction>): String? {
        val defaults = defaultAssignments()
        val clean = PlayerControlSlot.values().associateWith { slot ->
            assignments[slot] ?: defaults.getValue(slot)
        }
        if (clean.values.toSet().size != clean.size) return null
        if (clean == defaults) return null
        val root = JSONObject()
        clean.forEach { (slot, action) -> root.put(slot.key, action.key) }
        return root.toString()
    }

    internal fun decodeHidden(raw: String?): Set<PlayerControlSlot> {
        if (raw.isNullOrBlank()) return emptySet()
        return raw.split(',').mapNotNull { PlayerControlSlot.fromKey(it.trim()) }.toSet()
    }

    internal fun encodeHidden(hidden: Set<PlayerControlSlot>): String? {
        if (hidden.isEmpty()) return null
        return hidden.joinToString(",") { it.key }
    }

    fun sanitize(placement: PlayerControlPlacement): PlayerControlPlacement {
        return PlayerControlPlacement(
            x = placement.x.coerceIn(0.02f, 0.98f),
            y = placement.y.coerceIn(0.04f, 0.96f),
            scale = placement.scale.coerceIn(MIN_SCALE, MAX_SCALE)
        )
    }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
