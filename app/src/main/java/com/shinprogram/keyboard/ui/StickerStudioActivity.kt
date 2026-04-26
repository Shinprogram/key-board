package com.shinprogram.keyboard.ui

import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.shinprogram.keyboard.R
import com.shinprogram.keyboard.data.StickerRepository
import com.shinprogram.keyboard.sticker.StickerCreator
import kotlinx.coroutines.launch

/**
 * UI for picking a photo, running selfie segmentation locally, previewing the
 * result, and saving the sticker into the user's library.
 */
class StickerStudioActivity : AppCompatActivity() {

    private lateinit var preview: ImageView
    private lateinit var status: TextView
    private var lastBitmap: android.graphics.Bitmap? = null

    private val pickImage = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? -> uri?.let { processImage(it) } }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_sticker_studio)
        preview = findViewById(R.id.studio_preview)
        status = findViewById(R.id.studio_status)
        findViewById<View>(R.id.studio_pick).setOnClickListener {
            pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
        findViewById<View>(R.id.studio_save).setOnClickListener {
            val bmp = lastBitmap ?: return@setOnClickListener
            val out = StickerRepository.saveSticker(this, bmp)
            Toast.makeText(this, getString(R.string.sticker_saved, out.name), Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    private fun processImage(uri: Uri) {
        status.text = getString(R.string.processing_image)
        lifecycleScope.launch {
            try {
                val out = StickerCreator.createSticker(this@StickerStudioActivity, uri)
                lastBitmap = out
                preview.setImageBitmap(out)
                status.text = getString(R.string.preview_ready)
                findViewById<View>(R.id.studio_save).isEnabled = true
            } catch (t: Throwable) {
                status.text = getString(R.string.processing_failed, t.message ?: "")
            }
        }
    }
}
