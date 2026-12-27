package io.github.guluevruslan.bybb.data.backup

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

/** Deterministic stand-in for real cryptography: XOR stream plus a 16-byte MAC. */
internal class FakeBackupCrypto : BackupCrypto {
    private var nextRandom = 0

    override fun randomBytes(size: Int): ByteArray =
        ByteArray(size) { ((nextRandom++ * 37 + 11) and 0xFF).toByte() }

    override fun deriveKey(password: String, salt: ByteArray, iterations: Int): ByteArray {
        val output = ByteArray(32)
        var state = FNV_OFFSET
        fun mix(byte: Int) {
            state = (state xor (byte.toLong() and 0xFF)) * FNV_PRIME
        }
        password.encodeToByteArray().forEach { mix(it.toInt()) }
        salt.forEach { mix(it.toInt()) }
        repeat(4) { shift -> mix((iterations ushr (shift * 8)) and 0xFF) }
        for (index in output.indices) {
            mix(index)
            output[index] = (state ushr 32).toByte()
        }
        return output
    }

    override fun encrypt(
        key: ByteArray,
        nonce: ByteArray,
        aad: ByteArray,
        plain: ByteArray,
    ): ByteArray {
        val stream = keystream(key, nonce, plain.size)
        val cipher = ByteArray(plain.size) { index ->
            (plain[index].toInt() xor stream[index].toInt()).toByte()
        }
        return cipher + tag(key, nonce, aad, cipher)
    }

    override fun decrypt(
        key: ByteArray,
        nonce: ByteArray,
        aad: ByteArray,
        encrypted: ByteArray,
    ): ByteArray? {
        if (encrypted.size < TAG_SIZE) return null
        val cipher = encrypted.copyOfRange(0, encrypted.size - TAG_SIZE)
        val givenTag = encrypted.copyOfRange(encrypted.size - TAG_SIZE, encrypted.size)
        if (!tag(key, nonce, aad, cipher).contentEquals(givenTag)) return null
        val stream = keystream(key, nonce, cipher.size)
        return ByteArray(cipher.size) { index ->
            (cipher[index].toInt() xor stream[index].toInt()).toByte()
        }
    }

    private fun keystream(key: ByteArray, nonce: ByteArray, size: Int): ByteArray {
        val output = ByteArray(size)
        var state = FNV_OFFSET
        for (byte in key) state = (state xor (byte.toLong() and 0xFF)) * FNV_PRIME
        for (byte in nonce) state = (state xor (byte.toLong() and 0xFF)) * FNV_PRIME
        for (index in output.indices) {
            state = (state xor index.toLong()) * FNV_PRIME
            output[index] = (state ushr 32).toByte()
        }
        return output
    }

    private fun tag(
        key: ByteArray,
        nonce: ByteArray,
        aad: ByteArray,
        cipher: ByteArray,
    ): ByteArray {
        var state = FNV_OFFSET
        fun mix(byte: Int) {
            state = (state xor (byte.toLong() and 0xFF)) * FNV_PRIME
        }
        key.forEach { mix(it.toInt()) }
        nonce.forEach { mix(it.toInt()) }
        aad.forEach { mix(it.toInt()) }
        cipher.forEach { mix(it.toInt()) }
        return ByteArray(TAG_SIZE) { index ->
            mix(index)
            (state ushr 32).toByte()
        }
    }

    private companion object {
        const val TAG_SIZE = 16
        const val FNV_OFFSET = 1469598103934665603L
        const val FNV_PRIME = 1099511628211L
    }
}

class BackupFormatTest {
    private val crypto = FakeBackupCrypto()
    private val payload = ByteArray(200) { (it * 13 + 5).toByte() }

    private fun decode(
        bytes: ByteArray,
        password: String? = null,
    ): BackupFormat.DecodeResult = BackupFormat.decode(bytes, password, crypto)

