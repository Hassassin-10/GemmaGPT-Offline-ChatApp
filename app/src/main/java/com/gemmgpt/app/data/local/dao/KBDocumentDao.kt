package com.gemmgpt.app.data.local.dao

import androidx.room.*
import com.gemmgpt.app.data.local.entity.KBDocumentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface KBDocumentDao {

    @Query("SELECT * FROM kb_documents ORDER BY indexedAt DESC")
    fun getAllDocuments(): Flow<List<KBDocumentEntity>>

    @Query("SELECT * FROM kb_documents WHERE id = :id")
    suspend fun getDocumentById(id: String): KBDocumentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDocument(doc: KBDocumentEntity)

    @Delete
    suspend fun deleteDocument(doc: KBDocumentEntity)

    @Query("DELETE FROM kb_documents WHERE id = :id")
    suspend fun deleteDocumentById(id: String)

    @Query("UPDATE kb_documents SET chunkCount = :count, indexedAt = :indexedAt WHERE id = :id")
    suspend fun updateIndexInfo(id: String, count: Int, indexedAt: Long)
}
