package realskincare.app.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.auth.userProfileChangeRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Handles Firebase Authentication with Email/Password sign-up, sign-in, password reset,
 * email verification, and reactive authentication state observation.
 */
class AuthRepository(
    private val auth: FirebaseAuth = Firebase.auth,
) {
    /**
     * Emits the current [FirebaseUser] whenever Firebase Auth state changes.
     */
    fun observeAuthState(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    /**
     * Creates a new Email/Password user and optionally sets their Auth display name.
     */
    suspend fun signUpWithEmail(
        email: String,
        password: String,
        displayName: String? = null,
    ): FirebaseUser {
        val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
        val user = checkNotNull(result.user) { "Firebase Auth returned null user on sign-up." }

        val normalizedName = AuthInputValidator.normalizeDisplayName(displayName)
        if (normalizedName != null) {
            val profileUpdates = userProfileChangeRequest {
                this.displayName = normalizedName
            }
            user.updateProfile(profileUpdates).await()
        }
        return user
    }

    /**
     * Signs in an existing user with Email/Password credentials.
     */
    suspend fun signInWithEmail(
        email: String,
        password: String,
    ): FirebaseUser {
        val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
        return checkNotNull(result.user) { "Firebase Auth returned null user on sign-in." }
    }

    /**
     * Sends a password reset email via Firebase Auth.
     */
    suspend fun sendPasswordResetEmail(email: String) {
        auth.sendPasswordResetEmail(email.trim()).await()
    }

    /**
     * Sends a verification email to the currently signed-in user if not already verified.
     */
    suspend fun sendEmailVerification() {
        val user = auth.currentUser ?: return
        if (!user.isEmailVerified) {
            user.sendEmailVerification().await()
        }
    }

    /**
     * Refreshes the signed-in user's profile and email verification flags from Firebase Auth.
     */
    suspend fun reloadCurrentUser(): FirebaseUser? {
        val user = auth.currentUser ?: return null
        user.reload().await()
        return auth.currentUser
    }

    /**
     * Updates the current user's Auth display name when signed in.
     */
    suspend fun updateAuthDisplayName(displayName: String?) {
        val user = auth.currentUser ?: return
        val normalizedName = AuthInputValidator.normalizeDisplayName(displayName)
        val profileUpdates = userProfileChangeRequest {
            this.displayName = normalizedName
        }
        user.updateProfile(profileUpdates).await()
    }

    /**
     * Signs out the currently authenticated user.
     */
    fun signOut() {
        auth.signOut()
    }
}
