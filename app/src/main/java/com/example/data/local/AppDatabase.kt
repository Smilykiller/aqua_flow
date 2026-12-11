package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.data.model.Appointment
import com.example.data.model.CustomContainer
import com.example.data.model.SymptomLog
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.UserProfile
import com.example.data.model.WaterLog

@Database(
    entities = [
        UserProfile::class,
        WaterLog::class,
        SymptomLog::class,
        Appointment::class,
        CustomContainer::class
    ],
    version = 4,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun waterLogDao(): WaterLogDao
    abstract fun symptomLogDao(): SymptomLogDao
    abstract fun appointmentDao(): AppointmentDao
    abstract fun customContainerDao(): CustomContainerDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_profile ADD COLUMN snoozeDurationMinutes INTEGER NOT NULL DEFAULT 10")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN reminderFrequencyType TEXT NOT NULL DEFAULT '1_HOUR'")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN customSplitCount INTEGER NOT NULL DEFAULT 8")
                db.execSQL("ALTER TABLE user_profile ADD COLUMN customAiToneNotesJson TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_profile ADD COLUMN remindersEnabled INTEGER NOT NULL DEFAULT 1")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_profile ADD COLUMN healthConnectSyncEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL("CREATE TABLE IF NOT EXISTS `custom_containers` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `capacityMl` INTEGER NOT NULL, `iconType` TEXT NOT NULL, `isDefault` INTEGER NOT NULL)")
            }
        }

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "aquaflow_database"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
