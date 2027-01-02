package com.lagradost.cloudstream3.plugins

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * URL normalization for repository pasting. Raw GitHub URLs from `builds`
 * branches use `refs/heads/<branch>/...`; parsing `refs` as the branch turned
 * every plugin list into a jsDelivr 404, so the repository appeared empty after
 * it was added.
 */
class RepositoryManagerTest {

    @Test
    fun `raw github url converts to jsdelivr`() {
        assertEquals(
            "https://cdn.jsdelivr.net/gh/user/repo@main/repo.json",
            RepositoryManager.convertRawGitUrl(
                "https://raw.githubusercontent.com/user/repo/main/repo.json"
            )
        )
    }

    @Test
    fun `raw github refs heads url picks the real branch`() {
        assertEquals(
            "https://cdn.jsdelivr.net/gh/user/repo@builds/plugins.json",
            RepositoryManager.convertRawGitUrl(
                "https://raw.githubusercontent.com/user/repo/refs/heads/builds/plugins.json"
            )
        )
    }

    @Test
    fun `raw github refs tags url converts with the tag`() {
        assertEquals(
            "https://cdn.jsdelivr.net/gh/user/repo@v1.2.3/repo.json",
            RepositoryManager.convertRawGitUrl(
                "https://raw.githubusercontent.com/user/repo/refs/tags/v1.2.3/repo.json"
            )
        )
    }

    @Test
    fun `github shortcodes expand to repo links`() {
        assertEquals(
            "https://github.com/user/repo",
            RepositoryManager.normalizeRepoInput("user/repo")
        )
        assertEquals(
            "https://github.com/user/repo",
            RepositoryManager.normalizeRepoInput("gh:user/repo")
        )
        assertEquals(
            "https://github.com/user/repo",
            RepositoryManager.normalizeRepoInput("github:user/repo")
        )
        assertEquals(
            "https://github.com/user/repo",
            RepositoryManager.normalizeRepoInput("user/repo/")
        )
    }

    @Test
    fun `non github urls are left alone`() {
        val url = "https://example.com/repo.json"
        assertEquals(url, RepositoryManager.convertRawGitUrl(url))
        assertEquals(
            "example.com/repo.json",
            RepositoryManager.convertRawGitUrl("example.com/repo.json")
        )
        assertEquals(
            "https://example.com/repo.json",
            RepositoryManager.normalizeRepoInput("  example.com/repo.json  ")
        )
    }
}
