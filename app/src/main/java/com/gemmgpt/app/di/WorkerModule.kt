package com.gemmgpt.app.di

import android.content.Context
import androidx.work.WorkerFactory
import com.gemmgpt.app.data.worker.IndexingWorkerFactory
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class WorkerModule {

    @Binds
    @Singleton
    abstract fun bindWorkerFactory(factory: IndexingWorkerFactory): WorkerFactory
}
