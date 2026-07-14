package com.gemmgpt.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "embeddings",
    foreignKeys = [
        ForeignKey(
            entity = KBDocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["documentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["documentId"])]
)
data class EmbeddingEntity(
    @PrimaryKey val id: String,
    val documentId: String,
    val chunkIndex: Int,
    val chunkText: String,
    val vector: ByteArray // FloatArray serialized as IEEE 754 little-endian ByteArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as EmbeddingEntity
        return id == other.id && vector.contentEquals(other.vector)
    }

    override fun hashCode(): Int = 31 * id.hashCode() + vector.contentHashCode()
}
