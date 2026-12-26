package io.github.guluevruslan.bybb.data.backup

/** Platform cryptography used by the backup format. */
interface BackupCrypto {
    /** Returns [size] random bytes from a cryptographically secure generator. */
    fun randomBytes(size: Int): ByteArray

    /** Derives a 32-byte key with PBKDF2-HMAC-SHA256 from the UTF-8 password. */
    fun deriveKey(password: String, salt: ByteArray, iterations: Int): ByteArray

    /** Encrypts [plain] with AES-256-GCM, returning ciphertext followed by the 128-bit tag. */
    fun encrypt(key: ByteArray, nonce: ByteArray, aad: ByteArray, plain: ByteArray): ByteArray

    /** Decrypts [encrypted] with AES-256-GCM, or returns null when the tag does not match. */
    fun decrypt(key: ByteArray, nonce: ByteArray, aad: ByteArray, encrypted: ByteArray): ByteArray?
}
