package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    private lateinit var playerManager: AudioPlayerManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Initialize player and cache configs immediately
        playerManager = AudioPlayerManager()
        SupabaseConfig.initialize(applicationContext)
        
        enableEdgeToEdge()
        
        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize()
                ) {
                    AriaMusicApp(playerManager = playerManager)
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        // Release hardware MediaPlayer safely when the app is halted
        playerManager.release()
    }
}
