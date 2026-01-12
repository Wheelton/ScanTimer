package com.example.scantimer.data.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Delete
import com.example.scantimer.data.model.ScanEvent
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for ScanEvent operations
 */
@Dao
interface ScanEventDao {
    
    /**
     * Get all scan events ordered by finish timestamp (newest first)
     */
    @Query("SELECT * FROM scan_events ORDER BY scanFinishTimestamp DESC")
    fun getAllScans(): Flow<List<ScanEvent>>
    
    /**
     * Get scan events within a time range
     */
    @Query("SELECT * FROM scan_events WHERE scanFinishTimestamp BETWEEN :startTime AND :endTime ORDER BY scanFinishTimestamp DESC")
    fun getScansInTimeRange(startTime: Long, endTime: Long): Flow<List<ScanEvent>>
    
    /**
     * Get the most recent N scans
     */
    @Query("SELECT * FROM scan_events ORDER BY scanFinishTimestamp DESC LIMIT :limit")
    fun getRecentScans(limit: Int): Flow<List<ScanEvent>>
    
    /**
     * Insert a new scan event
     */
    @Insert
    suspend fun insertScan(scanEvent: ScanEvent): Long
    
    /**
     * Delete a specific scan event
     */
    @Delete
    suspend fun deleteScan(scanEvent: ScanEvent)
    
    /**
     * Delete all scan events
     */
    @Query("DELETE FROM scan_events")
    suspend fun deleteAllScans()
    
    /**
     * Get total count of scans
     */
    @Query("SELECT COUNT(*) FROM scan_events")
    suspend fun getScanCount(): Int
    
    /**
     * Get average scan duration
     */
    @Query("SELECT AVG(scanDuration) FROM scan_events")
    suspend fun getAverageScanDuration(): Double?
    
    /**
     * Get fastest scan duration
     */
    @Query("SELECT MIN(scanDuration) FROM scan_events")
    suspend fun getFastestScanDuration(): Long?
    
    /**
     * Get slowest scan duration
     */
    @Query("SELECT MAX(scanDuration) FROM scan_events")
    suspend fun getSlowestScanDuration(): Long?
}

