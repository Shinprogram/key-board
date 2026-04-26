package com.shinprogram.keyboard.clipboard

import android.content.ClipboardManager
import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.shinprogram.keyboard.R
import com.shinprogram.keyboard.data.ClipboardRepository

/**
 * Clipboard manager panel: shows the last 20 copied items. Tap to paste.
 *
 * The panel pulls fresh data from [ClipboardRepository] on every refresh
 * (called when the user navigates into the panel), and also captures the
 * system clipboard's current primary item if it's text and not already
 * in the history.
 */
class ClipboardPanel @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : LinearLayout(context, attrs) {

    var onItemSelected: ((String) -> Unit)? = null
    var onClose: (() -> Unit)? = null

    private val adapter = ClipAdapter(
        onClick = { onItemSelected?.invoke(it) },
        onDelete = { item ->
            ClipboardRepository.remove(context, item)
            refresh()
        }
    )

    init {
        orientation = VERTICAL
        LayoutInflater.from(context).inflate(R.layout.panel_clipboard, this, true)
        val rv = findViewById<RecyclerView>(R.id.clipboard_list)
        rv.layoutManager = LinearLayoutManager(context)
        rv.adapter = adapter
        findViewById<View>(R.id.clipboard_clear).setOnClickListener {
            ClipboardRepository.clear(context)
            refresh()
        }
        findViewById<View>(R.id.clipboard_close)?.setOnClickListener { onClose?.invoke() }
    }

    fun refresh() {
        // Capture the current system clipboard's text into our local store so
        // it shows up in the panel; this keeps everything fully local.
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        val primary = cm?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
        if (!primary.isNullOrBlank()) ClipboardRepository.add(context, primary)
        adapter.submit(ClipboardRepository.getAll(context))
    }

    private class ClipAdapter(
        val onClick: (String) -> Unit,
        val onDelete: (String) -> Unit,
    ) : RecyclerView.Adapter<ClipAdapter.VH>() {

        private val items = mutableListOf<String>()

        fun submit(list: List<String>) {
            items.clear()
            items.addAll(list)
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_clipboard, parent, false)
            return VH(v)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val text = items[position]
            holder.label.text = text
            holder.itemView.setOnClickListener { onClick(text) }
            holder.delete.setOnClickListener { onDelete(text) }
        }

        override fun getItemCount(): Int = items.size

        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val label: TextView = v.findViewById(R.id.clip_text)
            val delete: View = v.findViewById(R.id.clip_delete)
        }
    }
}
