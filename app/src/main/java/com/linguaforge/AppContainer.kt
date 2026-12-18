package com.linguaforge

import android.content.Context
import com.linguaforge.core.learning.LearningViewModelFactory
import com.linguaforge.core.speech.TextToSpeechController
import com.linguaforge.core.translate.OfflineModelManager
import com.linguaforge.core.packs.PackManager
import com.linguaforge.core.speech.SpeechRecognitionController
import com.linguaforge.core.translate.ConversationSpeaker
import com.linguaforge.core.translate.ConversationTranslationEngine
import com.linguaforge.core.translate.ConversationTranslatorViewModelFactory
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
    val voiceRecorder = com.linguaforge.core.speech.VoiceRecorder(context)
    val pronunciationAssessment = com.linguaforge.core.speech.PronunciationAssessmentClient()
    val offlineModelManager = OfflineModelManager(context)
    val packManager = PackManager(context)

    /** Conversation translator: on-device translation plus its own voice. */
    val conversationTranslationEngine = ConversationTranslationEngine()
    val conversationSpeaker = ConversationSpeaker(context)
    val conversationTranslatorFactory = ConversationTranslatorViewModelFactory(
        engine = conversationTranslationEngine,
        speaker = conversationSpeaker,
        recognizer = speechRecognitionController
    )
}
