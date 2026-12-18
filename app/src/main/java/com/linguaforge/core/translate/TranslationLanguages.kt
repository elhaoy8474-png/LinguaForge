package com.linguaforge.core.translate

/**
 * One language available in the conversation translator.
 *
 * [code] is the ISO-639-1 code used everywhere in the app and also as the ML Kit
 * language code. [speechLocale] is the BCP-47 tag handed to the platform speech
 * recogniser, and [ttsLocale] the tag handed to TextToSpeech; the two do not
 * always want the same string, so they are kept apart.
 */
data class TranslationLanguage(
    val code: String,
    val displayNameArabic: String,
    val nativeLabel: String,
    val speechLocale: String,
    val ttsLocale: String
)

object TranslationLanguages {
    val arabic = TranslationLanguage("ar", "العربية", "العربية", "ar", "ar")
    val english = TranslationLanguage("en", "الإنجليزية", "English", "en-US", "en")
    val korean = TranslationLanguage("ko", "الكورية", "한국어", "ko-KR", "ko")
    val russian = TranslationLanguage("ru", "الروسية", "Русский", "ru-RU", "ru")
    val turkish = TranslationLanguage("tr", "التركية", "Türkçe", "tr-TR", "tr")
    val french = TranslationLanguage("fr", "الفرنسية", "Français", "fr-FR", "fr")
    val german = TranslationLanguage("de", "الألمانية", "Deutsch", "de-DE", "de")
    val spanish = TranslationLanguage("es", "الإسبانية", "Español", "es-ES", "es")
    val italian = TranslationLanguage("it", "الإيطالية", "Italiano", "it-IT", "it")
    val japanese = TranslationLanguage("ja", "اليابانية", "日本語", "ja-JP", "ja")
    val chinese = TranslationLanguage("zh", "الصينية", "中文", "zh-CN", "zh")
    val hindi = TranslationLanguage("hi", "الهندية", "हिन्दी", "hi-IN", "hi")
    val persian = TranslationLanguage("fa", "الفارسية", "فارسی", "fa-IR", "fa")
    val ukrainian = TranslationLanguage("uk", "الأوكرانية", "Українська", "uk-UA", "uk")
    val urdu = TranslationLanguage("ur", "الأردية", "اردو", "ur-PK", "ur")
    val indonesian = TranslationLanguage("id", "الإندونيسية", "Bahasa Indonesia", "id-ID", "id")
    val portuguese = TranslationLanguage("pt", "البرتغالية", "Português", "pt-BR", "pt")
    val dutch = TranslationLanguage("nl", "الهولندية", "Nederlands", "nl-NL", "nl")
    val polish = TranslationLanguage("pl", "البولندية", "Polski", "pl-PL", "pl")

    /** Every language ML Kit on-device translation supports for this app's use. */
    val all: List<TranslationLanguage> = listOf(
        arabic, english, korean, russian, turkish, french, german, spanish, italian,
        japanese, chinese, hindi, persian, ukrainian, urdu, indonesian, portuguese,
        dutch, polish
    )

    /** He is an Arabic speaker, so his side starts on Arabic. */
    val defaultMine: TranslationLanguage = arabic

    /** Korean is what he is learning, so the other side starts there. */
    val defaultTheirs: TranslationLanguage = korean

    fun byCode(code: String?): TranslationLanguage? = all.firstOrNull { it.code == code }

    fun resolve(code: String?): TranslationLanguage = byCode(code) ?: defaultMine
}
