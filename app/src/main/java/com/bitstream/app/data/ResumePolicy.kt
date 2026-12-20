package com.bitstream.app.data

/**
 * Picks the position to restore when playback opens or switches episodes.
 *
 * The series-level watch entry wins only when it belongs to the episode being
 * played. Otherwise the per-episode progress is used, so picking an older
 * part-watched episode resumes it instead of starting over.
 */
object ResumePolicy {
    fun positionMs(
        watchEntry: WatchEntry?,
        matchesWatchEntry: Boolean,
        episodeProgress: EpisodeProgress?
    ): Long? {
        val watchPosition = watchEntry
            ?.takeIf { matchesWatchEntry && !it.isFinished }
            ?.positionMs
        val episodePosition = episodeProgress
            ?.takeIf { !it.isFinished }
            ?.positionMs
        return listOfNotNull(watchPosition, episodePosition)
            .firstOrNull { it > WatchEntry.RESUME_AUTO_MS }
    }
}
