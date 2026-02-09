package com.rs.campusconnect.viewmodels

import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class ProfileViewModel : ViewModel() {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()

    fun loadUserProfile(onProfileLoaded: (ProfileData) -> Unit) {
        val userId = auth.currentUser?.uid ?: return

        db.collection("users").document(userId).get()
            .addOnSuccessListener { document ->
                val profileData = ProfileData(
                    userId = userId,
                    fullName = document.getString("fullName") ?: "User",
                    email = document.getString("email") ?: "",
                    createdAt = document.getLong("createdAt") ?: 0L,
                    ratings = (document.get("ratings") as? List<*>)?.size ?: 0
                )
                onProfileLoaded(profileData)
            }
            .addOnFailureListener { 
                // Handle error
            }
    }

    fun downloadQRCode(userId: String, onSuccess: () -> Unit, onError: (String) -> Unit) {
        // TODO: Implement QR code generation and download
        // Using QR code library (e.g., ZXing)
        onSuccess()
    }
}

data class ProfileData(
    val userId: String,
    val fullName: String,
    val email: String,
    val createdAt: Long,
    val ratings: Int
)
