package com.rs.campusconnect

import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.widget.Toast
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
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.toObject
import com.rs.campusconnect.ui.components.BeloraAvatar
import com.rs.campusconnect.ui.components.BeloraBackground
import com.rs.campusconnect.ui.components.BeloraCard
import com.rs.campusconnect.ui.components.BeloraFeedback
import com.rs.campusconnect.ui.components.BeloraPageHeader
import com.rs.campusconnect.ui.components.BeloraStatusChip
import com.rs.campusconnect.ui.components.BeloraTextField
import com.rs.campusconnect.ui.components.FeedbackType
import com.rs.campusconnect.ui.theme.BeloraTheme
import com.rs.campusconnect.ui.theme.LocalSpacing
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.launch

class AdminUsersActivity : ComponentActivity() {
	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setContent {
			BeloraTheme {
				AdminUsersScreen(onBack = { finish() })
			}
		}
	}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminUsersScreen(onBack: () -> Unit) {
	val spacing = LocalSpacing.current
	val context = LocalContext.current
	val currentUser = FirebaseAuth.getInstance().currentUser
	val db = FirebaseFirestore.getInstance()

	var isAdmin by remember { mutableStateOf(false) }
	var allUsers by remember { mutableStateOf<List<User>>(emptyList()) }
	var search by remember { mutableStateOf("") }
	var loading by remember { mutableStateOf(true) }
	var deleteTarget by remember { mutableStateOf<User?>(null) }
	var deletingUserId by remember { mutableStateOf<String?>(null) }
	var banner by remember { mutableStateOf<Pair<String, FeedbackType>?>(null) }
	val scope = rememberCoroutineScope()

	LaunchedEffect(Unit) {
		if (currentUser == null) return@LaunchedEffect
		val doc = db.collection("users").document(currentUser.uid).get().await()
		val role = doc.getString("role") ?: ""
		val isAdminFlag = doc.getBoolean("isAdmin") ?: false
		isAdmin = AdminConfig.isAdminEmail(currentUser.email) || role == "admin" || isAdminFlag
	}

	val filteredUsers by remember(allUsers, search) {
		derivedStateOf {
			val query = search.trim()
			if (query.isBlank()) allUsers
			else allUsers.filter {
				it.username.contains(query, true) ||
					it.name.contains(query, true) ||
					it.email.contains(query, true)
			}
		}
	}

	DisposableEffect(isAdmin) {
		if (!isAdmin) return@DisposableEffect onDispose { }
		val registration: ListenerRegistration = db.collection("users")
			.orderBy("username", Query.Direction.ASCENDING)
			.addSnapshotListener { snapshot, error ->
				if (error != null) {
					Log.e("AdminUsers", "Failed to load users", error)
					banner = (error.message ?: "Failed to load users") to FeedbackType.Error
					loading = false
					return@addSnapshotListener
				}
				allUsers = snapshot?.documents?.mapNotNull { doc ->
					doc.toObject<User>()?.copy(id = doc.id)
				} ?: emptyList()
				loading = false
			}
		onDispose { registration.remove() }
	}

	fun deleteUserData(user: User) {
		val userId = user.id
		if (userId.isBlank()) return
		deletingUserId = userId
		scope.launch {
			try {
				AdminFunctions.deleteUserCompletely(userId)
				Toast.makeText(context, "User deleted completely.", Toast.LENGTH_LONG).show()
				banner = "Deleted @${user.username.ifBlank { user.name }}" to FeedbackType.Success
			} catch (e: Exception) {
				Log.e("AdminUsers", "Cloud Function delete failed, trying local fallback", e)
				try {
					AdminLocalCleanup.deleteUserFirestoreData(userId)
					banner = "User data deleted. Auth account still exists (Blaze required)." to FeedbackType.Warning
					Toast.makeText(
						context,
						"Deleted Firestore data only. Delete Auth user manually in Firebase Console.",
						Toast.LENGTH_LONG
					).show()
				} catch (fallbackError: Exception) {
					Log.e("AdminUsers", "Local fallback failed", fallbackError)
					banner = (fallbackError.message ?: "Failed to delete user") to FeedbackType.Error
				}
			} finally {
				deletingUserId = null
			}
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
						title = "Users",
						subtitle = "Search and manage community accounts.",
						onBack = onBack
					)
				}

				if (!isAdmin) {
					item {
						BeloraFeedback(
							message = "Admin access required.",
							type = FeedbackType.Warning
						)
					}
				} else {
					item {
						BeloraCard(modifier = Modifier.fillMaxWidth(), elevated = false) {
							Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
								BeloraTextField(
									value = search,
									onValueChange = { search = it },
									label = "Search users",
									placeholder = "Username or email"
								)
							}
						}
					}

					banner?.let { (msg, type) ->
						item { BeloraFeedback(message = msg, type = type) }
					}

					if (loading) {
						items(4) { BeloraCard(modifier = Modifier.fillMaxWidth()) { Spacer(modifier = Modifier.height(24.dp)) } }
					} else if (filteredUsers.isEmpty()) {
						item {
							BeloraCard(modifier = Modifier.fillMaxWidth(), elevated = false) {
								Text("No users found.", style = MaterialTheme.typography.bodyMedium)
							}
						}
					} else {
						items(filteredUsers, key = { it.id }) { user ->
							BeloraCard(
								modifier = Modifier.fillMaxWidth(),
								onClick = {
									val intent = Intent(context, UserProfileActivity::class.java)
									intent.putExtra("userId", user.id)
									context.startActivity(intent)
								}
							) {
								Row(horizontalArrangement = Arrangement.spacedBy(spacing.md), verticalAlignment = Alignment.CenterVertically) {
									BeloraAvatar(name = user.username.ifBlank { user.name }, modifier = Modifier.size(48.dp))
									Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
										Text(
											text = user.name.ifBlank { "User" },
											style = MaterialTheme.typography.titleMedium,
											maxLines = 1,
											overflow = TextOverflow.Ellipsis
										)
										Text(
											text = "@${user.username.ifBlank { "username" }}",
											style = MaterialTheme.typography.bodySmall,
											color = MaterialTheme.colorScheme.onSurfaceVariant
										)
										Text(
											text = user.email.ifBlank { "no email" },
											style = MaterialTheme.typography.labelSmall,
											color = MaterialTheme.colorScheme.onSurfaceVariant
										)
									}
									BeloraStatusChip(
										label = "Delete",
										backgroundColor = MaterialTheme.colorScheme.errorContainer,
										contentColor = MaterialTheme.colorScheme.onErrorContainer,
										modifier = Modifier
											.padding(end = 4.dp)
											.clickable { deleteTarget = user }
									)
								}
							}
						}
					}
				}

				item { Spacer(modifier = Modifier.height(80.dp)) }
			}
		}
	}

	if (deleteTarget != null) {
		AlertDialog(
			onDismissRequest = { if (deletingUserId == null) deleteTarget = null },
			title = { Text("Delete user?") },
			text = { Text("This deletes user data, posts, chats, requests and Auth account.") },
			confirmButton = {
				TextButton(
					onClick = {
						deleteTarget?.let { deleteUserData(it) }
						deleteTarget = null
					},
					enabled = deletingUserId == null
				) {
					Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
						Icon(Icons.Filled.DeleteForever, contentDescription = null)
						Text(if (deletingUserId == null) "Delete" else "Deleting...")
					}
				}
			},
			dismissButton = {
				TextButton(
					onClick = { if (deletingUserId == null) deleteTarget = null },
					enabled = deletingUserId == null
				) {
					Text("Cancel")
				}
			}
		)
	}
}
