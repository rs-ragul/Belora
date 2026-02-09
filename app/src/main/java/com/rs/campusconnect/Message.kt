package com.rs.campusconnect

import com.google.firebase.Timestamp

data class Message(
    val id: String = "",
    val senderId: String = "",
    val text: String = "",
    val type: String = "text",
    val rateTargetId: String = "",
    val rateTargetUsername: String = "",
    val requestedUserId: String = "",
    val postId: String = "",
    val createdAt: Timestamp? = null,
    val readAt: Timestamp? = null
)
