package com.rs.campusconnect

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.MarkEmailUnread
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.rs.campusconnect.ui.components.BeloraBackground
import com.rs.campusconnect.ui.components.BeloraBannerHost
import com.rs.campusconnect.ui.components.BeloraBannerMessage
import com.rs.campusconnect.ui.components.BeloraCard
import com.rs.campusconnect.ui.components.BeloraGradientCard
import com.rs.campusconnect.ui.components.BeloraPageHeader
import com.rs.campusconnect.ui.components.BeloraSecondaryButton
import com.rs.campusconnect.ui.components.BeloraSkeleton
import com.rs.campusconnect.ui.components.BeloraDangerButton
import com.rs.campusconnect.ui.components.FeedbackType
import com.rs.campusconnect.ui.theme.BeloraTheme
import com.rs.campusconnect.ui.theme.LocalSpacing
import kotlinx.coroutines.delay

class ProfileActivity : ComponentActivity() {

	private val auth = FirebaseAuth.getInstance()

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)

		setContent {
			BeloraTheme {
				ProfileScreen(
					onBack = { finish() },
					onMyPosts = { startActivity(Intent(this, MyPostsActivity::class.java)) },
					onChatRequests = { startActivity(Intent(this, ChatRequestsActivity::class.java)) },
					onMyChats = { startActivity(Intent(this, InboxActivity::class.java)) },
					onMyQR = { startActivity(Intent(this, QRInfoActivity::class.java)) },
					onAdminUsers = { startActivity(Intent(this, AdminUsersActivity::class.java)) },
					onLogout = {
						auth.signOut()
						GoogleSessionManager.signOut(this) {
							startActivity(Intent(this, MainActivity::class.java))
							finishAffinity()
						}
					}
				)
			}
		}
	}
}

