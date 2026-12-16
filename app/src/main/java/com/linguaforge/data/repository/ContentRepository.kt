package com.linguaforge.data.repository

import com.linguaforge.core.content.ru.RussianA0Content
import com.linguaforge.data.local.LinguaForgeDao

class ContentRepository(
    private val dao: LinguaForgeDao
) {
    suspend fun importRussianA0IfMissing() {
        val existing = dao.getWord(RussianA0Content.words.first().id)
        if (existing != null) return

        dao.replaceLanguageContent(
            languageCode = "ru",
            items = RussianA0Content.words.map(WordContentMapper::toEntity)
        )
    }
}
