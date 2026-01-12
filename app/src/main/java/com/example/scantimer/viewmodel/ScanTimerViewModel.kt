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
 * ViewModel for managing scan timing and history
 */
class ScanTimerViewModel(application: Application) : AndroidViewModel(application) {
    
    companion object {
        private const val TAG = "ScanTimerViewModel"
    }
    
    // Repository
    private val repository: ScanRepository
    
    // State for scan in progress
    private val _isScanInProgress = MutableStateFlow(false)
    val isScanInProgress: StateFlow<Boolean> = _isScanInProgress.asStateFlow()
    
    // State for scanner enabled/disabled
    private val _isScannerEnabled = MutableStateFlow(false)
    val isScannerEnabled: StateFlow<Boolean> = _isScannerEnabled.asStateFlow()
    
    // Current scan start time
    private var currentScanStartTime: Long? = null
    
    // Scan history from repository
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
     * Enable scanner
     */
    fun enableScanner() {
        _isScannerEnabled.value = true
        Log.d(TAG, "Scanner enabled")
    }
    
    /**
     * Disable scanner
     */
    fun disableScanner() {
        _isScannerEnabled.value = false
        Log.d(TAG, "Scanner disabled")
    }
    
    /**
     * Called when scan is triggered (scan started)
     */
    fun onScanStarted() {
        if (!_isScannerEnabled.value) {
            Log.d(TAG, "Scan started but scanner is disabled, ignoring")
            return
        }
        
        currentScanStartTime = System.currentTimeMillis()
        _isScanInProgress.value = true
        Log.d(TAG, "Scan started at: $currentScanStartTime")
    }
    
    /**
     * Called when scan data is received (scan completed)
     */
    fun onScanCompleted(scannedValue: String) {
        if (!_isScannerEnabled.value) {
            Log.d(TAG, "Scan completed but scanner is disabled, ignoring")
            return
        }
        
        val scanFinishTime = System.currentTimeMillis()
        val scanStartTime = currentScanStartTime ?: scanFinishTime
        
        // Record the scan
        viewModelScope.launch {
            try {
                repository.recordScan(
                    scannedValue = scannedValue,
                    scanStartTimestamp = scanStartTime,
                    scanFinishTimestamp = scanFinishTime
                )
                Log.d(TAG, "Scan recorded: $scannedValue, duration: ${scanFinishTime - scanStartTime}ms")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to record scan", e)
            }
        }
        
        // Reset state
        _isScanInProgress.value = false
        currentScanStartTime = null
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
    
    /**
     * Delete a specific scan
     */
    fun deleteScan(scanEvent: ScanEvent) {
        viewModelScope.launch {
            try {
                repository.deleteScan(scanEvent)
                Log.d(TAG, "Scan deleted: ${scanEvent.id}")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to delete scan", e)
            }
        }
    }
}

