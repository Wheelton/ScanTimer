package com.example.scantimer.data.repository

import com.example.scantimer.data.database.ScanEventDao
import com.example.scantimer.data.model.ScanEvent
import com.example.scantimer.data.model.ScanStatistics
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Repository for managing scan events data
 * Abstracts data sources and provides clean API for ViewModels
 */
class ScanRepository(private val scanEventDao: ScanEventDao) {
    
    /**
     * Get all scan events as a Flow
     */
    fun getAllScans(): Flow<List<ScanEvent>> {
        return scanEventDao.getAllScans()
    }
    
    /**
     * Get recent scans with a limit
     */
    fun getRecentScans(limit: Int = 100): Flow<List<ScanEvent>> {
        return scanEventDao.getRecentScans(limit)
    }
    
    /**
     * Get statistics from all scans
     */
    fun getScanStatistics(): Flow<ScanStatistics> {
        return scanEventDao.getAllScans().map { events ->
            ScanStatistics.fromScanEvents(events)
        }
    }
    
    /**
     * Insert a new scan event
     */
    suspend fun insertScan(scanEvent: ScanEvent): Long {
        return scanEventDao.insertScan(scanEvent)
    }
    
    /**
     * Delete a specific scan event
     */
    suspend fun deleteScan(scanEvent: ScanEvent) {
        scanEventDao.deleteScan(scanEvent)
    }
    
    /**
     * Delete all scan events
     */
    suspend fun deleteAllScans() {
        scanEventDao.deleteAllScans()
    }
    
    /**
     * Get total scan count
     */
    suspend fun getScanCount(): Int {
        return scanEventDao.getScanCount()
    }
    
    /**
     * Create and insert a scan event from timing data
     */
    suspend fun recordScan(
        scannedValue: String,
        scanStartTimestamp: Long,
        scanFinishTimestamp: Long
    ): Long {
        val scanEvent = ScanEvent.create(
            scannedValue = scannedValue,
            scanStartTimestamp = scanStartTimestamp,
            scanFinishTimestamp = scanFinishTimestamp
        )
        return insertScan(scanEvent)
    }
}

