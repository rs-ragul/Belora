package com.rs.campusconnect

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.toObject
import com.rs.campusconnect.ui.components.BeloraBackground
import com.rs.campusconnect.ui.components.BeloraBannerHost
import com.rs.campusconnect.ui.components.BeloraBannerMessage
import com.rs.campusconnect.ui.components.BeloraCard
import com.rs.campusconnect.ui.components.BeloraCardSkeleton
import com.rs.campusconnect.ui.components.BeloraEmptyState
import com.rs.campusconnect.ui.components.BeloraPageHeader
import com.rs.campusconnect.ui.components.BeloraPrimaryButton
import com.rs.campusconnect.ui.components.BeloraStatusChip
import com.rs.campusconnect.ui.components.BeloraTertiaryButton
import com.rs.campusconnect.ui.components.FeedbackType
import com.rs.campusconnect.ui.components.formatTimestampShort
import com.rs.campusconnect.ui.theme.BeloraTheme
import com.rs.campusconnect.ui.theme.LocalSpacing
import kotlinx.coroutines.delay
import kotlinx.coroutines.tasks.await

class MyPostsActivity : ComponentActivity() {
	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setContent {
			BeloraTheme {
				MyPostsScreen(onBack = { finish() })
			}
		}
	}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MyPostsScreen(onBack: () -> Unit) {
	val spacing = LocalSpacing.current
	val context = androidx.compose.ui.platform.LocalContext.current
	val currentUser = FirebaseAuth.getInstance().currentUser
	val db = FirebaseFirestore.getInstance()

	var posts by remember { mutableStateOf<List<Post>>(emptyList()) }
	var loading by remember { mutableStateOf(true) }
	var deleteTarget by remember { mutableStateOf<Post?>(null) }
	var showResolvedDialog by remember { mutableStateOf<Post?>(null) }
	var showRatingDialog by remember { mutableStateOf<RatingTarget?>(null) }
	var rating by remember { mutableStateOf(3f) }
	var chatUsers by remember { mutableStateOf<List<ChatTarget>>(emptyList()) }
	var selectedUserId by remember { mutableStateOf<String?>(null) }
	var bannerMessage by remember { mutableStateOf<BeloraBannerMessage?>(null) }
	var currentUsername by remember { mutableStateOf("unknown") }

	LaunchedEffect(bannerMessage) {
		if (bannerMessage != null) {
			delay(2200)
			bannerMessage = null
		}
	}

	LaunchedEffect(Unit) {
		try {
			val user = FirebaseAuth.getInstance().currentUser ?: return@LaunchedEffect
			val snapshot = FirebaseFirestore.getInstance()
				.collection("posts")
				.whereEqualTo("userId", user.uid)
				.orderBy("timestamp", Query.Direction.DESCENDING)
				.get()
				.await()

			posts = snapshot.mapNotNull { doc -> doc.toObject<Post>().apply { id = doc.id } }

			val userDoc = FirebaseFirestore.getInstance().collection("users").document(user.uid).get().await()
			currentUsername = userDoc.getString("username") ?: "unknown"
		} catch (e: Exception) {
			Log.e("MyPosts", "Failed to load", e)
			bannerMessage = BeloraBannerMessage(e.message ?: "Failed to load posts", FeedbackType.Error)
		} finally {
			loading = false
		}
	}

	fun openResolved(post: Post) {
		val userId = currentUser?.uid
		if (userId == null) {
			bannerMessage = BeloraBannerMessage("Please sign in again.", FeedbackType.Error)
			return
		}
		db.collection("chats")
			.whereArrayContains("participants", userId)
			.whereEqualTo("postId", post.id)
			.get()
			.addOnSuccessListener { chats ->
				val userIds = mutableSetOf<String>()
				val chatMap = mutableMapOf<String, String>()
				chats.forEach { chatDoc ->
					val participants = chatDoc.get("participants") as? List<String>
					val otherId = participants?.firstOrNull { it != currentUser?.uid }
					if (!otherId.isNullOrBlank()) {
						userIds.add(otherId)
						chatMap[otherId] = chatDoc.id
					}
				}

				if (userIds.isEmpty()) {
					bannerMessage = BeloraBannerMessage("No one chatted about this post yet", FeedbackType.Info)
					return@addOnSuccessListener
				}

				val userPairs = mutableListOf<ChatTarget>()
				userIds.forEach { uid ->
					db.collection("users").document(uid).get()
						.addOnSuccessListener { userDoc ->
							val username = userDoc.getString("username") ?: "Unknown"
							val chatId = chatMap[uid] ?: ""
							userPairs.add(ChatTarget(uid, username, chatId))
							if (userPairs.size == userIds.size) {
								chatUsers = userPairs
								selectedUserId = null
								showResolvedDialog = post
							}
						}
						.addOnFailureListener { e ->
							Log.e("MyPosts", "Error fetching user $uid", e)
						}
				}
			}
			.addOnFailureListener { e ->
				Log.e("MyPosts", "Error fetching chats for postId ${post.id}", e)
				bannerMessage = BeloraBannerMessage("Error loading chatters: ${e.message}", FeedbackType.Error)
			}
	}

	fun deletePost(post: Post) {
		db.collection("posts").document(post.id).delete()
		deleteChatsForPost(post.id)
		db.collection("chat_requests")
			.whereEqualTo("postId", post.id)
			.get()
			.addOnSuccessListener { requests -> requests.forEach { it.reference.delete() } }
		posts = posts.filter { it.id != post.id }
		bannerMessage = BeloraBannerMessage("Post deleted", FeedbackType.Success)
	}

	fun sendRateRequest(
		post: Post,
		target: ChatTarget,
		finderId: String,
		finderUsername: String
	) {
		if (target.chatId.isBlank() || finderId.isBlank()) {
			bannerMessage = BeloraBannerMessage("Unable to send rate request", FeedbackType.Error)
			return
		}
		val message = hashMapOf(
			"senderId" to "belora",
			"text" to "Belora request: Please rate @$finderUsername for returning your item.",
			"type" to "rate_request",
			"rateTargetId" to finderId,
			"rateTargetUsername" to finderUsername,
			"requestedUserId" to target.userId,
			"postId" to post.id,
			"createdAt" to FieldValue.serverTimestamp(),
			"readAt" to null
		)

		db.collection("chats").document(target.chatId)
			.collection("messages")
			.add(message)
			.addOnSuccessListener { rateMessageRef ->
				db.collection("posts").document(post.id).delete()
				posts = posts.filter { it.id != post.id }

				db.collection("chat_requests")
					.whereEqualTo("postId", post.id)
					.get()
					.addOnSuccessListener { requests -> requests.forEach { it.reference.delete() } }

				db.collection("chats")
					.whereEqualTo("postId", post.id)
					.get()
					.addOnSuccessListener { chats ->
						chats.forEach { chatDoc ->
							chatDoc.reference.collection("messages").get()
								.addOnSuccessListener { messages ->
									val batch = db.batch()
									messages.forEach { msg ->
										val keep = chatDoc.id == target.chatId && msg.id == rateMessageRef.id
										if (!keep) batch.delete(msg.reference)
									}
									if (chatDoc.id != target.chatId) {
										batch.delete(chatDoc.reference)
									}
									batch.commit()
								}
						}
					}

				bannerMessage = BeloraBannerMessage("Rate request sent", FeedbackType.Success)
			}
			.addOnFailureListener { e ->
				Log.e("MyPosts", "Failed to send rate request", e)
				bannerMessage = BeloraBannerMessage("Failed to send request: ${e.message}", FeedbackType.Error)
			}
	}

	BeloraBackground {
		Box(modifier = Modifier.fillMaxSize()) {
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
						title = "My posts",
						subtitle = "Manage updates and resolve your reports.",
						onBack = onBack
					)
				}

				item {
					BeloraBannerHost(banner = bannerMessage)
				}

				if (loading) {
					items(3) {
						BeloraCardSkeleton(modifier = Modifier.fillMaxWidth())
					}
				} else if (posts.isEmpty()) {
					item {
						BeloraEmptyState(
							icon = Icons.Filled.List,
							title = "No posts yet",
							message = "Create a lost or found report to start helping the community."
						)
					}
				} else {
					items(posts, key = { it.id }) { post ->
						MyPostCard(
							post = post,
							onEdit = {
								val intent = Intent(context, CreatePostActivity::class.java).apply {
									putExtra("postId", post.id)
									putExtra("title", post.title)
									putExtra("description", post.description)
									putExtra("location", post.location)
									putExtra("category", post.category)
									putExtra("type", post.type)
									putExtra("imageUrl", post.imageUrl)
								}
								context.startActivity(intent)
							},
							onResolved = { openResolved(post) },
							onDelete = { deleteTarget = post }
						)
					}
				}

				item { Spacer(modifier = Modifier.height(80.dp)) }
			}
		}
	}

	if (deleteTarget != null) {
		ModalBottomSheet(
			onDismissRequest = { deleteTarget = null }
		) {
			Column(
				modifier = Modifier
					.fillMaxWidth()
					.padding(horizontal = spacing.xl, vertical = spacing.lg),
				verticalArrangement = Arrangement.spacedBy(spacing.md)
			) {
				Text(text = "Delete post?", style = MaterialTheme.typography.titleLarge)
				Text(
					text = "This will remove the post and any related chats.",
					style = MaterialTheme.typography.bodyMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
				Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
					BeloraTertiaryButton(
						label = "Cancel",
						modifier = Modifier.weight(1f),
						onClick = { deleteTarget = null }
					)
					BeloraPrimaryButton(
						label = "Delete",
						modifier = Modifier.weight(1f),
						onClick = {
							deleteTarget?.let { deletePost(it) }
							deleteTarget = null
						}
					)
				}
			}
		}
	}

	showResolvedDialog?.let { post ->
		AlertDialog(
			onDismissRequest = { showResolvedDialog = null },
			title = { Text(if (post.type == "lost") "Who helped you?" else "Whose item is this?") },
			text = {
				Column {
					chatUsers.forEach { target ->
						Row(
							verticalAlignment = Alignment.CenterVertically,
							modifier = Modifier
								.fillMaxWidth()
								.clickable { selectedUserId = target.userId }
								.padding(vertical = 8.dp)
						) {
							RadioButton(
								selected = selectedUserId == target.userId,
								onClick = { selectedUserId = target.userId }
							)
							Text("@${target.username}", modifier = Modifier.padding(start = 8.dp))
						}
					}
				}
			},
			confirmButton = {
				TextButton(
					onClick = {
						selectedUserId?.let { helperId ->
							val target = chatUsers.find { it.userId == helperId }
							if (target == null) return@let
							if (post.type == "found") {
								sendRateRequest(
									post = post,
									target = target,
									finderId = currentUser?.uid ?: "",
									finderUsername = currentUsername
								)
								showResolvedDialog = null
							} else {
								showRatingDialog = RatingTarget(post, helperId, target.username)
								showResolvedDialog = null
							}
						}
					},
					enabled = selectedUserId != null
				) {
					Text(if (post.type == "found") "Send request" else "Next: Rate")
				}
			},
			dismissButton = {
				TextButton(onClick = { showResolvedDialog = null; selectedUserId = null }) {
					Text("Cancel")
				}
			}
		)
	}

	showRatingDialog?.let { target ->
		AlertDialog(
			onDismissRequest = { showRatingDialog = null },
			title = { Text("Rate @${target.helperUsername}") },
			text = {
				Column(
					modifier = Modifier.fillMaxWidth(),
					horizontalAlignment = Alignment.CenterHorizontally
				) {
					Text("How would you rate their help?", style = MaterialTheme.typography.bodyMedium)
					Spacer(modifier = Modifier.height(16.dp))
					Row(horizontalArrangement = Arrangement.spacedBy(spacing.xs)) {
						(1..5).forEach { star ->
							IconButton(onClick = { rating = star.toFloat() }) {
								Icon(
									imageVector = if (star <= rating.toInt()) Icons.Filled.Star else Icons.Filled.StarBorder,
									contentDescription = null,
									tint = if (star <= rating.toInt()) Color(0xFFFFC107) else MaterialTheme.colorScheme.onSurfaceVariant
								)
							}
						}
					}
				}
			},
			confirmButton = {
				TextButton(
					onClick = {
						val post = target.post
						val helperId = target.helperId

						db.collection("users").document(helperId).get()
							.addOnSuccessListener { doc ->
								val ratingSum = (doc.getLong("ratingSum") ?: 0L) + rating.toLong()
								val ratingCount = (doc.getLong("ratingCount") ?: 0L) + 1L
								db.collection("users").document(helperId).update(
									"ratingSum", ratingSum,
									"ratingCount", ratingCount
								)
							}

						db.collection("users").document(helperId).update(
							"successfulHelps", FieldValue.increment(1)
						)

						db.collection("users").document(currentUser?.uid ?: "").update(
							"postsCreated", FieldValue.increment(1)
						)

						post.id?.let { postId ->
							db.collection("posts").document(postId).delete()
							deleteChatsForPost(postId)
							db.collection("chat_requests")
								.whereEqualTo("postId", postId)
								.get()
								.addOnSuccessListener { requests -> requests.forEach { it.reference.delete() } }
						}

						bannerMessage = BeloraBannerMessage("Thanks for rating!", FeedbackType.Success)
						showRatingDialog = null
					}
				) {
					Text("Submit")
				}
			},
			dismissButton = {
				TextButton(onClick = { showRatingDialog = null }) {
					Text("Cancel")
				}
			}
		)
	}
}

