package com.example.securediary.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.securediary.data.local.dao.EntryDao
import com.example.securediary.data.local.entity.Converters
import com.example.securediary.data.local.entity.EntryEntity
import net.sqlcipher.database.SupportFactory

@Database(
    entities = [EntryEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class SecureDiaryDatabase : RoomDatabase() {

    abstract fun entryDao(): EntryDao

    companion object {
        const val DATABASE_NAME = "securediary_encrypted.db"

        fun buildEncryptedDatabase(
            context: Context,
            passphrase: ByteArray
        ): SecureDiaryDatabase {
            val factory = SupportFactory(passphrase)
            return Room.databaseBuilder(
                context.applicationContext,
                SecureDiaryDatabase::class.java,
                DATABASE_NAME
            )
                .openHelperFactory(factory)
                .fallbackToDestructiveMigration()
                .build()
        }

        fun buildInMemoryDatabase(
            context: Context
        ): SecureDiaryDatabase {
            return Room.inMemoryDatabaseBuilder(
                context.applicationContext,
                SecureDiaryDatabase::class.java
            )
                .allowMainThreadQueries()
                .build()
        }
    }
}
