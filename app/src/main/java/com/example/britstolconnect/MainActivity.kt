package com.example.britstolconnect

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.britstolconnect.bins.BinsFeature

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            // On this branch the app opens straight into the bin collections feature so it can be
            // tested. When the shared BristolConnect home screen exists, its "Bins" tile calls
            // BinsFeature() instead, and this line goes back to showing the home screen.
            BinsFeature()
        }
    }
}
