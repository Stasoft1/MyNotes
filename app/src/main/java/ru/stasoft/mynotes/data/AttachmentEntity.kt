package ru.stasoft.mynotes.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import androidx.room.Index

@Entity(tableName = "attachments", indices = [Index("noteId")])
data class AttachmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val noteId: Long,
    val fileName: String,
    val storageName: String,
    val mimeType: String,
    val size: Long,
    val createdAt: Long,
)
