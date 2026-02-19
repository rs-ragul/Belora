package com.rs.campusconnect

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.rs.campusconnect.ui.animations.shake
import com.rs.campusconnect.ui.components.BeloraBackground
import com.rs.campusconnect.ui.components.BeloraCard
import com.rs.campusconnect.ui.components.BeloraFeedback
import com.rs.campusconnect.ui.components.BeloraPageHeader
import com.rs.campusconnect.ui.components.BeloraPrimaryButton
import com.rs.campusconnect.ui.components.BeloraSecondaryButton
import com.rs.campusconnect.ui.components.BeloraTextField
import com.rs.campusconnect.ui.components.FeedbackType
import com.rs.campusconnect.ui.theme.BeloraTheme
import com.rs.campusconnect.ui.theme.LocalSpacing
import com.rs.campusconnect.ui.theme.PrimaryGradient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.net.UnknownHostException
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException

class CreatePostActivity : ComponentActivity() {

	override fun onCreate(savedInstanceState: Bundle?) {
		super.onCreate(savedInstanceState)
		val postId = intent.getStringExtra("postId")
		val initialTitle = intent.getStringExtra("title") ?: ""
		val initialDescription = intent.getStringExtra("description") ?: ""
		val initialLocation = intent.getStringExtra("location") ?: ""
		val initialType = intent.getStringExtra("type") ?: "lost"
		val initialImageUrl = intent.getStringExtra("imageUrl")
		val initialCategory = intent.getStringExtra("category") ?: ""
		setContent {
			BeloraTheme {
				CreatePostScreen(
					postId = postId,
					initialTitle = initialTitle,
					initialDescription = initialDescription,
					initialLocation = initialLocation,
					initialType = initialType,
					initialImageUrl = initialImageUrl,
					initialCategory = initialCategory,
					onPostCreated = { finish() },
					onBack = { finish() }
				)
			}
		}
	}
}

