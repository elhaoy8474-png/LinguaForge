package com.linguaforge.core.translate

/**
 * ML Kit returns the source text unchanged when it has no usable translation for it: a
 * name, slang it does not know, or a word it simply passes through. The app has no
 * blocklist and does not drop anything, so the honest thing to do is say when the text
 * came back as it went in rather than present it as a translation.
 */
object TranslationQuality {

    /** True when the "translation" is the source text with only spacing and case changed. */
    fun unchanged(source: String, translated: String): Boolean {
        val a = normalise(source)
        val b = normalise(translated)
        return a.isNotEmpty() && a == b
    }

    private fun normalise(text: String): String = text
        .trim()
        .lowercase()
        .replace(Regex("\\s+"), " ")
        .trimEnd('.', '!', '?', '،', '؟', '。')
}
