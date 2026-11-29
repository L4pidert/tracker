package com.diarytasks.data

import kotlinx.serialization.Serializable

/** Содержимое записи дневника — целиком уходит в зашифрованный блоб. */
@Serializable
data class EntryPayload(
    val title: String,
    val text: String,
    val createdAt: Long
)

/** Содержимое задачи — целиком уходит в зашифрованный блоб. */
@Serializable
data class TaskPayload(
    val title: String,
    val note: String,
    val done: Boolean,
    val createdAt: Long
)

/** Расшифрованная запись дневника для UI. */
data class DiaryEntry(
    val id: String,
    val updatedAt: Long,
    val payload: EntryPayload
)

/** Расшифрованная задача для UI. */
data class TaskItem(
    val id: String,
    val updatedAt: Long,
    val payload: TaskPayload
)
