package com.vasthread.webviewtv.widget

import android.content.Context
import android.graphics.Point
import android.os.SystemClock
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.LayoutInflater
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import com.vasthread.webviewtv.R
import com.vasthread.webviewtv.misc.getTrafficBytes
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.system.measureTimeMillis

@Suppress("PrivatePropertyName", "LocalVariableName")
class ChannelSettingsView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    companion object {
        private const val UPDATE_PERIOD = 1000L

        /** Formats bytes/duration into a concise KB/s or MB/s string; returns null if duration is non-positive. */
        internal fun formatNetworkSpeed(bytesDelta: Long, durationMs: Long): String? {
            if (durationMs <= 0L) return null
            val durationSec = durationMs / 1000f
            var speedKb = (bytesDelta / durationSec / 1024f).coerceAtLeast(0f)
            return if (speedKb >= 1000f) {
                speedKb /= 1024f
                var speedString = String.format(Locale.US, "%.1f", speedKb)
                if (speedString.endsWith(".0")) {
                    speedString = speedString.substring(0, speedString.length - 2)
                }
                "$speedString MB/s"
            } else {
                String.format(Locale.US, "%d KB/s", speedKb.toInt())
            }
        }
    }

    private val tvSource: TextView
    private val llSource: LinearLayout
    private val sourceButtons = mutableListOf<Button>()
    private val rbAspectRatio_16_9: Button
    private val rbAspectRatio_4_3: Button
    private val tvVideoSize: TextView
    private val tvCurrentTime: TextView
    private val tvCurrentNetworkSpeed: TextView

    var onChannelSourceSelected: ((Int) -> Unit)? = null
    var onAspectRatioSelected: ((Boolean) -> Unit)? = null
    var onGetVideoSize: (() -> Point)? = null

    private val sdf = SimpleDateFormat("HH:mm:ss", Locale.CHINA)
    private var lastTrafficBytes = 0L
    private var lastTrafficBytesUpdateTime = 0L
    private lateinit var updateAction: Runnable

    init {
        isClickable = true
        isFocusable = false
        LayoutInflater.from(context).inflate(R.layout.widget_channel_settings, this)

        tvSource = findViewById(R.id.tvSource)
        llSource = findViewById(R.id.llSource)
        rbAspectRatio_16_9 = findViewById(R.id.rbAspectRatio_16_9)
        rbAspectRatio_4_3 = findViewById(R.id.rbAspectRatio_4_3)
        tvVideoSize = findViewById(R.id.tvVideoSize)
        tvCurrentTime = findViewById(R.id.tvCurrentTime)
        tvCurrentNetworkSpeed = findViewById(R.id.tvCurrentNetworkSpeed)

        rbAspectRatio_16_9.setOnClickListener { onAspectRatioSelected?.invoke(true) }
        rbAspectRatio_4_3.setOnClickListener { onAspectRatioSelected?.invoke(false) }

        updateAction = Runnable {
            val time = measureTimeMillis {
                updateNetworkSpeed()
                tvCurrentTime.text = sdf.format(System.currentTimeMillis())
                onGetVideoSize?.invoke()?.let {
                    tvVideoSize.text =
                        if (it.x == 0 || it.y == 0) context.getString(R.string.unknown)
                        else context.getString(R.string.video_size_format, it.x, it.y)
                }
            }
            postDelayed(updateAction, (UPDATE_PERIOD - time).coerceAtLeast(0L))
        }
        setSelectedAspectRatio(true)
    }

    private fun updateNetworkSpeed() {
        val now = SystemClock.uptimeMillis()
        val trafficBytes = getTrafficBytes()
        if (lastTrafficBytes != 0L) {
            formatNetworkSpeed(trafficBytes - lastTrafficBytes, now - lastTrafficBytesUpdateTime)?.let {
                tvCurrentNetworkSpeed.text = it
            }
        }
        lastTrafficBytes = trafficBytes
        lastTrafficBytesUpdateTime = now
    }

    fun setSelectedAspectRatio(is_16_9: Boolean) {
        rbAspectRatio_16_9.isSelected = is_16_9
        rbAspectRatio_4_3.isSelected = !is_16_9
    }

    fun setSelectedChannelSource(sourceIndex: Int, sourceSize: Int) {
        val hasMultipleSources = sourceSize >= 2
        tvSource.isVisible = hasMultipleSources
        llSource.isVisible = hasMultipleSources
        if (!hasMultipleSources) return

        ensureSourceButtons(sourceSize)
        for (i in sourceButtons.indices) {
            val btn = sourceButtons[i]
            btn.isVisible = i < sourceSize
            btn.isSelected = i == sourceIndex
        }
    }

    private fun ensureSourceButtons(count: Int) {
        if (sourceButtons.size >= count) return
        val buttonSizePx = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, 50f, resources.displayMetrics
        ).toInt()
        val textColor = ContextCompat.getColorStateList(context, R.color.color_text)
        for (index in sourceButtons.size until count) {
            val button = Button(context, null, 0, android.R.attr.buttonBarButtonStyle).apply {
                layoutParams = LinearLayout.LayoutParams(buttonSizePx, buttonSizePx).apply {
                    gravity = Gravity.CENTER
                }
                setBackgroundResource(R.drawable.bg_item)
                gravity = Gravity.CENTER
                text = (index + 1).toString()
                setTextColor(textColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 18f)
                setOnClickListener { onChannelSourceSelected?.invoke(index) }
            }
            sourceButtons.add(button)
            llSource.addView(button)
        }
    }

    override fun setVisibility(visibility: Int) {
        super.setVisibility(visibility)
        if (visibility == VISIBLE) {
            post(updateAction)
            post { (if (rbAspectRatio_16_9.isSelected) rbAspectRatio_16_9 else rbAspectRatio_4_3).requestFocus() }
        } else {
            removeCallbacks(updateAction)
        }
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(updateAction)
        super.onDetachedFromWindow()
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_MENU && event.action == KeyEvent.ACTION_UP) {
            onAspectRatioSelected?.invoke(rbAspectRatio_16_9.isSelected)
        }
        return super.dispatchKeyEvent(event)
    }

}