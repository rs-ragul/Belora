package com.rs.campusconnect

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.ImageView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.toObject
import com.rs.campusconnect.ui.components.BeloraAvatar
import com.rs.campusconnect.ui.components.BeloraBackground
import com.rs.campusconnect.ui.components.BeloraBannerHost
import com.rs.campusconnect.ui.components.BeloraBannerMessage
import com.rs.campusconnect.ui.components.BeloraCard
import com.rs.campusconnect.ui.components.BeloraFeedback
import com.rs.campusconnect.ui.components.BeloraPageHeader
import com.rs.campusconnect.ui.components.BeloraPostImage
import com.rs.campusconnect.ui.components.BeloraPrimaryButton
import com.rs.campusconnect.ui.components.BeloraSecondaryButton
import com.rs.campusconnect.ui.components.BeloraSkeleton
import com.rs.campusconnect.ui.components.BeloraStatusChip
import com.rs.campusconnect.ui.components.BeloraTextField
import com.rs.campusconnect.ui.components.FeedbackType
import com.rs.campusconnect.ui.components.formatTimestampShort
import com.rs.campusconnect.ui.theme.BeloraTheme
import com.rs.campusconnect.ui.theme.LocalSpacing
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

class PostDetailsActivity : ComponentActivity() {
	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		val postId = intent.getStringExtra("postId")
		setContent {
			BeloraTheme {
				PostDetailsScreen(postId = postId, onBack = { finish() })
			}
		}
	}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PostDetailsScreen(postId: String?, onBack: () -> Unit) {
	val spacing = LocalSpacing.current
	val context = androidx.compose.ui.platform.LocalContext.current
	var post by remember { mutableStateOf<Post?>(null) }
	var loading by remember { mutableStateOf(true) }
	var showDialog by remember { mutableStateOf(false) }
	var message by remember { mutableStateOf("") }
	var error by remember { mutableStateOf<String?>(null) }
	var isAdmin by remember { mutableStateOf(false) }
	var showAdminDeleteDialog by remember { mutableStateOf(false) }
	var adminDeleting by remember { mutableStateOf(false) }
	var showReportDialog by remember { mutableStateOf(false) }
	var reportingPost by remember { mutableStateOf(false) }
	var banner by remember { mutableStateOf<BeloraBannerMessage?>(null) }
	val scope = rememberCoroutineScope()

	LaunchedEffect(banner) {
		if (banner != null) {
			delay(2200)
			banner = null
		}
	}

	LaunchedEffect(postId) {
		if (postId == null) {
			loading = false
			error = "Post id missing"
			return@LaunchedEffect
		}
		try {
			val snapshot = FirebaseFirestore.getInstance().collection("posts").document(postId).get().await()
			post = snapshot.toObject<Post>()?.copy(id = snapshot.id)
			error = null
		} catch (e: Exception) {
			Log.e("PostDetails", "Failed to load", e)
			error = e.message ?: "Failed to load post"
		} finally {
			loading = false
		}
	}

	LaunchedEffect(Unit) {
		val currentUser = FirebaseAuth.getInstance().currentUser ?: return@LaunchedEffect
		val doc = FirebaseFirestore.getInstance().collection("users").document(currentUser.uid).get().await()
		val role = doc.getString("role") ?: ""
		val isAdminFlag = doc.getBoolean("isAdmin") ?: false
		isAdmin = AdminConfig.isAdminEmail(currentUser.email) || role == "admin" || isAdminFlag
	}

	BeloraBackground {
		Column(
			modifier = Modifier
				.fillMaxSize()
				.verticalScroll(rememberScrollState())
				.padding(horizontal = spacing.xl, vertical = spacing.section),
			verticalArrangement = Arrangement.spacedBy(spacing.lg)
		) {
			BeloraPageHeader(
				title = "Post details",
				subtitle = "Review item details before reaching out.",
				onBack = onBack
			)

			AnimatedVisibility(
				visible = error != null,
				enter = fadeIn(),
				exit = fadeOut()
			) {
				BeloraFeedback(message = error ?: "", type = FeedbackType.Error)
			}

			BeloraBannerHost(banner = banner)

			if (loading) {
				BeloraCard(modifier = Modifier.fillMaxWidth(), elevated = false) {
					Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
						BeloraSkeleton(height = 200.dp, cornerRadius = 20.dp)
						BeloraSkeleton(height = 22.dp, widthFraction = 0.7f)
						BeloraSkeleton(height = 16.dp, widthFraction = 0.4f)
						BeloraSkeleton(height = 90.dp)
					}
				}
			} else if (post == null) {
				BeloraCard(modifier = Modifier.fillMaxWidth(), elevated = false) {
					Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
						Text(text = "Post not found", style = MaterialTheme.typography.titleMedium)
						Text(
							text = "We couldn't load this item right now.",
							style = MaterialTheme.typography.bodyMedium,
							color = MaterialTheme.colorScheme.onSurfaceVariant
						)
					}
				}
			} else {
				val item = post!!
				AnimatedVisibility(
					visible = true,
					enter = fadeIn() + slideInVertically { it / 12 },
					exit = fadeOut()
				) {
					Column(verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
						BeloraPostImage(
							imageUrl = item.imageUrl,
							height = 240.dp,
							cornerRadius = 24.dp,
							scaleType = ImageView.ScaleType.FIT_CENTER
						)

						Row(
							modifier = Modifier.fillMaxWidth(),
							horizontalArrangement = Arrangement.SpaceBetween,
							verticalAlignment = Alignment.CenterVertically
						) {
							Column(modifier = Modifier.weight(1f)) {
								Text(
									text = item.title,
									style = MaterialTheme.typography.headlineSmall,
									color = MaterialTheme.colorScheme.onSurface,
									maxLines = 2,
									overflow = TextOverflow.Ellipsis
								)
								Surface(
									shape = MaterialTheme.shapes.large,
									color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
									border = BorderStroke(
										1.dp,
										MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
									),
									onClick = {
										if (item.userId.isNotBlank()) {
											val intent = Intent(context, UserProfileActivity::class.java)
											intent.putExtra("userId", item.userId)
											context.startActivity(intent)
										}
									}
								) {
									Text(
										text = "@${item.username}",
										style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
										color = MaterialTheme.colorScheme.primary,
										modifier = Modifier.padding(horizontal = spacing.md, vertical = spacing.xs)
									)
								}
							}
							Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
								BeloraStatusChip(
									label = if (item.type == "found") "Found" else "Lost",
									backgroundColor = if (item.type == "found") {
										MaterialTheme.colorScheme.secondaryContainer
									} else {
										MaterialTheme.colorScheme.primaryContainer
									},
									contentColor = if (item.type == "found") {
										MaterialTheme.colorScheme.onSecondaryContainer
									} else {
										MaterialTheme.colorScheme.onPrimaryContainer
									}
								)
								BeloraStatusChip(
									label = if (item.resolved) "Resolved" else "Active",
									backgroundColor = if (item.resolved) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
									contentColor = if (item.resolved) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
								)
							}
						}

						BeloraCard(modifier = Modifier.fillMaxWidth()) {
							Column(verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
								Text(text = "Description", style = MaterialTheme.typography.titleMedium)
								Text(
									text = item.description,
									style = MaterialTheme.typography.bodyMedium,
									color = MaterialTheme.colorScheme.onSurfaceVariant
								)
							}
						}

						BeloraCard(modifier = Modifier.fillMaxWidth(), elevated = false) {
							Row(horizontalArrangement = Arrangement.spacedBy(spacing.md), verticalAlignment = Alignment.CenterVertically) {
								Icon(Icons.Filled.Place, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
								Column {
									Text(text = item.location, style = MaterialTheme.typography.titleMedium)
									Text(
										text = formatTimestampShort(item.timestamp),
										style = MaterialTheme.typography.bodySmall,
										color = MaterialTheme.colorScheme.onSurfaceVariant
									)
								}
							}
						}

						BeloraCard(modifier = Modifier.fillMaxWidth(), elevated = false) {
							Row(horizontalArrangement = Arrangement.spacedBy(spacing.md), verticalAlignment = Alignment.CenterVertically) {
								BeloraAvatar(name = item.username, modifier = Modifier.size(44.dp))
								Column {
									Text(text = "Owner info", style = MaterialTheme.typography.titleMedium)
									Text(
										text = "Full details are shared once you request the owner.",
										style = MaterialTheme.typography.bodySmall,
										color = MaterialTheme.colorScheme.onSurfaceVariant
									)
								}
							}
						}

						val currentUser = FirebaseAuth.getInstance().currentUser
						if (currentUser != null && currentUser.uid != item.userId) {
							BeloraPrimaryButton(
								label = if (item.type == "found") "Request Owner" else "Request Owner",
								onClick = { showDialog = true }
							)
							BeloraSecondaryButton(
								label = "Report post",
								leadingIcon = { Icon(Icons.Filled.Report, null) },
								onClick = { showReportDialog = true }
							)
							Row(horizontalArrangement = Arrangement.spacedBy(spacing.xs), verticalAlignment = Alignment.CenterVertically) {
								Icon(Icons.Filled.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
								Text(
									text = "Belora keeps your identity private until the owner approves.",
									style = MaterialTheme.typography.bodySmall,
									color = MaterialTheme.colorScheme.onSurfaceVariant
								)
							}
						} else {
							BeloraFeedback(message = "This is your post.", type = FeedbackType.Info)
						}

						if (isAdmin) {
							BeloraCard(modifier = Modifier.fillMaxWidth(), elevated = false) {
								Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
									Text("Admin actions", style = MaterialTheme.typography.titleMedium)
									BeloraStatusChip(
										label = "Delete post",
										backgroundColor = MaterialTheme.colorScheme.errorContainer,
										contentColor = MaterialTheme.colorScheme.onErrorContainer,
										modifier = Modifier.clickable { showAdminDeleteDialog = true }
									)
									Text(
										text = "Deletes this post and related chats. Owner will be notified.",
										style = MaterialTheme.typography.labelSmall,
										color = MaterialTheme.colorScheme.onSurfaceVariant
									)
								}
							}
						}
					}
				}
			}
		}
	}

	if (showDialog && post != null) {
		AlertDialog(
			onDismissRequest = { showDialog = false },
			confirmButton = {
				TextButton(onClick = {
						val text = message.trim()
						if (text.isNotEmpty()) {
							sendChatRequest(post!!, text) { banner = it }
							showDialog = false
							message = ""
						}
				}) {
					Text("Send")
				}
			},
			dismissButton = {
				TextButton(onClick = { showDialog = false }) { Text("Cancel") }
			},
			title = { Text("Send chat request") },
			text = {
				BeloraTextField(
					value = message,
					onValueChange = { message = it },
					label = "Message",
					placeholder = if (post?.type == "found") "I think this is my item..." else "I found this item near...",
					singleLine = false
				)
			}
		)
	}

	if (showReportDialog && post != null) {
		AlertDialog(
			onDismissRequest = { if (!reportingPost) showReportDialog = false },
			title = { Text("Report post") },
			text = { Text("Report this post for review?") },
			confirmButton = {
				TextButton(
					onClick = {
						if (reportingPost) return@TextButton
						val currentUser = FirebaseAuth.getInstance().currentUser ?: return@TextButton
						val currentPost = post ?: return@TextButton
						reportingPost = true
						val db = FirebaseFirestore.getInstance()
						db.collection("post_reports")
							.whereEqualTo("postId", currentPost.id)
							.whereEqualTo("reporterId", currentUser.uid)
							.limit(1)
							.get()
							.addOnSuccessListener { snapshot ->
								if (!snapshot.isEmpty) {
									banner = BeloraBannerMessage("You already reported this post.", FeedbackType.Info)
									reportingPost = false
									showReportDialog = false
									return@addOnSuccessListener
								}

								val reportRef = db.collection("post_reports").document()
								db.runTransaction { transaction ->
									val postRef = db.collection("posts").document(currentPost.id)
									val postSnap = transaction.get(postRef)
									if (!postSnap.exists()) {
										return@runTransaction -1L
									}
									val current = postSnap.getLong("reportCount") ?: 0L
									val updated = current + 1L
									transaction.set(
										reportRef,
										hashMapOf(
											"postId" to currentPost.id,
											"postOwnerId" to currentPost.userId,
											"reporterId" to currentUser.uid,
											"timestamp" to FieldValue.serverTimestamp()
										)
									)
									transaction.update(postRef, "reportCount", updated)
									updated
								}.addOnSuccessListener { count ->
									if (count < 0) {
										banner = BeloraBannerMessage("Post already removed.", FeedbackType.Info)
									} else if (count >= 5L) {
										val actorId = currentUser.uid
										scope.launch {
											try {
												AdminLocalCleanup.deletePostFirestoreData(
													postId = currentPost.id,
													actorId = actorId,
													reason = "Your post was removed due to multiple reports.",
													notificationType = "post_removed_reports"
												)
												banner = BeloraBannerMessage(
													"Post removed after multiple reports.",
													FeedbackType.Success
												)
												onBack()
											} catch (e: Exception) {
												Log.e("PostDetails", "Auto delete failed", e)
												banner = BeloraBannerMessage(
													"Report submitted. Moderation will review.",
													FeedbackType.Warning
												)
											}
										}
									} else {
										banner = BeloraBannerMessage("Report submitted.", FeedbackType.Success)
									}
									reportingPost = false
									showReportDialog = false
								}.addOnFailureListener { e ->
									Log.e("PostDetails", "Report failed", e)
									banner = BeloraBannerMessage("Failed to report post.", FeedbackType.Error)
									reportingPost = false
									showReportDialog = false
								}
							}
							.addOnFailureListener { e ->
								Log.e("PostDetails", "Report check failed", e)
								banner = BeloraBannerMessage("Failed to report post.", FeedbackType.Error)
								reportingPost = false
								showReportDialog = false
							}
					},
					enabled = !reportingPost
				) {
					Text(if (reportingPost) "Reporting..." else "Report")
				}
			},
			dismissButton = {
				TextButton(
					onClick = { if (!reportingPost) showReportDialog = false },
					enabled = !reportingPost
				) { Text("Cancel") }
			}
		)
	}

	if (showAdminDeleteDialog && post != null) {
		AlertDialog(
			onDismissRequest = { if (!adminDeleting) showAdminDeleteDialog = false },
			title = { Text("Delete post?") },
			text = { Text("This will remove the post and notify the owner.") },
			confirmButton = {
				TextButton(
					onClick = {
						if (adminDeleting) return@TextButton
						val currentPost = post ?: return@TextButton
						adminDeleting = true
						scope.launch {
							try {
								adminDeletePost(currentPost)
								banner = BeloraBannerMessage("Post deleted", FeedbackType.Success)
								showAdminDeleteDialog = false
								onBack()
							} catch (e: Exception) {
								Log.e("PostDetails", "Cloud Function delete failed, trying local fallback", e)
								try {
									val adminId = FirebaseAuth.getInstance().currentUser?.uid
								AdminLocalCleanup.deletePostFirestoreData(
										postId = currentPost.id,
										actorId = adminId,
										reason = "Your post is deleted for some reason. If this is not please report an issue from your profile page.",
										notificationType = "admin_post_deleted"
								)
									banner = BeloraBannerMessage(
										"Post deleted (fallback mode). Enable Blaze for full backend enforcement.",
										FeedbackType.Warning
									)
									showAdminDeleteDialog = false
									onBack()
								} catch (fallbackError: Exception) {
									Log.e("PostDetails", "Fallback delete failed", fallbackError)
									banner = BeloraBannerMessage(
										fallbackError.message ?: "Failed to delete post",
										FeedbackType.Error
									)
								}
							} finally {
								adminDeleting = false
							}
						}
					},
					enabled = !adminDeleting
				) {
					Text(if (adminDeleting) "Deleting..." else "Delete")
				}
			},
			dismissButton = {
				TextButton(
					onClick = { if (!adminDeleting) showAdminDeleteDialog = false },
					enabled = !adminDeleting
				) { Text("Cancel") }
			}
		)
	}
}

