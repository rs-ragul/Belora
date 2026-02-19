package com.rs.campusconnect

import android.Manifest
import android.app.Activity
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import java.lang.ref.WeakReference

class BeloraApp : Application(), Application.ActivityLifecycleCallbacks {

	private val auth: FirebaseAuth by lazy { FirebaseAuth.getInstance() }
	private val db: FirebaseFirestore by lazy { FirebaseFirestore.getInstance() }
	private val systemPrefs by lazy { getSharedPreferences("belora_system", MODE_PRIVATE) }

	private var authListener: FirebaseAuth.AuthStateListener? = null
	private var userListener: ListenerRegistration? = null
	private var announcementListener: ListenerRegistration? = null
	private var chatRequestsListener: ListenerRegistration? = null
	private var chatsListener: ListenerRegistration? = null
	private var userNotificationsListener: ListenerRegistration? = null
	private val chatMessageListeners = mutableMapOf<String, ListenerRegistration>()
	private var chatRequestsPrimed = false
	private var userNotificationsPrimed = false
	private val usernameCache = mutableMapOf<String, String>()
	private var topActivityRef: WeakReference<Activity>? = null
	private var suspensionHandled = false
	private var profileGateHandled = false
	private var connectivityManager: ConnectivityManager? = null
	private var networkCallback: ConnectivityManager.NetworkCallback? = null
	private val mainHandler = Handler(Looper.getMainLooper())
	private var isOffline = false
	private var startedCount = 0

	private val updateChannelId = "belora_updates"
	private val updateChannelName = "Belora Updates"
	private val messagesChannelId = "belora_messages"
	private val messagesChannelName = "Belora Messages"

	override fun onCreate() {
		super.onCreate()
		registerActivityLifecycleCallbacks(this)
		ensureNotificationChannels()
		attachSuspensionWatcher()
		attachConnectivityWatcher()
	}

	override fun onTerminate() {
		super.onTerminate()
		authListener?.let { auth.removeAuthStateListener(it) }
		authListener = null
		userListener?.remove()
		userListener = null
		announcementListener?.remove()
		announcementListener = null
		clearRealtimeNotificationWatchers()
		detachConnectivityWatcher()
	}

	private fun attachSuspensionWatcher() {
		authListener = FirebaseAuth.AuthStateListener { firebaseAuth ->
			userListener?.remove()
			userListener = null
			announcementListener?.remove()
			announcementListener = null
			clearRealtimeNotificationWatchers()
			suspensionHandled = false
			profileGateHandled = false
			usernameCache.clear()

			val currentUser = firebaseAuth.currentUser
			if (currentUser == null) {
				FcmTokenManager.unregister(applicationContext)
				return@AuthStateListener
			}
			FcmTokenManager.register(applicationContext)
			attachUpdateAnnouncementWatcher(currentUser.uid)
			attachRealtimeNotificationWatchers(currentUser.uid)
			userListener = db.collection("users").document(currentUser.uid)
				.addSnapshotListener { snapshot, error ->
					if (error != null) {
						Log.e("BeloraApp", "Suspension watcher failed", error)
						return@addSnapshotListener
					}
					val doc = snapshot ?: return@addSnapshotListener
					if (ProfileCompletionPolicy.needsSetup(doc)) {
						enforceProfileSetupIfNeeded()
						return@addSnapshotListener
					}
					profileGateHandled = false

					val reportValue = doc.get("reportCount")
					val reportCount = when (reportValue) {
						is Long -> reportValue
						is Int -> reportValue.toLong()
						is Double -> reportValue.toLong()
						else -> 0L
					}
					val isSuspended = doc.getBoolean("isSuspended") == true

					if (!suspensionHandled && (reportCount >= 5L || isSuspended)) {
						suspensionHandled = true
						forceLogoutForSuspension()
					}
				}
		}
		auth.addAuthStateListener(authListener!!)
	}