@Composable
fun ProfileScreen(
	onBack: () -> Unit,
	onMyPosts: () -> Unit,
	onChatRequests: () -> Unit,
	onMyChats: () -> Unit,
	onMyQR: () -> Unit,
	onAdminUsers: () -> Unit,
	onLogout: () -> Unit
) {
	val spacing = LocalSpacing.current
	val uriHandler = LocalUriHandler.current
	var name by remember { mutableStateOf("") }
	var username by remember { mutableStateOf("") }
	var posts by remember { mutableStateOf(0L) }
	var helps by remember { mutableStateOf(0L) }
	var rating by remember { mutableStateOf(0.0) }
	var reports by remember { mutableStateOf(0L) }
	var isAdmin by remember { mutableStateOf(false) }
	var loadingProfile by remember { mutableStateOf(true) }
	var pendingChatRequests by remember { mutableStateOf(0) }
	var banner by remember { mutableStateOf<BeloraBannerMessage?>(null) }

	DisposableEffect(Unit) {
		val user = FirebaseAuth.getInstance().currentUser
		if (user == null) {
			loadingProfile = false
			pendingChatRequests = 0
			return@DisposableEffect onDispose { }
		}

		val db = FirebaseFirestore.getInstance()
		val profileRegistration = db.collection("users").document(user.uid)
			.addSnapshotListener { doc, _ ->
				if (doc != null && doc.exists()) {
					name = doc.getString("name") ?: ""
					username = doc.getString("username") ?: ""
					posts = doc.getLong("postsCreated") ?: 0
					helps = doc.getLong("successfulHelps") ?: 0
					reports = doc.getLong("reportCount") ?: 0
					val role = doc.getString("role") ?: ""
					val isAdminFlag = doc.getBoolean("isAdmin") ?: false
					isAdmin = AdminConfig.isAdminEmail(user.email) || role == "admin" || isAdminFlag

					val ratingSum = doc.getDouble("ratingSum") ?: 0.0
					val ratingCount = doc.getLong("ratingCount") ?: 0L
					rating = if (ratingCount > 0) ratingSum / ratingCount else 0.0
				}
				loadingProfile = false
			}
		val requestsRegistration = db.collection("chat_requests")
			.whereEqualTo("postOwnerId", user.uid)
			.whereEqualTo("status", "pending")
			.addSnapshotListener { snapshot, _ ->
				pendingChatRequests = snapshot?.size() ?: 0
			}

		onDispose {
			profileRegistration.remove()
			requestsRegistration.remove()
		}
	}

	LaunchedEffect(banner) {
		if (banner != null) {
			delay(2400)
			banner = null
		}
	}

	BeloraBackground {
		Column(
			modifier = Modifier
				.fillMaxSize()
				.padding(horizontal = spacing.xl, vertical = spacing.section)
				.verticalScroll(rememberScrollState()),
			verticalArrangement = Arrangement.spacedBy(spacing.lg)
		) {
			BeloraPageHeader(
				title = "Profile",
				subtitle = "Your account overview and quick actions.",
				onBack = onBack
			)

			BeloraBannerHost(banner = banner)

			if (loadingProfile) {
				BeloraCard(modifier = Modifier.fillMaxWidth(), elevated = false) {
					Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
						BeloraSkeleton(height = 24.dp, widthFraction = 0.5f)
						BeloraSkeleton(height = 14.dp, widthFraction = 0.35f)
						BeloraSkeleton(height = 12.dp, widthFraction = 0.6f)
					}
				}

				Row(
					modifier = Modifier.fillMaxWidth(),
					horizontalArrangement = Arrangement.spacedBy(spacing.md)
				) {
					StatChipSkeleton(modifier = Modifier.weight(1f))
					StatChipSkeleton(modifier = Modifier.weight(1f))
					StatChipSkeleton(modifier = Modifier.weight(1f))
					StatChipSkeleton(modifier = Modifier.weight(1f))
				}
			} else {
				BeloraGradientCard(modifier = Modifier.fillMaxWidth()) {
					Row(horizontalArrangement = Arrangement.spacedBy(spacing.md), verticalAlignment = Alignment.CenterVertically) {
						Icon(
							Icons.Filled.AccountCircle,
							contentDescription = null,
							modifier = Modifier.size(72.dp),
							tint = MaterialTheme.colorScheme.onPrimary
						)
						Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
							Text(
								text = name.ifBlank { "Your profile" },
								style = MaterialTheme.typography.headlineSmall,
								color = MaterialTheme.colorScheme.onPrimary,
								maxLines = 1,
								overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
							)
							Text(
								text = if (username.isBlank()) "@username" else "@$username",
								style = MaterialTheme.typography.bodyMedium,
								color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
								maxLines = 1,
								overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
							)
						}
					}
				}

				Row(
					modifier = Modifier.fillMaxWidth(),
					horizontalArrangement = Arrangement.spacedBy(spacing.md)
				) {
					StatChip(modifier = Modifier.weight(1f), label = "Posts", value = posts.toString())
					StatChip(modifier = Modifier.weight(1f), label = "Helps", value = helps.toString())
					StatChip(modifier = Modifier.weight(1f), label = "Rating", value = String.format("%.1f", rating))
					StatChip(modifier = Modifier.weight(1f), label = "Reports", value = reports.toString())
				}
			}

			Text(
				text = "Account",
				style = MaterialTheme.typography.titleMedium,
				color = MaterialTheme.colorScheme.onBackground
			)

			BeloraSecondaryButton(
				label = "My Posts",
				leadingIcon = { Icon(Icons.Filled.List, null) },
				onClick = onMyPosts,
				modifier = Modifier.fillMaxWidth()
			)

			BeloraSecondaryButton(
				label = if (pendingChatRequests > 0) {
					"Chat Requests ($pendingChatRequests)"
				} else {
					"Chat Requests"
				},
				leadingIcon = { Icon(Icons.Filled.MarkEmailUnread, null) },
				onClick = onChatRequests,
				modifier = Modifier.fillMaxWidth()
			)

			BeloraSecondaryButton(
				label = "My Chats",
				leadingIcon = { Icon(Icons.Filled.Chat, null) },
				onClick = onMyChats,
				modifier = Modifier.fillMaxWidth()
			)

			BeloraSecondaryButton(
				label = "My QR Code",
				leadingIcon = { Icon(Icons.Filled.QrCode2, null) },
				onClick = onMyQR,
				modifier = Modifier.fillMaxWidth()
			)

			if (isAdmin) {
				Text(
					text = "Admin tools",
					style = MaterialTheme.typography.titleMedium,
					color = MaterialTheme.colorScheme.onBackground
				)
				BeloraSecondaryButton(
					label = "Users",
					leadingIcon = { Icon(Icons.Filled.List, null) },
					onClick = onAdminUsers,
					modifier = Modifier.fillMaxWidth()
				)
				BeloraSecondaryButton(
					label = "Notify update to all users",
					leadingIcon = { Icon(Icons.Filled.MarkEmailUnread, null) },
					onClick = {
						val adminUser = FirebaseAuth.getInstance().currentUser
						if (adminUser == null) {
							banner = BeloraBannerMessage("Please sign in again", FeedbackType.Error)
							return@BeloraSecondaryButton
						}
						AppUpdateAnnouncement.publish(
							db = FirebaseFirestore.getInstance(),
							adminUser = adminUser
						) { success, message ->
							banner = BeloraBannerMessage(
								message,
								if (success) FeedbackType.Success else FeedbackType.Error
							)
						}
					},
					modifier = Modifier.fillMaxWidth()
				)
			}

			BeloraSecondaryButton(
				label = "Report issue or Contact",
				leadingIcon = { Icon(Icons.Filled.SupportAgent, null) },
				onClick = { uriHandler.openUri("https://rscreationstech.vercel.app/contact") },
				modifier = Modifier.fillMaxWidth()
			)

			Spacer(modifier = Modifier.height(spacing.sm))

			BeloraDangerButton(
				label = "Logout",
				leadingIcon = { Icon(Icons.Filled.Logout, null) },
				onClick = onLogout,
				modifier = Modifier.fillMaxWidth()
			)

			PoweredBy()
		}
	}
}

