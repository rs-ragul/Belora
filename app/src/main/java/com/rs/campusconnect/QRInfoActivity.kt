package com.rs.campusconnect

import android.content.ContentValues
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.bumptech.glide.Glide
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.rs.campusconnect.ui.components.BeloraBackground
import com.rs.campusconnect.ui.components.BeloraCard
import com.rs.campusconnect.ui.components.BeloraFeedback
import com.rs.campusconnect.ui.components.BeloraPageHeader
import com.rs.campusconnect.ui.components.BeloraPrimaryButton
import com.rs.campusconnect.ui.components.BeloraSkeleton
import com.rs.campusconnect.ui.components.FeedbackType
import com.rs.campusconnect.ui.theme.BeloraTheme
import com.rs.campusconnect.ui.theme.LocalSpacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

class QRInfoActivity : ComponentActivity() {
	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		setContent { BeloraTheme { QRInfoScreen(onBack = { finish() }) } }
	}
}

@Composable
private fun QRInfoScreen(onBack: () -> Unit) {
	val context = LocalContext.current
	val auth = FirebaseAuth.getInstance()
	val db = FirebaseFirestore.getInstance()
	val spacing = LocalSpacing.current

	var qrBitmap by remember { mutableStateOf<Bitmap?>(null) }
	var loading by remember { mutableStateOf(true) }
	var qrStatus by remember { mutableStateOf<String?>(null) }
	var downloadSuccess by remember { mutableStateOf(false) }

	LaunchedEffect(Unit) {
		val user = auth.currentUser
		if (user == null) {
			loading = false
			return@LaunchedEffect
		}
		try {
			val doc = db.collection("users").document(user.uid).get().await()
			val url = doc.getString("qrCodeUrl")
			if (!url.isNullOrEmpty()) {
				qrBitmap = withContext(Dispatchers.IO) {
					Glide.with(context).asBitmap().load(url).submit().get()
				}
				qrStatus = null
			} else {
				qrStatus = if (doc.exists()) "QR code not available" else "User account deleted"
			}
		} catch (e: Exception) {
			Toast.makeText(context, "Failed to load QR", Toast.LENGTH_SHORT).show()
			qrStatus = "QR code not available"
		} finally {
			loading = false
		}
	}

	fun saveToGallery(bitmap: Bitmap) {
		val filename = "Belora_QR_${System.currentTimeMillis()}.png"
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
			Toast.makeText(context, "QR code saved to gallery", Toast.LENGTH_SHORT).show()
			downloadSuccess = true
		}
	}

	BeloraBackground {
		Column(
			modifier = Modifier
				.fillMaxSize()
				.padding(horizontal = spacing.xl, vertical = spacing.section)
				.verticalScroll(rememberScrollState()),
			verticalArrangement = Arrangement.spacedBy(spacing.lg),
			horizontalAlignment = Alignment.CenterHorizontally
		) {
			BeloraPageHeader(
				title = "My QR",
				subtitle = "Download or share safely",
				onBack = onBack,
				trailing = {
					Icon(Icons.Filled.QrCode2, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
				}
			)

			AnimatedVisibility(
				visible = downloadSuccess,
				enter = fadeIn() + scaleIn(),
				exit = fadeOut() + scaleOut()
			) {
				BeloraFeedback(message = "QR saved to your device", type = FeedbackType.Success)
			}

			when {
				loading -> {
					BeloraCard(modifier = Modifier.fillMaxWidth()) {
						Column(verticalArrangement = Arrangement.spacedBy(spacing.md), horizontalAlignment = Alignment.CenterHorizontally) {
							BeloraSkeleton(height = 220.dp, cornerRadius = 24.dp)
							Text("Loading your QR...", style = MaterialTheme.typography.bodyMedium)
						}
					}
				}
				qrBitmap == null -> {
					BeloraCard(modifier = Modifier.fillMaxWidth()) {
						Text(qrStatus ?: "QR code not available", style = MaterialTheme.typography.titleMedium)
						Text(
							"If this persists, contact support.",
							style = MaterialTheme.typography.bodyMedium,
							color = MaterialTheme.colorScheme.onSurfaceVariant
						)
					}
				}
				else -> {
					BeloraCard(modifier = Modifier.fillMaxWidth()) {
						Box(
							modifier = Modifier
								.fillMaxWidth()
								.background(
									Brush.radialGradient(
										colors = listOf(
											MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
											Color.Transparent
										),
										radius = 420f
									)
								),
							contentAlignment = Alignment.Center
						) {
							AndroidView(
								modifier = Modifier
									.fillMaxWidth()
									.height(260.dp),
								factory = { ctx -> android.widget.ImageView(ctx).apply { scaleType = android.widget.ImageView.ScaleType.FIT_CENTER } },
								update = { view -> view.setImageBitmap(qrBitmap) }
							)
						}
						BeloraPrimaryButton(
							label = "Download QR",
							leadingIcon = { Icon(Icons.Filled.Download, contentDescription = null, tint = Color.White) },
							onClick = { qrBitmap?.let { saveToGallery(it) } },
							modifier = Modifier.fillMaxWidth()
						)
					}
				}
			}

			BeloraCard(modifier = Modifier.fillMaxWidth(), elevated = false) {
				Text(
					text = "Why this QR matters",
					style = MaterialTheme.typography.titleMedium
				)
				Text(
					text = "Sharing this code lets someone reach you securely without exposing personal details.",
					style = MaterialTheme.typography.bodyMedium,
					color = MaterialTheme.colorScheme.onSurfaceVariant
				)
			}
		}
	}
}
