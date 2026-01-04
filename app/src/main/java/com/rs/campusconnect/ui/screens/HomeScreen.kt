package com.rs.campusconnect.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.rs.campusconnect.viewmodel.HomeViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(navController: NavController, homeViewModel: HomeViewModel = viewModel()) {
    val displayName by homeViewModel.displayName

    val scannerLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        result.contents?.let {
            val uri = Uri.parse(it)
            val username = uri.getQueryParameter("user")
            if (!username.isNullOrEmpty()) {
                navController.navigate("qr_request/$username")
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Belora") },
                actions = {
                    IconButton(onClick = { navController.navigate("profile") }) {
                        Icon(Icons.Filled.AccountCircle, contentDescription = "Profile")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            Text(
                text = "Welcome, $displayName!",
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = "What would you like to do today?",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(top = 8.dp)
            )

            Spacer(modifier = Modifier.height(32.dp))

            Button(
                onClick = { navController.navigate("lost_posts") },
                modifier = Modifier.fillMaxWidth().height(80.dp)
            ) {
                Text("Lost Item Posts", style = MaterialTheme.typography.titleLarge)
            }
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = { navController.navigate("found_posts") },
                modifier = Modifier.fillMaxWidth().height(80.dp)
            ) {
                Text("Found Item Posts", style = MaterialTheme.typography.titleLarge)
            }

            Spacer(modifier = Modifier.weight(1f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedButton(
                    onClick = { 
                        val options = ScanOptions().apply {
                            setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                            setPrompt("Scan a Belora QR Code")
                            setCameraId(0)
                            setBeepEnabled(true)
                        }
                        scannerLauncher.launch(options)
                     },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Scan QR")
                }
                Button(
                    onClick = { navController.navigate("create_post") },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Create Post")
                }
            }
        }
    }
}
