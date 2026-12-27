package io.github.guluevruslan.bybb.data.backup

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class JcaBackupCryptoTest {
    private val crypto = JcaBackupCrypto()

    @Test
    fun pbkdf2HmacSha256MatchesPublishedTestVectors() {
        val password = "password"
        val salt = "salt".encodeToByteArray()
        assertEquals(
            "120fb6cffcf8b32c43e7225256c4f837a86548c92ccc35480805987cb70be17b",
            crypto.deriveKey(password, salt, 1).toHex(),
        )
        assertEquals(
            "ae4d0c95af6b46d32d0adff928f06dd02a303f8ef3c251dfd6e2d85a95474c43",
            crypto.deriveKey(password, salt, 2).toHex(),
        )
        assertEquals(
            "c5e478d59288c841aa530db6845c4c8d962893a001ce4e11a4963873aa98134a",
            crypto.deriveKey(password, salt, 4096).toHex(),
        )
    }

    @Test
    fun aesGcmRoundTripRejectsWrongKeyAadNonceAndChangedTag() {
        val key = crypto.randomBytes(32)
        val nonce = crypto.randomBytes(12)
        val aad = "header".encodeToByteArray()
        val plain = "payload".encodeToByteArray()

        val encrypted = crypto.encrypt(key, nonce, aad, plain)
        assertEquals(plain.size + 16, encrypted.size)
        assertContentEquals(plain, assertNotNull(crypto.decrypt(key, nonce, aad, encrypted)))

        assertNull(crypto.decrypt(crypto.randomBytes(32), nonce, aad, encrypted))
        assertNull(crypto.decrypt(key, crypto.randomBytes(12), aad, encrypted))
        assertNull(crypto.decrypt(key, nonce, "other".encodeToByteArray(), encrypted))
        val changedTag = encrypted.copyOf().also { it[it.size - 1] = (it[it.size - 1].toInt() xor 1).toByte() }
        assertNull(crypto.decrypt(key, nonce, aad, changedTag))
        val changedPayload = encrypted.copyOf().also { it[0] = (it[0].toInt() xor 1).toByte() }
        assertNull(crypto.decrypt(key, nonce, aad, changedPayload))
        assertNull(crypto.decrypt(key, nonce, aad, encrypted.copyOf(encrypted.size - 1)))
    }

    @Test
    fun randomBytesReturnsRequestedSizeAndDifferentValues() {
        val first = crypto.randomBytes(16)
        val second = crypto.randomBytes(16)
        assertEquals(16, first.size)
        assertEquals(16, second.size)
        assertFalse(first.contentEquals(second))
        assertTrue(first.any { it.toInt() != 0 } || second.any { it.toInt() != 0 })
    }

    @Test
    fun nfcPasswordsInBothFormsOpenTheSameFile() {
        val precomposed = "secret\u0439"
        val decomposed = "secret\u0438\u0306"
        val salt = "salt".encodeToByteArray()
        assertContentEquals(
            crypto.deriveKey(precomposed, salt, 1),
            crypto.deriveKey(decomposed, salt, 1),
        )

        val payload = "payload".encodeToByteArray()
        val encoded = BackupFormat.encode(42, payload, decomposed, crypto, BackupFormat.MIN_ITERATIONS)
        val decoded = assertIs<BackupFormat.DecodeResult.Decoded>(
            BackupFormat.decode(encoded, precomposed, crypto),
        )
        assertEquals(42L, decoded.createdAt)
        assertContentEquals(payload, decoded.payload)
    }

    private fun ByteArray.toHex(): String =
        joinToString("") { byte -> (byte.toInt() and 0xFF).toString(16).padStart(2, '0') }
}
