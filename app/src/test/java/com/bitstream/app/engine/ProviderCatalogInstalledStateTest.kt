package com.bitstream.app.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProviderCatalogInstalledStateTest {
    private fun provider(
        internalName: String,
        installed: Boolean = false,
        version: Int = 1,
        installedVersion: Int? = null
    ) = AvailableProvider(
        name = internalName,
        internalName = internalName,
        language = "en",
        tvTypes = listOf("Movie"),
        repoName = "repo",
        repoUrl = "https://example.test/repo.json",
        pluginUrl = "https://example.test/$internalName.cs3",
        installed = installed,
        version = version,
        installedVersion = installedVersion
    )

    @Test
    fun marksOnlyTheInstalledRowAndKeepsOthersUntouched() {
        val rows = listOf(provider("A"), provider("B"))
        val updated = rows.withInstalledVersion("A", 3)

        assertTrue(updated[0].installed)
        assertEquals(3, updated[0].installedVersion)
        assertFalse(updated[0].updateAvailable)
        assertFalse(updated[1].installed)
        assertEquals(null, updated[1].installedVersion)
    }

    @Test
    fun clearsInstalledStateWithoutTouchingTheRest() {
        val rows = listOf(
            provider("A", installed = true, installedVersion = 3),
            provider("B", installed = true, installedVersion = 2)
        )
        val updated = rows.withInstalledVersion("A", null)

        assertFalse(updated[0].installed)
        assertEquals(null, updated[0].installedVersion)
        assertTrue(updated[1].installed)
        assertEquals(2, updated[1].installedVersion)
    }

    @Test
    fun keepsAnAvailableUpdateVisible() {
        val rows = listOf(provider("A", version = 4))
        val updated = rows.withInstalledVersion("A", 3)

        assertTrue(updated[0].updateAvailable)
    }
}
