package com.example.securediary.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.securediary.data.local.entity.EntryEntity
import com.example.securediary.data.local.entity.Mood
import com.example.securediary.data.repository.AuthRepository
import com.example.securediary.data.repository.EntryRepository
import com.example.securediary.data.security.BiometricAuthHelper
import com.example.securediary.data.security.BiometricStatus
import com.example.securediary.data.security.ClipboardHelper
import com.example.securediary.data.security.PinHasher
import com.example.securediary.data.security.SecurityStateHolder
import com.example.securediary.navigation.NavGraph
import com.example.securediary.ui.calendar.CalendarViewModel
import com.example.securediary.ui.entry.EntryViewModel
import com.example.securediary.ui.search.SearchViewModel
import com.example.securediary.ui.security.LockScreen
import com.example.securediary.ui.security.SecurityViewModel
import com.example.securediary.ui.security.SetupPinScreen
import com.example.securediary.ui.settings.SettingsViewModel
import com.example.securediary.ui.theme.SecureDiaryTheme
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class SecureDiaryE2ETest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var authRepository: AuthRepository
    private lateinit var entryRepository: EntryRepository
    private lateinit var securityStateHolder: SecurityStateHolder
    private lateinit var biometricAuthHelper: BiometricAuthHelper
    private lateinit var clipboardHelper: ClipboardHelper
    private lateinit var pinHasher: PinHasher

    private val isPinSetFlow = MutableStateFlow(false)
    private val entriesList = mutableListOf<EntryEntity>()

    @Before
    fun setUp() {
        authRepository = mockk(relaxed = true)
        entryRepository = mockk(relaxed = true)
        securityStateHolder = SecurityStateHolder()
        biometricAuthHelper = mockk(relaxed = true)
        clipboardHelper = mockk(relaxed = true)
        pinHasher = PinHasher()

        every { biometricAuthHelper.checkBiometricStatus(any()) } returns BiometricStatus.AVAILABLE
        every { authRepository.isBiometricEnabled() } returns false
        every { authRepository.getAutoLockTimeoutSeconds() } returns 0L
        every { authRepository.getThemePreference() } returns 0

        every { authRepository.isPinSet() } answers { isPinSetFlow.value }
        every { authRepository.setPin(any()) } answers {
            isPinSetFlow.value = true
            true
        }

        every { entryRepository.getEntriesForMonth(any(), any()) } returns flowOf(entriesList)
        every { entryRepository.getAllEntries() } returns flowOf(entriesList)
        coEvery { entryRepository.getEntryByDateDirect(any()) } answers {
            val date = firstArg<LocalDate>()
            entriesList.firstOrNull { it.date == date }
        }
    }

    @Test
    fun coldStart_forcesPinSetup_andTransitionsToConfirmStep() {
        isPinSetFlow.value = false
        val securityViewModel = SecurityViewModel(authRepository, securityStateHolder, biometricAuthHelper)

        composeTestRule.setContent {
            SecureDiaryTheme {
                SetupPinScreen(viewModel = securityViewModel)
            }
        }

        // Verify Initial Setup Screen
        composeTestRule.onNodeWithText("Create Master PIN").assertIsDisplayed()
        composeTestRule.onNodeWithText("Your PIN secures full on-device database encryption.").assertIsDisplayed()

        // Enter 4 digits: 1 2 3 4
        composeTestRule.onNodeWithText("1").performClick()
        composeTestRule.onNodeWithText("2").performClick()
        composeTestRule.onNodeWithText("3").performClick()
        composeTestRule.onNodeWithText("4").performClick()

        // Verify Step 2 confirmation title is now visible
        composeTestRule.onNodeWithText("Confirm Your PIN").assertIsDisplayed()
    }

    @Test
    fun lockScreen_repeatedWrongPins_enforcesLockoutDisplay() {
        val securityViewModel = SecurityViewModel(authRepository, securityStateHolder, biometricAuthHelper)
        every { authRepository.verifyPin("0000") } returns com.example.securediary.data.repository.AuthResult.IncorrectPin(
            remainingAttempts = 0,
            isLockedOut = true,
            lockoutSeconds = 30L
        )

        composeTestRule.setContent {
            SecureDiaryTheme {
                LockScreen(
                    viewModel = securityViewModel,
                    biometricAuthHelper = biometricAuthHelper
                )
            }
        }

        composeTestRule.onNodeWithText("SecureDiary Locked").assertIsDisplayed()

        // Enter wrong pin: 0 0 0 0
        composeTestRule.onNodeWithText("0").performClick()
        composeTestRule.onNodeWithText("0").performClick()
        composeTestRule.onNodeWithText("0").performClick()
        composeTestRule.onNodeWithText("0").performClick()

        // Verify lockout message is displayed
        composeTestRule.onNodeWithText("Locked out. Try again in 30s").assertIsDisplayed()
    }

    @Test
    fun biometricToggle_reflectsAvailability() {
        val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        val settingsViewModel = SettingsViewModel(context, authRepository, biometricAuthHelper)

        composeTestRule.setContent {
            SecureDiaryTheme {
                com.example.securediary.ui.settings.SettingsScreen(
                    viewModel = settingsViewModel,
                    onNavigateBack = {}
                )
            }
        }

        composeTestRule.onNodeWithText("Biometric Unlock").assertIsDisplayed()
        composeTestRule.onNodeWithText("Unlock instantly using your biometric sensor").assertIsDisplayed()
    }
}
