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
			sendPostDeletionNotification(adminId, targetUserId, postId, reason)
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

	suspend fun sendPostDeletionNotification(
		adminId: String,
		targetUserId: String,
		postId: String,
		reason: String? = null
	) {
		val message = reason ?: "Your post was removed. If this is a mistake, report an issue from your profile page."
		db.collection("user_notifications").add(
			hashMapOf(
				"userId" to targetUserId,
				"type" to "admin_post_deleted",
				"title" to "Post removed",
				"message" to message,
				"postId" to postId,
				"createdAt" to FieldValue.serverTimestamp(),
				"createdBy" to adminId
			)
		).await()
	}
}
