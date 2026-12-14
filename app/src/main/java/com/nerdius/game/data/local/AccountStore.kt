package com.nerdius.game.data.local

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Accounts stored on this device only. Passwords are kept as salted, iterated SHA-256 hashes,
 * never in plain text. The signed-in account is remembered in SharedPreferences.
 */
class AccountStore(context: Context) {
    @Serializable
    private data class Account(val email: String, val name: String, val salt: String, val hash: String)

    data class Session(val key: String, val name: String?)

    private val json = Json { ignoreUnknownKeys = true }
    private val file = File(context.filesDir, "accounts.json")
    private val prefs = context.getSharedPreferences("session", Context.MODE_PRIVATE)

    private fun load(): List<Account> =
        runCatching { json.decodeFromString<List<Account>>(file.readText()) }.getOrDefault(emptyList())

    private fun save(accounts: List<Account>) = file.writeText(json.encodeToString(accounts))

    /** The remembered session, or null when signed out. */
    fun currentSession(): Session? = prefs.getString(KEY_USER, null)?.let { Session(it, null) }

    /** Creates an account and signs in. Fails with a user-facing message. */
    fun signUp(name: String, email: String, password: String, confirm: String): Result<Session> {
        val cleanEmail = email.trim().lowercase()
        val cleanName = name.trim()
        when {
            cleanName.isEmpty() -> return failure("Please enter your name.")
            !EMAIL.matches(cleanEmail) -> return failure("Please enter a valid email.")
            password.length < 6 -> return failure("Password needs at least 6 characters.")
            password != confirm -> return failure("Passwords don't match.")
        }
        val accounts = load()
        if (accounts.any { it.email == cleanEmail }) return failure("An account with this email already exists.")
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }.toHex()
        save(accounts + Account(cleanEmail, cleanName, salt, hash(password, salt)))
        return Result.success(remember(Session(userKey(cleanEmail), cleanName)))
    }

    fun signIn(email: String, password: String): Result<Session> {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.isEmpty() || password.isEmpty()) return failure("Enter your email and password.")
        val account = load().firstOrNull { it.email == cleanEmail }
            ?: return failure("No account found for this email.")
        if (hash(password, account.salt) != account.hash) return failure("Wrong password.")
        return Result.success(remember(Session(userKey(cleanEmail), account.name)))
    }

    /** The email of a signed-in account, or null for the guest. */
    fun emailFor(key: String): String? = load().firstOrNull { userKey(it.email) == key }?.email

    fun continueAsGuest(): Session = remember(Session(GUEST, null))

    fun signOut() = prefs.edit().remove(KEY_USER).apply()

    private fun remember(session: Session): Session {
        prefs.edit().putString(KEY_USER, session.key).apply()
        return session
    }

    private fun failure(message: String) = Result.failure<Session>(IllegalArgumentException(message))

    companion object {
        const val GUEST = "guest"
        private const val KEY_USER = "user"
        private val EMAIL = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

        private fun userKey(email: String) = "u_" + sha256(email.toByteArray()).toHex().take(16)

        private fun hash(password: String, salt: String): String {
            var bytes = (salt + password).toByteArray()
            repeat(10_000) { bytes = sha256(bytes) }
            return bytes.toHex()
        }

        private fun sha256(bytes: ByteArray) = MessageDigest.getInstance("SHA-256").digest(bytes)
        private fun ByteArray.toHex() = joinToString("") { "%02x".format(it) }
    }
}
