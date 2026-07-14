package com.gemmgpt.app.presentation.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gemmgpt.app.ai.GemmaEngine
import com.gemmgpt.app.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class SplashState {
    object Loading : SplashState()
    data class ModelLoading(val progress: Float, val status: String) : SplashState()
    object Ready : SplashState()
    object NoModel : SplashState()
    data class Error(val message: String) : SplashState()
}

@HiltViewModel
class SplashViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val gemmaEngine: GemmaEngine
) : ViewModel() {

    private val _state = MutableStateFlow<SplashState>(SplashState.Loading)
    val state: StateFlow<SplashState> = _state.asStateFlow()

    init {
        loadModel()
    }

    private fun loadModel() {
        viewModelScope.launch {
            _state.value = SplashState.ModelLoading(0.1f, "Checking model…")
            val modelPath = settingsRepository.getModelPath()

            if (modelPath.isBlank()) {
                _state.value = SplashState.NoModel
                return@launch
            }

            _state.value = SplashState.ModelLoading(0.3f, "Loading Gemma 3n…")
            val settings = settingsRepository.getSettings()

            val result = gemmaEngine.load(modelPath, settings.maxTokens)
            when (result) {
                is GemmaEngine.LoadResult.Success -> {
                    _state.value = SplashState.ModelLoading(1.0f, "Model ready!")
                    kotlinx.coroutines.delay(600)
                    _state.value = SplashState.Ready
                }
                is GemmaEngine.LoadResult.Error -> {
                    _state.value = SplashState.Error(result.message)
                }
            }
        }
    }
}
