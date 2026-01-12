package com.example.scantimer.scanner

import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.KeyEvent
import android.view.View
import android.widget.EditText

/**
 * Handles keyboard wedge mode scanning
 * This is used when scanners operate as keyboard input devices
 */
class KeyboardWedgeHandler(
    private val onScanStarted: () -> Unit,
    private val onScanCompleted: (String) -> Unit
) {
    
    private var scanStartTime: Long = 0
    private val scanBuffer = StringBuilder()
    private var isScanning = false
    
    companion object {
        private const val TAG = "KeyboardWedgeHandler"
        private const val SCAN_TIMEOUT_MS = 500L // If no input for 500ms, consider scan complete
    }
    
    /**
     * Setup keyboard wedge listener on an EditText
     */
    fun setupEditText(editText: EditText) {
        Log.d(TAG, "Setting up keyboard wedge EditText")
        
        // Handle Enter key to process barcode
        editText.setOnKeyListener { _, keyCode, event ->
            Log.d(TAG, "Key event: action=${event.action}, keyCode=$keyCode")
            
            if (event.action == KeyEvent.ACTION_DOWN) {
                when (keyCode) {
                    KeyEvent.KEYCODE_ENTER -> {
                        val barcodeText = editText.text.toString().trim()
                        Log.d(TAG, "Enter key pressed, text: '$barcodeText'")
                        if (barcodeText.isNotEmpty()) {
                            // Scan completed
                            Log.d(TAG, "✓ Keyboard scan completed: $barcodeText")
                            onScanCompleted(barcodeText)
                            editText.text.clear()
                            isScanning = false
                        }
                        true // Consume the event
                    }
                    else -> {
                        // First character typed - scan started
                        if (editText.text.isEmpty()) {
                            Log.d(TAG, "Keyboard scan started")
                            onScanStarted()
                            isScanning = true
                        }
                        false
                    }
                }
            } else {
                false
            }
        }
        
        // Add text watcher for debugging
        editText.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                Log.d(TAG, "Text changed: '$s'")
            }
            override fun afterTextChanged(s: Editable?) {}
        })
        
        // Ensure the field is always ready to receive input
        editText.apply {
            // Don't use GONE - it prevents focus. Use INVISIBLE instead
            visibility = View.INVISIBLE
            isFocusable = true
            isFocusableInTouchMode = true
            isCursorVisible = false
            isClickable = false
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            setBackgroundColor(android.graphics.Color.TRANSPARENT)
            Log.d(TAG, "EditText configured: focusable=$isFocusable, focusableInTouchMode=$isFocusableInTouchMode")
        }
    }
    
    /**
     * Request focus on the edit text
     */
    fun requestFocus(editText: EditText) {
        val result = editText.requestFocus()
        Log.d(TAG, "Focus requested: result=$result, hasFocus=${editText.hasFocus()}")
    }
    
    /**
     * Check if currently scanning
     */
    fun isCurrentlyScanning(): Boolean = isScanning
}

