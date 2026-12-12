package com.vasthread.webviewtv.widget

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.FrameLayout
import com.vasthread.webviewtv.R
import com.vasthread.webviewtv.settings.SettingsManager

class WaitingView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    var onTimeout: (() -> Unit)? = null

    private val timeoutAction = Runnable {
        onTimeout?.invoke()
    }

    init {
        isClickable = true
        isFocusable = false
        setBackgroundResource(R.drawable.bg)
        LayoutInflater.from(context).inflate(R.layout.widget_waiting, this)
    }

    override fun setVisibility(visibility: Int) {
        super.setVisibility(visibility)
        removeCallbacks(timeoutAction)
        if (visibility == VISIBLE) {
            postDelayed(timeoutAction, SettingsManager.getMaxLoadingTime() * 1000L)
        }
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(timeoutAction)
        super.onDetachedFromWindow()
    }

}