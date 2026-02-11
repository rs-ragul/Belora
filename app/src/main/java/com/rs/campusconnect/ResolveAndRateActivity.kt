package com.rs.campusconnect

import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.toObject
import com.rs.campusconnect.ui.theme.BeloraTheme
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class ResolveAndRateActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val postId = intent.getStringExtra("postId")
        setContent { BeloraTheme { ResolveAndRateScreen(postId) { finish() } } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ResolveAndRateScreen(postId: String?, onResolved: () -> Unit) {
    val context = LocalContext.current
    val db = FirebaseFirestore.getInstance()
    val scope = rememberCoroutineScope()
    var users by remember { mutableStateOf<List<User>>(emptyList()) }
    var title by remember { mutableStateOf("Resolve & Rate") }
    var loading by remember { mutableStateOf(true) }
    var showDialog by remember { mutableStateOf(false) }
    var selectedUser by remember { mutableStateOf<User?>(null) }
    var rating by remember { mutableStateOf(3f) }

    LaunchedEffect(postId) {
        try {
            val currentUser = FirebaseAuth.getInstance().currentUser ?: return@LaunchedEffect
            if (postId == null) return@LaunchedEffect
            val postDoc = db.collection("posts").document(postId).get().await()
            val post = postDoc.toObject<Post>()

            val requestsSnapshot = db.collection("chat_requests")
                .whereEqualTo("postId", postId)
                .whereEqualTo("status", "accepted")
                .whereEqualTo("postOwnerId", currentUser.uid)
                .get()
                .await()

            val people = mutableListOf<User>()
            for (doc in requestsSnapshot.documents) {
                val requesterId = doc.getString("requesterId") ?: continue
                val userDoc = db.collection("users").document(requesterId).get().await()
                val user = userDoc.toObject<User>()?.copy(id = userDoc.id) ?: continue
                people.add(user)
            }
            users = people
            title = if (post?.type == "found") "Who is the owner?" else "Who helped you resolve this?"
        } catch (e: Exception) {
            Log.e("ResolveAndRate", "Failed to load", e)
            Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
        } finally {
            loading = false
        }
    }

    fun resolve(user: User, ratingValue: Float) {
        val userRef = db.collection("users").document(user.id)

        db.runBatch { batch ->
            batch.update(userRef, "ratingSum", FieldValue.increment(ratingValue.toDouble()))
            batch.update(userRef, "ratingCount", FieldValue.increment(1))
            batch.update(userRef, "successfulHelps", FieldValue.increment(1))
        }.addOnSuccessListener {
            if (postId == null) {
                Toast.makeText(context, "Post resolved and rating submitted!", Toast.LENGTH_SHORT).show()
                onResolved()
                return@addOnSuccessListener
            }
            val actorId = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
            scope.launch {
                try {
                    AdminLocalCleanup.deletePostFirestoreData(
                        postId = postId,
                        actorId = actorId
                    )
                    Toast.makeText(context, "Post resolved and rating submitted!", Toast.LENGTH_SHORT).show()
                    onResolved()
                } catch (e: Exception) {
                    Log.e("ResolveAndRate", "Cleanup failed", e)
                    Toast.makeText(context, "Resolved, but cleanup failed.", Toast.LENGTH_SHORT).show()
                    onResolved()
                }
            }
        }.addOnFailureListener {
            Toast.makeText(context, "Failed to submit rating", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(title) },
                    scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
                )
                Box(
                    modifier = Modifier
                        .height(4.dp)
                        .fillMaxWidth()
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color(0xFF667EEA), Color(0xFF764BA2), Color(0xFF667EEA))
                            )
                        )
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when {
                loading -> {
                    CircularProgressIndicator()
                }
                users.isEmpty() -> {
                    Text("No helpers to rate yet.", style = MaterialTheme.typography.bodyMedium)
                }
                else -> {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(users) { user ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedUser = user; showDialog = true }
                                    .padding(12.dp)
                            ) {
                                Text("@${user.username}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("Tap to rate", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDialog && selectedUser != null) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Rate ${selectedUser!!.username}") },
            text = {
                OutlinedTextField(
                    value = rating.toString(),
                    onValueChange = { value -> rating = value.toFloatOrNull() ?: 3f },
                    label = { Text("Rating (1-5)") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    resolve(selectedUser!!, rating.coerceIn(1f, 5f))
                    showDialog = false
                }) { Text("Submit") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } }
        )
    }
}
