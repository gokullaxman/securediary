package com.example.securediary.di

import android.content.Context
import com.example.securediary.data.local.SecureDiaryDatabase
import com.example.securediary.data.local.dao.EntryDao
import com.example.securediary.data.security.CryptoManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideSecureDiaryDatabase(
        @ApplicationContext context: Context,
        cryptoManager: CryptoManager
    ): SecureDiaryDatabase {
        val passphrase = cryptoManager.getOrCreateDatabasePassphrase()
        return SecureDiaryDatabase.buildEncryptedDatabase(context, passphrase)
    }

    @Provides
    @Singleton
    fun provideEntryDao(database: SecureDiaryDatabase): EntryDao {
        return database.entryDao()
    }
}
