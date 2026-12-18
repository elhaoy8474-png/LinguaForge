package com.linguaforge

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.linguaforge.ui.LinguaForgeApp

class MainActivity : ComponentActivity() {
    private lateinit var appContainer: AppContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        appContainer = AppContainer(applicationContext)
        setContent { LinguaForgeApp(appContainer) }
    }

    override fun onDestroy() {
        if (::appContainer.isInitialized) {
            appContainer.speechRecognitionController.release()
            appContainer.conversationSpeaker.shutdown()
            appContainer.conversationTranslationEngine.close()
            appContainer.textToSpeechController.shutdown()
        }
        super.onDestroy()
    }
}
