package com.linguaforge.data.repository

import com.linguaforge.core.content.ru.RussianA0Content
import com.linguaforge.data.local.LinguaForgeDao

class ContentRepository(
    private val dao: LinguaForgeDao
) {
    /**
     * Safe to call whenever the app starts: this only upserts content rows.
     * Learner progress lives in a separate table and is never overwritten.
     */
    suspend fun syncRussianA0() {
        dao.replaceLanguageContent(
            languageCode = "ru",
            items = RussianA0Content.words.map(WordContentMapper::toEntity)
        )
    }
}