    @Test
    fun plainHeaderAndCrcAreBigEndian() {
        val createdAt = 0x0102030405060708L
        val bytes = BackupFormat.encode(createdAt, payload, null, crypto)
        assertEquals(listOf('B'.code.toByte(), 'Y'.code.toByte(), 'B'.code.toByte(), 'B'.code.toByte()), bytes.take(4))
        assertEquals(1, bytes[4].toInt())
        assertEquals(0, bytes[5].toInt())
        assertEquals(createdAt, bytes.readLong(6))
        assertEquals(payload.size.toLong(), bytes.readLong(14))
        assertContentEquals(payload, bytes.copyOfRange(22, 22 + payload.size))
        val decoded = assertIs<BackupFormat.DecodeResult.Decoded>(decode(bytes))
        assertEquals(createdAt, decoded.createdAt)
        assertContentEquals(payload, decoded.payload)
    }

    @Test
    fun encryptedRoundTripAndFreshRandomValues() {
        val first = BackupFormat.encode(1000, payload, "secret1", crypto)
        val second = BackupFormat.encode(1000, payload, "secret1", crypto)
        assertEquals(1, first[4].toInt())
        assertEquals(1, first[5].toInt())
        assertEquals(payload.size.toLong() + 16, first.readLong(14))
        assertEquals(54 + payload.size + 16, first.size)
        assertNotEquals(first.toList(), second.toList())

        val decoded = assertIs<BackupFormat.DecodeResult.Decoded>(decode(first, "secret1"))
        assertEquals(1000L, decoded.createdAt)
        assertContentEquals(payload, decoded.payload)
    }

    @Test
    fun passwordStatesAreToldApart() {
        val encrypted = BackupFormat.encode(42, payload, "secret1", crypto)
        assertEquals(BackupFormat.DecodeResult.NeedsPassword, decode(encrypted, null))
        assertEquals(BackupFormat.DecodeResult.WrongPassword, decode(encrypted, "other12"))
        assertEquals(BackupFormat.DecodeResult.WrongPassword, decode(EncryptedHeaderTest.flip(encrypted, 10), "secret1"))
    }

    @Test
    fun tooShortPasswordOnDecodeIsWrongWithoutDerivingAKey() {
        val encrypted = BackupFormat.encode(42, payload, "secret1", crypto)
        var derived = false
        val checkingCrypto = object : BackupCrypto {
            override fun randomBytes(size: Int): ByteArray = error("must not be called")

            override fun deriveKey(password: String, salt: ByteArray, iterations: Int): ByteArray {
                derived = true
                error("must not derive a key for a short password")
            }

            override fun encrypt(
                key: ByteArray,
                nonce: ByteArray,
                aad: ByteArray,
                plain: ByteArray,
            ): ByteArray = error("must not be called")

            override fun decrypt(
                key: ByteArray,
                nonce: ByteArray,
                aad: ByteArray,
                encrypted: ByteArray,
            ): ByteArray? = error("must not be called")
        }
        assertEquals(BackupFormat.DecodeResult.WrongPassword, BackupFormat.decode(encrypted, "", checkingCrypto))
        assertEquals(BackupFormat.DecodeResult.WrongPassword, BackupFormat.decode(encrypted, "12345", checkingCrypto))
        assertEquals(false, derived)
    }

