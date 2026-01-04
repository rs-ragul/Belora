package com.rs.campusconnect.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.rs.campusconnect.viewmodel.PostDetailsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostDetailsScreen(
    navController: NavController,
    postId: String,
    postDetailsViewModel: PostDetailsViewModel = viewModel()
) {
    val post by postDetailsViewModel.post.collectAsState()

    LaunchedEffect(key1 = postId) {
        postDetailsViewModel.fetchPost(postId)
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text(post?.title ?: "Post Details") }) }
    ) { padding ->
        post?.let { p ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // DEFINITIVE FIX: Use a null-safe check for the imageUrl
                if (!p.imageUrl.isNullOrEmpty()) {
                    AsyncImage(
                        model = p.imageUrl,
                        contentDescription = "Post Image",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                }
                Text(p.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Category: ${p.type.uppercase()}", style = MaterialTheme.typography.bodyLarge)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Location: ${p.location}", style = MaterialTheme.typography.bodyLarge)
                Spacer(modifier = Modifier.height(16.dp))
                Text(p.description, style = MaterialTheme.typography.bodyLarge)
                Spacer(modifier = Modifier.height(16.dp))
                Text("Posted by: @${p.username}", style = MaterialTheme.typography.bodyMedium)

                Spacer(modifier = Modifier.weight(1f))

                Button(onClick = { /* TODO: Initiate Chat Request */ }, modifier = Modifier.fillMaxWidth()) {
                    Text("Contact Owner")
                }
            }
        } ?: Box(modifier = Modifier.fillMaxSize()) { CircularProgressIndicator() }
    }
}
