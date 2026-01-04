package com.rs.campusconnect.viewmodel

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.zxing.BarcodeFormat
import com.google.zxing.MultiFormatWriter
import com.journeyapps.barcodescanner.BarcodeEncoder
import com.rs.campusconnect.User
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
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

class ProfileViewModel : ViewModel() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private val _user = MutableStateFlow<User?>(null)
    val user = _user.asStateFlow()

    private val _qrGenerationState = MutableStateFlow<QRGenerationState>(QRGenerationState.Idle)
    val qrGenerationState = _qrGenerationState.asStateFlow()

    sealed class QRGenerationState {
        object Idle : QRGenerationState()
        object Loading : QRGenerationState()
        data class Error(val message: String) : QRGenerationState()
    }

    init {
        fetchUserProfile()
    }

    private fun fetchUserProfile() {
        auth.currentUser?.let { firebaseUser ->
            db.collection("users").document(firebaseUser.uid)
                .addSnapshotListener { snapshot, _ ->
                    _user.value = snapshot?.toObject(User::class.java)
                }
        }
    }

    fun generateAndUploadQrCode() {
        viewModelScope.launch {
            _qrGenerationState.value = QRGenerationState.Loading
            val currentUser = user.value ?: run {
                _qrGenerationState.value = QRGenerationState.Error("User not loaded")
                return@launch
            }

            try {
                val bitmap = withContext(Dispatchers.Default) {
                    val url = "https://rscreationstech.vercel.app/apps/belora-lost-and-found?user=${currentUser.username}"
                    val bitMatrix = MultiFormatWriter().encode(url, BarcodeFormat.QR_CODE, 512, 512)
                    BarcodeEncoder().createBitmap(bitMatrix)
                }
                
                val qrCodeUrl = uploadImageToCloudinary(bitmap)
                db.collection("users").document(currentUser.id).update("qrCodeUrl", qrCodeUrl).await()
                _qrGenerationState.value = QRGenerationState.Idle // Reset state on success

            } catch (e: Exception) {
                _qrGenerationState.value = QRGenerationState.Error(e.message ?: "Failed to generate QR code")
            }
        }
    }

    private suspend fun uploadImageToCloudinary(bitmap: Bitmap): String {
         return withContext(Dispatchers.IO) {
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

            val response = OkHttpClient().newCall(request).execute()
            if (!response.isSuccessful) throw IOException("Cloudinary upload failed: $response")

            val json = JSONObject(response.body!!.string())
            json.getString("secure_url")
        }
    }

    fun logout() {
        auth.signOut()
    }
}
