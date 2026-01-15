package com.example.scantimer.ui.screen

import android.content.Context
import android.view.View
import android.widget.EditText
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.scantimer.data.model.ScanEvent
import com.example.scantimer.data.model.ScanStatistics
import com.example.scantimer.scanner.KeyboardWedgeHandler
import com.example.scantimer.viewmodel.ScanTimerViewModel
import java.text.SimpleDateFormat
import java.util.*

/**
 * Main screen for the Scan Timer app
 */
@Composable
fun ScanTimerScreen(
    viewModel: ScanTimerViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scanHistory by viewModel.scanHistory.collectAsState()
    val statistics by viewModel.scanStatistics.collectAsState()
    val isScannerEnabled by viewModel.isScannerEnabled.collectAsState()
    val isScanInProgress by viewModel.isScanInProgress.collectAsState()
    
    // Keyboard wedge handler
    val keyboardWedgeHandler = remember {
        KeyboardWedgeHandler(
            onScanStarted = { viewModel.onScanStarted() },
            onScanCompleted = { value -> viewModel.onScanCompleted(value) }
        )
    }
    
    var hiddenTextField by remember { mutableStateOf<EditText?>(null) }
    
    Box(modifier = modifier.fillMaxSize()) {
        // Main scrollable content
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            item {
                Text(
                    text = "Scan Timer",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            }
            
            // Statistics Card
            item {
                StatisticsCard(statistics = statistics)
            }
            
            // Control Buttons
            item {
                ControlButtons(
                    isScannerEnabled = isScannerEnabled,
                    onToggleScanner = { viewModel.toggleScanner() },
                    onClearHistory = { viewModel.clearAllScans() },
                    onTestScan = { viewModel.onScanCompleted("TEST-BARCODE-${System.currentTimeMillis()}") }
                )
            }
            
            // Status Indicator
            item {
                StatusIndicator(
                    isScannerEnabled = isScannerEnabled,
                    isScanInProgress = isScanInProgress
                )
            }
            
            // Keyboard Wedge Input Field (for testing/fallback)
            if (isScannerEnabled) {
                item {
                    var testInput by remember { mutableStateOf("") }
                    
                    OutlinedTextField(
                        value = testInput,
                        onValueChange = { newValue ->
                            if (testInput.isEmpty() && newValue.isNotEmpty()) {
                                viewModel.onScanStarted()
                            }
                            testInput = newValue
                        },
                        label = { Text("Scan here (Keyboard Mode)") },
                        placeholder = { Text("Tap here, scan, then press Enter...") },
                        supportingText = { Text("Press Enter after scan to record") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            imeAction = androidx.compose.ui.text.input.ImeAction.Done
                        ),
                        keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                            onDone = {
                                if (testInput.isNotEmpty()) {
                                    viewModel.onScanCompleted(testInput)
                                    testInput = ""
                                }
                            }
                        )
                    )
                }
            }
            
            // Scan History Header
            item {
                Text(
                    text = "Scan History",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            
            // Empty message or scan history items
            if (scanHistory.isEmpty()) {
                item {
                    EmptyHistoryMessage()
                }
            } else {
                items(scanHistory) { scanEvent ->
                    ScanEventCard(scanEvent = scanEvent)
                }
            }
        }
        
        // Hidden EditText for keyboard wedge mode - positioned off-screen but still focusable
        AndroidView(
            factory = { ctx ->
                EditText(ctx).apply {
                    keyboardWedgeHandler.setupEditText(this)
                    hiddenTextField = this
                    // Make it tiny but not size(0) which prevents focus
                    layoutParams = android.view.ViewGroup.LayoutParams(1, 1)
                }
            },
            modifier = Modifier
                .size(1.dp)
                .offset(x = (-100).dp, y = (-100).dp), // Position off-screen
            update = { editText ->
                // Always request focus when scanner is enabled
                if (isScannerEnabled) {
                    editText.post {
                        editText.requestFocus()
                        // Force show soft keyboard to ensure focus
                        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? android.view.inputmethod.InputMethodManager
                        imm?.showSoftInput(editText, 0)
                    }
                }
            }
        )
        
        // Auto-focus management - more aggressive
        LaunchedEffect(isScannerEnabled) {
            if (isScannerEnabled) {
                kotlinx.coroutines.delay(100)
                hiddenTextField?.post {
                    hiddenTextField?.requestFocus()
                    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? android.view.inputmethod.InputMethodManager
                    imm?.showSoftInput(hiddenTextField, android.view.inputmethod.InputMethodManager.SHOW_FORCED)
                }
            }
        }
    }
}

@Composable
internal fun StatisticsCard(statistics: ScanStatistics) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Statistics",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatItem(
                    label = "Total Scans",
                    value = statistics.totalScans.toString(),
                    modifier = Modifier.weight(1f)
                )
                StatItem(
                    label = "Avg Duration",
                    value = formatDuration(statistics.averageScanDuration),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatItem(
                    label = "Fastest",
                    value = formatDuration(statistics.fastestScanDuration),
                    modifier = Modifier.weight(1f)
                )
                StatItem(
                    label = "Slowest",
                    value = formatDuration(statistics.slowestScanDuration),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
internal fun StatItem(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ControlButtons(
    isScannerEnabled: Boolean,
    onToggleScanner: () -> Unit,
    onClearHistory: () -> Unit,
    onTestScan: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = onToggleScanner,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isScannerEnabled) 
                        MaterialTheme.colorScheme.error 
                    else 
                        MaterialTheme.colorScheme.primary
                )
            ) {
                Text(if (isScannerEnabled) "Stop Scanner" else "Start Scanner")
            }
            Button(
                onClick = onClearHistory,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondary
                )
            ) {
                Text("Clear History")
            }
        }
        
        // Test button
        OutlinedButton(
            onClick = onTestScan,
            modifier = Modifier.fillMaxWidth(),
            enabled = isScannerEnabled
        ) {
            Text("🧪 Test Scan (Debug)")
        }
    }
}

