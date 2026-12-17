package com.linguaforge.core.content

import com.linguaforge.core.content.ko.KoreanA0Content
import com.linguaforge.core.content.ru.RussianA0Content

/**
 * The single registry of learning tracks. The order here is the order the
 * learner sees, so the newest priority track goes first.
 */
object LanguageCatalog {
    val all: List<LanguageContent> = listOf(KoreanA0Content, RussianA0Content)

    /**
     * Where a fresh install starts, and where an unknown or legacy stored code
     * falls back to. Keeping it on the original track means a stored code that
     * no longer has content never silently moves a learner to another language.
     */
    val default: LanguageContent = RussianA0Content

    val supportedCodes: Set<String> = all.map { it.languageCode }.toSet()

    fun byCode(code: String?): LanguageContent? = all.firstOrNull { it.languageCode == code }

    fun isSupported(code: String?): Boolean = byCode(code) != null

    fun resolve(code: String?): LanguageContent = byCode(code) ?: default
}
