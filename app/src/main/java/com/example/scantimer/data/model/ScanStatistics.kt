package com.example.scantimer.data.model

/**
 * Statistics calculated from scan history
 */
data class ScanStatistics(
    val totalScans: Int = 0,
    val averageScanDuration: Long = 0,
    val fastestScanDuration: Long = 0,
    val slowestScanDuration: Long = 0,
    val lastScanTimestamp: Long? = null
) {
    companion object {
        fun fromScanEvents(events: List<ScanEvent>): ScanStatistics {
            if (events.isEmpty()) {
                return ScanStatistics()
            }
            
            val durations = events.map { it.scanDuration }
            return ScanStatistics(
                totalScans = events.size,
                averageScanDuration = (durations.average()).toLong(),
                fastestScanDuration = durations.minOrNull() ?: 0,
                slowestScanDuration = durations.maxOrNull() ?: 0,
                lastScanTimestamp = events.maxOfOrNull { it.scanFinishTimestamp }
            )
        }
    }
}

