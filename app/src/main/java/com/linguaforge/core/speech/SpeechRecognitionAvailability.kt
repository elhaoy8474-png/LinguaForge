package com.linguaforge.core.speech

import android.content.Context
import android.speech.SpeechRecognizer

object SpeechRecognitionAvailability {
    fun isAvailable(context: Context): Boolean =
        SpeechRecognizer.isRecognitionAvailable(context.applicationContext)
}
