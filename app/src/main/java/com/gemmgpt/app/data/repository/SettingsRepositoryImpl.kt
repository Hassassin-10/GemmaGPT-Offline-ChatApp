package com.gemmgpt.app.data.repository

import com.gemmgpt.app.data.local.dao.SettingsDao
import com.gemmgpt.app.data.local.entity.SettingsEntity
import com.gemmgpt.app.domain.model.*
import com.gemmgpt.app.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val settingsDao: SettingsDao
) : SettingsRepository {

    override val settingsFlow: Flow<AppSettings> =
        settingsDao.getAllSettings().map { entities ->
            val map = entities.associate { it.key to it.value }
            buildSettings(map)
        }

    override suspend fun getSettings(): AppSettings {
        return buildSettings(
            mapOf(
                SettingsKeys.MODEL_PATH to (settingsDao.getValue(SettingsKeys.MODEL_PATH) ?: ""),
                SettingsKeys.THEME_MODE to (settingsDao.getValue(SettingsKeys.THEME_MODE) ?: ThemeMode.SYSTEM.name),
                SettingsKeys.TEMPERATURE to (settingsDao.getValue(SettingsKeys.TEMPERATURE) ?: "0.8"),
                SettingsKeys.TOP_K to (settingsDao.getValue(SettingsKeys.TOP_K) ?: "40"),
                SettingsKeys.MAX_TOKENS to (settingsDao.getValue(SettingsKeys.MAX_TOKENS) ?: "1024"),
                SettingsKeys.FONT_SIZE to (settingsDao.getValue(SettingsKeys.FONT_SIZE) ?: "14"),
                SettingsKeys.VOICE_ENABLED to (settingsDao.getValue(SettingsKeys.VOICE_ENABLED) ?: "true"),
                SettingsKeys.TTS_ENABLED to (settingsDao.getValue(SettingsKeys.TTS_ENABLED) ?: "false"),
            )
        )
    }

    override suspend fun updateSetting(key: String, value: String) {
        settingsDao.setValue(SettingsEntity(key, value))
    }

    override suspend fun getModelPath(): String =
        settingsDao.getValue(SettingsKeys.MODEL_PATH) ?: ""

    override suspend fun setModelPath(path: String) {
        settingsDao.setValue(SettingsEntity(SettingsKeys.MODEL_PATH, path))
    }

    private fun buildSettings(map: Map<String, String>): AppSettings = AppSettings(
        modelPath = map[SettingsKeys.MODEL_PATH] ?: "",
        themeMode = runCatching {
            ThemeMode.valueOf(map[SettingsKeys.THEME_MODE] ?: ThemeMode.SYSTEM.name)
        }.getOrDefault(ThemeMode.SYSTEM),
        temperature = map[SettingsKeys.TEMPERATURE]?.toFloatOrNull() ?: 0.8f,
        topK = map[SettingsKeys.TOP_K]?.toIntOrNull() ?: 40,
        maxTokens = map[SettingsKeys.MAX_TOKENS]?.toIntOrNull() ?: 1024,
        fontSize = map[SettingsKeys.FONT_SIZE]?.toFloatOrNull() ?: 14f,
        voiceEnabled = map[SettingsKeys.VOICE_ENABLED]?.toBooleanStrictOrNull() ?: true,
        ttsEnabled = map[SettingsKeys.TTS_ENABLED]?.toBooleanStrictOrNull() ?: false,
    )
}
