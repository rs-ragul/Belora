package com.rs.campusconnect.viewmodel

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class HomeViewModel : ViewModel() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    val displayName = mutableStateOf("User")

    init {
        fetchUserName()
    }

    private fun fetchUserName() {
        auth.currentUser?.let { user ->
            db.collection("users").document(user.uid).get()
                .addOnSuccessListener { document ->
                    displayName.value = document.getString("name") ?: "User"
                }
                .addOnFailureListener {
                    displayName.value = "User" // Default to "User" on failure
                }
        }
    }
}
