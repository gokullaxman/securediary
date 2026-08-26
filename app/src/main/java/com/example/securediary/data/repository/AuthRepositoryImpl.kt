package com.example.securediary.data.repository

import com.example.securediary.data.security.CryptoManager
import com.example.securediary.data.security.PinHasher
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val cryptoManager: CryptoManager,
    private val pinHasher: PinHasher
) : AuthRepository {

    private val prefs get() = cryptoManager.encryptedPrefs

    override fun isPinSet(): Boolean {
        return prefs.contains(KEY_PIN_HASH) && prefs.contains(KEY_PIN_SALT)
    }

    @Synchronized
    override fun setPin(pin: String): Boolean {
        if (pin.length < 4) return false
        val salt = pinHasher.generateSalt()
        val hash = pinHasher.hashPin(pin, salt)

        prefs.edit()
            .putString(KEY_PIN_SALT, salt)
            .putString(KEY_PIN_HASH, hash)
            .putInt(KEY_FAILED_ATTEMPTS, 0)
            .putLong(KEY_LOCKOUT_UNTIL, 0L)
            .commit()
        return true
    }

    @Synchronized
    override fun verifyPin(pin: String): AuthResult {
        val now = System.currentTimeMillis()
        val lockoutUntil = prefs.getLong(KEY_LOCKOUT_UNTIL, 0L)

        if (now < lockoutUntil) {
            val remainingSeconds = (lockoutUntil - now + 999) / 1000
            return AuthResult.LockedOut(remainingSeconds)
        }

        val salt = prefs.getString(KEY_PIN_SALT, null)
        val expectedHash = prefs.getString(KEY_PIN_HASH, null)

        if (salt == null || expectedHash == null) {
            return AuthResult.IncorrectPin(0, false)
        }

        val isValid = pinHasher.verifyPin(pin, salt, expectedHash)

        return if (isValid) {
            // Reset failure counter on successful verification
            prefs.edit()
                .putInt(KEY_FAILED_ATTEMPTS, 0)
                .putLong(KEY_LOCKOUT_UNTIL, 0L)
                .apply()
            AuthResult.Success
        } else {
            val currentFailures = prefs.getInt(KEY_FAILED_ATTEMPTS, 0) + 1
            val remainingAttempts = max(0, MAX_FAILED_ATTEMPTS - currentFailures)

            if (currentFailures >= MAX_FAILED_ATTEMPTS) {
                val lockoutDurationSeconds = calculateLockoutDuration(currentFailures)
                val newLockoutUntil = now + (lockoutDurationSeconds * 1000)
                prefs.edit()
                    .putInt(KEY_FAILED_ATTEMPTS, currentFailures)
                    .putLong(KEY_LOCKOUT_UNTIL, newLockoutUntil)
                    .apply()
                AuthResult.IncorrectPin(0, isLockedOut = true, lockoutSeconds = lockoutDurationSeconds)
            } else {
                prefs.edit()
                    .putInt(KEY_FAILED_ATTEMPTS, currentFailures)
                    .apply()
                AuthResult.IncorrectPin(remainingAttempts, isLockedOut = false)
            }
        }
    }

    @Synchronized
    override fun changePin(currentPin: String, newPin: String): Boolean {
        val authResult = verifyPin(currentPin)
        if (authResult !is AuthResult.Success) {
            return false
        }
        return setPin(newPin)
    }

    override fun isBiometricEnabled(): Boolean {
        return prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false)
    }

    override fun setBiometricEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply()
    }

    override fun getAutoLockTimeoutSeconds(): Long {
        return prefs.getLong(KEY_AUTO_LOCK_TIMEOUT, 0L) // default 0 = immediately
    }

    override fun setAutoLockTimeoutSeconds(seconds: Long) {
        prefs.edit().putLong(KEY_AUTO_LOCK_TIMEOUT, seconds).apply()
    }

    override fun getThemePreference(): Int {
        return prefs.getInt(KEY_THEME_MODE, 0) // 0 = System, 1 = Light, 2 = Dark
    }

    override fun setThemePreference(themeMode: Int) {
        prefs.edit().putInt(KEY_THEME_MODE, themeMode).apply()
    }

    private fun calculateLockoutDuration(failures: Int): Long {
        return when (failures) {
            5 -> 30L
            6 -> 60L
            7 -> 120L
            else -> 300L
        }
    }

    companion object {
        const val MAX_FAILED_ATTEMPTS = 5
        private const val KEY_PIN_SALT = "pin_salt_v1"
        private const val KEY_PIN_HASH = "pin_hash_v1"
        private const val KEY_FAILED_ATTEMPTS = "auth_failed_attempts"
        private const val KEY_LOCKOUT_UNTIL = "auth_lockout_until"
        private const val KEY_BIOMETRIC_ENABLED = "pref_biometric_enabled"
        private const val KEY_AUTO_LOCK_TIMEOUT = "pref_auto_lock_timeout"
        private const val KEY_THEME_MODE = "pref_theme_mode"
    }
}
