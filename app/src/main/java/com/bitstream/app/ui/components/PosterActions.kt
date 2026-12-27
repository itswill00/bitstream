package com.bitstream.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.bitstream.app.R
import com.bitstream.app.data.WatchEntry
import com.bitstream.app.data.WatchStore
import com.bitstream.app.data.WatchlistEntry
import com.bitstream.app.data.WatchlistStore
import com.bitstream.app.engine.LiveResult
import com.bitstream.app.ui.i18n.LocalStrings

/**
 * The standard long-press actions for a browse poster: toggle it in My list and
 * share it. Shared by every grid and row so a long-press does the same thing
 * wherever a poster appears.
 */
@Composable
fun liveResultActions(item: LiveResult): List<MediaAction> {
    val s = LocalStrings.current
    val context = LocalContext.current
    val saved = WatchlistStore.contains(context, item.url)
    return listOf(
        MediaAction(
            label = if (saved) s.extra.removeFromList else s.addToList,
            icon = if (saved) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark
        ) {
            val nowSaved = WatchlistStore.toggle(
                context,
                WatchlistEntry(
                    key = item.url,
                    title = item.name,
                    url = item.url,
                    posterUrl = item.posterUrl,
                    apiName = item.apiName,
                    type = item.type,
                    addedAt = System.currentTimeMillis()
                )
            )
            NoticeBus.show(if (nowSaved) s.extra3.addedToList else s.extra.removedFromList)
        },
        MediaAction(label = s.btnShare, icon = R.drawable.ic_share) {
            shareTitle(context, item.name, item.apiName, item.url, s.btnShare)
        }
    )
}

/** Long-press actions for a saved title on the Library grid. */
@Composable
fun watchlistActions(entry: WatchlistEntry): List<MediaAction> {
    val s = LocalStrings.current
    val context = LocalContext.current
    return listOf(
        MediaAction(label = s.extra.removeFromList, icon = R.drawable.ic_remove) {
            WatchlistStore.remove(context, entry.key)
            NoticeBus.show(s.extra.removedFromList, s.extra.undo) {
                WatchlistStore.add(context, entry)
            }
        },
        MediaAction(label = s.btnShare, icon = R.drawable.ic_share) {
            shareTitle(context, entry.title, entry.apiName, entry.url, s.btnShare)
        }
    )
}

/** Long-press actions for a Continue watching card. */
@Composable
fun continueWatchingActions(entry: WatchEntry): List<MediaAction> {
    val s = LocalStrings.current
    val context = LocalContext.current
    return listOfNotNull(
        MediaAction(label = s.extra4.removeFromContinue, icon = R.drawable.ic_remove) {
            val removed = WatchStore.removeTitle(context, entry.title)
            NoticeBus.show(s.extra.removedFromContinue, s.extra.undo) {
                removed.forEach { WatchStore.save(context, it) }
            }
        },
        // The entry's own url is the stream, which is signed and useless to
        // anyone else; only the title page is worth sharing.
        entry.detailUrl?.takeIf { it.isNotBlank() }?.let { detail ->
            MediaAction(label = s.btnShare, icon = R.drawable.ic_share) {
                shareTitle(context, entry.title, entry.apiName, detail, s.btnShare)
            }
        }
    )
}
