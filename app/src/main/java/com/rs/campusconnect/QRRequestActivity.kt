package com.rs.campusconnect

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.rs.campusconnect.ui.components.BeloraBackground
import com.rs.campusconnect.ui.components.BeloraCard
import com.rs.campusconnect.ui.components.BeloraFeedback
import com.rs.campusconnect.ui.components.BeloraPageHeader
import com.rs.campusconnect.ui.components.BeloraPrimaryButton
import com.rs.campusconnect.ui.components.BeloraSkeleton
import com.rs.campusconnect.ui.components.BeloraTextField
import com.rs.campusconnect.ui.components.FeedbackType
import com.rs.campusconnect.ui.theme.BeloraTheme
import com.rs.campusconnect.ui.theme.LocalSpacing
import kotlinx.coroutines.tasks.await

class QRRequestActivity : ComponentActivity() {

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		val username = intent.getStringExtra("username") ?: intent.data?.lastPathSegment
		setContent { BeloraTheme { QRRequestScreen(username, onBack = { finish() }) } }
	}
}

@Composable
private fun QRRequestScreen(username: String?, onBack: () -> Unit) {
	val spacing = LocalSpacing.current
	val context = LocalContext.current
	val db = FirebaseFirestore.getInstance()
	var owner by remember { mutableStateOf<User?>(null) }
	var loading by remember { mutableStateOf(true) }
	var message by remember { mutableStateOf("") }
	var showDialog by remember { mutableStateOf(false) }
	var requestSent by remember { mutableStateOf(false) }

	LaunchedEffect(username) {
		if (username.isNullOrEmpty()) {
			Toast.makeText(context, "Invalid QR", Toast.LENGTH_SHORT).show()
			loading = false
			return@LaunchedEffect
		}
		try {
			val snapshot = db.collection("users").whereEqualTo("username", username).limit(1).get().await()
			if (snapshot.isEmpty) {
				Toast.makeText(context, "User not found", Toast.LENGTH_SHORT).show()
			} else {
				owner = snapshot.documents.first().toObject(User::class.java)?.copy(id = snapshot.documents.first().id)
			}
		} catch (e: Exception) {
			Log.e("QRRequest", "Failed to load owner", e)
			Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
		} finally {
			loading = false
		}
	}

	fun sendRequest() {
		val currentUser = FirebaseAuth.getInstance().currentUser ?: return
		val ownerUser = owner ?: return
		val text = message.trim()
		if (text.isEmpty()) return

		db.collection("users").document(currentUser.uid).get()
			.addOnSuccessListener { userDoc ->
				val requesterUsername = userDoc.getString("username") ?: "unknown"
				val request = hashMapOf(
					"postId" to "qr_scan_${System.currentTimeMillis()}",
					"postOwnerId" to ownerUser.id,
					"requesterId" to currentUser.uid,
					"requesterUsername" to requesterUsername,
					"messagePreview" to text,
					"status" to "pending",
					"createdAt" to FieldValue.serverTimestamp()
				)

				db.collection("chat_requests").add(request)
					.addOnSuccessListener {
						Toast.makeText(context, "Chat request sent", Toast.LENGTH_SHORT).show()
						requestSent = true
					}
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
				title = "Request owner",
				subtitle = "QR verification result",
				onBack = onBack
			)

			AnimatedVisibility(visible = requestSent, enter = fadeIn(), exit = fadeOut()) {
				BeloraFeedback(message = "Request sent. The owner will be notified.", type = FeedbackType.Success)
			}

			when {
				loading -> {
					BeloraCard(modifier = Modifier.fillMaxWidth()) {
						BeloraSkeleton(height = 140.dp, cornerRadius = 20.dp)
						BeloraSkeleton(height = 16.dp, widthFraction = 0.6f)
					}
				}
				owner == null || username.isNullOrEmpty() -> {
					BeloraCard(modifier = Modifier.fillMaxWidth()) {
						Text("Owner not found", style = MaterialTheme.typography.titleMedium)
						Text(
							"This QR is not linked to an active account.",
							style = MaterialTheme.typography.bodyMedium,
							color = MaterialTheme.colorScheme.onSurfaceVariant
						)
					}
				}
				else -> {
					BeloraCard(modifier = Modifier.fillMaxWidth()) {
						Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm), verticalAlignment = Alignment.CenterVertically) {
							Text(text = "Verified owner", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
							Icon(Icons.Filled.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
						}
						Text(
							text = owner?.name?.ifBlank { "Belora member" } ?: "Belora member",
							style = MaterialTheme.typography.titleLarge
						)
						Text(
							text = "@${owner?.username}",
							style = MaterialTheme.typography.bodyMedium,
							color = MaterialTheme.colorScheme.onSurfaceVariant
						)
						Text(
							text = "Send a secure message to return the item.",
							style = MaterialTheme.typography.bodyMedium
						)
						BeloraPrimaryButton(
							label = "Request Owner",
							onClick = { showDialog = true },
							modifier = Modifier.fillMaxWidth()
						)
					}
				}
			}

			BeloraCard(modifier = Modifier.fillMaxWidth(), elevated = false) {
				Text(
					text = "Trust reminder",
					style = MaterialTheme.typography.titleMedium
				)
				Text(
					text = "Belora protects your identity while connecting you with verified users.",
					style = MaterialTheme.typography.bodyMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
			}
		}
	}

	if (showDialog && owner != null) {
		AlertDialog(
			onDismissRequest = { showDialog = false },
			title = { Text("Send a request") },
			text = {
				Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
					Text(
						text = "Let the owner know what you found.",
						style = MaterialTheme.typography.bodyMedium,
						color = MaterialTheme.colorScheme.onSurfaceVariant
					)
					BeloraTextField(
						value = message,
						onValueChange = { message = it },
						label = "Message",
						placeholder = "I found your item near...",
						singleLine = false
					)
				}
			},
			confirmButton = {
				TextButton(onClick = { sendRequest(); showDialog = false }) { Text("Send", fontWeight = FontWeight.SemiBold) }
			},
			dismissButton = {
				TextButton(onClick = { showDialog = false }) { Text("Cancel") }
			}
		)
	}
}