@Composable
private fun StatChip(modifier: Modifier = Modifier, label: String, value: String) {
	BeloraCard(modifier = modifier, elevated = false) {
		Column(
			modifier = Modifier
				.fillMaxWidth()
				.heightIn(min = 64.dp),
			verticalArrangement = Arrangement.Center,
			horizontalAlignment = Alignment.CenterHorizontally
		) {
			Text(text = value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
			Text(text = label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
		}
	}
}

@Composable
private fun StatChipSkeleton(modifier: Modifier = Modifier) {
	BeloraCard(modifier = modifier, elevated = false) {
		Column(
			modifier = Modifier
				.fillMaxWidth()
				.heightIn(min = 64.dp),
			verticalArrangement = Arrangement.Center,
			horizontalAlignment = Alignment.CenterHorizontally
		) {
			BeloraSkeleton(height = 22.dp, widthFraction = 0.6f)
			Spacer(modifier = Modifier.height(6.dp))
			BeloraSkeleton(height = 12.dp, widthFraction = 0.55f)
		}
	}
}

@Composable
private fun PoweredBy() {
	val uriHandler = LocalUriHandler.current
	Column(
		modifier = Modifier.fillMaxWidth(),
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(2.dp)
	) {
		Text(
			text = "Powered by",
			style = MaterialTheme.typography.bodySmall,
			color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
		)
		Text(
			text = "RS Creations Tech",
			style = MaterialTheme.typography.labelMedium,
			color = MaterialTheme.colorScheme.primary,
			textDecoration = TextDecoration.Underline,
			modifier = Modifier
				.padding(bottom = 8.dp)
				.clickable { uriHandler.openUri("https://rscreationstech.vercel.app/") }
		)
	}
}
