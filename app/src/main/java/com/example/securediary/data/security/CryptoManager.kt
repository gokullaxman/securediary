package com.example.securediary.data.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.SecureRandom
import java.util.Base64
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CryptoManager @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val masterKey: MasterKey by lazy {
        MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
    }

    val encryptedPrefs: SharedPreferences by lazy {
        EncryptedSharedPreferences.create(
            context,
            SECURE_PREFS_FILE,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    /**
     * Retrieves or generates a 256-bit (32 bytes) cryptographically random database passphrase.
     * The passphrase is stored exclusively in Keystore-backed EncryptedSharedPreferences.
     */
    @Synchronized
    fun getOrCreateDatabasePassphrase(): ByteArray {
        val storedPassphrase = encryptedPrefs.getString(KEY_DB_PASSPHRASE, null)
        return if (storedPassphrase != null) {
            Base64.getDecoder().decode(storedPassphrase)
        } else {
            val randomBytes = ByteArray(32)
            SecureRandom().nextBytes(randomBytes)
            val encoded = Base64.getEncoder().encodeToString(randomBytes)
            encryptedPrefs.edit().putString(KEY_DB_PASSPHRASE, encoded).commit()
            randomBytes
        }
    }

    companion object {
        private const val SECURE_PREFS_FILE = "securediary_vault_prefs"
        private const val KEY_DB_PASSPHRASE = "db_master_passphrase"
    }
}
