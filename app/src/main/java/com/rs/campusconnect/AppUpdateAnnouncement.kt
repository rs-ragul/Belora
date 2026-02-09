package com.rs.campusconnect

import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

object AppUpdateAnnouncement {
	const val COLLECTION = "announcements"
	const val TYPE_APP_UPDATE = "app_update"
	const val DEFAULT_URL = "https://rscreationstech.vercel.app/apps/belora-lost-and-found"
	const val DEFAULT_TITLE = "New Belora update available"
	const val DEFAULT_MESSAGE = "A new update is available. Tap Download to get the latest version."

	fun publish(
		db: FirebaseFirestore,
		adminUser: FirebaseUser,
		onResult: (Boolean, String) -> Unit
	) {
		val payload = hashMapOf(
			"type" to TYPE_APP_UPDATE,
			"title" to DEFAULT_TITLE,
			"message" to DEFAULT_MESSAGE,
			"url" to DEFAULT_URL,
			"createdAt" to FieldValue.serverTimestamp(),
			"createdBy" to adminUser.uid
		)

		db.collection(COLLECTION)
			.add(payload)
			.addOnSuccessListener {
				onResult(true, "Update notification sent to users")
			}
			.addOnFailureListener { e ->
				onResult(false, e.message ?: "Failed to send update notification")
			}
	}
}
