package com.rs.campusconnect

object AdminConfig {
	// Replace with your admin email(s)
	private val ADMIN_EMAILS = setOf(
		"rscreations.tech@gmail.com"
	)

	fun isAdminEmail(email: String?): Boolean {
		val normalized = email?.trim()?.lowercase() ?: return false
		return ADMIN_EMAILS.contains(normalized)
	}
}
