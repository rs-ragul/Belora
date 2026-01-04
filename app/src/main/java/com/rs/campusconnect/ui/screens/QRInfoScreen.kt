package com.rs.campusconnect.ui.screens

import android.content.ContentValues
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.widget.Button
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import coil.compose.AsyncImage
import com.bumptech.glide.Glide
import com.bumptech.glide.request.target.CustomTarget
import com.bumptech.glide.request.transition.Transition
import com.rs.campusconnect.viewmodel.ProfileViewModel
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QRInfoScreen(navController: NavController, profileViewModel: ProfileViewModel = viewModel()) {
    val user by profileViewModel.user.collectAsState()
    val qrState by profileViewModel.qrGenerationState.collectAsState()
    val context = LocalContext.current
    var bitmapToSave by remember { mutableStateOf<Bitmap?>(null) }

    // Pre-load the bitmap for saving
    user?.qrCodeUrl?.let {
        if (it.isNotEmpty()) {
            Glide.with(context).asBitmap().load(it).into(object : CustomTarget<Bitmap>() {
                override fun onResourceReady(resource: Bitmap, transition: Transition<in Bitmap>?) {
                    bitmapToSave = resource
                }
                override fun onLoadCleared(placeholder: Drawable?) {}
            })
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My QR Code") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                user?.let {
                    if (it.qrCodeUrl.isNotEmpty()) {
                        AsyncImage(
                            model = it.qrCodeUrl,
                            contentDescription = "User QR Code",
                            modifier = Modifier.size(280.dp),
                            contentScale = ContentScale.Fit
                        )
                    } else {
                        Text("You don\'t have a QR Code yet.", textAlign = TextAlign.Center)
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Text(
                        text = "Stick this QR code on your valuable items. If someone finds your item, they can scan this code to contact you privately.",
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    if (it.qrCodeUrl.isEmpty()) {
                        Button(onClick = { profileViewModel.generateAndUploadQrCode() }) {
                            Text("Generate My QR Code")
                        }
                    } else {
                        Button(onClick = { 
                            bitmapToSave?.let { bmp -> saveImageToGallery(context, bmp) } 
                        }) {
                            Text("Download QR Code")
                        }
                    }

                } ?: Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            }
            if (qrState is ProfileViewModel.QRGenerationState.Loading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            }
        }
    }
}

private fun saveImageToGallery(context: android.content.Context, bitmap: Bitmap) {
    val filename = "CampusConnect_QR_${System.currentTimeMillis()}.png"
    var fos: OutputStream? = null

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        context.contentResolver?.also { resolver ->
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES)
            }
            val imageUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            fos = imageUri?.let { resolver.openOutputStream(it) }
        }
    } else {
        val imagesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
        val image = File(imagesDir, filename)
        fos = FileOutputStream(image)
    }

    fos?.use {
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
        Toast.makeText(context, "QR Code saved to Gallery!", Toast.LENGTH_SHORT).show()
    }
}
