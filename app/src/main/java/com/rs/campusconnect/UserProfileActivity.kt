package com.rs.campusconnect

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Report
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.rs.campusconnect.ui.components.BeloraAvatar
import com.rs.campusconnect.ui.components.BeloraBackground
import com.rs.campusconnect.ui.components.BeloraBannerHost
import com.rs.campusconnect.ui.components.BeloraBannerMessage
import com.rs.campusconnect.ui.components.BeloraCard
import com.rs.campusconnect.ui.components.BeloraCardSkeleton
import com.rs.campusconnect.ui.components.BeloraEmptyState
import com.rs.campusconnect.ui.components.BeloraPageHeader
import com.rs.campusconnect.ui.components.BeloraStatusChip
import com.rs.campusconnect.ui.components.BeloraSecondaryButton
import com.rs.campusconnect.ui.components.BeloraSkeleton
import com.rs.campusconnect.ui.components.FeedbackType
import com.rs.campusconnect.ui.components.formatTimestampShort
import com.rs.campusconnect.ui.theme.BeloraTheme
import com.rs.campusconnect.ui.theme.LocalSpacing
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay

class UserProfileActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val userId = intent.getStringExtra("userId")

        if (userId == null) {
            finish()
            return
        }

        setContent {
            BeloraTheme {
                UserProfileScreen(userId) { finish() }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UserProfileScreen(userId: String, onBack: () -> Unit) {
    val spacing = LocalSpacing.current
    val db = FirebaseFirestore.getInstance()
    val currentUser = FirebaseAuth.getInstance().currentUser
    val context = LocalContext.current

    var name by remember { mutableStateOf("User") }
    var username by remember { mutableStateOf("unknown") }
    var posts by remember { mutableStateOf(0L) }
    var helps by remember { mutableStateOf(0L) }
    var rating by remember { mutableStateOf(0.0) }
    var reports by remember { mutableStateOf(0L) }
    var isAdmin by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var deletingUser by remember { mutableStateOf(false) }
    var userPosts by remember { mutableStateOf<List<Post>>(emptyList()) }
    var loadingPosts by remember { mutableStateOf(true) }
    var loadingProfile by remember { mutableStateOf(true) }
    var banner by remember { mutableStateOf<BeloraBannerMessage?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(banner) {
        if (banner != null) {
            delay(2200)
            banner = null
        }
    }

    LaunchedEffect(userId) {
        db.collection("users").document(userId)
            .addSnapshotListener { doc, error ->
                if (error != null) {
                    Log.e("UserProfile", "Error fetching user", error)
                    banner = BeloraBannerMessage("Error loading user profile", FeedbackType.Error)
                    loadingProfile = false
                    return@addSnapshotListener
                }
                if (doc != null && doc.exists()) {
                    name = doc.getString("name") ?: "User"
                    username = doc.getString("username") ?: "unknown"
                    posts = doc.getLong("postsCreated") ?: 0
                    helps = doc.getLong("successfulHelps") ?: 0
                    val reportValue = doc.get("reportCount")
                    reports = when (reportValue) {
                        is Long -> reportValue
                        is Int -> reportValue.toLong()
                        else -> 0L
                    }
                    Log.d("UserProfile", "Reports for $userId: $reports (raw: $reportValue)")
                    val ratingSum = doc.getDouble("ratingSum") ?: 0.0
                    val ratingCount = doc.getLong("ratingCount") ?: 0L
                    rating = if (ratingCount > 0) ratingSum / ratingCount else 0.0
                }
                loadingProfile = false
            }
    }

    LaunchedEffect(currentUser?.uid) {
        if (currentUser == null) return@LaunchedEffect
        val doc = db.collection("users").document(currentUser.uid).get().await()
        val role = doc.getString("role") ?: ""
        val isAdminFlag = doc.getBoolean("isAdmin") ?: false
        isAdmin = AdminConfig.isAdminEmail(currentUser.email) || role == "admin" || isAdminFlag
    }

    LaunchedEffect(userId) {
        loadingPosts = true
        try {
            val snapshot = db.collection("posts")
                .whereEqualTo("userId", userId)
                .get()
                .await()

            userPosts = snapshot.documents.mapNotNull { doc ->
                doc.toObject(Post::class.java)?.apply { id = doc.id }
            }.sortedByDescending { post -> post.timestamp?.toDate()?.time ?: 0L }
        } catch (e: Exception) {
            Log.e("UserProfile", "Failed loading user posts", e)
        } finally {
            loadingPosts = false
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
                title = "User profile",
                subtitle = "Community trust and activity",
                onBack = onBack
            )

            BeloraBannerHost(banner = banner)

            if (loadingProfile) {
                BeloraCard(modifier = Modifier.fillMaxWidth(), elevated = false) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                        BeloraSkeleton(height = 22.dp, widthFraction = 0.4f)
                        BeloraSkeleton(height = 14.dp, widthFraction = 0.3f)
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
                        StatCardSkeleton(modifier = Modifier.weight(1f))
                        StatCardSkeleton(modifier = Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
                        StatCardSkeleton(modifier = Modifier.weight(1f))
                        StatCardSkeleton(modifier = Modifier.weight(1f))
                    }
                }
            } else {
                BeloraCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(spacing.md),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BeloraAvatar(
                            name = name,
                            modifier = Modifier.size(68.dp),
                            backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(text = name, style = MaterialTheme.typography.headlineSmall)
                            Text(
                                text = "@$username",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (reports > 0) {
                            BeloraStatusChip(
                                label = "$reports reports",
                                backgroundColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
                        StatCard(
                            label = "Posts",
                            value = posts.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            label = "Helps",
                            value = helps.toString(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
                        StatCard(
                            label = "Rating",
                            value = String.format("%.1f", rating),
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            label = "Reports",
                            value = reports.toString(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            if (currentUser?.uid != null && currentUser.uid != userId) {
                BeloraSecondaryButton(
                    label = "Report user",
                    leadingIcon = { Icon(Icons.Filled.Report, null) },
                    onClick = { showReportDialog = true },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (isAdmin && currentUser?.uid != userId) {
                BeloraCard(modifier = Modifier.fillMaxWidth(), elevated = false) {
                    Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        Text("Admin actions", style = MaterialTheme.typography.titleMedium)
                        BeloraSecondaryButton(
                            label = "Delete user",
                            leadingIcon = { Icon(Icons.Filled.DeleteForever, null) },
                            onClick = { showDeleteDialog = true },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "Deletes Firestore + Auth account completely.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Text(
                text = "Posts by @$username",
                style = MaterialTheme.typography.titleMedium
            )

            if (loadingPosts) {
                BeloraCardSkeleton(modifier = Modifier.fillMaxWidth())
                BeloraCardSkeleton(modifier = Modifier.fillMaxWidth())
            } else if (userPosts.isEmpty()) {
                BeloraEmptyState(
                    icon = Icons.Filled.List,
                    title = "No posts yet",
                    message = "This user has not posted any lost or found reports."
                )
            } else {
                userPosts.forEach { post ->
                    BeloraCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            val intent = Intent(context, PostDetailsActivity::class.java)
                            intent.putExtra("postId", post.id)
                            context.startActivity(intent)
                        }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = post.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = post.location,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatTimestampShort(post.timestamp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BeloraStatusChip(
                                label = post.type.replaceFirstChar { it.uppercase() },
                                backgroundColor = if (post.type == "found") {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                },
                                contentColor = if (post.type == "found") {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.size(spacing.sm))
        }
    }

    if (showReportDialog && currentUser != null) {
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text("Report user") },
            text = { Text("Report @$username for review?") },
            confirmButton = {
                TextButton(onClick = {
                    db.collection("reports")
                        .whereEqualTo("reporterId", currentUser.uid)
                        .whereEqualTo("reportedUserId", userId)
                        .limit(1)
                        .get()
                        .addOnSuccessListener { existing ->
                            if (!existing.isEmpty) {
                                banner = BeloraBannerMessage("You already reported this user.", FeedbackType.Info)
                                showReportDialog = false
                                return@addOnSuccessListener
                            }

                            val report = hashMapOf(
                                "reporterId" to currentUser.uid,
                                "reportedUserId" to userId,
                                "timestamp" to FieldValue.serverTimestamp()
                            )
                            db.collection("reports").add(report)
                                .addOnSuccessListener {
                                    db.collection("users").document(userId)
                                        .update("reportCount", FieldValue.increment(1))
                                        .addOnSuccessListener {
                                            banner = BeloraBannerMessage("Report sent.", FeedbackType.Success)
                                        }
                                }
                                .addOnFailureListener {
                                    banner = BeloraBannerMessage("Failed to report.", FeedbackType.Error)
                                }
                            showReportDialog = false
                        }
                        .addOnFailureListener {
                            banner = BeloraBannerMessage("Failed to report.", FeedbackType.Error)
                            showReportDialog = false
                        }
                }) { Text("Report") }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteDialog && currentUser != null) {
        AlertDialog(
            onDismissRequest = { if (!deletingUser) showDeleteDialog = false },
            title = { Text("Delete user?") },
            text = { Text("This deletes Firestore user data, posts, chats, requests, and Auth account.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (deletingUser) return@TextButton
                        deletingUser = true
                        scope.launch {
                            try {
                                AdminFunctions.deleteUserCompletely(userId)
                                banner = BeloraBannerMessage("User deleted completely.", FeedbackType.Success)
                                showDeleteDialog = false
                                onBack()
                            } catch (e: Exception) {
                                Log.e("UserProfile", "Cloud Function delete failed, trying local fallback", e)
                                try {
                                    AdminLocalCleanup.deleteUserFirestoreData(userId)
                                    banner = BeloraBannerMessage(
                                        "User data deleted. Auth account still exists (Blaze required).",
                                        FeedbackType.Warning
                                    )
                                    showDeleteDialog = false
                                    onBack()
                                } catch (fallbackError: Exception) {
                                    Log.e("UserProfile", "Local fallback failed", fallbackError)
                                    banner = BeloraBannerMessage(
                                        fallbackError.message ?: "Failed to delete user",
                                        FeedbackType.Error
                                    )
                                }
                            } finally {
                                deletingUser = false
                            }
                        }
                    },
                    enabled = !deletingUser
                ) { Text(if (deletingUser) "Deleting..." else "Delete") }
            },
            dismissButton = {
                TextButton(
                    onClick = { if (!deletingUser) showDeleteDialog = false },
                    enabled = !deletingUser
                ) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    val spacing = LocalSpacing.current
    BeloraCard(modifier = modifier, elevated = false, tonal = true) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StatCardSkeleton(modifier: Modifier = Modifier) {
    val spacing = LocalSpacing.current
    BeloraCard(modifier = modifier, elevated = false, tonal = true) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            BeloraSkeleton(height = 26.dp, widthFraction = 0.55f)
            Spacer(modifier = Modifier.size(6.dp))
            BeloraSkeleton(height = 12.dp, widthFraction = 0.45f)
        }
    }
}
