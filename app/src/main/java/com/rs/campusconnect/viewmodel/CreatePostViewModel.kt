package com.rs.campusconnect.viewmodel

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException

class CreatePostViewModel : ViewModel() {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private val _postState = MutableStateFlow<PostCreationState>(PostCreationState.Idle)
    val postState = _postState.asStateFlow()

    sealed class PostCreationState {
        object Idle : PostCreationState()
        object Loading : PostCreationState()
        object Success : PostCreationState()
        data class Error(val message: String) : PostCreationState()
    }

    fun createPost(
        title: String,
        description: String,
        location: String,
        type: String,
        bitmap: Bitmap?
    ) {
        viewModelScope.launch {
            _postState.value = PostCreationState.Loading
            val userId = auth.currentUser?.uid ?: return@launch

            try {
                val imageUrl = if (bitmap != null) {
                    uploadImageToCloudinary(bitmap)
                } else {
                    ""
                }
                savePost(userId, type, title, description, location, imageUrl)
                _postState.value = PostCreationState.Success
            } catch (e: Exception) {
                _postState.value = PostCreationState.Error(e.message ?: "An unknown error occurred")
            }
        }
    }

    private suspend fun uploadImageToCloudinary(bitmap: Bitmap): String {
        val stream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        val byteArray = stream.toByteArray()

        val cloudName = "dmnvh66uo"
        val uploadPreset = "belora_unsigned"

        val requestBody = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", "post_image.png", byteArray.toRequestBody("image/png".toMediaTypeOrNull()))
            .addFormDataPart("upload_preset", uploadPreset)
            .build()

        val request = Request.Builder()
            .url("https://api.cloudinary.com/v1_1/$cloudName/image/upload")
            .post(requestBody)
            .build()

        val response = OkHttpClient().newCall(request).execute()
        if (!response.isSuccessful) throw IOException("Unexpected code $response")

        val json = JSONObject(response.body!!.string())
        return json.getString("secure_url")
    }

    private suspend fun savePost(
        userId: String,
        type: String,
        title: String,
        desc: String,
        location: String,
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
            "imageUrl" to imageUrl,
            "userId" to userId,
            "username" to username,
            "timestamp" to FieldValue.serverTimestamp(),
            "resolved" to false
        )

        db.runBatch { batch ->
            batch.set(newPostRef, post)
            batch.update(userRef, "postsCreated", FieldValue.increment(1))
        }.await()
    }
}
