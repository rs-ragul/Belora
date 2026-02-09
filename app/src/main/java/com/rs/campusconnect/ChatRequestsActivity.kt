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
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Message
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshContainer
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.LayoutDirection
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.toObject
import com.rs.campusconnect.ui.components.BeloraAvatar
import com.rs.campusconnect.ui.components.BeloraBackground
import com.rs.campusconnect.ui.components.BeloraCard
import com.rs.campusconnect.ui.components.BeloraCardSkeleton
import com.rs.campusconnect.ui.components.BeloraBannerHost
import com.rs.campusconnect.ui.components.BeloraBannerMessage
import com.rs.campusconnect.ui.components.BeloraEmptyState
import com.rs.campusconnect.ui.components.BeloraPageHeader
import com.rs.campusconnect.ui.components.BeloraStatusChip
import com.rs.campusconnect.ui.components.FeedbackType
import com.rs.campusconnect.ui.components.formatTimestampShort
import com.rs.campusconnect.ui.theme.BeloraTheme
import com.rs.campusconnect.ui.theme.LocalSpacing
import java.util.Calendar
import kotlinx.coroutines.delay

private enum class RequestAction {
	ACCEPT,
	REJECT
}

private data class PendingRequestDecision(
	val request: ChatRequest,
	val action: RequestAction
)

