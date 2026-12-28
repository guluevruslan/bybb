package io.github.guluevruslan.bybb.data.backup

/**
 * Platform cryptography used by the backup format.
 *
 * Passwords follow the Unicode Normalization Form C (NFC) rule that is part of
 * the backup format: before a key is derived the password is normalized to NFC,
 * so that composed and decomposed forms of the same text open the same file and
 * have the same length.
 */
interface BackupCrypto {
    /** Returns [size] random bytes from a cryptographically secure generator. */
    fun randomBytes(size: Int): ByteArray

    /**
     * Returns [password] in Unicode Normalization Form C. A platform without a
     * normalizer returns the password unchanged; JVM and Android use
     * `java.text.Normalizer` with [Normalizer.Form.NFC].
     */
    fun normalizePassword(password: String): String = password

    /** Derives a 32-byte key with PBKDF2-HMAC-SHA256 from the UTF-8 NFC password. */
    fun deriveKey(password: String, salt: ByteArray, iterations: Int): ByteArray

    /** Encrypts [plain] with AES-256-GCM, returning ciphertext followed by the 128-bit tag. */
    fun encrypt(key: ByteArray, nonce: ByteArray, aad: ByteArray, plain: ByteArray): ByteArray

    /** Decrypts [encrypted] with AES-256-GCM, or returns null when the tag does not match. */
    fun decrypt(key: ByteArray, nonce: ByteArray, aad: ByteArray, encrypted: ByteArray): ByteArray?
}
