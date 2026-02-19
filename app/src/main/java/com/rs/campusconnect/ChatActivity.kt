package com.rs.campusconnect

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.rs.campusconnect.ui.animations.pressScale
import com.rs.campusconnect.ui.components.BeloraAvatar
import com.rs.campusconnect.ui.components.BeloraBackground
import com.rs.campusconnect.ui.components.BeloraBannerHost
import com.rs.campusconnect.ui.components.BeloraBannerMessage
import com.rs.campusconnect.ui.components.BeloraCard
import com.rs.campusconnect.ui.components.BeloraEmptyState
import com.rs.campusconnect.ui.components.BeloraStatusChip
import com.rs.campusconnect.ui.components.FeedbackType
import com.rs.campusconnect.ui.theme.BeloraTheme
import com.rs.campusconnect.ui.theme.LocalSpacing
import com.rs.campusconnect.ui.theme.PrimaryGradient
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.delay

class ChatActivity : ComponentActivity() {
	companion object {
		@Volatile
		var activeChatId: String? = null
	}

	private var localChatId: String? = null

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		val chatId = intent.getStringExtra("chatId")
		val otherUserId = intent.getStringExtra("otherUserId")
		val otherUsername = intent.getStringExtra("otherUsername")
		if (chatId == null || otherUserId == null) {
			finish()
			return
		}