class ChatRequestsActivity : ComponentActivity() {
	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setContent { BeloraTheme { ChatRequestsScreen(onBack = { finish() }) } }
	}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatRequestsScreen(onBack: () -> Unit) {
	val context = LocalContext.current
	val spacing = LocalSpacing.current
	val db = FirebaseFirestore.getInstance()
	var requests by remember { mutableStateOf<List<ChatRequest>>(emptyList()) }
	var loading by remember { mutableStateOf(true) }
	var bannerMessage by remember { mutableStateOf<BeloraBannerMessage?>(null) }
	var pendingDecision by remember { mutableStateOf<PendingRequestDecision?>(null) }
	var processingDecision by remember { mutableStateOf(false) }
	val pullState = rememberPullToRefreshState()

	LaunchedEffect(bannerMessage) {
		if (bannerMessage != null) {
			delay(1800)
			bannerMessage = null
		}
	}

	DisposableEffect(Unit) {
		val user = FirebaseAuth.getInstance().currentUser
		if (user == null) {
			loading = false
			return@DisposableEffect onDispose { }
		}

		val registration: ListenerRegistration = db.collection("chat_requests")
			.whereEqualTo("postOwnerId", user.uid)
			.whereEqualTo("status", "pending")
			.orderBy("createdAt", Query.Direction.DESCENDING)
			.addSnapshotListener { snapshot, e ->
				if (e != null) {
					Log.e("ChatRequests", "Failed to listen", e)
					bannerMessage = BeloraBannerMessage("Error: ${e.message}", FeedbackType.Error)
					loading = false
					return@addSnapshotListener
				}

				if (snapshot != null) {
					requests = snapshot.mapNotNull { it.toObject<ChatRequest>().copy(id = it.id) }
				}
				loading = false
			}

		onDispose { registration.remove() }
	}

	LaunchedEffect(pullState.isRefreshing) {
		if (pullState.isRefreshing) {
			delay(600)
			pullState.endRefresh()
		}
	}

	fun accept(request: ChatRequest) {
		processingDecision = true
		val newChat = hashMapOf(
			"postId" to request.postId,
			"participants" to listOf(request.postOwnerId, request.requesterId),
			"createdAt" to FieldValue.serverTimestamp(),
			"expiresAt" to Calendar.getInstance().apply { add(Calendar.HOUR, 24) }.time
		)

		db.collection("chats").add(newChat)
			.addOnSuccessListener { chatDoc ->
				db.collection("chat_requests").document(request.id)
					.update("status", "accepted")
					.addOnSuccessListener {
						processingDecision = false
						bannerMessage = BeloraBannerMessage("Request accepted", FeedbackType.Success)
						val intent = Intent(context, ChatActivity::class.java)
						intent.putExtra("chatId", chatDoc.id)
						intent.putExtra("otherUserId", request.requesterId)
						intent.putExtra("otherUsername", request.requesterUsername)
						context.startActivity(intent)
					}
					.addOnFailureListener { e ->
						processingDecision = false
						bannerMessage = BeloraBannerMessage(e.message ?: "Failed to accept request", FeedbackType.Error)
					}
			}
			.addOnFailureListener { e ->
				processingDecision = false
				bannerMessage = BeloraBannerMessage(e.message ?: "Failed to accept request", FeedbackType.Error)
			}
	}

	fun reject(request: ChatRequest) {
		processingDecision = true
		db.collection("chat_requests").document(request.id)
			.update("status", "rejected")
			.addOnSuccessListener {
				processingDecision = false
				bannerMessage = BeloraBannerMessage("Request rejected", FeedbackType.Warning)
			}
			.addOnFailureListener { e ->
				processingDecision = false
				bannerMessage = BeloraBannerMessage(e.message ?: "Failed to reject request", FeedbackType.Error)
			}
	}

	BeloraBackground {
		Box(
			modifier = Modifier
				.fillMaxSize()
				.nestedScroll(pullState.nestedScrollConnection)
		) {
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
						title = "Chat requests",
						subtitle = "Accept trusted requests to start a secure chat.",
						onBack = onBack
					)
				}

				item {
					BeloraBannerHost(banner = bannerMessage)
				}

				if (loading) {
					items(3) { BeloraCardSkeleton(modifier = Modifier.fillMaxWidth()) }
				} else if (requests.isEmpty()) {
					item {
						BeloraEmptyState(
							icon = Icons.Filled.Message,
							title = "No pending requests",
							message = "New chat requests will show up here when someone reaches out."
						)
					}
				} else {
					items(requests, key = { it.id }) { req ->
						val dismissState = rememberSwipeToDismissBoxState(
							confirmValueChange = { value ->
								when (value) {
									SwipeToDismissBoxValue.StartToEnd -> {
										pendingDecision = PendingRequestDecision(req, RequestAction.ACCEPT)
										false
									}
									SwipeToDismissBoxValue.EndToStart -> {
										pendingDecision = PendingRequestDecision(req, RequestAction.REJECT)
										false
									}
									else -> false
								}
							}
						)

						SwipeToDismissBox(
							state = dismissState,
							backgroundContent = {
								DismissBackground(dismissState.targetValue)
							},
							content = {
								RequestCard(
									request = req,
									onAccept = { pendingDecision = PendingRequestDecision(req, RequestAction.ACCEPT) },
									onReject = { pendingDecision = PendingRequestDecision(req, RequestAction.REJECT) }
								)
							},
							enableDismissFromStartToEnd = true,
							enableDismissFromEndToStart = true
						)
					}
				}
			}

			PullToRefreshContainer(
				state = pullState,
				modifier = Modifier.align(Alignment.TopCenter)
			)
		}
	}

	pendingDecision?.let { decision ->
		val isAccept = decision.action == RequestAction.ACCEPT
		AlertDialog(
			onDismissRequest = {
				if (!processingDecision) pendingDecision = null
			},
			title = { Text(if (isAccept) "Accept request?" else "Reject request?") },
			text = {
				Text(
					if (isAccept) {
						"Start chat with @${decision.request.requesterUsername}?"
					} else {
						"Reject request from @${decision.request.requesterUsername}?"
					}
				)
			},
			confirmButton = {
				TextButton(
					onClick = {
						if (isAccept) {
							accept(decision.request)
						} else {
							reject(decision.request)
						}
						pendingDecision = null
					},
					enabled = !processingDecision
				) {
					Text(
						if (processingDecision) {
							"Processing..."
						} else if (isAccept) {
							"Accept"
						} else {
							"Reject"
						}
					)
				}
			},
			dismissButton = {
				TextButton(
					onClick = { pendingDecision = null },
					enabled = !processingDecision
				) {
					Text("Cancel")
				}
			}
		)
	}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DismissBackground(targetValue: SwipeToDismissBoxValue) {
	val spacing = LocalSpacing.current
	val color = when (targetValue) {
		SwipeToDismissBoxValue.StartToEnd -> MaterialTheme.colorScheme.secondaryContainer
		SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.errorContainer
		else -> MaterialTheme.colorScheme.surfaceVariant
	}
	val icon = when (targetValue) {
		SwipeToDismissBoxValue.StartToEnd -> Icons.Filled.Check
		SwipeToDismissBoxValue.EndToStart -> Icons.Filled.Close
		else -> Icons.Filled.Message
	}
	val iconTint = when (targetValue) {
		SwipeToDismissBoxValue.StartToEnd -> MaterialTheme.colorScheme.onSecondaryContainer
		SwipeToDismissBoxValue.EndToStart -> MaterialTheme.colorScheme.onErrorContainer
		else -> MaterialTheme.colorScheme.onSurfaceVariant
	}

	Box(
		modifier = Modifier
			.fillMaxSize()
			.background(color)
			.padding(horizontal = spacing.lg),
		contentAlignment = if (targetValue == SwipeToDismissBoxValue.EndToStart) Alignment.CenterEnd else Alignment.CenterStart
	) {
		Icon(imageVector = icon, contentDescription = null, tint = iconTint)
	}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RequestCard(
	request: ChatRequest,
	onAccept: () -> Unit,
	onReject: () -> Unit
) {
	val spacing = LocalSpacing.current
	val colors = MaterialTheme.colorScheme
	val isLight = colors.background.luminance() > 0.5f
	val cardColor = if (isLight) colors.surface else colors.surfaceVariant.copy(alpha = 0.55f)
	val borderColor = if (isLight) colors.primary.copy(alpha = 0.15f) else colors.outlineVariant.copy(alpha = 0.55f)
	BeloraCard(
		modifier = Modifier
			.fillMaxWidth()
			.border(
				width = 1.dp,
				color = borderColor,
				shape = RoundedCornerShape(20.dp)
			),
		elevated = true,
		containerColor = cardColor
	) {
		Row(horizontalArrangement = Arrangement.spacedBy(spacing.md), verticalAlignment = Alignment.CenterVertically) {
			BeloraAvatar(name = request.requesterUsername, modifier = Modifier.size(48.dp))
			Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
				Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm), verticalAlignment = Alignment.CenterVertically) {
					Text(
						text = "@${request.requesterUsername}",
						style = MaterialTheme.typography.titleMedium,
						maxLines = 1,
						overflow = TextOverflow.Ellipsis
					)
					BeloraStatusChip(
						label = "Post #${request.postId.takeLast(6)}",
						backgroundColor = MaterialTheme.colorScheme.surfaceVariant,
						contentColor = MaterialTheme.colorScheme.onSurfaceVariant
					)
				}
				Text(
					text = request.messagePreview.ifBlank { "No message provided." },
					style = MaterialTheme.typography.bodyMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant,
					maxLines = 2,
					overflow = TextOverflow.Ellipsis
				)
				Text(
					text = formatTimestampShort(request.createdAt),
					style = MaterialTheme.typography.labelSmall,
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
			}
		}

		Row(
			modifier = Modifier.fillMaxWidth(),
			horizontalArrangement = Arrangement.spacedBy(spacing.sm)
		) {
			CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
				RequestActionPill(
					label = "Reject",
					backgroundColor = MaterialTheme.colorScheme.errorContainer,
					contentColor = MaterialTheme.colorScheme.onErrorContainer,
					modifier = Modifier.weight(1f),
					onClick = onReject
				)
				RequestActionPill(
					label = "Accept",
					backgroundColor = MaterialTheme.colorScheme.primary,
					contentColor = MaterialTheme.colorScheme.onPrimary,
					modifier = Modifier.weight(1f),
					onClick = onAccept
				)
			}
		}
	}
}

@Composable
private fun RequestActionPill(
	label: String,
	backgroundColor: Color,
	contentColor: Color,
	modifier: Modifier = Modifier,
	onClick: () -> Unit
) {
	Surface(
		modifier = modifier,
		shape = RoundedCornerShape(14.dp),
		color = backgroundColor,
		onClick = onClick
	) {
		Box(
			modifier = Modifier
				.fillMaxWidth()
				.padding(vertical = 10.dp),
			contentAlignment = Alignment.Center
		) {
			Text(
				text = label,
				style = MaterialTheme.typography.labelLarge,
				color = contentColor
			)
		}
	}
}

