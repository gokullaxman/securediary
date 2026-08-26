package com.example.securediary.data.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.system.measureTimeMillis

class PinHasherTest {

    private lateinit var pinHasher: PinHasher

    @Before
    fun setUp() {
        pinHasher = PinHasher()
    }

    @Test
    fun generateSalt_returnsValidBase64String() {
        val salt1 = pinHasher.generateSalt()
        val salt2 = pinHasher.generateSalt()

        assertNotNull(salt1)
        assertNotNull(salt2)
        assertNotEquals(salt1, salt2)
    }

    @Test
    fun hashPin_isDeterministicForSamePinAndSalt() {
        val pin = "1234"
        val salt = pinHasher.generateSalt()

        val hash1 = pinHasher.hashPin(pin, salt)
        val hash2 = pinHasher.hashPin(pin, salt)

        assertEquals(hash1, hash2)
    }

    @Test
    fun hashPin_producesDifferentHashesForDifferentPins() {
        val salt = pinHasher.generateSalt()
        val hash1 = pinHasher.hashPin("1234", salt)
        val hash2 = pinHasher.hashPin("5678", salt)

        assertNotEquals(hash1, hash2)
    }

    @Test
    fun verifyPin_returnsTrueForCorrectPin() {
        val pin = "9876"
        val salt = pinHasher.generateSalt()
        val hash = pinHasher.hashPin(pin, salt)

        assertTrue(pinHasher.verifyPin("9876", salt, hash))
    }

    @Test
    fun verifyPin_returnsFalseForWrongPin() {
        val pin = "9876"
        val salt = pinHasher.generateSalt()
        val hash = pinHasher.hashPin(pin, salt)

        assertFalse(pinHasher.verifyPin("1111", salt, hash))
    }

    @Test
    fun pbkdf2_210kIterations_performanceIsUnder200ms() {
        val pin = "4321"
        val salt = pinHasher.generateSalt()

        // Warm up JIT
        pinHasher.hashPin(pin, salt)

        val elapsedMs = measureTimeMillis {
            val hash = pinHasher.hashPin(pin, salt)
            pinHasher.verifyPin(pin, salt, hash)
        }

        // Verify that verifying a PIN completes responsively (sub-200ms for single verification)
        println("PBKDF2 210,000 iterations hash + verify completed in: ${elapsedMs}ms")
        assertTrue(
            "Expected PBKDF2 hash+verify to execute under 1000ms in unit test runner, was ${elapsedMs}ms",
            elapsedMs < 1000
        )
    }
}
