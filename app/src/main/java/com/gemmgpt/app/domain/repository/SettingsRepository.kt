package com.gemmgpt.app.domain.repository

import com.gemmgpt.app.domain.model.AppSettings
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val settingsFlow: Flow<AppSettings>
    suspend fun getSettings(): AppSettings
    suspend fun updateSetting(key: String, value: String)
    suspend fun getModelPath(): String
    suspend fun setModelPath(path: String)
}
