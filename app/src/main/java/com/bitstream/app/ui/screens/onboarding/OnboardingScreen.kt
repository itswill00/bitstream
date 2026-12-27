package com.bitstream.app.ui.screens.onboarding

import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.selection.toggleable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bitstream.app.data.AppLanguage
import com.bitstream.app.data.InterfacePrefs
import com.bitstream.app.engine.AvailableProvider
import com.bitstream.app.engine.HomeFeedCache
import com.bitstream.app.engine.Performance
import com.bitstream.app.engine.ProviderCategories
import com.bitstream.app.engine.ProviderPrefs
import com.bitstream.app.engine.installProvider
import com.bitstream.app.engine.isNsfwTypeList
import com.bitstream.app.engine.loadProviderCatalog
import com.bitstream.app.engine.sourceLanguageLabel
import com.bitstream.app.ui.components.BitstreamMark
import com.bitstream.app.ui.components.BitToggle
import com.bitstream.app.ui.components.EmptyState
import com.bitstream.app.ui.components.GhostButton
import com.bitstream.app.ui.components.GlassButton
import com.bitstream.app.ui.components.GlassSearchField
import com.bitstream.app.ui.components.Haptic
import com.bitstream.app.ui.components.Pressable
import com.bitstream.app.ui.components.rememberHaptics
import com.bitstream.app.ui.components.findActivity
import com.bitstream.app.ui.components.foldForSearch
import com.bitstream.app.ui.components.matchesFolded
import com.bitstream.app.ui.glass.glassSurface
import com.bitstream.app.ui.i18n.LocalStrings
import com.bitstream.app.ui.theme.BitBlue
import com.bitstream.app.ui.theme.LocalBitWindow
import com.bitstream.app.ui.theme.Motion
import com.bitstream.app.ui.theme.BitCyan
import com.bitstream.app.ui.theme.BitViolet
import com.bitstream.app.ui.theme.CloudFaint
import com.bitstream.app.ui.theme.CloudMuted
import com.bitstream.app.ui.theme.CloudWhite
import com.bitstream.app.ui.theme.Ink
import com.bitstream.app.ui.theme.InkOutline
import com.bitstream.app.ui.theme.InkSurface
import com.bitstream.app.ui.theme.InkSurfaceVariant
import com.bitstream.app.ui.theme.SmoothCornerShape
import com.bitstream.app.ui.tv.LocalIsTv
import com.bitstream.app.ui.tv.tvInitialFocus
import com.lagradost.cloudstream3.APIHolder
import com.lagradost.cloudstream3.plugins.PluginManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * First-run setup.
 *
 * This is a setup wizard, not a marketing carousel: every step makes a decision
 * the app actually needs before the first screen is useful (language, which
 * sources are on, how dense the grids are). CloudStream does the same, and it is
 * why its first run feels like part of the product rather than an ad in front of
 * it. Each step writes straight to the real preference stores, so leaving early
 * keeps whatever was already chosen.
 */

