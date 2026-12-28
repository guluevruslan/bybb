package io.github.guluevruslan.bybb.data.backup

import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.text.Normalizer
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** [BackupCrypto] built on `javax.crypto` and `java.security`. */
class JcaBackupCrypto : BackupCrypto {
    private val random = SecureRandom()

    override fun randomBytes(size: Int): ByteArray =
        ByteArray(size).also { random.nextBytes(it) }

    override fun normalizePassword(password: String): String =
        Normalizer.normalize(password, Normalizer.Form.NFC)

    override fun deriveKey(password: String, salt: ByteArray, iterations: Int): ByteArray {
        val normalized = normalizePassword(password)
        val spec = PBEKeySpec(normalized.toCharArray(), salt, iterations, KEY_BITS)
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .encoded
        } finally {
            spec.clearPassword()
        }
    }

    override fun encrypt(
        key: ByteArray,
        nonce: ByteArray,
        aad: ByteArray,
        plain: ByteArray,
    ): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_BITS, nonce))
        cipher.updateAAD(aad)
        return cipher.doFinal(plain)
    }

    override fun decrypt(
        key: ByteArray,
        nonce: ByteArray,
        aad: ByteArray,
        encrypted: ByteArray,
    ): ByteArray? = try {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_BITS, nonce))
        cipher.updateAAD(aad)
        cipher.doFinal(encrypted)
    } catch (_: GeneralSecurityException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

    private companion object {
        const val KEY_BITS = 256
        const val TAG_BITS = 128
    }
}
