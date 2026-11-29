package com.diarytasks.crypto

import org.bouncycastle.crypto.generators.Argon2BytesGenerator
import org.bouncycastle.crypto.params.Argon2Parameters
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Низкоуровневые криптопримитивы.
 *
 * Формат зашифрованного блоба: nonce (12 байт) || ciphertext || GCM-тег (16 байт).
 * Ключи выводятся из пароля через Argon2id.
 */
object Crypto {
    private val random = SecureRandom()

    const val KEY_LEN = 32
    const val NONCE_LEN = 12

    // Параметры Argon2id — баланс между стойкостью и скоростью разблокировки (~0.2 c на десктопе)
    const val ARGON_MEM_KB = 32768
    const val ARGON_ITERATIONS = 3
    const val ARGON_PARALLELISM = 1

    fun randomBytes(n: Int): ByteArray = ByteArray(n).also { random.nextBytes(it) }

    fun argon2id(
        secret: CharArray,
        salt: ByteArray,
        memKb: Int = ARGON_MEM_KB,
        iterations: Int = ARGON_ITERATIONS,
        parallelism: Int = ARGON_PARALLELISM
    ): ByteArray {
        val params = Argon2Parameters.Builder(Argon2Parameters.ARGON2_id)
            .withVersion(Argon2Parameters.ARGON2_VERSION_13)
            .withSalt(salt)
            .withMemoryAsKB(memKb)
            .withIterations(iterations)
            .withParallelism(parallelism)
            .build()
        val generator = Argon2BytesGenerator()
        generator.init(params)
        val out = ByteArray(KEY_LEN)
        generator.generateBytes(secret, out)
        return out
    }

    /** Шифрует plaintext ключом AES-256-GCM. Возвращает nonce || ciphertext || tag. */
    fun encrypt(key: ByteArray, plaintext: ByteArray, aad: ByteArray? = null): ByteArray {
        val nonce = randomBytes(NONCE_LEN)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, nonce))
        aad?.let { cipher.updateAAD(it) }
        val ciphertext = cipher.doFinal(plaintext)
        return nonce + ciphertext
    }

    /** Расшифровывает блоб, созданный [encrypt]. Бросает исключение при неверном ключе. */
    fun decrypt(key: ByteArray, blob: ByteArray, aad: ByteArray? = null): ByteArray {
        require(blob.size > NONCE_LEN) { "Блоб слишком короткий" }
        val nonce = blob.copyOfRange(0, NONCE_LEN)
        val ciphertext = blob.copyOfRange(NONCE_LEN, blob.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(128, nonce))
        aad?.let { cipher.updateAAD(it) }
        return cipher.doFinal(ciphertext)
    }

    fun b64(bytes: ByteArray): String = Base64.getEncoder().encodeToString(bytes)

    fun unb64(text: String): ByteArray = Base64.getDecoder().decode(text)
}
