package com.bitstream.app.engine

import android.content.Context
import android.os.Build
import androidx.compose.runtime.mutableIntStateOf
import com.bitstream.app.BuildConfig
import com.lagradost.cloudstream3.APIHolder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * In-app log ring buffer. Providers/players/extractors funnel their messages
 * here so the Logs screen and bug reports can show what happened, even without
 * access to the device logcat.
 */
object AppLog {
    enum class Level { DEBUG, INFO, WARN, ERROR }

    data class Line(
        val at: Long,
        val level: Level,
        val tag: String,
        val message: String
    )

    private const val MAX = 1200
    private val lock = Any()
    private val entries = ArrayDeque<Line>()
    private val revisionState = mutableIntStateOf(0)
    private val timestampFormat = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat =
            SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
    }

    /** Read in Compose to recompose when new lines arrive. */
    val revision: Int get() = revisionState.intValue

    fun add(level: Level, tag: String, message: String) {
        // Stream URLs and addon/repository URLs can carry tokens in their query;
        // logs are copyable and included in bug reports, so never store them raw.
        val safeMessage = redactUrlsInText(message)
        synchronized(lock) {
            entries.addLast(Line(System.currentTimeMillis(), level, tag, safeMessage))
            while (entries.size > MAX) entries.removeFirst()
        }
        revisionState.intValue++
    }

    fun d(tag: String, message: String) = add(Level.DEBUG, tag, message)
    fun i(tag: String, message: String) = add(Level.INFO, tag, message)
    fun w(tag: String, message: String) = add(Level.WARN, tag, message)
    fun e(tag: String, message: String) = add(Level.ERROR, tag, message)

    fun snapshot(): List<Line> = synchronized(lock) { entries.toList() }

    fun format(line: Line): String {
        val ts = timestampFormat.get().format(Date(line.at))
        return "$ts ${line.level.name.first()} ${line.tag}: ${line.message}"
    }

    fun text(maxLines: Int = MAX): String =
        snapshot().takeLast(maxLines).joinToString("\n") { format(it) }

    fun clear() {
        synchronized(lock) { entries.clear() }
        revisionState.intValue++
    }
}

/**
 * Persists the last uncaught exception (plus a log tail) so it survives the
 * crash and can be attached to a bug report.
 */
object CrashLog {
    private const val FILE = "last_crash.txt"

    fun install(context: Context) {
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val report = buildString {
                    append("Time: ").append(Date()).append('\n')
                    append("Thread: ").append(thread.name).append("\n\n")
                    append(throwable.stackTraceToString())
                    append("\n\n--- app log ---\n")
                    append(AppLog.text(400))
                }
                File(app.filesDir, FILE).writeText(redactUrlsInText(report))
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    fun read(context: Context): String? = runCatching {
        File(context.filesDir, FILE).takeIf { it.exists() }?.readText()
    }.getOrNull()

    fun clear(context: Context) {
        runCatching { File(context.filesDir, FILE).delete() }
    }
}

/** Human-readable device/app info for bug reports. */
object DeviceInfo {
    fun summary(context: Context): String = buildString {
        appendLine("App: Bitstream ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        appendLine("Package: ${context.packageName}")
        appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
        appendLine("ABIs: ${Build.SUPPORTED_ABIS.joinToString(", ")}")
        appendLine("Locale: ${Locale.getDefault()}")
        append("Providers: ${APIHolder.apis.size}")
    }
}

/**
 * Reads the device logcat (`logcat -d`), the same way CloudStream does. On
 * modern Android a normal app only sees its own/some entries, which is enough
 * for debugging.
 */
object LogcatReader {
    private val WHITESPACE = Regex("\\s+")

    suspend fun read(maxLines: Int = 3000, onlyThisApp: Boolean, context: Context): List<String> =
        withContext(Dispatchers.IO) {
            val lines = runCatching {
                val process = ProcessBuilder("logcat", "-d", "-v", "threadtime", "-t", "$maxLines")
                    .redirectErrorStream(true)
                    .start()
                val out = process.inputStream.bufferedReader().use { it.readLines() }
                process.waitFor()
                out
            }.getOrDefault(emptyList())

            val pid = android.os.Process.myPid()
            val filtered = if (!onlyThisApp) {
                lines
            } else {
                // threadtime lines start with "MM-DD HH:MM:SS.mmm PID TID ..."; match
                // by PID instead of package name, since logcat lines rarely contain it.
                lines.filter { line ->
                    val tokens = line.trim().split(WHITESPACE, limit = 4)
                    tokens.getOrNull(2)?.toIntOrNull() == pid
                }
            }
            // System logs can contain tokenized URLs from providers, OkHttp and
            // WebView extractors. Redact before the screen, clipboard or share sheet
            // ever sees them.
            filtered.map { redactUrlsInText(it) }
        }

    suspend fun clear(): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val process = ProcessBuilder("logcat", "-c").start()
            process.waitFor() == 0
        }.getOrDefault(false)
    }
}