private enum class SubmitState { Idle, Loading, Success }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CreatePostScreen(
	postId: String?,
	initialTitle: String,
	initialDescription: String,
	initialLocation: String,
	initialType: String,
	initialImageUrl: String?,
	initialCategory: String,
	onPostCreated: () -> Unit,
	onBack: () -> Unit
) {
	val context = LocalContext.current
	val spacing = LocalSpacing.current
	val scope = rememberCoroutineScope()
	val isEditing = postId != null

	var title by remember { mutableStateOf(initialTitle) }
	var category by remember { mutableStateOf(initialCategory) }
	var description by remember { mutableStateOf(initialDescription) }
	var location by remember { mutableStateOf(initialLocation) }
	var isLost by remember { mutableStateOf(initialType != "found") }
	var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
	var previewBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
	var existingImageUrl by remember { mutableStateOf(initialImageUrl) }
	var message by remember { mutableStateOf<String?>(null) }
	var showErrors by remember { mutableStateOf(false) }
	var submitState by remember { mutableStateOf(SubmitState.Idle) }

	val shakeOffset = remember { Animatable(0f) }
	val offsetX by animateFloatAsState(targetValue = shakeOffset.value, label = "create-post-offset")

	val titleInteraction = remember { MutableInteractionSource() }
	val categoryInteraction = remember { MutableInteractionSource() }
	val descriptionInteraction = remember { MutableInteractionSource() }
	val locationInteraction = remember { MutableInteractionSource() }

	val categories = listOf("Electronics", "Accessories", "Clothing", "Books", "ID / Wallet", "Keys", "Other")

	val step = when {
		title.isBlank() || category.isBlank() || description.isBlank() -> 1
		location.isBlank() -> 2
		else -> 3
	}
	val progress by animateFloatAsState(targetValue = step / 3f, animationSpec = tween(300), label = "progress")

	val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
		if (uri != null) {
			selectedImageUri = uri
			existingImageUrl = null
			try {
				val bitmap = decodeBitmapFromUri(context, uri)
				if (bitmap != null) previewBitmap = bitmap
			} catch (e: Exception) {
				Log.e("CreatePost", "Preview decode failed", e)
			}
		}
	}
	val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
		if (bitmap != null) {
			previewBitmap = bitmap
			selectedImageUri = null
			existingImageUrl = null
		}
	}

	fun submit() {
		val auth = FirebaseAuth.getInstance()
		val db = FirebaseFirestore.getInstance()
		val user = auth.currentUser
		if (user == null) {
			message = "Please sign in first."
			return
		}
		val hasError = title.isBlank() || category.isBlank() || description.isBlank() || location.isBlank()
		if (hasError) {
			showErrors = true
			scope.launch { shakeOffset.shake() }
			return
		}

		scope.launch {
			submitState = SubmitState.Loading
			message = null
			try {
				val newImageUrl = when {
					selectedImageUri != null -> uploadImageToCloudinary(context, selectedImageUri!!)
					previewBitmap != null -> uploadBitmapToCloudinary(context, previewBitmap!!)
					else -> null
				}
				val finalImageUrl = newImageUrl ?: existingImageUrl.orEmpty()
				if (isEditing && postId != null) {
					updatePost(
						db = db,
						postId = postId,
						title = title,
						desc = description,
						location = location,
						category = category,
						type = if (isLost) "lost" else "found",
						imageUrl = finalImageUrl
					)
				} else {
					savePost(db, user.uid, if (isLost) "lost" else "found", title, description, location, category, finalImageUrl)
				}
				submitState = SubmitState.Success
				delay(420)
				Toast.makeText(
					context,
					if (isEditing) "Post updated successfully!" else "Post created successfully!",
					Toast.LENGTH_SHORT
				).show()
				onPostCreated()
			} catch (e: Exception) {
				Log.e("CreatePost", "Failed to create post", e)
				message = when (e) {
					is UnknownHostException -> "No internet connection. Please check your network and try again."
					else -> e.message ?: "Failed to create post"
				}
				submitState = SubmitState.Idle
			}
		}
	}

	BeloraBackground {
		Column(
			modifier = Modifier
				.fillMaxSize()
				.verticalScroll(rememberScrollState())
				.padding(horizontal = spacing.xl, vertical = spacing.section)
				.imePadding()
				.offset(x = offsetX.dp),
			verticalArrangement = Arrangement.spacedBy(spacing.lg)
		) {
			BeloraPageHeader(
				title = if (isEditing) "Edit post" else "Create post",
				subtitle = "Share clear details to get help faster.",
				onBack = onBack
			)

			StepIndicator(step = step, progress = progress)

			LostFoundSegmented(
				isLost = isLost,
				onLostSelected = { isLost = true },
				onFoundSelected = { isLost = false }
			)

			AnimatedVisibility(visible = message != null, enter = fadeIn(), exit = fadeOut()) {
				message?.let {
					BeloraFeedback(message = it, type = FeedbackType.Error)
				}
			}

			BeloraCard(modifier = Modifier.fillMaxWidth()) {
				Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
					FocusScaleField(interactionSource = titleInteraction) {
						BeloraTextField(
							value = title,
							onValueChange = { title = it },
							label = "Item title",
							placeholder = "Black wallet, silver zip",
							isError = showErrors && title.isBlank(),
							errorMessage = if (showErrors && title.isBlank()) "Title is required" else null,
							interactionSource = titleInteraction
						)
					}

					CategoryDropdown(
						value = category,
						options = categories,
						onSelect = { category = it },
						isError = showErrors && category.isBlank(),
						errorText = if (showErrors && category.isBlank()) "Choose a category" else null,
						interactionSource = categoryInteraction
					)

					FocusScaleField(interactionSource = descriptionInteraction) {
						BeloraTextField(
							value = description,
							onValueChange = { description = it },
							label = "Description",
							placeholder = "Color, brand, distinguishing marks",
							isError = showErrors && description.isBlank(),
							errorMessage = if (showErrors && description.isBlank()) "Add a short description" else null,
							singleLine = false,
							interactionSource = descriptionInteraction
						)
					}
				}
			}

			BeloraCard(modifier = Modifier.fillMaxWidth()) {
				Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
					Text(
						text = "Location",
						style = MaterialTheme.typography.titleMedium
					)
					FocusScaleField(interactionSource = locationInteraction) {
						BeloraTextField(
							value = location,
							onValueChange = { location = it },
							label = "Where was it last seen?",
							placeholder = "Library, 2nd floor",
							isError = showErrors && location.isBlank(),
							errorMessage = if (showErrors && location.isBlank()) "Location helps match faster" else null,
							trailingIcon = { Icon(Icons.Filled.Place, contentDescription = null) },
							interactionSource = locationInteraction
						)
					}
				}
			}

			PhotoPickerCard(
				previewBitmap = previewBitmap,
				imageUrl = if (previewBitmap == null) existingImageUrl else null,
				onPick = { picker.launch("image/*") },
				onCapture = if (!isLost) {
					{ cameraLauncher.launch(null) }
				} else {
					null
				},
				isLost = isLost
			)

			BeloraPrimaryButton(
				label = when (submitState) {
					SubmitState.Loading -> "Posting..."
					SubmitState.Success -> if (isEditing) "Updated" else "Posted"
					SubmitState.Idle -> if (isEditing) "Update Post" else "Post Item"
				},
				isLoading = submitState == SubmitState.Loading,
				leadingIcon = if (submitState == SubmitState.Success) {
					{ Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Color.White) }
				} else null,
				onClick = { submit() }
			)
		}
	}
}

