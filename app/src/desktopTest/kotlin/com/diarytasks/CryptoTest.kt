package com.diarytasks

import com.diarytasks.crypto.Crypto
import com.diarytasks.crypto.RecoveryKey
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class CryptoTest {

    @Test
    fun `encrypt-decrypt roundtrip`() {
        val key = Crypto.randomBytes(Crypto.KEY_LEN)
        val plaintext = "Привет, дневник! ✍".encodeToByteArray()
        val blob = Crypto.encrypt(key, plaintext)
        assertContentEquals(plaintext, Crypto.decrypt(key, blob))
    }

    @Test
    fun `ciphertext does not contain plaintext`() {
        val key = Crypto.randomBytes(Crypto.KEY_LEN)
        val secret = "очень личная запись"
        val blob = Crypto.encrypt(key, secret.encodeToByteArray())
        assertFalse(String(blob, Charsets.UTF_8).contains(secret))
    }

    @Test
    fun `decrypt with wrong key fails`() {
        val key = Crypto.randomBytes(Crypto.KEY_LEN)
        val wrongKey = Crypto.randomBytes(Crypto.KEY_LEN)
        val blob = Crypto.encrypt(key, "данные".encodeToByteArray())
        assertFailsWith<Exception> { Crypto.decrypt(wrongKey, blob) }
    }

    @Test
    fun `two encryptions of same plaintext differ (random nonce)`() {
        val key = Crypto.randomBytes(Crypto.KEY_LEN)
        val plaintext = "одна и та же строка".encodeToByteArray()
        assertNotEquals(Crypto.b64(Crypto.encrypt(key, plaintext)), Crypto.b64(Crypto.encrypt(key, plaintext)))
    }

    @Test
    fun `argon2id is deterministic for same salt`() {
        val salt = Crypto.randomBytes(16)
        val a = Crypto.argon2id("пароль".toCharArray(), salt)
        val b = Crypto.argon2id("пароль".toCharArray(), salt)
        assertContentEquals(a, b)
        assertEquals(Crypto.KEY_LEN, a.size)
    }

    @Test
    fun `recovery key format`() {
        val (display, normalized) = RecoveryKey.generate()
        assertEquals(26, normalized.length)
        assertTrue(display.contains('-'))
        assertEquals(normalized, RecoveryKey.normalize(display))
        assertTrue(RecoveryKey.isValid(display.lowercase().replace('-', ' ')))
    }
}
