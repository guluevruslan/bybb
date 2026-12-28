package io.github.guluevruslan.bybb.data.backup

/**
 * Binary container of a backup file.
 *
 * The format is intentionally simple and platform independent so that the same
 * file can be read on iOS later. All integers are big endian.
 *
 * Header (plain):
 * - 4 bytes: magic ASCII `BYBB`
 * - 1 byte: format version, currently [BACKUP_FORMAT_VERSION] (1)
 * - 1 byte: flags, bit 0 = encrypted, other bits must be zero
 * - 8 bytes: created at, epoch milliseconds (signed Long)
 * - 8 bytes: payload length (signed Long)
 *
 * If the encrypted flag is set, the header continues with:
 * - 4 bytes: PBKDF2-HMAC-SHA256 iterations (signed Int)
 * - 16 bytes: random salt
 * - 12 bytes: random AES-GCM nonce
 *
 * After the header comes the payload: the bytes of a complete SQLite snapshot
 * (made with `VACUUM INTO`).
 * - Without a password the payload is followed by 4 bytes: the CRC32 of all
 *   bytes before it (header and payload), big endian.
 * - With a password the payload is AES-256-GCM ciphertext with a 128-bit tag at
 *   the end. The whole header (including the salt and the nonce) is the
 *   additional authenticated data.
 *
 * The key is PBKDF2-HMAC-SHA256 over the UTF-8 bytes of the password, with the
 * salt from the header, the stored iteration count and a length of 32 bytes.
 * The password is normalized to Unicode Normalization Form C (NFC) through
 * [BackupCrypto.normalizePassword] before the key is derived, so composed and
 * decomposed spellings are the same password. When a file is saved, the
 * password length [MIN_PASSWORD_LENGTH] is checked after normalization. A
 * reader does not check the length: it only derives the key and verifies the
 * tag, and a wrong password is [DecodeResult.WrongPassword].
 * A reader accepts iterations in [BACKUP_MIN_ITERATIONS]..[BACKUP_MAX_ITERATIONS]
 * and rejects anything else as a damaged file.
 */
object BackupFormat {
    const val MAGIC: String = "BYBB"
    const val VERSION: Int = 1
    const val FLAG_ENCRYPTED: Int = 1
    const val DEFAULT_ITERATIONS: Int = 600_000
    const val MIN_ITERATIONS: Int = 100_000
    const val MAX_ITERATIONS: Int = 5_000_000
    const val SALT_SIZE: Int = 16
    const val NONCE_SIZE: Int = 12
    const val TAG_SIZE: Int = 16
    const val MIN_PASSWORD_LENGTH: Int = 6

    const val PLAIN_HEADER_SIZE: Int = 4 + 1 + 1 + 8 + 8
    const val ENCRYPTED_HEADER_SIZE: Int = PLAIN_HEADER_SIZE + 4 + SALT_SIZE + NONCE_SIZE

    /** Result of parsing a backup container. */
    sealed interface DecodeResult {
        data class Decoded(val createdAt: Long, val payload: ByteArray) : DecodeResult
        data object NeedsPassword : DecodeResult
        data object WrongPassword : DecodeResult
        data object Damaged : DecodeResult
        data object TooNew : DecodeResult
    }

    /**
     * Wraps a SQLite snapshot into the container. A null password leaves the
     * payload plain and adds a CRC32; a non-null password encrypts it with
     * AES-256-GCM using a fresh random salt and nonce.
     */
    fun encode(
        createdAt: Long,
        payload: ByteArray,
        password: String?,
        crypto: BackupCrypto,
        iterations: Int = DEFAULT_ITERATIONS,
    ): ByteArray {
        if (password == null) {
            val header = plainHeader(createdAt, payload.size.toLong())
            val result = ByteArray(header.size + payload.size + 4)
            header.copyInto(result, 0)
            payload.copyInto(result, header.size)
            result.putInt(result.size - 4, crc32(result, 0, result.size - 4))
            return result
        }
        val normalizedPassword = crypto.normalizePassword(password)
        require(normalizedPassword.length >= MIN_PASSWORD_LENGTH) {
            "The password must be at least $MIN_PASSWORD_LENGTH characters"
        }
        require(iterations in MIN_ITERATIONS..MAX_ITERATIONS) {
            "Iterations must be in $MIN_ITERATIONS..$MAX_ITERATIONS, was $iterations"
        }
        val salt = crypto.randomBytes(SALT_SIZE)
        val nonce = crypto.randomBytes(NONCE_SIZE)
        val encryptedLength = payload.size.toLong() + TAG_SIZE
        val header = encryptedHeader(createdAt, encryptedLength, iterations, salt, nonce)
        val key = crypto.deriveKey(normalizedPassword, salt, iterations)
        val encrypted = crypto.encrypt(key, nonce, header, payload)
        require(encrypted.size.toLong() == encryptedLength) {
            "AES-GCM payload must be $encryptedLength bytes, was ${encrypted.size}"
        }
        val result = ByteArray(header.size + encrypted.size)
        header.copyInto(result, 0)
        encrypted.copyInto(result, header.size)
        return result
    }

