package com.gemmgpt.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.gemmgpt.app.data.local.converter.TypeConverters as AppTypeConverters
import com.gemmgpt.app.data.local.dao.*
import com.gemmgpt.app.data.local.entity.*

@Database(
    entities = [
        ChatEntity::class,
        MessageEntity::class,
        KBDocumentEntity::class,
        EmbeddingEntity::class,
        SettingsEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(AppTypeConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun chatDao(): ChatDao
    abstract fun messageDao(): MessageDao
    abstract fun kbDocumentDao(): KBDocumentDao
    abstract fun embeddingDao(): EmbeddingDao
    abstract fun settingsDao(): SettingsDao
}
