package com.example.scantimer

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.scantimer.scanner.ScannerManager
import com.example.scantimer.ui.screen.ScanTimerScreen
import com.example.scantimer.ui.theme.ScanTimerTheme
import com.example.scantimer.viewmodel.ScanTimerViewModel

/**
 * Main Activity for the Scan Timer app
 * Integrates scanner devices (Zebra TC58, Honeywell CW45) and manages scan timing
 */
class MainActivity : ComponentActivity() {
    
    companion object {
        private const val TAG = "MainActivity"
    }
    
    private var scannerManager: ScannerManager? = null
    private var viewModel: ScanTimerViewModel? = null
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        Log.d(TAG, "MainActivity onCreate")
        
        setContent {
            ScanTimerTheme {
                val vm: ScanTimerViewModel = viewModel()
                
                // Store ViewModel reference and initialize scanner manager ONCE
                if (viewModel == null) {
                    viewModel = vm
                    Log.d(TAG, "Initializing ScannerManager")
                    scannerManager = ScannerManager(
                        context = this,
                        onScanStarted = { 
                            Log.d(TAG, "Scan started callback")
                            vm.onScanStarted() 
                        },
                        onScanCompleted = { scannedValue -> 
                            Log.d(TAG, "Scan completed callback: $scannedValue")
                            vm.onScanCompleted(scannedValue) 
                        }
                    )
                    // Register receiver immediately after initialization
                    Log.d(TAG, "Registering scanner receiver from onCreate")
                    scannerManager?.registerReceiver()
                }
                
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    ScanTimerScreen(
                        viewModel = vm,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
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