@Composable
private fun StepIndicator(step: Int, progress: Float) {
	val spacing = LocalSpacing.current
	Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
		Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
			Text(
				text = "Step $step of 3",
				style = MaterialTheme.typography.labelLarge,
				color = MaterialTheme.colorScheme.onSurface
			)
			Text(
				text = when (step) {
					1 -> "Details"
					2 -> "Location"
					else -> "Review"
				},
				style = MaterialTheme.typography.labelMedium,
				color = MaterialTheme.colorScheme.onSurfaceVariant
			)
		}
		LinearProgressIndicator(
			progress = { progress },
			modifier = Modifier
				.fillMaxWidth()
				.height(6.dp)
				.clip(RoundedCornerShape(12.dp)),
			color = MaterialTheme.colorScheme.primary,
			trackColor = MaterialTheme.colorScheme.surfaceVariant
		)
	}
}

@Composable
private fun LostFoundSegmented(
	isLost: Boolean,
	onLostSelected: () -> Unit,
	onFoundSelected: () -> Unit
) {
	val spacing = LocalSpacing.current
	Row(
		modifier = Modifier
			.fillMaxWidth()
			.background(MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(24.dp))
			.padding(4.dp),
		horizontalArrangement = Arrangement.spacedBy(spacing.sm)
	) {
		SegmentedOption(
			label = "Lost",
			selected = isLost,
			onClick = onLostSelected,
			modifier = Modifier.weight(1f)
		)
		SegmentedOption(
			label = "Found",
			selected = !isLost,
			onClick = onFoundSelected,
			modifier = Modifier.weight(1f)
		)
	}
}

@Composable
private fun SegmentedOption(
	label: String,
	selected: Boolean,
	onClick: () -> Unit,
	modifier: Modifier = Modifier
) {
	val background = if (selected) Brush.linearGradient(PrimaryGradient) else Brush.linearGradient(listOf(Color.Transparent, Color.Transparent))
	val textColor = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant

	Surface(
		modifier = modifier,
		onClick = onClick,
		shape = RoundedCornerShape(20.dp),
		color = Color.Transparent
	) {
		Box(
			modifier = Modifier
				.background(background, shape = RoundedCornerShape(20.dp))
				.padding(vertical = 10.dp),
			contentAlignment = Alignment.Center
		) {
			Text(text = label, style = MaterialTheme.typography.labelLarge, color = textColor)
		}
	}
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategoryDropdown(
	value: String,
	options: List<String>,
	onSelect: (String) -> Unit,
	isError: Boolean,
	errorText: String?,
	interactionSource: MutableInteractionSource
) {
	var expanded by remember { mutableStateOf(false) }
	val focused by interactionSource.collectIsFocusedAsState()
	val scale by animateFloatAsState(if (focused || expanded) 1.01f else 1f, tween(120), label = "category-scale")
	val spacing = LocalSpacing.current

	Column(modifier = Modifier.graphicsLayer(scaleX = scale, scaleY = scale)) {
		ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
			OutlinedTextField(
				value = value,
				onValueChange = {},
				readOnly = true,
				label = { Text("Category") },
				placeholder = { Text("Select a category") },
				leadingIcon = { Icon(Icons.Filled.Tag, contentDescription = null) },
				trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
				modifier = Modifier
					.fillMaxWidth()
					.menuAnchor(),
				shape = MaterialTheme.shapes.large,
				isError = isError,
				interactionSource = interactionSource,
				colors = OutlinedTextFieldDefaults.colors(
					focusedContainerColor = MaterialTheme.colorScheme.surface,
					unfocusedContainerColor = MaterialTheme.colorScheme.surface,
					focusedBorderColor = MaterialTheme.colorScheme.primary,
					unfocusedBorderColor = MaterialTheme.colorScheme.outline,
					errorBorderColor = MaterialTheme.colorScheme.error,
					focusedLabelColor = MaterialTheme.colorScheme.primary,
					unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
					cursorColor = MaterialTheme.colorScheme.primary
				)
			)
			DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
				options.forEach { option ->
					androidx.compose.material3.DropdownMenuItem(
						text = { Text(option) },
						onClick = {
							onSelect(option)
							expanded = false
						}
					)
				}
			}
		}
		if (isError && !errorText.isNullOrBlank()) {
			Text(
				text = errorText,
				style = MaterialTheme.typography.bodySmall,
				color = MaterialTheme.colorScheme.error,
				modifier = Modifier.padding(horizontal = spacing.xs)
			)
		}
	}
}