private fun sendChatRequest(
	post: Post,
	message: String,
	onResult: (BeloraBannerMessage) -> Unit
) {
	val currentUser = FirebaseAuth.getInstance().currentUser ?: return
	val db = FirebaseFirestore.getInstance()

	db.collection("users").document(currentUser.uid).get()
		.addOnSuccessListener { userDoc ->
			val username = userDoc.getString("username") ?: "unknown"

			val request = hashMapOf(
				"postId" to post.id,
				"postOwnerId" to post.userId,
				"requesterId" to currentUser.uid,
				"requesterUsername" to username,
				"messagePreview" to message,
				"status" to "pending",
				"createdAt" to FieldValue.serverTimestamp()
			)

			db.collection("chat_requests").add(request)
				.addOnSuccessListener {
					onResult(BeloraBannerMessage("Chat request sent!", FeedbackType.Success))
					FcmWorkerClient.sendChatRequest(
						targetUserId = post.userId,
						requester = username,
						preview = message
					)
				}
				.addOnFailureListener { e ->
					Log.e("PostDetails", "Failed to send chat request", e)
					onResult(BeloraBannerMessage("Failed: ${e.message}", FeedbackType.Error))
				}
		}
		.addOnFailureListener { e ->
			Log.e("PostDetails", "Failed to get user", e)
			onResult(BeloraBannerMessage("Failed: ${e.message}", FeedbackType.Error))
		}
}

private suspend fun adminDeletePost(post: Post) {
	if (post.id.isBlank()) error("Post id missing")
	AdminFunctions.deletePost(
		postId = post.id,
		reason = "Your post is deleted for some reason. If this is not please report an issue from your profile page."
	)
	val adminId = FirebaseAuth.getInstance().currentUser?.uid ?: return
	if (post.userId.isNotBlank() && post.userId != adminId) {
		AdminLocalCleanup.sendPostDeletionNotification(
			actorId = adminId,
			targetUserId = post.userId,
			postId = post.id,
			reason = "Your post was removed. If this is a mistake, report an issue from your profile page.",
			type = "admin_post_deleted"
		)
	}
}

