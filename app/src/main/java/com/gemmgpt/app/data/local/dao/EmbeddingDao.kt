package com.gemmgpt.app.data.local.dao

import androidx.room.*
import com.gemmgpt.app.data.local.entity.EmbeddingEntity

@Dao
interface EmbeddingDao {

    @Query("SELECT * FROM embeddings WHERE documentId = :documentId ORDER BY chunkIndex ASC")
    suspend fun getEmbeddingsForDocument(documentId: String): List<EmbeddingEntity>

    @Query("SELECT * FROM embeddings")
    suspend fun getAllEmbeddings(): List<EmbeddingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEmbeddings(embeddings: List<EmbeddingEntity>)

    @Query("DELETE FROM embeddings WHERE documentId = :documentId")
    suspend fun deleteEmbeddingsForDocument(documentId: String)

    @Query("SELECT COUNT(*) FROM embeddings WHERE documentId = :documentId")
    suspend fun getEmbeddingCount(documentId: String): Int
}
