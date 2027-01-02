package com.bitstream.app.ui.screens.detail

import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.bitstream.app.ui.components.openLink
import com.bitstream.app.ui.tv.tvRemembersFocus
import com.bitstream.app.R
import com.bitstream.app.data.DownloadMeta
import com.bitstream.app.data.AppLanguage
import com.bitstream.app.data.EpisodeProgressStore
import com.bitstream.app.data.InterfacePrefs
import com.bitstream.app.data.EpisodeRef
import com.bitstream.app.data.PlayRequest
import com.bitstream.app.data.SettingsPrefs
import com.bitstream.app.data.WatchEntry
import com.bitstream.app.data.WatchStore
import com.bitstream.app.data.matchesEpisode
import com.bitstream.app.data.WatchlistEntry
import com.bitstream.app.data.WatchlistStore
import com.bitstream.app.data.encodeEpisodes
import com.bitstream.app.engine.OfflineStore
import com.bitstream.app.engine.LiveResult
import com.bitstream.app.engine.PlaybackEvent
import com.bitstream.app.engine.PlaybackResolver
import com.bitstream.app.engine.Performance
import com.bitstream.app.engine.PosterPalette
import com.bitstream.app.engine.TmdbMeta
import com.bitstream.app.engine.encodeHeaders
import com.bitstream.app.engine.encodeSubtitles
import com.bitstream.app.engine.declaredQualityLabel
import com.bitstream.app.engine.heightLabel
import com.bitstream.app.engine.linkHeight
import com.bitstream.app.engine.resolutionOptions
import com.bitstream.app.engine.SourceProbe
import com.bitstream.app.engine.StremioAddons
import com.bitstream.app.engine.loadLive
import com.bitstream.app.engine.playbackTypeFor
import com.bitstream.app.engine.rating10
import com.bitstream.app.engine.watchKey
import com.bitstream.app.ui.components.liveResultActions
import com.bitstream.app.ui.components.GhostButton
import com.bitstream.app.ui.components.PickerBadge
import com.bitstream.app.ui.components.PickerChoiceChip
import com.bitstream.app.ui.components.PickerOverlayLazy
import com.bitstream.app.ui.components.PickerRow
import com.bitstream.app.ui.components.SourceHealthBadge
import com.bitstream.app.ui.components.SourceHealthLegend
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.components.FitTitle
import com.bitstream.app.ui.components.Haptic
import com.bitstream.app.ui.components.MediaAction
import com.bitstream.app.ui.components.MediaActionSheet
import com.bitstream.app.ui.components.NoticeBus
import com.bitstream.app.ui.components.rememberHaptics
import com.bitstream.app.ui.components.RemotePosterCard
import com.bitstream.app.ui.components.SectionHeader
import com.bitstream.app.ui.components.ShimmerDetail
import com.bitstream.app.ui.components.shareTitle
import com.bitstream.app.ui.components.typeLabel
import com.bitstream.app.ui.glass.glassSurface
import com.bitstream.app.ui.i18n.BitStrings
import com.bitstream.app.ui.i18n.BitStringsExtra2
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitBlue
import com.bitstream.app.ui.theme.Motion
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.BitViolet
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.InkSurfaceVariant
import com.bitstream.app.ui.theme.LocalBitWindow
import com.bitstream.app.ui.theme.SmoothCornerShape
import com.bitstream.app.ui.theme.rememberPosterCardWidth
import com.bitstream.app.ui.tv.LocalIsTv
import com.bitstream.app.ui.tv.tvInitialFocus
import com.lagradost.cloudstream3.AnimeLoadResponse
import com.lagradost.cloudstream3.Actor
import com.lagradost.cloudstream3.Episode
import com.lagradost.cloudstream3.LoadResponse
import com.lagradost.cloudstream3.LoadResponse.Companion.getMalId
import com.lagradost.cloudstream3.LiveStreamLoadResponse
import com.lagradost.cloudstream3.MovieLoadResponse
import com.lagradost.cloudstream3.TvSeriesLoadResponse
import com.lagradost.cloudstream3.SubtitleFile
import com.lagradost.cloudstream3.utils.ExtractorLink
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import android.os.SystemClock
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.graphics.graphicsLayer
import coil3.network.NetworkHeaders
import coil3.network.httpHeaders
import coil3.request.ImageRequest
import com.lagradost.cloudstream3.DubStatus
import com.lagradost.cloudstream3.EpisodeResponse
import com.lagradost.cloudstream3.ShowStatus
import java.text.DateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveDetailScreen(
    apiName: String,
    url: String,
    onBack: () -> Unit,
    onOpenDetail: (String, String) -> Unit,
    onSearch: (String) -> Unit,
    onOpenGenre: (String, Boolean) -> Unit,
    onPlay: (PlayRequest) -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val isTv = LocalIsTv.current
    val watchFocus = remember { FocusRequester() }
    var reload by remember { mutableIntStateOf(0) }
    val detailKey = "$apiName\u0000$url"
    val cachedDetail = remember(detailKey) { DetailMemory.get(detailKey) }
    val state by produceState<DetailState>(
        initialValue = cachedDetail?.let { DetailState.Ready(it) } ?: DetailState.Loading,
        apiName, url, reload
    ) {
        val showCached = reload == 0 && cachedDetail != null
        if (showCached && DetailMemory.isFresh(detailKey)) return@produceState
        if (!showCached) value = DetailState.Loading
        val loaded = loadLive(apiName, url)
        if (loaded != null) DetailMemory.put(detailKey, loaded)
        // A failed refresh keeps the cached page.
        if (loaded != null) {
            value = DetailState.Ready(loaded)
        } else if (!showCached) {
            value = DetailState.Error
        }
    }

    if (state is DetailState.Loading) {
        Box(Modifier.fillMaxSize().background(Ink)) {
            ShimmerDetail()
            FloatingBack(onBack)
        }
        return
    }
    if (state is DetailState.Error) {
        DetailError(onBack = onBack, onRetry = { reload++ })
        return
    }
    val response = (state as DetailState.Ready).data
    val window = LocalBitWindow.current
    // Landscape trades the tall cinematic header for a short one so the
    // episodes and actions sit above the fold. The poster scales with it.
    val heroHeight = when {
        window.isCompactLandscape -> 140.dp
        window.isLandscape -> 200.dp
        // Scale the portrait header with the viewport so short phones reach the
        // actions and episodes sooner while tall screens keep the cinematic size.
        else -> (window.height * 0.36f).coerceIn(200.dp, 300.dp)
    }
    val heroOverlap = if (window.isCompactLandscape) 40.dp else DetailHeroOverlap
    val posterHeight = when {
        window.isCompactLandscape -> 96.dp
        window.isLandscape -> 144.dp
        else -> 168.dp
    }
    val sectionGap = when {
        window.isCompactLandscape -> 14.dp
        window.isLandscape -> 18.dp
        else -> 22.dp
    }
    val blockGap = if (window.isCompactLandscape) 10.dp else 18.dp
    val interfaceRevision = InterfacePrefs.revision
    val showCast = remember(interfaceRevision) { InterfacePrefs.showCast(context) }
    val showSimilar = remember(interfaceRevision) { InterfacePrefs.showSimilar(context) }
    val posterWidth = rememberPosterCardWidth()
    val haptics = rememberHaptics()

    var status by remember { mutableStateOf("") }
    var resolving by remember { mutableStateOf(false) }
    // Links can keep arriving after the first one; the source list says so.
    var searching by remember { mutableStateOf(false) }
    var sheetLinks by remember { mutableStateOf<List<ExtractorLink>>(emptyList()) }
    var sheetSubs by remember { mutableStateOf<List<SubtitleFile>>(emptyList()) }
    var sheetTitle by remember { mutableStateOf("") }
    var sheetData by remember { mutableStateOf("") }
    var showSheet by remember { mutableStateOf(false) }
    // The same source list can be opened to pick a download instead of playback.
    var downloadMode by remember { mutableStateOf(false) }
    // Episode whose long-press menu is open (mark watched / up to here).
    var episodeAction by remember { mutableStateOf<Episode?>(null) }
    var inList by remember(response.url) {
        mutableStateOf(WatchlistStore.contains(context, response.url))
    }
    var resolveJob by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    // Long synopses stay collapsed until the reader asks for the rest.
    var synopsisExpanded by rememberSaveable(response.url) { mutableStateOf(false) }
    var sortOpen by remember(response.url) { mutableStateOf(false) }
    var similarAction by remember(response.url) { mutableStateOf<LiveResult?>(null) }
    var episodeSort by rememberSaveable(response.url) { mutableStateOf(EpisodeSort.Number) }

    // Anime ships one list per dub status. Keeping them apart stops the same
    // episode from showing twice and gives the page a Sub/Dub selector; every
    // other response has a single list.
    val sourceEpisodes: List<Episode> = when (response) {
        is TvSeriesLoadResponse -> response.episodes
        is AnimeLoadResponse -> response.episodes.values.flatten()
        else -> emptyList()
    }
    val animeTracks: Map<DubStatus, List<Episode>> = (response as? AnimeLoadResponse)
        ?.episodes
        ?.filterValues { it.isNotEmpty() }
        .orEmpty()
    // Live streams expose their real stream URL through dataUrl just like
    // movies; without it, resolvers got the detail page URL instead of the
    // stream and prefetch/Watch/Download all failed to find links.
    val movieData = (response as? MovieLoadResponse)?.dataUrl
        ?: (response as? LiveStreamLoadResponse)?.dataUrl

    // Global "continue watching": the detail page is history-aware, so a title
    // you already started resumes here instead of only from Home.
    val watchKeyValue = watchKey(apiName, response.name)
    val watchRevision = WatchStore.revision
    val savedWatch = remember(watchRevision, watchKeyValue) {
        WatchStore.get(context, watchKeyValue)
    }
    val episodeProgressRevision = EpisodeProgressStore.revision
    val episodeProgressByData = remember(episodeProgressRevision, watchKeyValue) {
        EpisodeProgressStore.forSeries(context, watchKeyValue)
    }
    val resumeEntry = savedWatch?.takeIf { it.positionMs >= WatchEntry.RESUME_VISIBLE_MS && !it.isFinished }
    // Open the anime track that owns the saved episode, so a Dubbed resume does
    // not open on Subbed and highlight the same episode number there.
    val resumeTrack = resumeEntry?.let { entry ->
        animeTracks.entries.firstOrNull { (_, list) ->
            list.any { ep -> entry.matchesEpisode(ep.data, ep.season, ep.episode) }
        }?.key
    }
    var selectedDub by rememberSaveable(response.url) { mutableStateOf(resumeTrack) }
    val activeDub = selectedDub
        ?: animeTracks.keys.firstOrNull { it == DubStatus.Subbed }
        ?: animeTracks.keys.firstOrNull()
    val episodes: List<Episode> = when (response) {
        is TvSeriesLoadResponse -> response.episodes
        is AnimeLoadResponse -> activeDub?.let { animeTracks[it] }.orEmpty()
        else -> emptyList()
    }
    val resumeEpisode = resumeEntry?.let { entry ->
        episodes.firstOrNull { ep -> entry.matchesEpisode(ep.data, ep.season, ep.episode) }
    }
    // Enrich with TMDB (stills, cast, synopsis, genres, related titles) when the
    // provider omits them, like CloudStream does with its bundled meta provider.
    var enrichment by remember(response.url) { mutableStateOf(TmdbMeta.Enrichment()) }
    var enriched by remember(response.url) { mutableStateOf(false) }
    LaunchedEffect(response.url) {
        // Always ask: TMDB also fills a missing synopsis and the related titles a
        // provider often does not send. Stills are only fetched when the provider
        // left episode art missing.
        enrichment = TmdbMeta.enrich(
            title = response.name,
            year = response.year,
            isTv = sourceEpisodes.isNotEmpty(),
            seasons = sourceEpisodes.mapNotNull { it.season }.distinct().sorted(),
            includeStills = sourceEpisodes.any { it.posterUrl.isNullOrBlank() },
            appLang = AppLanguage.current(context)
        )
        enriched = true
    }

    // Group episodes per season (sorted) so multi-season shows stay organised.
    val seasonGroups = remember(episodes) {
        episodes.groupBy { it.season ?: 1 }
            .toSortedMap()
            .map { (season, list) -> season to list.sortedBy { it.episode ?: Int.MAX_VALUE } }
    }
    // Watch order, whatever order the provider lists episodes in: the player's
    // next episode, the default episode and "watched up to" all follow it.
    val orderedEpisodes = remember(seasonGroups) { seasonGroups.flatMap { it.second } }
    // Where Watch continues without a resume point: after the last finished
    // episode, otherwise the first regular one (season 0 holds specials).
    val lastFinished = remember(orderedEpisodes, episodeProgressByData) {
        orderedEpisodes.indexOfLast { episodeProgressByData[it.data]?.isFinished == true }
    }
    val nextUp = orderedEpisodes.drop(lastFinished + 1)
        .firstOrNull { lastFinished >= 0 && episodeProgressByData[it.data]?.isFinished != true }
        ?: orderedEpisodes.firstOrNull { it.season != 0 }
        ?: orderedEpisodes.firstOrNull()
    var selectedSeason by rememberSaveable(response.url) {
        mutableIntStateOf(resumeEpisode?.season ?: nextUp?.season ?: seasonGroups.firstOrNull()?.first ?: 1)
    }
    // Switching Sub/Dub can remove the season that was selected, or a resume can
    // point at a season the active track does not contain. Fall back explicitly so
    // the chip never highlights a season that is not on screen.
    // Coming back from the player, the season follows where Watch now points.
    // Marking episodes on this page must not move it.
    val watchAnchor = (resumeEpisode ?: nextUp)?.data.orEmpty()
    var seenAnchor by rememberSaveable(response.url) { mutableStateOf(watchAnchor) }
    var justBuilt by remember { mutableStateOf(true) }
    LaunchedEffect(watchAnchor) {
        if (justBuilt && watchAnchor != seenAnchor) {
            (resumeEpisode ?: nextUp)?.let { selectedSeason = it.season ?: 1 }
        }
        justBuilt = false
        seenAnchor = watchAnchor
    }
    LaunchedEffect(seasonGroups) {
        if (seasonGroups.isNotEmpty() && seasonGroups.none { it.first == selectedSeason }) {
            selectedSeason = resumeEpisode?.season
                ?.takeIf { season -> seasonGroups.any { it.first == season } }
                ?: seasonGroups.first().first
        }
    }
    val currentEpisodes = seasonGroups.firstOrNull { it.first == selectedSeason }?.second
        ?: seasonGroups.firstOrNull()?.second
        ?: emptyList()
    // Stripping every episode's HTML runs a regex, so do it once per season
    // rather than on each recomposition of a row. Key by episode data so sorting
    // the rows never pairs a synopsis with the wrong episode.
    val episodeDescriptions = remember(currentEpisodes) {
        currentEpisodes.associate { ep ->
            ep.data to ep.description?.let { stripHtml(it) }?.takeIf { it.isNotBlank() }
        }
    }

    fun playLink(link: ExtractorLink, title: String, subs: List<SubtitleFile>, data: String) {
        val epIndex = orderedEpisodes.indexOfFirst { it.data == data }
        val current = orderedEpisodes.getOrNull(epIndex)
        val epList = orderedEpisodes.map { e ->
            EpisodeRef(
                title = e.name ?: "${s.extra2.episodeTag} ${e.episode ?: 0}",
                data = e.data,
                season = e.season,
                episode = e.episode,
                posterUrl = e.posterUrl?.takeIf { it.isNotBlank() }
                    ?: enrichment.stills[(e.season ?: 1) to (e.episode ?: 0)]
            )
        }
        onPlay(
            PlayRequest(
                title = title,
                url = link.url,
                referer = link.referer,
                headers = encodeHeaders(link.getAllHeaders()),
                subtitles = encodeSubtitles(subs),
                key = watchKey(apiName, title),
                posterUrl = response.posterUrl,
                apiName = apiName,
                source = link.source,
                type = playbackTypeFor(link.url, link.isM3u8, link.isDash),
                resolveData = data,
                detailUrl = response.url,
                episodes = encodeEpisodes(epList),
                episodeIndex = if (epIndex >= 0) epIndex else 0,
                season = current?.season,
                episode = current?.episode,
                year = response.year,
                malId = response.getMalId()?.toIntOrNull(),
                isNsfw = com.bitstream.app.engine.isNsfwType(response.type.name) ||
                    com.bitstream.app.engine.isNsfwApiName(apiName)
            )
        )
    }

    fun downloadLink(link: ExtractorLink, data: String) {
        val epIndex = orderedEpisodes.indexOfFirst { it.data == data }
        val current = orderedEpisodes.getOrNull(epIndex)
        val isEpisode = current?.episode != null
        val displayTitle = when {
            !isEpisode -> response.name
            current?.season != null -> "${response.name} · S${current.season}:E${current.episode}"
            else -> "${response.name} · E${current?.episode}"
        }
        val epList = orderedEpisodes.map { e ->
            EpisodeRef(
                title = e.name ?: "${s.extra2.episodeTag} ${e.episode ?: 0}",
                data = e.data,
                season = e.season,
                episode = e.episode,
                posterUrl = e.posterUrl?.takeIf { it.isNotBlank() }
                    ?: enrichment.stills[(e.season ?: 1) to (e.episode ?: 0)]
            )
        }
        val headers = link.getAllHeaders()
        val type = playbackTypeFor(link.url, link.isM3u8, link.isDash)
        val nsfw = com.bitstream.app.engine.isNsfwType(response.type.name) ||
            com.bitstream.app.engine.isNsfwApiName(apiName)
        val meta = DownloadMeta(
            title = response.name,
            posterUrl = response.posterUrl,
            apiName = apiName,
            source = link.source,
            type = type,
            key = watchKey(apiName, response.name),
            resolveData = data,
            detailUrl = response.url,
            episodes = encodeEpisodes(epList),
            episodeIndex = if (epIndex >= 0) epIndex else 0,
            season = current?.season,
            episode = current?.episode,
            year = response.year,
            malId = response.getMalId()?.toIntOrNull(),
            headers = encodeHeaders(headers),
            referer = link.referer
        )
        OfflineStore.enqueue(
            context,
            link.url,
            OfflineStore.mimeForType(type),
            displayTitle,
            headers,
            nsfw = nsfw,
            meta = meta.toJson()
        )
        NoticeBus.show(s.extra4.downloadStarted)
    }

    fun resolve(data: String, title: String, forDownload: Boolean = false) {
        resolveJob?.cancel()
        resolving = true
        searching = true
        downloadMode = forDownload
        status = s.findingLink
        sheetLinks = emptyList()
        sheetSubs = emptyList()
        sheetTitle = title
        sheetData = data

        // Without auto-play the source list opens right away and fills as links
        // arrive, so the tap visibly does something. A download always picks a link.
        val autoPlay = !forDownload && SettingsPrefs.autoPlay(context)
        showSheet = forDownload || !autoPlay
        val collected = mutableListOf<ExtractorLink>()
        val collectedSubs = mutableListOf<SubtitleFile>()
        var started = false
        var flowDone = false

        resolveJob = scope.launch {
            PlaybackResolver.session(apiName, data).flow
                .takeWhile { it !is PlaybackEvent.Done }
                .collect { event ->
                    when (event) {
                        is PlaybackEvent.Link -> {
                            if (collected.none { it.url == event.link.url }) {
                                collected.add(event.link)
                                sheetLinks = collected.toList()
                                if (!started) {
                                    // First working link: surface it immediately.
                                    started = true
                                    resolving = false
                                    status = ""
                                    if (autoPlay) {
                                        val link = event.link
                                        // Wait briefly for subtitles, but start as soon
                                        // as resolution finishes so playback stays fast.
                                        launch {
                                            withTimeoutOrNull(1_200) {
                                                while (collectedSubs.isEmpty() && !flowDone) {
                                                    delay(100)
                                                }
                                            }
                                            playLink(link, title, collectedSubs.toList(), data)
                                        }
                                    }
                                }
                            }
                        }
                        is PlaybackEvent.Subtitle -> {
                            if (collectedSubs.none { it.url == event.file.url }) {
                                collectedSubs.add(event.file)
                                sheetSubs = collectedSubs.toList()
                            }
                        }
                        PlaybackEvent.Done -> Unit
                    }
                }
            flowDone = true
            resolving = false
            searching = false
            status = if (collected.isEmpty()) {
                if (apiName == StremioAddons.PROVIDER_NAME &&
                    !StremioAddons.hasEnabledStreamAddon()
                ) {
                    s.extra4.stremioNeedStream
                } else {
                    s.noPlayableLink
                }
            } else {
                ""
            }
            // The status line is in the header, which may be scrolled away.
            if (autoPlay && collected.isEmpty()) NoticeBus.show(status)
        }
    }

    // Warm-start resolution as soon as the detail page opens, so tapping Watch
    // (or an episode) has the first links ready.
    LaunchedEffect(apiName, url) {
        val data = movieData ?: nextUp?.data ?: response.url
        if (!data.isNullOrBlank()) PlaybackResolver.prefetch(apiName, data)
    }

    // Take the hero accent from the artwork when possible, so the page picks up the
    // poster's own hue instead of a fixed colour per provider. The hue is folded
    // towards the dark ink, and the fallback is a dark grey, so the hero stays
    // dark enough for white text on every poster and on slow devices where the
    // palette download is skipped.
    val posterAccent by produceState<Int?>(
        initialValue = null,
        response.posterUrl,
        response.backgroundPosterUrl
    ) {
        value = if (Performance.isLowEndDevice(context)) {
            null
        } else {
            PosterPalette.accent(response.backgroundPosterUrl ?: response.posterUrl)
        }
    }
    val accent = posterAccent?.let { lerp(Ink, Color(it), 0.35f) }
        ?: listOf(Color(0xFF1E2129), Color(0xFF23262F), Color(0xFF2A2E3A))[apiName.hashCode().mod(3)]

    // ---- Values the new header and sections are built from ----
    val isEpisodeBased = response is TvSeriesLoadResponse || response is AnimeLoadResponse
    val alternateTitle = (response as? AnimeLoadResponse)?.let { anime ->
        listOfNotNull(anime.engName, anime.japName, anime.synonyms?.firstOrNull())
            .map { it.trim() }
            .firstOrNull { it.isNotBlank() && !it.equals(response.name, ignoreCase = true) }
    }
    val runtimeText = response.duration?.takeIf { it > 0 }?.let { formatRuntime(it, s) }
    val statusText = (response as? EpisodeResponse)?.showStatus?.let { showStatus ->
        when (showStatus) {
            ShowStatus.Ongoing -> s.extra2.statusOngoing
            ShowStatus.Completed -> s.extra2.statusCompleted
        }
    }
    val ratingValue = response.score?.toDouble(10)?.takeIf { it >= 0.1 }
    val ratingText = ratingValue?.let { String.format(Locale.getDefault(), "%.1f", it) }
    val genres = remember(response, enrichment) {
        val fromProvider = response.tags.orEmpty().filter { it.isNotBlank() }
        (if (fromProvider.isNotEmpty()) fromProvider else enrichment.genres)
            .distinct()
            .take(8)
    }
    // One dense line beside the poster rather than a wrapping row of chips: the
    // same facts at a fraction of the height.
    val metaLine = buildList {
        add(apiName)
        typeLabel(response.type.name)?.let { add(it) }
        response.year?.let { add(it.toString()) }
        runtimeText?.let { add(it) }
        statusText?.let { add(it) }
        response.contentRating?.takeIf { it.isNotBlank() }?.let { add(it) }
        ratingText?.let { add("★ $it") }
    }.joinToString("  ·  ")
    // Each genre opens the browser filtered to it. The names stay on the dense
    // metadata line as links instead of a chip row, so the hero does not grow to
    // fit them.
    val openGenre by rememberUpdatedState(onOpenGenre)
    val genreText = remember(genres, isEpisodeBased) {
        buildAnnotatedString {
            genres.forEachIndexed { index, name ->
                if (index > 0) append("  ·  ")
                withLink(
                    LinkAnnotation.Clickable(
                        tag = name,
                        styles = TextLinkStyles(
                            style = SpanStyle(color = BitCyan),
                            // The remote's focus is otherwise invisible on text.
                            focusedStyle = SpanStyle(color = Ink, background = BitCyan)
                        ),
                        linkInteractionListener = { openGenre(name, isEpisodeBased) }
                    )
                ) { append(name) }
            }
        }
    }
    val plotText = response.plot?.takeIf { it.isNotBlank() }
        ?: enrichment.overview?.takeIf { it.isNotBlank() }
    val actors = remember(response.actors, enrichment.actors) {
        TmdbMeta.mergeCast(response.actors.orEmpty(), enrichment.actors)
    }
    val trailerUrl = response.trailers.firstOrNull { it.extractorUrl.isNotBlank() }?.extractorUrl
    val nextAiringText = (response as? EpisodeResponse)?.nextAiring?.let { airing ->
        val waitMs = airing.unixTime * 1000L - System.currentTimeMillis()
        if (waitMs <= 0) null else s.extra2.nextEpisodeIn(formatAiring(waitMs, s))
    }
    val watchLabel = when {
        response.comingSoon -> s.extra2.comingSoon
        resumeEntry != null -> s.extra.resumeBtn
        // Continuing a series: say which episode Watch starts.
        lastFinished >= 0 && nextUp?.season != null && nextUp.episode != null ->
            "${s.btnWatch} · ${s.extra.episodeLabel(nextUp.season!!, nextUp.episode!!)}"
        else -> s.btnWatch
    }
    val displayEpisodes = remember(currentEpisodes, episodeSort) {
        when (episodeSort) {
            EpisodeSort.Number -> currentEpisodes
            EpisodeSort.Newest -> currentEpisodes.sortedByDescending { it.date ?: 0L }
            EpisodeSort.Oldest -> currentEpisodes.sortedBy { it.date ?: 0L }
            EpisodeSort.Rating -> currentEpisodes.sortedByDescending { it.score?.toDouble(10) ?: 0.0 }
        }
    }
    // The provider's own recommendations win; without them, TMDB's related titles
    // are shown and open as a search, since the app has no TMDB provider to open.
    val nsfwRevision = InterfacePrefs.revision
    val nsfwAllowed = remember(nsfwRevision) {
        com.bitstream.app.engine.nsfwContentAllowed()
    }
    val similarItems = remember(response, enrichment, nsfwAllowed) {
        val fromProvider = response.recommendations.orEmpty()
            .filter { it.url.isNotBlank() && it.name.isNotBlank() }
            .filter {
                nsfwAllowed || !com.bitstream.app.engine.isNsfwContent(
                    it.apiName,
                    it.type?.name
                )
            }
            .distinctBy { it.apiName + "|" + it.url }
            .take(20)
            .map { item ->
                SimilarItem(
                    name = item.name,
                    subtitle = item.apiName,
                    posterUrl = item.posterUrl,
                    rating = item.rating10(),
                    open = { onOpenDetail(item.apiName, item.url) },
                    live = LiveResult(
                        name = item.name,
                        url = item.url,
                        apiName = item.apiName,
                        posterUrl = item.posterUrl,
                        type = item.type?.name,
                        rating = item.rating10()
                    )
                )
            }
        if (fromProvider.isNotEmpty()) return@remember fromProvider
        enrichment.suggestions.take(20).map { suggestion ->
            SimilarItem(
                name = suggestion.name,
                subtitle = "",
                posterUrl = suggestion.posterUrl,
                rating = suggestion.rating,
                open = { onSearch(suggestion.name) }
            )
        }
    }

    // Landscape phones have the width for two independent reading columns.
    // The left one carries the poster, actions and synopsis; the right one is
    // the episode list, so choosing an episode never means scrolling past the
    // whole hero first. Narrow windows keep the single portrait column.
    // A movie has no episode column; splitting it left the right pane almost
    // empty, so only series/anime get the two-pane layout.
    val twoPane = isEpisodeBased && window.isLandscape && window.width >= 780.dp
    val hPad = if (twoPane) 0.dp else window.contentPadding

        @Composable
        fun DetailHeroSection() {
                val logo = response.logoUrl?.takeIf { it.isNotBlank() }
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(heroHeight)
                                .align(Alignment.TopStart)
                                .background(
                                    Brush.linearGradient(
                                        colors = listOf(Color(0xFF171B2C), accent.copy(alpha = 0.85f)),
                                        start = Offset.Zero,
                                        end = Offset.Infinite
                                    )
                                )
                        ) {
                            ArtworkImage(
                                url = response.backgroundPosterUrl?.takeIf { it.isNotBlank() },
                                headers = response.posterHeaders,
                                contentDescription = response.name,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(Color(0x99000000), Color(0x33000000), Ink)
                                        )
                                    )
                            )
                        }

                        // The poster and the title sit on the backdrop's lower edge, so
                        // the key art is never the stretched crop that fills the banner.
                        // A Box stacks its children, so the offset has to be padding on
                        // the Row itself; a Spacer here would not move it.
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = hPad)
                                .padding(top = heroHeight - heroOverlap),
                            verticalAlignment = Alignment.Top
                        ) {
                            PosterCard(
                                url = response.posterUrl ?: response.backgroundPosterUrl,
                                headers = response.posterHeaders,
                                name = response.name,
                                height = posterHeight
                            )
                            Spacer(Modifier.width(14.dp))
                            // Keep the genre links on the poster's bottom edge so the
                            // info column fills the hero instead of leaving a dead
                            // strip above the actions. Long titles still grow past the
                            // poster height, with a minimum gap before the genres.
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = posterHeight),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.padding(bottom = 6.dp)) {
                                    if (logo != null) {
                                        ArtworkImage(
                                            url = logo,
                                            headers = response.posterHeaders,
                                            contentDescription = response.name,
                                            modifier = Modifier
                                                .heightIn(max = if (window.isCompactLandscape) 32.dp else 44.dp)
                                                .fillMaxWidth(),
                                            contentScale = ContentScale.Fit
                                        )
                                    } else {
                                        FitTitle(
                                            text = response.name,
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = MaterialTheme.colorScheme.onBackground,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = if (window.isCompactLandscape) 1 else 2,
                                            minFontSize = 16.sp
                                        )
                                    }
                                    alternateTitle?.let { alt ->
                                        Spacer(Modifier.height(5.dp))
                                        Text(
                                            text = alt,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = CloudMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                // Keep the metadata and genres together on the
                                // poster's lower edge instead of spreading them
                                // across the column and leaving a gap in the middle.
                                if (metaLine.isNotBlank() || genres.isNotEmpty()) {
                                    Column(modifier = Modifier.padding(top = 6.dp)) {
                                        if (metaLine.isNotBlank()) {
                                            Text(
                                                text = metaLine,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = CloudMuted,
                                                maxLines = if (window.isCompactLandscape) 2 else 3,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (genres.isNotEmpty()) {
                                            if (metaLine.isNotBlank()) Spacer(Modifier.height(3.dp))
                                            Text(
                                                text = genreText,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = CloudMuted,
                                                maxLines = if (window.isCompactLandscape) 1 else 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                    }

        @Composable
        fun DetailActionsSection() {
                Column(modifier = Modifier.padding(horizontal = hPad)) {
                    Spacer(Modifier.height(blockGap))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        WatchButton(
                            label = watchLabel,
                            busy = resolving && !response.comingSoon,
                            enabled = !response.comingSoon,
                            modifier = Modifier
                                .weight(1f)
                                .tvInitialFocus(watchFocus, enabled = isTv)
                                .tvRemembersFocus(detailKey, "watch")
                        ) {
                            val entry = resumeEntry
                            if (entry != null) {
                                // Resume from the saved position instead of asking for
                                // a source again, like Home's continue-watching row.
                                onPlay(entry.toPlayRequest())
                            } else {
                                val data = movieData
                                    ?: nextUp?.data
                                    ?: response.url
                                resolve(data, response.name)
                            }
                        }
                        CircleIconButton(
                            icon = if (inList) R.drawable.ic_bookmark_filled else R.drawable.ic_bookmark,
                            tint = if (inList) BitCyan else MaterialTheme.colorScheme.onSurface,
                            contentDescription = if (inList) s.extra.removeFromList else s.addToList
                        ) {
                            inList = WatchlistStore.toggle(
                                context,
                                WatchlistEntry(
                                    key = response.url,
                                    title = response.name,
                                    url = response.url,
                                    posterUrl = response.posterUrl,
                                    apiName = apiName,
                                    type = response.type.name,
                                    addedAt = System.currentTimeMillis(),
                                    year = response.year
                                )
                            )
                        }
                        CircleIconButton(
                            icon = R.drawable.ic_share,
                            contentDescription = s.btnShare
                        ) {
                            shareTitle(context, response.name, apiName, response.url, s.btnShare)
                        }
                        trailerUrl?.let { link ->
                            CircleIconButton(
                                icon = R.drawable.ic_set_trailer,
                                contentDescription = s.extra2.trailer
                            ) {
                                openLink(context, link)
                            }
                        }
                    }

                    if (!response.comingSoon) {
                        Spacer(Modifier.height(10.dp))
                        DetailDownloadPill(s.extra.download) {
                            val data = movieData ?: nextUp?.data ?: response.url
                            resolve(data, response.name, forDownload = true)
                        }
                    }

                    if (resumeEntry != null) {
                        Spacer(Modifier.height(10.dp))
                        val remainingMin = ((resumeEntry.remainingMs + 59_999L) / 60_000L).toInt()
                        val resumeSeason = resumeEpisode?.season ?: resumeEntry.season
                        val resumeNumber = resumeEpisode?.episode ?: resumeEntry.episode
                        val hint = if (resumeSeason != null && resumeNumber != null) {
                            "${s.extra.episodeLabel(resumeSeason, resumeNumber)} · " +
                                s.resumeLeft(remainingMin)
                        } else {
                            s.resumeLeft(remainingMin)
                        }
                        Text(
                            text = hint,
                            color = CloudMuted,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    if (resolving || status.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (resolving) {
                                CircularProgressIndicator(
                                    color = BitCyan,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(
                                text = if (resolving) s.findingLink else status,
                                color = BitCyan,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
                    }

        @Composable
        fun DetailSynopsisSection() {
                Column(modifier = Modifier.padding(horizontal = hPad)) {
                    Spacer(Modifier.height(sectionGap))
                    SectionHeader(title = s.synopsis)
                    Spacer(Modifier.height(8.dp))
                    if (plotText == null && enriched) {
                        Text(
                            text = s.extra2.noSynopsis,
                            style = MaterialTheme.typography.bodyLarge,
                            color = CloudMuted
                        )
                    } else if (plotText != null) {
                        // Only offer the toggle when the collapsed text actually
                        // overflows, so it never promises more and shows nothing.
                        var synopsisOverflows by remember(plotText) { mutableStateOf(false) }
                        Text(
                            text = plotText,
                            style = MaterialTheme.typography.bodyLarge,
                            color = CloudMuted,
                            maxLines = if (synopsisExpanded) Int.MAX_VALUE else SYNOPSIS_COLLAPSED_LINES,
                            overflow = TextOverflow.Ellipsis,
                            onTextLayout = { layout ->
                                if (!synopsisExpanded) synopsisOverflows = layout.hasVisualOverflow
                            }
                        )
                        if (synopsisOverflows || synopsisExpanded) {
                            Spacer(Modifier.height(6.dp))
                            Pressable(onClick = { synopsisExpanded = !synopsisExpanded }) {
                                Text(
                                    text = if (synopsisExpanded) s.extra2.readLess else s.extra2.readMore,
                                    color = BitCyan,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
                    }

        @Composable
        fun DetailCastSection() {
                    Column {
                        Spacer(Modifier.height(sectionGap))
                        SectionHeader(title = s.cast, modifier = Modifier.padding(horizontal = hPad))
                        Spacer(Modifier.height(12.dp))
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = hPad),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            itemsIndexed(
                                actors,
                                key = { index, data -> "$index|${data.actor.name}" }
                            ) { _, data ->
                                CastItem(
                                    actor = data.actor,
                                    role = data.roleString,
                                    onClick = { onSearch(data.actor.name) }
                                )
                            }
                        }
                    }
                        }

        @Composable
        fun DetailEpisodesSection() {
                    Column(modifier = Modifier.padding(horizontal = hPad)) {
                        Spacer(Modifier.height(sectionGap))
                        SectionHeader(
                            title = s.episodes,
                            action = if (episodes.isEmpty()) null else s.totalEpisodes(episodes.size)
                        )
                        nextAiringText?.let { airing ->
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = airing,
                                color = BitCyan,
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        if (animeTracks.size > 1) {
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                animeTracks.keys.forEach { dub ->
                                    SeasonChip(
                                        label = when (dub) {
                                            DubStatus.Dubbed -> s.extra3.dubbed
                                            DubStatus.Subbed -> s.extra2.subbed
                                            else -> s.extra4.dubOriginal
                                        },
                                        selected = dub == activeDub
                                    ) { selectedDub = dub }
                                }
                            }
                        }
                        if (seasonGroups.size > 1) {
                            Spacer(Modifier.height(12.dp))
                            LazyRow(
                                state = rememberLazyListState(
                                    initialFirstVisibleItemIndex = seasonGroups
                                        .indexOfFirst { it.first == selectedSeason }
                                        .coerceAtLeast(0)
                                ),
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(seasonGroups, key = { it.first }) { (season, list) ->
                                    SeasonChip(
                                        label = "${s.season(season)} · ${list.size}",
                                        selected = season == selectedSeason
                                    ) { selectedSeason = season }
                                }
                            }
                        }
                        if (episodes.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = s.extra.episodeLongPressHint,
                                    color = CloudMuted,
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                // Nothing to offer when the provider sends neither
                                // dates nor ratings.
                                if (episodeSort != EpisodeSort.Number ||
                                    episodes.any { it.date != null || it.score != null }
                                ) {
                                    Spacer(Modifier.width(10.dp))
                                    // The arrow shows it opens a choice, unlike a tag.
                                    SortChip(label = sortLabel(s.extra2, episodeSort) + " ▾") {
                                        sortOpen = true
                                    }
                                }
                            }
                        }
                    }
                        }

        @Composable
        fun DetailNoEpisodesSection() {
                    Column(modifier = Modifier.padding(horizontal = hPad)) {
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = s.extra2.noEpisodesFound,
                            color = CloudMuted,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                        }

        @Composable
        fun DetailSimilarSection() {
                    Column {
                        Spacer(Modifier.height(sectionGap))
                        SectionHeader(title = s.similar, modifier = Modifier.padding(horizontal = hPad))
                        Spacer(Modifier.height(12.dp))
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = hPad),
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            itemsIndexed(
                                similarItems,
                                key = { index, item -> "$index|${item.name}" }
                            ) { i, item ->
                                Pressable(
                                    onClick = item.open,
                                    onLongClick = item.live?.let { live -> { similarAction = live } },
                                    modifier = Modifier.tvRemembersFocus(detailKey, "similar:${item.name}")
                                ) {
                                    RemotePosterCard(
                                        title = item.name,
                                        subtitle = item.subtitle,
                                        posterUrl = item.posterUrl,
                                        index = i,
                                        width = posterWidth,
                                        rating = item.rating
                                    )
                                }
                            }
                        }
                    }
                        }

        fun LazyListScope.DetailEpisodeRows() {
            itemsIndexed(
                displayEpisodes,
                key = { index, episode -> "$index|${episode.data}" }
            ) { index, episode ->
                val savedProgress = episodeProgressByData[episode.data]
                val isResumeEpisode = resumeEpisode != null && episode.data == resumeEpisode.data
                val watched = savedProgress?.isFinished == true
                val progress = if (watched) {
                    null
                } else {
                    savedProgress?.fraction
                        ?: if (isResumeEpisode) resumeEntry.progress else null
                }
                val fallbackNumber = currentEpisodes
                    .indexOfFirst { it.data == episode.data }
                    .takeIf { it >= 0 }
                    ?.plus(1)
                    ?: (index + 1)
                EpisodeRow(
                    number = episode.episode ?: fallbackNumber,
                    name = episode.name
                        ?: "${s.extra2.episodeTag} ${episode.episode ?: fallbackNumber}",
                    busy = resolving && sheetData == episode.data,
                    duration = formatRuntime(episode.runTime, s),
                    airDate = formatAirDate(episode.date),
                    rating = episode.score?.toDouble(10)?.takeIf { it >= 0.1 },
                    posterUrl = episode.posterUrl?.takeIf { it.isNotBlank() }
                        ?: enrichment.stills[(episode.season ?: 1) to (episode.episode ?: 0)],
                    headers = response.posterHeaders,
                    description = episodeDescriptions[episode.data],
                    progress = progress,
                    watched = watched,
                    compact = twoPane || window.isCompactLandscape,
                    modifier = Modifier
                        .padding(horizontal = hPad)
                        .tvRemembersFocus(detailKey, episode.data),
                    onClick = {
                        val entry = resumeEntry
                        // The episode with saved playback is Continue watching:
                        // reuse its last stream instead of asking for a source
                        // again. Other episodes still resolve normally.
                        if (entry != null &&
                            entry.matchesEpisode(episode.data, episode.season, episode.episode)
                        ) {
                            onPlay(entry.toPlayRequest())
                        } else {
                            resolve(episode.data, response.name)
                        }
                    },
                    onLongClick = {
                        // CloudStream exposes watched options on long-press; the
                        // sheet offers this episode or everything up to it.
                        episodeAction = episode
                    }
                )
            }

        }

    Box(modifier = Modifier.fillMaxSize().background(Ink)) {
        if (twoPane) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .padding(horizontal = window.pagePadding),
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                LazyColumn(
                    modifier = Modifier.weight(0.48f).fillMaxHeight(),
                    contentPadding = PaddingValues(bottom = window.overlayBottomPadding)
                ) {
                    item(key = "hero") { DetailHeroSection() }
                    item(key = "actions") { DetailActionsSection() }
                    item(key = "synopsis") { DetailSynopsisSection() }
                    if (showCast && actors.isNotEmpty()) item(key = "cast") { DetailCastSection() }
                }
                LazyColumn(
                    // The right pane has no hero to bleed under the status bar.
                    modifier = Modifier
                        .weight(0.52f)
                        .fillMaxHeight()
                        .statusBarsPadding(),
                    contentPadding = PaddingValues(bottom = window.overlayBottomPadding)
                ) {
                    if (isEpisodeBased) item(key = "episodes") { DetailEpisodesSection() }
                    if (isEpisodeBased && episodes.isEmpty()) item(key = "noEpisodes") { DetailNoEpisodesSection() }
                    DetailEpisodeRows()
                    if (showSimilar && similarItems.isNotEmpty()) item(key = "similar") { DetailSimilarSection() }
                }
            }
        } else {
            val pageState = rememberLazyListState()
            val scrolled by remember { derivedStateOf { pageState.firstVisibleItemIndex > 0 } }
            LazyColumn(
                state = pageState,
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(bottom = 32.dp)
            ) {
                item(key = "hero") { DetailHeroSection() }
                item(key = "actions") { DetailActionsSection() }
                item(key = "synopsis") { DetailSynopsisSection() }
                if (showCast && actors.isNotEmpty()) item(key = "cast") { DetailCastSection() }
                if (isEpisodeBased) item(key = "episodes") { DetailEpisodesSection() }
                if (isEpisodeBased && episodes.isEmpty()) item(key = "noEpisodes") { DetailNoEpisodesSection() }
                DetailEpisodeRows()
                if (showSimilar && similarItems.isNotEmpty()) item(key = "similar") { DetailSimilarSection() }
            }
            // Once the artwork scrolls away, text must not run under the clock.
            if (scrolled) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .windowInsetsTopHeight(WindowInsets.statusBars)
                        .background(Ink)
                )
            }
        }

        // Always-reachable back: the header scrolls, this does not.
        FloatingBack(onBack)
    }

    if (showSheet) {
        // Ranked once per list: linkHeight runs a regex, and sortedByDescending
        // would call it on every comparison otherwise.
        val rankedLinks = remember(sheetLinks) {
            sheetLinks
                .map { it to linkHeight(it) }
                .sortedByDescending { it.second }
                .map { it.first }
        }
        // Resolution filter, same as the in-player source picker.
        val resolutionChoices = remember(sheetLinks) { resolutionOptions(sheetLinks) }
        var sheetResolution by remember { mutableStateOf<Int?>(null) }
        LaunchedEffect(resolutionChoices) {
            if (sheetResolution != null && sheetResolution !in resolutionChoices) {
                sheetResolution = null
            }
        }
        val shownLinks = if (sheetResolution == null) {
            rankedLinks
        } else {
            rankedLinks.filter { linkHeight(it) == sheetResolution }
        }
        PickerOverlayLazy(
            title = s.source,
            subtitle = sheetTitle.takeIf { it.isNotBlank() },
            onClose = { showSheet = false }
        ) {
            if (searching) {
                item(key = "status") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            color = BitCyan,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            s.findingLink,
                            color = CloudMuted,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
            if (resolutionChoices.size > 1) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PickerChoiceChip(s.all, sheetResolution == null) { sheetResolution = null }
                        resolutionChoices.forEach { h ->
                            PickerChoiceChip(heightLabel(h), sheetResolution == h) {
                                sheetResolution = h
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                }
            }
            // Best resolution first, same order and labels as the player's source
            // picker. Probing each manifest here made opening this sheet noticeably
            // heavier than the in-player one.
            items(shownLinks, key = { it.url }) { link ->
                // Probe only while the row is visible; the result upgrades the
                // badge when the link does not declare a quality, and flags a source
                // that cannot be reached at all.
                var health by remember(link.url) { mutableStateOf(SourceProbe.cached(link.url)) }
                LaunchedEffect(link.url) {
                    if (health == null) health = SourceProbe.probe(link)
                }
                PickerRow(
                    title = link.name.ifBlank { link.source.ifBlank { s.source } },
                    subtitle = link.source.takeIf { it.isNotBlank() },
                    leading = {
                        PickerBadge(declaredQualityLabel(link) ?: health?.resolution, accent = false)
                    },
                    trailing = { SourceHealthBadge(health) },
                    showChevron = true
                ) {
                    showSheet = false
                    if (downloadMode) {
                        downloadLink(link, sheetData)
                    } else {
                        playLink(link, sheetTitle, sheetSubs, sheetData)
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            if (sheetLinks.isEmpty() && !searching) {
                item {
                    Text(
                        // Stremio may need a stream addon rather than another try.
                        status.ifBlank { s.noPlayableLink },
                        color = CloudMuted,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            if (shownLinks.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(10.dp))
                    SourceHealthLegend()
                }
            }
        }
    }

    // Long-press menu for an episode: CloudStream's watched options. The second
    // row is hidden for the first episode, where it would just repeat the first.
    episodeAction?.let { episode ->
        val isWatched = episodeProgressByData[episode.data]?.isFinished == true
        val upToEpisodes = remember(episode, orderedEpisodes) {
            val idx = orderedEpisodes.indexOfFirst { it === episode || it.data == episode.data }
            if (idx >= 0) orderedEpisodes.take(idx + 1) else listOf(episode)
        }
        val upToKeys = remember(upToEpisodes, watchKeyValue) {
            upToEpisodes.mapNotNull { ep ->
                ep.data.takeIf { it.isNotBlank() }
                    ?.let { EpisodeProgressStore.key(watchKeyValue, it) }
            }
        }
        // Marking the saved episode watched or unwatched must also clear the
        // series Continue watching entry, or Home and the main button keep
        // offering the old stream.
        fun clearSavedWatchIf(matches: (WatchEntry) -> Boolean) {
            val saved = WatchStore.get(context, watchKeyValue) ?: return
            if (matches(saved)) WatchStore.remove(context, watchKeyValue)
        }
        MediaActionSheet(
            title = episode.name?.takeIf { it.isNotBlank() }
                ?: "${s.extra2.episodeTag} ${episode.episode ?: 1}",
            subtitle = run {
                val season = episode.season
                val number = episode.episode
                if (season != null && number != null) s.extra.episodeLabel(season, number) else null
            },
            actions = buildList {
                add(
                    MediaAction(
                        label = if (isWatched) s.extra2.markAsUnwatched else s.extra2.markAsWatched
                    ) {
                        haptics.play(if (isWatched) Haptic.ToggleOff else Haptic.ToggleOn)
                        val key = EpisodeProgressStore.key(watchKeyValue, episode.data)
                        if (isWatched) {
                            EpisodeProgressStore.clearEpisode(context, key)
                            NoticeBus.show(s.extra.markedUnwatched)
                        } else {
                            EpisodeProgressStore.markWatched(context, key)
                            NoticeBus.show(s.extra.markedWatched)
                        }
                        clearSavedWatchIf {
                            it.matchesEpisode(episode.data, episode.season, episode.episode)
                        }
                    }
                )
                if (upToKeys.size > 1) {
                    add(
                        MediaAction(
                            label = if (isWatched) {
                                s.extra2.removeWatchedUpTo
                            } else {
                                s.extra2.markWatchedUpTo
                            }
                        ) {
                            if (isWatched) {
                                EpisodeProgressStore.clearRange(context, upToKeys)
                                NoticeBus.show(s.extra.markedUnwatched)
                            } else {
                                EpisodeProgressStore.markWatchedRange(context, upToKeys)
                                NoticeBus.show(s.extra.markedWatched)
                            }
                            clearSavedWatchIf { saved ->
                                upToEpisodes.any { ep ->
                                    saved.matchesEpisode(ep.data, ep.season, ep.episode)
                                }
                            }
                        }
                    )
                }
                add(
                    MediaAction(
                        label = s.extra.download,
                        icon = R.drawable.ic_player_download
                    ) {
                        resolve(episode.data, response.name, forDownload = true)
                    }
                )
            },
            onDismiss = { episodeAction = null }
        )
    }

    similarAction?.let { item ->
        MediaActionSheet(
            title = item.name,
            subtitle = item.apiName,
            actions = liveResultActions(item),
            onDismiss = { similarAction = null }
        )
    }
    if (sortOpen) {
        MediaActionSheet(
            title = s.extra2.sortEpisodes,
            subtitle = null,
            actions = EpisodeSort.entries.filter { sort ->
                when (sort) {
                    EpisodeSort.Number -> true
                    EpisodeSort.Newest, EpisodeSort.Oldest -> episodes.any { it.date != null }
                    EpisodeSort.Rating -> episodes.any { it.score != null }
                }
            }.map { sort ->
                val mark = if (sort == episodeSort) "✓ " else ""
                MediaAction(mark + sortLabel(s.extra2, sort)) {
                    episodeSort = sort
                    sortOpen = false
                }
            },
            onDismiss = { sortOpen = false }
        )
    }
}

private sealed interface DetailState {
    data object Loading : DetailState
    data object Error : DetailState
    data class Ready(val data: LoadResponse) : DetailState
}

/** Keeps a loaded detail page alive while the player opens on top of it. */
private object DetailMemory {
    private const val MAX = 20
    private const val FRESH_MS = 10 * 60_000L

    private class Entry(val response: LoadResponse, val loadedAt: Long)

    private val map = object : LinkedHashMap<String, Entry>(MAX, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Entry>?) =
            size > MAX
    }

    @Synchronized fun get(key: String): LoadResponse? = map[key]?.response

    @Synchronized fun isFresh(key: String): Boolean =
        map[key]?.let { SystemClock.elapsedRealtime() - it.loadedAt < FRESH_MS } == true

    @Synchronized fun put(key: String, value: LoadResponse) {
        map[key] = Entry(value, SystemClock.elapsedRealtime())
    }
}

/** Back floating over the artwork, in the same place while loading and loaded. */
@Composable
private fun BoxScope.FloatingBack(onBack: () -> Unit) {
    val s = LocalStrings.current
    Pressable(
        onClick = onBack,
        modifier = Modifier
            .align(Alignment.TopStart)
            .systemBarsPadding()
            .padding(start = 16.dp, top = 8.dp)
            .size(40.dp)
            .glassSurface(RoundedCornerShape(50), tint = Color(0x66000000))
            .semantics { contentDescription = s.back }
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(R.drawable.ic_player_back),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun DetailError(onBack: () -> Unit, onRetry: () -> Unit) {
    val s = LocalStrings.current
    val isTv = LocalIsTv.current
    val retryFocus = remember { FocusRequester() }
    Box(Modifier.fillMaxSize().background(Ink), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = s.errorLoading, color = CloudMuted, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                GhostButton(text = s.back) { onBack() }
                GhostButton(
                    text = s.retry,
                    modifier = Modifier.tvInitialFocus(retryFocus, enabled = isTv)
                ) { onRetry() }
            }
        }
    }
}

/** Episode descriptions are often HTML; show a readable single-line version. */
private val EpisodeHtmlTag = Regex("<[^>]+>")
private val EpisodeWhitespace = Regex("\\s+")

private fun stripHtml(text: String): String =
    text.replace(EpisodeHtmlTag, " ")
        .replace(EpisodeWhitespace, " ")
        .trim()

/** Episode runtime: providers give minutes (CloudStream multiplies by 60). */
private fun formatRuntime(minutes: Int?, s: BitStrings): String {
    if (minutes == null || minutes <= 0) return ""
    val h = minutes / 60
    val m = minutes % 60
    val units = s.extra4
    return when {
        h > 0 && m > 0 -> "${units.durationHours(h)} ${units.durationMinutes(m)}"
        h > 0 -> units.durationHours(h)
        else -> units.durationMinutes(minutes)
    }
}

@Composable
private fun SeasonChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val bg by animateColorAsState(
        targetValue = if (selected) BitCyan else InkSurfaceVariant,
        animationSpec = tween(Motion.Standard),
        label = "seasonBg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) Ink else CloudMuted,
        animationSpec = tween(Motion.Standard),
        label = "seasonFg"
    )
    Pressable(
        onClick = onClick,
        modifier = Modifier.semantics { this.selected = selected }
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(bg)
                .padding(horizontal = 18.dp, vertical = 10.dp)
        ) {
            Text(
                text = label,
                color = fg,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun EpisodeRow(
    number: Int,
    name: String,
    duration: String,
    posterUrl: String?,
    modifier: Modifier = Modifier,
    headers: Map<String, String>? = null,
    airDate: String = "",
    rating: Double? = null,
    description: String? = null,
    progress: Float? = null,
    watched: Boolean = false,
    /** Its sources are being looked up. */
    busy: Boolean = false,
    // Landscape panes are narrow and short: a shorter row shows more episodes
    // without shrinking the text into unreadable columns.
    compact: Boolean = false,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null
) {
    val s = LocalStrings.current
    val state = when {
        busy -> s.findingLink
        watched -> s.extra4.watchedState
        else -> null
    }
    Pressable(
        onClick = onClick,
        onLongClick = onLongClick,
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = if (compact) 3.dp else 5.dp)
            .semantics { state?.let { stateDescription = it } }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(SmoothCornerShape(18.dp))
                .background(InkSurface)
                .padding(if (compact) 8.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(if (compact) 96.dp else 120.dp)
                    .height(if (compact) 54.dp else 68.dp)
                    .clip(SmoothCornerShape(12.dp))
                    .background(InkSurfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                val thumb = posterUrl?.takeIf { it.isNotBlank() }
                if (thumb != null) {
                    ArtworkImage(
                        url = thumb,
                        headers = headers,
                        // The row already reads the name.
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(5.dp)
                        .clip(SmoothCornerShape(6.dp))
                        .background(Color(0xCC000000))
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = "$number",
                        color = Color.White,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                // CloudStream puts the play state on the episode artwork itself,
                // in the middle of the thumbnail, instead of parking a small
                // play glyph at the far right of the row.
                if (busy) {
                    CircularProgressIndicator(
                        color = BitCyan,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(if (compact) 26.dp else 30.dp)
                    )
                } else {
                    EpisodePlayBadge(
                        watched = watched,
                        progress = progress,
                        compact = compact
                    )
                }
            }
            Spacer(Modifier.width(if (compact) 10.dp else 14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!description.isNullOrBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = CloudMuted,
                        maxLines = if (compact) 1 else 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val meta = listOf(duration, airDate).filter { it.isNotBlank() }.joinToString(" · ")
                if (meta.isNotBlank() || rating != null) {
                    Spacer(Modifier.height(3.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (rating != null) {
                            Icon(
                                painter = painterResource(R.drawable.ic_star),
                                contentDescription = null,
                                tint = CloudMuted,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = String.format(Locale.getDefault(), "%.1f", rating),
                                style = MaterialTheme.typography.bodySmall,
                                color = CloudMuted,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (meta.isNotBlank()) Spacer(Modifier.width(10.dp))
                        }
                        if (meta.isNotBlank()) {
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.bodySmall,
                                color = CloudMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * The play, watch-progress ring or watched check that CloudStream centres on
 * an episode's still. [progress] draws the ring; [watched] replaces both with a
 * check so a finished episode reads at a glance.
 */
@Composable
private fun EpisodePlayBadge(
    watched: Boolean,
    progress: Float?,
    compact: Boolean
) {
    val badgeSize = if (compact) 34.dp else 40.dp
    Box(
        modifier = Modifier.size(badgeSize),
        contentAlignment = Alignment.Center
    ) {
        if (watched) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xB3000000)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "✓",
                    color = BitCyan,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        } else {
            if (progress != null) {
                val fraction = progress.coerceIn(0f, 1f)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 2.5.dp.toPx()
                    val arcSize = Size(size.width - strokePx, size.height - strokePx)
                    val topLeft = Offset(strokePx / 2f, strokePx / 2f)
                    val arcStyle = Stroke(width = strokePx, cap = StrokeCap.Round)
                    drawArc(
                        color = Color(0x66FFFFFF),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = arcStyle
                    )
                    if (fraction > 0f) {
                        drawArc(
                            color = Color.White,
                            startAngle = -90f,
                            sweepAngle = 360f * fraction,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = arcStyle
                        )
                    }
                }
            }
            Box(
                modifier = Modifier
                    .size(if (compact) 26.dp else 30.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0x99000000)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_player_play),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(if (compact) 13.dp else 15.dp)
                )
            }
        }
    }
}

@Composable
private fun CastItem(actor: Actor, role: String?, onClick: () -> Unit) {
    Pressable(
        onClick = onClick,
        modifier = Modifier.width(86.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
        Box(
            modifier = Modifier
                .size(76.dp)
                .clip(RoundedCornerShape(50))
                .background(InkSurfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            val image = actor.image?.takeIf { it.isNotBlank() }
            if (image != null) {
                AsyncImage(
                    model = image,
                    contentDescription = actor.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = actor.name.trim().firstOrNull()?.uppercase() ?: "?",
                    color = BitCyan,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = actor.name,
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodySmall,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        if (!role.isNullOrBlank()) {
            Text(
                text = role,
                color = CloudMuted,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
        }
    }
}

@Composable
private fun CircleIconButton(
    icon: Int,
    tint: Color = Color.White,
    contentDescription: String? = null,
    onClick: () -> Unit
) {
    Pressable(
        onClick = onClick,
        modifier = Modifier
            .size(52.dp)
            .glassSurface(RoundedCornerShape(50), tint = InkSurfaceVariant)
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(icon),
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}
/**
 * Draws a remote image, carrying the provider's poster headers through Coil.
 * Some providers serve their artwork only when the request repeats their Referer
 * or User-Agent, so a bare URL load silently fails.
 */
@Composable
private fun ArtworkImage(
    url: String?,
    headers: Map<String, String>?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    val model = remember(url, headers) {
        when {
            url.isNullOrBlank() -> null
            headers.isNullOrEmpty() -> url
            else -> ImageRequest.Builder(context)
                .data(url)
                .httpHeaders(
                    NetworkHeaders.Builder().apply {
                        headers.forEach { (key, value) -> set(key, value) }
                    }.build()
                )
                .build()
        }
    }
    if (model != null) {
        AsyncImage(
            model = model,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    }
}

/** The 2:3 key art at the start of the header. */
@Composable
private fun PosterCard(
    url: String?,
    headers: Map<String, String>?,
    name: String,
    height: Dp = 168.dp
) {
    val shape = SmoothCornerShape(14.dp)
    Box(
        modifier = Modifier
            .width(height * (2f / 3f))
            .height(height)
            .clip(shape)
            .background(InkSurfaceVariant)
            .border(1.dp, Color(0x1FFFFFFF), shape)
    ) {
        ArtworkImage(
            url = url,
            headers = headers,
            contentDescription = name,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/** A compact secondary action such as Download under the main buttons. */
@Composable
private fun DetailDownloadPill(label: String, onClick: () -> Unit) {
    Pressable(onClick = onClick) {
        Row(
            modifier = Modifier
                .glassSurface(RoundedCornerShape(50), tint = InkSurfaceVariant)
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_player_download),
                contentDescription = null,
                tint = CloudMuted,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = label,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

/** The primary play action: the play glyph, a label and a busy state. */
@Composable
private fun WatchButton(
    label: String,
    busy: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val finding = LocalStrings.current.findingLink
    Pressable(
        onClick = { if (enabled && !busy) onClick() },
        modifier = modifier
            .semantics { if (busy) stateDescription = finding }
            .graphicsLayer { alpha = if (enabled) 1f else 0.55f }
            .glassSurface(RoundedCornerShape(50), tint = Color.White.copy(alpha = 0.92f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .padding(vertical = 15.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (busy) {
                CircularProgressIndicator(
                    color = Ink,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_player_play),
                    contentDescription = null,
                    tint = Ink,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(9.dp))
                Text(
                    text = label,
                    color = Ink,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/** Small pill that opens the episode sort menu. */
@Composable
private fun SortChip(label: String, onClick: () -> Unit) {
    Pressable(onClick = onClick) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(InkSurfaceVariant)
                .padding(horizontal = 12.dp, vertical = 7.dp)
        ) {
            Text(
                text = label,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1
            )
        }
    }
}

/** Episode order on the detail page; mirrors CloudStream's EpisodeSortType. */
private enum class EpisodeSort { Number, Newest, Oldest, Rating }

private fun sortLabel(extra: BitStringsExtra2, sort: EpisodeSort): String = when (sort) {
    EpisodeSort.Number -> extra.sortNumber
    EpisodeSort.Newest -> extra.sortNewest
    EpisodeSort.Oldest -> extra.sortOldest
    EpisodeSort.Rating -> extra.sortRating
}

/** A poster in the Similar row: provider hits open the detail, TMDB ones search. */
private data class SimilarItem(
    val name: String,
    val subtitle: String,
    val posterUrl: String?,
    val rating: Double?,
    val open: () -> Unit,
    /** Set for titles from a source; suggestions only open a search. */
    val live: LiveResult? = null
)

private val airDateFormat = object : ThreadLocal<Pair<Locale, DateFormat>>() {
    override fun initialValue(): Pair<Locale, DateFormat> {
        val locale = Locale.getDefault()
        return locale to DateFormat.getDateInstance(DateFormat.MEDIUM, locale)
    }
}

/** Providers write `date` as seconds or milliseconds; accept both. */
private fun formatAirDate(date: Long?): String {
    if (date == null || date <= 0L) return ""
    val millis = if (date > 10_000_000_000L) date else date * 1000L
    return runCatching {
        val locale = Locale.getDefault()
        val cached = airDateFormat.get()
        val format = if (cached.first == locale) {
            cached.second
        } else {
            DateFormat.getDateInstance(DateFormat.MEDIUM, locale).also {
                airDateFormat.set(locale to it)
            }
        }
        format.format(Date(millis))
    }.getOrDefault("")
}

/** "3d 4h", "5h 10m" or "42m" until the next episode airs. */
private fun formatAiring(waitMs: Long, s: BitStrings): String {
    val totalMinutes = (waitMs + 59_999L) / 60_000L
    val days = totalMinutes / (60L * 24L)
    val hours = (totalMinutes % (60L * 24L)) / 60L
    val minutes = totalMinutes % 60L
    val units = s.extra4
    return when {
        days > 0 -> "${units.durationDays(days.toInt())} ${units.durationHours(hours.toInt())}"
        hours > 0 -> "${units.durationHours(hours.toInt())} ${units.durationMinutes(minutes.toInt())}"
        else -> units.durationMinutes(minutes.toInt())
    }
}

/** Header geometry: the backdrop height and how far the poster overlaps it. */
private val DetailHeroOverlap = 60.dp

/** How many lines a collapsed synopsis shows. */
private const val SYNOPSIS_COLLAPSED_LINES = 4
