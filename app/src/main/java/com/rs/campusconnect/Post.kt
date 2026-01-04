package com.rs.campusconnect

import com.google.firebase.Timestamp

data class Post(
    var id: String = "",
    var title: String = "",
    var description: String = "",
    var location: String = "",
    var type: String = "",          // "lost" or "found"
    var userId: String = "",
    var username: String = "",
    var imageUrl: String? = null,
    var resolved: Boolean = false,
    var timestamp: Timestamp? = null
)
