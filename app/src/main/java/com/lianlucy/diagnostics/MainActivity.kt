package com.lianlucy.diagnostics

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.lianlucy.diagnostics.ui.navigation.DiagnosticsApp
import com.lianlucy.diagnostics.ui.theme.DiagnosticsTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as DiagnosticsApplication
        setContent {
            DiagnosticsTheme {
                DiagnosticsApp(repository = app.diagnosticsRepository)
            }
        }
    }
}
