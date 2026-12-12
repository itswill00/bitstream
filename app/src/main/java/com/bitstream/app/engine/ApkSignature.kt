package com.bitstream.app.engine

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.io.File
import java.security.MessageDigest

/**
 * Checks that a downloaded update APK is signed by the same key as the installed
 * app before handing it to the package installer.
 *
 * Without this the updater trusts whatever the release feed points at: taking over
 * the repository or the GitHub account would let an attacker ship an APK that the
 * app then installs on its own. The system installer rejects a mismatched
 * signature, but only after the file is already on disk and the user has tapped
 * through the prompt; verifying up front turns that into a clear failure.
 */
object ApkSignature {

    /**
     * True when [apk] carries at least one signer whose certificate digest matches
     * one of the digests the installed app was signed with. Anything unreadable is
     * treated as a mismatch, so a failure here never installs.
     */
    fun matchesInstalledApp(context: Context, apk: File): Boolean {
        val installed = digests(context, context.packageName)
        val candidate = archiveDigests(context, apk)
        return installed.isNotEmpty() && candidate.any { it in installed }
    }

    /** Signing certificate digests of the running app. */
    private fun digests(context: Context, packageName: String): Set<String> = runCatching {
        val info = context.packageManager.getPackageInfoCompat(packageName)
        info.signatureDigests()
    }.getOrDefault(emptySet())

    /** Signing certificate digests of an APK file on disk. */
    private fun archiveDigests(context: Context, apk: File): Set<String> = runCatching {
        val info = context.packageManager.getPackageArchiveInfoCompat(apk.absolutePath)
            ?: return@runCatching emptySet()
        info.signatureDigests()
    }.getOrDefault(emptySet())

    private fun PackageManager.getPackageInfoCompat(packageName: String) =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(SIGNING_FLAGS))
        } else {
            @Suppress("DEPRECATION")
            getPackageInfo(packageName, SIGNING_FLAGS.toInt())
        }

    private fun PackageManager.getPackageArchiveInfoCompat(path: String) =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            getPackageArchiveInfo(path, PackageManager.PackageInfoFlags.of(SIGNING_FLAGS))
        } else {
            @Suppress("DEPRECATION")
            getPackageArchiveInfo(path, SIGNING_FLAGS.toInt())
        }

    private fun android.content.pm.PackageInfo.signatureDigests(): Set<String> {
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val signing = signingInfo ?: return emptySet()
            // A rotated key keeps its old certificates in the history; accept any.
            if (signing.hasMultipleSigners()) {
                signing.apkContentsSigners
            } else {
                signing.signingCertificateHistory
            }
        } else {
            @Suppress("DEPRECATION")
            signatures.orEmpty()
        }
        return signatures.mapNotNull { it?.toByteArray()?.let(::sha256) }.toSet()
    }

    private val SIGNING_FLAGS: Long = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        PackageManager.GET_SIGNING_CERTIFICATES.toLong()
    } else {
        @Suppress("DEPRECATION")
        PackageManager.GET_SIGNATURES.toLong()
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}
