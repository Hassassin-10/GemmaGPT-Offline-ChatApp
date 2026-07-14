package com.gemmgpt.app.presentation.modelmanager

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gemmgpt.app.ai.GemmaEngine
import com.gemmgpt.app.domain.repository.SettingsRepository
import com.gemmgpt.app.utils.FileUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ModelManagerUiState(
    val modelPath: String = "",
    val modelName: String = "",
    val fileSizeFormatted: String = "",
    val estimatedRam: String = "",
    val isLoaded: Boolean = false,
    val isLoading: Boolean = false,
    val error: String? = null,
    val successMessage: String? = null
)

@HiltViewModel
class ModelManagerViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val gemmaEngine: GemmaEngine,
    @ApplicationContext private val context: Context
) : ViewModel() {

    private val _uiState = MutableStateFlow(ModelManagerUiState())
    val uiState: StateFlow<ModelManagerUiState> = _uiState.asStateFlow()

    init {
        loadCurrentModel()
    }

    private fun loadCurrentModel() {
        viewModelScope.launch {
            val path = settingsRepository.getModelPath()
            if (path.isNotBlank()) {
                val file = java.io.File(path)
                _uiState.update {
                    it.copy(
                        modelPath = path,
                        modelName = file.name,
                        fileSizeFormatted = FileUtils.formatFileSize(file.length()),
                        estimatedRam = FileUtils.estimateRamUsage(file.length()),
                        isLoaded = gemmaEngine.currentModelPath == path
                    )
                }
            }
        }
    }

    fun importModel(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val filename = FileUtils.getFileName(context, uri)
                if (!filename.endsWith(".litertlm") && !filename.endsWith(".task")) {
                    _uiState.update {
                        it.copy(isLoading = false, error = "Please select a .litertlm model file")
                    }
                    return@launch
                }

                val localPath = FileUtils.copyToInternalStorage(context, uri, filename)
                    ?: throw Exception("Failed to copy model to storage")

                val fileSize = java.io.File(localPath).length()
                settingsRepository.setModelPath(localPath)

                _uiState.update {
                    it.copy(
                        modelPath = localPath,
                        modelName = filename,
                        fileSizeFormatted = FileUtils.formatFileSize(fileSize),
                        estimatedRam = FileUtils.estimateRamUsage(fileSize),
                        isLoading = false,
                        successMessage = "Model imported successfully. Restart app to load."
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, error = "Import failed: ${e.message}")
                }
            }
        }
    }

    fun deleteModel() {
        viewModelScope.launch {
            gemmaEngine.unload()
            val path = _uiState.value.modelPath
            if (path.isNotBlank()) {
                java.io.File(path).delete()
            }
            settingsRepository.setModelPath("")
            _uiState.update {
                ModelManagerUiState(successMessage = "Model deleted")
            }
        }
    }

    fun clearMessages() {
        _uiState.update { it.copy(error = null, successMessage = null) }
    }
}
