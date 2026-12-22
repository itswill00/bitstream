package com.bitstream.app.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * At-rest encryption for account secrets (Trakt tokens, subtitle passwords and
 * API keys).
 *
 * Values are encrypted with AES-256-GCM under a key that lives in the Android
 * Keystore and never leaves the device, then stored as
 * `enc1:<base64 iv>.<base64 ciphertext+tag>`. There is no new dependency: the
 * platform Keystore and JCE cover it on every supported API level.
 *
 * Migration is transparent: a value without the prefix is a legacy plaintext
 * written by an older build and is returned as-is; the next save rewrites it
 * encrypted. If the Keystore is unavailable, encoding fails closed and returns
 * an empty value instead of writing the secret back as plaintext.
 */
object SecureSecrets {

    private const val KEY_ALIAS = "bitstream_secrets_v1"
    private const val ENCRYPTED_PREFIX = "enc1:"
    private const val PLAIN_PREFIX = "plain1:"
    private const val GCM_TAG_BITS = 128
    private const val IV_BYTES = 12

    @Volatile
    private var cachedKey: SecretKey? = null

    /**
     * Encrypts [plain] for storage. Blank stays blank so "not set" reads empty.
     * A Keystore failure returns empty instead of falling back to plaintext.
     */
    fun encode(context: Context, plain: String?): String {
        if (plain.isNullOrEmpty()) return plain.orEmpty()
        return try {
            ENCRYPTED_PREFIX + SecretCipher.encrypt(androidKey(), plain)
        } catch (_: Throwable) {
            ""
        }
    }

    /** Decodes a stored value. Legacy plaintext passes through unchanged. */
    fun decode(context: Context, stored: String?): String {
        if (stored.isNullOrEmpty()) return stored.orEmpty()
        return when {
            stored.startsWith(PLAIN_PREFIX) -> stored.removePrefix(PLAIN_PREFIX)
            stored.startsWith(ENCRYPTED_PREFIX) -> {
                val body = stored.removePrefix(ENCRYPTED_PREFIX)
                try {
                    SecretCipher.decrypt(androidKey(), body) ?: ""
                } catch (_: Throwable) {
                    // Key lost or value tampered with: force a fresh sign-in
                    // rather than handing back garbage bytes.
                    ""
                }
            }
            else -> stored
        }
    }

    private val keyLock = Any()

    private fun androidKey(): SecretKey {
        cachedKey?.let { return it }
        synchronized(keyLock) {
            cachedKey?.let { return it }
            val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            val key = (keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.secretKey
                ?: run {
                    val generator = KeyGenerator.getInstance(
                        KeyProperties.KEY_ALGORITHM_AES,
                        "AndroidKeyStore"
                    )
                    val spec = KeyGenParameterSpec.Builder(
                        KEY_ALIAS,
                        KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                    )
                        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                        .setKeySize(256)
                        .build()
                    generator.init(spec)
                    generator.generateKey()
                }
            cachedKey = key
            return key
        }
    }
}

/**
 * Pure AES-GCM transform plus a tiny Base64 codec, split out so the format is
 * unit-testable on the JVM without AndroidKeyStore or `android.util.Base64`
 * (unavailable below API 26 and stubbed in unit tests).
 */
internal object SecretCipher {

    /** Returns `<base64 iv>.<base64 ciphertext+tag>` for [plain] under [key]. */
    fun encrypt(key: SecretKey, plain: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return PureBase64.encode(iv) + "." + PureBase64.encode(ciphertext)
    }

    /** Inverse of [encrypt]; null when the body is malformed or fails the tag. */
    fun decrypt(key: SecretKey, body: String): String? {
        val separator = body.indexOf('.')
        if (separator <= 0) return null
        val iv = PureBase64.decode(body.substring(0, separator)) ?: return null
        val ciphertext = PureBase64.decode(body.substring(separator + 1)) ?: return null
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            String(cipher.doFinal(ciphertext), Charsets.UTF_8)
        } catch (_: Throwable) {
            null
        }
    }

    /** A raw AES key for tests and for non-Keystore callers. */
    fun rawKey(bytes: ByteArray): SecretKey = SecretKeySpec(bytes, "AES")
}

/** Minimal standard-alphabet Base64 without line wrapping, pure Kotlin. */
internal object PureBase64 {

    private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"
    private val DECODE_TABLE = IntArray(128) { -1 }.apply {
        ALPHABET.forEachIndexed { index, c -> this[c.code] = index }
    }

    fun encode(input: ByteArray): String {
        val out = StringBuilder((input.size + 2) / 3 * 4)
        var i = 0
        while (i < input.size) {
            val remaining = input.size - i
            val b0 = input[i].toInt() and 0xFF
            val b1 = if (remaining > 1) input[i + 1].toInt() and 0xFF else 0
            val b2 = if (remaining > 2) input[i + 2].toInt() and 0xFF else 0
            out.append(ALPHABET[b0 ushr 2])
            out.append(ALPHABET[((b0 and 0x3) shl 4) or (b1 ushr 4)])
            out.append(if (remaining > 1) ALPHABET[((b1 and 0xF) shl 2) or (b2 ushr 6)] else '=')
            out.append(if (remaining > 2) ALPHABET[b2 and 0x3F] else '=')
            i += 3
        }
        return out.toString()
    }

    fun decode(input: String): ByteArray? {
        val clean = input.filter { it != '\n' && it != '\r' && it != ' ' }
        if (clean.length % 4 != 0) return null
        val out = ArrayList<Byte>(clean.length / 4 * 3)
        var i = 0
        while (i < clean.length) {
            val c0 = clean[i]
            val c1 = clean[i + 1]
            val c2 = clean[i + 2]
            val c3 = clean[i + 3]
            val v0 = valueOf(c0) ?: return null
            val v1 = valueOf(c1) ?: return null
            val lastQuad = i + 4 == clean.length
            val pad2 = c2 == '='
            val pad3 = c3 == '='
            if ((pad2 || pad3) && !lastQuad) return null
            val v2 = if (pad2) 0 else valueOf(c2) ?: return null
            val v3 = if (pad3) 0 else valueOf(c3) ?: return null
            out.add(((v0 shl 2) or (v1 ushr 4)).toByte())
            if (!pad2) out.add((((v1 and 0xF) shl 4) or (v2 ushr 2)).toByte())
            if (!pad3) out.add((((v2 and 0x3) shl 6) or v3).toByte())
            i += 4
        }
        return ByteArray(out.size) { out[it] }
    }

    private fun valueOf(c: Char): Int? {
        if (c.code >= 128) return null
        val v = DECODE_TABLE[c.code]
        return if (v < 0) null else v
    }
}
