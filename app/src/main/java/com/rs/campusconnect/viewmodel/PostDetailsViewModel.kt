package com.rs.campusconnect.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestore
import com.rs.campusconnect.Post
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class PostDetailsViewModel : ViewModel() {

    private val db = FirebaseFirestore.getInstance()

    private val _post = MutableStateFlow<Post?>(null)
    val post = _post.asStateFlow()

    fun fetchPost(postId: String) {
        viewModelScope.launch {
            db.collection("posts").document(postId).get()
                .addOnSuccessListener { document ->
                    val postData = document.toObject(Post::class.java)?.copy(id = document.id)
                    _post.value = postData
                }
                .addOnFailureListener {
                    // Handle error
                }
        }
    }
}