    @Test
    fun plainFileIsDamagedByAnyChangedByteOrCut() {
        val bytes = BackupFormat.encode(42, payload, null, crypto)
        assertEquals(BackupFormat.DecodeResult.Damaged, decode(EncryptedHeaderTest.flip(bytes, 0)))
        assertEquals(BackupFormat.DecodeResult.Damaged, decode(EncryptedHeaderTest.flip(bytes, 10)))
        assertEquals(BackupFormat.DecodeResult.Damaged, decode(EncryptedHeaderTest.flip(bytes, 25)))
        assertEquals(BackupFormat.DecodeResult.Damaged, decode(EncryptedHeaderTest.flip(bytes, bytes.size - 1)))
        assertEquals(BackupFormat.DecodeResult.Damaged, decode(bytes.copyOf(bytes.size - 1)))
        assertEquals(BackupFormat.DecodeResult.Damaged, decode(ByteArray(0)))
        assertEquals(BackupFormat.DecodeResult.Damaged, decode(ByteArray(64) { it.toByte() }))
        val jpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())
        assertEquals(
            BackupFormat.DecodeResult.Damaged,
            decode(jpeg + ByteArray(100)),
        )
    }

    @Test
    fun encryptedFileIsDamagedOrRejectedOnChangedHeaderPayloadAndTag() {
        val bytes = BackupFormat.encode(42, payload, "secret1", crypto)
        assertEquals(BackupFormat.DecodeResult.Damaged, decode(EncryptedHeaderTest.flip(bytes, 0), "secret1"))
        assertEquals(BackupFormat.DecodeResult.Damaged, decode(EncryptedHeaderTest.flip(bytes, 20), "secret1"))
        assertEquals(BackupFormat.DecodeResult.WrongPassword, decode(EncryptedHeaderTest.flip(bytes, 31), "secret1"))
        assertEquals(BackupFormat.DecodeResult.WrongPassword, decode(EncryptedHeaderTest.flip(bytes, 60), "secret1"))
        assertEquals(BackupFormat.DecodeResult.WrongPassword, decode(EncryptedHeaderTest.flip(bytes, bytes.size - 1), "secret1"))
        assertEquals(BackupFormat.DecodeResult.Damaged, decode(bytes.copyOf(bytes.size - 5), "secret1"))
        assertEquals(BackupFormat.DecodeResult.Damaged, decode(ByteArray(0), "secret1"))
    }

    @Test
    fun encryptedHeaderRejectsOutOfRangeIterations() {
        val low = BackupFormat.encode(42, payload, "secret1", crypto, BackupFormat.MIN_ITERATIONS)
        low.writeInt(22, BackupFormat.MIN_ITERATIONS - 1)
        assertEquals(BackupFormat.DecodeResult.Damaged, decode(low, "secret1"))

        val high = BackupFormat.encode(42, payload, "secret1", crypto, BackupFormat.MAX_ITERATIONS)
        high.writeInt(22, BackupFormat.MAX_ITERATIONS + 1)
        assertEquals(BackupFormat.DecodeResult.Damaged, decode(high, "secret1"))
    }

    @Test
    fun futureFormatVersionIsTooNewBeforeTheChecksum() {
        val plain = BackupFormat.encode(42, payload, null, crypto)
        plain[4] = 2
        assertEquals(BackupFormat.DecodeResult.TooNew, decode(plain))

        val encrypted = BackupFormat.encode(42, payload, "secret1", crypto)
        encrypted[4] = 2
        assertEquals(BackupFormat.DecodeResult.TooNew, decode(encrypted, "secret1"))

        val zero = BackupFormat.encode(42, payload, null, crypto)
        zero[4] = 0
        assertEquals(BackupFormat.DecodeResult.Damaged, decode(zero))
    }

    @Test
    fun unknownFlagBitIsTooNewNotDamaged() {
        val plain = BackupFormat.encode(42, payload, null, crypto)
        plain[5] = 2
        assertEquals(BackupFormat.DecodeResult.TooNew, decode(plain))

        val other = BackupFormat.encode(42, payload, null, crypto)
        other[5] = 0x80.toByte()
        assertEquals(BackupFormat.DecodeResult.TooNew, decode(other))

        val encrypted = BackupFormat.encode(42, payload, "secret1", crypto)
        encrypted[5] = (BackupFormat.FLAG_ENCRYPTED or 2).toByte()
        assertEquals(BackupFormat.DecodeResult.TooNew, decode(encrypted, "secret1"))
    }

    @Test
    fun tooShortPasswordIsRejectedOnEncode() {
        var failed = false
        try {
            BackupFormat.encode(42, payload, "12345", crypto)
        } catch (_: IllegalArgumentException) {
            failed = true
        }
        assertTrue(failed)
    }

    private fun ByteArray.readLong(at: Int): Long {
        var value = 0L
        for (offset in 0 until 8) {
            value = (value shl 8) or (this[at + offset].toLong() and 0xFF)
        }
        return value
    }

    private fun ByteArray.writeInt(at: Int, value: Int) {
        this[at] = (value ushr 24).toByte()
        this[at + 1] = (value ushr 16).toByte()
        this[at + 2] = (value ushr 8).toByte()
        this[at + 3] = value.toByte()
    }
}

internal object EncryptedHeaderTest {
    fun flip(bytes: ByteArray, at: Int): ByteArray =
        bytes.copyOf().also { it[at] = (it[at].toInt() xor 0x40).toByte() }
}
