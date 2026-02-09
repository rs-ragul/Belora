package com.rs.campusconnect

import android.content.Intent
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.*

class PostAdapter : RecyclerView.Adapter<PostAdapter.PostViewHolder>() {

    private val posts = mutableListOf<Post>()

    inner class PostViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val titleText: TextView = itemView.findViewById(R.id.titleText)
        val locationText: TextView = itemView.findViewById(R.id.locationText)
        val userText: TextView = itemView.findViewById(R.id.userText)
        val dateText: TextView = itemView.findViewById(R.id.dateText)
        val typeText: TextView = itemView.findViewById(R.id.typeText)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PostViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.post_item, parent, false)
        return PostViewHolder(view)
    }

    override fun onBindViewHolder(holder: PostViewHolder, position: Int) {
        val post = posts[position]

        holder.titleText.text = post.title
        holder.locationText.text = post.location
        holder.userText.text = "@${post.username}"

        if (post.type == "lost") {
            holder.typeText.text = "LOST"
            holder.typeText.setTextColor(Color.parseColor("#E53935"))
        } else {
            holder.typeText.text = "FOUND"
            holder.typeText.setTextColor(Color.parseColor("#43A047"))
        }

        post.timestamp?.let {
            val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
            holder.dateText.text = sdf.format(it.toDate())
        }

        holder.itemView.setOnClickListener {
            val intent = Intent(it.context, PostDetailsActivity::class.java)
            intent.putExtra("postId", post.id)
            it.context.startActivity(intent)
        }

        holder.userText.setOnClickListener {
            val intent = Intent(it.context, UserProfileActivity::class.java)
            intent.putExtra("userId", post.userId)
            it.context.startActivity(intent)
        }
    }

    override fun getItemCount(): Int = posts.size

    fun updateList(newList: List<Post>) {
        posts.clear()
        posts.addAll(newList)
        notifyDataSetChanged()
    }
}
