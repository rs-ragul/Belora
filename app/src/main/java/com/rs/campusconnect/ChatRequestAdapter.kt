package com.rs.campusconnect

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class ChatRequestAdapter(
    private val listener: ChatRequestListener
) : RecyclerView.Adapter<ChatRequestAdapter.ChatRequestViewHolder>() {

    private val requests = mutableListOf<ChatRequest>()

    interface ChatRequestListener {
        fun onAccept(request: ChatRequest)
        fun onReject(request: ChatRequest)
    }

    inner class ChatRequestViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        val usernameText: TextView = itemView.findViewById(R.id.requesterUsernameText)
        val messageText: TextView = itemView.findViewById(R.id.messagePreviewText)
        val acceptBtn: Button = itemView.findViewById(R.id.acceptBtn)
        val rejectBtn: Button = itemView.findViewById(R.id.rejectBtn)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChatRequestViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.chat_request_item, parent, false)
        return ChatRequestViewHolder(view)
    }

    override fun onBindViewHolder(holder: ChatRequestViewHolder, position: Int) {
        val request = requests[position]

        holder.usernameText.text = "@${request.requesterUsername}"
        holder.messageText.text = request.messagePreview

        holder.acceptBtn.setOnClickListener {
            listener.onAccept(request)
        }

        holder.rejectBtn.setOnClickListener {
            listener.onReject(request)
        }
    }

    override fun getItemCount(): Int = requests.size

    fun updateList(newList: List<ChatRequest>) {
        requests.clear()
        requests.addAll(newList)
        notifyDataSetChanged()
    }
}
