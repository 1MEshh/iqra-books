package com.iqra.books.data.remote

import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.auth.auth
import com.iqra.books.data.model.AuthUser
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import java.util.UUID

class RecentLoginRequiredException : Exception("Recent login required to delete account.")

class AuthRepository {

    companion object {
        private val EMAIL_REGEX = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    }

    val isFirebaseConfigured: Boolean = FirebaseConfigGuard.isConfigured()

    private val auth: FirebaseAuth? = if (isFirebaseConfigured) Firebase.auth else null

    private val _currentUserFlow = MutableStateFlow<AuthUser?>(auth?.currentUser?.toAuthUser())
    val currentUserFlow: StateFlow<AuthUser?> = _currentUserFlow.asStateFlow()

    private val authStateListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
        _currentUserFlow.value = firebaseAuth.currentUser?.toAuthUser()
    }

    init {
        auth?.addAuthStateListener(authStateListener)
    }

    suspend fun signInWithEmail(email: String, password: String): Result<AuthUser> {
        val cleanEmail = email.trim()
        if (!EMAIL_REGEX.matches(cleanEmail) || password.isEmpty()) {
            return Result.failure(IllegalArgumentException("Please enter a valid email and password."))
        }

        if (!isFirebaseConfigured || auth == null) {
            val localUser = AuthUser(
                uid = "preview-${cleanEmail.hashCode().toUInt()}",
                displayName = cleanEmail.substringBefore("@").ifBlank { "Iqra Reader" },
                email = cleanEmail,
                isGuest = false
            )
            _currentUserFlow.value = localUser
            return Result.success(localUser)
        }

        val firebaseAuth = auth ?: return Result.failure(IllegalStateException("Firebase Auth unavailable."))
        return try {
            val result = firebaseAuth.signInWithEmailAndPassword(cleanEmail, password).await()
            val user = result.user?.toAuthUser()
                ?: throw IllegalStateException("Authentication succeeded without a user.")
            _currentUserFlow.value = user
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(IllegalStateException(mapFriendlyAuthError(e)))
        }
    }

    suspend fun signUpWithEmail(name: String, email: String, password: String): Result<AuthUser> {
        val cleanName = name.trim()
        val cleanEmail = email.trim()
        if (cleanName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Display name is required."))
        }
        if (!EMAIL_REGEX.matches(cleanEmail) || password.length < 6) {
            return Result.failure(IllegalArgumentException("Please enter a valid email and a password of at least 6 characters."))
        }

        if (!isFirebaseConfigured || auth == null) {
            val localUser = AuthUser(
                uid = "preview-${UUID.randomUUID().toString().take(8)}",
                displayName = cleanName,
                email = cleanEmail,
                isGuest = false
            )
            _currentUserFlow.value = localUser
            return Result.success(localUser)
        }

        val firebaseAuth = auth ?: return Result.failure(IllegalStateException("Firebase Auth unavailable."))
        return try {
            val result = firebaseAuth.createUserWithEmailAndPassword(cleanEmail, password).await()
            val firebaseUser = result.user
                ?: throw IllegalStateException("Account creation succeeded without a user.")
            val profileUpdates = UserProfileChangeRequest.Builder()
                .setDisplayName(cleanName)
                .build()
            firebaseUser.updateProfile(profileUpdates).await()
            val updated = AuthUser(
                uid = firebaseUser.uid,
                displayName = cleanName,
                email = firebaseUser.email ?: cleanEmail,
                isGuest = false
            )
            _currentUserFlow.value = updated
            Result.success(updated)
        } catch (e: Exception) {
            Result.failure(IllegalStateException(mapFriendlyAuthError(e)))
        }
    }

    suspend fun signInAsGuest(): Result<AuthUser> {
        if (!isFirebaseConfigured || auth == null) {
            val guestUser = AuthUser(
                uid = "preview-guest-${UUID.randomUUID().toString().take(8)}",
                displayName = "Guest Reader",
                email = null,
                isGuest = true
            )
            _currentUserFlow.value = guestUser
            return Result.success(guestUser)
        }

        val firebaseAuth = auth ?: return Result.failure(IllegalStateException("Firebase Auth unavailable."))
        return runCatching {
            val result = firebaseAuth.signInAnonymously().await()
            val user = result.user?.toAuthUser()
                ?: throw IllegalStateException("Guest sign-in succeeded without a user.")
            _currentUserFlow.value = user
            user
        }
    }

    fun signOut() {
        auth?.signOut()
        _currentUserFlow.value = null
    }

    suspend fun deleteAccount(reauthPassword: String? = null): Result<Unit> {
        if (!isFirebaseConfigured || auth == null) {
            _currentUserFlow.value = null
            return Result.success(Unit)
        }

        val user = auth.currentUser
            ?: return Result.failure(IllegalStateException("No signed-in user."))

        return try {
            if (!reauthPassword.isNullOrBlank() && !user.email.isNullOrBlank()) {
                val credential = EmailAuthProvider.getCredential(user.email!!, reauthPassword)
                user.reauthenticate(credential).await()
            }
            user.delete().await()
            _currentUserFlow.value = null
            Result.success(Unit)
        } catch (_: FirebaseAuthRecentLoginRequiredException) {
            Result.failure(RecentLoginRequiredException())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun mapFriendlyAuthError(e: Exception): String = when (e) {
        is FirebaseAuthInvalidUserException -> "No account found with this email address."
        is FirebaseAuthInvalidCredentialsException -> "Incorrect email or password."
        is FirebaseAuthUserCollisionException -> "An account with this email already exists."
        is FirebaseAuthWeakPasswordException -> "Password must be at least 6 characters."
        is FirebaseNetworkException -> "Network error. Please check your internet connection."
        else -> "Authentication failed. Please try again."
    }

    private fun FirebaseUser.toAuthUser(): AuthUser {
        val resolvedName = when {
            !displayName.isNullOrBlank() -> displayName!!
            isAnonymous -> "Guest Reader"
            !email.isNullOrBlank() -> email!!.substringBefore("@")
            else -> "Iqra Reader"
        }
        return AuthUser(
            uid = uid,
            displayName = resolvedName,
            email = email,
            isGuest = isAnonymous
        )
    }
}
