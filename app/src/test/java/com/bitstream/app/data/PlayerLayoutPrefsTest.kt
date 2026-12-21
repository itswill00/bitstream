package com.bitstream.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerLayoutPrefsTest {
    @Test
    fun defaultAssignmentsMapEverySlotToItsOwnAction() {
        val defaults = PlayerLayoutPrefs.defaultAssignments()
        assertEquals(PlayerControlSlot.values().size, defaults.size)
        PlayerControlSlot.values().forEach { slot ->
            assertEquals(PlayerControlAction.fromKey(slot.key), defaults[slot])
        }
        assertEquals(defaults.size, defaults.values.toSet().size)
    }

    @Test
    fun reassignSwapsWhenActionAlreadyOnAnotherSlot() {
        val defaults = PlayerLayoutPrefs.defaultAssignments()
        val next = PlayerLayoutPrefs.reassign(
            defaults,
            PlayerControlSlot.SUBTITLES,
            PlayerControlAction.SPEED
        )
        assertEquals(PlayerControlAction.SPEED, next[PlayerControlSlot.SUBTITLES])
        assertEquals(PlayerControlAction.SUBTITLES, next[PlayerControlSlot.SPEED])
        assertEquals(defaults.size, next.size)
        assertEquals(defaults.size, next.values.toSet().size)
    }

    @Test
    fun reassignCanBringAnUnassignedActionOntoTheHud() {
        val defaults = PlayerLayoutPrefs.defaultAssignments()
        val next = PlayerLayoutPrefs.reassign(
            defaults,
            PlayerControlSlot.SUBTITLES,
            PlayerControlAction.SLEEP
        )
        assertEquals(PlayerControlAction.SLEEP, next[PlayerControlSlot.SUBTITLES])
        assertEquals(defaults.size, next.values.toSet().size)
        assertFalse(next.values.contains(PlayerControlAction.SUBTITLES))
        assertTrue(next.values.contains(PlayerControlAction.SLEEP))
    }

    @Test
    fun reassignSameActionIsANoOp() {
        val defaults = PlayerLayoutPrefs.defaultAssignments()
        val next = PlayerLayoutPrefs.reassign(
            defaults,
            PlayerControlSlot.PLAY,
            PlayerControlAction.PLAY
        )
        assertEquals(defaults, next)
    }

    @Test
    fun toggleHiddenAddsAndRemovesSlots() {
        val first = PlayerLayoutPrefs.toggleHidden(emptySet(), PlayerControlSlot.AUDIO)
        assertEquals(setOf(PlayerControlSlot.AUDIO), first)
        val second = PlayerLayoutPrefs.toggleHidden(first, PlayerControlSlot.AUDIO)
        assertTrue(second.isEmpty())
    }

    @Test
    fun assignmentsRoundTripAndDefaultsStayEmpty() {
        assertNull(PlayerLayoutPrefs.encodeAssignments(PlayerLayoutPrefs.defaultAssignments()))
        val changed = PlayerLayoutPrefs.reassign(
            PlayerLayoutPrefs.defaultAssignments(),
            PlayerControlSlot.SUBTITLES,
            PlayerControlAction.SLEEP
        )
        val encoded = PlayerLayoutPrefs.encodeAssignments(changed)
        assertNotNull(encoded)
        assertEquals(changed, PlayerLayoutPrefs.decodeAssignments(encoded))
    }

    @Test
    fun invalidAssignmentDataFallsBackToDefaults() {
        assertEquals(
            PlayerLayoutPrefs.defaultAssignments(),
            PlayerLayoutPrefs.decodeAssignments("{not json")
        )
        assertEquals(
            PlayerLayoutPrefs.defaultAssignments(),
            PlayerLayoutPrefs.decodeAssignments("""{"subtitles":"speed"}""")
        )
        val duplicated = PlayerLayoutPrefs.defaultAssignments().toMutableMap()
        duplicated[PlayerControlSlot.SUBTITLES] = PlayerControlAction.SPEED
        assertNull(PlayerLayoutPrefs.encodeAssignments(duplicated))
    }

    @Test
    fun olderAssignmentMapsWithoutResolutionStillLoad() {
        val old = PlayerLayoutPrefs.defaultAssignments()
            .filterKeys { it != PlayerControlSlot.RESOLUTION }
            .toMutableMap()
        old[PlayerControlSlot.SUBTITLES] = PlayerControlAction.SPEED
        old[PlayerControlSlot.SPEED] = PlayerControlAction.SUBTITLES
        val json = org.json.JSONObject()
        old.forEach { (slot, action) -> json.put(slot.key, action.key) }
        val decoded = PlayerLayoutPrefs.decodeAssignments(json.toString())
        assertEquals(PlayerControlAction.SPEED, decoded[PlayerControlSlot.SUBTITLES])
        assertEquals(PlayerControlAction.SUBTITLES, decoded[PlayerControlSlot.SPEED])
        assertEquals(PlayerControlAction.RESOLUTION, decoded[PlayerControlSlot.RESOLUTION])
    }

    @Test
    fun placementsRoundTripSanitizeAndIgnoreUnknownSlots() {
        val source = mapOf(
            "subtitles" to PlayerControlPlacement(0.5f, 0.75f, 1.25f),
            "unknown" to PlayerControlPlacement(0.1f, 0.1f, 1f),
            "speed" to PlayerControlPlacement(2f, -1f, 9f)
        )
        val encoded = PlayerLayoutPrefs.encodePlacements(source)
        assertNotNull(encoded)
        val decoded = PlayerLayoutPrefs.decodePlacements(encoded)
        assertFalse(decoded.containsKey("unknown"))
        assertEquals(PlayerControlPlacement(0.5f, 0.75f, 1.25f), decoded["subtitles"])
        assertEquals(PlayerControlPlacement(0.98f, 0.04f, 1.35f), decoded["speed"])
        assertTrue(PlayerLayoutPrefs.decodePlacements("broken").isEmpty())
        assertNull(PlayerLayoutPrefs.encodePlacements(emptyMap()))
    }

    @Test
    fun hiddenSlotsRoundTripAndIgnoreUnknownKeys() {
        val hidden = setOf(PlayerControlSlot.AUDIO, PlayerControlSlot.NEXT)
        val encoded = PlayerLayoutPrefs.encodeHidden(hidden)
        assertNotNull(encoded)
        assertEquals(hidden, PlayerLayoutPrefs.decodeHidden(encoded))
        assertEquals(
            setOf(PlayerControlSlot.AUDIO),
            PlayerLayoutPrefs.decodeHidden("audio,nope")
        )
        assertNull(PlayerLayoutPrefs.encodeHidden(emptySet()))
    }
}
