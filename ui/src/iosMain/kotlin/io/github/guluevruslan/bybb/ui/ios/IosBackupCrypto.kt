package io.github.guluevruslan.bybb.ui.ios

import io.github.guluevruslan.bybb.data.backup.BackupCrypto
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.reinterpret
import kotlinx.cinterop.usePinned
import platform.CoreCrypto.CCKeyDerivationPBKDF
import platform.CoreCrypto.kCCPBKDF2
import platform.CoreCrypto.kCCPRFHmacAlgSHA256
import platform.CoreCrypto.kCCSuccess
import platform.Foundation.NSData
import platform.Foundation.NSString
import platform.Foundation.create
import platform.Foundation.precomposedStringWithCanonicalMapping
import platform.Security.SecRandomCopyBytes
import platform.Security.errSecSuccess
import platform.Security.kSecRandomDefault
import platform.posix.memcpy

/**
 * AES-256-GCM of CryptoKit. CryptoKit has no interface for Kotlin, so the Swift shell
 * implements it. The encrypted data is the ciphertext followed by the tag of 16 bytes.
 */
interface IosCipher {
    /** Returns the encrypted [plain], or null when the key or the nonce has a wrong size. */
    fun seal(plain: NSData, key: NSData, nonce: NSData, header: NSData): NSData?

    /** Returns the decrypted data, or null when the tag does not match. */
    fun open(encrypted: NSData, key: NSData, nonce: NSData, header: NSData): NSData?
}

/** [BackupCrypto] on iOS: the same format as on Android, so the files open on both. */
@OptIn(ExperimentalForeignApi::class)
internal class IosBackupCrypto(private val cipher: IosCipher) : BackupCrypto {
    override fun randomBytes(size: Int): ByteArray {
        val bytes = ByteArray(size)
        if (size == 0) return bytes
        val status = bytes.usePinned { pinned ->
            SecRandomCopyBytes(kSecRandomDefault, size.convert(), pinned.addressOf(0))
        }
        check(status == errSecSuccess) { "No random bytes: $status" }
        return bytes
    }

    @Suppress("CAST_NEVER_SUCCEEDS")
    override fun normalizePassword(password: String): String =
        (password as NSString).precomposedStringWithCanonicalMapping

    override fun deriveKey(password: String, salt: ByteArray, iterations: Int): ByteArray {
        val normalized = normalizePassword(password)
        val key = ByteArray(KEY_SIZE)
        val status = key.usePinned { keyPin ->
            salt.usePinned { saltPin ->
                CCKeyDerivationPBKDF(
                    algorithm = kCCPBKDF2,
                    password = normalized,
                    passwordLen = normalized.encodeToByteArray().size.convert(),
                    salt = saltPin.addressOf(0).reinterpret(),
                    saltLen = salt.size.convert(),
                    prf = kCCPRFHmacAlgSHA256,
                    rounds = iterations.convert(),
                    derivedKey = keyPin.addressOf(0).reinterpret(),
                    derivedKeyLen = KEY_SIZE.convert(),
                )
            }
        }
        check(status == kCCSuccess) { "No key from the password: $status" }
        return key
    }

    override fun encrypt(
        key: ByteArray,
        nonce: ByteArray,
        aad: ByteArray,
        plain: ByteArray,
    ): ByteArray = checkNotNull(
        cipher.seal(plain.toData(), key.toData(), nonce.toData(), aad.toData()),
    ) { "The backup could not be encrypted" }.toBytes()

    override fun decrypt(
        key: ByteArray,
        nonce: ByteArray,
        aad: ByteArray,
        encrypted: ByteArray,
    ): ByteArray? =
        cipher.open(encrypted.toData(), key.toData(), nonce.toData(), aad.toData())?.toBytes()

    private companion object {
        const val KEY_SIZE = 32
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun ByteArray.toData(): NSData {
    if (isEmpty()) return NSData()
    return usePinned { pinned -> NSData.create(bytes = pinned.addressOf(0), length = size.convert()) }
}

@OptIn(ExperimentalForeignApi::class)
private fun NSData.toBytes(): ByteArray {
    val result = ByteArray(length.toInt())
    if (result.isNotEmpty()) {
        result.usePinned { pinned -> memcpy(pinned.addressOf(0), bytes, length) }
    }
    return result
}