@Composable
private fun PhotoPickerCard(
	previewBitmap: android.graphics.Bitmap?,
	imageUrl: String?,
	onPick: () -> Unit,
	onCapture: (() -> Unit)?,
	isLost: Boolean
) {
	val spacing = LocalSpacing.current
	BeloraCard(modifier = Modifier.fillMaxWidth()) {
		Column(verticalArrangement = Arrangement.spacedBy(spacing.md)) {
			Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
				Icon(Icons.Filled.Image, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
				Column {
					Text(text = "Add a photo (optional)", style = MaterialTheme.typography.titleMedium)
					Text(
						text = if (isLost) "A clear photo helps others recognize it." else "Photos build trust for found items.",
						style = MaterialTheme.typography.bodySmall,
						color = MaterialTheme.colorScheme.onSurfaceVariant
					)
				}
			}

			if (previewBitmap != null) {
				Image(
					bitmap = previewBitmap.asImageBitmap(),
					contentDescription = "Preview",
					modifier = Modifier
						.fillMaxWidth()
						.height(180.dp)
						.clip(RoundedCornerShape(18.dp))
				)
			} else if (!imageUrl.isNullOrBlank()) {
				com.rs.campusconnect.ui.components.BeloraPostImage(
					imageUrl = imageUrl,
					height = 180.dp,
					cornerRadius = 18.dp
				)
			} else {
				Box(
					modifier = Modifier
						.fillMaxWidth()
						.height(160.dp)
						.clip(RoundedCornerShape(18.dp))
						.background(MaterialTheme.colorScheme.surfaceVariant),
					contentAlignment = Alignment.Center
				) {
					Icon(Icons.Filled.Image, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(40.dp))
				}
			}

			Row(horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
				BeloraSecondaryButton(
					label = "Choose Photo",
					onClick = onPick,
					modifier = Modifier.weight(1f)
				)
				if (onCapture != null) {
					BeloraSecondaryButton(
						label = "Capture Photo",
						leadingIcon = { Icon(Icons.Filled.PhotoCamera, contentDescription = null) },
						onClick = onCapture,
						modifier = Modifier.weight(1f)
					)
				}
			}
		}
	}
}

private suspend fun updatePost(
	db: FirebaseFirestore,
	postId: String,
	title: String,
	desc: String,
	location: String,
	category: String,
	type: String,
	imageUrl: String
) {
	db.collection("posts").document(postId)
		.update(
			mapOf(
				"title" to title,
				"description" to desc,
				"location" to location,
				"category" to category,
				"type" to type,
				"imageUrl" to imageUrl,
				"timestamp" to FieldValue.serverTimestamp()
			)
		)
		.await()
}

@Composable
private fun FocusScaleField(
	interactionSource: MutableInteractionSource,
	content: @Composable () -> Unit
) {
	val focused by interactionSource.collectIsFocusedAsState()
	val scale by animateFloatAsState(if (focused) 1.01f else 1f, tween(120), label = "field-scale")
	Box(modifier = Modifier.graphicsLayer(scaleX = scale, scaleY = scale)) {
		content()
	}
}

