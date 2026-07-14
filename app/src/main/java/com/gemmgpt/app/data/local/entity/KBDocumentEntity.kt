package com.gemmgpt.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "kb_documents")
data class KBDocumentEntity(
    @PrimaryKey val id: String,
    val filename: String,
    val mimeType: String,
    val localPath: String,
    val indexedAt: Long,
    val chunkCount: Int = 0
)
