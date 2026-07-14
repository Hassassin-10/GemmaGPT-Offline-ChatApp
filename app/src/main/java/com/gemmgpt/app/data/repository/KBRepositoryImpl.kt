package com.gemmgpt.app.data.repository

import com.gemmgpt.app.data.local.dao.EmbeddingDao
import com.gemmgpt.app.data.local.dao.KBDocumentDao
import com.gemmgpt.app.data.local.entity.EmbeddingEntity
import com.gemmgpt.app.data.local.entity.KBDocumentEntity
import com.gemmgpt.app.data.local.converter.TypeConverters
import com.gemmgpt.app.domain.model.Embedding
import com.gemmgpt.app.domain.model.KBDocument
import com.gemmgpt.app.domain.repository.KBRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class KBRepositoryImpl @Inject constructor(
    private val kbDocumentDao: KBDocumentDao,
    private val embeddingDao: EmbeddingDao
) : KBRepository {

    private val converters = TypeConverters()

    override fun getAllDocuments(): Flow<List<KBDocument>> =
        kbDocumentDao.getAllDocuments().map { it.map(KBDocumentEntity::toDomain) }

    override suspend fun getDocumentById(id: String): KBDocument? =
        kbDocumentDao.getDocumentById(id)?.toDomain()

    override suspend fun addDocument(doc: KBDocument) =
        kbDocumentDao.insertDocument(doc.toEntity())

    override suspend fun deleteDocument(id: String) =
        kbDocumentDao.deleteDocumentById(id)

    override suspend fun updateIndexInfo(id: String, chunkCount: Int) =
        kbDocumentDao.updateIndexInfo(id, chunkCount, System.currentTimeMillis())

    override suspend fun getAllEmbeddings(): List<Embedding> =
        embeddingDao.getAllEmbeddings().map { entity ->
            Embedding(
                id = entity.id,
                documentId = entity.documentId,
                chunkIndex = entity.chunkIndex,
                chunkText = entity.chunkText,
                vector = converters.byteArrayToFloatArray(entity.vector)
            )
        }

    override suspend fun saveEmbeddings(embeddings: List<Embedding>) {
        val entities = embeddings.map { emb ->
            EmbeddingEntity(
                id = emb.id,
                documentId = emb.documentId,
                chunkIndex = emb.chunkIndex,
                chunkText = emb.chunkText,
                vector = converters.floatArrayToByteArray(emb.vector)
            )
        }
        embeddingDao.insertEmbeddings(entities)
    }

    override suspend fun deleteEmbeddingsForDocument(documentId: String) =
        embeddingDao.deleteEmbeddingsForDocument(documentId)
}

fun KBDocumentEntity.toDomain() = KBDocument(id, filename, mimeType, localPath, indexedAt, chunkCount)
fun KBDocument.toEntity() = KBDocumentEntity(id, filename, mimeType, localPath, indexedAt, chunkCount)
