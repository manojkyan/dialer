package com.smartdialer.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class Converters {
    @TypeConverter
    fun fromDirection(value: CallDirection): String = value.name

    @TypeConverter
    fun toDirection(value: String): CallDirection = CallDirection.valueOf(value)

    @TypeConverter
    fun fromPriority(value: CallPriority): String = value.name

    @TypeConverter
    fun toPriority(value: String): CallPriority = CallPriority.valueOf(value)
}

@Database(
    entities = [CallRecordEntity::class, ContactSettingsEntity::class, ContactGroupEntity::class],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun callRecordDao(): CallRecordDao
    abstract fun contactSettingsDao(): ContactSettingsDao
    abstract fun contactGroupDao(): ContactGroupDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: build(context).also { INSTANCE = it }
            }

        private fun build(context: Context): AppDatabase {
            val dbFile = context.getDatabasePath("smart_dialer.db")
            val isFreshInstall = !dbFile.exists()

            val db = Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "smart_dialer.db"
            )
                // Real, additive migration path — existing users' call history and contact
                // settings survive the upgrade instead of being wiped. See Migrations.kt.
                .addMigrations(*ALL_MIGRATIONS)
                .build()

            if (isFreshInstall) {
                // A brand-new v2 database is created directly from the entity annotations
                // (no migration runs), so it won't contain the seeded default groups the
                // v1->v2 migration inserts for upgrading users — seed them here instead.
                CoroutineScope(Dispatchers.IO).launch {
                    db.contactGroupDao().insertAll(DefaultGroups.all)
                }
            }

            return db
        }
    }
}