    /**
     * Parses and verifies the container. A higher format version is reported as
     * [DecodeResult.TooNew] before the rest of the header is interpreted. An
     * encrypted file without a password is [DecodeResult.NeedsPassword];
     * a failed authentication (wrong password or changed bytes) is
     * [DecodeResult.WrongPassword].
     */
    fun decode(
        bytes: ByteArray,
        password: String?,
        crypto: BackupCrypto,
    ): DecodeResult {
        if (bytes.size < PLAIN_HEADER_SIZE) return DecodeResult.Damaged
        if (!hasMagic(bytes)) return DecodeResult.Damaged
        val version = bytes[4].toInt() and 0xFF
        if (version > VERSION) return DecodeResult.TooNew
        if (version != VERSION) return DecodeResult.Damaged
        val flags = bytes[5].toInt() and 0xFF
        if ((flags and FLAG_ENCRYPTED.inv()) != 0) return DecodeResult.TooNew
        val encrypted = (flags and FLAG_ENCRYPTED) != 0
        val createdAt = bytes.getLong(6)
        val payloadLength = bytes.getLong(14)
        if (payloadLength < 0) return DecodeResult.Damaged

        if (!encrypted) {
            if (PLAIN_HEADER_SIZE.toLong() + payloadLength + 4 != bytes.size.toLong()) {
                return DecodeResult.Damaged
            }
            if (crc32(bytes, 0, bytes.size - 4) != bytes.getInt(bytes.size - 4)) {
                return DecodeResult.Damaged
            }
            val end = PLAIN_HEADER_SIZE + payloadLength.toInt()
            return DecodeResult.Decoded(createdAt, bytes.copyOfRange(PLAIN_HEADER_SIZE, end))
        }

        if (bytes.size < ENCRYPTED_HEADER_SIZE) return DecodeResult.Damaged
        if (payloadLength < TAG_SIZE) return DecodeResult.Damaged
        val iterations = bytes.getInt(22)
        if (iterations !in MIN_ITERATIONS..MAX_ITERATIONS) return DecodeResult.Damaged
        if (ENCRYPTED_HEADER_SIZE.toLong() + payloadLength != bytes.size.toLong()) {
            return DecodeResult.Damaged
        }
        if (password == null) return DecodeResult.NeedsPassword
        val saltStart = PLAIN_HEADER_SIZE + 4
        val nonceStart = saltStart + SALT_SIZE
        val salt = bytes.copyOfRange(saltStart, nonceStart)
        val nonce = bytes.copyOfRange(nonceStart, ENCRYPTED_HEADER_SIZE)
        val aad = bytes.copyOfRange(0, ENCRYPTED_HEADER_SIZE)
        val encryptedPayload = bytes.copyOfRange(ENCRYPTED_HEADER_SIZE, bytes.size)
        val key = crypto.deriveKey(crypto.normalizePassword(password), salt, iterations)
        val decrypted = try {
            crypto.decrypt(key, nonce, aad, encryptedPayload)
        } catch (_: Exception) {
            null
        } ?: return DecodeResult.WrongPassword
        return DecodeResult.Decoded(createdAt, decrypted)
    }

    private fun plainHeader(createdAt: Long, payloadLength: Long): ByteArray =
        ByteArray(PLAIN_HEADER_SIZE).also { header ->
            header.putMagic()
            header[4] = VERSION.toByte()
            header[5] = 0
            header.putLong(6, createdAt)
            header.putLong(14, payloadLength)
        }

    private fun encryptedHeader(
        createdAt: Long,
        payloadLength: Long,
        iterations: Int,
        salt: ByteArray,
        nonce: ByteArray,
    ): ByteArray = ByteArray(ENCRYPTED_HEADER_SIZE).also { header ->
        header.putMagic()
        header[4] = VERSION.toByte()
        header[5] = FLAG_ENCRYPTED.toByte()
        header.putLong(6, createdAt)
        header.putLong(14, payloadLength)
        header.putInt(22, iterations)
        salt.copyInto(header, PLAIN_HEADER_SIZE + 4)
        nonce.copyInto(header, PLAIN_HEADER_SIZE + 4 + SALT_SIZE)
    }

    private fun hasMagic(bytes: ByteArray): Boolean =
        bytes[0] == 'B'.code.toByte() &&
            bytes[1] == 'Y'.code.toByte() &&
            bytes[2] == 'B'.code.toByte() &&
            bytes[3] == 'B'.code.toByte()

    private fun ByteArray.putMagic() {
        this[0] = 'B'.code.toByte()
        this[1] = 'Y'.code.toByte()
        this[2] = 'B'.code.toByte()
        this[3] = 'B'.code.toByte()
    }

    private fun ByteArray.putInt(at: Int, value: Int) {
        this[at] = (value ushr 24).toByte()
        this[at + 1] = (value ushr 16).toByte()
        this[at + 2] = (value ushr 8).toByte()
        this[at + 3] = value.toByte()
    }

    private fun ByteArray.getInt(at: Int): Int =
        ((this[at].toInt() and 0xFF) shl 24) or
            ((this[at + 1].toInt() and 0xFF) shl 16) or
            ((this[at + 2].toInt() and 0xFF) shl 8) or
            (this[at + 3].toInt() and 0xFF)

    private fun ByteArray.putLong(at: Int, value: Long) {
        putInt(at, (value ushr 32).toInt())
        putInt(at + 4, value.toInt())
    }

    private fun ByteArray.getLong(at: Int): Long =
        (getInt(at).toLong() shl 32) or (getInt(at + 4).toLong() and 0xFFFFFFFFL)

    private val CRC32_TABLE = IntArray(256) { index ->
        var value = index
        repeat(8) {
            value = if ((value and 1) != 0) {
                (value ushr 1) xor 0xEDB88320.toInt()
            } else {
                value ushr 1
            }
        }
        value
    }

    private fun crc32(bytes: ByteArray, from: Int, to: Int): Int {
        var crc = -1
        for (index in from until to) {
            crc = CRC32_TABLE[(crc xor bytes[index].toInt()) and 0xFF] xor (crc ushr 8)
        }
        return crc.inv()
    }
}
