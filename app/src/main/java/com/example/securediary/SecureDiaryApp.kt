package com.example.securediary

import android.app.Application
import dagger.hilt.android.HiltAndroidApp
import net.sqlcipher.database.SQLiteDatabase

@HiltAndroidApp
class SecureDiaryApp : Application() {

    override fun onCreate() {
        super.onCreate()
        // Initialize SQLCipher native libraries
        SQLiteDatabase.loadLibs(this)
    }
}
