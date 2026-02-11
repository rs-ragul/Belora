package com.rs.campusconnect

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.toObject
import com.rs.campusconnect.ui.components.BeloraAvatar
import com.rs.campusconnect.ui.components.BeloraBackground
import com.rs.campusconnect.ui.components.BeloraCard
import com.rs.campusconnect.ui.components.BeloraCardSkeleton
import com.rs.campusconnect.ui.components.BeloraBannerHost
import com.rs.campusconnect.ui.components.BeloraBannerMessage
import com.rs.campusconnect.ui.components.BeloraEmptyState
import com.rs.campusconnect.ui.components.BeloraPageHeader
import com.rs.campusconnect.ui.components.FeedbackType
import com.rs.campusconnect.ui.components.formatTimestampShort
import com.rs.campusconnect.ui.theme.BeloraTheme
import com.rs.campusconnect.ui.theme.LocalSpacing
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class InboxActivity : ComponentActivity() {
	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setContent {
			BeloraTheme { InboxScreen(onBack = { finish() }) }
		}
	}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InboxScreen(onBack: () -> Unit) {
	val spacing = LocalSpacing.current
	val context = androidx.compose.ui.platform.LocalContext.current
	val lifecycleOwner = LocalLifecycleOwner.current
	val scope = rememberCoroutineScope()
	var items by remember { mutableStateOf<List<InboxChatItem>>(emptyList()) }
	var loading by remember { mutableStateOf(true) }
	var banner by remember { mutableStateOf<BeloraBannerMessage?>(null) }

	suspend fun loadInbox() {
		try {
			val currentUser = FirebaseAuth.getInstance().currentUser ?: return
			val db = FirebaseFirestore.getInstance()
			val chatsSnapshot = db.collection("chats")
				.whereArrayContains("participants", currentUser.uid)
				.get()
				.await()

			val inboxItems = mutableListOf<InboxChatItem>()
			for (chatDoc in chatsSnapshot.documents) {
				val chat = chatDoc.toObject<Chat>() ?: continue

				val lastMessageSnapshot = db.collection("chats").document(chatDoc.id)
					.collection("messages")
					.orderBy("createdAt", Query.Direction.DESCENDING)
					.limit(1)
					.get()
					.await()

				val lastDoc = lastMessageSnapshot.documents.firstOrNull()
				val lastType = lastDoc?.getString("type") ?: "text"
				val lastRequestedUserId = lastDoc?.getString("requestedUserId") ?: ""
				val lastMessageRaw = lastDoc?.getString("text") ?: "No messages yet."
				val lastMessage = if (lastType == "rate_request") "Belora rate request" else lastMessageRaw
				val lastSenderId = lastDoc?.getString("senderId")
				val lastReadAt = lastDoc?.getTimestamp("readAt")
				val lastCreatedAt = lastDoc?.getTimestamp("createdAt")
				val hasUnread = lastSenderId != null && lastSenderId != currentUser.uid && lastReadAt == null

				if (chat.postId.isNotBlank()) {
					val postSnapshot = db.collection("posts").document(chat.postId).get().await()
					val keepForRating = lastType == "rate_request" && lastRequestedUserId == currentUser.uid
					val isQrChat = chat.postId.startsWith("qr_scan_")
					if (!postSnapshot.exists()) {
						if (!keepForRating && !isQrChat) continue
					} else {
						val isResolved = postSnapshot.getBoolean("resolved") ?: false
						if (isResolved && !keepForRating) continue
					}
				}

				val otherUserId = chat.participants.firstOrNull { it != currentUser.uid } ?: continue
				val userDoc = db.collection("users").document(otherUserId).get().await()
				val otherUsername = userDoc.getString("username") ?: "unknown"

				inboxItems.add(
					InboxChatItem(
						chatDoc.id,
						otherUserId,
						otherUsername,
						lastMessage,
						lastCreatedAt,
						hasUnread
					)
				)
			}
			items = inboxItems
		} catch (e: Exception) {
			Log.e("Inbox", "Failed to load", e)
			banner = BeloraBannerMessage("Error: ${e.message}", FeedbackType.Error)
		} finally {
			loading = false
		}
	}

	LaunchedEffect(Unit) {
		loadInbox()
	}

	DisposableEffect(lifecycleOwner) {
		val observer = LifecycleEventObserver { _, event ->
			if (event == Lifecycle.Event.ON_RESUME) {
				scope.launch { loadInbox() }
			}
		}
		lifecycleOwner.lifecycle.addObserver(observer)
		onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
	}

	BeloraBackground {
		LazyColumn(
			modifier = Modifier.fillMaxSize(),
			contentPadding = androidx.compose.foundation.layout.PaddingValues(
				horizontal = spacing.xl,
				vertical = spacing.section
			),
			verticalArrangement = Arrangement.spacedBy(spacing.lg)
		) {
			item {
				BeloraPageHeader(
					title = "My chats",
					subtitle = "Stay connected with the people helping you out.",
					onBack = onBack
				)
			}

			item {
				BeloraBannerHost(banner = banner)
			}

			if (loading) {
				items(3) { BeloraCardSkeleton(modifier = Modifier.fillMaxWidth()) }
			} else if (items.isEmpty()) {
				item {
					BeloraEmptyState(
						icon = Icons.Filled.Chat,
						title = "No conversations yet",
						message = "Accept a chat request to start a secure conversation."
					)
				}
			} else {
				items(items, key = { it.chatId }) { item ->
					ChatListItem(item = item) {
						val intent = Intent(context, ChatActivity::class.java)
						intent.putExtra("chatId", item.chatId)
						intent.putExtra("otherUserId", item.otherUserId)
						intent.putExtra("otherUsername", item.otherUsername)
						context.startActivity(intent)
					}
				}
			}

			item { Spacer(modifier = Modifier.height(80.dp)) }
		}
	}
}

@Composable
private fun ChatListItem(item: InboxChatItem, onClick: () -> Unit) {
	val spacing = LocalSpacing.current
	BeloraCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
		Row(horizontalArrangement = Arrangement.spacedBy(spacing.md), verticalAlignment = Alignment.CenterVertically) {
			BeloraAvatar(name = item.otherUsername, modifier = Modifier.size(52.dp))
			Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
				Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
					Text(
						text = item.otherUsername,
						style = MaterialTheme.typography.titleMedium,
						maxLines = 1,
						overflow = TextOverflow.Ellipsis
					)
					Text(
						text = formatTimestampShort(item.lastMessageAt),
						style = MaterialTheme.typography.labelSmall,
						color = MaterialTheme.colorScheme.onSurfaceVariant
					)
				}
				Text(
					text = item.lastMessage,
					style = MaterialTheme.typography.bodyMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
					maxLines = 1,
					overflow = TextOverflow.Ellipsis
				)
			}
			if (item.hasUnread) {
				Box(
					modifier = Modifier
						.size(10.dp)
						.background(MaterialTheme.colorScheme.primary, shape = CircleShape)
				)
			}
		}
	}
}

