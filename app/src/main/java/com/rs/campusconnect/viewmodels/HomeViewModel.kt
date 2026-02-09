package com.rs.campusconnect.viewmodels

import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

/**
 * Home ViewModel - Manages home screen data and interactions
 * 
 * Responsibilities:
 * - Load items from Firestore
 * - Filter by Lost/Found status
 * - Pull-to-refresh
 * - Real-time updates
 */
class HomeViewModel : ViewModel() {
    private val auth = FirebaseAuth.getInstance()
    private val db = FirebaseFirestore.getInstance()
    
    fun loadItems(onItemsLoaded: (List<HomeItemData>) -> Unit) {
        db.collection("posts")
            .whereEqualTo("resolved", false)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    // Handle error
                    return@addSnapshotListener
                }
                
                val items = snapshot?.documents?.mapNotNull { doc ->
                    val type = doc.getString("type") ?: "lost"
                    HomeItemData(
                        id = doc.id,
                        title = doc.getString("title") ?: "",
                        category = if (type == "found") "Found" else "Lost",
                        location = doc.getString("location") ?: "",
                        isLost = type != "found",
                        imageUrl = doc.getString("imageUrl") ?: "",
                        postedBy = doc.getString("username") ?: "",
                        createdAt = doc.getTimestamp("timestamp")?.toDate()?.time ?: 0L
                    )
                } ?: emptyList()
                
                onItemsLoaded(items)
            }
    }
}

data class HomeItemData(
    val id: String,
    val title: String,
    val category: String,
    val location: String,
    val isLost: Boolean,
    val imageUrl: String,
    val postedBy: String,
    val createdAt: Long
)
