package com.rs.campusconnect.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.rs.campusconnect.User
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class QRRequestViewModel : ViewModel() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private val _owner = MutableStateFlow<User?>(null)
    val owner = _owner.asStateFlow()

    private val _requestState = MutableStateFlow<RequestState>(RequestState.Idle)
    val requestState = _requestState.asStateFlow()

    sealed class RequestState {
        object Idle : RequestState()
        object Sending : RequestState()
        object Sent : RequestState()
        data class Error(val message: String) : RequestState()
    }

    fun findOwnerByUsername(username: String) {
        viewModelScope.launch {
            try {
                val snapshot = db.collection("users").whereEqualTo("username", username).limit(1).get().await()
                if (snapshot.isEmpty) {
                    _requestState.value = RequestState.Error("User not found.")
                    return@launch
                }
                _owner.value = snapshot.documents.first().toObject(User::class.java)?.copy(id = snapshot.documents.first().id)
            } catch (e: Exception) {
                _requestState.value = RequestState.Error(e.message ?: "Error finding owner.")
            }
        }
    }

    fun sendChatRequest(message: String) {
        viewModelScope.launch {
            _requestState.value = RequestState.Sending
            val ownerUser = _owner.value ?: return@launch
            val currentUser = auth.currentUser ?: return@launch

            try {
                val requesterDoc = db.collection("users").document(currentUser.uid).get().await()
                val requesterUsername = requesterDoc.getString("username") ?: "unknown"

                val request = hashMapOf(
                    "postId" to "qr_scan_${System.currentTimeMillis()}",
                    "postOwnerId" to ownerUser.id,
                    "requesterId" to currentUser.uid,
                    "requesterUsername" to requesterUsername,
                    "messagePreview" to message,
                    "status" to "pending",
                    "createdAt" to FieldValue.serverTimestamp()
                )

                db.collection("chat_requests").add(request).await()
                _requestState.value = RequestState.Sent
            } catch (e: Exception) {
                _requestState.value = RequestState.Error(e.message ?: "Failed to send request.")
            }
        }
    }
}
