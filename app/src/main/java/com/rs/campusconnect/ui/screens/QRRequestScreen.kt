package com.rs.campusconnect.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.rs.campusconnect.viewmodel.QRRequestViewModel

@Composable
fun QRRequestScreen(navController: NavController, username: String, qrRequestViewModel: QRRequestViewModel = viewModel()) {
    val owner by qrRequestViewModel.owner.collectAsState()
    val requestState by qrRequestViewModel.requestState.collectAsState()
    val context = LocalContext.current

    var message by remember { mutableStateOf("I found an item of yours...") }

    LaunchedEffect(key1 = username) {
        qrRequestViewModel.findOwnerByUsername(username)
    }

    LaunchedEffect(key1 = requestState) {
        when (val state = requestState) {
            is QRRequestViewModel.RequestState.Sent -> {
                Toast.makeText(context, "Chat request sent!", Toast.LENGTH_SHORT).show()
                navController.popBackStack()
            }
            is QRRequestViewModel.RequestState.Error -> {
                Toast.makeText(context, state.message, Toast.LENGTH_LONG).show()
            }
            else -> Unit
        }
    }

    Scaffold {
        Box(modifier = Modifier.fillMaxSize().padding(it)) {
            owner?.let {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("CampusConnect", style = MaterialTheme.typography.headlineLarge)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("This item belongs to @${it.username}", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(32.dp))
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text("Message") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { qrRequestViewModel.sendChatRequest(message) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Request to Chat")
                    }
                }
            } ?: Column(
                modifier = Modifier.fillMaxSize(), 
                horizontalAlignment = Alignment.CenterHorizontally, 
                verticalArrangement = Arrangement.Center
            ) {
                 if (requestState !is QRRequestViewModel.RequestState.Error) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Finding owner...")
                } else {
                    Text((requestState as QRRequestViewModel.RequestState.Error).message)
                }
            }
            
            if (requestState is QRRequestViewModel.RequestState.Sending) {
                 CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
        }
    }
}
