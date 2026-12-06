package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.firebase.configureAppCheck
import com.example.ui.PitchPerfeitoApp
import com.example.ui.theme.PitchPerfeitoTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Configure Firebase App Check with launch intent before Compose UI or any Firebase operations.
        configureAppCheck(this, intent)

        setContent {
            PitchPerfeitoTheme {
                PitchPerfeitoApp()
            }
        }
    }
}
