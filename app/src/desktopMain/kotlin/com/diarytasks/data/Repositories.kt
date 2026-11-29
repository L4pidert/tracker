package com.diarytasks.data

import com.diarytasks.crypto.Crypto
import com.diarytasks.db.AppDatabase
import kotlinx.serialization.json.Json
import java.util.UUID

/**
 * Репозитории работают только с расшифрованными данными и требуют мастер-ключ
 * разблокированной сессии. В SQLite попадают только зашифрованные блобы.
 */
private val json = Json { ignoreUnknownKeys = true }

class DiaryRepository(
    private val db: AppDatabase,
    private val masterKey: ByteArray
) {
    fun list(): List<DiaryEntry> =
        db.entriesQueries.selectActiveEntries().executeAsList().map { row ->
            DiaryEntry(
                id = row.id,
                updatedAt = row.updated_at,
                payload = json.decodeFromString(
                    EntryPayload.serializer(),
                    Crypto.decrypt(masterKey, row.blob, aad = aad(row.id)).decodeToString()
                )
            )
        }

    /** Создаёт новую запись (id == null) или обновляет существующую. Возвращает id. */
    fun save(id: String?, title: String, text: String): String {
        val now = System.currentTimeMillis()
        val entryId = id ?: UUID.randomUUID().toString()
        val createdAt = if (id == null) now else {
            list().firstOrNull { it.id == id }?.payload?.createdAt ?: now
        }
        val blob = Crypto.encrypt(
            masterKey,
            json.encodeToString(EntryPayload.serializer(), EntryPayload(title, text, createdAt)).encodeToByteArray(),
            aad = aad(entryId)
        )
        db.entriesQueries.insertEntry(entryId, now, blob)
        return entryId
    }

    fun softDelete(id: String) =
        db.entriesQueries.softDeleteEntry(System.currentTimeMillis(), id)

    private fun aad(id: String) = "entry:$id".encodeToByteArray()
}

class TaskRepository(
    private val db: AppDatabase,
    private val masterKey: ByteArray
) {
    fun list(): List<TaskItem> =
        db.tasksQueries.selectActiveTasks().executeAsList().map { row ->
            TaskItem(
                id = row.id,
                updatedAt = row.updated_at,
                payload = json.decodeFromString(
                    TaskPayload.serializer(),
                    Crypto.decrypt(masterKey, row.blob, aad = aad(row.id)).decodeToString()
                )
            )
        }.sortedWith(compareBy({ it.payload.done }, { -it.updatedAt }))

    fun create(title: String, note: String = ""): String {
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        write(id, TaskPayload(title = title, note = note, done = false, createdAt = now), now)
        return id
    }

    fun update(item: TaskItem, title: String, note: String, done: Boolean) {
        write(item.id, item.payload.copy(title = title, note = note, done = done), System.currentTimeMillis())
    }

    fun setDone(item: TaskItem, done: Boolean) =
        update(item, item.payload.title, item.payload.note, done)

    fun softDelete(id: String) =
        db.tasksQueries.softDeleteTask(System.currentTimeMillis(), id)

    private fun write(id: String, payload: TaskPayload, updatedAt: Long) {
        val blob = Crypto.encrypt(
            masterKey,
            json.encodeToString(TaskPayload.serializer(), payload).encodeToByteArray(),
            aad = aad(id)
        )
        db.tasksQueries.insertTask(id, updatedAt, blob)
    }

    private fun aad(id: String) = "task:$id".encodeToByteArray()
}
