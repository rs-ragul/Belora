package com.rs.campusconnect

import android.app.AlertDialog
import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

class MyPostAdapter() : RecyclerView.Adapter<MyPostAdapter.MyPostViewHolder>() {

    private val posts = mutableListOf<Post>()

    inner class MyPostViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val titleText: TextView = itemView.findViewById(R.id.titleText)
        val locationText: TextView = itemView.findViewById(R.id.locationText)
        val resolveBtn: Button = itemView.findViewById(R.id.resolveBtn)
        val deleteBtn: Button = itemView.findViewById(R.id.deleteBtn)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MyPostViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.my_post_item, parent, false)
        return MyPostViewHolder(view)
    }

    override fun onBindViewHolder(holder: MyPostViewHolder, position: Int) {
        val post = posts[position]

        holder.titleText.text = post.title
        holder.locationText.text = post.location

        holder.resolveBtn.setOnClickListener {
            val intent = Intent(holder.itemView.context, ResolveAndRateActivity::class.java)
            intent.putExtra("postId", post.id)
            holder.itemView.context.startActivity(intent)
        }

        holder.deleteBtn.setOnClickListener {
            AlertDialog.Builder(holder.itemView.context)
                .setTitle("Delete Post")
                .setMessage("Are you sure you want to permanently delete this post?")
                .setPositiveButton("Delete") { _, _ ->
                    deleteMistakenPost(post, position, holder)
                }
                .setNegativeButton("Cancel", null)
                .show()
        }
    }

    private fun deleteMistakenPost(post: Post, position: Int, holder: MyPostViewHolder) {
        val db = FirebaseFirestore.getInstance()
        val postRef = db.collection("posts").document(post.id)
        val userRef = db.collection("users").document(post.userId)

        db.runBatch { batch ->
            batch.delete(postRef)
            batch.update(userRef, "postsCreated", FieldValue.increment(-1))
        }.addOnSuccessListener {
            posts.removeAt(position)
            notifyItemRemoved(position)
            notifyItemRangeChanged(position, posts.size)
            Toast.makeText(holder.itemView.context, "Post deleted", Toast.LENGTH_SHORT).show()
        }.addOnFailureListener { e ->
            Toast.makeText(holder.itemView.context, "Failed to delete post: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    override fun getItemCount(): Int = posts.size

    fun updateList(newList: List<Post>) {
        posts.clear()
        posts.addAll(newList)
        notifyDataSetChanged()
    }
}
