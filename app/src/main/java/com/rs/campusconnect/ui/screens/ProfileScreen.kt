package com.rs.campusconnect.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.rs.campusconnect.viewmodel.ProfileViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(navController: NavController, profileViewModel: ProfileViewModel = viewModel()) {
    val user by profileViewModel.user.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Profile") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        user?.let {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(it.name, style = MaterialTheme.typography.headlineLarge)
                Text("@${it.username}", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                
                Spacer(modifier = Modifier.height(32.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    Text("Posts: ${it.postsCreated}")
                    Text("Helps: ${it.successfulHelps}")
                    Text("Rating: ${String.format("%.1f", if (it.ratingCount > 0) it.ratingSum / it.ratingCount else 0.0)}")
                }

                Spacer(modifier = Modifier.height(32.dp))

                Button(onClick = { navController.navigate("my_posts") }, modifier = Modifier.fillMaxWidth()) {
                    Text("My Posts")
                }
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = { navController.navigate("chat_requests") }, modifier = Modifier.fillMaxWidth()) {
                    Text("Chat Requests")
                }
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = { navController.navigate("qr_info") }, modifier = Modifier.fillMaxWidth()) {
                    Text("My QR Code")
                }

                Spacer(modifier = Modifier.weight(1f))

                OutlinedButton(onClick = { 
                    profileViewModel.logout()
                    navController.navigate("auth") {
                        popUpTo("home") { inclusive = true }
                    }
                }, modifier = Modifier.fillMaxWidth()) {
                    Text("Logout")
                }
            }
        } ?: Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
    }
}
