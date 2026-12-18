package com.linguaforge

import android.content.Context
import com.linguaforge.core.learning.LearningViewModelFactory
import com.linguaforge.core.speech.TextToSpeechController
import com.linguaforge.core.speech.SpeechRecognitionController
import com.linguaforge.data.local.LinguaForgeDatabase
import com.linguaforge.data.repository.ContentRepository
import com.linguaforge.data.repository.ProgressRepository
import com.linguaforge.data.settings.UserSettingsRepository

class AppContainer(context: Context) {
    private val database = LinguaForgeDatabase.getInstance(context)
    val dao = database.linguaForgeDao()
    val contentRepository = ContentRepository(dao)
    val progressRepository = ProgressRepository(dao)
    val learningViewModelFactory = LearningViewModelFactory(progressRepository, contentRepository)
    val settingsRepository = UserSettingsRepository(context)
    val textToSpeechController = TextToSpeechController(context)
    val speechRecognitionController = SpeechRecognitionController(context)
}
