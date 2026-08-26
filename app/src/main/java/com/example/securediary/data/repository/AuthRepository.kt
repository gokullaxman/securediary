package com.example.securediary.data.repository

sealed interface AuthResult {
    data object Success : AuthResult
    data class IncorrectPin(val remainingAttempts: Int, val isLockedOut: Boolean, val lockoutSeconds: Long = 0) : AuthResult
    data class LockedOut(val remainingSeconds: Long) : AuthResult
}

interface AuthRepository {
    fun isPinSet(): Boolean
    fun setPin(pin: String): Boolean
    fun verifyPin(pin: String): AuthResult
    fun changePin(currentPin: String, newPin: String): Boolean
    fun isBiometricEnabled(): Boolean
    fun setBiometricEnabled(enabled: Boolean)
    fun getAutoLockTimeoutSeconds(): Long
    fun setAutoLockTimeoutSeconds(seconds: Long)
    fun getThemePreference(): Int
    fun setThemePreference(themeMode: Int)
}
