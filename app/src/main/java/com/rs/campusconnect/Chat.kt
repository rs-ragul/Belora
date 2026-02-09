package com.rs.campusconnect

import com.google.firebase.Timestamp

data class Chat(
    val id: String = "",
    val postId: String = "",
    val participants: List<String> = emptyList(),
    val expiresAt: Timestamp? = null,
    val createdAt: Timestamp? = null
)
