package com.bitstream.app.ui.screens.providers

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.collectAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.bitstream.app.ui.tv.LocalIsTv
import com.bitstream.app.data.InterfacePrefs
import com.bitstream.app.data.SourcesPrefs
import com.bitstream.app.engine.SourceTasks
import com.bitstream.app.engine.AvailableProvider
import com.bitstream.app.engine.Engine
import com.bitstream.app.engine.HomeFeedCache
import com.bitstream.app.engine.PluginRemovalPrefs
import com.bitstream.app.engine.ProviderCatalogCache
import com.bitstream.app.engine.ProviderCategories
import com.bitstream.app.engine.ProviderPrefs
import com.bitstream.app.engine.isNsfwProvider
import com.bitstream.app.engine.isNsfwTypeList
import com.bitstream.app.engine.loadProviderCatalog
import com.bitstream.app.engine.sourceLanguageKey
import com.bitstream.app.engine.withInstalledVersion
import com.bitstream.app.engine.sourceLanguageLabel
import com.bitstream.app.ui.components.BackPill
import com.bitstream.app.ui.components.BitToggle
import com.bitstream.app.ui.components.ConfirmDialog
import com.bitstream.app.ui.components.EmptyState
import com.bitstream.app.ui.components.GlassDialog
import com.bitstream.app.ui.components.GlassDialogActions
import com.bitstream.app.ui.components.GlassDialogButton
import com.bitstream.app.ui.components.GlassDialogField
import com.bitstream.app.ui.components.GlassDialogTitle
import com.bitstream.app.ui.components.GlassSearchField
import com.bitstream.app.ui.components.NoticeBus
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.components.ShimmerProviderRows
import com.bitstream.app.ui.components.foldForSearch
import com.bitstream.app.ui.components.matchesFolded
import com.bitstream.app.ui.glass.glassSurface
import com.bitstream.app.ui.i18n.BitStrings
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.InkSurfaceVariant
import com.bitstream.app.ui.theme.LocalBitWindow
import com.bitstream.app.ui.theme.SmoothCornerShape
import com.lagradost.cloudstream3.APIHolder
import com.lagradost.cloudstream3.MainAPI
import com.lagradost.cloudstream3.plugins.PluginManager
import com.lagradost.cloudstream3.plugins.RepositoryManager
import com.lagradost.cloudstream3.ui.settings.extensions.RepositoryData
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

private const val TAB_PROVIDERS = 0
private const val TAB_EXTENSIONS = 1

private const val PROVIDER_SORT_NAME_ASC = 0
private const val PROVIDER_SORT_NAME_DESC = 1
private const val PROVIDER_SORT_ENABLED_FIRST = 2
private const val PROVIDER_SORT_DISABLED_FIRST = 3
private const val PROVIDER_SORT_EXTENSION = 4

private const val PROVIDER_FILTER_ALL = 0
private const val PROVIDER_FILTER_ENABLED = 1
private const val PROVIDER_FILTER_DISABLED = 2

private const val EXTENSION_SORT_NAME_ASC = 0
private const val EXTENSION_SORT_NAME_DESC = 1
private const val EXTENSION_SORT_UPDATES_FIRST = 2
private const val EXTENSION_SORT_INSTALLED_FIRST = 3
private const val EXTENSION_SORT_REPO = 4

private const val EXTENSION_FILTER_ALL = 0
private const val EXTENSION_FILTER_NOT_INSTALLED = 1
private const val EXTENSION_FILTER_UPDATES = 2

private data class InstalledPlugin(
    val path: String,
    val internalName: String,
    val version: Int
)

/**
 * State an extension had before the user installed or updated it in this view.
 * Keeping it for filtering and sorting stops the row jumping away or to the top
 * while the user is going through several extensions in a row.
 */
private data class KeptExtensionState(
    val installed: Boolean,
    val updateAvailable: Boolean
)

private sealed interface ProviderItem {
    data class Header(val label: String, val count: Int) : ProviderItem
    data class Row(val api: MainAPI) : ProviderItem
}

private enum class BulkTone { Primary, Secondary, Destructive }

private data class SourceTypeGroup(
    val id: String,
    val label: String,
    val types: Set<String>
)

private enum class SourceFilterDialog {
    ProviderLanguages,
    ProviderTypes,
    ExtensionLanguages,
    ExtensionTypes,
    ExtensionRepos
}

private class SourceFilterState(context: Context) {
    var providerLanguages by mutableStateOf(SourcesPrefs.providerLanguages(context))
    var providerTypes by mutableStateOf(SourcesPrefs.providerTypes(context))
    var extensionLanguages by mutableStateOf(SourcesPrefs.extensionLanguages(context))
    var extensionTypes by mutableStateOf(SourcesPrefs.extensionTypes(context))
    var extensionRepos by mutableStateOf(SourcesPrefs.extensionRepos(context))
    var dialog by mutableStateOf<SourceFilterDialog?>(null)

    fun setProviderLanguages(ctx: Context, value: Set<String>) {
        providerLanguages = value
        SourcesPrefs.setProviderLanguages(ctx, value)
    }

    fun setProviderTypes(ctx: Context, value: Set<String>) {
        providerTypes = value
        SourcesPrefs.setProviderTypes(ctx, value)
    }

    fun clearProvider(ctx: Context) {
        setProviderLanguages(ctx, emptySet())
        setProviderTypes(ctx, emptySet())
    }

    fun setExtensionLanguages(ctx: Context, value: Set<String>) {
        extensionLanguages = value
        SourcesPrefs.setExtensionLanguages(ctx, value)
    }

    fun setExtensionTypes(ctx: Context, value: Set<String>) {
        extensionTypes = value
        SourcesPrefs.setExtensionTypes(ctx, value)
    }

    fun setExtensionRepos(ctx: Context, value: Set<String>) {
        extensionRepos = value
        SourcesPrefs.setExtensionRepos(ctx, value)
    }

    fun clearExtensions(ctx: Context) {
        setExtensionLanguages(ctx, emptySet())
        setExtensionTypes(ctx, emptySet())
        setExtensionRepos(ctx, emptySet())
    }
}

private fun sourceTypeGroups(s: BitStrings): List<SourceTypeGroup> = listOf(
    SourceTypeGroup("movies", s.extra.typeMovies, setOf("Movie")),
    SourceTypeGroup("series", s.extra.typeSeries, setOf("TvSeries")),
    SourceTypeGroup("anime", s.extra.typeAnime, setOf("Anime", "AnimeMovie", "OVA")),
    SourceTypeGroup("cartoons", s.extra4.sourceTypeCartoons, setOf("Cartoon")),
    SourceTypeGroup("asian", s.extra4.sourceTypeAsianDrama, setOf("AsianDrama")),
    SourceTypeGroup("live", s.extra4.sourceTypeLive, setOf("Live")),
    SourceTypeGroup("docs", s.extra4.sourceTypeDocumentaries, setOf("Documentary")),
    SourceTypeGroup("torrent", s.extra4.sourceTypeTorrent, setOf("Torrent")),
    SourceTypeGroup(
        "audio",
        s.extra4.sourceTypeAudio,
        setOf("Audio", "AudioBook", "Podcast", "Music")
    ),
    SourceTypeGroup("nsfw", s.extra4.nsfwLabel, setOf("NSFW")),
    SourceTypeGroup(
        "others",
        s.extra4.sourceTypeOthers,
        setOf("CustomMedia", "Video", "Others")
    )
)

private fun sourceTypeIdsFor(
    tvTypes: List<String>,
    groups: List<SourceTypeGroup>
): Set<String> {
    val normalized = tvTypes.map { it.trim() }.filter { it.isNotEmpty() }
    if (normalized.isEmpty()) return setOf("others")
    return groups
        .filter { group -> normalized.any { it in group.types } }
        .map { it.id }
        .toSet()
        .ifEmpty { setOf("others") }
}

private fun matchesSourceTypeFilter(
    tvTypes: List<String>,
    selected: Set<String>,
    groups: List<SourceTypeGroup>
): Boolean =
    selected.isEmpty() || sourceTypeIdsFor(tvTypes, groups).any { it in selected }

private fun languageFilterOptions(
    keys: Set<String>,
    localizedTo: String?,
    unknownLabel: String
): List<Pair<String, String>> = keys.map { key ->
    key to if (key.isEmpty()) {
        unknownLabel
    } else {
        sourceLanguageLabel(key, localizedTo, unknownLabel)
    }
}.sortedBy { (_, label) -> label.substringAfter('\u00a0').lowercase() }