	private fun attachUpdateAnnouncementWatcher(uid: String) {
		announcementListener?.remove()
		announcementListener = db.collection(AppUpdateAnnouncement.COLLECTION)
			.orderBy("createdAt", Query.Direction.DESCENDING)
			.limit(1)
			.addSnapshotListener { snapshot, error ->
				if (error != null) {
					Log.e("BeloraApp", "Announcement watcher failed", error)
					return@addSnapshotListener
				}
				val doc = snapshot?.documents?.firstOrNull() ?: return@addSnapshotListener
				if (doc.getString("type") != AppUpdateAnnouncement.TYPE_APP_UPDATE) return@addSnapshotListener

				val announcementId = doc.id
				if (getSeenAnnouncementId(uid) == announcementId) return@addSnapshotListener
				val createdAt = doc.getTimestamp("createdAt")?.toDate()?.time ?: return@addSnapshotListener
				if (!shouldDeliverAnnouncementToCurrentUser(createdAt)) {
					markSeenAnnouncementId(uid, announcementId)
					return@addSnapshotListener
				}
				markSeenAnnouncementId(uid, announcementId)

				val title = doc.getString("title").orEmpty().ifBlank { AppUpdateAnnouncement.DEFAULT_TITLE }
				val message = doc.getString("message").orEmpty().ifBlank { AppUpdateAnnouncement.DEFAULT_MESSAGE }
				val url = doc.getString("url").orEmpty().ifBlank { AppUpdateAnnouncement.DEFAULT_URL }
				showUpdateNotification(
					announcementId = announcementId,
					title = title,
					message = message,
					url = url
				)
			}
	}

	private fun attachRealtimeNotificationWatchers(uid: String) {
		attachChatRequestNotificationWatcher(uid)
		attachMessageNotificationWatcher(uid)
		attachUserNotificationWatcher(uid)
	}

	private fun clearRealtimeNotificationWatchers() {
		chatRequestsListener?.remove()
		chatRequestsListener = null
		chatsListener?.remove()
		chatsListener = null
		userNotificationsListener?.remove()
		userNotificationsListener = null
		chatMessageListeners.values.forEach { it.remove() }
		chatMessageListeners.clear()
		chatRequestsPrimed = false
		userNotificationsPrimed = false
	}

	private fun attachChatRequestNotificationWatcher(uid: String) {
		chatRequestsPrimed = false
		chatRequestsListener?.remove()
		chatRequestsListener = db.collection("chat_requests")
			.whereEqualTo("postOwnerId", uid)
			.whereEqualTo("status", "pending")
			.addSnapshotListener { snapshot, error ->
				if (error != null) {
					Log.e("BeloraApp", "Chat request notification watcher failed", error)
					return@addSnapshotListener
				}

				val snap = snapshot ?: return@addSnapshotListener
				if (!chatRequestsPrimed) {
					chatRequestsPrimed = true
					val latest = snap.documents.firstOrNull()
					if (latest != null) {
						maybeNotifyChatRequest(uid, latest)
					}
					return@addSnapshotListener
				}

				snap.documentChanges.forEach { change ->
					if (change.type == DocumentChange.Type.ADDED) {
						maybeNotifyChatRequest(uid, change.document)
					}
				}
			}
	}

	private fun attachUserNotificationWatcher(uid: String) {
		userNotificationsPrimed = false
		userNotificationsListener?.remove()
		userNotificationsListener = db.collection("user_notifications")
			.whereEqualTo("userId", uid)
			.orderBy("createdAt", Query.Direction.DESCENDING)
			.limit(10)
			.addSnapshotListener { snapshot, error ->
				if (error != null) {
					Log.e("BeloraApp", "User notification watcher failed", error)
					return@addSnapshotListener
				}
				val snap = snapshot ?: return@addSnapshotListener
				if (!userNotificationsPrimed) {
					userNotificationsPrimed = true
					val latest = snap.documents.firstOrNull()
					if (latest != null) {
						val notificationId = latest.id
						if (!isUserNotificationSeen(uid, notificationId)) {
							markUserNotificationSeen(uid, notificationId)
							val title = latest.getString("title").orEmpty().ifBlank { "Belora update" }
							val message = latest.getString("message").orEmpty().ifBlank { "A new update is available." }
							showUserNotification(title, message)
						}
					}
					return@addSnapshotListener
				}

				snap.documentChanges.forEach { change ->
					if (change.type != DocumentChange.Type.ADDED) return@forEach
					val doc = change.document
					val notificationId = doc.id
					if (isUserNotificationSeen(uid, notificationId)) return@forEach
					markUserNotificationSeen(uid, notificationId)

					val title = doc.getString("title").orEmpty().ifBlank { "Belora update" }
					val message = doc.getString("message").orEmpty().ifBlank { "A new update is available." }
					showUserNotification(title, message)
				}
			}
	}

