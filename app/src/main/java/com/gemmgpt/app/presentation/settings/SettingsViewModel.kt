package com.gemmgpt.app.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.gemmgpt.app.domain.model.AppSettings
import com.gemmgpt.app.domain.model.SettingsKeys
import com.gemmgpt.app.domain.model.ThemeMode
import com.gemmgpt.app.domain.repository.ChatRepository
import com.gemmgpt.app.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val chatRepository: ChatRepository
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AppSettings()
        )

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch {
            settingsRepository.updateSetting(SettingsKeys.THEME_MODE, mode.name)
        }
    }

    fun setTemperature(value: Float) {
        viewModelScope.launch {
            settingsRepository.updateSetting(SettingsKeys.TEMPERATURE, value.toString())
        }
    }

    fun setTopK(value: Int) {
        viewModelScope.launch {
            settingsRepository.updateSetting(SettingsKeys.TOP_K, value.toString())
        }
    }

    fun setMaxTokens(value: Int) {
        viewModelScope.launch {
            settingsRepository.updateSetting(SettingsKeys.MAX_TOKENS, value.toString())
        }
    }

    fun setFontSize(value: Float) {
        viewModelScope.launch {
            settingsRepository.updateSetting(SettingsKeys.FONT_SIZE, value.toString())
        }
    }

    fun exportAllChats() = viewModelScope.async {
        val allChats = chatRepository.getAllChats().first()
        buildString {
            allChats.forEach { chat ->
                appendLine("# ${chat.title}")
                appendLine()
                val messages = chatRepository.getMessagesForExport(chat.id)
                messages.forEach { msg ->
                    appendLine("**${msg.role.name}**: ${msg.content}")
                    appendLine()
                }
                appendLine("---")
                appendLine()
            }
        }
    }
}
