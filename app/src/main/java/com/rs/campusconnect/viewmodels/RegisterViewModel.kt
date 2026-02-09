package com.rs.campusconnect.viewmodels

import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class RegisterViewModel : ViewModel() {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()

    fun register(
        fullName: String,
        email: String,
        password: String,
        onResult: (success: Boolean, message: String) -> Unit
    ) {
        // Create Firebase user
        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener { authResult ->
                val user = authResult.user
                if (user != null) {
                    // Create user document in Firestore
                    val userData = hashMapOf(
                        "fullName" to fullName,
                        "email" to email,
                        "createdAt" to System.currentTimeMillis(),
                        "reportCount" to 0L,
                        "ratings" to emptyList<Any>(),
                        "isSuspended" to false
                    )

                    db.collection("users").document(user.uid).set(userData)
                        .addOnSuccessListener {
                            onResult(true, "Account created successfully")
                        }
                        .addOnFailureListener { 
                            // Clean up auth user if Firestore fails
                            user.delete()
                            onResult(false, "Could not create user profile")
                        }
                } else {
                    onResult(false, "Authentication failed")
                }
            }
            .addOnFailureListener { exception ->
                val message = when {
                    exception.message?.contains("already in use") == true -> "Email already registered"
                    exception.message?.contains("weak") == true -> "Password is too weak"
                    else -> "Registration failed: ${exception.message}"
                }
                onResult(false, message)
            }
    }
}