private fun deleteChatsForPost(postId: String) {
	val userId = FirebaseAuth.getInstance().currentUser?.uid ?: return
	val db = FirebaseFirestore.getInstance()
	db.collection("chats")
		.whereArrayContains("participants", userId)
		.whereEqualTo("postId", postId)
		.get()
		.addOnSuccessListener { chats ->
			chats.forEach { chatDoc ->
				chatDoc.reference.collection("messages").get()
					.addOnSuccessListener { messages ->
						val batch = db.batch()
						messages.forEach { batch.delete(it.reference) }
						batch.delete(chatDoc.reference)
						batch.commit()
					}
					.addOnFailureListener { e ->
						Log.e("MyPosts", "Failed to fetch messages for chat ${chatDoc.id}", e)
						chatDoc.reference.delete()
					}
			}
		}
		.addOnFailureListener { e ->
			Log.e("MyPosts", "Failed to fetch chats for post $postId", e)
		}
}

private data class RatingTarget(
	val post: Post,
	val helperId: String,
	val helperUsername: String
)

private data class ChatTarget(
	val userId: String,
	val username: String,
	val chatId: String
)

@Composable
private fun MyPostCard(
	post: Post,
	onEdit: () -> Unit,
	onResolved: () -> Unit,
	onDelete: () -> Unit
) {
	val spacing = LocalSpacing.current
	val colors = MaterialTheme.colorScheme
	val statusLabel = if (post.resolved) "Resolved" else "Active"
	val statusBg = if (post.resolved) colors.secondaryContainer else colors.surfaceVariant
	val statusContent = if (post.resolved) colors.onSecondaryContainer else colors.onSurfaceVariant
	val typeBg = if (post.type == "found") colors.secondaryContainer else colors.primaryContainer
	val typeContent = if (post.type == "found") colors.onSecondaryContainer else colors.onPrimaryContainer

	BeloraCard(modifier = Modifier.fillMaxWidth()) {
		Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
			Row(
				modifier = Modifier.fillMaxWidth(),
				horizontalArrangement = Arrangement.SpaceBetween,
				verticalAlignment = Alignment.Top
			) {
				Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
					Text(
						text = post.title,
						style = MaterialTheme.typography.titleLarge,
						maxLines = 1,
						overflow = TextOverflow.Ellipsis
					)
					Text(
						text = post.location,
						style = MaterialTheme.typography.bodySmall,
						color = colors.onSurfaceVariant
					)
					Text(
						text = formatTimestampShort(post.timestamp),
						style = MaterialTheme.typography.labelSmall,
						color = colors.onSurfaceVariant
					)
				}

				Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
					BeloraStatusChip(label = statusLabel, backgroundColor = statusBg, contentColor = statusContent)
					BeloraStatusChip(
						label = post.type.replaceFirstChar { it.uppercase() },
						backgroundColor = typeBg,
						contentColor = typeContent
					)
				}
			}

			Text(
				text = post.description,
				style = MaterialTheme.typography.bodyMedium,
				color = colors.onSurfaceVariant,
				maxLines = 2,
				overflow = TextOverflow.Ellipsis
			)

			Row(
				modifier = Modifier.fillMaxWidth(),
				horizontalArrangement = Arrangement.spacedBy(spacing.sm)
			) {
				ActionChip(label = "Edit", onClick = onEdit, modifier = Modifier.weight(1f))
				ActionChip(label = "Resolved", onClick = onResolved, modifier = Modifier.weight(1f))
				ActionChip(
					label = "Delete",
					onClick = onDelete,
					accent = MaterialTheme.colorScheme.error,
					modifier = Modifier.weight(1f)
				)
			}
		}
	}
}

@Composable
private fun ActionChip(
	label: String,
	enabled: Boolean = true,
	accent: Color = MaterialTheme.colorScheme.primary,
	modifier: Modifier = Modifier,
	onClick: () -> Unit
) {
	val spacing = LocalSpacing.current
	val background = if (enabled) accent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant
	val content = if (enabled) accent else MaterialTheme.colorScheme.onSurfaceVariant

	BeloraStatusChip(
		label = label,
		backgroundColor = background,
		contentColor = content,
		modifier = modifier.clickable(enabled = enabled) { onClick() }
	)
}
