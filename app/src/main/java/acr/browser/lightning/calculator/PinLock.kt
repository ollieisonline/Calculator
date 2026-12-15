/*
 * Copyright 2014 A.C.R. Development
 */
package acr.browser.lightning.calculator

import java.security.MessageDigest

/**
 * Hashes and verifies the PIN code that unlocks the browser behind the calculator disguise.
 */
object PinLock {

    const val DEFAULT_PIN = "1234"

    private const val SALT = "acr.browser.lightning.calculator.pin"

    fun hash(pin: String): String = MessageDigest
        .getInstance("SHA-256")
        .digest((SALT + pin).toByteArray(Charsets.UTF_8))
        .joinToString(separator = "") { "%02x".format(it) }

    fun isPinValid(pin: String, storedHash: String): Boolean = if (storedHash.isEmpty()) {
        pin == DEFAULT_PIN
    } else {
        MessageDigest.isEqual(
            hash(pin).toByteArray(Charsets.UTF_8),
            storedHash.toByteArray(Charsets.UTF_8)
        )
    }
}
