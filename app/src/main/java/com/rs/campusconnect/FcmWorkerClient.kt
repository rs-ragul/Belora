package com.rs.campusconnect

import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

object FcmWorkerClient {
	private val client = OkHttpClient()
	private const val tag = "FcmWorkerClient"

	fun sendChatRequest(targetUserId: String, requester: String, preview: String) {
		send(
			targetUserId = targetUserId,
			title = "New chat request",
			body = "From @$requester: $preview",
			data = mapOf("type" to "chat_request")
		)
	}

	fun sendChatMessage(
		targetUserId: String,
		senderName: String,
		preview: String,
		chatId: String,
		otherUserId: String
	) {
		send(
			targetUserId = targetUserId,
			title = senderName,
			body = preview,
			data = mapOf(
				"type" to "chat_message",
				"chatId" to chatId,
				"otherUserId" to otherUserId,
				"otherUsername" to senderName
			)
		)
	}

	private fun send(
		targetUserId: String,
		title: String,
		body: String,
		data: Map<String, String> = emptyMap()
	) {
		if (targetUserId.isBlank()) return
		val url = BuildConfig.FCM_WORKER_URL
		val key = BuildConfig.FCM_WORKER_KEY
		if (url.startsWith("https://YOUR") || key == "CHANGE_ME") {
			Log.w(tag, "FCM worker not configured.")
			return
		}

		CoroutineScope(Dispatchers.IO).launch {
			try {
				val payload = JSONObject()
					.put("targetUserId", targetUserId)
					.put("title", title)
					.put("body", body)
					.put("data", JSONObject(data))

				val request = Request.Builder()
					.url(url)
					.post(payload.toString().toRequestBody("application/json".toMediaTypeOrNull()))
					.addHeader("x-belora-key", key)
					.build()

				client.newCall(request).execute().use { response ->
					if (!response.isSuccessful) {
						Log.w(tag, "Worker failed: ${response.code}")
					}
				}
			} catch (e: Exception) {
				Log.w(tag, "Worker send failed", e)
			}
		}
	}
}
