package com.example.securediary.di

import com.example.securediary.data.repository.AuthRepository
import com.example.securediary.data.repository.AuthRepositoryImpl
import com.example.securediary.data.repository.EntryRepository
import com.example.securediary.data.repository.EntryRepositoryImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindEntryRepository(
        impl: EntryRepositoryImpl
    ): EntryRepository

    @Binds
    @Singleton
    abstract fun bindAuthRepository(
        impl: AuthRepositoryImpl
    ): AuthRepository
}
