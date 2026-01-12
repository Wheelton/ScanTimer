package com.example.scantimer.scanner

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.util.Log

/**
 * Manages barcode scanner integration for Zebra and Honeywell devices
 * Supports both DataWedge (Zebra) and keyboard wedge modes
 */
class ScannerManager(
    private val context: Context,
    private val onScanStarted: () -> Unit,
    private val onScanCompleted: (String) -> Unit
) {
    
    private var dataWedgeReceiver: BroadcastReceiver? = null
    private var isRegistered = false
    
    companion object {
        private const val TAG = "ScannerManager"
        
        // Zebra DataWedge actions
        private const val ZEBRA_DATAWEDGE_ACTION = "com.symbol.datawedge.api.ACTION"
        private const val ZEBRA_DATAWEDGE_RESULT_ACTION = "com.symbol.datawedge.api.RESULT_ACTION"
        
        // Alternative Zebra actions
        private const val ZEBRA_ALT_ACTION = "com.zebra.datawedge.api.ACTION"
        private const val ZEBRA_ALT_RESULT_ACTION = "com.zebra.datawedge.api.RESULT_ACTION"
        
        // Honeywell scanner actions (multiple variants for different models/firmware)
        private const val HONEYWELL_SCAN_ACTION = "com.honeywell.decode.intent.action.SCAN"
        private const val HONEYWELL_AIDC_ACTION = "com.honeywell.aidc.action.ACTION_BARCODE_DATA"
        private const val HONEYWELL_DATA_INTENT = "com.honeywell.sample.action.BARCODE_COMPLETE"
        private const val HONEYWELL_DECODE_DATA = "com.honeywell.decode.data"
        
        // Data keys
        private const val DATA_STRING_KEY = "com.symbol.datawedge.data_string"
        private const val DATA_STRING_KEY_ALT = "com.zebra.datawedge.data_string"
    }
    
    /**
     * Register broadcast receiver to listen for scanner events
     */
    fun registerReceiver() {
        if (isRegistered) {
            Log.w(TAG, "Receiver already registered")
            return
        }
        
        Log.d(TAG, "Registering scanner receiver... Android API: ${Build.VERSION.SDK_INT}")
        
        dataWedgeReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                Log.d(TAG, "=== BROADCAST RECEIVED ===")
                Log.d(TAG, "Action: ${intent?.action}")
                
                // Log all extras for debugging
                intent?.extras?.let { bundle ->
                    Log.d(TAG, "Intent extras:")
                    for (key in bundle.keySet()) {
                        Log.d(TAG, "  $key: ${bundle.get(key)}")
                    }
                }
                
                // Notify that scan has started (trigger detected)
                onScanStarted()
                
                val scannedData = when (intent?.action) {
                    ZEBRA_DATAWEDGE_ACTION, ZEBRA_DATAWEDGE_RESULT_ACTION -> {
                        intent.getStringExtra(DATA_STRING_KEY)
                    }
                    ZEBRA_ALT_ACTION, ZEBRA_ALT_RESULT_ACTION -> {
                        intent.getStringExtra(DATA_STRING_KEY_ALT) 
                            ?: intent.getStringExtra(DATA_STRING_KEY)
                    }
                    HONEYWELL_SCAN_ACTION, HONEYWELL_AIDC_ACTION, HONEYWELL_DATA_INTENT -> {
                        intent.getStringExtra(HONEYWELL_DECODE_DATA)
                            ?: intent.getStringExtra("data")
                            ?: intent.getStringExtra("barcode")
                    }
                    else -> {
                        // Try all possible data keys as fallback
                        intent?.getStringExtra(DATA_STRING_KEY)
                            ?: intent?.getStringExtra(DATA_STRING_KEY_ALT)
                            ?: intent?.getStringExtra(HONEYWELL_DECODE_DATA)
                            ?: intent?.getStringExtra("data")
                            ?: intent?.getStringExtra("barcode")
                            ?: intent?.getStringExtra("SCAN_BARCODE1")
                            ?: intent?.getStringExtra("Scan_data")
                    }
                }
                
                scannedData?.let { data ->
                    Log.d(TAG, "✓ Scanned data received: $data")
                    // Notify that scan has completed with data
                    onScanCompleted(data)
                } ?: Log.w(TAG, "✗ No scanned data found in intent")
            }
        }
        
        val filter = IntentFilter().apply {
            // Zebra DataWedge actions
            addAction(ZEBRA_DATAWEDGE_ACTION)
            addAction(ZEBRA_DATAWEDGE_RESULT_ACTION)
            addAction(ZEBRA_ALT_ACTION)
            addAction(ZEBRA_ALT_RESULT_ACTION)
            
            // Honeywell actions (multiple variants)
            addAction(HONEYWELL_SCAN_ACTION)
            addAction(HONEYWELL_AIDC_ACTION)
            addAction(HONEYWELL_DATA_INTENT)
            
            // Set priority to ensure we receive broadcasts
            priority = IntentFilter.SYSTEM_HIGH_PRIORITY
        }
        
        Log.d(TAG, "Registered actions:")
        Log.d(TAG, "  - $ZEBRA_DATAWEDGE_ACTION")
        Log.d(TAG, "  - $ZEBRA_DATAWEDGE_RESULT_ACTION")
        Log.d(TAG, "  - $ZEBRA_ALT_ACTION")
        Log.d(TAG, "  - $ZEBRA_ALT_RESULT_ACTION")
        Log.d(TAG, "  - $HONEYWELL_SCAN_ACTION")
        Log.d(TAG, "  - $HONEYWELL_AIDC_ACTION")
        Log.d(TAG, "  - $HONEYWELL_DATA_INTENT")
        
        try {
            // Handle API level differences for receiver registration
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(dataWedgeReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                @Suppress("UnspecifiedRegisterReceiverFlag")
                context.registerReceiver(dataWedgeReceiver, filter)
            }
            isRegistered = true
            Log.d(TAG, "✓ Scanner receiver registered successfully")
        } catch (e: Exception) {
            Log.e(TAG, "✗ Failed to register scanner receiver", e)
        }
    }
    
    /**
     * Unregister broadcast receiver
     */
    fun unregisterReceiver() {
        if (!isRegistered) {
            return
        }
        
        dataWedgeReceiver?.let {
            try {
                context.unregisterReceiver(it)
                isRegistered = false
                Log.d(TAG, "Scanner receiver unregistered")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to unregister scanner receiver", e)
            }
        }
        dataWedgeReceiver = null
    }
    
    /**
     * Check if the receiver is currently registered
     */
    fun isReceiverRegistered(): Boolean = isRegistered
}

