package com.rs.campusconnect

import com.google.firebase.firestore.DocumentSnapshot

object ProfileCompletionPolicy {

	private val placeholderUsernames = setOf(
		"username",
		"unknown"
	)

	fun needsSetup(doc: DocumentSnapshot?): Boolean {
		if (doc == null || !doc.exists()) return true
		val name = doc.getString("name")?.trim().orEmpty()
		val usernameRaw = doc.getString("username")?.trim().orEmpty()
		val username = usernameRaw.removePrefix("@").trim().lowercase()
		return name.isBlank() || username.isBlank() || placeholderUsernames.contains(username)
	}
}
