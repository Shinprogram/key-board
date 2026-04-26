package com.shinprogram.keyboard.emoji

import android.content.Context
import android.graphics.Color
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.shinprogram.keyboard.R

/**
 * Emoji panel with tabs (Smileys / Objects / Symbols) above a grid.
 */
class EmojiPanel @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : LinearLayout(context, attrs) {

    var onEmojiSelected: ((String) -> Unit)? = null
    var onClose: (() -> Unit)? = null

    private val grid: RecyclerView
    private val tabRow: LinearLayout
    private val adapter: EmojiAdapter
    private var selectedTab = 0

    init {
        orientation = VERTICAL
        LayoutInflater.from(context).inflate(R.layout.panel_emoji, this, true)
        grid = findViewById(R.id.emoji_grid)
        tabRow = findViewById(R.id.emoji_tabs)
        adapter = EmojiAdapter { onEmojiSelected?.invoke(it) }
        grid.layoutManager = GridLayoutManager(context, 8)
        grid.adapter = adapter
        adapter.submit(Emojis.CATEGORIES[0].second)
        buildTabs()
        findViewById<View>(R.id.emoji_close)?.setOnClickListener { onClose?.invoke() }
    }

    private fun buildTabs() {
        tabRow.removeAllViews()
        Emojis.CATEGORIES.forEachIndexed { i, (name, _) ->
            val tv = TextView(context).apply {
                text = name
                textSize = 14f
                setPadding(24, 12, 24, 12)
                setOnClickListener { selectTab(i) }
                setTextColor(if (i == selectedTab) Color.WHITE else 0x99FFFFFF.toInt())
            }
            tabRow.addView(tv)
        }
    }

    private fun selectTab(i: Int) {
        if (i == selectedTab) return
        selectedTab = i
        adapter.submit(Emojis.CATEGORIES[i].second)
        buildTabs()
    }

    private class EmojiAdapter(
        val onClick: (String) -> Unit
    ) : RecyclerView.Adapter<EmojiAdapter.VH>() {
        private val items = mutableListOf<String>()

        fun submit(list: List<String>) {
            items.clear()
            items.addAll(list)
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val tv = TextView(parent.context).apply {
                textSize = 22f
                setPadding(8, 16, 8, 16)
                gravity = android.view.Gravity.CENTER
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                )
            }
            return VH(tv)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            holder.tv.text = items[position]
            holder.tv.setOnClickListener { onClick(items[position]) }
        }

        override fun getItemCount(): Int = items.size

        class VH(val tv: TextView) : RecyclerView.ViewHolder(tv)
    }
}
