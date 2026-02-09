package com.rs.campusconnect

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import com.journeyapps.barcodescanner.BarcodeEncoder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException

class RegistrationManager(
	private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
	private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
	private val tag = "RegistrationManager"

	fun register(
		name: String,
		username: String,
		email: String,
		password: String,
		confirmPassword: String,
		onResult: (Boolean, String?) -> Unit
	) {
		val normalizedUsername = username.trim()
		if (name.isBlank() || username.isBlank() || email.isBlank() || password.isBlank() || confirmPassword.isBlank()) {
			onResult(false, "All fields are required")
			return
		}
		val usernameValidation = UsernamePolicy.validate(normalizedUsername)
		if (!usernameValidation.isValid) {
			onResult(false, usernameValidation.errorMessage ?: "Invalid username")
			return
		}
		if (password != confirmPassword) {
			onResult(false, "Passwords do not match")
			return
		}
		checkUsernameAndRegister(name, normalizedUsername, email, password, onResult)
	}

	private fun checkUsernameAndRegister(
		name: String,
		username: String,
		email: String,
		password: String,
		onResult: (Boolean, String?) -> Unit
	) {
		db.collection("users").whereEqualTo("username", username).get()
			.addOnSuccessListener { documents ->
				if (!documents.isEmpty) {
					onResult(false, "Username is already taken")
					return@addOnSuccessListener
				}
				createAuthUser(name, username, email, password, onResult)
			}
			.addOnFailureListener { e ->
				onResult(false, "Error checking username: ${e.message}")
			}
	}

	private fun createAuthUser(
		name: String,
		username: String,
		email: String,
		password: String,
		onResult: (Boolean, String?) -> Unit
	) {
		auth.createUserWithEmailAndPassword(email, password)
			.addOnSuccessListener { authResult ->
				val firebaseUser = authResult.user
				if (firebaseUser == null) {
					onResult(false, "Authentication failed")
					return@addOnSuccessListener
				}
				val user = User(id = firebaseUser.uid, name = name, username = username, email = email)
				createFirestoreUser(
					uid = firebaseUser.uid,
					user = user,
					sendVerificationOnSuccess = true,
					onResult = onResult
				)
			}
			.addOnFailureListener { e ->
				onResult(false, "Registration failed: ${e.message}")
			}
	}

	fun rebuildProfile(
		name: String,
		username: String,
		onResult: (Boolean, String?) -> Unit
	) {
		val normalizedUsername = username.trim()
		val currentUser = auth.currentUser
		if (currentUser == null) {
			onResult(false, "Please sign in again")
			return
		}
		if (name.isBlank() || username.isBlank()) {
			onResult(false, "Name and username are required")
			return
		}
		val usernameValidation = UsernamePolicy.validate(normalizedUsername)
		if (!usernameValidation.isValid) {
			onResult(false, usernameValidation.errorMessage ?: "Invalid username")
			return
		}

		db.collection("users").whereEqualTo("username", normalizedUsername).get()
			.addOnSuccessListener { documents ->
				val takenByAnother = documents.documents.any { it.id != currentUser.uid }
				if (takenByAnother) {
					onResult(false, "Username is already taken")
					return@addOnSuccessListener
				}

				val recovered = User(
					id = currentUser.uid,
					name = name.trim(),
					username = normalizedUsername,
					email = currentUser.email ?: ""
				)
				createFirestoreUser(
					uid = currentUser.uid,
					user = recovered,
					sendVerificationOnSuccess = false,
					onResult = onResult
				)
			}
			.addOnFailureListener { e ->
				onResult(false, "Error checking username: ${e.message}")
			}
	}

	private fun createFirestoreUser(
		uid: String,
		user: User,
		sendVerificationOnSuccess: Boolean,
		onResult: (Boolean, String?) -> Unit
	) {
		db.collection("users").document(uid).set(user)
			.addOnSuccessListener {
				generateAndUploadQrCode(uid, user.username, sendVerificationOnSuccess, onResult)
			}
			.addOnFailureListener { e ->
				onResult(false, "Failed to create user profile: ${e.message}")
			}
	}

	private fun generateAndUploadQrCode(
		uid: String,
		username: String,
		sendVerificationOnSuccess: Boolean,
		onResult: (Boolean, String?) -> Unit
	) {
		CoroutineScope(Dispatchers.IO).launch {
			try {
				val url = "https://rscreationstech.vercel.app/apps/belora-lost-and-found?user=$username"

				val multiFormatWriter = MultiFormatWriter()
				val bitMatrix = multiFormatWriter.encode(url, BarcodeFormat.QR_CODE, 512, 512)
				val barcodeEncoder = BarcodeEncoder()
				val bitmap = barcodeEncoder.createBitmap(bitMatrix)

				val stream = ByteArrayOutputStream()
				bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
				val byteArray = stream.toByteArray()

				val cloudName = "dmnvh66uo"
				val uploadPreset = "belora_unsigned"

				val requestBody = MultipartBody.Builder()
					.setType(MultipartBody.FORM)
					.addFormDataPart("file", "qr_code.png", byteArray.toRequestBody("image/png".toMediaTypeOrNull()))
					.addFormDataPart("upload_preset", uploadPreset)
					.build()

				val request = Request.Builder()
					.url("https://api.cloudinary.com/v1_1/$cloudName/image/upload")
					.post(requestBody)
					.build()

				OkHttpClient().newCall(request).execute().use { response ->
					if (!response.isSuccessful) throw IOException("Unexpected code $response")

					val json = JSONObject(response.body!!.string())
					val qrCodeUrl = json.getString("secure_url")

					db.collection("users").document(uid).update("qrCodeUrl", qrCodeUrl).await()
					withContext(Dispatchers.Main) {
						if (sendVerificationOnSuccess) {
							sendVerificationAndSignOut(onResult)
						} else {
							onResult(true, null)
						}
					}
				}
			} catch (e: Exception) {
				Log.e(tag, "QR Code generation or upload failed", e)
				withContext(Dispatchers.Main) { onResult(false, e.message ?: "QR upload failed") }
			}
		}
	}

	private fun sendVerificationAndSignOut(onResult: (Boolean, String?) -> Unit) {
		val firebaseUser = auth.currentUser
		if (firebaseUser == null) {
			onResult(true, "Account created. Please sign in and verify your email.")
			return
		}

		firebaseUser.sendEmailVerification()
			.addOnSuccessListener {
				auth.signOut()
				onResult(true, "Verification email sent. Please verify your email before login.")
			}
			.addOnFailureListener { e ->
				Log.e(tag, "Failed to send verification email", e)
				auth.signOut()
				onResult(true, "Account created. Could not send verification email. Use resend on login.")
			}
	}

}