	private fun attachMessageNotificationWatcher(uid: String) {
		chatsListener?.remove()
		chatsListener = db.collection("chats")
			.whereArrayContains("participants", uid)
			.addSnapshotListener { snapshot, error ->
				if (error != null) {
					Log.e("BeloraApp", "Chat message watcher failed", error)
					return@addSnapshotListener
				}
				val chatDocs = snapshot?.documents ?: emptyList()
				val activeChatIds = chatDocs.map { it.id }.toSet()

				val stale = chatMessageListeners.keys.filter { it !in activeChatIds }
				stale.forEach { chatId ->
					chatMessageListeners.remove(chatId)?.remove()
				}

				chatDocs.forEach { chatDoc ->
					val chatId = chatDoc.id
					if (chatMessageListeners.containsKey(chatId)) return@forEach

					val participantsRaw = chatDoc.get("participants") as? List<*>
					val participants = participantsRaw?.filterIsInstance<String>().orEmpty()
					val otherUserId = participants.firstOrNull { it != uid }.orEmpty()
					if (otherUserId.isBlank()) return@forEach

					chatMessageListeners[chatId] = db.collection("chats").document(chatId)
						.collection("messages")
						.orderBy("createdAt", Query.Direction.DESCENDING)
						.limit(20)
						.addSnapshotListener { messageSnapshot, messageError ->
							if (messageError != null) {
								Log.e("BeloraApp", "Message listener failed for $chatId", messageError)
								return@addSnapshotListener
							}
							messageSnapshot?.documentChanges?.forEach { change ->
								if (change.type != DocumentChange.Type.ADDED &&
									change.type != DocumentChange.Type.MODIFIED
								) return@forEach

								val messageDoc = change.document
								val senderId = messageDoc.getString("senderId").orEmpty()
								val readAt = messageDoc.getTimestamp("readAt")
								if (senderId == uid || readAt != null) return@forEach
								if (ChatActivity.activeChatId == chatId) return@forEach

								val type = messageDoc.getString("type").orEmpty()
								val messageId = messageDoc.id
								val seenKey = "seen_chat_msg_${uid}_$chatId"
								if (systemPrefs.getString(seenKey, null) == messageId) return@forEach
								systemPrefs.edit().putString(seenKey, messageId).apply()

								val preview = if (type == "rate_request") {
									"Belora requested your rating."
								} else {
									messageDoc.getString("text").orEmpty().ifBlank { "New message" }
								}

								resolveUsername(otherUserId) { username ->
									showChatMessageNotification(
										chatId = chatId,
										otherUserId = otherUserId,
										otherUsername = username,
										preview = preview
									)
								}
							}
						}
				}
			}
	}

	private fun maybeNotifyChatRequest(uid: String, doc: com.google.firebase.firestore.DocumentSnapshot) {
		val requestId = doc.id
		if (isChatRequestNotified(uid, requestId)) return
		markChatRequestNotified(uid, requestId)
		val requester = doc.getString("requesterUsername").orEmpty().ifBlank { "Someone" }
		val messagePreview = doc.getString("messagePreview").orEmpty()
		showChatRequestNotification(requestId, requester, messagePreview)
	}

	private fun resolveUsername(userId: String, onResult: (String) -> Unit) {
		if (userId.isBlank()) {
			onResult("Chat")
			return
		}
		val cached = usernameCache[userId]
		if (!cached.isNullOrBlank()) {
			onResult(cached)
			return
		}
		db.collection("users").document(userId).get()
			.addOnSuccessListener { doc ->
				val username = doc.getString("username").orEmpty().ifBlank { "Chat" }
				usernameCache[userId] = username
				onResult(username)
			}
			.addOnFailureListener {
				onResult("Chat")
			}
	}

	private fun ensureNotificationChannels() {
		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
		val updateChannel = NotificationChannel(
			updateChannelId,
			updateChannelName,
			NotificationManager.IMPORTANCE_HIGH
		).apply {
			description = "Belora app update announcements"
		}
		val messageChannel = NotificationChannel(
			messagesChannelId,
			messagesChannelName,
			NotificationManager.IMPORTANCE_HIGH
		).apply {
			description = "Incoming chat messages and requests"
		}
		val manager = getSystemService(NotificationManager::class.java)
		manager?.createNotificationChannel(updateChannel)
		manager?.createNotificationChannel(messageChannel)
	}

	private fun showUpdateNotification(
		announcementId: String,
		title: String,
		message: String,
		url: String
	) {
		if (!canPostNotifications()) {
			mainHandler.post {
				Toast.makeText(this, "New Belora update available.", Toast.LENGTH_LONG).show()
			}
			return
		}

		val openIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
			addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
		}
		val requestCode = announcementId.hashCode()
		val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
		val openPendingIntent = PendingIntent.getActivity(
			this,
			requestCode,
			openIntent,
			pendingFlags
		)

