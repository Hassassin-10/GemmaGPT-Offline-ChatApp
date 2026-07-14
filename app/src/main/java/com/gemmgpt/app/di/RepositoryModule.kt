package com.gemmgpt.app.di

import com.gemmgpt.app.data.repository.ChatRepositoryImpl
import com.gemmgpt.app.data.repository.KBRepositoryImpl
import com.gemmgpt.app.data.repository.SettingsRepositoryImpl
import com.gemmgpt.app.domain.repository.ChatRepository
import com.gemmgpt.app.domain.repository.KBRepository
import com.gemmgpt.app.domain.repository.SettingsRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindChatRepository(impl: ChatRepositoryImpl): ChatRepository

    @Binds
    @Singleton
    abstract fun bindKBRepository(impl: KBRepositoryImpl): KBRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository
}
