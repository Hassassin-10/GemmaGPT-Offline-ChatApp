package com.gemmgpt.app

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.gemmgpt.app.ai.GemmaEngine
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.*
import javax.inject.Inject

@HiltAndroidApp
class GemmaApplication : Application() {

    @Inject
    lateinit var gemmaEngine: GemmaEngine

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var backgroundJob: Job? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        observeProcessLifecycle()
    }

    private fun observeProcessLifecycle() {
        ProcessLifecycleOwner.get().lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStop(owner: LifecycleOwner) {
                // App moved to background — schedule unload after 5 minutes
                backgroundJob?.cancel()
                backgroundJob = appScope.launch {
                    delay(5 * 60 * 1000L)
                    gemmaEngine.unload()
                }
            }

            override fun onStart(owner: LifecycleOwner) {
                // App came to foreground — cancel pending unload
                backgroundJob?.cancel()
                backgroundJob = null
            }
        })
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_INDEXING,
                getString(R.string.channel_indexing),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.channel_indexing_desc)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_INDEXING = "channel_indexing"
    }
}
