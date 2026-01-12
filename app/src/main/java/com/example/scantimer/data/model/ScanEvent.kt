package com.example.scantimer.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Represents a complete scan event with precise timing information
 * @param id Unique identifier for the scan event
 * @param scannedValue The barcode/QR code value that was scanned
 * @param scanStartTimestamp When the scan trigger was initiated (in milliseconds)
 * @param scanFinishTimestamp When the scan data was received and processed (in milliseconds)
 * @param scanDuration Time taken from start to finish (in milliseconds)
 */
@Entity(tableName = "scan_events")
data class ScanEvent(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val scannedValue: String,
    val scanStartTimestamp: Long,
    val scanFinishTimestamp: Long,
    val scanDuration: Long
) {
    companion object {
        /**
         * Creates a new ScanEvent with calculated duration
         */
        fun create(
            scannedValue: String,
            scanStartTimestamp: Long,
            scanFinishTimestamp: Long
        ): ScanEvent {
            return ScanEvent(
                scannedValue = scannedValue,
                scanStartTimestamp = scanStartTimestamp,
                scanFinishTimestamp = scanFinishTimestamp,
                scanDuration = scanFinishTimestamp - scanStartTimestamp
            )
        }
    }
}

