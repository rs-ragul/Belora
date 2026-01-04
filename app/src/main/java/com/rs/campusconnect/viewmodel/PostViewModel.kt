package com.rs.campusconnect.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.rs.campusconnect.Post
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class PostViewModel : ViewModel() {

    private val db = FirebaseFirestore.getInstance()
    private var allPosts = listOf<Post>()

    private val _filteredPosts = MutableStateFlow<List<Post>>(emptyList())
    val filteredPosts = _filteredPosts.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    fun fetchPosts(type: String) {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val snapshot = db.collection("posts")
                    .whereEqualTo("type", type)
                    .whereEqualTo("resolved", false)
                    .orderBy("timestamp", Query.Direction.DESCENDING)
                    .get()
                    .await()
                
                allPosts = snapshot.toObjects(Post::class.java).mapIndexed { index, post -> 
                    post.copy(id = snapshot.documents[index].id)
                }
                _filteredPosts.value = allPosts
            } catch (e: Exception) {
                // Handle error
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun filterPosts(query: String, location: String, sort: String) {
        var result = allPosts.filter {
            (query.isEmpty() || it.title.contains(query, ignoreCase = true) || it.description.contains(query, ignoreCase = true)) &&
            (location.isEmpty() || it.location.contains(location, ignoreCase = true))
        }

        result = if (sort == "Oldest First") {
            result.sortedBy { it.timestamp?.seconds ?: 0 }
        } else {
            result.sortedByDescending { it.timestamp?.seconds ?: 0 }
        }
        _filteredPosts.value = result
    }
}