private suspend fun uploadImageToCloudinary(context: android.content.Context, uri: Uri): String {
	if (!hasNetworkConnection(context)) {
		throw IOException("No internet connection.")
	}
	val cloudName = "dmnvh66uo"
	val uploadPreset = "belora_unsigned"

	val (bytes, mediaType) = withContext(Dispatchers.IO) {
		val bitmap = decodeBitmapFromUri(context, uri)
			?: throw IOException("Unable to decode image.")
		val normalized = scaleBitmapIfNeeded(bitmap, 1600)
		val stream = ByteArrayOutputStream()
		normalized.compress(Bitmap.CompressFormat.JPEG, 92, stream)
		stream.toByteArray() to "image/jpeg"
	}

	return withContext(Dispatchers.IO) {
		val requestBody = MultipartBody.Builder()
			.setType(MultipartBody.FORM)
			.addFormDataPart("file", "image.jpg", bytes.toRequestBody(mediaType.toMediaTypeOrNull()))
			.addFormDataPart("upload_preset", uploadPreset)
			.build()

		val request = Request.Builder()
			.url("https://api.cloudinary.com/v1_1/$cloudName/image/upload")
			.post(requestBody)
			.build()

		OkHttpClient().newCall(request).execute().use { response ->
			val bodyString = response.body?.string().orEmpty()
			if (!response.isSuccessful) {
				val errorMessage = try {
					val errorJson = JSONObject(bodyString)
					errorJson.optJSONObject("error")?.optString("message")
				} catch (_: Exception) {
					null
				}
				throw IOException(errorMessage ?: "Unexpected code $response")
			}
			val json = JSONObject(bodyString)
			json.getString("secure_url")
		}
	}
}

private suspend fun uploadBitmapToCloudinary(context: android.content.Context, bitmap: Bitmap): String {
	if (!hasNetworkConnection(context)) {
		throw IOException("No internet connection.")
	}
	val cloudName = "dmnvh66uo"
	val uploadPreset = "belora_unsigned"
	val normalized = scaleBitmapIfNeeded(bitmap, 1600)
	val stream = ByteArrayOutputStream()
	normalized.compress(Bitmap.CompressFormat.JPEG, 92, stream)
	val bytes = stream.toByteArray()

	val requestBody = MultipartBody.Builder()
		.setType(MultipartBody.FORM)
		.addFormDataPart("file", "image.jpg", bytes.toRequestBody("image/jpeg".toMediaTypeOrNull()))
		.addFormDataPart("upload_preset", uploadPreset)
		.build()

	val request = Request.Builder()
		.url("https://api.cloudinary.com/v1_1/$cloudName/image/upload")
		.post(requestBody)
		.build()

	OkHttpClient().newCall(request).execute().use { response ->
		val bodyString = response.body?.string().orEmpty()
		if (!response.isSuccessful) {
			throw IOException("Upload failed: ${response.code}")
		}
		val json = JSONObject(bodyString)
		return json.getString("secure_url")
	}
}

private fun decodeBitmapFromUri(context: android.content.Context, uri: Uri): Bitmap? {
	return try {
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
			val source = ImageDecoder.createSource(context.contentResolver, uri)
			ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
				decoder.isMutableRequired = true
			}
		} else {
			context.contentResolver.openInputStream(uri)?.use { input ->
				BitmapFactory.decodeStream(input)
			}
		}
	} catch (_: Exception) {
		null
	}
}

private fun scaleBitmapIfNeeded(bitmap: Bitmap, maxSize: Int): Bitmap {
	val width = bitmap.width
	val height = bitmap.height
	if (width <= maxSize && height <= maxSize) return bitmap
	val scale = maxSize.toFloat() / maxOf(width, height).toFloat()
	val targetWidth = (width * scale).toInt().coerceAtLeast(1)
	val targetHeight = (height * scale).toInt().coerceAtLeast(1)
	return Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, true)
}

private fun hasNetworkConnection(context: android.content.Context): Boolean {
	val manager = context.getSystemService(android.content.Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
	val network = manager?.activeNetwork ?: return false
	val caps = manager.getNetworkCapabilities(network) ?: return false
	return caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
}

private suspend fun savePost(
	db: FirebaseFirestore,
	userId: String,
	type: String,
	title: String,
	desc: String,
	location: String,
	category: String,
	imageUrl: String
) {
	val userRef = db.collection("users").document(userId)
	val userDoc = userRef.get().await()
	val username = userDoc.getString("username") ?: "unknown"
	val newPostRef = db.collection("posts").document()

	val post = hashMapOf(
		"type" to type,
		"title" to title,
		"description" to desc,
		"location" to location,
		"category" to category,
		"imageUrl" to imageUrl,
		"userId" to userId,
		"username" to username,
		"reportCount" to 0,
		"timestamp" to FieldValue.serverTimestamp(),
		"resolved" to false
	)

	db.runBatch { batch ->
		batch.set(newPostRef, post)
		batch.update(userRef, "postsCreated", FieldValue.increment(1))
	}.await()
}