		localChatId = chatId
		setContent {
			BeloraTheme {
				ChatScreen(chatId, otherUserId, otherUsername ?: "Chat", onBack = { finish() })
			}
		}
	}

	override fun onResume() {
		super.onResume()
		activeChatId = localChatId
	}

	override fun onPause() {
		if (activeChatId == localChatId) {
			activeChatId = null
		}
		super.onPause()
	}

	override fun onDestroy() {
		if (activeChatId == localChatId) {
			activeChatId = null
		}
		super.onDestroy()
	}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatScreen(chatId: String, otherUserId: String, otherUsername: String, onBack: () -> Unit) {
	val spacing = LocalSpacing.current
	val currentUser = FirebaseAuth.getInstance().currentUser
	val db = FirebaseFirestore.getInstance()
	val listState = rememberLazyListState()
	val context = LocalContext.current
	val haptic = LocalHapticFeedback.current

	var messages by remember { mutableStateOf<List<Message>>(emptyList()) }
	var input by remember { mutableStateOf("") }
	var showReportDialog by remember { mutableStateOf(false) }
	var showMenu by remember { mutableStateOf(false) }
	var pendingRate by remember { mutableStateOf<Message?>(null) }
	var rating by remember { mutableStateOf(3f) }
	var ratingSubmitting by remember { mutableStateOf(false) }
	var otherIsAdmin by remember { mutableStateOf(false) }
	var displayName by remember { mutableStateOf(otherUsername) }
	var currentUsername by remember { mutableStateOf("Belora") }
	var banner by remember { mutableStateOf<BeloraBannerMessage?>(null) }

	LaunchedEffect(banner) {
		if (banner != null) {
			delay(2200)
			banner = null
		}
	}

	DisposableEffect(chatId) {
		val listener: ListenerRegistration = db.collection("chats").document(chatId)
			.collection("messages")
			.orderBy("createdAt", Query.Direction.ASCENDING)
			.addSnapshotListener { snapshot, e ->
				if (e != null) return@addSnapshotListener
				snapshot?.let {
					messages = it.documents.mapNotNull { doc ->
						doc.toObject(Message::class.java)?.copy(id = doc.id)
					}
					val unread = it.documents.filter { doc ->
						doc.getString("senderId") == otherUserId && doc.getTimestamp("readAt") == null
					}
					if (unread.isNotEmpty()) {
						val batch = db.batch()
						unread.forEach { doc ->
							batch.update(doc.reference, "readAt", FieldValue.serverTimestamp())
						}
						batch.commit()
					}
				}
			}
		onDispose { listener.remove() }
	}

	LaunchedEffect(messages.size) {
		if (messages.isNotEmpty()) {
			listState.animateScrollToItem(messages.size - 1)
		}
	}

	LaunchedEffect(chatId) {
		db.collection("chats").document(chatId).collection("messages")
			.whereEqualTo("senderId", otherUserId)
			.whereEqualTo("readAt", null)
			.get()
			.addOnSuccessListener { snapshot ->
				val batch = db.batch()
				snapshot.forEach { batch.update(it.reference, "readAt", FieldValue.serverTimestamp()) }
				batch.commit()
			}
			.addOnFailureListener { e ->
				Log.e("ChatActivity", "Failed to mark as read", e)
			}
	}

	LaunchedEffect(otherUserId) {
		db.collection("users").document(otherUserId).get()
			.addOnSuccessListener { doc ->
				val role = doc.getString("role") ?: ""
				val isAdminFlag = doc.getBoolean("isAdmin") ?: false
				val email = doc.getString("email")
				otherIsAdmin = AdminConfig.isAdminEmail(email) || role == "admin" || isAdminFlag
				displayName = if (otherIsAdmin) "Belora Admin" else (doc.getString("name") ?: otherUsername)
			}
	}

	LaunchedEffect(currentUser?.uid) {
		val uid = currentUser?.uid ?: return@LaunchedEffect
		db.collection("users").document(uid).get()
			.addOnSuccessListener { doc ->
				currentUsername = doc.getString("username")?.let { "@$it" }
					?: doc.getString("name")
					?: "Belora"
			}
	}

	fun sendMessage() {
		val text = input.trim()
		if (text.isEmpty() || currentUser == null) return
		val message = hashMapOf(
			"senderId" to currentUser.uid,
			"text" to text,
			"type" to "text",
			"createdAt" to FieldValue.serverTimestamp(),
			"readAt" to null
		)

		db.collection("chats").document(chatId).collection("messages")
			.add(message)
			.addOnSuccessListener {
				if (otherUserId.isNotBlank()) {
					FcmWorkerClient.sendChatMessage(
						targetUserId = otherUserId,
						senderName = currentUsername,
						preview = text,
						chatId = chatId,
						otherUserId = currentUser.uid
					)
				}
			}
			.addOnFailureListener { e ->
				banner = BeloraBannerMessage("Failed: ${e.message}", FeedbackType.Error)
			}
		input = ""
		haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
	}

	fun submitRateRequest(message: Message) {
		if (ratingSubmitting || currentUser == null) return
		val targetId = message.rateTargetId
		if (targetId.isBlank()) {
			banner = BeloraBannerMessage("Missing rate target", FeedbackType.Error)
			return
		}
		val messageRef = db.collection("chats").document(chatId)
			.collection("messages").document(message.id)

		ratingSubmitting = true
		db.runBatch { batch ->
			val userRef = db.collection("users").document(targetId)
			batch.update(userRef, "ratingSum", FieldValue.increment(rating.toDouble()))
			batch.update(userRef, "ratingCount", FieldValue.increment(1))
			batch.update(userRef, "successfulHelps", FieldValue.increment(1))
			batch.delete(messageRef)
		}.addOnSuccessListener {
			banner = BeloraBannerMessage("Thanks for rating!", FeedbackType.Success)
			ratingSubmitting = false
			pendingRate = null
			cleanupChatAfterRating(db, chatId)
		}.addOnFailureListener { e ->
			Log.e("ChatActivity", "Failed to submit rating", e)
			ratingSubmitting = false
			banner = BeloraBannerMessage("Failed to submit rating", FeedbackType.Error)
		}
	}

	BeloraBackground {
		Scaffold(
			containerColor = Color.Transparent,
			contentWindowInsets = WindowInsets(0, 0, 0, 0),
			topBar = {
				ChatTopBar(
					otherUsername = displayName,
					onBack = onBack,
					onProfileClick = {
						if (!otherIsAdmin) {
							val intent = Intent(context, UserProfileActivity::class.java)
							intent.putExtra("userId", otherUserId)
							context.startActivity(intent)
						}
					},
					showMenu = showMenu,
					onMenuChange = { showMenu = it },
					onReport = { if (!otherIsAdmin) showReportDialog = true },
					isAdminContact = otherIsAdmin
				)
			}
		) { innerPadding ->
			Column(
				modifier = Modifier
					.fillMaxSize()
					.padding(innerPadding)
					.padding(horizontal = spacing.xl, vertical = spacing.sm),
				verticalArrangement = Arrangement.spacedBy(spacing.md)
			) {
				BeloraBannerHost(banner = banner)

				LazyColumn(
					modifier = Modifier.weight(1f),
					state = listState,
					verticalArrangement = Arrangement.spacedBy(spacing.sm),
					contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = spacing.sm)
				) {
					if (messages.isEmpty()) {
						item {
							BeloraEmptyState(
								icon = Icons.Filled.Chat,
								title = "No messages yet",
								message = "Send a message to start this conversation."
							)
						}
					} else {
						itemsIndexed(messages, key = { _, msg -> msg.id }) { index, msg ->
							val previous = messages.getOrNull(index - 1)
							val showHeader = shouldShowTimestamp(previous, msg)

							if (showHeader) {
								TimestampHeader(label = formatHeaderTimestamp(msg.createdAt))
							}

							if (msg.type == "rate_request") {
								RateRequestCard(
									message = msg,
									isForCurrentUser = msg.requestedUserId == currentUser?.uid,
									onRate = { pendingRate = msg }
								)
							} else {
								ChatBubble(message = msg, isMine = msg.senderId == currentUser?.uid)
							}
						}
					}
				}

				MessageInput(
					value = input,
					onValueChange = { input = it },
					onSend = { sendMessage() },
					modifier = Modifier
						.navigationBarsPadding()
						.imePadding()
				)
			}
		}
	}

	if (pendingRate != null) {
		AlertDialog(
			onDismissRequest = { if (!ratingSubmitting) pendingRate = null },
			title = { Text("Rate ${pendingRate?.rateTargetUsername?.let { "@$it" } ?: "this user"}") },
			text = {
				Column(horizontalAlignment = Alignment.CenterHorizontally) {
					Text("How was their help?", style = MaterialTheme.typography.bodyMedium)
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
					onClick = { pendingRate?.let { submitRateRequest(it) } },
					enabled = !ratingSubmitting
				) {
					Text(if (ratingSubmitting) "Submitting..." else "Submit")
				}
			},
			dismissButton = {
				TextButton(onClick = { if (!ratingSubmitting) pendingRate = null }) {
					Text("Cancel")
				}
			}
		)
	}

	if (showReportDialog && currentUser != null && !otherIsAdmin) {
		AlertDialog(
			onDismissRequest = { showReportDialog = false },
			title = { Text("Report user") },
			text = { Text("Are you sure you want to report @$otherUsername? This action cannot be undone.") },
			confirmButton = {
				TextButton(
					onClick = {
						db.collection("reports")
							.whereEqualTo("reporterId", currentUser.uid)
							.whereEqualTo("reportedUserId", otherUserId)
						.limit(1)
						.get()
						.addOnSuccessListener { snapshot ->
							if (snapshot.isEmpty) {
								val report = hashMapOf(
										"reporterId" to currentUser.uid,
										"reportedUserId" to otherUserId,
										"chatId" to chatId,
										"timestamp" to FieldValue.serverTimestamp()
									)

									db.collection("reports").add(report)
										.addOnSuccessListener {
											val updates = hashMapOf<String, Any>(
												"reportCount" to FieldValue.increment(1)
											)
											db.collection("users").document(otherUserId)
												.set(updates, com.google.firebase.firestore.SetOptions.merge())
												.addOnSuccessListener {
													banner = BeloraBannerMessage(
														"Report sent. Thanks for keeping Belora safe.",
														FeedbackType.Success
													)
												}
												.addOnFailureListener { e ->
													Log.e("ChatActivity", "Failed to increment report count", e)
													banner = BeloraBannerMessage(
														"Report sent, but count update failed.",
														FeedbackType.Warning
													)
												}
										}
										.addOnFailureListener { e ->
											Log.e("ChatActivity", "Failed to add report", e)
											banner = BeloraBannerMessage("Failed to submit report.", FeedbackType.Error)
										}
								} else {
									banner = BeloraBannerMessage("You already reported this user.", FeedbackType.Info)
								}
							}
							.addOnFailureListener { e ->
								Log.e("ChatActivity", "Failed to check report status", e)
								banner = BeloraBannerMessage(
									"Unable to submit report. Please try again.",
									FeedbackType.Error
								)
							}
					showReportDialog = false
					}
				) {
					Text("Report")
				}
			},
			dismissButton = {
				TextButton(onClick = { showReportDialog = false }) { Text("Cancel") }
			}
		)
	}
}

