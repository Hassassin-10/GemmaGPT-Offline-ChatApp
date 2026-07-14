package com.gemmgpt.app.data.worker

import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.hilt.work.HiltWorker
import androidx.work.*
import com.gemmgpt.app.GemmaApplication
import com.gemmgpt.app.R
import com.gemmgpt.app.ai.EmbeddingEngine
import com.gemmgpt.app.domain.model.Embedding
import com.gemmgpt.app.domain.repository.KBRepository
import com.gemmgpt.app.rag.Chunker
import com.gemmgpt.app.utils.FileUtils
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import java.util.UUID
import javax.inject.Inject

@HiltWorker
class IndexingWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val kbRepository: KBRepository,
    private val embeddingEngine: EmbeddingEngine,
    private val chunker: Chunker
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        val documentId = inputData.getString(KEY_DOCUMENT_ID) ?: return Result.failure()
        val localPath = inputData.getString(KEY_LOCAL_PATH) ?: return Result.failure()
        val mimeType = inputData.getString(KEY_MIME_TYPE) ?: "text/plain"

        showNotification(documentId, "Starting indexing…")

        return try {
            // 1. Read document text
            val text = FileUtils.extractText(applicationContext, localPath, mimeType)
                ?: return Result.failure(
                    workDataOf("error" to "Cannot extract text from file")
                )

            // 2. Delete old embeddings
            kbRepository.deleteEmbeddingsForDocument(documentId)

            // 3. Chunk the text
            val chunks = chunker.chunk(text)
            showNotification(documentId, "Embedding ${chunks.size} chunks…")

            // 4. Embed each chunk and save
            val embeddings = chunks.mapIndexed { index, chunkText ->
                setProgress(workDataOf(PROGRESS_KEY to (index * 100) / chunks.size))
                val vector = embeddingEngine.embed(chunkText)
                Embedding(
                    id = UUID.randomUUID().toString(),
                    documentId = documentId,
                    chunkIndex = index,
                    chunkText = chunkText,
                    vector = vector
                )
            }

            kbRepository.saveEmbeddings(embeddings)
            kbRepository.updateIndexInfo(documentId, chunks.size)

            dismissNotification(documentId)
            Result.success(workDataOf("chunk_count" to chunks.size))
        } catch (e: Exception) {
            dismissNotification(documentId)
            Result.failure(workDataOf("error" to e.message))
        }
    }

    private fun showNotification(documentId: String, message: String) {
        val notification = NotificationCompat.Builder(
            applicationContext,
            GemmaApplication.CHANNEL_INDEXING
        )
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(applicationContext.getString(R.string.indexing))
            .setContentText(message)
            .setOngoing(true)
            .build()

        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        manager.notify(documentId.hashCode(), notification)
    }

    private fun dismissNotification(documentId: String) {
        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        manager.cancel(documentId.hashCode())
    }

    companion object {
        const val KEY_DOCUMENT_ID = "document_id"
        const val KEY_LOCAL_PATH = "local_path"
        const val KEY_MIME_TYPE = "mime_type"
        const val PROGRESS_KEY = "progress"

        fun buildRequest(documentId: String, localPath: String, mimeType: String): OneTimeWorkRequest =
            OneTimeWorkRequestBuilder<IndexingWorker>()
                .setInputData(
                    workDataOf(
                        KEY_DOCUMENT_ID to documentId,
                        KEY_LOCAL_PATH to localPath,
                        KEY_MIME_TYPE to mimeType
                    )
                )
                .setConstraints(
                    Constraints.Builder()
                        .setRequiresBatteryNotLow(false)
                        .build()
                )
                .addTag(documentId)
                .build()
    }
}

// Factory for Hilt-assisted worker injection
class IndexingWorkerFactory @Inject constructor(
    private val kbRepository: KBRepository,
    private val embeddingEngine: EmbeddingEngine,
    private val chunker: Chunker
) : WorkerFactory() {
    override fun createWorker(
        appContext: Context,
        workerClassName: String,
        workerParameters: WorkerParameters
    ): ListenableWorker? {
        return if (workerClassName == IndexingWorker::class.java.name) {
            IndexingWorker(appContext, workerParameters, kbRepository, embeddingEngine, chunker)
        } else null
    }
}
