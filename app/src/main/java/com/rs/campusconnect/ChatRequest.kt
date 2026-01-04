package com.rs.campusconnect

import com.google.firebase.Timestamp

data class ChatRequest(
    val id: String = "",
    val postId: String = "",
    val postOwnerId: String = "",
    val requesterId: String = "",
    val requesterUsername: String = "",
    val messagePreview: String = "",
    val status: String = "pending", // pending, accepted, rejected
    val createdAt: Timestamp? = null
)
