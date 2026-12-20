package com.example.warootscheduler

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ScheduledAdapter(
    private var items: List<ScheduledMessage>,
    private val onDelete: (ScheduledMessage) -> Unit
) : RecyclerView.Adapter<ScheduledAdapter.VH>() {

    private val fmt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())

    class VH(view: View) : RecyclerView.ViewHolder(view) {
        val tvTarget: TextView = view.findViewById(R.id.tvItemTarget)
        val tvMessage: TextView = view.findViewById(R.id.tvItemMessage)
        val tvTime: TextView = view.findViewById(R.id.tvItemTime)
        val tvStatus: TextView = view.findViewById(R.id.tvItemStatus)
        val btnDelete: Button = view.findViewById(R.id.btnDeleteItem)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
        val v = LayoutInflater.from(parent.context).inflate(R.layout.item_scheduled, parent, false)
        return VH(v)
    }

    override fun onBindViewHolder(holder: VH, position: Int) {
        val item = items[position]
        val typeLabel = if (item.isGroup) "[গ্রুপ]" else "[নম্বর]"
        val imgLabel = if (!item.imageUri.isNullOrBlank()) " + ছবি" else ""
        holder.tvTarget.text = "$typeLabel ${item.target}$imgLabel"
        holder.tvMessage.text = if (item.message.isBlank()) "(শুধু ছবি)" else item.message
        holder.tvTime.text = "সময়: ${fmt.format(Date(item.triggerAtMillis))}"
        holder.tvStatus.text = "স্ট্যাটাস: ${item.status}"
        holder.btnDelete.setOnClickListener { onDelete(item) }
    }

    override fun getItemCount(): Int = items.size

    fun update(newItems: List<ScheduledMessage>) {
        items = newItems
        notifyDataSetChanged()
    }
}
