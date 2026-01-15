package com.example.scantimer.webview

import android.util.Log
import android.webkit.JavascriptInterface

/**
 * JavaScript interface for passing scan data to WebView
 */
class ScanJavaScriptInterface(
    private val onScanReceived: (String, Long) -> Unit
) {
    
    companion object {
        private const val TAG = "ScanJSInterface"
    }
    
    /**
     * Called from JavaScript when scan data is received and displayed
     * @param data The scanned barcode value
     * @param timestamp When JavaScript received the data (from JS Date.now())
     */
    @JavascriptInterface
    fun onScanDisplayed(data: String, timestamp: Long) {
        Log.d(TAG, "JavaScript confirmed scan displayed: $data at $timestamp")
        onScanReceived(data, timestamp)
    }
    
    /**
     * Logging from JavaScript
     */
    @JavascriptInterface
    fun log(message: String) {
        Log.d(TAG, "JS: $message")
    }
}
