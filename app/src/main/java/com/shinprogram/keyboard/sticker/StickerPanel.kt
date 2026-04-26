package com.shinprogram.keyboard.sticker

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.shinprogram.keyboard.R
import com.shinprogram.keyboard.data.StickerRepository
import com.shinprogram.keyboard.ui.StickerStudioActivity
import java.io.File

/** Grid of locally-stored stickers. */
class StickerPanel @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : LinearLayout(context, attrs) {

    var onStickerSelected: ((File) -> Unit)? = null
    var onClose: (() -> Unit)? = null

    private val adapter = StickerAdapter(
        onClick = { onStickerSelected?.invoke(it) },
        onDelete = { f -> StickerRepository.delete(f); refresh() }
    )

    init {
        orientation = VERTICAL
        LayoutInflater.from(context).inflate(R.layout.panel_sticker, this, true)
        val rv = findViewById<RecyclerView>(R.id.sticker_grid)
        rv.layoutManager = GridLayoutManager(context, 4)
        rv.adapter = adapter
        findViewById<View>(R.id.sticker_create).setOnClickListener { openStickerStudio() }
        findViewById<View>(R.id.sticker_close)?.setOnClickListener { onClose?.invoke() }
    }

    fun refresh() {
        adapter.submit(StickerRepository.listStickers(context))
    }

    private fun openStickerStudio() {
        val intent = Intent(context, StickerStudioActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    private class StickerAdapter(
        val onClick: (File) -> Unit,
        val onDelete: (File) -> Unit,
    ) : RecyclerView.Adapter<StickerAdapter.VH>() {

        private val items = mutableListOf<File>()

        fun submit(list: List<File>) {
            items.clear()
            items.addAll(list)
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
            val v = LayoutInflater.from(parent.context).inflate(R.layout.item_sticker, parent, false)
            return VH(v)
        }

        override fun onBindViewHolder(holder: VH, position: Int) {
            val f = items[position]
            // Decode small to keep memory low.
            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
            val bmp = try { BitmapFactory.decodeFile(f.absolutePath, opts) } catch (_: Throwable) { null }
            holder.image.setImageBitmap(bmp)
            holder.itemView.setOnClickListener { onClick(f) }
            holder.itemView.setOnLongClickListener { onDelete(f); true }
        }

        override fun getItemCount(): Int = items.size

        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val image: ImageView = v.findViewById(R.id.sticker_image)
        }
    }
}