@Composable
private fun ChatTopBar(
	otherUsername: String,
	onBack: () -> Unit,
	onProfileClick: () -> Unit,
	showMenu: Boolean,
	onMenuChange: (Boolean) -> Unit,
	onReport: () -> Unit,
	isAdminContact: Boolean
) {
	val spacing = LocalSpacing.current
	val colors = MaterialTheme.colorScheme

	Column {
		Surface(
			color = colors.surface,
			tonalElevation = 3.dp,
			shadowElevation = 4.dp
		) {
			Row(
				modifier = Modifier
					.fillMaxWidth()
					.statusBarsPadding()
					.padding(horizontal = spacing.xl, vertical = spacing.sm),
				verticalAlignment = Alignment.CenterVertically,
				horizontalArrangement = Arrangement.spacedBy(spacing.sm)
			) {
				TopBarAction(icon = Icons.Filled.ArrowBack, onClick = onBack)

				Row(
					modifier = Modifier
						.weight(1f)
						.then(if (isAdminContact) Modifier else Modifier.clickable { onProfileClick() }),
					verticalAlignment = Alignment.CenterVertically,
					horizontalArrangement = Arrangement.spacedBy(spacing.sm)
				) {
					BeloraAvatar(
						name = otherUsername,
						modifier = Modifier.size(42.dp),
						backgroundColor = colors.primaryContainer,
						contentColor = colors.primary
					)
					Column(modifier = Modifier.weight(1f)) {
						Text(
							text = otherUsername,
							style = MaterialTheme.typography.titleMedium,
							maxLines = 1,
							overflow = TextOverflow.Ellipsis
						)
						Text(
							text = if (isAdminContact) "Official Belora support" else "Secure chat · Tap to view profile",
							style = MaterialTheme.typography.labelSmall,
							color = colors.onSurfaceVariant,
							maxLines = 1,
							overflow = TextOverflow.Ellipsis
						)
					}
				}

				if (!isAdminContact) {
					Box {
						TopBarAction(icon = Icons.Filled.MoreVert, onClick = { onMenuChange(true) })
						DropdownMenu(
							expanded = showMenu,
							onDismissRequest = { onMenuChange(false) }
						) {
							DropdownMenuItem(
								text = { Text("Report user") },
								onClick = {
									onMenuChange(false)
									onReport()
								}
							)
						}
					}
				}
			}
		}

		Box(
			modifier = Modifier
				.fillMaxWidth()
				.height(3.dp)
				.background(Brush.linearGradient(PrimaryGradient))
		)
	}
}

