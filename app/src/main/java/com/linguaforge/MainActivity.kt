package com.linguaforge

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.linguaforge.ui.LinguaForgeApp
import com.linguaforge.ui.theme.LinguaForgeTheme

class MainActivity : ComponentActivity() {
    private lateinit var appContainer: AppContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appContainer = AppContainer(applicationContext)
        setContent {
            LinguaForgeTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    LinguaForgeApp(appContainer)
                }
            }
        }
    }

    override fun onDestroy() {
        if (::appContainer.isInitialized) appContainer.textToSpeechController.shutdown()
        super.onDestroy()
    }
}
