package com.rs.campusconnect.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.rs.campusconnect.User
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class AuthViewModel : ViewModel() {

    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()

    private val _authState = MutableStateFlow<AuthState>(AuthState.LoggedOut)
    val authState: StateFlow<AuthState> = _authState

    sealed class AuthState {
        object LoggedOut : AuthState()
        object Loading : AuthState()
        object LoggedIn : AuthState()
        data class Error(val message: String) : AuthState()
    }

    fun login(email: String, password: String) {
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            try {
                auth.signInWithEmailAndPassword(email, password).await()
                _authState.value = AuthState.LoggedIn
            } catch (e: Exception) {
                _authState.value = AuthState.Error(e.message ?: "Login failed")
            }
        }
    }

    fun register(
        name: String,
        username: String,
        email: String,
        password: String
    ) {
        viewModelScope.launch {
            _authState.value = AuthState.Loading
            try {
                // 1. Check username uniqueness
                val usernameQuery = db.collection("users").whereEqualTo("username", username).get().await()
                if (!usernameQuery.isEmpty) {
                    _authState.value = AuthState.Error("Username is already taken.")
                    return@launch
                }

                // 2. Create Firebase Auth user
                val authResult = auth.createUserWithEmailAndPassword(email, password).await()
                val firebaseUser = authResult.user!!

                // 3. Create User object
                val user = User(
                    id = firebaseUser.uid,
                    name = name,
                    username = username,
                    email = email
                )

                // 4. Create Firestore user document
                db.collection("users").document(firebaseUser.uid).set(user).await()

                // 5. Success
                _authState.value = AuthState.LoggedIn

            } catch (e: Exception) {
                _authState.value = AuthState.Error(e.message ?: "Registration failed")
            }
        }
    }
}