@Composable
private fun TopBarAction(
	icon: androidx.compose.ui.graphics.vector.ImageVector,
	onClick: () -> Unit
) {
	Surface(
		onClick = onClick,
		shape = MaterialTheme.shapes.large,
		color = MaterialTheme.colorScheme.surfaceVariant,
		tonalElevation = 1.dp
	) {
		Box(
			modifier = Modifier.size(48.dp),
			contentAlignment = Alignment.Center
		) {
			Icon(
				imageVector = icon,
				contentDescription = null,
				tint = MaterialTheme.colorScheme.primary
			)
		}
	}
}

@Composable
private fun RateRequestCard(
	message: Message,
	isForCurrentUser: Boolean,
	onRate: () -> Unit
) {
	val spacing = LocalSpacing.current
	val colors = MaterialTheme.colorScheme

	BeloraCard(modifier = Modifier.fillMaxWidth(), tonal = false) {
		Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
			Row(
				horizontalArrangement = Arrangement.spacedBy(spacing.sm),
				verticalAlignment = Alignment.CenterVertically
			) {
				BeloraStatusChip(
					label = "Belora",
					backgroundColor = colors.primaryContainer,
					contentColor = colors.onPrimaryContainer
				)
				Text(
					text = "Rate request",
					style = MaterialTheme.typography.titleMedium
				)
			}

			Text(
				text = message.text.ifBlank { "Please rate @${message.rateTargetUsername} for returning your item." },
				style = MaterialTheme.typography.bodyMedium,
				color = colors.onSurfaceVariant
			)

			if (isForCurrentUser) {
				Surface(
					onClick = onRate,
					shape = MaterialTheme.shapes.large,
					color = Color.Transparent
				) {
					Box(
						modifier = Modifier
							.fillMaxWidth()
							.height(44.dp)
							.background(Brush.linearGradient(PrimaryGradient)),
						contentAlignment = Alignment.Center
					) {
						Text(
							text = "Rate now",
							style = MaterialTheme.typography.labelLarge,
							color = Color.White
						)
					}
				}
			} else {
				Text(
					text = "Waiting for the rating",
					style = MaterialTheme.typography.labelSmall,
					color = colors.onSurfaceVariant
				)
			}
		}
	}
}

@Composable
private fun TimestampHeader(label: String) {
	AnimatedVisibility(visible = label.isNotBlank(), enter = fadeIn(), exit = fadeOut()) {
		Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
			BeloraStatusChip(
				label = label,
				backgroundColor = MaterialTheme.colorScheme.surfaceVariant,
				contentColor = MaterialTheme.colorScheme.onSurfaceVariant
			)
		}
	}
}

