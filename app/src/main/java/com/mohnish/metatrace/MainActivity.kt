package com.mohnish.metatrace

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.mohnish.metatrace.ui.MetaTraceApp
import com.mohnish.metatrace.ui.MetaTraceTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MetaTraceTheme {
                MetaTraceApp()
            }
        }
    }
}
