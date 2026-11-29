package com.diarytasks.crypto

/**
 * Ключ восстановления: 128 бит энтропии, отображается как base32-строка
 * в группах по 4 символа, например: ABCD-EFGH-IJKL-MNOP-QRST-UVWX-YZ.
 *
 * Нормализованная строка (без дефисов, в верхнем регистре) используется
 * как вход для Argon2id при обёртке мастер-ключа.
 */
object RecoveryKey {
    private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567" // RFC 4648 base32 без паддинга

    /** Возвращает (строка для показа пользователю, нормализованная строка для KDF). */
    fun generate(): Pair<String, String> {
        val raw = Crypto.randomBytes(16)
        val normalized = base32NoPadding(raw)
        return format(normalized) to normalized
    }

    /** Убирает дефисы/пробелы и приводит к верхнему регистру. */
    fun normalize(input: String): String =
        input.uppercase().filter { it in ALPHABET }

    fun format(normalized: String): String =
        normalized.chunked(4).joinToString("-")

    fun isValid(input: String): Boolean = normalize(input).length == 26

    private fun base32NoPadding(data: ByteArray): String {
        val sb = StringBuilder()
        var buffer = 0
        var bitsLeft = 0
        for (byte in data) {
            buffer = (buffer shl 8) or (byte.toInt() and 0xFF)
            bitsLeft += 8
            while (bitsLeft >= 5) {
                val index = (buffer shr (bitsLeft - 5)) and 0x1F
                bitsLeft -= 5
                sb.append(ALPHABET[index])
            }
        }
        if (bitsLeft > 0) {
            val index = (buffer shl (5 - bitsLeft)) and 0x1F
            sb.append(ALPHABET[index])
        }
        return sb.toString()
    }
}