@Composable
private fun ChatBubble(message: Message, isMine: Boolean) {
	val spacing = LocalSpacing.current
	val bubbleShape = RoundedCornerShape(18.dp, 18.dp, if (isMine) 6.dp else 18.dp, if (isMine) 18.dp else 6.dp)
	val background = if (isMine) Brush.linearGradient(PrimaryGradient) else Brush.linearGradient(listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surfaceVariant))
	val contentColor = if (isMine) Color.White else MaterialTheme.colorScheme.onSurfaceVariant

	Column(
		modifier = Modifier.fillMaxWidth(),
		horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
	) {
		Box(
			modifier = Modifier
				.background(background, shape = bubbleShape)
				.padding(horizontal = spacing.md, vertical = spacing.sm)
				.fillMaxWidth(0.8f)
		) {
			Text(
				text = message.text,
				style = MaterialTheme.typography.bodyMedium,
				color = contentColor
			)
		}

		Row(
			horizontalArrangement = Arrangement.spacedBy(spacing.xs),
			verticalAlignment = Alignment.CenterVertically
		) {
			Text(
				text = formatMessageTime(message.createdAt),
				style = MaterialTheme.typography.labelSmall,
				color = MaterialTheme.colorScheme.onSurfaceVariant
			)
			if (isMine) {
				Text(
					text = if (message.readAt != null) "Read" else "Sent",
					style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
					color = if (message.readAt != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
				)
			}
		}
	}
}

@Composable
private fun MessageInput(
	value: String,
	onValueChange: (String) -> Unit,
	onSend: () -> Unit,
	modifier: Modifier = Modifier
) {
	val spacing = LocalSpacing.current
	val interactionSource = remember { MutableInteractionSource() }
	val isPressed by interactionSource.collectIsPressedAsState()
	val scale = pressScale(isPressed)

	Row(
		modifier = modifier.fillMaxWidth(),
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.spacedBy(spacing.sm)
	) {
		Surface(
			modifier = Modifier.weight(1f),
			shape = RoundedCornerShape(24.dp),
			color = MaterialTheme.colorScheme.surface,
			shadowElevation = 6.dp
		) {
			TextField(
				value = value,
				onValueChange = onValueChange,
				modifier = Modifier.fillMaxWidth(),
				placeholder = { Text("Message...") },
				singleLine = false,
				colors = TextFieldDefaults.colors(
					focusedContainerColor = MaterialTheme.colorScheme.surface,
					unfocusedContainerColor = MaterialTheme.colorScheme.surface,
					focusedIndicatorColor = Color.Transparent,
					unfocusedIndicatorColor = Color.Transparent,
					cursorColor = MaterialTheme.colorScheme.primary
				)
			)
		}

		Surface(
			modifier = Modifier
				.size(52.dp)
				.graphicsLayer(scaleX = scale, scaleY = scale),
			shape = RoundedCornerShape(18.dp),
			color = Color.Transparent,
			onClick = onSend,
			interactionSource = interactionSource
		) {
			Box(
				modifier = Modifier
					.fillMaxSize()
					.background(Brush.linearGradient(PrimaryGradient)),
				contentAlignment = Alignment.Center
			) {
				Icon(Icons.Filled.Send, contentDescription = "Send", tint = Color.White)
			}
		}
	}
}

private fun shouldShowTimestamp(previous: Message?, current: Message): Boolean {
	val prevTime = previous?.createdAt?.toDate()?.time ?: return true
	val currTime = current.createdAt?.toDate()?.time ?: return true
	val diffMinutes = TimeUnit.MILLISECONDS.toMinutes(currTime - prevTime)
	return diffMinutes >= 60
}

private fun formatHeaderTimestamp(timestamp: com.google.firebase.Timestamp?): String {
	if (timestamp == null) return ""
	val formatter = SimpleDateFormat("EEE, MMM d", Locale.getDefault())
	return formatter.format(timestamp.toDate())
}

private fun formatMessageTime(timestamp: com.google.firebase.Timestamp?): String {
	if (timestamp == null) return ""
	val formatter = SimpleDateFormat("h:mm a", Locale.getDefault())
	return formatter.format(timestamp.toDate())
}

private fun cleanupChatAfterRating(db: FirebaseFirestore, chatId: String) {
	db.collection("chats").document(chatId)
		.collection("messages")
		.get()
		.addOnSuccessListener { messages ->
			val batch = db.batch()
			messages.forEach { batch.delete(it.reference) }
			batch.delete(db.collection("chats").document(chatId))
			batch.commit()
		}
		.addOnFailureListener { e ->
			Log.e("ChatActivity", "Failed to cleanup chat after rating", e)
		}
}
