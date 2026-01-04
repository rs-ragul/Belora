package com.rs.campusconnect.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.rs.campusconnect.ui.components.PostCard
import com.rs.campusconnect.viewmodel.PostViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoundPostsScreen(navController: NavController, postViewModel: PostViewModel = viewModel()) {
    val posts by postViewModel.filteredPosts.collectAsState()
    val isLoading by postViewModel.isLoading.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var locationQuery by remember { mutableStateOf("") }
    var sortOption by remember { mutableStateOf("Newest First") }

    LaunchedEffect(key1 = Unit) {
        postViewModel.fetchPosts("found")
    }

    LaunchedEffect(searchQuery, locationQuery, sortOption) {
        postViewModel.filterPosts(searchQuery, locationQuery, sortOption)
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Found Items") }) }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).padding(16.dp)) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search...") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = locationQuery,
                    onValueChange = { locationQuery = it },
                    label = { Text("Location") },
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(onClick = { sortOption = if (sortOption == "Newest First") "Oldest First" else "Newest First" }) {
                    Text(sortOption)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (isLoading) {
                CircularProgressIndicator()
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    items(posts) { post ->
                        PostCard(post = post) {
                            navController.navigate("post_details/${post.id}")
                        }
                    }
                }
            }
        }
    }
}
