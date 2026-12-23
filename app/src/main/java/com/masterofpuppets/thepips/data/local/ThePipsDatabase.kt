package com.masterofpuppets.thepips.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [PipEntity::class, ScheduleEntity::class],
    version = 2,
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
    }
}