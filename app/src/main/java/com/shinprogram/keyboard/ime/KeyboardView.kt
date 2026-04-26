package com.shinprogram.keyboard.ime

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.AttributeSet
import android.util.TypedValue
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import com.shinprogram.keyboard.data.AppPreferences
import kotlin.math.max
import kotlin.math.min

/**
 * Hand-rolled keyboard renderer.
 *
 * Drawing is direct-onto-canvas (no per-key sub-views) for low latency. We
 * keep frame work proportional to the number of keys (~30) which is trivial
 * even on entry-level Android.
 */
class KeyboardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    /** Listener implemented by [ShinIMEService]. */
    interface Listener {
        fun onKey(code: Int, label: String)
        fun onLongPress(code: Int, longPressText: String)
    }

    var listener: Listener? = null
    var layout: KeyboardLayout = KeyboardLayouts.LETTER_LOWER
        set(value) {
            field = value
            recalcKeyRects()
            invalidate()
        }

    var shifted: Boolean = false
        set(value) {
            field = value
            invalidate()
        }

    private val keyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
    }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dpToPx(1f)
    }

    private data class RenderedKey(val def: KeyDef, val rect: RectF)
    private val rendered: MutableList<RenderedKey> = mutableListOf()

    private val keyHorizontalGapPx = dpToPx(3f)
    private val keyVerticalGapPx = dpToPx(6f)

    private var pressedKey: RenderedKey? = null
    private var pressDownTime = 0L
    private var animScale = 1f
    private val handler = Handler(Looper.getMainLooper())

    private val longPressRunnable = Runnable {
        val k = pressedKey ?: return@Runnable
        val longPress = k.def.longPress ?: return@Runnable
        listener?.onLongPress(k.def.code, longPress)
    }

    init {
        isClickable = true
        isFocusable = true
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        recalcKeyRects()
    }

    private fun recalcKeyRects() {
        rendered.clear()
        val rows = layout.rows
        if (rows.isEmpty() || width == 0 || height == 0) return
        val rowHeight = (height - keyVerticalGapPx * (rows.size + 1)) / rows.size
        val totalWidth = width.toFloat() - paddingLeft - paddingRight
        var y = paddingTop + keyVerticalGapPx
        for (row in rows) {
            val totalWeight = row.keys.sumOf { it.weight.toDouble() }.toFloat()
            val totalGap = keyHorizontalGapPx * (row.keys.size + 1)
            val avail = totalWidth - totalGap
            var x = paddingLeft + keyHorizontalGapPx
            for (key in row.keys) {
                val w = avail * key.weight / totalWeight
                rendered += RenderedKey(key, RectF(x, y, x + w, y + rowHeight))
                x += w + keyHorizontalGapPx
            }
            y += rowHeight + keyVerticalGapPx
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val keyRadius = dpToPx(AppPreferences.keyRadiusDp.toFloat())
        val drawBorder = AppPreferences.keyBorder
        val keyBg = effectiveKeyBgColor()
        val textColor = effectiveTextColor()
        labelPaint.color = textColor
        borderPaint.color = (textColor and 0x00FFFFFF) or 0x33000000

        for (rk in rendered) {
            val isPressed = (rk == pressedKey)
            keyPaint.color = if (isPressed) blend(keyBg, textColor, 0.18f) else keyBg

            // Pressed scale
            if (isPressed && animScale < 1f) {
                val cx = rk.rect.centerX()
                val cy = rk.rect.centerY()
                val sw = rk.rect.width() * animScale
                val sh = rk.rect.height() * animScale
                val r = RectF(cx - sw / 2, cy - sh / 2, cx + sw / 2, cy + sh / 2)
                canvas.drawRoundRect(r, keyRadius, keyRadius, keyPaint)
                if (drawBorder) canvas.drawRoundRect(r, keyRadius, keyRadius, borderPaint)
                drawLabel(canvas, rk, r)
            } else {
                canvas.drawRoundRect(rk.rect, keyRadius, keyRadius, keyPaint)
                if (drawBorder) canvas.drawRoundRect(rk.rect, keyRadius, keyRadius, borderPaint)
                drawLabel(canvas, rk, rk.rect)
            }
        }
    }

    private fun drawLabel(canvas: Canvas, rk: RenderedKey, r: RectF) {
        val label = displayLabelFor(rk.def)
        val textSize = if (label.length > 2) dpToPx(14f) else dpToPx(20f)
        labelPaint.textSize = textSize
        val cx = r.centerX()
        val cy = r.centerY() - (labelPaint.descent() + labelPaint.ascent()) / 2
        canvas.drawText(label, cx, cy, labelPaint)
    }

    private fun displayLabelFor(def: KeyDef): String {
        if (shifted && def.code in 'a'.code..'z'.code) return def.label.uppercase()
        return def.label
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val k = hitKey(event.x, event.y) ?: return false
                pressedKey = k
                pressDownTime = SystemClock.uptimeMillis()
                animateScale(0.95f)
                if (AppPreferences.hapticFeedback) {
                    performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                }
                if (k.def.longPress != null) {
                    handler.postDelayed(longPressRunnable, 350)
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                handler.removeCallbacks(longPressRunnable)
                val k = pressedKey
                pressedKey = null
                animateScale(1f)
                if (k != null) {
                    val held = SystemClock.uptimeMillis() - pressDownTime
                    if (held < 350) {
                        listener?.onKey(k.def.code, displayLabelFor(k.def))
                    }
                }
                return true
            }
            MotionEvent.ACTION_CANCEL -> {
                handler.removeCallbacks(longPressRunnable)
                pressedKey = null
                animateScale(1f)
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun hitKey(x: Float, y: Float): RenderedKey? {
        for (rk in rendered) if (rk.rect.contains(x, y)) return rk
        return null
    }

    private fun animateScale(target: Float) {
        ValueAnimator.ofFloat(animScale, target).apply {
            duration = 80
            addUpdateListener {
                animScale = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    private fun effectiveKeyBgColor(): Int {
        val custom = AppPreferences.keyBgColor
        if (custom != 0) return custom
        return if (isDark()) Color.parseColor("#33FFFFFF") else Color.parseColor("#FFFFFFFF")
    }

    private fun effectiveTextColor(): Int {
        val custom = AppPreferences.keyTextColor
        if (custom != 0) return custom
        return if (isDark()) Color.WHITE else Color.parseColor("#222222")
    }

    private fun isDark(): Boolean {
        val theme = AppPreferences.theme
        if (theme == "dark") return true
        if (theme == "light") return false
        val mode = resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK
        return mode == android.content.res.Configuration.UI_MODE_NIGHT_YES
    }

    private fun blend(a: Int, b: Int, t: Float): Int {
        val r = (Color.red(a) * (1 - t) + Color.red(b) * t).toInt()
        val g = (Color.green(a) * (1 - t) + Color.green(b) * t).toInt()
        val bl = (Color.blue(a) * (1 - t) + Color.blue(b) * t).toInt()
        val al = max(Color.alpha(a), Color.alpha(b))
        return Color.argb(al, min(r, 255), min(g, 255), min(bl, 255))
    }

    private fun dpToPx(dp: Float): Float = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP, dp, resources.displayMetrics
    )
}
