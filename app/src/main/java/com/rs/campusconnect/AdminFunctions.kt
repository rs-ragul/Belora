package com.rs.campusconnect

import com.google.firebase.functions.FirebaseFunctions
import kotlinx.coroutines.tasks.await

object AdminFunctions {
	private val functions: FirebaseFunctions by lazy { FirebaseFunctions.getInstance() }

	suspend fun deletePost(postId: String, reason: String? = null) {
		val data = hashMapOf<String, Any>(
			"postId" to postId
		)
		if (!reason.isNullOrBlank()) data["reason"] = reason
		functions
			.getHttpsCallable("adminDeletePost")
			.call(data)
			.await()
	}

	suspend fun deleteUserCompletely(userId: String) {
		val data = hashMapOf<String, Any>(
			"uid" to userId
		)
		functions
			.getHttpsCallable("adminDeleteUserCompletely")
			.call(data)
			.await()
	}
}
