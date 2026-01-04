package com.rs.campusconnect.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.rs.campusconnect.ChatRequest
import com.rs.campusconnect.Message
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.Calendar

class ChatViewModel : ViewModel() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private val _chatRequests = MutableStateFlow<List<ChatRequest>>(emptyList())
    val chatRequests = _chatRequests.asStateFlow()

    private val _messages = MutableStateFlow<List<Message>>(emptyList())
    val messages = _messages.asStateFlow()

    fun fetchChatRequests() {
        viewModelScope.launch {
            val userId = auth.currentUser?.uid ?: return@launch
            db.collection("chat_requests")
                .whereEqualTo("postOwnerId", userId)
                .whereEqualTo("status", "pending")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener { snapshot, _ ->
                    _chatRequests.value = snapshot?.toObjects(ChatRequest::class.java)?.mapIndexed { index, chatRequest ->
                        chatRequest.copy(id = snapshot.documents[index].id)
                    } ?: emptyList()
                }
        }
    }

    fun acceptChatRequest(request: ChatRequest, onComplete: (String) -> Unit) {
        viewModelScope.launch {
            try {
                val newChat = hashMapOf(
                    "postId" to request.postId,
                    "participants" to listOf(request.postOwnerId, request.requesterId),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "expiresAt" to Calendar.getInstance().apply { add(Calendar.HOUR, 24) }.time
                )
                val chatDoc = db.collection("chats").add(newChat).await()
                db.collection("chat_requests").document(request.id).update("status", "accepted").await()
                onComplete(chatDoc.id)
            } catch (e: Exception) {
                // Handle error
            }
        }
    }

    fun rejectChatRequest(request: ChatRequest) {
        viewModelScope.launch {
            db.collection("chat_requests").document(request.id).update("status", "rejected")
        }
    }

    fun listenForMessages(chatId: String) {
        db.collection("chats").document(chatId).collection("messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .addSnapshotListener { snapshot, _ ->
                _messages.value = snapshot?.toObjects(Message::class.java) ?: emptyList()
            }
    }

    fun sendMessage(chatId: String, text: String) {
        val userId = auth.currentUser?.uid ?: return
        val message = hashMapOf(
            "senderId" to userId,
            "text" to text,
            "createdAt" to FieldValue.serverTimestamp(),
            "readAt" to null
        )
        db.collection("chats").document(chatId).collection("messages").add(message)
    }
}
