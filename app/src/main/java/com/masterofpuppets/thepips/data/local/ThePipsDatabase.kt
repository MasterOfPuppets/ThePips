package com.masterofpuppets.thepips.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [PipEntity::class, ScheduleEntity::class],
    version = 3,
    exportSchema = true
)
abstract class ThePipsDatabase : RoomDatabase() {
    abstract val pipDao: PipDao
    abstract val scheduleDao: ScheduleDao

    companion object {
        const val DATABASE_NAME = "thepips_db"

        val MIGRATION_1_2: Migration = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE schedules_table ADD COLUMN isEnabled INTEGER NOT NULL DEFAULT 1"
                )
            }
        }

        val MIGRATION_2_3: Migration = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE pips_table ADD COLUMN fadeMs INTEGER")
            }
        }
    }
}