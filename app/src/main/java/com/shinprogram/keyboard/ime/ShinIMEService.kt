package com.shinprogram.keyboard.ime

import android.content.ClipDescription
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.inputmethodservice.InputMethodService
import android.net.Uri
import android.os.Build
import android.text.InputType
import android.view.LayoutInflater
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputContentInfo
import android.widget.FrameLayout
import androidx.core.content.FileProvider
import com.shinprogram.keyboard.R
import com.shinprogram.keyboard.clipboard.ClipboardPanel
import com.shinprogram.keyboard.data.AppPreferences
import com.shinprogram.keyboard.data.ClipboardRepository
import com.shinprogram.keyboard.emoji.EmojiPanel
import com.shinprogram.keyboard.engine.InputMode
import com.shinprogram.keyboard.engine.VietnameseEngine
import com.shinprogram.keyboard.sticker.StickerPanel
import java.io.File

/**
 * Top-level IME entry point.
 *
 * The service builds a single root [FrameLayout] that swaps between four
 * panels (keyboard, emoji, sticker, clipboard). The currently active panel
 * is tracked in [activePanel].
 *
 * Vietnamese composing:
 *  - We track the user's literal keystrokes for the current word in [rawWord].
 *  - On each printable key, we re-run the engine to produce the rendered word
 *    and commit it as composing text via [InputConnection.setComposingText].
 *  - On a word terminator (space, enter, punctuation), we finalize the
 *    composing text and reset the buffer.
 */
class ShinIMEService : InputMethodService(), KeyboardView.Listener {

    private lateinit var root: FrameLayout
    private lateinit var keyboardView: KeyboardView
    private lateinit var emojiPanel: EmojiPanel
    private lateinit var stickerPanel: StickerPanel
    private lateinit var clipboardPanel: ClipboardPanel

    private var activePanel: PanelType = PanelType.KEYBOARD
    private var shifted: Boolean = false
    private var capsLock: Boolean = false
    private var symbolsActive: Boolean = false

    /** Literal keystrokes for the current word. */
    private val rawWord: StringBuilder = StringBuilder()

    /** Cached current input mode -- read once per input session. */
    private var inputMode: InputMode = InputMode.TELEX

    /** When true the IME is in a numeric/email/url field: skip Vietnamese transforms. */
    private var passThrough: Boolean = false

    override fun onCreate() {
        super.onCreate()
        AppPreferences.init(applicationContext)
    }

    override fun onCreateInputView(): View {
        val inflater = LayoutInflater.from(this)
        root = inflater.inflate(R.layout.ime_root, null) as FrameLayout
        keyboardView = root.findViewById(R.id.keyboard_view)
        emojiPanel = root.findViewById(R.id.emoji_panel)
        stickerPanel = root.findViewById(R.id.sticker_panel)
        clipboardPanel = root.findViewById(R.id.clipboard_panel)

        keyboardView.listener = this
        keyboardView.layout = KeyboardLayouts.LETTER_LOWER

        emojiPanel.onEmojiSelected = { commitText(it) }
        emojiPanel.onClose = { setActivePanel(PanelType.KEYBOARD) }

        stickerPanel.onStickerSelected = { file -> sendSticker(file) }
        stickerPanel.onClose = { setActivePanel(PanelType.KEYBOARD) }

        clipboardPanel.onItemSelected = { commitText(it) }
        clipboardPanel.onClose = { setActivePanel(PanelType.KEYBOARD) }

        applyHeight()
        setActivePanel(PanelType.KEYBOARD)
        return root
    }

    override fun onStartInputView(info: EditorInfo, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        inputMode = AppPreferences.inputMode
        passThrough = isPassThroughField(info)
        shifted = false
        capsLock = false
        symbolsActive = false
        rawWord.clear()
        keyboardView.shifted = false
        keyboardView.layout = KeyboardLayouts.LETTER_LOWER
        applyHeight()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        finalizeComposing()
    }

