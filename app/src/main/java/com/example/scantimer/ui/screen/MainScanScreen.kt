package com.example.scantimer.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.scantimer.MainActivity
import com.example.scantimer.viewmodel.ScanTimerViewModel
import com.example.scantimer.viewmodel.WebViewScanViewModel

enum class ScanMode {
    NATIVE,
    WEBVIEW
}

/**
 * Main screen with tabs to switch between Native and WebView scanning modes
 */
@Composable
fun MainScanScreen(
    modifier: Modifier = Modifier
) {
    var selectedMode by remember { mutableStateOf(ScanMode.NATIVE) }
    val nativeViewModel: ScanTimerViewModel = viewModel()
    val webViewViewModel: WebViewScanViewModel = viewModel()
    val activity = LocalContext.current as? MainActivity
    
    // Update MainActivity's current mode when tab changes
    LaunchedEffect(selectedMode) {
        activity?.currentMode = selectedMode
    }
    
    Column(modifier = modifier.fillMaxSize()) {
        // Tab Row for mode selection
        TabRow(selectedTabIndex = selectedMode.ordinal) {
            Tab(
                selected = selectedMode == ScanMode.NATIVE,
                onClick = { selectedMode = ScanMode.NATIVE },
                text = { Text("Native Android") }
            )
            Tab(
                selected = selectedMode == ScanMode.WEBVIEW,
                onClick = { selectedMode = ScanMode.WEBVIEW },
                text = { Text("WebView + JS") }
            )
        }
        
        // Content based on selected mode
        when (selectedMode) {
            ScanMode.NATIVE -> {
                ScanTimerScreen(
                    viewModel = nativeViewModel,
                    modifier = Modifier.fillMaxSize()
                )
            }
            ScanMode.WEBVIEW -> {
                WebViewScanScreen(
                    viewModel = webViewViewModel,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
