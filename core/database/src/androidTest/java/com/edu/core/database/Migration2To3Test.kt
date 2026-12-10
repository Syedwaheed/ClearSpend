package com.edu.core.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.edu.core.database.entity.SavedPayeeEntity
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

/** Room validates the schema after migrating, so a wrong statement fails the open. */
@RunWith(AndroidJUnit4::class)
class Migration2To3Test {

    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val name = "migration-test.db"

    private fun open() = Room.databaseBuilder(context, ClearSpendDatabase::class.java, name)
        .addMigrations(MIGRATION_2_3)
        .build()

    @After
    fun tearDown() {
        context.deleteDatabase(name)
    }

    @Test
    fun savedPayeesSurviveTheUpgrade(): Unit = runBlocking {
        context.deleteDatabase(name)
        open().apply {
            savedPayeeDao().insert(
                SavedPayeeEntity(accountHolderName = "A", sortCode = "010203", accountNumber = "12345678", nickname = null, createdAtEpochMillis = 1),
            )
            close()
        }
        // Back to the version 2 layout.
        SQLiteDatabase.openDatabase(context.getDatabasePath(name).path, null, SQLiteDatabase.OPEN_READWRITE).apply {
            execSQL("DROP TABLE notifications")
            execSQL("DROP TABLE tracked_payments")
            version = 2
            close()
        }

        val upgraded = open()
        val payee = upgraded.savedPayeeDao().findByBankDetails("010203", "12345678")
        upgraded.close()

        assertNotNull(payee)
    }
}
