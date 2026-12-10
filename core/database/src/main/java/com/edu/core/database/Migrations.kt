package com.edu.core.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/**
 * 2 → 3 adds notifications and tracked payments. A real migration, because a
 * destructive one would also drop the user's saved payees.
 */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `notifications` (`id` TEXT NOT NULL, `type` TEXT NOT NULL, " +
                "`occurredAtEpochMillis` INTEGER NOT NULL, `amount` TEXT NOT NULL, `counterparty` TEXT NOT NULL, " +
                "`isRead` INTEGER NOT NULL, `isHidden` INTEGER NOT NULL, PRIMARY KEY(`id`))",
        )
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS `tracked_payments` (`paymentId` TEXT NOT NULL, `amount` TEXT NOT NULL, " +
                "`payeeName` TEXT NOT NULL, `createdAtEpochMillis` INTEGER NOT NULL, PRIMARY KEY(`paymentId`))",
        )
    }
}