@Composable
fun ProvidersScreen(onBack: () -> Unit, showBack: Boolean = true) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val window = LocalBitWindow.current
    val scope = rememberCoroutineScope()
    val localizedTo = com.bitstream.app.data.AppLanguage.current(context)
    val providerVersion = ProviderPrefs.version
    val interfaceRevision = InterfacePrefs.revision
    val nsfwAllowed = remember(interfaceRevision) { InterfacePrefs.nsfwEnabled(context) }
    val listState = rememberLazyListState()

    var tab by rememberSaveable { mutableIntStateOf(TAB_PROVIDERS) }
    var query by rememberSaveable { mutableStateOf("") }
    // Bumped when the loaded plugin registry changes. It refreshes the provider
    // and installed-extension lists, but must not refetch the catalog.
    var version by remember { mutableIntStateOf(0) }
    // Only explicit catalog refresh actions (Reload, adding a repository, a
    // failed fetch retry) bump this. Installing one extension used to bump the
    // same value as a full reload, which made the whole Extensions tab refresh
    // after every install.
    var catalogRevision by remember { mutableIntStateOf(0) }
    var catalog by remember { mutableStateOf<List<AvailableProvider>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    // Distinguishes "the repos returned nothing" from "the catalog could not be
    // fetched", which otherwise both look like an empty list.
    var catalogFailed by remember { mutableStateOf(false) }
    // Installs, updates and reloads outlive this screen; see SourceTasks.
    val installing = SourceTasks.installing
    val updatingAll = SourceTasks.updatingAll
    var showAddRepo by remember { mutableStateOf(false) }
    var showRepos by remember { mutableStateOf(false) }
    val reloading = SourceTasks.reloading
    var pendingUninstall by remember { mutableStateOf<List<String>>(emptyList()) }
    var selecting by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var installSelecting by remember { mutableStateOf(false) }
    var installSelected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var showSort by remember { mutableStateOf(false) }
    // Rows installed individually stay where they were until the user changes
    // the filter, search, sort or tab.
    var keptStates by remember { mutableStateOf<Map<String, KeptExtensionState>>(emptyMap()) }

    var providerSort by remember { mutableIntStateOf(SourcesPrefs.providerSort(context)) }
    var providerFilter by remember { mutableIntStateOf(SourcesPrefs.providerFilter(context)) }
    var extensionSort by remember { mutableIntStateOf(SourcesPrefs.extensionSort(context)) }
    var extensionFilter by remember { mutableIntStateOf(SourcesPrefs.extensionFilter(context)) }
    val filters = remember { SourceFilterState(context) }
    val typeGroups = remember(s) { sourceTypeGroups(s) }

    fun clearSelection() {
        selecting = false
        selected = emptySet()
    }

    fun clearInstallSelection() {
        installSelecting = false
        installSelected = emptySet()
    }

    LaunchedEffect(tab, catalogRevision, nsfwAllowed) {
        if (tab == TAB_EXTENSIONS) {
            val cached = ProviderCatalogCache.peek()
                ?.filter { nsfwAllowed || !isNsfwTypeList(it.tvTypes) }
            if (cached != null) {
                // Show the last catalog immediately instead of the loading rows;
                // the fetch below only refreshes it when the cache expired.
                catalog = cached
                loading = false
            } else {
                // Keep the rows while refetching; placeholders only for a first load.
                catalog = catalog.filter { nsfwAllowed || !isNsfwTypeList(it.tvTypes) }
                loading = catalog.isEmpty()
            }
            catalogFailed = false
            val result = runCatching { loadProviderCatalog(context) }
            catalog = result.getOrDefault(catalog)
            catalogFailed = result.isFailure
            loading = false
        }
    }

    // Each tab is its own list; start it at the top instead of keeping the
    // previous tab's scroll offset.
    // Saved, so coming back to Sources keeps the scroll position.
    var shownTab by rememberSaveable { mutableIntStateOf(tab) }
    LaunchedEffect(tab) {
        if (tab == shownTab) return@LaunchedEffect
        shownTab = tab
        keptStates = emptyMap()
        listState.requestScrollToItem(0)
    }
    val listRequest = listOf(
        providerFilter, extensionFilter, providerSort, extensionSort,
        filters.providerLanguages, filters.providerTypes,
        filters.extensionLanguages, filters.extensionTypes, filters.extensionRepos
    ).joinToString("|")
    var shownRequest by rememberSaveable { mutableStateOf(listRequest) }
    var shownQuery by rememberSaveable { mutableStateOf(query) }
    LaunchedEffect(listRequest, query) {
        // Typing scrolls to the search box, not past it to the page header, so
        // the keyboard does not hide every result.
        val target = when {
            listRequest != shownRequest -> 0
            query != shownQuery -> 1
            else -> return@LaunchedEffect
        }
        shownRequest = listRequest
        shownQuery = query
        keptStates = emptyMap()
        listState.requestScrollToItem(target)
    }
    // Back ends a selection, then clears the search, before leaving the tab.
    BackHandler(enabled = selecting || installSelecting || query.isNotBlank()) {
        when {
            selecting -> clearSelection()
            installSelecting -> clearInstallSelection()
            else -> query = ""
        }
    }

    val engineState by Engine.state.collectAsState()
    val disabledSet = remember(providerVersion) { ProviderPrefs.disabled(context) }
    // Extensions register while a sync runs, so the engine state is a key.
    val apis = remember(providerVersion, version, nsfwAllowed, engineState) {
        APIHolder.apis.toList()
            .filter { nsfwAllowed || !it.isNsfwProvider() }
            .distinctBy { it.name }
            .sortedBy { it.name.lowercase() }
    }
    val enabledSet = remember(apis, disabledSet) {
        apis.map { it.name }.filter { it !in disabledSet }.toSet()
    }
    val pluginNames = remember(version, engineState) {
        PluginManager.getPluginsOnline()
            .map { it.filePath to it.internalName }
            .toMap()
    }
    val installedPlugins = remember(version, engineState) {
        PluginManager.getPluginsOnline()
            .map { InstalledPlugin(it.filePath, it.internalName, it.version) }
            .distinctBy { it.path }
            .sortedBy { it.internalName.lowercase() }
    }
    val providerCounts = remember(apis) {
        apis.groupingBy { it.sourcePlugin.orEmpty() }.eachCount()
    }
    val builtInLabel = s.extra2.builtInProvider
    val providerLanguageOptions = remember(
        apis, localizedTo, s.extra4.sourceUnknownLanguage
    ) {
        languageFilterOptions(
            apis.map { sourceLanguageKey(it.lang) }.toSet(),
            localizedTo,
            s.extra4.sourceUnknownLanguage
        )
    }
    val providerTypeOptions = remember(apis, typeGroups) {
        typeGroups.filter { group ->
            apis.any { api ->
                group.id in sourceTypeIdsFor(
                    api.supportedTypes.map { it.name },
                    typeGroups
                )
            }
        }
    }
    // Pre-fold the searchable fields once per list so typing in the search
    // field does not re-normalize every name on each keystroke.
    val providerSearchIndex = remember(apis, pluginNames) {
        apis.associate { api ->
            api.name to listOf(
                foldForSearch(api.name),
                foldForSearch(api.mainUrl),
                foldForSearch(api.sourcePlugin?.let { pluginNames[it] }.orEmpty())
            )
        }
    }

    // Order and filtering use the state from the last list request, so a toggle
    // does not move or remove the row under the finger.
    var bulkChanges by remember { mutableIntStateOf(0) }
    val orderedEnabled =
        remember(apis, providerSort, providerFilter, query, bulkChanges) { enabledSet }
    val providerItems = remember(
        apis, orderedEnabled, pluginNames, providerSort, providerFilter, query, builtInLabel,
        filters.providerLanguages, filters.providerTypes, typeGroups, providerSearchIndex
    ) {
        val q = foldForSearch(query)
        val filtered = apis.filter { api ->
            val matchesFilter = when (providerFilter) {
                PROVIDER_FILTER_ENABLED -> api.name in orderedEnabled
                PROVIDER_FILTER_DISABLED -> api.name !in orderedEnabled
                else -> true
            }
            val matchesLanguage = filters.providerLanguages.isEmpty() ||
                sourceLanguageKey(api.lang) in filters.providerLanguages
            val matchesType = matchesSourceTypeFilter(
                api.supportedTypes.map { it.name },
                filters.providerTypes,
                typeGroups
            )
            val matchesQuery = q.isBlank() ||
                providerSearchIndex[api.name].orEmpty().any { it.matchesFolded(q) }
            matchesFilter && matchesLanguage && matchesType && matchesQuery
        }
        val sorted = when (providerSort) {
            PROVIDER_SORT_NAME_DESC -> filtered.sortedByDescending { it.name.lowercase() }
            PROVIDER_SORT_ENABLED_FIRST -> filtered.sortedWith(
                compareByDescending<MainAPI> { it.name in orderedEnabled }
                    .thenBy { it.name.lowercase() }
            )
            PROVIDER_SORT_DISABLED_FIRST -> filtered.sortedWith(
                compareBy<MainAPI> { it.name in orderedEnabled }
                    .thenBy { it.name.lowercase() }
            )
            PROVIDER_SORT_EXTENSION -> filtered.sortedWith(
                compareBy<MainAPI> {
                    (it.sourcePlugin?.let { path -> pluginNames[path] } ?: builtInLabel)
                        .lowercase()
                }.thenBy { it.name.lowercase() }
            )
            else -> filtered.sortedBy { it.name.lowercase() }
        }
        if (providerSort != PROVIDER_SORT_EXTENSION) {
            sorted.map<MainAPI, ProviderItem> { ProviderItem.Row(it) }
        } else {
            buildList<ProviderItem> {
                var index = 0
                while (index < sorted.size) {
                    val label = sorted[index].sourcePlugin?.let { pluginNames[it] }
                        ?: builtInLabel
                    var end = index
                    while (end < sorted.size &&
                        (sorted[end].sourcePlugin?.let { pluginNames[it] } ?: builtInLabel) == label
                    ) {
                        end++
                    }
                    add(ProviderItem.Header(label, end - index))
                    for (i in index until end) add(ProviderItem.Row(sorted[i]))
                    index = end
                }
            }
        }
    }

    val visibleProviderNames = remember(providerItems) {
        providerItems.filterIsInstance<ProviderItem.Row>().map { it.api.name }.toSet()
    }

    val catalogByInternal = remember(catalog) {
        catalog.associateBy { it.internalName }
    }
    val extensionLanguageOptions = remember(
        catalog, localizedTo, s.extra4.sourceUnknownLanguage
    ) {
        languageFilterOptions(
            catalog.map { sourceLanguageKey(it.language) }.toSet(),
            localizedTo,
            s.extra4.sourceUnknownLanguage
        )
    }
    val extensionTypeOptions = remember(catalog, typeGroups) {
        typeGroups.filter { group ->
            catalog.any { provider ->
                group.id in sourceTypeIdsFor(provider.tvTypes, typeGroups)
            }
        }
    }
    val extensionRepoOptions = remember(catalog) {
        catalog.map { it.repoName.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
            .sortedBy { it.lowercase() }
            .map { it.lowercase() to it }
    }

    val installedSearchIndex = remember(installedPlugins, catalogByInternal) {
        installedPlugins.associate { plugin ->
            val meta = catalogByInternal[plugin.internalName]
            plugin.path to listOf(
                foldForSearch(plugin.internalName),
                foldForSearch(meta?.name.orEmpty()),
                foldForSearch(meta?.repoName.orEmpty()),
                foldForSearch(meta?.language.orEmpty())
            )
        }
    }
    val installedSorted = remember(
        installedPlugins, catalogByInternal, query, extensionSort,
        filters.extensionLanguages, filters.extensionTypes, filters.extensionRepos,
        typeGroups, installedSearchIndex
    ) {
        val q = foldForSearch(query)
        val filtered = installedPlugins.filter { plugin ->
            val meta = catalogByInternal[plugin.internalName]
            val matchesQuery = q.isBlank() ||
                installedSearchIndex[plugin.path].orEmpty().any { it.matchesFolded(q) }
            val matchesLanguage = filters.extensionLanguages.isEmpty() ||
                sourceLanguageKey(meta?.language) in filters.extensionLanguages
            val matchesType = matchesSourceTypeFilter(
                meta?.tvTypes.orEmpty(),
                filters.extensionTypes,
                typeGroups
            )
            val matchesRepo = filters.extensionRepos.isEmpty() ||
                meta?.repoName.orEmpty().trim().lowercase() in filters.extensionRepos
            matchesQuery && matchesLanguage && matchesType && matchesRepo
        }
        when (extensionSort) {
            EXTENSION_SORT_NAME_DESC -> filtered.sortedByDescending { it.internalName.lowercase() }
            else -> filtered.sortedBy { it.internalName.lowercase() }
        }
    }

    // A search or filter change can hide rows that were selected. Drop hidden
    // entries so the selection count and bulk actions only cover what is on
    // screen, matching the Library's selection behaviour.
    LaunchedEffect(selecting, tab, visibleProviderNames, installedSorted) {
        if (!selecting) return@LaunchedEffect
        val allowed = if (tab == TAB_PROVIDERS) {
            visibleProviderNames
        } else {
            installedSorted.map { it.path }.toSet()
        }
        if (!selected.all { it in allowed }) {
            selected = selected.filterTo(mutableSetOf()) { it in allowed }
        }
    }

    val catalogSearchIndex = remember(catalog) {
        catalog.associate { provider ->
            provider.internalName to listOf(
                foldForSearch(provider.name),
                foldForSearch(provider.internalName),
                foldForSearch(provider.language.orEmpty()),
                foldForSearch(provider.repoName)
            )
        }
    }
    val availableItems = remember(
        catalog, extensionFilter, query, extensionSort, keptStates,
        filters.extensionLanguages, filters.extensionTypes, filters.extensionRepos,
        typeGroups, catalogSearchIndex
    ) {
        val q = foldForSearch(query)
        fun wasInstalled(provider: AvailableProvider) =
            keptStates[provider.internalName]?.installed ?: provider.installed
        fun wasUpdateAvailable(provider: AvailableProvider) =
            keptStates[provider.internalName]?.updateAvailable ?: provider.updateAvailable
        val filtered = catalog.filter { provider ->
            val matchesFilter = when (extensionFilter) {
                EXTENSION_FILTER_NOT_INSTALLED -> !wasInstalled(provider)
                EXTENSION_FILTER_UPDATES -> wasUpdateAvailable(provider)
                else -> true
            }
            val matchesLanguage = filters.extensionLanguages.isEmpty() ||
                sourceLanguageKey(provider.language) in filters.extensionLanguages
            val matchesType = matchesSourceTypeFilter(
                provider.tvTypes,
                filters.extensionTypes,
                typeGroups
            )
            val matchesRepo = filters.extensionRepos.isEmpty() ||
                provider.repoName.trim().lowercase() in filters.extensionRepos
            val matchesQuery = q.isBlank() ||
                catalogSearchIndex[provider.internalName].orEmpty().any { it.matchesFolded(q) }
            matchesFilter && matchesLanguage && matchesType && matchesRepo && matchesQuery
        }
        when (extensionSort) {
            EXTENSION_SORT_NAME_DESC -> filtered.sortedByDescending { it.name.lowercase() }
            EXTENSION_SORT_UPDATES_FIRST -> filtered.sortedWith(
                compareByDescending<AvailableProvider> { wasUpdateAvailable(it) }
                    .thenByDescending { wasInstalled(it) }
                    .thenBy { it.name.lowercase() }
            )
            EXTENSION_SORT_INSTALLED_FIRST -> filtered.sortedWith(
                compareByDescending<AvailableProvider> { wasInstalled(it) }
                    .thenBy { it.name.lowercase() }
            )
            EXTENSION_SORT_REPO -> filtered.sortedWith(
                compareBy<AvailableProvider> { it.repoName.lowercase() }
                    .thenBy { it.name.lowercase() }
            )
            else -> filtered.sortedBy { it.name.lowercase() }
        }
    }
    val updateCount = remember(catalog) { catalog.count { it.updateAvailable } }
    val installCandidates = remember(availableItems) {
        availableItems.filter { !it.installed || it.updateAvailable }
            .map { it.internalName }
            .toSet()
    }

    LaunchedEffect(installSelecting, installCandidates) {
        if (!installSelecting) return@LaunchedEffect
        if (!installSelected.all { it in installCandidates }) {
            installSelected = installSelected.filterTo(mutableSetOf()) { it in installCandidates }
        }
    }

    val taskRevision = SourceTasks.revision
    var seenTaskRevision by remember { mutableIntStateOf(taskRevision) }
    LaunchedEffect(taskRevision) {
        if (taskRevision == seenTaskRevision) return@LaunchedEffect
        seenTaskRevision = taskRevision
        version++
        // Only the installed marks changed. Refetching here replaced the list with
        // placeholders after every install whenever one repository was down.
        val before = catalog
        val after = ProviderCatalogCache.withCurrentInstalls(context, before)
        if (catalog === before) catalog = after
    }
    val reloads = SourceTasks.reloads
    var seenReloads by remember { mutableIntStateOf(reloads) }
    LaunchedEffect(reloads) {
        if (reloads == seenReloads) return@LaunchedEffect
        seenReloads = reloads
        catalogRevision++
    }

    fun reload() {
        keptStates = emptyMap()
        SourceTasks.reload(context) { ok ->
            NoticeBus.show(if (ok) s.extra.reloadDone else s.extra3.errorNetwork)
        }
    }

    fun setEnabledBulk(names: Collection<String>, enabled: Boolean) {
        if (names.isEmpty()) return
        ProviderPrefs.setEnabledAll(names, enabled, context)
        HomeFeedCache.clear(context)
        bulkChanges++
        clearSelection()
    }

    fun uninstall(paths: List<String>) {
        if (paths.isEmpty()) return
        val removedNames = paths.mapNotNull { path ->
            pluginNames[path] ?: PluginManager.installedInternalName(context, path)
        }
        paths.forEach { path ->
            val name = pluginNames[path]
                ?: PluginManager.installedInternalName(context, path)
                ?: path.substringAfterLast('/').removeSuffix(".cs3")
            PluginRemovalPrefs.setRemoved(context, name, true)
            PluginManager.uninstallByPath(context, path)
        }
        HomeFeedCache.clear(context)
        ProviderPrefs.bumpVersion()
        // Update only the affected rows. A full catalog reload here made the tab
        // jump after every uninstall.
        catalog = removedNames.fold(catalog) { rows, name ->
            rows.withInstalledVersion(name, null)
        }
        keptStates = emptyMap()
        version++
        clearSelection()
    }

    fun updateAll() {
        keptStates = emptyMap()
        SourceTasks.updateAll(context, catalog.filter { it.updateAvailable }) { failed ->
            NoticeBus.show(if (failed == 0) s.done else s.extra2.providerInstallFailed)
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(Ink)
            .systemBarsPadding(),
        contentPadding = PaddingValues(
            start = window.contentPadding,
            end = window.contentPadding,
            top = if (window.isCompactLandscape) 8.dp else 12.dp,
            bottom = window.bottomPadding
        )
    ) {
        item(key = "header") {
            if (showBack) {
                BackPill(label = "‹ ${s.back}", onClick = onBack)
                Spacer(Modifier.height(if (window.isCompactLandscape) 10.dp else 16.dp))
            }
            Text(
                text = s.providersTitle,
                style = if (window.isCompactLandscape) {
                    MaterialTheme.typography.headlineSmall
                } else {
                    MaterialTheme.typography.headlineMedium
                },
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = s.extra2.extensionsHint,
                color = CloudMuted,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = if (window.isCompactLandscape) 1 else Int.MAX_VALUE,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(if (window.isCompactLandscape) 10.dp else 14.dp))
            val extensionCount = if (catalog.isNotEmpty()) catalog.size else installedPlugins.size
            SegmentedTabs(
                installedLabel = withCount(s.extra2.tabProviders, apis.size),
                availableLabel = withCount(s.extra2.tabExtensions, extensionCount),
                selected = tab,
                onSelect = {
                    if (it != tab) {
                        tab = it
                        query = ""
                        shownQuery = ""
                        clearSelection()
                        clearInstallSelection()
                    }
                }
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PillButton(s.extra.manageRepos, Modifier.weight(1f)) { showRepos = true }
                PillButton(s.reloadPlugins, Modifier.weight(1f), loading = reloading) { reload() }
            }
            Spacer(Modifier.height(16.dp))
        }

        if (tab == TAB_PROVIDERS) {
            item(key = "provider-controls") {
                if (selecting) {
                    SelectionBar(
                        count = selected.size,
                        allSelected = visibleProviderNames.isNotEmpty() &&
                            selected.containsAll(visibleProviderNames),
                        primaryLabel = s.extra2.enableSelected(selected.size),
                        primaryTone = BulkTone.Primary,
                        secondaryLabel = s.extra2.disableSelected(selected.size),
                        secondaryTone = BulkTone.Secondary,
                        onToggleAll = {
                            selected = if (visibleProviderNames.isNotEmpty() &&
                                selected.containsAll(visibleProviderNames)
                            ) {
                                emptySet()
                            } else {
                                visibleProviderNames
                            }
                        },
                        onPrimary = { setEnabledBulk(selected, true) },
                        onSecondary = { setEnabledBulk(selected, false) },
                        onCancel = { clearSelection() }
                    )
                } else {
                    ProviderSummary(
                        text = s.extra.providersCount(apis.size, enabledSet.size),
                        selectLabel = s.extra2.select,
                        canSelect = apis.isNotEmpty()
                    ) { selecting = true }
                    Spacer(Modifier.height(10.dp))
                    SourceToolbar(
                        query = query,
                        placeholder = s.extra.filterProviders,
                        onQuery = { query = it },
                        sortLabel = s.extra2.sortTitle,
                        onSort = { showSort = true }
                    )
                    Spacer(Modifier.height(10.dp))
                    FilterChips(
                        labels = listOf(
                            s.extra2.filterAll,
                            s.extra2.filterEnabled,
                            s.extra2.filterDisabled
                        ),
                        selected = providerFilter,
                        onSelect = {
                            providerFilter = it
                            SourcesPrefs.setProviderFilter(context, it)
                        }
                    )
                    Spacer(Modifier.height(8.dp))
                    SourceFilterBar(
                        languageLabel = s.extra4.sourceFilterLanguage,
                        languageCount = filters.providerLanguages.size,
                        typeLabel = s.extra4.sourceFilterType,
                        typeCount = filters.providerTypes.size,
                        showLanguage = providerLanguageOptions.isNotEmpty(),
                        showType = providerTypeOptions.isNotEmpty(),
                        clearLabel = s.extra2.clearFilter.takeIf {
                            filters.providerLanguages.isNotEmpty() ||
                                filters.providerTypes.isNotEmpty()
                        },
                        onLanguage = {
                            filters.dialog = SourceFilterDialog.ProviderLanguages
                        },
                        onType = {
                            filters.dialog = SourceFilterDialog.ProviderTypes
                        },
                        onClear = { filters.clearProvider(context) }
                    )
                    Spacer(Modifier.height(14.dp))
                }
            }

            when {
                apis.isEmpty() && engineState.syncing -> item(key = "providers-syncing") {
                    ShimmerProviderRows(count = 7)
                }
                apis.isEmpty() -> item(key = "providers-empty") {
                    EmptyAction(
                        text = s.extra2.noProvidersHint,
                        actionLabel = s.extra2.tabExtensions
                    ) {
                        tab = TAB_EXTENSIONS
                        query = ""
                        shownQuery = ""
                    }
                }
                providerItems.isEmpty() -> item(key = "providers-no-match") {
                    EmptyAction(
                        text = s.extra2.noMatches,
                        actionLabel = s.extra2.clearFilter
                    ) {
                        query = ""
                        providerFilter = PROVIDER_FILTER_ALL
                        SourcesPrefs.setProviderFilter(context, PROVIDER_FILTER_ALL)
                        filters.clearProvider(context)
                    }
                }
                else -> itemsIndexed(
                    providerItems,
                    key = { index, item ->
                        when (item) {
                            is ProviderItem.Header -> "h:$index:${item.label}"
                            is ProviderItem.Row -> "p:${item.api.name}"
                        }
                    }
                ) { _, item ->
                    when (item) {
                        is ProviderItem.Header -> GroupHeader(item.label, item.count)
                        is ProviderItem.Row -> {
                            val api = item.api
                            val baseSubtitle = api.sourcePlugin?.let { pluginNames[it] }
                                ?: api.mainUrl.takeIf {
                                    it.startsWith("http://") || it.startsWith("https://")
                                }
                                ?: s.extra.providerNoSite
                            val language = sourceLanguageLabel(
                                api.lang,
                                localizedTo,
                                s.extra4.sourceUnknownLanguage
                            )
                            val subtitle = listOfNotNull(
                                language.takeIf { it.isNotBlank() },
                                baseSubtitle,
                                s.extra4.nsfwLabel.takeIf { api.isNsfwProvider() }
                            ).joinToString(" · ")
                            ProviderRow(
                                name = api.name,
                                subtitle = subtitle,
                                iconUrl = api.sourcePlugin
                                    ?.let { pluginNames[it] }
                                    ?.let { catalogByInternal[it]?.iconUrl },
                                enabled = api.name in enabledSet,
                                selecting = selecting,
                                selected = api.name in selected,
                                onToggleEnabled = { on ->
                                    ProviderPrefs.setEnabled(api.name, on, context)
                                    HomeFeedCache.clear(context)
                                },
                                onClick = {
                                    if (selecting) {
                                        selected = if (api.name in selected) {
                                            selected - api.name
                                        } else {
                                            selected + api.name
                                        }
                                    } else {
                                        ProviderPrefs.setEnabled(
                                            api.name,
                                            api.name !in enabledSet,
                                            context
                                        )
                                        HomeFeedCache.clear(context)
                                    }
                                }
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                    }
                }
            }
        } else {
            item(key = "extension-controls") {
                if (selecting) {
                    SelectionBar(
                        count = selected.size,
                        allSelected = installedSorted.isNotEmpty() &&
                            selected.containsAll(installedSorted.map { it.path }),
                        primaryLabel = s.extra2.uninstallSelected(selected.size),
                        primaryTone = BulkTone.Destructive,
                        secondaryLabel = null,
                        onToggleAll = {
                            val paths = installedSorted.map { it.path }.toSet()
                            selected = if (paths.isNotEmpty() && selected.containsAll(paths)) {
                                emptySet()
                            } else {
                                paths
                            }
                        },
                        onPrimary = { pendingUninstall = selected.toList() },
                        onSecondary = null,
                        onCancel = { clearSelection() }
                    )
                } else {
                    SourceToolbar(
                        query = query,
                        placeholder = s.extra2.searchExtensions,
                        onQuery = { query = it },
                        sortLabel = s.extra2.sortTitle,
                        onSort = { showSort = true }
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) {
                            FilterChips(
                                labels = listOf(
                                    s.extra2.filterAll,
                                    s.extra2.filterNotInstalled,
                                    s.extra2.filterUpdates
                                ),
                                selected = extensionFilter,
                                onSelect = {
                                    extensionFilter = it
                                    SourcesPrefs.setExtensionFilter(context, it)
                                }
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        if (installedPlugins.isNotEmpty()) {
                            TinyAction(s.extra2.select) {
                                extensionFilter = EXTENSION_FILTER_ALL
                                SourcesPrefs.setExtensionFilter(context, EXTENSION_FILTER_ALL)
                                query = ""
                                selecting = true
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    SourceFilterBar(
                        languageLabel = s.extra4.sourceFilterLanguage,
                        languageCount = filters.extensionLanguages.size,
                        typeLabel = s.extra4.sourceFilterType,
                        typeCount = filters.extensionTypes.size,
                        repoLabel = s.extra4.sourceFilterRepo,
                        repoCount = filters.extensionRepos.size,
                        showLanguage = extensionLanguageOptions.isNotEmpty(),
                        showType = extensionTypeOptions.isNotEmpty(),
                        showRepo = extensionRepoOptions.size > 1 ||
                            filters.extensionRepos.isNotEmpty(),
                        clearLabel = s.extra2.clearFilter.takeIf {
                            filters.extensionLanguages.isNotEmpty() ||
                                filters.extensionTypes.isNotEmpty() ||
                                filters.extensionRepos.isNotEmpty()
                        },
                        onLanguage = {
                            filters.dialog = SourceFilterDialog.ExtensionLanguages
                        },
                        onType = {
                            filters.dialog = SourceFilterDialog.ExtensionTypes
                        },
                        onRepo = {
                            filters.dialog = SourceFilterDialog.ExtensionRepos
                        },
                        onClear = { filters.clearExtensions(context) }
                    )
                    Spacer(Modifier.height(16.dp))
                }
            }

            if (!selecting && extensionFilter == EXTENSION_FILTER_UPDATES && updateCount > 0) {
                item(key = "update-all") {
                    SectionHeader(
                        title = "",
                        actionLabel = s.extra2.updateAll(updateCount),
                        actionBusy = updatingAll,
                        onAction = { updateAll() }
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }

            if (!selecting && extensionFilter == EXTENSION_FILTER_ALL) {
                item(key = "installed-header") {
                    SectionHeader(
                        title = withCount(s.extra2.installedExtensions, installedSorted.size),
                        actionLabel = if (updateCount > 0) {
                            s.extra2.updateAll(updateCount)
                        } else {
                            null
                        },
                        actionBusy = updatingAll,
                        onAction = { updateAll() }
                    )
                    Spacer(Modifier.height(8.dp))
                }
                if (installedSorted.isEmpty()) {
                    item(key = "installed-empty") {
                        if (installedPlugins.isEmpty()) {
                            EmptyAction(text = s.extra2.noInstalledExtensions)
                        } else {
                            EmptyAction(
                                text = s.extra2.noMatches,
                                actionLabel = s.extra2.clearFilter
                            ) {
                                query = ""
                                filters.clearExtensions(context)
                            }
                        }
                    }
                } else {
                    items(installedSorted, key = { "i:${it.path}" }) { plugin ->
                        val count = providerCounts[plugin.path] ?: 0
                        val meta = catalogByInternal[plugin.internalName]
                        val subtitle = buildList {
                            if (plugin.version > 0) add(s.extra2.extensionVersion(plugin.version))
                            meta?.let {
                                add(
                                    sourceLanguageLabel(
                                        it.language,
                                        localizedTo,
                                        s.extra4.sourceUnknownLanguage
                                    )
                                )
                            }
                            add(
                                if (count > 0) s.extra2.extensionProviderCount(count)
                                else s.extra2.extensionNoProviders
                            )
                        }.joinToString(" · ")
                        InstalledRow(
                            name = plugin.internalName,
                            subtitle = subtitle,
                            iconUrl = meta?.iconUrl,
                            selecting = false,
                            selected = false,
                            uninstallLabel = s.uninstall,
                            onUninstall = { pendingUninstall = listOf(plugin.path) },
                            onClick = {
                                tab = TAB_PROVIDERS
                                query = plugin.internalName
                            }
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }

            if (selecting) {
                item(key = "installed-select-header") {
                    SectionHeader(
                        title = withCount(s.extra2.installedExtensions, installedSorted.size),
                        actionLabel = null,
                        actionBusy = false,
                        onAction = {}
                    )
                    Spacer(Modifier.height(8.dp))
                }
                if (installedSorted.isEmpty()) {
                    item(key = "installed-select-empty") {
                        EmptyAction(text = s.extra2.noInstalledExtensions)
                    }
                } else {
                    items(installedSorted, key = { "s:${it.path}" }) { plugin ->
                        val count = providerCounts[plugin.path] ?: 0
                        val meta = catalogByInternal[plugin.internalName]
                        val subtitle = buildList {
                            if (plugin.version > 0) add(s.extra2.extensionVersion(plugin.version))
                            meta?.let {
                                add(
                                    sourceLanguageLabel(
                                        it.language,
                                        localizedTo,
                                        s.extra4.sourceUnknownLanguage
                                    )
                                )
                            }
                            add(
                                if (count > 0) s.extra2.extensionProviderCount(count)
                                else s.extra2.extensionNoProviders
                            )
                        }.joinToString(" · ")
                        InstalledRow(
                            name = plugin.internalName,
                            subtitle = subtitle,
                            iconUrl = meta?.iconUrl,
                            selecting = true,
                            selected = plugin.path in selected,
                            uninstallLabel = s.uninstall,
                            onUninstall = {},
                            onClick = {
                                selected = if (plugin.path in selected) {
                                    selected - plugin.path
                                } else {
                                    selected + plugin.path
                                }
                            }
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }

            if (!selecting) {
                item(key = "available-header") {
                    Spacer(Modifier.height(18.dp))
                    if (installSelecting) {
                        SelectionBar(
                            count = installSelected.size,
                            allSelected = installCandidates.isNotEmpty() &&
                                installSelected.containsAll(installCandidates),
                            primaryLabel = s.extra2.installSelected(installSelected.size),
                            primaryTone = BulkTone.Primary,
                            secondaryLabel = null,
                            onToggleAll = {
                                installSelected = if (installCandidates.isNotEmpty() &&
                                    installSelected.containsAll(installCandidates)
                                ) {
                                    emptySet()
                                } else {
                                    installCandidates
                                }
                            },
                            onPrimary = {
                                if (SourceTasks.batchInstalling.isEmpty()) {
                                    val pending = availableItems.filter {
                                        it.internalName in installSelected
                                    }
                                    clearInstallSelection()
                                    SourceTasks.installMany(context, pending) { failed ->
                                        NoticeBus.show(
                                            if (failed == 0) s.done
                                            else s.extra2.providerInstallFailed
                                        )
                                    }
                                }
                            },
                            onSecondary = null,
                            onCancel = { clearInstallSelection() }
                        )
                    } else {
                        SectionHeader(
                            title = withCount(s.extra2.availableExtensions, availableItems.size),
                            actionLabel = s.extra2.select.takeIf {
                                installCandidates.isNotEmpty() && !updatingAll &&
                                    SourceTasks.batchInstalling.isEmpty()
                            },
                            actionBusy = false,
                            onAction = {
                                installSelecting = true
                                installSelected = emptySet()
                            }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                }
                when {
                    loading -> item(key = "available-loading") {
                        ShimmerProviderRows(count = 7)
                    }
                    availableItems.isEmpty() -> item(key = "available-empty") {
                        EmptyAction(
                            text = when {
                                catalogFailed -> s.extra2.catalogFailed
                                catalog.isEmpty() -> s.extra2.noExtensionsHint
                                else -> s.extra2.noMatches
                            },
                            actionLabel = when {
                                catalogFailed -> s.retry
                                catalog.isEmpty() -> s.addRepository
                                else -> s.extra2.clearFilter
                            }
                        ) {
                            when {
                                // Reload the catalog rather than tell the user to add
                                // a repository they may already have.
                                catalogFailed -> catalogRevision++
                                catalog.isEmpty() -> showAddRepo = true
                                else -> {
                                    query = ""
                                    extensionFilter = EXTENSION_FILTER_ALL
                                    SourcesPrefs.setExtensionFilter(context, EXTENSION_FILTER_ALL)
                                    filters.clearExtensions(context)
                                }
                            }
                        }
                    }
                    else -> items(availableItems, key = { "a:${it.internalName}" }) { provider ->
                        AvailableRow(
                            name = provider.name,
                            subtitle = listOfNotNull(
                                isNsfwTypeList(provider.tvTypes).takeIf { it }?.let { s.extra4.nsfwLabel },
                                sourceLanguageLabel(
                                    provider.language,
                                    localizedTo,
                                    s.extra4.sourceUnknownLanguage
                                ),
                                ProviderCategories.describe(provider.tvTypes)
                                    .map { s.extra.setupContentName(it) }
                                    .takeIf { it.isNotEmpty() }
                                    ?.joinToString(", "),
                                provider.repoName
                            ).joinToString(" • "),
                            iconUrl = provider.iconUrl,
                            installed = provider.installed,
                            updateAvailable = provider.updateAvailable,
                            installing = installing == provider.internalName ||
                                provider.internalName in SourceTasks.batchInstalling,
                            installLabel = s.install,
                            installedLabel = s.installed,
                            updateLabel = s.extra.providerUpdate,
                            selecting = installSelecting,
                            selected = provider.internalName in installSelected,
                            selectable = provider.internalName in installCandidates,
                            onSelect = {
                                installSelected = if (provider.internalName in installSelected) {
                                    installSelected - provider.internalName
                                } else {
                                    installSelected + provider.internalName
                                }
                            },
                            onInstall = {
                                if (installing == null && !updatingAll &&
                                    SourceTasks.batchInstalling.isEmpty()
                                ) {
                                    // Keep the row where it is once it changes.
                                    keptStates = keptStates + (
                                        provider.internalName to KeptExtensionState(
                                            installed = provider.installed,
                                            updateAvailable = provider.updateAvailable
                                        )
                                        )
                                    SourceTasks.install(context, provider) { ok ->
                                        if (!ok) NoticeBus.show(s.extra2.providerInstallFailed)
                                    }
                                }
                            }
                        )
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
    }

    filters.dialog?.let { dialog ->
        val title: String
        val options: List<Pair<String, String>>
        val selected: Set<String>
        when (dialog) {
            SourceFilterDialog.ProviderLanguages -> {
                title = s.extra4.sourceFilterLanguage
                options = providerLanguageOptions
                selected = filters.providerLanguages
            }
            SourceFilterDialog.ProviderTypes -> {
                title = s.extra4.sourceFilterType
                options = providerTypeOptions.map { it.id to it.label }
                selected = filters.providerTypes
            }
            SourceFilterDialog.ExtensionLanguages -> {
                title = s.extra4.sourceFilterLanguage
                options = extensionLanguageOptions
                selected = filters.extensionLanguages
            }
            SourceFilterDialog.ExtensionTypes -> {
                title = s.extra4.sourceFilterType
                options = extensionTypeOptions.map { it.id to it.label }
                selected = filters.extensionTypes
            }
            SourceFilterDialog.ExtensionRepos -> {
                title = s.extra4.sourceFilterRepo
                options = extensionRepoOptions
                selected = filters.extensionRepos
            }
        }
        MultiSelectFilterDialog(
            title = title,
            options = options,
            selected = selected,
            clearLabel = s.extra2.clearFilter,
            doneLabel = s.done,
            onConfirm = { chosen ->
                when (dialog) {
                    SourceFilterDialog.ProviderLanguages ->
                        filters.setProviderLanguages(context, chosen)
                    SourceFilterDialog.ProviderTypes ->
                        filters.setProviderTypes(context, chosen)
                    SourceFilterDialog.ExtensionLanguages ->
                        filters.setExtensionLanguages(context, chosen)
                    SourceFilterDialog.ExtensionTypes ->
                        filters.setExtensionTypes(context, chosen)
                    SourceFilterDialog.ExtensionRepos ->
                        filters.setExtensionRepos(context, chosen)
                }
                filters.dialog = null
            },
            onDismiss = { filters.dialog = null }
        )
    }

    if (showAddRepo) {
        AddRepositoryDialog(
            onDismiss = { showAddRepo = false },
            onAdded = {
                showAddRepo = false
                version++
                // The cached catalog does not know the new repository yet.
                ProviderCatalogCache.clear()
                catalogRevision++
                HomeFeedCache.clear(context)
                Engine.resync(context)
                NoticeBus.show(s.extra4.repoAdded)
                tab = TAB_EXTENSIONS
            }
        )
    }

    if (showRepos) {
        ManageRepositoriesDialog(
            onDismiss = { showRepos = false },
            onAdd = {
                showRepos = false
                showAddRepo = true
            },
            onChanged = {
                version++
                ProviderCatalogCache.clear()
                catalogRevision++
                HomeFeedCache.clear(context)
                Engine.resync(context)
            },
            onOpenRepo = { repo ->
                showRepos = false
                tab = TAB_EXTENSIONS
                query = ""
                shownQuery = ""
                extensionFilter = EXTENSION_FILTER_ALL
                SourcesPrefs.setExtensionFilter(context, EXTENSION_FILTER_ALL)
                filters.clearExtensions(context)
                filters.setExtensionRepos(
                    context,
                    setOf(repo.name.trim().lowercase())
                )
            }
        )
    }

    if (showSort) {
        val options = if (tab == TAB_PROVIDERS) {
            listOf(
                s.extra2.sortNameAsc,
                s.extra2.sortNameDesc,
                s.extra2.sortEnabledFirst,
                s.extra2.sortDisabledFirst,
                s.extra2.sortByExtension
            )
        } else {
            listOf(
                s.extra2.sortNameAsc,
                s.extra2.sortNameDesc,
                s.extra2.sortUpdatesFirst,
                s.extra2.sortInstalledFirst,
                s.extra2.sortByRepo
            )
        }
        SortDialog(
            title = s.extra2.sortTitle,
            options = options,
            selected = if (tab == TAB_PROVIDERS) providerSort else extensionSort,
            onSelect = {
                if (tab == TAB_PROVIDERS) {
                    providerSort = it
                    SourcesPrefs.setProviderSort(context, it)
                } else {
                    extensionSort = it
                    SourcesPrefs.setExtensionSort(context, it)
                }
                showSort = false
            },
            onDismiss = { showSort = false }
        )
    }

    if (pendingUninstall.isNotEmpty()) {
        val paths = pendingUninstall
        val singleName = if (paths.size == 1) {
            pluginNames[paths.first()]
                ?: paths.first().substringAfterLast('/').removeSuffix(".cs3")
        } else {
            null
        }
        ConfirmDialog(
            title = s.uninstall,
            message = if (singleName != null) {
                s.extra.uninstallConfirm(singleName)
            } else {
                s.extra2.uninstallSelectedConfirm(paths.size)
            },
            confirmLabel = s.uninstall,
            cancelLabel = s.cancel,
            onConfirm = {
                uninstall(paths)
                pendingUninstall = emptyList()
            },
            onCancel = { pendingUninstall = emptyList() }
        )
    }
}

private fun withCount(label: String, count: Int): String =
    if (count > 0) "$label ($count)" else label

@Composable
private fun SegmentedTabs(
    installedLabel: String,
    availableLabel: String,
    selected: Int,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .glassSurface(RoundedCornerShape(50), tint = InkSurface)
            .padding(4.dp)
    ) {
        TabSegment(installedLabel, selected == TAB_PROVIDERS, Modifier.weight(1f)) {
            onSelect(TAB_PROVIDERS)
        }
        TabSegment(availableLabel, selected == TAB_EXTENSIONS, Modifier.weight(1f)) {
            onSelect(TAB_EXTENSIONS)
        }
    }
}

@Composable
private fun TabSegment(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Pressable(
        onClick = onClick,
        modifier = modifier.semantics {
            this.selected = selected
            role = Role.Tab
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(if (selected) BitCyan else Color.Transparent)
                .padding(vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = if (selected) Ink else CloudMuted,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PillButton(
    label: String,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    onClick: () -> Unit
) {
    Pressable(onClick = { if (!loading) onClick() }, modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .glassSurface(RoundedCornerShape(50), tint = InkSurfaceVariant)
                .alpha(if (loading) 0.7f else 1f)
                .padding(horizontal = 10.dp, vertical = 11.dp),
            contentAlignment = Alignment.Center
        ) {
            if (loading) {
                CircularProgressIndicator(
                    color = BitCyan,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Text(
                    label,
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ProviderSummary(
    text: String,
    selectLabel: String,
    canSelect: Boolean,
    onSelect: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text,
            color = CloudMuted,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        if (canSelect) TinyAction(selectLabel, onSelect)
    }
}

@Composable
private fun SourceToolbar(
    query: String,
    placeholder: String,
    onQuery: (String) -> Unit,
    sortLabel: String,
    onSort: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        GlassSearchField(
            value = query,
            placeholder = placeholder,
            onChange = onQuery,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Pressable(onClick = onSort) {
            Box(
                modifier = Modifier
                    .glassSurface(RoundedCornerShape(50), tint = InkSurfaceVariant)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "⇅ $sortLabel",
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun SourceFilterBar(
    languageLabel: String,
    languageCount: Int,
    typeLabel: String,
    typeCount: Int,
    showLanguage: Boolean,
    showType: Boolean,
    clearLabel: String?,
    onLanguage: () -> Unit,
    onType: () -> Unit,
    repoLabel: String = "",
    repoCount: Int = 0,
    showRepo: Boolean = false,
    onRepo: () -> Unit = {},
    onClear: () -> Unit
) {
    if (!showLanguage && !showType && !showRepo && clearLabel == null) return
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (showLanguage) {
            SourceFilterPill(
                label = if (languageCount > 0) "$languageLabel ($languageCount)" else languageLabel,
                active = languageCount > 0,
                onClick = onLanguage
            )
        }
        if (showType) {
            SourceFilterPill(
                label = if (typeCount > 0) "$typeLabel ($typeCount)" else typeLabel,
                active = typeCount > 0,
                onClick = onType
            )
        }
        if (showRepo) {
            SourceFilterPill(
                label = if (repoCount > 0) "$repoLabel ($repoCount)" else repoLabel,
                active = repoCount > 0,
                onClick = onRepo
            )
        }
        if (clearLabel != null) {
            TinyAction(clearLabel, onClear)
        }
    }
}

@Composable
private fun SourceFilterPill(label: String, active: Boolean, onClick: () -> Unit) {
    Pressable(
        onClick = onClick,
        modifier = Modifier.semantics { selected = active }
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(
                    if (active) BitCyan.copy(alpha = 0.18f) else InkSurfaceVariant
                )
                .padding(horizontal = 14.dp, vertical = 7.dp)
        ) {
            Text(
                text = label,
                color = if (active) BitCyan else CloudMuted,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MultiSelectFilterDialog(
    title: String,
    options: List<Pair<String, String>>,
    selected: Set<String>,
    clearLabel: String,
    doneLabel: String,
    onConfirm: (Set<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember(options, selected) { mutableStateOf(selected) }
    GlassDialog(onDismiss = onDismiss, dismissOnOutsideClick = true) {
        GlassDialogTitle(title)
        Spacer(Modifier.height(14.dp))
        Column(
            modifier = Modifier
                .heightIn(max = (LocalBitWindow.current.height * 0.4f).coerceIn(120.dp, 360.dp))
                .verticalScroll(rememberScrollState())
        ) {
            options.forEach { (key, label) ->
                val checked = key in draft
                Pressable(
                    onClick = {
                        draft = if (checked) draft - key else draft + key
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SelectDot(checked)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = label,
                            color = if (checked) BitCyan
                            else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodyLarge,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        GlassDialogActions {
            GlassDialogButton(
                label = clearLabel,
                onClick = { draft = emptySet() },
                modifier = Modifier.weight(1f)
            )
            GlassDialogButton(
                label = doneLabel,
                onClick = { onConfirm(draft) },
                modifier = Modifier.weight(1f),
                primary = true
            )
        }
    }
}

@Composable
private fun FilterChips(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        labels.forEachIndexed { index, label ->
            Pressable(
                onClick = { onSelect(index) },
                modifier = Modifier.semantics { this.selected = index == selected }
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (index == selected) BitCyan else InkSurfaceVariant)
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = label,
                        color = if (index == selected) Ink else CloudMuted,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (index == selected) FontWeight.SemiBold
                        else FontWeight.Normal,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun SelectionBar(
    count: Int,
    allSelected: Boolean,
    primaryLabel: String,
    primaryTone: BulkTone,
    secondaryLabel: String?,
    secondaryTone: BulkTone = BulkTone.Secondary,
    onToggleAll: () -> Unit,
    onPrimary: () -> Unit,
    onSecondary: (() -> Unit)?,
    onCancel: () -> Unit
) {
    val s = LocalStrings.current
    val enabled = count > 0
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .glassSurface(SmoothCornerShape(18.dp), tint = InkSurface)
            .padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = s.extra2.selectedCount(count),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
            TinyAction(if (allSelected) s.extra2.clearSelection else s.extra2.selectAll) {
                onToggleAll()
            }
            Spacer(Modifier.width(14.dp))
            TinyAction(s.cancel, onCancel)
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BulkButton(
                label = primaryLabel,
                tone = primaryTone,
                enabled = enabled,
                modifier = Modifier.weight(1f),
                onClick = onPrimary
            )
            if (secondaryLabel != null && onSecondary != null) {
                BulkButton(
                    label = secondaryLabel,
                    tone = secondaryTone,
                    enabled = enabled,
                    modifier = Modifier.weight(1f),
                    onClick = onSecondary
                )
            }
        }
    }
}

@Composable
private fun BulkButton(
    label: String,
    tone: BulkTone,
    enabled: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val background = when (tone) {
        BulkTone.Primary -> BitCyan
        BulkTone.Secondary, BulkTone.Destructive -> InkSurfaceVariant
    }
    val textColor = when (tone) {
        BulkTone.Primary -> Ink
        BulkTone.Secondary -> MaterialTheme.colorScheme.onSurface
        BulkTone.Destructive -> MaterialTheme.colorScheme.error
    }
    Pressable(onClick = { if (enabled) onClick() }, modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .glassSurface(RoundedCornerShape(50), tint = background)
                .alpha(if (enabled) 1f else 0.45f)
                .padding(horizontal = 12.dp, vertical = 11.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = textColor,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String?,
    actionBusy: Boolean,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = CloudMuted,
            modifier = Modifier.weight(1f)
        )
        if (actionLabel != null) {
            if (actionBusy) {
                CircularProgressIndicator(
                    color = BitCyan,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                TinyAction(actionLabel, onAction)
            }
        }
    }
}

@Composable
private fun TinyAction(label: String, onClick: () -> Unit) {
    Pressable(onClick = onClick) {
        Text(
            text = label,
            color = BitCyan,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ProviderRow(
    name: String,
    subtitle: String,
    iconUrl: String? = null,
    enabled: Boolean,
    selecting: Boolean,
    selected: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onClick: () -> Unit
) {
    Pressable(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (selecting) {
                    Modifier.semantics { this.selected = selected }
                } else {
                    Modifier
                }
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .glassSurface(SmoothCornerShape(16.dp), tint = InkSurface)
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selecting) {
                SelectDot(selected)
                Spacer(Modifier.width(12.dp))
            }
            ExtensionIcon(iconUrl, name)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = CloudMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!selecting) {
                Spacer(Modifier.width(12.dp))
                BitToggle(
                    checked = enabled,
                    onCheckedChange = onToggleEnabled,
                    contentDescription = name
                )
            }
        }
    }
}

@Composable
private fun InstalledRow(
    name: String,
    subtitle: String,
    iconUrl: String? = null,
    selecting: Boolean,
    selected: Boolean,
    uninstallLabel: String,
    onUninstall: () -> Unit,
    onClick: () -> Unit
) {
    val rowModifier = Modifier
        .fillMaxWidth()
        .glassSurface(SmoothCornerShape(16.dp), tint = InkSurface)
        .padding(horizontal = 14.dp, vertical = 11.dp)

    if (selecting) {
        Pressable(
            onClick = onClick,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { this.selected = selected }
        ) {
            Row(rowModifier, verticalAlignment = Alignment.CenterVertically) {
                SelectDot(selected)
                Spacer(Modifier.width(12.dp))
                ExtensionIcon(iconUrl, name)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = CloudMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    } else {
        val info: @Composable (Modifier) -> Unit = { infoModifier ->
            Row(infoModifier, verticalAlignment = Alignment.CenterVertically) {
                ExtensionIcon(iconUrl, name)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = CloudMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        val uninstall: @Composable () -> Unit = {
            Spacer(Modifier.width(10.dp))
            Pressable(onClick = onUninstall) {
                Box(
                    modifier = Modifier
                        .glassSurface(RoundedCornerShape(50), tint = InkSurfaceVariant)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = uninstallLabel,
                        color = CloudMuted,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
        if (LocalIsTv.current) {
            // A remote cannot reach a button inside a focusable row, so the
            // name and Uninstall sit side by side.
            Row(rowModifier, verticalAlignment = Alignment.CenterVertically) {
                Pressable(onClick = onClick, modifier = Modifier.weight(1f)) {
                    info(Modifier.fillMaxWidth())
                }
                uninstall()
            }
        } else {
            Pressable(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
                Row(rowModifier, verticalAlignment = Alignment.CenterVertically) {
                    info(Modifier.weight(1f))
                    uninstall()
                }
            }
        }
    }
}

@Composable
private fun AvailableRow(
    name: String,
    subtitle: String,
    iconUrl: String? = null,
    installed: Boolean,
    updateAvailable: Boolean,
    installing: Boolean,
    installLabel: String,
    installedLabel: String,
    updateLabel: String,
    selecting: Boolean = false,
    selected: Boolean = false,
    selectable: Boolean = true,
    onSelect: () -> Unit = {},
    onInstall: () -> Unit
) {
    val canAct = !installed || updateAvailable
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .glassSurface(SmoothCornerShape(16.dp), tint = InkSurface)
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selecting) {
                SelectDot(selected)
                Spacer(Modifier.width(12.dp))
            }
            ExtensionIcon(iconUrl, name)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = CloudMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!selecting) {
                Spacer(Modifier.width(10.dp))
                when {
                    !installed -> ActionPill(installLabel, installing)
                    updateAvailable -> ActionPill(updateLabel, installing)
                    else -> Text(
                        text = installedLabel,
                        color = BitCyan,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
    // On TV the row stays focusable after installing, so focus does not jump.
    if (selecting) {
        Pressable(
            onClick = { if (selectable) onSelect() },
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (selectable) 1f else 0.5f)
                .semantics { this.selected = selected }
        ) { content() }
    } else if (canAct || LocalIsTv.current) {
        Pressable(
            onClick = { if (canAct && !installing) onInstall() },
            modifier = Modifier.fillMaxWidth()
        ) { content() }
    } else {
        content()
    }
}

/** Extension artwork from its repository, or its initial while loading/none. */
@Composable
private fun ExtensionIcon(iconUrl: String?, name: String) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(SmoothCornerShape(12.dp))
            .background(InkSurfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        if (!iconUrl.isNullOrBlank()) {
            AsyncImage(
                model = iconUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = name.trim().firstOrNull()?.uppercase() ?: "?",
                color = CloudMuted,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ActionPill(label: String, busy: Boolean) {
    Box(
        modifier = Modifier
            .glassSurface(RoundedCornerShape(50), tint = BitCyan.copy(alpha = 0.92f))
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        if (busy) {
            CircularProgressIndicator(
                color = Ink,
                strokeWidth = 2.dp,
                modifier = Modifier.size(16.dp)
            )
        } else {
            Text(
                text = label,
                color = Ink,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun GroupHeader(label: String, count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 4.dp, end = 4.dp, top = 14.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label.uppercase(),
            color = CloudMuted,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.6.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "$count",
            color = CloudMuted,
            style = MaterialTheme.typography.labelMedium
        )
    }
}

@Composable
private fun SelectDot(selected: Boolean) {
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(CircleShape)
            .background(if (selected) BitCyan else Color.Transparent)
            .border(1.5.dp, if (selected) BitCyan else CloudMuted, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Text(
                text = "✓",
                color = Ink,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun EmptyAction(
    text: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    EmptyState(
        message = text,
        // A bounded height so it reads as a centred message inside the list item.
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 200.dp),
        action = actionLabel,
        onAction = onAction
    )
}

@Composable
private fun SortDialog(
    title: String,
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalStrings.current
    GlassDialog(onDismiss = onDismiss, dismissOnOutsideClick = true) {
        GlassDialogTitle(title)
        Spacer(Modifier.height(14.dp))
        Column(
            modifier = Modifier
                .heightIn(max = (LocalBitWindow.current.height * 0.4f).coerceIn(120.dp, 360.dp))
                .verticalScroll(rememberScrollState())
        ) {
            options.forEachIndexed { index, label ->
                Pressable(onClick = { onSelect(index) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = label,
                            modifier = Modifier.weight(1f),
                            color = if (index == selected) BitCyan
                            else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        if (index == selected) {
                            Text(
                                text = "✓",
                                color = BitCyan,
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(18.dp))
        GlassDialogActions {
            GlassDialogButton(
                label = s.close,
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
                primary = true
            )
        }
    }
}

@Composable
private fun ManageRepositoriesDialog(
    onDismiss: () -> Unit,
    onAdd: () -> Unit,
    onChanged: () -> Unit,
    onOpenRepo: (RepositoryData) -> Unit = {}
) {
    val s = LocalStrings.current
    var repos by remember { mutableStateOf(RepositoryManager.userRepositories()) }
    var pendingRemove by remember { mutableStateOf<RepositoryData?>(null) }

    val removing = pendingRemove
    if (removing != null) {
        ConfirmDialog(
            title = removing.name.ifBlank { removing.url },
            message = s.extra.removeRepoConfirm,
            confirmLabel = s.libraryRemove,
            cancelLabel = s.cancel,
            onConfirm = {
                RepositoryManager.removeRepository(removing.url)
                repos = RepositoryManager.userRepositories()
                pendingRemove = null
                onChanged()
            },
            onCancel = { pendingRemove = null }
        )
    } else {
        GlassDialog(onDismiss = onDismiss, dismissOnOutsideClick = true) {
            GlassDialogTitle(s.extra.manageRepos)
            Spacer(Modifier.height(14.dp))
            if (repos.isEmpty()) {
                Text(
                    s.extra.reposEmpty,
                    color = CloudMuted,
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                Text(
                    text = s.extra4.openRepoExtensionsHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = CloudMuted,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                Column(
                    modifier = Modifier
                        .heightIn(max = (LocalBitWindow.current.height * 0.4f).coerceIn(120.dp, 320.dp))
                        .verticalScroll(rememberScrollState())
                ) {
                    repos.forEach { repo ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Pressable(
                                onClick = { onOpenRepo(repo) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(Modifier.fillMaxWidth()) {
                                    Text(
                                        text = repo.name.ifBlank { repo.url },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = repo.url,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CloudMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Pressable(
                                onClick = { pendingRemove = repo },
                                modifier = Modifier.semantics { contentDescription = s.extra.remove }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(InkSurfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "✕",
                                        color = CloudMuted,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            GlassDialogActions {
                GlassDialogButton(
                    label = s.addRepository,
                    onClick = onAdd,
                    modifier = Modifier.weight(1f)
                )
                GlassDialogButton(
                    label = s.close,
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    primary = true
                )
            }
        }
    }
}

@Composable
private fun AddRepositoryDialog(onDismiss: () -> Unit, onAdded: () -> Unit) {
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    var name by rememberSaveable { mutableStateOf("") }
    var url by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var addJob by remember { mutableStateOf<Job?>(null) }

    // Resolving a repo URL can hang on a slow network. Closing the dialog cancels
    // the lookup instead of trapping the user behind a disabled Close button.
    val cancelAndDismiss = {
        addJob?.cancel()
        addJob = null
        onDismiss()
    }

    GlassDialog(
        onDismiss = cancelAndDismiss,
        dismissOnOutsideClick = true
    ) {
        GlassDialogTitle(s.addRepository)
        Spacer(Modifier.height(16.dp))
        val submit: () -> Unit = {
            if (url.isNotBlank() && !busy) {
                busy = true
                error = null
                addJob = scope.launch {
                    val resolved = com.bitstream.app.engine.catchingCancellation {
                        RepositoryManager.resolveRepository(url)
                    }.getOrNull()
                    busy = false
                    addJob = null
                    if (resolved == null) {
                        error = s.invalidRepo
                    } else {
                        val (normalized, repo) = resolved
                        RepositoryManager.addRepositoryByUser(
                            RepositoryData(
                                iconUrl = repo.iconUrl,
                                name = name.ifBlank { repo.name.ifBlank { normalized } },
                                url = normalized,
                                description = repo.description
                            )
                        )
                        onAdded()
                    }
                }
            }
        }
        GlassDialogField(value = url, placeholder = s.repoUrl, url = true, onSubmit = submit) {
            url = it
            error = null
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = s.extra4.repoShortcodeHint,
            color = CloudMuted,
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(Modifier.height(10.dp))
        GlassDialogField(value = name, placeholder = s.repoName, onSubmit = submit) { name = it }
        if (error != null) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = error!!,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }
        Spacer(Modifier.height(20.dp))
        GlassDialogActions {
            GlassDialogButton(
                label = s.close,
                onClick = cancelAndDismiss,
                modifier = Modifier.weight(1f),
                enabled = true
            )
            GlassDialogButton(
                label = s.add,
                onClick = submit,
                modifier = Modifier.weight(1f),
                primary = true,
                enabled = url.isNotBlank(),
                busy = busy
            )
        }
    }
}