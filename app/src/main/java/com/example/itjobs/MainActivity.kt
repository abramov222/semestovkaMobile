package com.example.itjobs

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.itjobs.ui.ItJobsApp
import com.example.itjobs.ui.theme.ItJobsTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ItJobsTheme {
                ItJobsApp()
            }
        }
    }
}
