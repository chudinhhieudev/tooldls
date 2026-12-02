package com.cdh.dlstool

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.cdh.dlstool.ui.MainScreen
import com.cdh.dlstool.ui.theme.DlsToolTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DlsToolTheme {
                MainScreen()
            }
        }
    }
}