@Composable
private fun StatusIndicator(
    isScannerEnabled: Boolean,
    isScanInProgress: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(12.dp)
                .background(
                    color = when {
                        isScanInProgress -> Color(0xFFFF9800) // Orange for scanning
                        isScannerEnabled -> Color(0xFF4CAF50) // Green for ready
                        else -> Color.Gray // Gray for disabled
                    },
                    shape = RoundedCornerShape(50)
                )
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = when {
                isScanInProgress -> "Scanning..."
                isScannerEnabled -> "Scanner Ready"
                else -> "Scanner Disabled"
            },
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isScanInProgress) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun EmptyHistoryMessage() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "📱 No scans yet",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = "To start scanning:",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            Column(
                modifier = Modifier.padding(start = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "1. Tap 'Start Scanner' button",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "2. Point scanner at barcode",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "3. Press scanner trigger",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Divider(modifier = Modifier.padding(vertical = 8.dp))
            Text(
                text = "💡 Tip: Use the test button to verify the app is working",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )
        }
    }
}

// ScanHistoryList removed - now handled inline in main LazyColumn

@Composable
internal fun ScanEventCard(scanEvent: ScanEvent) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Scanned value
            Text(
                text = scanEvent.scannedValue,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            
            // Start time
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Started:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatTimestamp(scanEvent.scanStartTimestamp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            // Finish time
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Finished:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = formatTimestamp(scanEvent.scanFinishTimestamp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            // Duration - highlighted
            Divider(modifier = Modifier.padding(vertical = 4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Scan Duration:",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = formatDuration(scanEvent.scanDuration),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

private fun formatDuration(milliseconds: Long): String {
    return when {
        milliseconds == 0L -> "N/A"
        milliseconds < 1000 -> "${milliseconds}ms"
        milliseconds < 60000 -> String.format("%.2fs", milliseconds / 1000.0)
        else -> String.format("%.1fm", milliseconds / 60000.0)
    }
}

private fun formatTimestamp(timestamp: Long): String {
    val sdf = SimpleDateFormat("HH:mm:ss.SSS", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

