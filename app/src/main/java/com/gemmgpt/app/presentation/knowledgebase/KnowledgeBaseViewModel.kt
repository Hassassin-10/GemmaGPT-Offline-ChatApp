package com.gemmgpt.app.presentation.knowledgebase

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.WorkManager
import com.gemmgpt.app.ai.EmbeddingEngine
import com.gemmgpt.app.data.worker.IndexingWorker
import com.gemmgpt.app.domain.model.KBDocument
import com.gemmgpt.app.domain.repository.KBRepository
import com.gemmgpt.app.utils.FileUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

data class KBUiState(
    val documents: List<KBDocument> = emptyList(),
    val indexingDocumentIds: Set<String> = emptySet(),
    val isEmbeddingAvailable: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class KnowledgeBaseViewModel @Inject constructor(
    private val kbRepository: KBRepository,
    private val embeddingEngine: EmbeddingEngine,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _indexingIds = MutableStateFlow<Set<String>>(emptySet())

    val uiState: StateFlow<KBUiState> = combine(
        kbRepository.getAllDocuments(),
        _indexingIds
    ) { docs, indexing ->
        KBUiState(
            documents = docs,
            indexingDocumentIds = indexing,
            isEmbeddingAvailable = embeddingEngine.isModelAvailable()
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = KBUiState()
    )

    fun importDocument(uri: Uri) {
        viewModelScope.launch {
            val filename = FileUtils.getFileName(context, uri)
            val mimeType = FileUtils.getMimeType(context, uri)
            val localPath = FileUtils.copyToInternalStorage(context, uri, filename)
                ?: return@launch

            val doc = KBDocument(
                id = UUID.randomUUID().toString(),
                filename = filename,
                mimeType = mimeType,
                localPath = localPath,
                indexedAt = System.currentTimeMillis()
            )
            kbRepository.addDocument(doc)
            startIndexing(doc)
        }
    }

    fun reIndexDocument(doc: KBDocument) {
        startIndexing(doc)
    }

    fun deleteDocument(doc: KBDocument) {
        viewModelScope.launch {
            WorkManager.getInstance(context).cancelAllWorkByTag(doc.id)
            kbRepository.deleteDocument(doc.id)
        }
    }

    private fun startIndexing(doc: KBDocument) {
        _indexingIds.update { it + doc.id }
        val request = IndexingWorker.buildRequest(doc.id, doc.localPath, doc.mimeType)
        WorkManager.getInstance(context).enqueue(request)

        viewModelScope.launch {
            WorkManager.getInstance(context)
                .getWorkInfosByTagFlow(doc.id)
                .collect { workInfos ->
                    val isRunning = workInfos.any {
                        it.state == androidx.work.WorkInfo.State.RUNNING ||
                        it.state == androidx.work.WorkInfo.State.ENQUEUED
                    }
                    if (!isRunning) {
                        _indexingIds.update { it - doc.id }
                    }
                }
        }
    }
}