private const val STEP_LANGUAGE = 0
private const val STEP_SOURCES = 1
private const val STEP_LOOK = 2
private const val STEP_COUNT = 3

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    onFinish: () -> Unit,
    /** Shown again from About: Back on the first step leaves instead of closing the app. */
    replay: Boolean = false
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val window = LocalBitWindow.current

    var step by rememberSaveable { mutableIntStateOf(STEP_LANGUAGE) }
    // System back steps through the wizard instead of finishing the activity.
    BackHandler(enabled = step > 0 || replay) { if (step > 0) step-- else onFinish() }

    // The sources step shows the full catalog grouped by category, so the user can
    // pick by what a provider actually carries instead of seeing only what is
    // already installed (which at first launch is just the two bundled plugins).
    var catalog by remember { mutableStateOf<List<AvailableProvider>>(emptyList()) }
    var catalogLoading by remember { mutableStateOf(true) }
    var catalogReload by remember { mutableIntStateOf(0) }
    // Installs keep running if the user moves between wizard steps, and only one
    // provider can be installed at a time so state cannot be overwritten.
    val installScope = rememberCoroutineScope()
    var installingProvider by remember { mutableStateOf<String?>(null) }
    var installRevision by remember { mutableIntStateOf(0) }
    LaunchedEffect(catalogReload) {
        catalogLoading = true
        catalog = runCatching { loadProviderCatalog(context) }.getOrDefault(emptyList())
        catalogLoading = false
    }

    val lowEnd = remember { Performance.isLowEndDevice(context) }
    val drift = if (lowEnd) {
        // Keep the setup artwork still on weak devices instead of running an
        // infinite full-screen gradient animation.
        remember { mutableStateOf(0.5f) }
    } else {
        val driftTransition = rememberInfiniteTransition(label = "setupGlow")
        driftTransition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(11000, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "drift"
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            // Read the animated value in the draw phase only. Reading it in
            // composition rebuilt the whole wizard (and its step tree) every frame.
            .drawBehind {
                drawRect(
                    Brush.verticalGradient(
                        listOf(Color(0xFF0B0D12), Color(0xFF14161C), Color(0xFF0B0D12))
                    )
                )
                val d = drift.value
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(BitBlue.copy(alpha = 0.20f), Color.Transparent),
                        center = Offset(size.width * 0.72f + d * 60f, 200f),
                        radius = 720f
                    )
                )
                drawRect(
                    Brush.radialGradient(
                        colors = listOf(BitViolet.copy(alpha = 0.12f), Color.Transparent),
                        center = Offset(100f - d * 40f, size.height * 0.78f),
                        radius = 620f
                    )
                )
            }
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .fillMaxHeight()
                .systemBarsPadding()
                .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
                .imePadding()
                .padding(horizontal = window.pagePadding.coerceAtLeast(24.dp))
        ) {
            SetupHeader(
                step = step,
                total = STEP_COUNT,
                onSkip = onFinish
            )

            Spacer(Modifier.height(if (window.isCompactLandscape) 10.dp else 20.dp))

            AnimatedContent(
                targetState = step,
                transitionSpec = {
                    val forward = targetState > initialState
                    Motion.stepEnter(forward) togetherWith Motion.stepExit(forward)
                },
                label = "setupStep",
                modifier = Modifier.weight(1f)
            ) { index ->
                when (index) {
                    STEP_LANGUAGE -> LanguageStep()
                    STEP_SOURCES -> SourcesStep(
                        loading = catalogLoading,
                        providers = catalog,
                        onRetry = { catalogReload++ },
                        installScope = installScope,
                        installing = installingProvider,
                        onInstalling = { installingProvider = it },
                        installRevision = installRevision,
                        onInstalled = { installRevision++ }
                    )
                    else -> LookStep()
                }
            }

            // The keyboard needs the space more than the buttons do.
            if (!WindowInsets.isImeVisible) {
                SetupFooter(
                    step = step,
                    onBack = { if (step > 0) step-- },
                    onNext = { if (step == STEP_COUNT - 1) onFinish() else step++ }
                )
            }
        }
    }
}

@Composable
private fun SetupHeader(step: Int, total: Int, onSkip: () -> Unit) {
    val s = LocalStrings.current
    val compactSetup = LocalBitWindow.current.isCompactLandscape
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = if (compactSetup) 6.dp else 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BitstreamMark(size = 34.dp)
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                text = s.appName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = s.extra.setupStep(step + 1, total),
                style = MaterialTheme.typography.labelSmall,
                color = CloudFaint
            )
        }
        Spacer(Modifier.weight(1f))
        Pressable(onClick = onSkip) {
            Text(
                text = s.onboardSkip,
                color = CloudMuted,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
            )
        }
    }
    Spacer(Modifier.height(if (compactSetup) 10.dp else 16.dp))
    StepBar(step = step, total = total)
}