		val notification = NotificationCompat.Builder(this, updateChannelId)
			.setSmallIcon(R.drawable.ic_notification_belora)
			.setContentTitle(title)
			.setContentText(message)
			.setStyle(NotificationCompat.BigTextStyle().bigText(message))
			.setPriority(NotificationCompat.PRIORITY_HIGH)
			.setAutoCancel(true)
			.setContentIntent(openPendingIntent)
			.addAction(android.R.drawable.stat_sys_download_done, "Download", openPendingIntent)
			.build()

		NotificationManagerCompat.from(this).notify(requestCode, notification)
	}

	private fun showChatRequestNotification(
		requestId: String,
		requesterUsername: String,
		messagePreview: String
	) {
		if (!canPostNotifications()) return

		val openIntent = Intent(this, ChatRequestsActivity::class.java).apply {
			addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
		}
		val requestCode = "req_$requestId".hashCode()
		val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
		val pendingIntent = PendingIntent.getActivity(this, requestCode, openIntent, pendingFlags)
		val content = messagePreview.ifBlank { "New request from @$requesterUsername" }

		val notification = NotificationCompat.Builder(this, messagesChannelId)
			.setSmallIcon(R.drawable.ic_notification_belora)
			.setContentTitle("New chat request")
			.setContentText(content)
			.setStyle(NotificationCompat.BigTextStyle().bigText(content))
			.setPriority(NotificationCompat.PRIORITY_HIGH)
			.setAutoCancel(true)
			.setContentIntent(pendingIntent)
			.addAction(android.R.drawable.ic_dialog_email, "Open", pendingIntent)
			.build()

		NotificationManagerCompat.from(this).notify(requestCode, notification)
	}

	private fun showChatMessageNotification(
		chatId: String,
		otherUserId: String,
		otherUsername: String,
		preview: String
	) {
		if (!canPostNotifications()) return

		val openIntent = Intent(this, ChatActivity::class.java).apply {
			putExtra("chatId", chatId)
			putExtra("otherUserId", otherUserId)
			putExtra("otherUsername", otherUsername)
			addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
		}
		val requestCode = "msg_${chatId}_${preview.hashCode()}".hashCode()
		val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
		val pendingIntent = PendingIntent.getActivity(this, requestCode, openIntent, pendingFlags)

		val notification = NotificationCompat.Builder(this, messagesChannelId)
			.setSmallIcon(R.drawable.ic_notification_belora)
			.setContentTitle("@$otherUsername")
			.setContentText(preview)
			.setStyle(NotificationCompat.BigTextStyle().bigText(preview))
			.setPriority(NotificationCompat.PRIORITY_HIGH)
			.setAutoCancel(true)
			.setContentIntent(pendingIntent)
			.addAction(android.R.drawable.ic_dialog_email, "Reply", pendingIntent)
			.build()

		NotificationManagerCompat.from(this).notify(requestCode, notification)
	}

	private fun showUserNotification(
		title: String,
		message: String
	) {
		if (!canPostNotifications()) return

		val openIntent = Intent(this, HomeActivity::class.java).apply {
			addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
		}
		val requestCode = ("user_notice_${title}_${message.hashCode()}").hashCode()
		val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
		val pendingIntent = PendingIntent.getActivity(this, requestCode, openIntent, pendingFlags)

		val notification = NotificationCompat.Builder(this, messagesChannelId)
			.setSmallIcon(R.drawable.ic_notification_belora)
			.setContentTitle(title)
			.setContentText(message)
			.setStyle(NotificationCompat.BigTextStyle().bigText(message))
			.setPriority(NotificationCompat.PRIORITY_HIGH)
			.setAutoCancel(true)
			.setContentIntent(pendingIntent)
			.build()

		NotificationManagerCompat.from(this).notify(requestCode, notification)
	}

	private fun canPostNotifications(): Boolean {
		return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
			checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
	}

	private fun shouldDeliverAnnouncementToCurrentUser(announcementCreatedAtMs: Long): Boolean {
		val creationTimestamp = auth.currentUser?.metadata?.creationTimestamp ?: return true
		if (creationTimestamp <= 0L) return true
		return creationTimestamp <= announcementCreatedAtMs
	}

	private fun getSeenAnnouncementId(uid: String): String? {
		return systemPrefs.getString("seen_announcement_$uid", null)
	}

	private fun markSeenAnnouncementId(uid: String, announcementId: String) {
		systemPrefs.edit()
			.putString("seen_announcement_$uid", announcementId)
			.apply()
	}

	private fun isChatRequestNotified(uid: String, requestId: String): Boolean {
		return systemPrefs.getBoolean("seen_chat_request_${uid}_$requestId", false)
	}

	private fun markChatRequestNotified(uid: String, requestId: String) {
		systemPrefs.edit()
			.putBoolean("seen_chat_request_${uid}_$requestId", true)
			.apply()
	}

	private fun isUserNotificationSeen(uid: String, notificationId: String): Boolean {
		val seen = systemPrefs.getStringSet("seen_user_notifications_$uid", emptySet()) ?: emptySet()
		return seen.contains(notificationId)
	}

	private fun markUserNotificationSeen(uid: String, notificationId: String) {
		val key = "seen_user_notifications_$uid"
		val existing = systemPrefs.getStringSet(key, emptySet()) ?: emptySet()
		val updated = existing.toMutableSet()
		updated.add(notificationId)
		// Keep set bounded to avoid unbounded growth.
		if (updated.size > 50) {
			updated.clear()
			updated.add(notificationId)
		}
		systemPrefs.edit().putStringSet(key, updated).apply()
	}

	private fun enforceProfileSetupIfNeeded() {
		if (profileGateHandled) return
		val top = topActivityRef?.get()
		if (
			top is ProfileSetupActivity ||
			top is RegisterActivity ||
			top is MainActivity ||
			top is LoginActivity
		) return
		profileGateHandled = true
		val intent = Intent(this, ProfileSetupActivity::class.java).apply {
			addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
		}
		startActivity(intent)
	}

	private fun forceLogoutForSuspension() {
		auth.signOut()
		Toast.makeText(
			this,
			"Your account has been suspended due to multiple reports.",
			Toast.LENGTH_LONG
		).show()

		val intent = Intent(this, MainActivity::class.java).apply {
			addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
		}
		topActivityRef?.get()?.startActivity(intent) ?: startActivity(intent)
	}

	private fun attachConnectivityWatcher() {
		val manager = getSystemService(ConnectivityManager::class.java) ?: return
		connectivityManager = manager
		networkCallback = object : ConnectivityManager.NetworkCallback() {
			override fun onAvailable(network: Network) {
				handleNetworkStateChanged()
			}

			override fun onLost(network: Network) {
				handleNetworkStateChanged()
			}

			override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
				handleNetworkStateChanged()
			}

			override fun onUnavailable() {
				handleNetworkStateChanged()
			}
		}

		try {
			manager.registerDefaultNetworkCallback(networkCallback!!)
			handleNetworkStateChanged()
		} catch (e: Exception) {
			Log.w("BeloraApp", "Connectivity watcher unavailable", e)
		}
	}

	private fun detachConnectivityWatcher() {
		val manager = connectivityManager ?: return
		val callback = networkCallback ?: return
		try {
			manager.unregisterNetworkCallback(callback)
		} catch (_: Exception) {
			// ignore callback lifecycle race
		}
		networkCallback = null
	}

	private fun handleNetworkStateChanged() {
		val currentlyOffline = !hasValidatedInternet()
		if (currentlyOffline == isOffline) return

		isOffline = currentlyOffline
		if (startedCount <= 0) return
		val message = if (currentlyOffline) {
			"No internet connection. Some actions may not work."
		} else {
			"Back online."
		}
		mainHandler.post {
			Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
		}
	}

	private fun hasValidatedInternet(): Boolean {
		val manager = connectivityManager ?: return true
		val network = manager.activeNetwork ?: return false
		val caps = manager.getNetworkCapabilities(network) ?: return false
		return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
			caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
	}

	override fun onActivityCreated(activity: Activity, savedInstanceState: android.os.Bundle?) {
		topActivityRef = WeakReference(activity)
	}

	override fun onActivityStarted(activity: Activity) {
		topActivityRef = WeakReference(activity)
		startedCount += 1
	}

	override fun onActivityResumed(activity: Activity) {
		topActivityRef = WeakReference(activity)
	}

	override fun onActivityPaused(activity: Activity) = Unit

	override fun onActivityStopped(activity: Activity) {
		startedCount = (startedCount - 1).coerceAtLeast(0)
	}

	override fun onActivitySaveInstanceState(activity: Activity, outState: android.os.Bundle) = Unit

	override fun onActivityDestroyed(activity: Activity) {
		if (topActivityRef?.get() == activity) {
			topActivityRef = null
		}
	}
}
