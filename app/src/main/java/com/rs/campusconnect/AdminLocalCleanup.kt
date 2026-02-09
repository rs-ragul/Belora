package com.rs.campusconnect

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await

object AdminLocalCleanup {
	private const val CHUNK_SIZE = 300L
	private val db: FirebaseFirestore
		get() = FirebaseFirestore.getInstance()

	suspend fun deletePostFirestoreData(
		postId: String,
		adminId: String? = null,
		reason: String? = null
	) {
		if (postId.isBlank()) return

		val postRef = db.collection("posts").document(postId)
		val postSnapshot = postRef.get().await()
		val targetUserId = postSnapshot.getString("userId").orEmpty()

		deleteQueryDocs(db.collection("chat_requests").whereEqualTo("postId", postId))

		val chats = db.collection("chats")
			.whereEqualTo("postId", postId)
			.get()
			.await()
		chats.documents.forEach { deleteChatThread(it.reference.path) }

		if (postSnapshot.exists()) {
			postRef.delete().await()
		}

		if (!adminId.isNullOrBlank() && targetUserId.isNotBlank() && targetUserId != adminId) {
			sendAdminNotice(adminId, targetUserId, reason)
		}
	}

	suspend fun deleteUserFirestoreData(userId: String) {
		if (userId.isBlank()) return

		val userPosts = db.collection("posts")
			.whereEqualTo("userId", userId)
			.get()
			.await()

		userPosts.documents.forEach { postDoc ->
			deletePostFirestoreData(postId = postDoc.id)
		}

		deleteQueryDocs(db.collection("chat_requests").whereEqualTo("requesterId", userId))
		deleteQueryDocs(db.collection("chat_requests").whereEqualTo("postOwnerId", userId))
		deleteQueryDocs(db.collection("reports").whereEqualTo("reporterId", userId))
		deleteQueryDocs(db.collection("reports").whereEqualTo("reportedUserId", userId))

		val userChats = db.collection("chats")
			.whereArrayContains("participants", userId)
			.get()
			.await()
		userChats.documents.forEach { deleteChatThread(it.reference.path) }

		db.collection("users").document(userId).delete().await()
	}

	private suspend fun deleteChatThread(chatPath: String) {
		val chatRef = db.document(chatPath)
		deleteCollectionDocs(chatRef.collection("messages").limit(CHUNK_SIZE))
		chatRef.delete().await()
	}

	private suspend fun deleteQueryDocs(baseQuery: Query) {
		while (true) {
			val snapshot = baseQuery.limit(CHUNK_SIZE).get().await()
			if (snapshot.isEmpty) break
			val batch = db.batch()
			snapshot.documents.forEach { batch.delete(it.reference) }
			batch.commit().await()
		}
	}

	private suspend fun deleteCollectionDocs(baseQuery: Query) {
		while (true) {
			val snapshot = baseQuery.get().await()
			if (snapshot.isEmpty) break
			val batch = db.batch()
			snapshot.documents.forEach { batch.delete(it.reference) }
			batch.commit().await()
		}
	}

	private suspend fun sendAdminNotice(adminId: String, targetUserId: String, reason: String?) {
		val chats = db.collection("chats")
			.whereArrayContains("participants", adminId)
			.get()
			.await()

		val existing = chats.documents.firstOrNull { doc ->
			val participants = doc.get("participants") as? List<*>
			participants?.contains(targetUserId) == true
		}

		val chatRef = if (existing != null) {
			existing.reference
		} else {
			db.collection("chats").add(
				hashMapOf(
					"participants" to listOf(adminId, targetUserId),
					"createdAt" to FieldValue.serverTimestamp()
				)
			).await()
		}

		chatRef.collection("messages").add(
			hashMapOf(
				"senderId" to adminId,
				"text" to (reason ?: "Your post is deleted for some reason. If this is not please report an issue from your profile page."),
				"type" to "admin_notice",
				"createdAt" to FieldValue.serverTimestamp(),
				"readAt" to null
			)
		).await()
	}
}
