package com.vasthread.webviewtv.activity

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import com.vasthread.webviewtv.R
import com.vasthread.webviewtv.widget.WebpageAdapterWebView

class TbsDebugActivity : AppCompatActivity() {

    companion object {
        private const val DEBUG_URL = "https://debugtbs.qq.com"
    }

    private lateinit var webView: WebpageAdapterWebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tbs_debug)
        webView = findViewById(R.id.webView)
        webView.loadUrl(DEBUG_URL)
    }

    override fun onDestroy() {
        webView.stopLoading()
        webView.destroy()
        super.onDestroy()
    }
}