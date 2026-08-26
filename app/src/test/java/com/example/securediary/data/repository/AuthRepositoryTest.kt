package com.example.securediary.data.repository

import android.content.SharedPreferences
import com.example.securediary.data.security.CryptoManager
import com.example.securediary.data.security.PinHasher
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AuthRepositoryTest {

    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var editor: SharedPreferences.Editor
    private lateinit var cryptoManager: CryptoManager
    private lateinit var pinHasher: PinHasher
    private lateinit var authRepository: AuthRepositoryImpl

    private val prefMap = mutableMapOf<String, Any?>()

    @Before
    fun setUp() {
        prefMap.clear()
        sharedPreferences = mockk(relaxed = true)
        editor = mockk(relaxed = true)
        cryptoManager = mockk(relaxed = true)
        pinHasher = PinHasher()

        every { cryptoManager.encryptedPrefs } returns sharedPreferences

        every { sharedPreferences.edit() } returns editor
        every { editor.putString(any(), any()) } answers {
            prefMap[firstArg()] = secondArg<String>()
            editor
        }
        every { editor.putInt(any(), any()) } answers {
            prefMap[firstArg()] = secondArg<Int>()
            editor
        }
        every { editor.putLong(any(), any()) } answers {
            prefMap[firstArg()] = secondArg<Long>()
            editor
        }
        every { editor.putBoolean(any(), any()) } answers {
            prefMap[firstArg()] = secondArg<Boolean>()
            editor
        }
        every { editor.commit() } returns true
        every { editor.apply() } returns Unit

        every { sharedPreferences.contains(any()) } answers {
            prefMap.containsKey(firstArg())
        }
        every { sharedPreferences.getString(any(), any()) } answers {
            (prefMap[firstArg()] as? String) ?: secondArg()
        }
        every { sharedPreferences.getInt(any(), any()) } answers {
            (prefMap[firstArg()] as? Int) ?: secondArg()
        }
        every { sharedPreferences.getLong(any(), any()) } answers {
            (prefMap[firstArg()] as? Long) ?: secondArg()
        }
        every { sharedPreferences.getBoolean(any(), any()) } answers {
            (prefMap[firstArg()] as? Boolean) ?: secondArg()
        }

        authRepository = AuthRepositoryImpl(cryptoManager, pinHasher)
    }

    @Test
    fun isPinSet_initiallyFalse_thenTrueAfterSettingPin() {
        assertFalse(authRepository.isPinSet())

        val success = authRepository.setPin("1234")
        assertTrue(success)
        assertTrue(authRepository.isPinSet())
    }

    @Test
    fun verifyPin_withCorrectPin_returnsSuccess() {
        authRepository.setPin("4321")

        val result = authRepository.verifyPin("4321")
        assertEquals(AuthResult.Success, result)
    }

    @Test
    fun verifyPin_withWrongPin_decrementsRemainingAttempts() {
        authRepository.setPin("1234")

        val result = authRepository.verifyPin("9999")
        assertTrue(result is AuthResult.IncorrectPin)
        val incorrect = result as AuthResult.IncorrectPin
        assertEquals(4, incorrect.remainingAttempts)
        assertFalse(incorrect.isLockedOut)
    }

    @Test
    fun verifyPin_5ConsecutiveFailures_enforcesLockout() {
        authRepository.setPin("1234")

        for (i in 1..4) {
            val result = authRepository.verifyPin("0000")
            assertTrue(result is AuthResult.IncorrectPin)
            assertFalse((result as AuthResult.IncorrectPin).isLockedOut)
        }

        // 5th attempt should trigger lockout
        val fifthResult = authRepository.verifyPin("0000")
        assertTrue(fifthResult is AuthResult.IncorrectPin)
        val fifthIncorrect = fifthResult as AuthResult.IncorrectPin
        assertTrue(fifthIncorrect.isLockedOut)
        assertEquals(30L, fifthIncorrect.lockoutSeconds)

        // Subsequent attempt while locked out should return LockedOut
        val lockedResult = authRepository.verifyPin("1234")
        assertTrue(lockedResult is AuthResult.LockedOut)
    }

    @Test
    fun verifyPin_successfulUnlock_resetsFailedAttempts() {
        authRepository.setPin("1234")

        // 2 failures
        authRepository.verifyPin("0000")
        authRepository.verifyPin("0000")

        // 1 success
        val successResult = authRepository.verifyPin("1234")
        assertEquals(AuthResult.Success, successResult)

        // Next failure should have full 4 remaining attempts again
        val nextFail = authRepository.verifyPin("0000") as AuthResult.IncorrectPin
        assertEquals(4, nextFail.remainingAttempts)
    }
}
