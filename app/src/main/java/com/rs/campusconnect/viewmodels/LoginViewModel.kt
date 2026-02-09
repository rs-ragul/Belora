package com.rs.campusconnect.viewmodels

import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore

enum class GoogleAuthFlow {
    LOGIN,
    SIGNUP
}

class LoginViewModel : ViewModel() {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()

    fun login(
        email: String,
        password: String,
        onResult: (success: Boolean, message: String) -> Unit
    ) {
        // Trim inputs
        val trimmedEmail = email.trim()
        val trimmedPassword = password.trim()

        if (trimmedEmail.isBlank() || trimmedPassword.isBlank()) {
            onResult(false, "Enter email and password")
            return
        }

        // Sign in with Firebase
        try {
            auth.signInWithEmailAndPassword(trimmedEmail, trimmedPassword)
                .addOnSuccessListener { authResult ->
                    val user = authResult.user
                    if (user != null) {
                        user.reload()
                            .addOnSuccessListener {
                                if (!user.isEmailVerified) {
                                    auth.signOut()
                                    onResult(false, "Please verify your email before signing in.")
                                    return@addOnSuccessListener
                                }

                                // Check if account is suspended
                                db.collection("users").document(user.uid).get()
                                    .addOnSuccessListener { document ->
                                        val reportCount = document.getLong("reportCount") ?: 0L
                                        if (reportCount >= 5) {
                                            // Account is suspended
                                            auth.signOut()
                                            onResult(false, "Your account has been suspended due to multiple reports")
                                        } else {
                                            // Login successful
                                            onResult(true, "Login successful")
                                        }
                                    }
                                    .addOnFailureListener {
                                        auth.signOut()
                                        onResult(false, "Could not verify user profile. Please try again")
                                    }
                            }
                            .addOnFailureListener {
                                auth.signOut()
                                onResult(false, "Could not verify email status. Please try again")
                            }
                    } else {
                        onResult(false, "Authentication failed")
                    }
                }
                .addOnFailureListener { exception ->
                    onResult(false, mapAuthError(exception.message))
                }
        } catch (_: IllegalArgumentException) {
            onResult(false, "Enter email and password")
        }
    }

    fun resendVerificationEmail(
        email: String,
        password: String,
        onResult: (success: Boolean, message: String) -> Unit
    ) {
        val trimmedEmail = email.trim()
        val trimmedPassword = password.trim()
        if (trimmedEmail.isBlank() || trimmedPassword.isBlank()) {
            onResult(false, "Enter email and password to resend verification")
            return
        }

        try {
            auth.signInWithEmailAndPassword(trimmedEmail, trimmedPassword)
                .addOnSuccessListener { authResult ->
                    val user = authResult.user
                    if (user == null) {
                        onResult(false, "Authentication failed")
                        return@addOnSuccessListener
                    }

                    user.reload()
                        .addOnSuccessListener {
                            if (user.isEmailVerified) {
                                auth.signOut()
                                onResult(true, "Email is already verified. Please sign in.")
                                return@addOnSuccessListener
                            }

                            user.sendEmailVerification()
                                .addOnSuccessListener {
                                    auth.signOut()
                                    onResult(true, "Verification email sent. Please check your inbox.")
                                }
                                .addOnFailureListener { e ->
                                    auth.signOut()
                                    onResult(false, "Failed to send verification email: ${e.message}")
                                }
                        }
                        .addOnFailureListener {
                            auth.signOut()
                            onResult(false, "Could not verify email status. Please try again")
                        }
                }
                .addOnFailureListener { exception ->
                    onResult(false, mapAuthError(exception.message))
                }
        } catch (_: IllegalArgumentException) {
            onResult(false, "Enter email and password to resend verification")
        }
    }

    private fun mapAuthError(raw: String?): String {
        return when {
            raw?.contains("no user record", true) == true -> "Email not found"
            raw?.contains("password is invalid", true) == true -> "Invalid password"
            raw?.contains("invalid credential", true) == true -> "Invalid email or password"
            else -> "Login failed: ${raw ?: "Unknown error"}"
        }
    }

    fun loginWithGoogle(
        idToken: String,
        flow: GoogleAuthFlow = GoogleAuthFlow.LOGIN,
        onResult: (success: Boolean, message: String) -> Unit
    ) {
        if (idToken.isBlank()) {
            onResult(false, "Google sign-in failed. Missing token.")
            return
        }

        val credential = GoogleAuthProvider.getCredential(idToken, null)
        auth.signInWithCredential(credential)
            .addOnSuccessListener { authResult ->
                val user = authResult.user
                if (user == null) {
                    onResult(false, "Google authentication failed")
                    return@addOnSuccessListener
                }

                val isNewUser = authResult.additionalUserInfo?.isNewUser == true
                if (flow == GoogleAuthFlow.LOGIN && isNewUser) {
                    user.delete()
                        .addOnCompleteListener {
                            auth.signOut()
                            onResult(false, "Complete registration first. Use Sign up with Google.")
                        }
                    return@addOnSuccessListener
                }

                db.collection("users").document(user.uid).get()
                    .addOnSuccessListener { document ->
                        if (flow == GoogleAuthFlow.LOGIN && !document.exists()) {
                            auth.signOut()
                            onResult(false, "Complete registration first. Use Sign up with Google.")
                            return@addOnSuccessListener
                        }

                        val reportCount = document.getLong("reportCount") ?: 0L
                        if (reportCount >= 5) {
                            auth.signOut()
                            onResult(false, "Your account has been suspended due to multiple reports")
                        } else {
                            onResult(true, "Login successful")
                        }
                    }
                    .addOnFailureListener {
                        auth.signOut()
                        onResult(false, "Could not verify user profile. Please try again")
                    }
            }
            .addOnFailureListener { e ->
                onResult(false, "Google sign-in failed: ${e.message}")
            }
    }
}