/** Segmented progress bar: one filled segment per completed step. */
@Composable
private fun StepBar(step: Int, total: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        repeat(total) { i ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(3.dp)
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (i <= step) {
                            Brush.horizontalGradient(listOf(BitBlue, BitCyan))
                        } else {
                            Brush.horizontalGradient(listOf(InkOutline, InkOutline))
                        }
                    )
            )
        }
    }
}

@Composable
private fun StepTitle(title: String, desc: String) {
    val compact = LocalBitWindow.current.isCompactLandscape
    Text(
        text = title,
        style = if (compact) {
            MaterialTheme.typography.titleLarge
        } else {
            MaterialTheme.typography.headlineMedium
        },
        color = MaterialTheme.colorScheme.onBackground,
        fontWeight = FontWeight.Bold
    )
    Spacer(Modifier.height(if (compact) 4.dp else 8.dp))
    Text(
        text = desc,
        style = if (compact) {
            MaterialTheme.typography.bodySmall
        } else {
            MaterialTheme.typography.bodyMedium
        },
        color = CloudMuted,
        maxLines = if (compact) 1 else Int.MAX_VALUE,
        overflow = TextOverflow.Ellipsis
    )
    Spacer(Modifier.height(if (compact) 8.dp else 22.dp))
}

// ---- Step 1: language -------------------------------------------------------

