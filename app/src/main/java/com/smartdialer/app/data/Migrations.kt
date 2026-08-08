package com.smartdialer.app.data

import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.room.migration.Migration

/**
 * v1 -> v2: introduces contact_groups (Family/Best Friends/Business/Emergency + custom),
 * and adds groupId / alertOnMissedCall / announceCallerName to contact_settings.
 *
 * Written as a real migration (rather than fallbackToDestructiveMigration) so that anyone
 * upgrading from the first release keeps their existing call history and contact settings.
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `contact_groups` (
                `id` TEXT NOT NULL PRIMARY KEY,
                `name` TEXT NOT NULL,
                `colorHex` TEXT NOT NULL,
                `ringtoneUri` TEXT,
                `isBuiltIn` INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )

        db.execSQL("ALTER TABLE contact_settings ADD COLUMN groupId TEXT")
        db.execSQL("ALTER TABLE contact_settings ADD COLUMN alertOnMissedCall INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE contact_settings ADD COLUMN announceCallerName INTEGER NOT NULL DEFAULT 1")

        // Seed the four built-in groups directly in the migration so they exist synchronously
        // right after upgrade, rather than relying on a background coroutine racing the UI.
        DefaultGroups.all.forEach { group ->
            db.execSQL(
                "INSERT OR IGNORE INTO contact_groups (id, name, colorHex, ringtoneUri, isBuiltIn) VALUES (?, ?, ?, ?, ?)",
                arrayOf(group.id, group.name, group.colorHex, group.ringtoneUri, if (group.isBuiltIn) 1 else 0)
            )
        }
    }
}

/** All migrations, in order, for AppDatabase to apply. */
val ALL_MIGRATIONS = arrayOf(MIGRATION_1_2)
