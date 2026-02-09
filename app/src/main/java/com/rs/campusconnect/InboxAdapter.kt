package com.rs.campusconnect

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class InboxAdapter : RecyclerView.Adapter<InboxAdapter.InboxViewHolder>() {

    private val chats = mutableListOf<InboxChatItem>()

    inner class InboxViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val usernameText: TextView = itemView.findViewById(R.id.usernameText)
        val lastMessageText: TextView = itemView.findViewById(R.id.lastMessageText)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): InboxViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_inbox_chat, parent, false)
        return InboxViewHolder(view)
    }

    override fun onBindViewHolder(holder: InboxViewHolder, position: Int) {
        val chat = chats[position]
        holder.usernameText.text = "@${chat.otherUsername}"
        holder.lastMessageText.text = chat.lastMessage

        holder.itemView.setOnClickListener {
            val intent = Intent(holder.itemView.context, ChatActivity::class.java).apply {
                putExtra("chatId", chat.chatId)
                putExtra("otherUserId", chat.otherUserId)
                putExtra("otherUsername", chat.otherUsername)
            }
            holder.itemView.context.startActivity(intent)
        }
    }

    override fun getItemCount(): Int = chats.size

    fun updateList(newList: List<InboxChatItem>) {
        chats.clear()
        chats.addAll(newList)
        notifyDataSetChanged()
    }
}
