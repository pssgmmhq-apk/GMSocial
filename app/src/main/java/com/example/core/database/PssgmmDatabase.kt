package com.example.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        MembershipDraftEntity::class,
        CachedCardEntity::class,
        CachedAnnouncementEntity::class,
        QueuedMessageEntity::class,
        ReadingProgressEntity::class,
        ReaderBookmarkEntity::class,
        ReaderNoteEntity::class,
        ListeningProgressEntity::class,
        CartItemEntity::class,
        NotificationHistoryEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class PssgmmDatabase : RoomDatabase() {
    abstract fun pssgmmDao(): PssgmmDao

    companion object {
        @Volatile
        private var INSTANCE: PssgmmDatabase? = null

        fun getInstance(context: Context): PssgmmDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PssgmmDatabase::class.java,
                    "pssgmm_offline_cache.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
