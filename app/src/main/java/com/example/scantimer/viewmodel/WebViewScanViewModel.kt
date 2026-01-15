package com.example.scantimer.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.scantimer.data.database.ScanTimerDatabase
import com.example.scantimer.data.model.ScanEvent
import com.example.scantimer.data.model.ScanStatistics
import com.example.scantimer.data.repository.ScanRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel for WebView scanning mode
 * Tracks timing from native scan detection to JavaScript display
 */
class WebViewScanViewModel(application: Application) : AndroidViewModel(application) {
    
    companion object {
        private const val TAG = "WebViewScanViewModel"
    }
    
    // Repository
    private val repository: ScanRepository
    
    // State for scanner enabled/disabled
    private val _isScannerEnabled = MutableStateFlow(false)
    val isScannerEnabled: StateFlow<Boolean> = _isScannerEnabled.asStateFlow()
    
    // Current scan start time (when native Android detects scan)
    private var currentScanStartTime: Long? = null
    private var currentScanValue: String? = null
    
    // Scan history from repository (WebView mode uses same database)
    val scanHistory: StateFlow<List<ScanEvent>>
    
    // Statistics from repository
    val scanStatistics: StateFlow<ScanStatistics>
    
    init {
        // Initialize database and repository
        val database = ScanTimerDatabase.getDatabase(application)
        repository = ScanRepository(database.scanEventDao())
        
        // Collect scan history
        scanHistory = repository.getAllScans()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )
        
        // Collect statistics
        scanStatistics = repository.getScanStatistics()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = ScanStatistics()
            )
    }
    
    /**
     * Toggle scanner enabled state
     */
    fun toggleScanner() {
        _isScannerEnabled.value = !_isScannerEnabled.value
        Log.d(TAG, "Scanner ${if (_isScannerEnabled.value) "enabled" else "disabled"}")
    }
    
    /**
     * Called when scan is detected in native Android (START moment)
     */
    fun onNativeScanDetected(scannedValue: String) {
        if (!_isScannerEnabled.value) {
            Log.d(TAG, "Scan detected but scanner is disabled, ignoring")
            return
        }
        
        currentScanStartTime = System.currentTimeMillis()
        currentScanValue = scannedValue
        Log.d(TAG, "Native scan detected at: $currentScanStartTime, value: $scannedValue")
    }
    
    /**
     * Called from JavaScript when scan is displayed in WebView (END moment)
     */
    fun onJavaScriptDisplayed(scannedValue: String, jsTimestamp: Long) {
        Log.d(TAG, "JavaScript displayed callback: value=$scannedValue, timestamp=$jsTimestamp")
        
        val scanStartTime = currentScanStartTime
        val scanValue = currentScanValue
        
        if (scanStartTime == null || scanValue == null) {
            Log.w(TAG, "Received JS display but no native scan start recorded! Recording anyway...")
            // Record anyway with current time as start
            viewModelScope.launch {
                try {
                    repository.recordScan(
                        scannedValue = scannedValue,
                        scanStartTimestamp = jsTimestamp - 10, // Approximate start
                        scanFinishTimestamp = jsTimestamp
                    )
                    Log.d(TAG, "WebView scan recorded (no start): $scannedValue")
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to record WebView scan", e)
                }
            }
            return
        }
        
        if (scanValue != scannedValue) {
            Log.w(TAG, "Scan value mismatch: native=$scanValue, js=$scannedValue - using JS value")
        }
        
        // Record the scan with timing from native detection to JS display
        viewModelScope.launch {
            try {
                repository.recordScan(
                    scannedValue = scannedValue,
                    scanStartTimestamp = scanStartTime,
                    scanFinishTimestamp = jsTimestamp
                )
                Log.d(TAG, "✓ WebView scan recorded: $scannedValue, duration: ${jsTimestamp - scanStartTime}ms")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to record WebView scan", e)
            }
        }
        
        // Reset state
        currentScanStartTime = null
        currentScanValue = null
    }
    
    /**
     * Clear all scan history
     */
    fun clearAllScans() {
        viewModelScope.launch {
            try {
                repository.deleteAllScans()
                Log.d(TAG, "All scans cleared")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to clear scans", e)
            }
        }
    }
}
