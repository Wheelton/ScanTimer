package com.example.scantimer

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.scantimer.scanner.ScannerManager
import com.example.scantimer.ui.screen.MainScanScreen
import com.example.scantimer.ui.theme.ScanTimerTheme
import com.example.scantimer.viewmodel.ScanTimerViewModel
import com.example.scantimer.viewmodel.WebViewScanViewModel

/**
 * Main Activity for the Scan Timer app
 * Supports both Native Android and WebView+JavaScript scanning modes
 */
class MainActivity : ComponentActivity() {
    
    companion object {
        private const val TAG = "MainActivity"
    }
    
    private var scannerManager: ScannerManager? = null
    private var nativeViewModel: ScanTimerViewModel? = null
    private var webViewViewModel: WebViewScanViewModel? = null
    private var webViewRef: android.webkit.WebView? = null
    
    // Track current mode
    var currentMode by mutableStateOf(com.example.scantimer.ui.screen.ScanMode.NATIVE)
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        Log.d(TAG, "MainActivity onCreate")
        
        setContent {
            ScanTimerTheme {
                val nativeVm: ScanTimerViewModel = viewModel()
                val webViewVm: WebViewScanViewModel = viewModel()
                
                // Store ViewModel references and initialize scanner manager ONCE
                if (nativeViewModel == null) {
                    nativeViewModel = nativeVm
                    webViewViewModel = webViewVm
                    
                    Log.d(TAG, "Initializing ScannerManager")
                    scannerManager = ScannerManager(
                        context = this,
                        onScanStarted = { 
                            Log.d(TAG, "Scan started callback - Mode: $currentMode")
                            when (currentMode) {
                                com.example.scantimer.ui.screen.ScanMode.NATIVE -> nativeVm.onScanStarted()
                                com.example.scantimer.ui.screen.ScanMode.WEBVIEW -> { /* WebView handles differently */ }
                            }
                        },
                        onScanCompleted = { scannedValue -> 
                            Log.d(TAG, "Scan completed callback: $scannedValue - Mode: $currentMode")
                            when (currentMode) {
                                com.example.scantimer.ui.screen.ScanMode.NATIVE -> {
                                    nativeVm.onScanCompleted(scannedValue)
                                }
                                com.example.scantimer.ui.screen.ScanMode.WEBVIEW -> {
                                    // For WebView mode: record native detection time, then pass to WebView
                                    webViewVm.onNativeScanDetected(scannedValue)
                                    val startTime = System.currentTimeMillis()
                                    webViewRef?.post {
                                        webViewRef?.evaluateJavascript(
                                            "javascript:receiveScan('$scannedValue', $startTime)",
                                            null
                                        )
                                    }
                                }
                            }
                        }
                    )
                    // Register receiver immediately after initialization
                    Log.d(TAG, "Registering scanner receiver from onCreate")
                    scannerManager?.registerReceiver()
                }
                
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    MainScanScreen(
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
    
    fun setWebView(webView: android.webkit.WebView?) {
        webViewRef = webView
    }
    
    override fun onResume() {
        super.onResume()
        Log.d(TAG, "MainActivity onResume - scannerManager is ${if (scannerManager != null) "NOT NULL" else "NULL"}")
        // Register scanner receiver when activity is in foreground (if not already registered)
        scannerManager?.registerReceiver()
    }
    
    override fun onPause() {
        super.onPause()
        Log.d(TAG, "MainActivity onPause - unregistering scanner receiver")
        // Unregister scanner receiver when activity is not in foreground
        scannerManager?.unregisterReceiver()
    }
    
    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "MainActivity onDestroy")
        // Clean up scanner manager
        scannerManager?.unregisterReceiver()
        scannerManager = null
    }
}
