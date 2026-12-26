package com.ttulya.apod

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.ttulya.apod.ui.ApodApp
import com.ttulya.apod.ui.theme.ApodTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ApodTheme {
                ApodApp()
            }
        }
    }
}
