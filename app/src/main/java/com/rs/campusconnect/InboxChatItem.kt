package com.rs.campusconnect

import com.google.firebase.Timestamp

data class InboxChatItem(
    val chatId: String = "",
    val otherUserId: String = "",
    val otherUsername: String = "",
    val lastMessage: String = "",
    val lastMessageAt: Timestamp? = null,
    val hasUnread: Boolean = false
)
