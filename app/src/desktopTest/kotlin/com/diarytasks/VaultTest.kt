package com.diarytasks

import com.diarytasks.crypto.Vault
import com.diarytasks.data.DatabaseFactory
import com.diarytasks.data.DiaryRepository
import com.diarytasks.data.TaskRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class VaultTest {

    @Test
    fun `setup then unlock with correct password`() {
        val vault = Vault(DatabaseFactory.createInMemory())
        assertFalse(vault.isInitialized)

        val recoveryKey = vault.setup("секретный-пароль".toCharArray())
        assertTrue(vault.isInitialized)
        assertTrue(vault.isUnlocked)
        assertTrue(recoveryKey.isNotBlank())

        vault.lock()
        assertFalse(vault.isUnlocked)

        assertTrue(VaultUnlock.unlock(vault, "секретный-пароль"))
        assertNotNull(vault.masterKey)
    }

    @Test
    fun `unlock with wrong password fails`() {
        val vault = Vault(DatabaseFactory.createInMemory())
        vault.setup("правильный".toCharArray())
        vault.lock()
        assertFalse(VaultUnlock.unlock(vault, "неправильный"))
        assertFalse(vault.isUnlocked)
    }

    @Test
    fun `recovery key unlocks and new password replaces old`() {
        val vault = Vault(DatabaseFactory.createInMemory())
        val recoveryKey = vault.setup("старый-пароль".toCharArray())
        vault.lock()

        assertFalse(VaultUnlock.unlock(vault, "старый-пароль-неверен"))
        assertTrue(vault.unlockWithRecovery(recoveryKey))

        // Старый пароль должен продолжать работать до смены? Нет — мы не трогали обёртку,
        // поэтому проверяем: после установки нового пароля вход идёт именно по нему.
        vault.setPassword("новый-пароль".toCharArray())
        vault.lock()
        assertTrue(VaultUnlock.unlock(vault, "новый-пароль"))
    }

    @Test
    fun `regenerated recovery key works, old one does not`() {
        val vault = Vault(DatabaseFactory.createInMemory())
        val oldKey = vault.setup("пароль".toCharArray())
        val newKey = vault.regenerateRecoveryKey()
        vault.lock()

        assertFalse(vault.unlockWithRecovery(oldKey))
        assertTrue(vault.unlockWithRecovery(newKey))
    }

    @Test
    fun `repository roundtrip through encryption`() {
        val db = DatabaseFactory.createInMemory()
        val vault = Vault(db)
        vault.setup("пароль".toCharArray())
        val key = vault.masterKey!!

        val diary = DiaryRepository(db, key)
        val id = diary.save(null, "Первая запись", "Сегодня был хороший день")
        val entries = diary.list()
        assertEquals(1, entries.size)
        assertEquals("Первая запись", entries[0].payload.title)
        assertEquals("Сегодня был хороший день", entries[0].payload.text)

        diary.save(id, "Первая запись (ред.)", "Обновлённый текст")
        assertEquals("Первая запись (ред.)", diary.list()[0].payload.title)

        diary.softDelete(id)
        assertTrue(diary.list().isEmpty())

        val tasks = TaskRepository(db, key)
        val taskId = tasks.create("Купить молоко", "И хлеб")
        assertEquals(1, tasks.list().size)
        tasks.setDone(tasks.list().first(), true)
        assertTrue(tasks.list().first().payload.done)
        tasks.softDelete(taskId)
        assertTrue(tasks.list().isEmpty())
    }
}

private object VaultUnlock {
    fun unlock(vault: Vault, password: String) = vault.unlock(password.toCharArray())
}
