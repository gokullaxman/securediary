package com.example.securediary.ui.security

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.securediary.data.repository.AuthRepository
import com.example.securediary.data.repository.AuthResult
import com.example.securediary.data.security.BiometricAuthHelper
import com.example.securediary.data.security.BiometricStatus
import com.example.securediary.data.security.SecurityStateHolder
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class SecurityUiState(
    val isPinSet: Boolean = false,
    val isUnlocked: Boolean = false,
    val enteredPin: String = "",
    val firstEnteredPin: String = "", // For PIN setup confirmation
    val isConfirmingPin: Boolean = false,
    val errorMessage: String? = null,
    val lockoutRemainingSeconds: Long = 0L,
    val isBiometricAvailable: Boolean = false,
    val isBiometricEnabled: Boolean = false,
    val pinLength: Int = 4,
    val isVerifying: Boolean = false
)

@HiltViewModel
class SecurityViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val securityStateHolder: SecurityStateHolder,
    private val biometricAuthHelper: BiometricAuthHelper,
    private val backgroundDispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    private val _uiState = MutableStateFlow(SecurityUiState())
    val uiState: StateFlow<SecurityUiState> = _uiState.asStateFlow()

    private var countdownJob: Job? = null

    init {
        refreshState()
    }

    fun refreshState() {
        val isPinSet = authRepository.isPinSet()
        val isBioEnabled = authRepository.isBiometricEnabled()
        _uiState.update {
            it.copy(
                isPinSet = isPinSet,
                isUnlocked = securityStateHolder.isUnlocked.value,
                isBiometricEnabled = isBioEnabled,
                enteredPin = "",
                firstEnteredPin = "",
                isConfirmingPin = false,
                errorMessage = null,
                isVerifying = false
            )
        }
    }

    fun updateBiometricAvailability(isAvailable: Boolean) {
        _uiState.update { it.copy(isBiometricAvailable = isAvailable) }
    }

    fun onDigitEntered(digit: Char) {
        val currentState = _uiState.value
        if (currentState.lockoutRemainingSeconds > 0 || currentState.isVerifying) return

        if (currentState.enteredPin.length < 6) {
            val newPin = currentState.enteredPin + digit
            _uiState.update { it.copy(enteredPin = newPin, errorMessage = null) }

            // Auto-submit when length reaches standard 4
            if (newPin.length == 4 && !currentState.isPinSet && !currentState.isConfirmingPin) {
                // Step 1 of PIN setup complete -> prompt for confirmation
                _uiState.update {
                    it.copy(
                        firstEnteredPin = newPin,
                        enteredPin = "",
                        isConfirmingPin = true,
                        errorMessage = null
                    )
                }
            } else if (newPin.length == 4 && !currentState.isPinSet && currentState.isConfirmingPin) {
                // Step 2 of PIN setup -> verify match
                submitPinSetup(newPin)
            } else if (newPin.length == 4 && currentState.isPinSet) {
                // Unlock attempt: execute in background coroutine to keep UI completely butter-smooth
                submitUnlockPin(newPin)
            }
        }
    }

    fun onDeleteDigit() {
        if (_uiState.value.isVerifying) return
        _uiState.update {
            if (it.enteredPin.isNotEmpty()) {
                it.copy(enteredPin = it.enteredPin.dropLast(1), errorMessage = null)
            } else {
                it
            }
        }
    }

    fun onClearPin() {
        if (_uiState.value.isVerifying) return
        _uiState.update { it.copy(enteredPin = "", errorMessage = null) }
    }

    private fun submitPinSetup(confirmPin: String) {
        val firstPin = _uiState.value.firstEnteredPin
        if (firstPin == confirmPin) {
            _uiState.update { it.copy(isVerifying = true) }
            viewModelScope.launch(backgroundDispatcher) {
                val success = authRepository.setPin(confirmPin)
                withContext(Dispatchers.Main.immediate) {
                    if (success) {
                        securityStateHolder.unlock()
                        _uiState.update {
                            it.copy(
                                isPinSet = true,
                                isUnlocked = true,
                                enteredPin = "",
                                firstEnteredPin = "",
                                isConfirmingPin = false,
                                errorMessage = null,
                                isVerifying = false
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                enteredPin = "",
                                errorMessage = "Failed to store PIN securely. Please try again.",
                                isVerifying = false
                            )
                        }
                    }
                }
            }
        } else {
            _uiState.update {
                it.copy(
                    enteredPin = "",
                    firstEnteredPin = "",
                    isConfirmingPin = false,
                    errorMessage = "PINs did not match. Please choose your PIN again."
                )
            }
        }
    }

    private fun submitUnlockPin(pin: String) {
        _uiState.update { it.copy(isVerifying = true) }
        viewModelScope.launch(backgroundDispatcher) {
            val result = authRepository.verifyPin(pin)
            withContext(Dispatchers.Main.immediate) {
                when (result) {
                    is AuthResult.Success -> {
                        securityStateHolder.unlock()
                        _uiState.update {
                            it.copy(
                                isUnlocked = true,
                                enteredPin = "",
                                errorMessage = null,
                                lockoutRemainingSeconds = 0L,
                                isVerifying = false
                            )
                        }
                    }
                    is AuthResult.IncorrectPin -> {
                        if (result.isLockedOut) {
                            startLockoutCountdown(result.lockoutSeconds)
                            _uiState.update {
                                it.copy(
                                    enteredPin = "",
                                    errorMessage = "Too many failed attempts. Locked out for ${result.lockoutSeconds}s.",
                                    isVerifying = false
                                )
                            }
                        } else {
                            _uiState.update {
                                it.copy(
                                    enteredPin = "",
                                    errorMessage = "Incorrect PIN. ${result.remainingAttempts} attempts remaining.",
                                    isVerifying = false
                                )
                            }
                        }
                    }
                    is AuthResult.LockedOut -> {
                        startLockoutCountdown(result.remainingSeconds)
                        _uiState.update {
                            it.copy(
                                enteredPin = "",
                                errorMessage = "Device temporarily locked out. Try again shortly.",
                                isVerifying = false
                            )
                        }
                    }
                }
            }
        }
    }

    fun onBiometricAuthSuccess() {
        securityStateHolder.unlock()
        _uiState.update {
            it.copy(
                isUnlocked = true,
                enteredPin = "",
                errorMessage = null,
                lockoutRemainingSeconds = 0L
            )
        }
    }

    private fun startLockoutCountdown(seconds: Long) {
        countdownJob?.cancel()
        _uiState.update { it.copy(lockoutRemainingSeconds = seconds) }

        countdownJob = viewModelScope.launch {
            var remaining = seconds
            while (remaining > 0) {
                delay(1000)
                remaining--
                _uiState.update { it.copy(lockoutRemainingSeconds = remaining) }
            }
            _uiState.update { it.copy(errorMessage = null) }
        }
    }

    override fun onCleared() {
        super.onCleared()
        countdownJob?.cancel()
    }
}
