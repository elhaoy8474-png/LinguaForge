package com.linguaforge.core.translate

/**
 * A cheap sanity check that the recogniser returned text in the language the speaker was
 * supposed to be speaking. The system recogniser is free to return English, or a
 * transliteration, when it mishears; translating that produces a confident wrong turn,
 * which is worse than asking him to say it again.
 *
 * This is script detection, not language detection: it proves the words are in the right
 * alphabet, not that they are the right words.
 */
object ScriptCheck {

    fun looksLike(text: String, languageCode: String): Boolean {
        if (text.isBlank()) return false
        return when (languageCode) {
            "ar" -> text.any { it in '\u0600'..'\u06FF' }
            "ko" -> text.any { it in '\uAC00'..'\uD7A3' || it in '\u1100'..'\u11FF' || it in '\u3130'..'\u318F' }
            "ru" -> text.any { it in '\u0400'..'\u04FF' }
            else -> true
        }
    }
}
