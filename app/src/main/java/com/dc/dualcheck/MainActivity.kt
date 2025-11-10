package com.dc.dualcheck

import android.os.Bundle
import android.os.UserManager
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dc.dualcheck.ui.DualAppDetectionScreen
import com.dc.dualcheck.ui.theme.DualCheckdemoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DualCheckdemoTheme {
                Surface(
                    modifier = Modifier.fillMaxSize().padding(top = 24.dp),
                    color = MaterialTheme.colorScheme.background
                ) {
                    DualAppDetectionScreen()
                }
            }
        }
    }
}