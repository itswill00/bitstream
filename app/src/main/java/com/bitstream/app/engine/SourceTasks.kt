package com.bitstream.app.engine

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Installs, updates and reloads started from the Sources screen. They run in an
 * app-wide scope, so switching tabs does not cancel them halfway, and their
 * progress is observable, so a reopened screen shows it.
 */
object SourceTasks {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /** Internal name of the extension being installed, if any. */
    var installing by mutableStateOf<String?>(null)
        private set
    var updatingAll by mutableStateOf(false)
        private set
    var reloading by mutableStateOf(false)
        private set
    /** Internal names currently being installed by a batch install. */
    var batchInstalling by mutableStateOf<Set<String>>(emptySet())
        private set

    /** Bumped when a task finishes, so lists can be rebuilt. */
    var revision by mutableIntStateOf(0)
        private set

    /** Bumped when a reload finishes: only then is the catalog fetched again. */
    var reloads by mutableIntStateOf(0)
        private set

    fun install(context: Context, provider: AvailableProvider, onResult: (Boolean) -> Unit) {
        if (installing != null || updatingAll || batchInstalling.isNotEmpty()) return
        installing = provider.internalName
        val app = context.applicationContext
        scope.launch {
            val ok = catchingCancellation { installProvider(app, provider) }.getOrDefault(false)
            refreshCatalog(app)
            installing = null
            revision++
            onResult(ok)
        }
    }

    /** [onResult] receives how many updates failed. */
    fun updateAll(
        context: Context,
        pending: List<AvailableProvider>,
        onResult: (failed: Int) -> Unit
    ) {
        if (updatingAll || installing != null || batchInstalling.isNotEmpty() || pending.isEmpty()) return
        updatingAll = true
        val app = context.applicationContext
        scope.launch {
            var failed = 0
            pending.forEach {
                if (!catchingCancellation { installProvider(app, it) }.getOrDefault(false)) failed++
            }
            refreshCatalog(app)
            updatingAll = false
            revision++
            onResult(failed)
        }
    }

    /** Installs several extensions in order; [onResult] receives how many failed. */
    fun installMany(
        context: Context,
        pending: List<AvailableProvider>,
        onResult: (failed: Int) -> Unit
    ) {
        if (updatingAll || installing != null || batchInstalling.isNotEmpty() || pending.isEmpty()) return
        batchInstalling = pending.map { it.internalName }.toSet()
        val app = context.applicationContext
        scope.launch {
            var failed = 0
            pending.forEach {
                if (!catchingCancellation { installProvider(app, it) }.getOrDefault(false)) failed++
                batchInstalling = batchInstalling - it.internalName
            }
            refreshCatalog(app)
            batchInstalling = emptySet()
            revision++
            onResult(failed)
        }
    }

    /** [onResult] receives false when the repositories could not be fetched. */
    fun reload(context: Context, onResult: (Boolean) -> Unit) {
        if (reloading) return
        reloading = true
        val app = context.applicationContext
        scope.launch {
            val ok = catchingCancellation { Engine.resyncAndWait(app) }.getOrDefault(false)
            ProviderPrefs.bumpVersion()
            reloading = false
            revision++
            reloads++
            onResult(ok)
        }
    }

    // Keep the cached rows' installed flags current, so a reopened screen does
    // not offer to install what was just installed.
    private suspend fun refreshCatalog(context: Context) {
        catchingCancellation { ProviderCatalogCache.refreshCached(context) }
    }
}
