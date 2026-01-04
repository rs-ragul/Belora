package com.rs.campusconnect

// Force overwrite to fix build error
data class User(
    val id: String = "",
    val username: String = "",
    val name: String = "",
    val email: String = "",
    val postsCreated: Int = 0,
    val ratingSum: Double = 0.0,
    val ratingCount: Long = 0L,
    val reportCount: Int = 0,
    val successfulHelps: Int = 0,
    val qrCodeUrl: String = ""
)
