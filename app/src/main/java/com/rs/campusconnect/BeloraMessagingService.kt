package com.rs.campusconnect

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class BeloraMessagingService : FirebaseMessagingService() {

	override fun onNewToken(token: String) {
		Log.d("BeloraMessaging", "New token")
		FcmTokenManager.onNewToken(applicationContext, token)
	}

	override fun onMessageReceived(message: RemoteMessage) {
		val data = message.data
		if (data.isEmpty()) return

		val type = data["type"].orEmpty()
		val title = data["title"].orEmpty().ifBlank { "Belora" }
		val body = data["body"].orEmpty().ifBlank { "New update" }

		val chatId = data["chatId"].orEmpty()
		if (type == "chat_message" && chatId.isNotBlank() && ChatActivity.activeChatId == chatId) {
			return
		}

		ensureChannel()

		val intent = when (type) {
			"chat_request" -> Intent(this, ChatRequestsActivity::class.java)
			"chat_message" -> Intent(this, ChatActivity::class.java).apply {
				putExtra("chatId", chatId)
				putExtra("otherUserId", data["otherUserId"])
				putExtra("otherUsername", data["otherUsername"])
			}
			else -> Intent(this, HomeActivity::class.java)
		}.apply {
			addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
		}

		val pendingIntent = PendingIntent.getActivity(
			this,
			(title + body + chatId).hashCode(),
			intent,
			PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
		)

		val notification = NotificationCompat.Builder(this, CHANNEL_ID)
			.setSmallIcon(R.drawable.ic_notification_belora)
			.setContentTitle(title)
			.setContentText(body)
			.setStyle(NotificationCompat.BigTextStyle().bigText(body))
			.setPriority(NotificationCompat.PRIORITY_HIGH)
			.setAutoCancel(true)
			.setContentIntent(pendingIntent)
			.build()

		NotificationManagerCompat.from(this)
			.notify((System.currentTimeMillis() % 100000).toInt(), notification)
	}

	private fun ensureChannel() {
		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
		val manager = getSystemService(NotificationManager::class.java) ?: return
		val channel = NotificationChannel(
			CHANNEL_ID,
			"Belora Messages",
			NotificationManager.IMPORTANCE_HIGH
		)
		manager.createNotificationChannel(channel)
	}

	companion object {
		private const val CHANNEL_ID = "belora_messages"
	}
}