@Composable
private fun LanguageStep() {
    val s = LocalStrings.current
    val context = LocalContext.current
    val current = AppLanguage.tag(context).orEmpty()

    Column(modifier = Modifier.fillMaxSize()) {
        StepTitle(s.extra.setupLanguageTitle, s.extra.setupLanguageDesc)
        val window = LocalBitWindow.current
        LazyVerticalGrid(
            columns = GridCells.Fixed(
                if (window.isLandscape && window.width >= 720.dp) 2 else 1
            ),
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp)
        ) {
            items(AppLanguage.choices, key = { it.tag }) { choice ->
                SetupRow(
                    title = if (choice.tag.isEmpty()) s.extra.languageSystemDefault else choice.label,
                    selected = choice.tag == current
                ) {
                    if (choice.tag != current) {
                        // The locale is read in attachBaseContext, so the activity has
                        // to be recreated for the strings and layout direction to
                        // switch. The step is rememberSaveable, so the wizard stays on
                        // the step the user was on instead of jumping back to the top.
                        AppLanguage.set(context, choice.tag)
                        context.findActivity()?.recreate()
                    }
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

// ---- Step 2: sources --------------------------------------------------------

@Composable
private fun SourcesStep(
    loading: Boolean,
    providers: List<AvailableProvider>,
    onRetry: () -> Unit,
    installScope: CoroutineScope,
    installing: String?,
    onInstalling: (String?) -> Unit,
    installRevision: Int,
    onInstalled: () -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val window = LocalBitWindow.current
    val compact = window.isCompactLandscape

    var query by rememberSaveable { mutableStateOf("") }
    val providerVersion = ProviderPrefs.version
    val disabledSet = remember(providerVersion) { ProviderPrefs.disabled(context) }

    fun pathOf(provider: AvailableProvider): String =
        PluginManager.getPluginPath(context, provider.internalName, provider.repoUrl).absolutePath

    // Extension catalog names are plugin names, while ProviderPrefs and the feed
    // key by registered MainAPI names. A multi-provider or renamed extension used
    // to toggle a key nobody read, so the switch appeared to do nothing.
    fun apiNamesFor(provider: AvailableProvider): List<String> {
        val path = pathOf(provider)
        return APIHolder.apis
            .filter { it.sourcePlugin == path }
            .map { it.name }
            .ifEmpty { listOf(provider.internalName) }
    }

    fun enabledFor(provider: AvailableProvider): Boolean =
        apiNamesFor(provider).all { it !in disabledSet }

    var installedPaths by remember { mutableStateOf(emptySet<String>()) }
    LaunchedEffect(providers, installRevision) {
        installedPaths = withContext(Dispatchers.IO) {
            providers.filter { it.installed || java.io.File(pathOf(it)).exists() }
                .map { pathOf(it) }.toSet()
        }
    }

    // The megarepo can bring hundreds of extensions, so a search field keeps the
    // step usable instead of one enormous scroll. Fold the searchable fields
    // once per catalog instead of on every typed character.
    val providerSearchIndex = remember(providers) {
        providers.associate { provider ->
            "${provider.internalName}|${provider.repoUrl}" to listOf(
                foldForSearch(provider.name),
                foldForSearch(provider.internalName),
                foldForSearch(provider.language.orEmpty())
            )
        }
    }
    val foldedQuery = foldForSearch(query)
    val visible = remember(providers, foldedQuery, providerSearchIndex) {
        if (foldedQuery.isBlank()) {
            providers
        } else {
            providers.filter { provider ->
                providerSearchIndex["${provider.internalName}|${provider.repoUrl}"]
                    .orEmpty()
                    .any { it.matchesFolded(foldedQuery) }
            }
        }
    }
    val installed = providers.filter { pathOf(it) in installedPaths }
    val grouped = remember(visible) {
        ProviderCategories.ORDER.mapNotNull { cat ->
            val list = visible.filter { ProviderCategories.categoryFor(it.tvTypes, it.language) == cat }
            if (list.isEmpty()) null else cat to list
        }
    }
    val totalEnabled = installed.count { enabledFor(it) }
    val showSearch = providers.size > 8

    // A failed install is shown on its row; there is no notice host during setup.
    var failedInstall by remember { mutableStateOf<String?>(null) }

    // Title, count and search scroll with the list: on small phones, large text or
    // with the keyboard up, fixed rows left no room for the providers.
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 320.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }, key = "source-title") {
            Column { StepTitle(s.extra.setupSourcesTitle, s.extra.setupSourcesDesc) }
        }

        if (loading) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "source-loading") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = BitCyan,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            return@LazyVerticalGrid
        }

        if (providers.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "source-empty") {
                EmptyState(
                    message = s.extra.setupSourcesNone,
                    action = s.retry,
                    onAction = onRetry,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            return@LazyVerticalGrid
        }

        item(span = { GridItemSpan(maxLineSpan) }, key = "source-controls") {
            SourcesControlRow(
                text = s.extra.setupEnabledCount(totalEnabled, installed.size),
                enableAllLabel = s.extra.enableAll,
                onEnableAll = {
                    val names = installed.flatMap { apiNamesFor(it) }.distinct()
                    ProviderPrefs.setEnabledAll(names, true, context)
                    HomeFeedCache.clear(context)
                }
            )
        }
        if (showSearch) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "source-search") {
                GlassSearchField(
                    value = query,
                    placeholder = s.extra2.setupSearchProviders,
                    onChange = { query = it }
                )
            }
        }
        if (grouped.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "source-no-match") {
                EmptyState(
                    message = s.extra2.noMatches,
                    action = s.extra2.clearFilter,
                    onAction = { query = "" },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        grouped.forEach { (cat, list) ->
            item(span = { GridItemSpan(maxLineSpan) }, key = "cat:$cat") {
                ProviderCategoryHeader(label = s.extra.setupCategoryName(cat))
            }
            items(list, key = { "${it.internalName}|${it.repoUrl}" }) { provider ->
                val isInstalled = pathOf(provider) in installedPaths
                ProviderSetupRow(
                    provider = provider,
                    installed = isInstalled,
                    enabled = enabledFor(provider),
                    installing = installing == provider.internalName,
                    failed = failedInstall == provider.internalName,
                    onToggle = {
                        val names = apiNamesFor(provider)
                        val current = names.all { it !in disabledSet }
                        ProviderPrefs.setEnabledAll(names, !current, context)
                        HomeFeedCache.clear(context)
                    },
                    onInstall = {
                        if (installing != null) return@ProviderSetupRow
                        failedInstall = null
                        onInstalling(provider.internalName)
                        installScope.launch {
                            val ok = runCatching { installProvider(context, provider) }
                                .getOrDefault(false)
                            onInstalling(null)
                            if (ok) {
                                onInstalled()
                                ProviderPrefs.bumpVersion()
                                HomeFeedCache.clear(context)
                            } else {
                                failedInstall = provider.internalName
                            }
                        }
                    }
                )
            }
        }
        if (installed.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "some-available") {
                Text(
                    text = s.extra.setupSomeAvailable,
                    style = MaterialTheme.typography.bodySmall,
                    color = CloudFaint,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun SourcesControlRow(
    text: String,
    enableAllLabel: String,
    onEnableAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            color = CloudFaint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Pressable(onClick = onEnableAll) {
            Text(
                text = enableAllLabel,
                style = MaterialTheme.typography.labelLarge,
                color = BitCyan,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
    }
}

/** Small label above each provider group. */
@Composable
private fun ProviderCategoryHeader(label: String) {
    Text(
        text = label,
        style = MaterialTheme.typography.titleSmall,
        color = CloudWhite,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 4.dp, top = 14.dp, bottom = 8.dp)
    )
}

/** One provider: name, what it carries, install/toggle on the right. */
@Composable
private fun ProviderSetupRow(
    provider: AvailableProvider,
    installed: Boolean,
    enabled: Boolean,
    installing: Boolean,
    failed: Boolean,
    onToggle: () -> Unit,
    onInstall: () -> Unit
) {
    val s = LocalStrings.current
    val haptics = rememberHaptics()
    // The 18+ label is added after mapping: run through setupContentName it came
    // out as cartoons, its fallback.
    val content = remember(provider, s) {
        ProviderCategories.describe(provider.tvTypes).map { s.extra.setupContentName(it) } +
            listOfNotNull(s.extra4.nsfwLabel.takeIf { isNsfwTypeList(provider.tvTypes) })
    }
    val rowContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .glassSurface(SmoothCornerShape(14.dp), tint = InkSurface)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = provider.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = if (installed) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (content.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = content.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = CloudMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                provider.language?.takeIf { it.isNotBlank() && it != "en" }?.let { lang ->
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = sourceLanguageLabel(
                            lang,
                            unknown = s.extra4.sourceUnknownLanguage
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = CloudFaint
                    )
                }
                if (failed) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = s.extra2.providerInstallFailed,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            when {
                installing -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(
                        color = BitCyan,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = s.extra.setupInstalling,
                        style = MaterialTheme.typography.labelMedium,
                        color = BitCyan
                    )
                }
                installed -> BitToggle(
                    checked = enabled,
                    onCheckedChange = {},
                    visualOnly = true
                )
                else -> {
                    Text(
                        text = s.extra.setupInstall,
                        style = MaterialTheme.typography.labelMedium,
                        color = BitCyan,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
    // One node for both states: swapping nodes after an install moved TV focus
    // to Skip, and the next OK press skipped setup.
    Pressable(
        onClick = {
            if (installed) {
                haptics.play(if (enabled) Haptic.ToggleOff else Haptic.ToggleOn)
                onToggle()
            } else if (!installing) {
                onInstall()
            }
        },
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .then(
                if (installed) {
                    Modifier.semantics { toggleableState = ToggleableState(enabled) }
                } else {
                    Modifier
                }
            )
    ) { rowContent() }
}

// ---- Step 3: look -----------------------------------------------------------

@Composable
private fun LookStep() {
    val s = LocalStrings.current
    val context = LocalContext.current
    var posterSize by remember { mutableIntStateOf(InterfacePrefs.posterSize(context)) }

    Column(modifier = Modifier.fillMaxSize()) {
        StepTitle(s.extra.setupLookTitle, s.extra.setupLookDesc)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = s.extra.posterSize,
                style = MaterialTheme.typography.titleSmall,
                color = CloudMuted,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 4.dp, bottom = 10.dp)
            )
            PosterSizePreview(
                selected = posterSize,
                onSelect = {
                    posterSize = it
                    InterfacePrefs.setPosterSize(context, it)
                }
            )
            Spacer(Modifier.height(18.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .glassSurface(SmoothCornerShape(18.dp), tint = InkSurface)
                    .padding(16.dp)
            ) {
                Text(
                    text = s.extra.setupChangeLater,
                    style = MaterialTheme.typography.bodySmall,
                    color = CloudFaint
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

/**
 * Live preview of the three poster densities, so the choice is made by looking
 * at it instead of reading "Compact / Normal / Large".
 */
@Composable
private fun PosterSizePreview(selected: Int, onSelect: (Int) -> Unit) {
    val s = LocalStrings.current
    val labels = listOf(
        s.extra.posterSizeCompact,
        s.extra.posterSizeNormal,
        s.extra.posterSizeLarge
    )
    // Column counts that mirror POSTER_SIZES_DP (84 / 96 / 112 dp) on a phone.
    val columns = listOf(4, 3, 2)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        labels.forEachIndexed { index, label ->
            val isSelected = index == selected
            Pressable(onClick = { onSelect(index) }, modifier = Modifier.weight(1f)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassSurface(
                            SmoothCornerShape(16.dp),
                            tint = if (isSelected) BitCyan.copy(alpha = 0.22f) else InkSurface
                        )
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Mini grid preview.
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(74.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val rows = (columns[index] + 1) / 2
                        repeat(rows) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                repeat(columns[index]) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(max = 34.dp)
                                            .background(
                                                if (isSelected) BitCyan.copy(alpha = 0.5f)
                                                else InkSurfaceVariant,
                                                SmoothCornerShape(4.dp)
                                            )
                                            .height(34.dp)
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) BitCyan else CloudMuted,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

// ---- Shared rows and footer -------------------------------------------------

/** A selectable row with an optional check or custom trailing content. */
@Composable
private fun SetupRow(
    title: String,
    selected: Boolean,
    showCheck: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit
) {
    Pressable(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .semantics { this.selected = selected }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .glassSurface(SmoothCornerShape(14.dp), tint = InkSurface)
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = if (selected) CloudWhite else MaterialTheme.colorScheme.onSurface,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier.weight(1f)
            )
            if (trailing != null) {
                trailing()
            } else if (showCheck && selected) {
                Text(
                    text = "✓",
                    style = MaterialTheme.typography.titleMedium,
                    color = BitCyan,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun SetupFooter(step: Int, onBack: () -> Unit, onNext: () -> Unit) {
    val s = LocalStrings.current
    val window = LocalBitWindow.current
    val isTv = LocalIsTv.current
    val primaryFocus = remember { FocusRequester() }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(if (window.isCompactLandscape) 4.dp else 12.dp))
        if (window.isLandscape) {
            // A landscape phone is only a few hundred dp tall. Stacking Next
            // above Back ate most of that height, so both actions share a row.
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                if (step > 0) {
                    GhostButton(text = s.back, onClick = onBack)
                    Spacer(Modifier.width(10.dp))
                }
                GlassButton(
                    text = if (step == STEP_COUNT - 1) s.extra.setupFinish else s.extra.setupNext,
                    modifier = Modifier.tvInitialFocus(primaryFocus, enabled = isTv),
                    onClick = onNext
                )
            }
            Spacer(Modifier.height(if (window.isCompactLandscape) 2.dp else 8.dp))
        } else {
            GlassButton(
                text = if (step == STEP_COUNT - 1) s.extra.setupFinish else s.extra.setupNext,
                modifier = Modifier.tvInitialFocus(primaryFocus, enabled = isTv),
                onClick = onNext
            )
            Spacer(Modifier.height(10.dp))
            AnimatedContent(
                targetState = step > 0,
                transitionSpec = {
                    fadeIn(Motion.fade(Motion.Standard)) togetherWith
                        fadeOut(Motion.fade(Motion.Fast))
                },
                label = "setupBack"
            ) { showBack ->
                if (showBack) {
                    GhostButton(text = s.back, onClick = onBack)
                } else {
                    Box(Modifier.height(48.dp))
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
