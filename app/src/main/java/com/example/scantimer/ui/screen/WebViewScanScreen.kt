package com.example.scantimer.ui.screen

import android.webkit.WebView
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.scantimer.data.model.ScanStatistics
import com.example.scantimer.viewmodel.WebViewScanViewModel
import com.example.scantimer.webview.ScanJavaScriptInterface
import java.text.SimpleDateFormat
import java.util.*

/**
 * WebView mode screen for testing scan performance through JavaScript bridge
 */
@Composable
fun WebViewScanScreen(
    viewModel: WebViewScanViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? com.example.scantimer.MainActivity
    val scanHistory by viewModel.scanHistory.collectAsState()
    val statistics by viewModel.scanStatistics.collectAsState()
    val isScannerEnabled by viewModel.isScannerEnabled.collectAsState()
    
    var webView by remember { mutableStateOf<WebView?>(null) }
    
    // Register WebView with MainActivity
    LaunchedEffect(webView) {
        activity?.setWebView(webView)
    }
    Column(modifier = modifier.fillMaxSize()) {
        // Controls section (scrollable if needed)
        LazyColumn(
            modifier = Modifier.weight(0.4f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            item {
                Text(
                    text = "WebView Scan Test",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            }
            
            // Info card
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "📱 Testing Mode: WebView + JavaScript",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Measures time from native scan detection to JavaScript display",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Divider(modifier = Modifier.padding(vertical = 8.dp))
                        Text(
                            text = "• Start: Native Android detects scan",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "• Bridge: Data passed through JavaScript interface",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "• End: JavaScript displays data on screen",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
            
            // Statistics
            item {
                StatisticsCard(statistics = statistics)
            }
            
            // Control buttons
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { viewModel.toggleScanner() },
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
                        onClick = { viewModel.clearAllScans() },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary
                        )
                    ) {
                        Text("Clear History")
                    }
                }
            }
            
            // Keyboard Wedge Input Field (for scanners in keyboard mode)
            if (isScannerEnabled) {
                item {
                    var scanInput by remember { mutableStateOf("") }
                    
                    OutlinedTextField(
                        value = scanInput,
                        onValueChange = { newValue -> scanInput = newValue },
                        label = { Text("Scan here (Keyboard Mode)") },
                        placeholder = { Text("Tap here, scan, then press Enter...") },
                        supportingText = { Text("For keyboard wedge scanners") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            imeAction = androidx.compose.ui.text.input.ImeAction.Done
                        ),
                        keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                            onDone = {
                                if (scanInput.isNotEmpty()) {
                                    val scannedValue = scanInput
                                    android.util.Log.d("WebViewScanScreen", "Keyboard scan received: $scannedValue")
                                    
                                    // Record native detection time
                                    viewModel.onNativeScanDetected(scannedValue)
                                    val startTime = System.currentTimeMillis()
                                    
                                    // Pass to WebView via JavaScript (escape single quotes)
                                    val escapedValue = scannedValue.replace("'", "\\'")
                                    webView?.post {
                                        val jsCode = "javascript:receiveScan('$escapedValue', $startTime)"
                                        android.util.Log.d("WebViewScanScreen", "Calling JS: $jsCode")
                                        webView?.evaluateJavascript(jsCode) { result ->
                                            android.util.Log.d("WebViewScanScreen", "JS result: $result")
                                        }
                                    }
                                    
                                    scanInput = ""
                                }
                            }
                        )
                    )
                }
            }
        }
        
        // WebView section (takes remaining space, scrolls independently)
        Card(
            modifier = Modifier
                .weight(0.6f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            AndroidView(
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        
                        // WebView handles its own scrolling now
                        isNestedScrollingEnabled = false
                        
                        // Add JavaScript interface
                        val jsInterface = ScanJavaScriptInterface { data, timestamp ->
                            viewModel.onJavaScriptDisplayed(data, timestamp)
                        }
                        addJavascriptInterface(jsInterface, "ScanInterface")
                        
                        // Load the HTML page
                        loadUrl("file:///android_asset/scan_receiver.html")
                        
                        webView = this
                    }
                },
                modifier = Modifier.fillMaxSize()
            )
        }
        
        Spacer(modifier = Modifier.height(16.dp))
    }
}
