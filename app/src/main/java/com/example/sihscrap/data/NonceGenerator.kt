package com.example.sihscrap.data

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID

object NonceGenerator {
    fun generateBatchNonce(latitude: Double, longitude: Double, deviceUuid: UUID): String {
        val epochMillis = System.currentTimeMillis()
        val randomBytes = ByteArray(16)
        SecureRandom().nextBytes(randomBytes)
        val randomHex = randomBytes.joinToString("") { "%02x".format(it) }

        val rawInput = "$latitude,$longitude:$deviceUuid:$epochMillis:$randomHex"
        val digest = MessageDigest.getInstance("SHA-256")
        val hashBytes = digest.digest(rawInput.toByteArray(Charsets.UTF_8))
        return hashBytes.joinToString("") { "%02x".format(it) }
    }
}
