package com.example.securediary.ui.settings

import android.content.Context
import com.example.securediary.data.repository.AuthRepository
import com.example.securediary.data.repository.AuthResult
import com.example.securediary.data.security.BiometricAuthHelper
import com.example.securediary.data.security.BiometricStatus
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var context: Context
    private lateinit var authRepository: AuthRepository
    private lateinit var biometricAuthHelper: BiometricAuthHelper
    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        context = mockk(relaxed = true)
        authRepository = mockk(relaxed = true)
        biometricAuthHelper = mockk(relaxed = true)

        every { biometricAuthHelper.checkBiometricStatus(any()) } returns BiometricStatus.AVAILABLE
        every { authRepository.isBiometricEnabled() } returns false
        every { authRepository.getAutoLockTimeoutSeconds() } returns 0L
        every { authRepository.getThemePreference() } returns 0

        viewModel = SettingsViewModel(
            context = context,
            authRepository = authRepository,
            biometricAuthHelper = biometricAuthHelper,
            backgroundDispatcher = testDispatcher
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun toggleBiometric_updatesRepositoryAndState() {
        viewModel.toggleBiometric(true)
        verify { authRepository.setBiometricEnabled(true) }
        assertTrue(viewModel.uiState.value.isBiometricEnabled)
    }

    @Test
    fun setAutoLockTimeout_updatesRepositoryAndState() {
        viewModel.setAutoLockTimeout(60L)
        verify { authRepository.setAutoLockTimeoutSeconds(60L) }
        assertEquals(60L, viewModel.uiState.value.autoLockTimeoutSeconds)
    }

    @Test
    fun setThemeMode_updatesRepositoryAndState() {
        viewModel.setThemeMode(2)
        verify { authRepository.setThemePreference(2) }
        assertEquals(2, viewModel.uiState.value.themeMode)
    }

    @Test
    fun changePin_withValidOldAndMatchingNewPin_succeeds() = runTest(testDispatcher) {
        every { authRepository.verifyPin("1234") } returns AuthResult.Success
        every { authRepository.changePin("1234", "5678") } returns true

        viewModel.openChangePinDialog()
        assertEquals(ChangePinStep.ENTER_OLD_PIN, viewModel.uiState.value.changePinStep)

        // Enter old PIN
        "1234".forEach { viewModel.onPinDigitEntered(it) }
        advanceUntilIdle()
        assertEquals(ChangePinStep.ENTER_NEW_PIN, viewModel.uiState.value.changePinStep)

        // Enter new PIN
        "5678".forEach { viewModel.onPinDigitEntered(it) }
        advanceUntilIdle()
        assertEquals(ChangePinStep.CONFIRM_NEW_PIN, viewModel.uiState.value.changePinStep)

        // Confirm new PIN
        "5678".forEach { viewModel.onPinDigitEntered(it) }
        advanceUntilIdle()

        verify { authRepository.changePin("1234", "5678") }
        assertEquals("PIN successfully updated!", viewModel.uiState.value.pinSuccessMessage)
    }
}
