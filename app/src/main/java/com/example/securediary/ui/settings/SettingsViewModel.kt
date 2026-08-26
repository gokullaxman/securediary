package com.example.securediary.ui.settings

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.securediary.data.repository.AuthRepository
import com.example.securediary.data.repository.AuthResult
import com.example.securediary.data.security.BiometricAuthHelper
import com.example.securediary.data.security.BiometricStatus
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

enum class ChangePinStep {
    ENTER_OLD_PIN,
    ENTER_NEW_PIN,
    CONFIRM_NEW_PIN
}

data class SettingsUiState(
    val isBiometricEnabled: Boolean = false,
    val isBiometricSupported: Boolean = false,
    val biometricExplanation: String = "",
    val autoLockTimeoutSeconds: Long = 0L,
    val themeMode: Int = 0, // 0: System, 1: Light, 2: Dark
    val showChangePinDialog: Boolean = false,
    val changePinStep: ChangePinStep = ChangePinStep.ENTER_OLD_PIN,
    val oldPinInput: String = "",
    val newPinInput: String = "",
    val confirmNewPinInput: String = "",
    val pinErrorMessage: String? = null,
    val pinSuccessMessage: String? = null,
    val isVerifyingPin: Boolean = false
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val authRepository: AuthRepository,
    private val biometricAuthHelper: BiometricAuthHelper,
    private val backgroundDispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        loadSettings()
    }

    fun loadSettings() {
        val bioStatus = biometricAuthHelper.checkBiometricStatus(context)
        val isBioSupported = (bioStatus == BiometricStatus.AVAILABLE)
        val explanation = when (bioStatus) {
            BiometricStatus.AVAILABLE -> "Unlock instantly using your biometric sensor"
            BiometricStatus.NOT_ENROLLED -> "No biometrics enrolled on this device"
            BiometricStatus.HARDWARE_UNAVAILABLE -> "Biometric hardware is unavailable"
            BiometricStatus.UNSUPPORTED -> "Biometric authentication is not supported"
        }

        _uiState.update {
            it.copy(
                isBiometricEnabled = authRepository.isBiometricEnabled(),
                isBiometricSupported = isBioSupported,
                biometricExplanation = explanation,
                autoLockTimeoutSeconds = authRepository.getAutoLockTimeoutSeconds(),
                themeMode = authRepository.getThemePreference()
            )
        }
    }

    fun toggleBiometric(enabled: Boolean) {
        authRepository.setBiometricEnabled(enabled)
        _uiState.update { it.copy(isBiometricEnabled = enabled) }
    }

    fun setAutoLockTimeout(seconds: Long) {
        authRepository.setAutoLockTimeoutSeconds(seconds)
        _uiState.update { it.copy(autoLockTimeoutSeconds = seconds) }
    }

    fun setThemeMode(themeMode: Int) {
        authRepository.setThemePreference(themeMode)
        _uiState.update { it.copy(themeMode = themeMode) }
    }

    fun openChangePinDialog() {
        _uiState.update {
            it.copy(
                showChangePinDialog = true,
                changePinStep = ChangePinStep.ENTER_OLD_PIN,
                oldPinInput = "",
                newPinInput = "",
                confirmNewPinInput = "",
                pinErrorMessage = null,
                pinSuccessMessage = null,
                isVerifyingPin = false
            )
        }
    }

    fun closeChangePinDialog() {
        _uiState.update {
            it.copy(
                showChangePinDialog = false,
                oldPinInput = "",
                newPinInput = "",
                confirmNewPinInput = "",
                pinErrorMessage = null,
                pinSuccessMessage = null,
                isVerifyingPin = false
            )
        }
    }

    fun onPinDigitEntered(digit: Char) {
        val state = _uiState.value
        if (state.isVerifyingPin) return

        when (state.changePinStep) {
            ChangePinStep.ENTER_OLD_PIN -> {
                if (state.oldPinInput.length < 4) {
                    val updated = state.oldPinInput + digit
                    _uiState.update { it.copy(oldPinInput = updated, pinErrorMessage = null) }
                    if (updated.length == 4) {
                        verifyOldPin(updated)
                    }
                }
            }
            ChangePinStep.ENTER_NEW_PIN -> {
                if (state.newPinInput.length < 4) {
                    val updated = state.newPinInput + digit
                    _uiState.update { it.copy(newPinInput = updated, pinErrorMessage = null) }
                    if (updated.length == 4) {
                        _uiState.update { it.copy(changePinStep = ChangePinStep.CONFIRM_NEW_PIN) }
                    }
                }
            }
            ChangePinStep.CONFIRM_NEW_PIN -> {
                if (state.confirmNewPinInput.length < 4) {
                    val updated = state.confirmNewPinInput + digit
                    _uiState.update { it.copy(confirmNewPinInput = updated, pinErrorMessage = null) }
                    if (updated.length == 4) {
                        submitNewPin(updated)
                    }
                }
            }
        }
    }

    fun onDeletePinDigit() {
        if (_uiState.value.isVerifyingPin) return
        _uiState.update {
            when (it.changePinStep) {
                ChangePinStep.ENTER_OLD_PIN -> it.copy(oldPinInput = it.oldPinInput.dropLast(1))
                ChangePinStep.ENTER_NEW_PIN -> it.copy(newPinInput = it.newPinInput.dropLast(1))
                ChangePinStep.CONFIRM_NEW_PIN -> it.copy(confirmNewPinInput = it.confirmNewPinInput.dropLast(1))
            }
        }
    }

    private fun verifyOldPin(oldPin: String) {
        _uiState.update { it.copy(isVerifyingPin = true) }
        viewModelScope.launch(backgroundDispatcher) {
            val result = authRepository.verifyPin(oldPin)
            withContext(Dispatchers.Main.immediate) {
                if (result is AuthResult.Success) {
                    _uiState.update {
                        it.copy(
                            changePinStep = ChangePinStep.ENTER_NEW_PIN,
                            pinErrorMessage = null,
                            isVerifyingPin = false
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            oldPinInput = "",
                            pinErrorMessage = "Incorrect current PIN. Please try again.",
                            isVerifyingPin = false
                        )
                    }
                }
            }
        }
    }

    private fun submitNewPin(confirmPin: String) {
        val state = _uiState.value
        if (state.newPinInput == confirmPin) {
            _uiState.update { it.copy(isVerifyingPin = true) }
            viewModelScope.launch(backgroundDispatcher) {
                val success = authRepository.changePin(state.oldPinInput, confirmPin)
                withContext(Dispatchers.Main.immediate) {
                    if (success) {
                        _uiState.update {
                            it.copy(
                                pinSuccessMessage = "PIN successfully updated!",
                                pinErrorMessage = null,
                                isVerifyingPin = false
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                confirmNewPinInput = "",
                                pinErrorMessage = "Failed to update PIN.",
                                isVerifyingPin = false
                            )
                        }
                    }
                }
            }
        } else {
            _uiState.update {
                it.copy(
                    newPinInput = "",
                    confirmNewPinInput = "",
                    changePinStep = ChangePinStep.ENTER_NEW_PIN,
                    pinErrorMessage = "PINs did not match. Enter new PIN again."
                )
            }
        }
    }
}
