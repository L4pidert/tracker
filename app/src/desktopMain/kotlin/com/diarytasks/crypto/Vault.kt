package com.diarytasks.crypto

import com.diarytasks.db.AppDatabase

/**
 * Хранилище мастер-ключа.
 *
 * Двухуровневая схема:
 *  - данные шифруются случайным мастер-ключом (32 байта);
 *  - мастер-ключ обёрнут ключом, выведенным из пароля пользователя (Argon2id),
 *    и отдельно — ключом, выведенным из recovery key.
 *
 * Благодаря этому смена пароля не требует перешифрования данных,
 * а recovery key даёт способ восстановить доступ при забытом пароле.
 *
 * Метаданные хранятся в таблице vault_meta (соли и обёртки — не секреты).
 */
class Vault(private val db: AppDatabase) {

    /** Мастер-ключ живёт только в памяти разблокированной сессии. */
    var masterKey: ByteArray? = null
        private set

    val isUnlocked: Boolean get() = masterKey != null

    val isInitialized: Boolean
        get() = metaGet(KEY_SALT) != null

    /**
     * Первичная настройка: создаёт мастер-ключ, оборачивает его паролем
     * и свежим recovery key. Возвращает recovery key для показа пользователю.
     */
    fun setup(password: CharArray): String {
        require(!isInitialized) { "Хранилище уже инициализировано" }
        val master = Crypto.randomBytes(Crypto.KEY_LEN)

        val (recDisplay, recNormalized) = RecoveryKey.generate()
        wrapWithPassword(master, password)
        wrapWithRecovery(master, recNormalized)
        storeVerifier(master)

        masterKey = master
        return recDisplay
    }

    /** Разблокировка паролем. Возвращает true при успехе. */
    fun unlock(password: CharArray): Boolean {
        val salt = metaGet(KEY_SALT)?.let(Crypto::unb64) ?: return false
        val wrapped = metaGet(KEY_WRAPPED_PWD)?.let(Crypto::unb64) ?: return false
        val master = try {
            Crypto.decrypt(Crypto.argon2id(password, salt), wrapped)
        } catch (e: Exception) {
            return false
        }
        if (!verify(master)) return false
        masterKey = master
        return true
    }

    /** Разблокировка recovery key. При успехе старая парольная обёртка остаётся невалидной
     * для входа, поэтому после этого нужно сразу вызвать [setPassword]. */
    fun unlockWithRecovery(recoveryInput: String): Boolean {
        val salt = metaGet(KEY_REC_SALT)?.let(Crypto::unb64) ?: return false
        val wrapped = metaGet(KEY_WRAPPED_REC)?.let(Crypto::unb64) ?: return false
        val normalized = RecoveryKey.normalize(recoveryInput)
        if (normalized.length != 26) return false
        val master = try {
            Crypto.decrypt(Crypto.argon2id(normalized.toCharArray(), salt), wrapped)
        } catch (e: Exception) {
            return false
        }
        if (!verify(master)) return false
        masterKey = master
        return true
    }

    /** Смена пароля. Требует разблокированного хранилища. */
    fun setPassword(newPassword: CharArray) {
        val master = masterKey ?: error("Хранилище заблокировано")
        wrapWithPassword(master, newPassword)
    }

    /** Генерирует новый recovery key (старый перестаёт работать). Требует разблокировки. */
    fun regenerateRecoveryKey(): String {
        val master = masterKey ?: error("Хранилище заблокировано")
        val (recDisplay, recNormalized) = RecoveryKey.generate()
        wrapWithRecovery(master, recNormalized)
        return recDisplay
    }

    fun lock() {
        masterKey?.fill(0)
        masterKey = null
    }

    // ---- внутреннее ----

    private fun wrapWithPassword(master: ByteArray, password: CharArray) {
        val salt = Crypto.randomBytes(16)
        val kek = Crypto.argon2id(password, salt)
        metaPut(KEY_SALT, Crypto.b64(salt))
        metaPut(KEY_WRAPPED_PWD, Crypto.b64(Crypto.encrypt(kek, master)))
    }

    private fun wrapWithRecovery(master: ByteArray, normalizedRecovery: String) {
        val salt = Crypto.randomBytes(16)
        val kek = Crypto.argon2id(normalizedRecovery.toCharArray(), salt)
        metaPut(KEY_REC_SALT, Crypto.b64(salt))
        metaPut(KEY_WRAPPED_REC, Crypto.b64(Crypto.encrypt(kek, master)))
    }

    /** Шифрует известную константу мастер-ключом, чтобы отличать «неверный пароль» от мусора. */
    private fun storeVerifier(master: ByteArray) {
        metaPut(KEY_VERIFIER, Crypto.b64(Crypto.encrypt(master, VERIFIER_PLAINTEXT)))
    }

    private fun verify(master: ByteArray): Boolean {
        val verifier = metaGet(KEY_VERIFIER)?.let(Crypto::unb64) ?: return false
        return try {
            Crypto.decrypt(master, verifier).contentEquals(VERIFIER_PLAINTEXT)
        } catch (e: Exception) {
            false
        }
    }

    private fun metaGet(key: String): String? =
        db.vaultMetaQueries.metaGet(key).executeAsOneOrNull()

    private fun metaPut(key: String, value: String) =
        db.vaultMetaQueries.metaPut(key, value)

    companion object {
        private const val KEY_SALT = "pwd_salt"
        private const val KEY_WRAPPED_PWD = "wrapped_master_pwd"
        private const val KEY_REC_SALT = "rec_salt"
        private const val KEY_WRAPPED_REC = "wrapped_master_rec"
        private const val KEY_VERIFIER = "verifier"
        private val VERIFIER_PLAINTEXT = "diary-tasks-vault-v1".encodeToByteArray()
    }
}