    private fun applyHeight() {
        val h = (AppPreferences.keyboardHeightDp * resources.displayMetrics.density).toInt()
        root.layoutParams = root.layoutParams?.apply { height = h }
            ?: FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, h)
    }

    private fun setActivePanel(panel: PanelType) {
        activePanel = panel
        keyboardView.visibility = if (panel == PanelType.KEYBOARD) View.VISIBLE else View.GONE
        emojiPanel.visibility = if (panel == PanelType.EMOJI) View.VISIBLE else View.GONE
        stickerPanel.visibility = if (panel == PanelType.STICKER) View.VISIBLE else View.GONE
        clipboardPanel.visibility = if (panel == PanelType.CLIPBOARD) View.VISIBLE else View.GONE
        when (panel) {
            PanelType.STICKER -> stickerPanel.refresh()
            PanelType.CLIPBOARD -> clipboardPanel.refresh()
            else -> {}
        }
    }

    // -------- KeyboardView.Listener --------

    override fun onKey(code: Int, label: String) {
        when (code) {
            Keys.SHIFT -> handleShift()
            Keys.DELETE -> handleDelete()
            Keys.ENTER -> handleEnter()
            Keys.SPACE -> handleSpace()
            Keys.MODE_NUM -> { symbolsActive = true; keyboardView.layout = KeyboardLayouts.SYMBOLS }
            Keys.MODE_LETTER -> { symbolsActive = false; keyboardView.layout = activeLetterLayout() }
            Keys.EMOJI_PANEL -> setActivePanel(PanelType.EMOJI)
            Keys.STICKER_PANEL -> setActivePanel(PanelType.STICKER)
            Keys.CLIPBOARD_PANEL -> setActivePanel(PanelType.CLIPBOARD)
            Keys.LANG_TOGGLE -> toggleLanguage()
            else -> handleCharKey(code)
        }
        // Auto-release shift after one char (unless caps lock).
        if (shifted && !capsLock && code !in setOf(Keys.SHIFT, Keys.DELETE)) {
            shifted = false
            keyboardView.shifted = false
            keyboardView.layout = activeLetterLayout()
        }
    }

    override fun onLongPress(code: Int, longPressText: String) {
        // Long-press -> insert the first popup char directly. (Phase 2: show
        // a visual popup with all variants.)
        val c = longPressText.firstOrNull() ?: return
        finalizeComposing()
        commitText(c.toString())
    }

    private fun handleCharKey(code: Int) {
        val char = code.toChar()
        val toAppend = if (shifted) char.uppercaseChar() else char
        if (passThrough || inputMode == InputMode.OFF) {
            commitText(toAppend.toString())
            return
        }
        rawWord.append(toAppend)
        renderComposing()
    }

    private fun handleShift() {
        if (shifted && !capsLock) {
            // Second tap -> caps lock.
            capsLock = true
        } else if (capsLock) {
            // Third tap -> off.
            capsLock = false
            shifted = false
        } else {
            shifted = true
        }
        keyboardView.shifted = shifted || capsLock
        keyboardView.layout = activeLetterLayout()
    }

    private fun handleDelete() {
        if (rawWord.isNotEmpty()) {
            rawWord.setLength(rawWord.length - 1)
            renderComposing()
        } else {
            currentInputConnection?.deleteSurroundingText(1, 0)
        }
    }

    private fun handleEnter() {
        finalizeComposing()
        val ic = currentInputConnection ?: return
        val info = currentInputEditorInfo
        val action = info?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: 0
        if (info != null && action != 0 && action != EditorInfo.IME_ACTION_NONE
            && (info.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) == 0
        ) {
            ic.performEditorAction(action)
        } else {
            ic.commitText("\n", 1)
        }
    }

    private fun handleSpace() {
        finalizeComposing()
        commitText(" ")
    }

    private fun toggleLanguage() {
        inputMode = when (inputMode) {
            InputMode.TELEX -> InputMode.OFF
            InputMode.OFF -> InputMode.VNI
            InputMode.VNI -> InputMode.TELEX
        }
        AppPreferences.inputMode = inputMode
        finalizeComposing()
    }

    private fun renderComposing() {
        val rendered = VietnameseEngine.transform(rawWord.toString(), inputMode)
        currentInputConnection?.setComposingText(rendered, 1)
    }

    private fun finalizeComposing() {
        if (rawWord.isEmpty()) return
        val rendered = VietnameseEngine.transform(rawWord.toString(), inputMode)
        currentInputConnection?.commitText(rendered, 1)
        rawWord.clear()
    }

    private fun commitText(text: String) {
        currentInputConnection?.commitText(text, 1)
    }

    private fun activeLetterLayout(): KeyboardLayout {
        if (symbolsActive) return KeyboardLayouts.SYMBOLS
        return if (shifted || capsLock) KeyboardLayouts.LETTER_UPPER else KeyboardLayouts.LETTER_LOWER
    }

    private fun isPassThroughField(info: EditorInfo): Boolean {
        val cls = info.inputType and InputType.TYPE_MASK_CLASS
        if (cls == InputType.TYPE_CLASS_NUMBER || cls == InputType.TYPE_CLASS_PHONE
            || cls == InputType.TYPE_CLASS_DATETIME) return true
        val variation = info.inputType and InputType.TYPE_MASK_VARIATION
        if (variation == InputType.TYPE_TEXT_VARIATION_PASSWORD
            || variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
            || variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
            || variation == InputType.TYPE_TEXT_VARIATION_URI
            || variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS) return true
        return false
    }

    // -------- Sticker --------

    private fun sendSticker(file: File) {
        val ic = currentInputConnection ?: return shareStickerFallback(file)
        val info = currentInputEditorInfo ?: return shareStickerFallback(file)
        val mimeType = "image/png"
        val supported = info.contentMimeTypes?.any {
            it == mimeType || ClipDescription.compareMimeTypes(it, mimeType)
        } ?: false
        if (!supported) {
            shareStickerFallback(file)
            return
        }
        val uri = FileProvider.getUriForFile(
            applicationContext,
            "$packageName.fileprovider",
            file
        )
        val description = ClipDescription("sticker", arrayOf(mimeType))
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
            InputConnection.INPUT_CONTENT_GRANT_READ_URI_PERMISSION
        } else {
            0
        }
        try {
            grantUriPermission(info.packageName, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: Throwable) { /* best-effort */ }
        val content = InputContentInfo(uri, description, null)
        val sent = ic.commitContent(content, flags, null)
        if (!sent) shareStickerFallback(file)
    }

    private fun shareStickerFallback(file: File) {
        try {
            val uri: Uri = FileProvider.getUriForFile(
                applicationContext,
                "$packageName.fileprovider",
                file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(intent, "Send sticker").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(chooser)
        } catch (_: Throwable) { /* swallow; sticker simply did not send */ }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        keyboardView.invalidate()
    }

    /** Public hook so the autosaved clipboard watcher can push items in. */
    fun pushClipboardItem(text: String) {
        ClipboardRepository.add(applicationContext, text)
    }

    @Suppress("unused")
    private fun ctx(): Context = applicationContext
}
