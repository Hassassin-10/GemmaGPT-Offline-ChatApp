package com.gemmgpt.app.domain.repository

import com.gemmgpt.app.domain.model.Embedding
import com.gemmgpt.app.domain.model.KBDocument
import kotlinx.coroutines.flow.Flow

interface KBRepository {
    fun getAllDocuments(): Flow<List<KBDocument>>
    suspend fun getDocumentById(id: String): KBDocument?
    suspend fun addDocument(doc: KBDocument)
    suspend fun deleteDocument(id: String)
    suspend fun updateIndexInfo(id: String, chunkCount: Int)
    suspend fun getAllEmbeddings(): List<Embedding>
    suspend fun saveEmbeddings(embeddings: List<Embedding>)
    suspend fun deleteEmbeddingsForDocument(documentId: String)
}
