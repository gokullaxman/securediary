package com.example.securediary.ui.security

import com.example.securediary.data.repository.AuthRepository
import com.example.securediary.data.repository.AuthResult
import com.example.securediary.data.security.BiometricAuthHelper
import com.example.securediary.data.security.BiometricStatus
import com.example.securediary.data.security.SecurityStateHolder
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
class SecurityViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var authRepository: AuthRepository
    private lateinit var securityStateHolder: SecurityStateHolder
    private lateinit var biometricAuthHelper: BiometricAuthHelper
    private lateinit var viewModel: SecurityViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        authRepository = mockk(relaxed = true)
        securityStateHolder = SecurityStateHolder()
        biometricAuthHelper = mockk(relaxed = true)

        every { authRepository.isPinSet() } returns false
        every { authRepository.isBiometricEnabled() } returns false
        every { biometricAuthHelper.checkBiometricStatus(any()) } returns BiometricStatus.AVAILABLE

        viewModel = SecurityViewModel(
            authRepository = authRepository,
            securityStateHolder = securityStateHolder,
            biometricAuthHelper = biometricAuthHelper,
            backgroundDispatcher = testDispatcher
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun pinSetup_step1_entersFourDigits_transitionsToConfirmStep() {
        "1234".forEach { viewModel.onDigitEntered(it) }

        val state = viewModel.uiState.value
        assertTrue(state.isConfirmingPin)
        assertEquals("1234", state.firstEnteredPin)
        assertEquals("", state.enteredPin)
    }

    @Test
    fun pinSetup_step2_matchingConfirmation_unlocksApp() = runTest(testDispatcher) {
        every { authRepository.setPin("1234") } returns true

        // Step 1: 1 2 3 4
        "1234".forEach { viewModel.onDigitEntered(it) }

        // Step 2: 1 2 3 4
        "1234".forEach { viewModel.onDigitEntered(it) }
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isPinSet)
        assertTrue(state.isUnlocked)
        assertTrue(securityStateHolder.isUnlocked.value)
    }

    @Test
    fun unlock_withCorrectPin_unlocksInstantly() = runTest(testDispatcher) {
        every { authRepository.isPinSet() } returns true
        every { authRepository.verifyPin("4321") } returns AuthResult.Success

        viewModel.refreshState()

        "4321".forEach { viewModel.onDigitEntered(it) }
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isUnlocked)
        assertTrue(securityStateHolder.isUnlocked.value)
    }
}
