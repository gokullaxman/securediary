package com.example.securediary.data.security

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SecurityStateHolder @Inject constructor() {

    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private var appBackgroundedAtMillis: Long = 0L

    fun unlock() {
        _isUnlocked.value = true
        appBackgroundedAtMillis = 0L
    }

    fun lock() {
        _isUnlocked.value = false
    }

    fun onAppStopped() {
        appBackgroundedAtMillis = System.currentTimeMillis()
    }

    fun onAppStarted(autoLockTimeoutSeconds: Long) {
        if (!_isUnlocked.value) return

        if (autoLockTimeoutSeconds <= 0L) {
            // Immediate lock on backgrounding
            _isUnlocked.value = false
        } else if (appBackgroundedAtMillis > 0L) {
            val elapsedMillis = System.currentTimeMillis() - appBackgroundedAtMillis
            val timeoutMillis = autoLockTimeoutSeconds * 1000L
            if (elapsedMillis >= timeoutMillis) {
                _isUnlocked.value = false
            }
        }
    }
}
