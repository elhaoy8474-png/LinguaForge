package com.linguaforge.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        WordContentEntity::class,
        WordProgressEntity::class,
        LessonProgressEntity::class,
        LanguageStatsEntity::class,
        DailyChallengeEntity::class,
        DailyActivityEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class LinguaForgeDatabase : RoomDatabase() {
    abstract fun linguaForgeDao(): LinguaForgeDao

    companion object {
        @Volatile
        private var instance: LinguaForgeDatabase? = null

        fun getInstance(context: Context): LinguaForgeDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    LinguaForgeDatabase::class.java,
                    "linguaforge.db"
                ).build().also { instance = it }
            }
    }
}
