package com.bitstream.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import javax.crypto.KeyGenerator
import javax.crypto.spec.SecretKeySpec

class SecureSecretsTest {

    private fun testKey(): javax.crypto.SecretKey {
        val generator = KeyGenerator.getInstance("AES")
        generator.init(256)
        return generator.generateKey()
    }

    @Test
    fun encryptDecryptRoundTrips() {
        val key = testKey()
        val body = SecretCipher.encrypt(key, "access-token-value")
        assertEquals("access-token-value", SecretCipher.decrypt(key, body))
    }

    @Test
    fun encryptionUsesAFreshIvEachTime() {
        val key = testKey()
        val a = SecretCipher.encrypt(key, "same-secret")
        val b = SecretCipher.encrypt(key, "same-secret")
        assertNotEquals(a, b)
        assertEquals("same-secret", SecretCipher.decrypt(key, a))
        assertEquals("same-secret", SecretCipher.decrypt(key, b))
    }

    @Test
    fun aDifferentKeyCannotDecrypt() {
        val body = SecretCipher.encrypt(testKey(), "secret")
        assertNull(SecretCipher.decrypt(testKey(), body))
    }

    @Test
    fun tamperedCiphertextFailsInsteadOfReturningGarbage() {
        val key = testKey()
        val body = SecretCipher.encrypt(key, "secret")
        val separator = body.indexOf('.')
        val ct = body.substring(separator + 1)
        val flipped = (if (ct[0] == 'A') 'B' else 'A') + ct.substring(1)
        assertNull(SecretCipher.decrypt(key, body.substring(0, separator + 1) + flipped))
    }

    @Test
    fun malformedBodiesReturnNull() {
        val key = testKey()
        assertNull(SecretCipher.decrypt(key, "no-separator"))
        assertNull(SecretCipher.decrypt(key, ".onlyct"))
        assertNull(SecretCipher.decrypt(key, "aGVsbG8=.!!!not-base64!!!"))
    }

    @Test
    fun rawKeyRoundTripsWithAProvideKey() {
        val key = SecretCipher.rawKey(ByteArray(32) { it.toByte() })
        val body = SecretCipher.encrypt(key, "legacy-check")
        assertEquals("legacy-check", SecretCipher.decrypt(key, body))
        assertTrue(key is SecretKeySpec)
    }

    @Test
    fun pureBase64RoundTripsEveryLength() {
        for (length in 0..64) {
            val input = ByteArray(length) { (it * 37 + length).toByte() }
            val encoded = PureBase64.encode(input)
            val decoded = PureBase64.decode(encoded)
            assertEquals("length $length", input.toList(), decoded?.toList())
        }
    }

    @Test
    fun pureBase64RejectsMalformedInput() {
        assertNull(PureBase64.decode("abc")) // not a multiple of 4
        assertNull(PureBase64.decode("a==="))
        assertNull(PureBase64.decode("****"))
    }
}
